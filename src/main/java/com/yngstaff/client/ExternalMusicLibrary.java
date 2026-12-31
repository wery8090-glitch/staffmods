package com.yngstaff.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.sound.OggAudioStream;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Local playback for music files stored in the user's YNG Staff configuration folder. */
public final class ExternalMusicLibrary {
    private static final Object LOCK = new Object();
    private static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("yngstaff").resolve("music");

    private static volatile List<Path> tracks = List.of();
    private static volatile int currentIndex = -1;
    private static volatile boolean playing;
    private static volatile String status = "Music library not loaded";
    private static Playback activePlayback;

    private ExternalMusicLibrary() {}

    /** Returns the directory containing local music files. */
    public static Path folder() {
        return FOLDER;
    }

    /** Rescans the music directory, stopping playback and publishing an immutable track snapshot. */
    public static void reload() {
        synchronized (LOCK) {
            cancelActivePlaybackLocked();
        }

        List<Path> scanned = new ArrayList<>();
        try {
            Files.createDirectories(FOLDER);
            try (var entries = Files.list(FOLDER)) {
                entries.filter(Files::isRegularFile)
                        .filter(ExternalMusicLibrary::isSupportedFile)
                        .forEach(scanned::add);
            }
            scanned.sort(Comparator.comparing((Path path) -> path.getFileName().toString(), String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(path -> path.getFileName().toString()));
            synchronized (LOCK) {
                cancelActivePlaybackLocked();
                tracks = List.copyOf(scanned);
                currentIndex = -1;
                status = tracks.isEmpty() ? "No music files found in " + FOLDER : "Loaded " + tracks.size() + " track(s)";
            }
        } catch (IOException | SecurityException | UncheckedIOException e) {
            synchronized (LOCK) {
                cancelActivePlaybackLocked();
                tracks = List.of();
                currentIndex = -1;
                status = "Could not scan music folder: " + messageOf(e);
            }
            System.err.println("[YNG] " + status);
        }
    }

    /** Returns the current immutable snapshot of available tracks. */
    public static List<Path> tracks() {
        return tracks;
    }

    /** Returns a track's filename, or an empty string when the index is out of range. */
    public static String title(int index) {
        List<Path> snapshot = tracks;
        if (index < 0 || index >= snapshot.size()) return "";
        Path filename = snapshot.get(index).getFileName();
        return filename == null ? snapshot.get(index).toString() : filename.toString();
    }

    public static int currentIndex() {
        return currentIndex;
    }

    public static boolean isPlaying() {
        return playing;
    }

    public static String status() {
        return status;
    }

    /** Starts local playback of a track from the current snapshot. */
    public static void play(int index) {
        Playback playback;
        synchronized (LOCK) {
            List<Path> snapshot = tracks;
            if (index < 0 || index >= snapshot.size()) {
                status = snapshot.isEmpty() ? "No tracks available; reload the music library" : "Invalid track index: " + index;
                return;
            }

            cancelActivePlaybackLocked();
            currentIndex = index;
            Path path = snapshot.get(index);
            playback = new Playback(path, index);
            activePlayback = playback;
            playing = true;
            status = "Playing: " + displayName(path);
            playback.thread = new Thread(() -> playTrack(playback), "YNG music playback " + (index + 1));
            playback.thread.setDaemon(true);
            playback.thread.start();
        }
    }

    /** Stops the current track. */
    public static void stop() {
        synchronized (LOCK) {
            cancelActivePlaybackLocked();
            status = "Stopped";
        }
    }

    /** Advances to the next track, wrapping at the end of the library. */
    public static void next() {
        advance(1);
    }

    /** Moves to the previous track, wrapping at the beginning of the library. */
    public static void previous() {
        advance(-1);
    }

    private static void advance(int direction) {
        List<Path> snapshot = tracks;
        if (snapshot.isEmpty()) {
            synchronized (LOCK) {
                status = "No tracks available; reload the music library";
            }
            return;
        }
        int index = currentIndex;
        if (index < 0 || index >= snapshot.size()) {
            index = direction > 0 ? 0 : snapshot.size() - 1;
        } else {
            index = Math.floorMod(index + direction, snapshot.size());
        }
        play(index);
    }

    private static boolean isSupportedFile(Path path) {
        Path filename = path.getFileName();
        if (filename == null) return false;
        String name = filename.toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".ogg") || name.endsWith(".wav");
    }

    private static void playTrack(Playback playback) {
        try {
            if (isOgg(playback.path)) {
                playOgg(playback);
            } else {
                playJavaSound(playback);
            }
            finishPlayback(playback, "Finished: " + displayName(playback.path));
        } catch (IOException | UnsupportedAudioFileException | LineUnavailableException | RuntimeException e) {
            if (isCurrent(playback)) {
                String error = "Could not play " + displayName(playback.path) + ": " + messageOf(e);
                System.err.println("[YNG] " + error);
                finishPlayback(playback, error);
            } else {
                finishPlayback(playback, null);
            }
        }
    }

