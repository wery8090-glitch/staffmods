package com.yngstaff.client.chat;

import com.yngstaff.client.mixin.ChatHudAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Style;

import java.util.ArrayList;
import java.util.List;

/** Reads vanilla's existing rendered chat lines; it never rewrites or reorders server Text components. */
public final class YngChatTargetResolver {
    private YngChatTargetResolver() {}

    public record Target(String nickname, String visibleMessage) {}
    private record Glyph(int codePoint, int width) {}

    public static Target find(MinecraftClient client, double mouseX, double mouseY) {
        if (client == null || client.player == null || client.getNetworkHandler() == null || client.inGameHud == null) return null;
        ChatHud hud = client.inGameHud.getChatHud();
        ChatHudAccessor access = (ChatHudAccessor) hud;
        double scale = client.options.getChatScale().getValue();
        double spacing = client.options.getChatLineSpacing().getValue();
        int rowHeight = Math.max(1, (int) (9.0 * (spacing + 1.0)));
        int fromBottom = (int) Math.floor((client.getWindow().getScaledHeight() - 40.0 - mouseY) / (scale * rowHeight));
        if (fromBottom < 0 || fromBottom >= hud.getVisibleLineCount()) return null;
        int lineIndex = fromBottom + access.yng$getScrolledLines();
        double localX = mouseX / scale - 4.0;
        if (localX < 0) return null;
        List<ChatHudLine.Visible> lines = access.yng$getVisibleMessages();
        if (lineIndex < 0 || lineIndex >= lines.size()) return null;

        OrderedText ordered = lines.get(lineIndex).content();
        StringBuilder line = new StringBuilder();
        List<Glyph> glyphs = new ArrayList<>();
        ordered.accept((index, style, codePoint) -> {
            line.appendCodePoint(codePoint);
            String glyphString = new String(Character.toChars(codePoint));
            int glyphWidth = client.textRenderer.getWidth(OrderedText.styledForwardsVisitedString(glyphString, style));
            glyphs.add(new Glyph(codePoint, glyphWidth));
            return true;
        });
        if (glyphs.isEmpty()) return null;

        int clickedCodePoint = -1;
        int x = 0;
        for (int i = 0; i < glyphs.size(); i++) {
            int next = x + glyphs.get(i).width();
            if (localX >= x && localX < next) {
                clickedCodePoint = i;
                break;
            }
            x = next;
        }
        if (clickedCodePoint < 0) return null;

        String text = line.toString();
        for (var entry : client.getNetworkHandler().getPlayerList()) {
            String nickname = entry.getProfile().name();
            if (nickname == null || nickname.isBlank() || nickname.equalsIgnoreCase(client.getSession().getUsername())) continue;
            int from = 0;
            while ((from = text.indexOf(nickname, from)) >= 0) {
                int to = from + nickname.length();
                if (isTokenBoundary(text, from - 1) && isTokenBoundary(text, to)
                        && !isBracketPrefix(text, from, to)) {
                    int startCp = text.codePointCount(0, from);
                    int endCp = text.codePointCount(0, to);
                    if (clickedCodePoint >= startCp && clickedCodePoint < endCp) {
                        return new Target(nickname, text);
                    }
                }
                from = to;
            }
        }
        return null;
    }

    private static boolean isTokenBoundary(String text, int index) {
        if (index < 0 || index >= text.length()) return true;
        int cp = text.codePointAt(index);
        return !(Character.isLetterOrDigit(cp) || cp == '_');
    }

    private static boolean isBracketPrefix(String text, int start, int end) {
        int open = text.lastIndexOf('[', start);
        int close = text.indexOf(']', start);
        return open >= 0 && close >= end && text.substring(open, start).indexOf(']') < 0;
    }
}
