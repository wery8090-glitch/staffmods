package com.yngstaff.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

class YngPanelScreen extends Screen {
    private static final int TEXT = 0xFFF1F5F9;
    private static final int MUTED = 0xFF94A3B8;
    private final String page;
    int musicPage;
    int rulePage;

    YngPanelScreen(String page) {
        super(YngUI.text("YNG STAFF CLIENT"));
        this.page = page;
    }

    private int panelTop() {
        return Math.max(10, (height - Math.min(height - 20, 620)) / 2);
    }

    private int panelWidth() {
        return Math.max(220, Math.min(width - 24, 900));
    }

    private int centeredWidth() {
        return Math.max(180, Math.min(width - 40, 460));
    }

    private int visibleMusicRows() {
        return Math.max(2, Math.min(6, (height - panelTop() - 220) / 29));
    }

    private int visibleRuleRows() {
        return Math.max(2, Math.min(6, (height - panelTop() - 220) / 29));
    }

    @Override
    protected void init() {
        clearChildren();
        int cx = width / 2;
        int top = panelTop();
        int footerY = height - 34;
        addButton("‹  MAIN MENU", cx - 86, footerY, 172, 22, () -> client.setScreen(new YngHomeScreen()));

        switch (page) {
            case "dashboard" -> {
                String[] labels = {"MUSIC PLAYER", "STAFF RULES", "PUNISHMENT HELPER", "BIND MANAGER", "CHECK ASSISTANT", "YNG FPV CAMERA", "EVIDENCE", "SETTINGS", "ABOUT"};
                String[] pages = {"music", "rules", "punishments", "binds", "check", "drone", "evidence", "settings", "about"};
                int cols = width < 300 ? 1 : 2;
                int gap = 12;
                int tileW = Math.min(310, (width - 48 - (cols - 1) * gap) / cols);
                int startX = cx - (cols * tileW + (cols - 1) * gap) / 2;
                int startY = top + 140;
                for (int i = 0; i < labels.length; i++) {
                    int col = i % cols, row = i / cols;
                    String dest = pages[i];
                    addButton(labels[i], startX + col * (tileW + gap), startY + row * 31, tileW, 26,
                            () -> client.setScreen(new YngPanelScreen(dest)));
                }
            }
            case "music" -> {
                int rows = visibleMusicRows();
                int pages = Math.max(1, (YngStaffClient.TRACKS.size() + rows - 1) / rows);
                int listTop = top + 126;
                int rowH = 27, rowGap = 4;
                int listW = panelWidth() - 44;
                int x = cx - listW / 2;
                for (int i = musicPage * rows; i < Math.min(musicPage * rows + rows, YngStaffClient.TRACKS.size()); i++) {
                    int index = i;
                    YngStaffClient.MusicTrack track = YngStaffClient.TRACKS.get(i);
                    String label = (i == YngStaffClient.currentTrack() ? "▶  " : "") + track.artist() + "  —  " + track.title();
                    addButton(label, x, listTop + (i - musicPage * rows) * (rowH + rowGap), listW, rowH,
                            () -> { YngStaffClient.playTrack(index); returnTo("music", musicPage, rulePage); });
                }
                int controlsY = height - 82;
                addButton("‹ PREV", cx - 145, controlsY, 88, 26, () -> { YngStaffClient.previousTrack(); returnTo("music", musicPage, rulePage); });
                String transport = YngStaffClient.currentTrack() < 0 ? "PLAY" : (YngStaffClient.paused() ? "RESTART" : "PAUSE");
                addButton(transport, cx - 47, controlsY, 94, 26, () -> { YngStaffClient.togglePause(); returnTo("music", musicPage, rulePage); });
                addButton("NEXT ›", cx + 57, controlsY, 88, 26, () -> { YngStaffClient.nextTrack(); returnTo("music", musicPage, rulePage); });
                addButton("SHUFFLE " + onOff(YngStaffClient.shuffle()), cx - 146, height - 50, 120, 22, () -> {
                    YngStaffClient.setShuffle(!YngStaffClient.shuffle()); returnTo("music", musicPage, rulePage);
                });
                addButton("REPEAT ONE " + onOff(YngStaffClient.repeat()), cx + 26, height - 50, 120, 22, () -> {
                    YngStaffClient.setRepeat(!YngStaffClient.repeat()); returnTo("music", musicPage, rulePage);
                });
                addButton("‹", 14, height - 50, 32, 22, () -> { musicPage = Math.max(0, musicPage - 1); returnTo("music", musicPage, rulePage); });
                addButton("›", width - 46, height - 50, 32, 22, () -> { musicPage = Math.min(pages - 1, musicPage + 1); returnTo("music", musicPage, rulePage); });
            }
            case "rules" -> {
                int rows = visibleRuleRows();
                int pages = Math.max(1, (YngStaffClient.RULES.size() + rows - 1) / rows);
                addButton("‹ PREVIOUS", cx - 128, height - 66, 112, 22, () -> { rulePage = Math.max(0, rulePage - 1); returnTo("rules", musicPage, rulePage); });
                addButton("NEXT ›", cx + 16, height - 66, 112, 22, () -> { rulePage = Math.min(pages - 1, rulePage + 1); returnTo("rules", musicPage, rulePage); });
            }
            case "punishments" -> {
                int w = centeredWidth(), x = cx - w / 2;
                addButton("OPEN STAFF RULES", x, top + 164, w, 27,
                        () -> client.setScreen(new YngPanelScreen("rules")));
                addButton("COPY TEMP-BAN EXAMPLE", x, top + 199, w, 27,
                        () -> YngStaffClient.copyToClipboard("/tempban {nick} 30d 5.2"));
            }
            case "binds" -> {
                int w = centeredWidth();
                addButton("COPY CURRENT BIND LIST", cx - w / 2, top + 198, w, 28, () -> YngStaffClient.copyToClipboard(
                        "Right Shift — YNG panel\nПКМ по игроку — player actions\nF6 /gm 3\nF7 /vanish\nF8 /god\nF9 /cmask\nF10 /check stop\nF11 /grim profile\nF12 — show player names"));
            }
            case "check" -> {
                int w = centeredWidth(), x = cx - w / 2;
                addButton("COPY /check {nick}", x, top + 154, w, 26, () -> YngStaffClient.copyToClipboard("/check {nick}"));
                addButton("COPY /check stop", x, top + 188, w, 26, () -> YngStaffClient.copyToClipboard("/check stop"));
                addButton("COPY /check addtime {time}", x, top + 222, w, 26, () -> YngStaffClient.copyToClipboard("/check addtime {time}"));
            }
            case "drone" -> {
                int w = centeredWidth();
                addButton("ЗАПУСТИТЬ / ПОСАДИТЬ YNG FPV", cx - w / 2, top + 246, w, 28,
                        () -> FpvController.toggle(client));
            }
            case "settings" -> {
                int w = centeredWidth(), x = cx - w / 2;
                int gap = 8, buttonW = (w - gap) / 2;
                String[] labels = {
                        "MUSIC HUD " + onOff(YngConfig.getBoolean("music.hud", true)),
                        "SCALE −", "SCALE +", "X −", "X +", "Y −", "Y +", "RESET",
                        "PLAYER NAMES " + onOff(YngConfig.getBoolean("staff.show_player_names", true)),
                        "THEME · " + YngTheme.current().label()
                    };
                    Runnable[] actions = {
                        () -> toggle("music.hud", true),
                        () -> adjustInt("music.hud.scale", 100, 70, 150, -10),
                        () -> adjustInt("music.hud.scale", 100, 70, 150, 10),
                        () -> adjustInt("music.hud.x", 10, 0, 10000, -20),
                        () -> adjustInt("music.hud.x", 10, 0, 10000, 20),
                        () -> adjustInt("music.hud.y", 10, 0, 10000, -20),
                        () -> adjustInt("music.hud.y", 10, 0, 10000, 20),
                        () -> {
                            YngConfig.setBoolean("music.hud", true);
                            YngConfig.setInt("music.hud.x", 10, 0, 10000);
                            YngConfig.setInt("music.hud.y", 10, 0, 10000);
                            YngConfig.setInt("music.hud.scale", 100, 70, 150);
                            returnTo("settings", 0, 0);
                        },
                        () -> toggle("staff.show_player_names", true),
                        () -> { YngTheme.next(); returnTo("settings", 0, 0); }
                    };
                for (int i = 0; i < labels.length; i++) {
                    int col = i % 2, row = i / 2;
                    addButton(labels[i], x + col * (buttonW + gap), top + 132 + row * 32, buttonW, 26, actions[i]);
                }
            }
            case "evidence" -> {
                int w = centeredWidth();
                addButton("OPEN EVIDENCE FOLDER", cx - w / 2, top + 220, w, 27, this::openEvidenceFolder);
            }
            case "about" -> {
                int w = centeredWidth();
                addButton("TELEGRAM  ·  @NEWGRIM", cx - w / 2, top + 220, w, 27,
                        () -> YngStaffClient.openUrl("https://t.me/newgrim"));
            }
            default -> { }
        }
    }

