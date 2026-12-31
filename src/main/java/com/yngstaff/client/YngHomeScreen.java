package com.yngstaff.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

final class YngHomeScreen extends Screen {

    YngHomeScreen() { super(YngUI.text("YNG STAFF CLIENT")); }

    @Override
    protected void init() {
        int cx = width / 2;
        int buttonW = Math.max(1, Math.min(330, width - 32));
        int x = cx - buttonW / 2;
        int y = Math.max(8, Math.min(Math.max(8, height - 224), height / 2 - 112));
        add("SINGLEPLAYER", x, y, buttonW, () -> client.setScreen(new SelectWorldScreen(this)));
        add("MULTIPLAYER", x, y + 34, buttonW, () -> client.setScreen(new MultiplayerScreen(this)));
        add("STAFF DASHBOARD", x, y + 82, buttonW, () -> client.setScreen(new YngPanelScreen("dashboard")));
        add("MUSIC LIBRARY", x, y + 116, buttonW, () -> client.setScreen(new YngPanelScreen("music")));
        add("SETTINGS", x, y + 150, buttonW, () -> client.setScreen(new YngPanelScreen("settings")));
        add("MINECRAFT MENU", x, y + 198, buttonW, () -> client.setScreen(new TitleScreen()));
    }

    private void add(String label, int x, int y, int w, Runnable action) {
        addDrawableChild(new YngActionButton(x, y, w, 26, YngUI.text(label), YngTheme.accent(), action));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, YngTheme.background());
        int center = width / 2;
        context.fill(center - 68, 34, center + 68, 36, YngTheme.accent());
        context.drawCenteredTextWithShadow(textRenderer, YngUI.text("YNG"), center, 45, YngTheme.accent());
        context.drawCenteredTextWithShadow(textRenderer, YngUI.text("STAFF CLIENT"), center, 67, 0xFFF1F5F9);
        context.drawCenteredTextWithShadow(textRenderer, YngUI.text("DEVELOPED BY POZETIV  ·  FUNSIDE"), center, height - 26, 0xFF94A3B8);
        super.render(context, mouseX, mouseY, delta);
    }
}
