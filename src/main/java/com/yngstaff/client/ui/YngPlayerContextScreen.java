package com.yngstaff.client.ui;

import com.yngstaff.client.YngActionButton;
import com.yngstaff.client.YngUI;
import com.yngstaff.client.YngTheme;
import com.yngstaff.client.YngStaffClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class YngPlayerContextScreen extends Screen {
    private final Screen parent;
    private final String nickname;
    private final String message;

    public YngPlayerContextScreen(Screen parent, String nickname, String message) {
        super(YngUI.text("YNG PLAYER ACTIONS"));
        this.parent = parent;
        this.nickname = nickname;
        this.message = message;
    }

    @Override
    protected void init() {
        clearChildren();
        int cx = width / 2;
        int cols = width < 390 ? 1 : 2;
        int modalH = cols == 1 ? 304 : 226;
        int w = Math.max(180, Math.min(460, width - 36));
        int x = cx - w / 2;
        int y = Math.max(10, (height - modalH) / 2);
        int gap = 8;
        int buttonW = (w - gap * (cols - 1)) / cols;
        String[] labels = {"MUTE", "BAN", "CHECK MUTE", "CHECK BAN", "PLAYER HISTORY", "COPY NICK"};
        for (int i = 0; i < labels.length; i++) {
            int index = i;
            int row = i / cols, col = i % cols;
            int bx = x + col * (buttonW + gap);
            int by = y + 82 + row * 31;
            add(labels[i], bx, by, buttonW, () -> activate(index));
        }
        int rows = (labels.length + cols - 1) / cols;
        add("CANCEL", cx - 72, y + 82 + rows * 31 + 3, 144, () -> client.setScreen(parent));
    }

    private void activate(int index) {
        switch (index) {
            case 0 -> client.setScreen(new YngPresetPunishmentScreen(this, nickname, message));
            case 1 -> client.setScreen(new YngPunishmentScreen(this, nickname, message, YngPunishmentScreen.Kind.BAN));
            case 2 -> openServerAction("CHECK MUTE");
            case 3 -> openServerAction("CHECK BAN");
            case 4 -> openServerAction("PLAYER HISTORY");
            case 5 -> {
                YngStaffClient.copyToClipboard(nickname);
                client.setScreen(parent);
            }
            default -> { }
        }
    }

    private void openServerAction(String action) {
        client.setScreen(new YngServerActionScreen(this, nickname, message, action));
    }

    private void add(String text, int x, int y, int w, Runnable action) {
        addDrawableChild(new YngActionButton(x, y, w, 26, YngUI.text(text), YngTheme.accent(), action));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int cx = width / 2;
        int cols = width < 390 ? 1 : 2;
        int h = cols == 1 ? 304 : 226;
        int w = Math.max(180, Math.min(460, width - 36));
        int x = cx - w / 2, y = Math.max(10, (height - h) / 2);
        context.fill(0, 0, width, height, 0xC8000000);
        context.fill(x, y, x + w, y + h, YngUI.PANEL);
        context.fill(x, y, x + w, y + 2, YngTheme.accent());
        context.fill(x + 12, y + 68, x + w - 12, y + 69, YngTheme.glow());
        context.drawCenteredTextWithShadow(textRenderer, YngUI.text("PLAYER ACTIONS"), cx, y + 15, 0xFFF1F5F9);
        context.drawCenteredTextWithShadow(textRenderer, YngUI.text("PLAYER: " + nickname), cx, y + 36, YngTheme.accent());
        context.drawCenteredTextWithShadow(textRenderer, YngUI.text(fit(message, w - 36)), cx, y + 55, 0xFF94A3B8);
        super.render(context, mouseX, mouseY, delta);
    }

    private String fit(String text, int maxWidth) {
        return YngUI.width(textRenderer, text) <= maxWidth ? text : YngUI.trim(textRenderer, text, maxWidth);
    }
}
