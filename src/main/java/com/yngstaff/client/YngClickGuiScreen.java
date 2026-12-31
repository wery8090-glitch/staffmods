package com.yngstaff.client;

import com.yngstaff.client.ui.YngPlayerContextScreen;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** YNG-owned ClickGUI, adapted to Minecraft's Yarn client API. */
final class YngClickGuiScreen extends Screen {
    private static final List<String> PAGES = List.of("HOME", "STAFF", "FPV", "VISUAL", "MUSIC", "SETTINGS");
    private static String rememberedPage = "HOME";

    private String page = rememberedPage;
    private String search = "";
    private boolean searchFocused;
    private boolean watermarkFocused;
    private int musicScroll;
    private final List<Hit> hits = new ArrayList<>();

    YngClickGuiScreen() {
        super(YngUI.text("YNG STAFF · ClickGUI"));
    }

    private Layout layout() {
        int panelW = Math.max(1, Math.min(770, width - 24));
        int panelH = Math.max(1, Math.min(450, height - 24));
        int left = (width - panelW) / 2;
        int top = (height - panelH) / 2;
        int sidebar = Math.max(1, Math.min(148, panelW / 3));
        int mainX = left + sidebar + 18;
        int mainW = Math.max(1, left + panelW - mainX - 16);
        return new Layout(left, top, panelW, panelH, sidebar, mainX, mainW);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        Layout l = layout();
        hits.clear();
        YngTheme.Theme theme = YngTheme.current();
        int accent = theme.accent();
        int panelBottom = l.top + l.height;

        context.fill(0, 0, width, height, YngUI.BACKDROP);
        for (int i = 5; i > 0; i--) {
            int spread = i * 3;
            context.fill(l.left - spread, l.top - spread + 4,
                    l.left + l.width + spread, panelBottom + spread, 0x07000000);
        }
        context.fill(l.left, l.top, l.left + l.width, panelBottom, YngTheme.panel());
        context.fill(l.left, l.top, l.left + l.sidebar, panelBottom, 0xFC0D0E10);
        context.fill(l.left + l.sidebar, l.top + 12, l.left + l.sidebar + 1, panelBottom - 12, YngTheme.border());
        context.fill(l.left, l.top, l.left + l.width, l.top + 2, accent);

        drawSidebar(context, l, mouseX, mouseY, accent);
        drawHeader(context, l, mouseX, mouseY, accent);
        drawPage(context, l, mouseX, mouseY, accent);

        context.fill(l.left + 15, panelBottom - 27, l.left + l.width - 15, panelBottom - 26, 0x44252A34);
        draw(context, "YNG STAFF · 1.2.0", l.left + 16, panelBottom - 17, 6, 0xFF77808F, false);
        String help = searchFocused ? "Type to search · Enter/Esc to finish" : "Right Shift · Close";
        drawRight(context, help, l.left + l.width - 14, panelBottom - 17, 6, 0xFF77808F);
        super.render(context, mouseX, mouseY, delta);
    }

    private void drawSidebar(DrawContext context, Layout l, int mx, int my, int accent) {
        int x = l.left + 12;
        draw(context, "YNG", x + 2, l.top + 22, 12, accent, true);
        draw(context, "STAFF CLIENT", x + 34, l.top + 23, 7, 0xFFF1F5F9, true);
        draw(context, "CLICK GUI", x + 34, l.top + 35, 6, 0xFF7D8798, false);
        int y0 = l.top + 62;
        for (int i = 0; i < PAGES.size(); i++) {
            String item = PAGES.get(i);
            int y = y0 + i * 29;
            boolean selected = page.equals(item);
            boolean hover = inside(mx, my, x, y, l.sidebar - 24, 24);
            if (selected || hover) {
                context.fill(x, y, x + l.sidebar - 24, y + 24, selected ? 0xFF171B23 : 0xFF12151B);
                if (selected) context.fill(x, y + 5, x + 2, y + 19, accent);
            }
            draw(context, icon(item), x + 8, y + 8, 7, selected ? accent : 0xFF747D8B, true);
            draw(context, item, x + 24, y + 8, 7, selected ? 0xFFF1F5F9 : 0xFF9AA3B1, selected);
            addHit(x, y, l.sidebar - 24, 24, () -> select(item));
        }
        draw(context, "YNG DEVELOPMENT", x + 2, l.top + l.height - 44, 5, 0xFF646D7A, true);
        draw(context, "CLIENT · LOCAL", x + 2, l.top + l.height - 32, 5, 0xFF646D7A, false);
    }

