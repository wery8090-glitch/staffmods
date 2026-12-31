package com.yngstaff.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;

public final class YngActionButton extends ClickableWidget {
    private final Runnable action;
    private final int accent;
    private float hoverProgress;

    public YngActionButton(int x, int y, int width, int height, Text label, int accent, Runnable action) {
        super(x, y, width, height, label);
        this.action = action;
        this.accent = accent;
    }

    @Override
    public void onClick(Click click, boolean doubleClick) {
        if (active && visible) action.run();
    }

    @Override
    protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
        int x = getX(), y = getY(), right = x + getWidth(), bottom = y + getHeight();
        hoverProgress = YngUI.approach(hoverProgress, isHovered() || isFocused() ? 1 : 0, delta, 18);
        int background = YngUI.mix(YngUI.SURFACE, YngUI.SURFACE_HOVER, hoverProgress);
        context.fill(x + 3, y, right - 3, bottom, background);
        context.fill(x + 1, y + 2, right - 1, bottom - 2, background);
        context.fill(x, y + 4, right, bottom - 4, background);
        context.fill(x + 3, y, right - 3, y + 1, YngUI.mix(YngUI.BORDER, accent, hoverProgress * .65f));
        context.fill(x + 3, bottom - 1, right - 3, bottom, YngUI.BORDER);
        context.fill(x, y + 5, x + 2, bottom - 5, active ? accent : YngUI.SUBTLE);
        if (hoverProgress > .02f) {
            int glow = (Math.round(hoverProgress * .24f * 255) << 24) | (accent & 0x00FFFFFF);
            context.fill(x + 3, y + 1, right - 3, bottom - 1, glow);
        }
        int color = active ? YngUI.TEXT : YngUI.SUBTLE;
        var renderer = MinecraftClient.getInstance().textRenderer;
        String label = getMessage().getString();
        String clipped = YngUI.trim(renderer, label, Math.max(12, getWidth() - 18));
        context.drawCenteredTextWithShadow(renderer, YngUI.text(clipped),
                x + getWidth() / 2 + 1, y + (getHeight() - 8) / 2, color);
    }

    @Override
    protected void appendClickableNarrations(NarrationMessageBuilder builder) {
        appendDefaultNarrations(builder);
    }
}
