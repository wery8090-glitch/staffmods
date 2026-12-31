package com.yngstaff.client.ui;

import com.yngstaff.client.YngActionButton;
import com.yngstaff.client.YngUI;
import com.yngstaff.client.YngTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

final class YngServerActionScreen extends Screen {
    private final Screen parent;
    private final String nickname;
    private final String sourceMessage;
    private final String action;
    private TextFieldWidget commandField;
    private YngActionButton sendButton;

    YngServerActionScreen(Screen parent, String nickname, String sourceMessage, String action) {
        super(YngUI.text(action));
        this.parent = parent;
        this.nickname = nickname;
        this.sourceMessage = sourceMessage;
        this.action = action;
    }

    @Override
    protected void init() {
        clearChildren();
        int cx = width / 2;
        int w = Math.max(190, Math.min(520, width - 36));
        int x = cx - w / 2;
        int top = Math.max(20, height / 2 - 100);
        commandField = new TextFieldWidget(textRenderer, x + 18, top + 104, w - 36, 26, YngUI.text("CakeWorld command"));
        commandField.setMaxLength(256);
        commandField.setSuggestion("Type the verified server command, including the nickname");
        commandField.setEditable(true);
        commandField.setFocused(true);
        addDrawableChild(commandField);
        sendButton = new YngActionButton(cx - 164, top + 150, 156, 27, YngUI.text("SEND TO SERVER"), YngTheme.accent(), this::submit);
        addDrawableChild(sendButton);
        addDrawableChild(new YngActionButton(cx + 8, top + 150, 156, 27, YngUI.text("CANCEL"), YngTheme.accent(), () -> client.setScreen(parent)));
    }

    private boolean targetOnline() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.getNetworkHandler() != null && mc.getNetworkHandler().getPlayerList().stream()
                .anyMatch(entry -> entry.getProfile().name().equalsIgnoreCase(nickname));
    }

    private String normalizedCommand() {
        return commandField == null ? "" : commandField.getText().trim().replaceFirst("^/", "");
    }

    private boolean valid() {
        String command = normalizedCommand();
        if (!targetOnline() || command.isBlank() || command.length() > 256 || command.contains("\n") || command.contains("\r")) return false;
        String[] parts = command.split("\\s+");
        if (parts.length < 2) return false;
        for (int i = 1; i < parts.length; i++) if (parts[i].equalsIgnoreCase(nickname)) return true;
        return false;
    }

    private void submit() {
        if (!valid()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.player.networkHandler == null) return;
        mc.player.networkHandler.sendChatCommand(normalizedCommand());
        mc.setScreen(parent);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        if (sendButton != null) sendButton.active = valid();
        int cx = width / 2, w = Math.max(190, Math.min(520, width - 36));
        int x = cx - w / 2, top = Math.max(20, height / 2 - 100);
        context.fill(0, 0, width, height, YngUI.BACKDROP);
        context.fill(x, top, x + w, top + 224, YngUI.PANEL);
        context.fill(x, top, x + w, top + 2, YngTheme.accent());
        context.drawCenteredTextWithShadow(textRenderer, YngUI.text(action), cx, top + 16, 0xFFF1F5F9);
        context.drawCenteredTextWithShadow(textRenderer, YngUI.text("PLAYER: " + nickname), cx, top + 39, YngTheme.accent());
        context.drawCenteredTextWithShadow(textRenderer, YngUI.text("Источник: " + fit(sourceMessage, w - 30)), cx, top + 60, 0xFF94A3B8);
        context.drawCenteredTextWithShadow(textRenderer, YngUI.text("Введите проверенный CakeWorld command; синтаксис не задан."), cx, top + 83, 0xFFFFB454);
        context.drawCenteredTextWithShadow(textRenderer, YngUI.text(targetOnline() ? "Отправка идёт обычным правом текущего аккаунта; сервер может отказать." : "Игрок недоступен — отправка отключена."), cx, top + 190, targetOnline() ? 0xFF94A3B8 : 0xFFFFB454);
        super.render(context, mouseX, mouseY, delta);
    }

    private String fit(String text, int maxWidth) {
        return YngUI.width(textRenderer, text) <= maxWidth ? text : YngUI.trim(textRenderer, text, maxWidth);
    }
}