    private void drawHeader(DrawContext context, Layout l, int mx, int my, int accent) {
        String subtitle = switch (page) {
            case "STAFF" -> "Quick access to staff tools and player actions";
            case "FPV" -> "Local FPV camera · no server-side drone entity";
            case "VISUAL" -> "Tags, watermark, and HUD appearance";
            case "MUSIC" -> "Bundled playlist and your local music folder";
            case "SETTINGS" -> "Personalize your YNG client";
            default -> "YNG staff tools · client-side controls";
        };
        draw(context, page, l.mainX, l.top + 20, 12, 0xFFF1F5F9, true);
        draw(context, subtitle, l.mainX, l.top + 37, 6, 0xFF8791A0, false);

        int sw = Math.min(150, Math.max(1, l.mainW / 2));
        int sx = l.mainX + l.mainW - sw;
        int sy = l.top + 14;
        context.fill(sx, sy, sx + sw, sy + 22, searchFocused ? YngUI.SURFACE_HOVER : YngUI.SURFACE);
        context.fill(sx, sy, sx + 1, sy + 22, searchFocused ? accent : 0xFF343944);
        String shown = search.isEmpty() ? "Search modules" : search;
        if (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0) shown += "_";
        shown = YngUI.trim(textRenderer, shown, sw - 15);
        draw(context, shown, sx + 7, sy + 8, 6, search.isEmpty() ? YngUI.SUBTLE : YngUI.TEXT, false);
        addHit(sx, sy, sw, 22, () -> {
            searchFocused = true;
            watermarkFocused = false;
        });
        context.fill(l.mainX, l.top + 49, l.mainX + l.mainW, l.top + 50, YngTheme.border());
    }

    private void drawPage(DrawContext context, Layout l, int mx, int my, int accent) {
        int top = l.top + 63;
        int gap = 10;
        int cols = l.mainW >= 350 ? 2 : 1;
        int cardW = (l.mainW - gap * (cols - 1)) / cols;
        switch (page) {
            case "STAFF" -> drawStaff(context, l, top, gap, cols, cardW, mx, my, accent);
            case "FPV" -> drawFpv(context, l, top, gap, cols, cardW, mx, my, accent);
            case "VISUAL" -> drawVisual(context, l, top, gap, cols, cardW, mx, my, accent);
            case "MUSIC" -> drawMusic(context, l, top, gap, cols, cardW, mx, my, accent);
            case "SETTINGS" -> drawSettings(context, l, top, gap, cols, cardW, mx, my, accent);
            default -> drawHome(context, l, top, gap, cols, cardW, mx, my, accent);
        }
    }

    private void drawHome(DrawContext c, Layout l, int top, int gap, int cols, int cw, int mx, int my, int accent) {
        int x0 = l.mainX;
        int h = 72;
        card(c, x0, top, cw, h, "FPV CAMERA", "Local camera · V to take off / land", FpvController.isActive(), accent);
        addHit(x0, top, cw, h, () -> FpvController.toggle(client));
        card(c, x0 + cw + gap, top, cw, h, "PLAYER TAGS", "Toggle loaded player name tags", YngStaffClient.showPlayerNames(), accent);
        addHit(x0 + cw + gap, top, cw, h, this::toggleNames);
        int y2 = top + h + gap;
        card(c, x0, y2, cw, h, "YOUR MUSIC", "" + ExternalMusicLibrary.tracks().size() + " local tracks · OGG / WAV", ExternalMusicLibrary.isPlaying(), accent);
        addHit(x0, y2, cw, h, () -> select("MUSIC"));
        card(c, x0 + cw + gap, y2, cw, h, "THEME & WATERMARK", YngTheme.current().label() + " · " + watermarkText(), YngConfig.getBoolean("watermark.enabled", true), accent);
        addHit(x0 + cw + gap, y2, cw, h, () -> select("SETTINGS"));
        info(c, x0, y2 + h + 14, l.mainW, "Right Shift opens this ClickGUI · FPV uses a local camera only.", accent);
    }

