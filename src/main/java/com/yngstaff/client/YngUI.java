package com.yngstaff.client;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Shared visual primitives for YNG screens and widgets. */
public final class YngUI {
    public static final int BACKDROP = 0xE8000000;
    public static final int PANEL = 0xF70B0C0F;
    public static final int SURFACE = 0xFF111216;
    public static final int SURFACE_HOVER = 0xFF191A20;
    public static final int BORDER = 0xFF25262D;
    public static final int TEXT = 0xFFF3F4F6;
    public static final int MUTED = 0xFF858791;
    public static final int SUBTLE = 0xFF5F626C;
    private static final Identifier FONT = Identifier.of("yngstaff", "ui");

    private YngUI() {}

    public static Text text(String value) {
        return Text.literal(value == null ? "" : value).setStyle(Style.EMPTY.withFont(new StyleSpriteSource.Font(FONT)));
    }

    public static int width(TextRenderer renderer, String value) {
        return renderer.getWidth(text(value));
    }

    public static String trim(TextRenderer renderer, String value, int maxWidth) {
        if (value == null || maxWidth <= 0) return "";
        if (width(renderer, value) <= maxWidth) return value;
        int end = value.length();
        while (end > 0) {
            end = value.offsetByCodePoints(end, -1);
            String candidate = value.substring(0, end) + "…";
            if (width(renderer, candidate) <= maxWidth) return candidate;
        }
        return "";
    }

    static int mix(int from, int to, float amount) {
        float t = Math.max(0, Math.min(1, amount));
        int a = Math.round(((from >>> 24) & 255) + (((to >>> 24) & 255) - ((from >>> 24) & 255)) * t);
        int r = Math.round(((from >>> 16) & 255) + (((to >>> 16) & 255) - ((from >>> 16) & 255)) * t);
        int g = Math.round(((from >>> 8) & 255) + (((to >>> 8) & 255) - ((from >>> 8) & 255)) * t);
        int b = Math.round((from & 255) + ((to & 255) - (from & 255)) * t);
        return a << 24 | r << 16 | g << 8 | b;
    }

    static float approach(float value, float target, float delta, float response) {
        float safeDelta = Math.max(0, Math.min(.1f, delta));
        return value + (target - value) * (1 - (float) Math.exp(-response * safeDelta));
    }
}