    private String onOff(boolean enabled) { return enabled ? "ON" : "OFF"; }

    private void toggle(String key, boolean fallback) {
        YngConfig.setBoolean(key, !YngConfig.getBoolean(key, fallback));
        returnTo("settings", 0, 0);
    }

    private void adjustInt(String key, int fallback, int min, int max, int delta) {
        YngConfig.setInt(key, YngConfig.getInt(key, fallback, min, max) + delta, min, max);
        returnTo("settings", 0, 0);
    }

    private void returnTo(String target, int music, int rules) {
        YngPanelScreen next = new YngPanelScreenWithPage(target, music, rules);
        client.setScreen(next);
    }

    private void openEvidenceFolder() {
        try {
            Path folder = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("YNG-Staff").resolve("Evidence");
            Files.createDirectories(folder);
            net.minecraft.util.Util.getOperatingSystem().open(folder.toFile());
        } catch (Exception e) {
            System.err.println("[YNG] Could not open evidence folder: " + e.getMessage());
        }
    }

    private void addButton(String label, int x, int y, int w, int h, Runnable action) {
        int maxText = Math.max(18, w - 28);
        String trimmed = YngUI.trim(MinecraftClient.getInstance().textRenderer, label, maxText);
        if (!trimmed.equals(label) && maxText > 12) trimmed = YngUI.trim(MinecraftClient.getInstance().textRenderer, label, maxText - 8);
        addDrawableChild(new YngActionButton(x, y, w, h, YngUI.text(trimmed), YngTheme.accent(), action));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int cx = width / 2;
        int panelW = panelWidth();
        int panelH = Math.min(height - 20, 620);
        int left = cx - panelW / 2;
        int top = (height - panelH) / 2;
        int bottom = top + panelH;

        context.fill(0, 0, width, height, YngUI.BACKDROP);
        context.fill(left + 4, top + 5, left + panelW + 4, bottom + 5, 0x66000000);
        context.fill(left, top, left + panelW, bottom, YngUI.PANEL);
        context.fill(left, top, left + panelW, top + 2, YngTheme.accent());
        context.fill(left + 18, top + 91, left + panelW - 18, top + 92, YngTheme.glow());

        context.drawText(textRenderer, YngUI.text("YNG"), left + 22, top + 17, YngTheme.accent(), true);
        context.drawText(textRenderer, YngUI.text("STAFF CLIENT"), left + 62, top + 18, TEXT, true);
        context.drawText(textRenderer, YngUI.text("DEVELOPED BY POZETIV  ·  FUNSIDE"), left + 22, top + 47, MUTED, false);
        String heading = switch (page) {
            case "dashboard" -> "STAFF DASHBOARD";
            case "music" -> "MUSIC LIBRARY";
            case "rules" -> "CAKEWORLD RULES";
            case "punishments" -> "PUNISHMENT HELPER";
            case "binds" -> "BIND MANAGER";
            case "check" -> "CHECK ASSISTANT";
            case "drone" -> "DRONE MODE STATUS";
            case "evidence" -> "EVIDENCE";
            case "settings" -> "SETTINGS";
            default -> "ABOUT YNG";
        };
        context.drawText(textRenderer, YngUI.text(heading), left + 22, top + 70, TEXT, true);
        drawPage(context, cx, left, top, panelW);

        context.fill(left + 18, bottom - 45, left + panelW - 18, bottom - 44, 0x4438BDF8);
        context.drawText(textRenderer, YngUI.text("YNG DEVELOPMENT"), left + 22, bottom - 31, MUTED, false);
        super.render(context, mouseX, mouseY, delta);
    }