    private void drawStaff(DrawContext c, Layout l, int top, int gap, int cols, int cw, int mx, int my, int accent) {
        int h = 72;
        card(c, l.mainX, top, cw, h, "STAFF RULES", "Browse the configured rule reference", false, accent);
        addHit(l.mainX, top, cw, h, () -> client.setScreen(new YngPanelScreen("rules")));
        card(c, l.mainX + cw + gap, top, cw, h, "MUTE PRESETS", "From a target's menu · confirm before send", false, accent);
        addHit(l.mainX + cw + gap, top, cw, h, () -> client.setScreen(new YngPanelScreen("rules")));
        int y2 = top + h + gap;
        card(c, l.mainX, y2, cw, h, "PLAYER NAMES", "F12 toggle · loaded players only", YngStaffClient.showPlayerNames(), accent);
        addHit(l.mainX, y2, cw, h, this::toggleNames);
        card(c, l.mainX + cw + gap, y2, cw, h, "STAFF BINDS", "F6–F11 are normal server commands", false, accent);
        addHit(l.mainX + cw + gap, y2, cw, h, () -> client.setScreen(new YngPanelScreen("binds")));
        info(c, l.mainX, y2 + h + 14, l.mainW, "Server command syntax and permissions are controlled by the server.", accent);
    }

    private void drawFpv(DrawContext c, Layout l, int top, int gap, int cols, int cw, int mx, int my, int accent) {
        int h = 72;
        card(c, l.mainX, top, cw, h, FpvController.isActive() ? "LAND FPV" : "TAKE OFF FPV",
                FpvController.isActive() ? "Local camera active · press V to land" : "V starts your local FPV camera",
                FpvController.isActive(), accent);
        addHit(l.mainX, top, cw, h, () -> FpvController.toggle(client));
        card(c, l.mainX + cw + gap, top, cw, h, "MOVE SPEED", "" + YngConfig.getInt("fpv.speed", 8, 1, 24) + " blocks/sec · use − / + below", false, accent);
        int y2 = top + h + gap;
        card(c, l.mainX, y2, cw, h, "SPEED −", "Reduce movement speed", false, accent);
        addHit(l.mainX, y2, cw, h, () -> adjust("fpv.speed", 8, 1, 24, -1));
        card(c, l.mainX + cw + gap, y2, cw, h, "SPEED +", "Increase movement speed", false, accent);
        addHit(l.mainX + cw + gap, y2, cw, h, () -> adjust("fpv.speed", 8, 1, 24, 1));
        int y3 = y2 + h + gap;
        card(c, l.mainX, y3, cw, h, "TETHER −", "Range " + YngConfig.getInt("fpv.range", 32, 8, 128) + " blocks", false, accent);
        addHit(l.mainX, y3, cw, h, () -> adjust("fpv.range", 32, 8, 128, -8));
        card(c, l.mainX + cw + gap, y3, cw, h, "TETHER +", "Extend local camera range", false, accent);
        addHit(l.mainX + cw + gap, y3, cw, h, () -> adjust("fpv.range", 32, 8, 128, 8));
        info(c, l.mainX, y3 + h + 7, l.mainW, "WASD · Space/Shift · mouse look · block collision", accent);
    }

    private void drawVisual(DrawContext c, Layout l, int top, int gap, int cols, int cw, int mx, int my, int accent) {
        int h = 72;
        card(c, l.mainX, top, cw, h, "PLAYER NAME TAGS", "Only entities the client already knows about", YngStaffClient.showPlayerNames(), accent);
        addHit(l.mainX, top, cw, h, this::toggleNames);
        card(c, l.mainX + cw + gap, top, cw, h, "WATERMARK", watermarkText(), YngConfig.getBoolean("watermark.enabled", true), accent);
        addHit(l.mainX + cw + gap, top, cw, h, () -> YngConfig.setBoolean("watermark.enabled", !YngConfig.getBoolean("watermark.enabled", true)));
        int y2 = top + h + gap;
        card(c, l.mainX, y2, cw, h, "MUSIC HUD", "Bundled YNG music player", YngConfig.getBoolean("music.hud", true), accent);
        addHit(l.mainX, y2, cw, h, () -> YngConfig.setBoolean("music.hud", !YngConfig.getBoolean("music.hud", true)));
        card(c, l.mainX + cw + gap, y2, cw, h, "THEME", YngTheme.current().label(), false, accent);
        addHit(l.mainX + cw + gap, y2, cw, h, YngTheme::next);
    }

