package com.yngstaff.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import com.yngstaff.client.mixin.ScreenAccessor;
import com.yngstaff.client.ui.YngPlayerContextScreen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class YngStaffClient implements ClientModInitializer {
    public static final String MOD_ID = "yngstaff";
    public static final List<MusicTrack> TRACKS = new ArrayList<>();
    public static final List<String> RULES = List.of(
            "3.1 — Флуд и спам — мут 1 час",
            "3.2 — Обход мута — бан 2 часа",
            "3.3 — Капс — мут 1 час",
            "3.4 — Оскорбления игроков — мут 2 часа",
            "3.5 — Оскорбление родных — мут 6 часов",
            "3.6 — Клевета — мут 3 часа",
            "3.7 — Оскорбление администрации — на усмотрение администратора",
            "3.8 — Призывы к суициду — мут 1 день",
            "3.9 — Разжигание розни и запрещённая символика — бан/мут 10 дней",
            "4.1 — Оскорбление проекта — мут 1 день",
            "4.2 — Дезинформация — мут 1 день",
            "4.3 — Реклама сторонних проектов — бан/мут навсегда",
            "5.2 — Запрещённое стороннее ПО — бан 30 дней",
            "5.3 — Совместная игра с заблокированным читером — бан 14 дней",
            "5.4 — Лаг-машины — бан от 3 дней",
            "5.5 — Злоупотребление /spec — бан 1 час",
            "5.6 — Нарушение правил варпов — бан 6 часов",
            "5.7 — Запрещённые ловушки — бан 6 часов + снос ловушки"
    );

    private static final List<SoundEvent> SOUND_EVENTS = new ArrayList<>();
    private static Object keyBindingCategory;
    private static KeyBinding openDashboard;
    private static KeyBinding openTargetActions;
    private static KeyBinding showPlayerNames;
    private static KeyBinding toggleFpv;
    private static final List<KeyBinding> staffCommandBinds = new ArrayList<>();
    private static final List<String> staffCommands = List.of("gm 3", "vanish", "god", "cmask", "check stop", "grim profile");
    private static final int[] staffDefaultKeys = {GLFW.GLFW_KEY_F6, GLFW.GLFW_KEY_F7, GLFW.GLFW_KEY_F8,
            GLFW.GLFW_KEY_F9, GLFW.GLFW_KEY_F10, GLFW.GLFW_KEY_F11};
    private static int currentTrack = -1;
    private static boolean shuffle;
    private static boolean repeat;
    private static boolean paused;
    private static SoundInstance currentSound;
    private static int playbackAge;

    @Override
    public void onInitializeClient() {
        YngConfig.load();
        loadLibraryAndRegisterSounds();
        ExternalMusicLibrary.reload();
        openDashboard = registerBinding("key.yngstaff.open_dashboard", GLFW.GLFW_KEY_RIGHT_SHIFT);
        openTargetActions = registerBinding("key.yngstaff.open_target_actions", GLFW.GLFW_KEY_UNKNOWN);
        showPlayerNames = registerBinding("key.yngstaff.toggle_player_names", GLFW.GLFW_KEY_F12);
        toggleFpv = registerBinding("key.yngstaff.toggle_fpv", GLFW.GLFW_KEY_V);
        for (int i = 0; i < staffCommands.size(); i++) {
            staffCommandBinds.add(registerBinding("key.yngstaff.staff_command_" + (i + 1), staffDefaultKeys[i]));
        }

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openDashboard.wasPressed()) client.setScreen(new YngClickGuiScreen());
            while (toggleFpv.wasPressed()) FpvController.toggle(client);
            FpvController.tick(client);
            while (openTargetActions.wasPressed()) {
                if (client.currentScreen == null && client.crosshairTarget instanceof EntityHitResult hit
                        && hit.getEntity() instanceof PlayerEntity target && target != client.player) {
                    client.setScreen(new YngPlayerContextScreen(null, target.getName().getString(), "Игрок под прицелом"));
                }
            }
            while (showPlayerNames.wasPressed()) {
                boolean enabled = !YngConfig.getBoolean("staff.show_player_names", true);
                YngConfig.setBoolean("staff.show_player_names", enabled);
                if (client.player != null) client.player.sendMessage(YngUI.text("YNG: ники игроков " + (enabled ? "включены" : "выключены")), true);
            }
            for (int i = 0; i < staffCommandBinds.size(); i++) {
                while (staffCommandBinds.get(i).wasPressed()) sendStaffCommand(client, staffCommands.get(i));
            }
            if (currentSound != null && currentTrack >= 0 && !paused) {
                if (playbackAge++ > 40 && !client.getSoundManager().isPlaying(currentSound)) {
                    if (repeat) playTrack(currentTrack);
                    else { currentTrack = -1; currentSound = null; }
                }
            }
        });
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (hand != Hand.MAIN_HAND || !(entity instanceof PlayerEntity target) || target == player) return ActionResult.PASS;
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.currentScreen != null) return ActionResult.PASS;
            client.setScreen(new YngPlayerContextScreen(null, target.getName().getString(), "Открыто ПКМ по игроку"));
            return ActionResult.FAIL;
        });
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof TitleScreen) {
                ((ScreenAccessor) screen).yng$addDrawableChild(new YngActionButton(8, 8, 124, 24,
                        YngUI.text("YNG STAFF"), YngTheme.accent(),
                        () -> client.setScreen(new YngClickGuiScreen())));
            }
        });
        HudRenderCallback.EVENT.register((context, tickCounter) -> renderHud(context));

    }

    private static void renderHud(net.minecraft.client.gui.DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;
        int accent = YngTheme.accent();

        if (YngConfig.getBoolean("watermark.enabled", true)) {
            String watermark = YngConfig.getString("watermark.text", "YNG STAFF");
            int width = Math.max(74, YngUI.width(client.textRenderer, watermark) + 24);
            context.fill(8, 8, 8 + width, 29, 0xC90A1018);
            context.fill(8, 8, 10, 29, accent);
            context.fill(10, 8, 8 + width, 9, YngTheme.soft());
            context.drawText(client.textRenderer, YngUI.text(watermark), 16, 15, 0xFFF1F5F9, true);
        }

        if (FpvController.isActive()) {
            int cx = client.getWindow().getScaledWidth() / 2;
            int cy = client.getWindow().getScaledHeight() / 2;
            context.fill(cx - 12, cy, cx - 4, cy + 1, accent);
            context.fill(cx + 4, cy, cx + 12, cy + 1, accent);
            context.fill(cx, cy - 12, cx + 1, cy - 4, accent);
            context.fill(cx, cy + 4, cx + 1, cy + 12, accent);
            String label = String.format(java.util.Locale.ROOT, "FPV  ·  %.1fm  ·  V: LAND",
                    FpvController.position().distanceTo(client.player.getEyePos()));
            context.drawCenteredTextWithShadow(client.textRenderer, YngUI.text(label), cx, cy + 20, accent);
            context.drawText(client.textRenderer, YngUI.text("WASD · SPACE/SHIFT · MOUSE"), 10,
                    client.getWindow().getScaledHeight() - 18, 0xFFCBD5E1, false);
        }

        if (currentTrack < 0 || paused || !YngConfig.getBoolean("music.hud", true)) return;
        MusicTrack track = TRACKS.get(currentTrack);
        String title = YngUI.trim(client.textRenderer, "♪ " + track.title(), 196);
        String artist = YngUI.trim(client.textRenderer, track.artist(), 196);
        int cardW = Math.max(142, Math.min(220, Math.max(YngUI.width(client.textRenderer, title), YngUI.width(client.textRenderer, artist)) + 22));
        float scale = YngConfig.getInt("music.hud.scale", 100, 70, 150) / 100.0f;
        int x = YngConfig.getInt("music.hud.x", 10, 0, 10000);
        int y = YngConfig.getInt("music.hud.y", 40, 0, 10000);
        x = Math.min(x, Math.max(0, client.getWindow().getScaledWidth() - (int) Math.ceil(cardW * scale)));
        y = Math.min(y, Math.max(0, client.getWindow().getScaledHeight() - (int) Math.ceil(38 * scale)));
        context.getMatrices().pushMatrix();
        context.getMatrices().translate((float) x, (float) y);
        context.getMatrices().scale(scale, scale);
        context.fill(0, 0, cardW, 38, 0xE6101725);
        context.fill(0, 0, 2, 38, accent);
        context.fill(2, 0, cardW, 1, YngTheme.soft());
        context.drawText(client.textRenderer, YngUI.text(title), 10, 6, 0xFFF1F5F9, false);
        context.drawText(client.textRenderer, YngUI.text(artist), 10, 21, 0xFF94A3B8, false);
        context.getMatrices().popMatrix();
    }

    private static synchronized KeyBinding registerBinding(String translationKey, int defaultKey) {
        try {
            for (Constructor<?> constructor : KeyBinding.class.getDeclaredConstructors()) {
                Class<?>[] parameters = constructor.getParameterTypes();
                if (parameters.length != 4 || parameters[0] != String.class
                        || parameters[1] != InputUtil.Type.class || parameters[2] != int.class) continue;
                Object category = keyBindingCategory;
                if (category == null) {
                    if (parameters[3] == String.class) {
                        category = "category.yngstaff";
                    } else {
                        Method factory = null;
                        for (Method method : parameters[3].getDeclaredMethods()) {
                            if (java.lang.reflect.Modifier.isStatic(method.getModifiers())
                                    && parameters[3].isAssignableFrom(method.getReturnType())
                                    && method.getParameterCount() == 1
                                    && method.getParameterTypes()[0] == Identifier.class) {
                                factory = method;
                                break;
                            }
                        }
                        if (factory == null) continue;
                        factory.setAccessible(true);
                        category = factory.invoke(null, Identifier.of("yngstaff", "main"));
                    }
                    keyBindingCategory = category;
                }
                constructor.setAccessible(true);
                KeyBinding binding = (KeyBinding) constructor.newInstance(
                        translationKey, InputUtil.Type.KEYSYM, defaultKey, category);
                return KeyBindingHelper.registerKeyBinding(binding);
            }
        } catch (Exception e) {
            throw new IllegalStateException("Could not register YNG key binding " + translationKey, e);
        }
        throw new IllegalStateException("No supported Minecraft key-binding constructor was found");
    }

    private static void sendStaffCommand(MinecraftClient client, String command) {
        if (client.player != null && client.getNetworkHandler() != null) {
            client.player.networkHandler.sendChatCommand(command);
        }
    }

    public static boolean showPlayerNames() {
        return YngConfig.getBoolean("staff.show_player_names", true);
    }

    private static void loadLibraryAndRegisterSounds() {
        try (InputStream stream = YngStaffClient.class.getResourceAsStream("/data/yngstaff/music-library.json")) {
            if (stream == null) throw new IllegalStateException("Embedded music library is missing");
            JsonArray entries = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonArray();
            for (JsonElement element : entries) {
                JsonObject entry = element.getAsJsonObject();
                String id = entry.get("id").getAsString();
                Identifier soundId = Identifier.of(MOD_ID, "music/" + id);
                SoundEvent event = Registry.register(Registries.SOUND_EVENT, soundId, SoundEvent.of(soundId));
                SOUND_EVENTS.add(event);
                TRACKS.add(new MusicTrack(id, entry.get("file").getAsString(),
                        entry.get("artist").getAsString(), entry.get("title").getAsString(),
                        entry.get("coverMatched").getAsBoolean()));
            }
        } catch (Exception e) {
            System.err.println("[YNG] Could not load the bundled track library: " + e.getMessage());
        }
    }

    public static void playTrack(int index) {
        if (TRACKS.isEmpty()) return;
        currentTrack = Math.floorMod(index, TRACKS.size());
        MinecraftClient client = MinecraftClient.getInstance();
        if (currentSound != null) client.getSoundManager().stop(currentSound);
        currentSound = PositionedSoundInstance.music(SOUND_EVENTS.get(currentTrack));
        playbackAge = 0;
        client.getSoundManager().play(currentSound);
        paused = false;
    }

    public static void togglePause() {
        if (currentTrack < 0) {
            playTrack(0);
            return;
        }
        if (paused) {
            playTrack(currentTrack);
        } else {
            if (currentSound != null) MinecraftClient.getInstance().getSoundManager().stop(currentSound);
            paused = true;
        }
    }

    public static void nextTrack() {
        if (TRACKS.isEmpty()) return;
        int next = shuffle ? (int) (Math.random() * TRACKS.size()) : currentTrack + 1;
        playTrack(next < 0 ? 0 : next);
    }

    public static void previousTrack() {
        if (TRACKS.isEmpty()) return;
        playTrack(currentTrack <= 0 ? TRACKS.size() - 1 : currentTrack - 1);
    }

    public static void stopMusic() {
        if (currentSound != null) MinecraftClient.getInstance().getSoundManager().stop(currentSound);
        paused = true;
    }

    public static int currentTrack() { return currentTrack; }
    public static boolean paused() { return paused; }
    public static boolean shuffle() { return shuffle; }
    public static boolean repeat() { return repeat; }
    public static void setShuffle(boolean value) { shuffle = value; }
    public static void setRepeat(boolean value) { repeat = value; }
    public static void copyToClipboard(String value) { MinecraftClient.getInstance().keyboard.setClipboard(value); }
    public static void openUrl(String url) { Util.getOperatingSystem().open(url); }

    public record MusicTrack(String id, String sourceFile, String artist, String title, boolean hasCover) {}
}
