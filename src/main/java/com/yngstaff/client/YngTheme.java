package com.yngstaff.client;

import java.util.List;

public final class YngTheme {
    record Theme(String id, String label, int accent, int soft, int glow) {}

    private static final List<Theme> THEMES = List.of(
            new Theme("ocean", "Arctic", 0xFF74C7FF, 0x2674C7FF, 0x6674C7FF),
            new Theme("violet", "Violet", 0xFFB69CFF, 0x26B69CFF, 0x66B69CFF),
            new Theme("crimson", "Crimson", 0xFFFF718B, 0x26FF718B, 0x66FF718B),
            new Theme("mint", "Mint", 0xFF66E0B0, 0x2666E0B0, 0x6666E0B0),
            new Theme("amber", "Amber", 0xFFFFC66D, 0x26FFC66D, 0x66FFC66D),
            new Theme("rose", "Rose", 0xFFFF91C8, 0x26FF91C8, 0x66FF91C8),
            new Theme("ice", "Ice Blue", 0xFF8DE7E2, 0x268DE7E2, 0x668DE7E2),
            new Theme("mono", "Graphite", 0xFFD2D5DC, 0x26D2D5DC, 0x66D2D5DC)
    );

    private YngTheme() {}

    static Theme current() {
        String id = YngConfig.getString("ui.theme", "ocean");
        return THEMES.stream().filter(theme -> theme.id().equalsIgnoreCase(id)).findFirst().orElse(THEMES.get(0));
    }

    static List<Theme> all() {
        return THEMES;
    }

    static void next() {
        int index = THEMES.indexOf(current());
        YngConfig.setString("ui.theme", THEMES.get((index + 1) % THEMES.size()).id(), 32);
    }

    public static int accent() { return current().accent(); }
    static int soft() { return current().soft(); }
    public static int glow() { return current().glow(); }
    static int background() { return 0xFF08090B; }
    static int panel() { return YngUI.PANEL; }
    static int surface() { return YngUI.SURFACE; }
    static int border() { return YngUI.BORDER; }
    static int text() { return YngUI.TEXT; }
    static int muted() { return YngUI.MUTED; }
}