    private void drawMusic(DrawContext c, Layout l, int top, int gap, int cols, int cw, int mx, int my, int accent) {
        int buttonH = 47;
        int x = l.mainX;
        card(c, x, top, cw, buttonH, "OPEN MUSIC FOLDER", "config/yngstaff/music/", false, accent);
        addHit(x, top, cw, buttonH, this::openMusicFolder);
        card(c, x + cw + gap, top, cw, buttonH, "RESCAN", ExternalMusicLibrary.status(), false, accent);
        addHit(x + cw + gap, top, cw, buttonH, ExternalMusicLibrary::reload);
        int controlsY = top + buttonH + 8;
        card(c, x, controlsY, cw, buttonH, "PREVIOUS", "Local playlist", false, accent);
        addHit(x, controlsY, cw, buttonH, ExternalMusicLibrary::previous);
        card(c, x + cw + gap, controlsY, cw, buttonH, ExternalMusicLibrary.isPlaying() ? "STOP" : "PLAY CURRENT",
                ExternalMusicLibrary.currentIndex() >= 0 ? ExternalMusicLibrary.title(ExternalMusicLibrary.currentIndex()) : "Select a local track", ExternalMusicLibrary.isPlaying(), accent);
        addHit(x + cw + gap, controlsY, cw, buttonH, () -> {
            if (ExternalMusicLibrary.isPlaying()) ExternalMusicLibrary.stop();
            else if (ExternalMusicLibrary.currentIndex() >= 0) ExternalMusicLibrary.play(ExternalMusicLibrary.currentIndex());
            else if (!ExternalMusicLibrary.tracks().isEmpty()) ExternalMusicLibrary.play(0);
        });
        int listY = controlsY + buttonH + 9;
        int rowH = 22;
        List<java.nio.file.Path> tracks = ExternalMusicLibrary.tracks();
        if (tracks.isEmpty()) {
            info(c, x, listY + 8, l.mainW, "Put .ogg or .wav files in the YNG music folder, then click RESCAN.", accent);
        } else {
            int rows = Math.max(1, Math.min(5, (l.top + l.height - 82 - listY) / rowH));
            musicScroll = Math.min(musicScroll, Math.max(0, tracks.size() - rows));
            for (int i = musicScroll; i < Math.min(tracks.size(), musicScroll + rows); i++) {
                int index = i;
                int y = listY + (i - musicScroll) * rowH;
                boolean playing = ExternalMusicLibrary.currentIndex() == i && ExternalMusicLibrary.isPlaying();
                c.fill(x, y, x + l.mainW, y + rowH - 2, playing ? YngTheme.soft() : 0xFF10141B);
                c.fill(x, y, x + 2, y + rowH - 2, playing ? accent : 0xFF242A35);
                String title = YngUI.trim(textRenderer, ExternalMusicLibrary.title(i), l.mainW - 30);
                draw(c, (playing ? "▶  " : "♪  ") + title, x + 9, y + 7, 6, playing ? accent : 0xFFD1D6DF, playing);
                addHit(x, y, l.mainW, rowH, () -> ExternalMusicLibrary.play(index));
            }
        }
        int builtInY = l.top + l.height - 82;
        card(c, x, builtInY, l.mainW, 44, "BUILT-IN YNG PLAYLIST", "Open the original bundled music player", false, accent);
        addHit(x, builtInY, l.mainW, 44, () -> client.setScreen(new YngPanelScreen("music")));
    }