    private static void playOgg(Playback playback) throws IOException, LineUnavailableException {
        try (InputStream input = Files.newInputStream(playback.path);
             OggAudioStream audio = new OggAudioStream(input)) {
            AudioFormat format = audio.getFormat();
            SourceDataLine line = openLine(playback, format);
            try {
                ByteBuffer buffer;
                while (isCurrent(playback) && (buffer = audio.read(16_384)) != null) {
                    if (buffer.hasRemaining()) writeBuffer(playback, line, buffer);
                }
            } finally {
                detachAndCloseLine(playback, line);
            }
        }
    }

    private static void playJavaSound(Playback playback)
            throws IOException, UnsupportedAudioFileException, LineUnavailableException {
        try (AudioInputStream source = AudioSystem.getAudioInputStream(playback.path.toFile())) {
            AudioFormat sourceFormat = source.getFormat();
            int channels = sourceFormat.getChannels() > 0 ? sourceFormat.getChannels() : 2;
            float sampleRate = sourceFormat.getSampleRate() > 0 ? sourceFormat.getSampleRate() : 44_100.0f;
            AudioFormat pcmFormat = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, sampleRate, 16,
                    channels, channels * 2, sampleRate, false);

            AudioInputStream pcm = source;
            boolean converted = !isPcm16LittleEndian(sourceFormat);
            if (converted) pcm = AudioSystem.getAudioInputStream(pcmFormat, source);
            try {
                SourceDataLine line = openLine(playback, pcmFormat);
                try {
                    byte[] bytes = new byte[16_384];
                    int read;
                    while (isCurrent(playback) && (read = pcm.read(bytes, 0, bytes.length)) != -1) {
                        if (read > 0) writeBytes(playback, line, bytes, read);
                    }
                } finally {
                    detachAndCloseLine(playback, line);
                }
            } finally {
                if (converted) pcm.close();
            }
        }
    }

    private static boolean isPcm16LittleEndian(AudioFormat format) {
        return format.getEncoding().equals(AudioFormat.Encoding.PCM_SIGNED)
                && format.getSampleSizeInBits() == 16
                && !format.isBigEndian();
    }

    private static boolean isOgg(Path path) {
        return path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".ogg");
    }

    private static SourceDataLine openLine(Playback playback, AudioFormat format) throws LineUnavailableException {
        DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);
        SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info);
        try {
            line.open(format);
            synchronized (LOCK) {
                if (activePlayback != playback || playback.cancelled) {
                    line.close();
                    return line;
                }
                playback.line = line;
                line.start();
            }
            return line;
        } catch (LineUnavailableException | RuntimeException e) {
            line.close();
            throw e;
        }
    }

    private static void writeBuffer(Playback playback, SourceDataLine line, ByteBuffer buffer) {
        byte[] bytes = new byte[buffer.remaining()];
        buffer.get(bytes);
        writeBytes(playback, line, bytes, bytes.length);
    }

    private static void writeBytes(Playback playback, SourceDataLine line, byte[] bytes, int length) {
        int offset = 0;
        while (offset < length && isCurrent(playback)) {
            int written = line.write(bytes, offset, length - offset);
            if (written <= 0) break;
            offset += written;
        }
    }

    private static boolean isCurrent(Playback playback) {
        synchronized (LOCK) {
            return activePlayback == playback && !playback.cancelled;
        }
    }

    private static void detachAndCloseLine(Playback playback, SourceDataLine line) {
        synchronized (LOCK) {
            if (playback.line == line) playback.line = null;
        }
        line.stop();
        line.close();
    }

    private static void cancelActivePlaybackLocked() {
        Playback previous = activePlayback;
        if (previous != null) {
            previous.cancelled = true;
            SourceDataLine line = previous.line;
            previous.line = null;
            if (line != null) {
                line.stop();
                line.close();
            }
        }
        activePlayback = null;
        playing = false;
    }

    private static void finishPlayback(Playback playback, String finalStatus) {
        synchronized (LOCK) {
            if (activePlayback != playback) return;
            activePlayback = null;
            playback.cancelled = true;
            playing = false;
            if (finalStatus != null) status = finalStatus;
        }
    }

    private static String displayName(Path path) {
        Path filename = path.getFileName();
        return filename == null ? path.toString() : filename.toString();
    }

    private static String messageOf(Exception exception) {
        String message = exception.getMessage();
        return message == null || message.isBlank() ? exception.getClass().getSimpleName() : message;
    }

    private static final class Playback {
        private final Path path;
        @SuppressWarnings("unused")
        private final int index;
        private volatile boolean cancelled;
        private SourceDataLine line;
        private Thread thread;

        private Playback(Path path, int index) {
            this.path = path;
            this.index = index;
        }
    }
}