    private void drawPage(DrawContext context, int cx, int left, int top, int panelW) {
        switch (page) {
            case "dashboard" -> {
                drawCenteredFit(context, "STAFF DASHBOARD  ·  " + currentPlayerName(), cx, top + 109, panelW - 40, TEXT);
                drawCenteredFit(context, "Minecraft " + MinecraftClient.getInstance().getGameVersion() + "    /    " + YngStaffClient.TRACKS.size() + " bundled tracks", cx, top + 126, panelW - 40, MUTED);
            }
            case "music" -> {
                int current = YngStaffClient.currentTrack();
                String playing = current >= 0 && current < YngStaffClient.TRACKS.size()
                        ? YngStaffClient.TRACKS.get(current).artist() + "  —  " + YngStaffClient.TRACKS.get(current).title()
                        : "Choose a track to begin";
                drawCenteredFit(context, playing, cx, top + 106, panelW - 44, TEXT);
                int rows = visibleMusicRows();
                drawCenteredFit(context, "PAGE " + (musicPage + 1) + "  /  " + Math.max(1, (YngStaffClient.TRACKS.size() + rows - 1) / rows), cx, height - 66, panelW - 40, MUTED);
            }
            case "rules" -> {
                int rows = visibleRuleRows();
                int start = rulePage * rows;
                int lineW = panelW - 48;
                for (int i = start; i < Math.min(start + rows, YngStaffClient.RULES.size()); i++) {
                    String text = fit(YngStaffClient.RULES.get(i), lineW);
                    int y = top + 122 + (i - start) * 30;
                    context.fill(left + 20, y - 4, left + panelW - 20, y + 19, YngTheme.glow());
                    context.drawText(textRenderer, YngUI.text(text), left + 30, y, TEXT, false);
                }
                drawCenteredFit(context, "PRELIMINARY LIST · VERIFY AGAINST CURRENT OFFICIAL RULES", cx, height - 88, panelW - 42, MUTED);
            }
            case "punishments" -> drawLines(context, cx, top + 120, panelW - 48, List.of(
                    "The BAN example is the only syntax supplied in the brief.",
                    "MUTE syntax must be verified with CakeWorld before entry.",
                    "A chat click identifies a player; it does not prove a rule violation."
            ));
            case "binds" -> drawLines(context, cx, top + 125, panelW - 48, List.of(
                    "EXAMPLE BINDS FROM THE SPECIFICATION",
                    "F6 /gm 3   ·   F7 /vanish   ·   F8 /god   ·   F9 /cmask",
                    "F10 /check stop   ·   F11 /grim profile",
                    "Copy only in this build; no key-triggered commands are registered."
            ));
            case "check" -> drawLines(context, cx, top + 122, panelW - 48, List.of(
                    "STAFF-LED CHECK TEMPLATES", "/check {nick}", "/check addtime {time}", "/check stop",
                    "No file collection or remote device control is performed."
            ));
            case "drone" -> drawLines(context, cx, top + 122, panelW - 48, List.of(
                    "YNG FPV CAMERA · ЛОКАЛЬНЫЙ РЕЖИМ", 
                    "Камера и полёт видны только на этом клиенте.",
                    "Серверной сущности дрона и сетевых команд дрона нет.",
                    "Запуск/посадка: клавиша V или кнопка выше."
            ));
            case "evidence" -> drawLines(context, cx, top + 128, panelW - 48, List.of(
                    ".minecraft/YNG-Staff/Evidence/",
                    "This page opens the folder; automatic screenshot capture is not enabled.",
                    "Server confirmation is never fabricated."
            ));
            case "settings" -> {
                drawCenteredFit(context, "Saved settings · HUD layout and player name tags", cx, top + 104, panelW - 48, MUTED);
                drawCenteredFit(context, "SCALE " + YngConfig.getInt("music.hud.scale", 100, 70, 150) + "%   ·   X "
                        + YngConfig.getInt("music.hud.x", 10, 0, 10000) + "   ·   Y "
                        + YngConfig.getInt("music.hud.y", 10, 0, 10000), cx, top + 118, panelW - 48, TEXT);
            }
            case "about" -> drawLines(context, cx, top + 132, panelW - 48, List.of(
                    "YNG STAFF CLIENT   ·   YNG DEVELOPMENT",
                    "DEVELOPED BY POZETIV   ·   MINECRAFT: FUNSIDE",
                    "TELEGRAM: @NEWGRIM",
                    "Client-side companion for authorized CakeWorld staff."
            ));
            default -> { }
        }
    }

    private void drawLines(DrawContext context, int cx, int y, int maxWidth, List<String> lines) {
        int lineY = y;
        for (String line : lines) {
            String fitted = fit(line, maxWidth);
            context.drawCenteredTextWithShadow(textRenderer, YngUI.text(fitted), cx, lineY, TEXT);
            lineY += 24;
        }
    }

    private void drawCenteredFit(DrawContext context, String text, int cx, int y, int maxWidth, int color) {
        context.drawCenteredTextWithShadow(textRenderer, YngUI.text(fit(text, maxWidth)), cx, y, color);
    }

    private String fit(String text, int maxWidth) {
        if (YngUI.width(textRenderer, text) <= maxWidth) return text;
        return YngUI.trim(textRenderer, text, maxWidth);
    }

    private String currentPlayerName() {
        return MinecraftClient.getInstance().getSession().getUsername();
    }

    private static final class YngPanelScreenWithPage extends YngPanelScreen {
        YngPanelScreenWithPage(String page, int musicPage, int rulePage) {
            super(page);
            this.musicPage = musicPage;
            this.rulePage = rulePage;
        }
    }
}