    private void drawSettings(DrawContext c, Layout l, int top, int gap, int cols, int cw, int mx, int my, int accent) {
        int h = 72;
        card(c, l.mainX, top, cw, h, "COLOR THEME", YngTheme.current().label() + " · click to cycle", false, accent);
        addHit(l.mainX, top, cw, h, YngTheme::next);
        card(c, l.mainX + cw + gap, top, cw, h, "WATERMARK DISPLAY", "Toggle the on-screen YNG label", YngConfig.getBoolean("watermark.enabled", true), accent);
        addHit(l.mainX + cw + gap, top, cw, h, () -> YngConfig.setBoolean("watermark.enabled", !YngConfig.getBoolean("watermark.enabled", true)));

        int y2 = top + h + gap;
        int ew = Math.min(l.mainW, 340);
        c.fill(l.mainX, y2, l.mainX + ew, y2 + 52, watermarkFocused ? 0xFF181D27 : 0xFF11141B);
        c.fill(l.mainX, y2, l.mainX + 2, y2 + 52, watermarkFocused ? accent : 0xFF303641);
        draw(c, "EDIT WATERMARK TEXT", l.mainX + 10, y2 + 12, 6, 0xFF8D97A5, true);
        String value = watermarkText();
        if (watermarkFocused && (System.currentTimeMillis() / 500) % 2 == 0) value += "_";
        draw(c, YngUI.trim(textRenderer, value, ew - 22), l.mainX + 10, y2 + 31, 8, 0xFFF1F5F9, false);
        draw(c, "Click then type · Enter to save", l.mainX, y2 + 64, 6, 0xFF7D8795, false);
        addHit(l.mainX, y2, ew, 52, () -> {
            watermarkFocused = true;
            searchFocused = false;
        });

        int y3 = y2 + 88;
        card(c, l.mainX, y3, cw, 54, "THEMES", "Ocean · Violet · Crimson · Mint · Amber", false, accent);
        addHit(l.mainX, y3, cw, 54, YngTheme::next);
        card(c, l.mainX + cw + gap, y3, cw, 54, "CUSTOM MUSIC", "Open config/yngstaff/music", false, accent);
        addHit(l.mainX + cw + gap, y3, cw, 54, this::openMusicFolder);
    }

    private void card(DrawContext c, int x, int y, int w, int h, String title, String subtitle, boolean enabled, int accent) {
        int right = x + w;
        int bottom = y + h;
        c.fill(x, y, right, bottom, YngUI.SURFACE);
        c.fill(x, y, right, y + 1, YngTheme.border());
        c.fill(x, bottom - 1, right, bottom, YngTheme.border());
        c.fill(x, y, x + 1, bottom, YngTheme.border());
        c.fill(right - 1, y, right, bottom, YngTheme.border());
        c.fill(x, y, x + 2, bottom, enabled ? accent : 0xFF27282E);
        draw(c, title, x + 10, y + 16, 7, YngUI.TEXT, true);
        draw(c, YngUI.trim(textRenderer, subtitle == null ? "" : subtitle, Math.max(30, w - 20)), x + 10, y + 34, 6, YngUI.MUTED, false);
        int pillW = 35;
        int px = right - pillW - 8;
        int py = bottom - 17;
        c.fill(px, py, px + pillW, py + 10, enabled ? YngTheme.soft() : 0xFF1A1E26);
        drawCentered(c, enabled ? "ON" : "OPEN", px + pillW / 2, py + 2, 5, enabled ? accent : 0xFF8490A0, true);
    }

    private void info(DrawContext c, int x, int y, int w, String text, int accent) {
        c.fill(x, y, x + w, y + 30, YngUI.SURFACE);
        c.fill(x, y, x + 2, y + 30, accent);
        draw(c, YngUI.trim(textRenderer, text, Math.max(10, w - 16)), x + 9, y + 12, 6, YngUI.TEXT, false);
    }

    private void draw(DrawContext c, String text, int x, int y, int size, int color, boolean strong) {
        // Text is rendered at the native Minecraft scale; size is an alignment hint for the compact design.
        c.drawText(textRenderer, YngUI.text(text), x, y, color, strong);
    }

    private void drawRight(DrawContext c, String text, int right, int y, int size, int color) {
        draw(c, text, right - YngUI.width(textRenderer, text), y, size, color, false);
    }

    private void drawCentered(DrawContext c, String text, int cx, int y, int size, int color, boolean shadow) {
        c.drawCenteredTextWithShadow(textRenderer, YngUI.text(text), cx, y, color);
    }

    private void addHit(int x, int y, int w, int h, Runnable action) {
        hits.add(new Hit(x, y, w, h, action));
    }

    private static boolean inside(double x, double y, int bx, int by, int bw, int bh) {
        return x >= bx && x <= bx + bw && y >= by && y <= by + bh;
    }

    private static String icon(String page) {
        return switch (page) {
            case "HOME" -> "◆";
            case "STAFF" -> "S";
            case "FPV" -> "◉";
            case "VISUAL" -> "V";
            case "MUSIC" -> "♪";
            default -> "⚙";
        };
    }

    private void select(String selected) {
        page = selected;
        rememberedPage = selected;
        searchFocused = false;
        watermarkFocused = false;
    }

    private void toggleNames() {
        YngConfig.setBoolean("staff.show_player_names", !YngConfig.getBoolean("staff.show_player_names", true));
    }

    private void adjust(String key, int fallback, int min, int max, int delta) {
        YngConfig.setInt(key, YngConfig.getInt(key, fallback, min, max) + delta, min, max);
    }

    private String watermarkText() {
        return YngConfig.getString("watermark.text", "YNG STAFF");
    }

    private void openMusicFolder() {
        try {
            Files.createDirectories(ExternalMusicLibrary.folder());
            Util.getOperatingSystem().open(ExternalMusicLibrary.folder().toFile());
        } catch (Exception e) {
            System.err.println("[YNG] Could not open music folder: " + e.getMessage());
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x();
        double my = click.y();
        if (click.button() == 0) {
            Layout l = layout();
            int sx = l.left + 12;
            int navY = l.top + 62;
            for (int i = 0; i < PAGES.size(); i++) {
                int y = navY + i * 29;
                if (inside(mx, my, sx, y, l.sidebar - 24, 24)) {
                    select(PAGES.get(i));
                    return true;
                }
            }
            int searchW = Math.min(150, Math.max(1, l.mainW / 2));
            int searchX = l.mainX + l.mainW - searchW;
            if (inside(mx, my, searchX, l.top + 14, searchW, 22)) {
                searchFocused = true;
                watermarkFocused = false;
                return true;
            }
            if (page.equals("SETTINGS")) {
                int ew = Math.min(l.mainW, 340);
                int y = l.top + 63 + 72 + 10;
                if (inside(mx, my, l.mainX, y, ew, 52)) {
                    watermarkFocused = true;
                    searchFocused = false;
                    return true;
                }
            }
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit hit = hits.get(i);
                if (inside(mx, my, hit.x, hit.y, hit.w, hit.h)) {
                    hit.action.run();
                    return true;
                }
            }
            if (searchFocused || watermarkFocused) {
                searchFocused = false;
                watermarkFocused = false;
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (watermarkFocused && input.isValidChar()) {
            String text = watermarkText();
            String addition = input.asString();
            if (text.length() + addition.length() <= 28) YngConfig.setString("watermark.text", text + addition, 28);
            return true;
        }
        if (searchFocused && input.isValidChar()) {
            String addition = input.asString();
            if (search.length() + addition.length() <= 32) search += addition;
            return true;
        }
        return super.charTyped(input);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (watermarkFocused || searchFocused) {
            if (input.key() == GLFW.GLFW_KEY_BACKSPACE) {
                if (watermarkFocused) {
                    String text = watermarkText();
                    if (!text.isEmpty()) YngConfig.setString("watermark.text", text.substring(0, text.offsetByCodePoints(text.length(), -1)), 28);
                } else if (!search.isEmpty()) {
                    search = search.substring(0, search.offsetByCodePoints(search.length(), -1));
                }
                return true;
            }
            if (input.key() == GLFW.GLFW_KEY_ENTER && searchFocused) {
                String query = search.toLowerCase(java.util.Locale.ROOT);
                if (query.contains("fpv") || query.contains("drone")) select("FPV");
                else if (query.contains("music") || query.contains("audio")) select("MUSIC");
                else if (query.contains("tag") || query.contains("name") || query.contains("visual")) select("VISUAL");
                else if (query.contains("staff") || query.contains("mute") || query.contains("player")) select("STAFF");
                else if (query.contains("theme") || query.contains("watermark") || query.contains("setting")) select("SETTINGS");
                else searchFocused = false;
                return true;
            }
            if (input.key() == GLFW.GLFW_KEY_ENTER || input.key() == GLFW.GLFW_KEY_ESCAPE) {
                watermarkFocused = false;
                searchFocused = false;
                return true;
            }
        }
        if (page.equals("MUSIC")) {
            int maxScroll = Math.max(0, ExternalMusicLibrary.tracks().size() - 1);
            if (input.key() == GLFW.GLFW_KEY_DOWN) {
                musicScroll = Math.min(maxScroll, musicScroll + 1);
                return true;
            }
            if (input.key() == GLFW.GLFW_KEY_UP) {
                musicScroll = Math.max(0, musicScroll - 1);
                return true;
            }
        }
        if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    private record Layout(int left, int top, int width, int height, int sidebar, int mainX, int mainW) {}
    private record Hit(int x, int y, int w, int h, Runnable action) {}
}
