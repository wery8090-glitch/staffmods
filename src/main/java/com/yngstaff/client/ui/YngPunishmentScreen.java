package com.yngstaff.client.ui;

import com.yngstaff.client.YngActionButton;
import com.yngstaff.client.YngUI;
import com.yngstaff.client.YngTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.Locale;
import java.util.Set;

final class YngPunishmentScreen extends Screen {
    enum Kind { MUTE, BAN }
    private final Screen parent;
    private final String nickname;
    private final String sourceMessage;
    private final Kind kind;
    private TextFieldWidget commandField;
    private YngActionButton confirmButton;
    private YngActionButton editButton;
    private boolean editing;
    private String status;

    YngPunishmentScreen(Screen parent, String nickname, String sourceMessage, Kind kind) {
        super(YngUI.text(kind == Kind.BAN ? "CONFIRM BAN" : "CONFIRM MUTE"));
        this.parent = parent;
        this.nickname = nickname;
        this.sourceMessage = sourceMessage;
        this.kind = kind;
        this.status = kind == Kind.BAN
                ? "Проверьте игрока, срок и правило. Команда отправляется только после подтверждения."
                : "Синтаксис MUTE для CakeWorld не предоставлен. Введите проверенную команду вручную.";
    }

    @Override
    protected void init() {
        clearChildren();
        int cx = width / 2;
        int w = Math.max(190, Math.min(520, width - 36));
        int x = cx - w / 2;
        int top = Math.max(20, height / 2 - 128);
        commandField = new TextFieldWidget(textRenderer, x + 18, top + 126, w - 36, 26, YngUI.text("Server command"));
        commandField.setMaxLength(256);
        commandField.setText(kind == Kind.BAN ? "tempban " + nickname + " 30d 5.2" : "");
        commandField.setEditable(false);
        addDrawableChild(commandField);

        editButton = new YngActionButton(cx - 164, top + 166, 156, 27, YngUI.text("ИЗМЕНИТЬ НАКАЗАНИЕ"), YngTheme.accent(), () -> {
            editing = !editing;
            commandField.setEditable(editing);
            commandField.setFocused(editing);
            editButton.setMessage(YngUI.text(editing ? "ЗАКОНЧИТЬ ПРАВКУ" : "ИЗМЕНИТЬ НАКАЗАНИЕ"));
            refreshConfirmState();
        });
        addDrawableChild(editButton);
        confirmButton = new YngActionButton(cx + 8, top + 166, 156, 27, YngUI.text("ГОТОВО · ОТПРАВИТЬ"), 0xFFEF4444, this::submit);
        addDrawableChild(confirmButton);
        addDrawableChild(new YngActionButton(cx - 78, top + 202, 156, 25, YngUI.text("ОТМЕНА"), YngTheme.accent(), () -> client.setScreen(parent)));
        refreshConfirmState();
    }

    private boolean targetOnline() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.getNetworkHandler() != null && mc.getNetworkHandler().getPlayerList().stream()
                .anyMatch(entry -> entry.getProfile().name().equalsIgnoreCase(nickname));
    }

    private boolean isValidCommand() {
        if (commandField == null || !targetOnline()) return false;
        String command = normalizedCommand();
        if (command.isEmpty() || command.length() > 256 || command.contains("\n") || command.contains("\r")) return false;
        String[] parts = command.split("\\s+");
        if (parts.length < 3 || !parts[1].equalsIgnoreCase(nickname)) return false;
        String root = parts[0].toLowerCase(Locale.ROOT);
        if (kind == Kind.BAN) {
            return root.equals("tempban") && parts.length == 4
                    && parts[2].matches("[0-9]+[smhdw]")
                    && parts[3].matches("[0-9]+(?:\\.[0-9]+)?");
        }
        return Set.of("mute", "tempmute").contains(root) && parts.length >= 4;
    }

    private String normalizedCommand() {
        if (commandField == null) return "";
        return commandField.getText().trim().replaceFirst("^/", "");
    }

    private void refreshConfirmState() {
        if (confirmButton != null) confirmButton.active = isValidCommand();
    }

    private void submit() {
        if (!targetOnline()) {
            status = "Игрок больше не в списке сервера. Команда не отправлена.";
            refreshConfirmState();
            return;
        }
        if (!isValidCommand()) {
            status = "Команда не прошла локальную проверку или имеет неверный формат.";
            refreshConfirmState();
            return;
        }
        String command = normalizedCommand();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.player.networkHandler == null) {
            status = "Нет активного соединения. Команда не отправлена.";
            return;
        }
        mc.player.networkHandler.sendChatCommand(command);
        status = "Команда отправлена серверу; дождитесь ответа сервера в чате.";
        mc.setScreen(parent);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        refreshConfirmState();
        int cx = width / 2, w = Math.max(190, Math.min(520, width - 36));
        int x = cx - w / 2, top = Math.max(20, height / 2 - 128);
        context.fill(0, 0, width, height, YngUI.BACKDROP);
        context.fill(x, top, x + w, top + 246, YngUI.PANEL);
        context.fill(x, top, x + w, top + 2, kind == Kind.BAN ? 0xFFEF4444 : YngTheme.accent());
        context.drawCenteredTextWithShadow(textRenderer, YngUI.text(kind == Kind.BAN ? "CONFIRM BAN" : "CONFIRM MUTE"), cx, top + 15, 0xFFF1F5F9);
        context.drawCenteredTextWithShadow(textRenderer, YngUI.text("PLAYER: " + nickname), cx, top + 38, YngTheme.accent());
        context.drawCenteredTextWithShadow(textRenderer, YngUI.text("Источник: " + fit(sourceMessage, w - 34)), cx, top + 57, 0xFF94A3B8);
        context.drawText(textRenderer, YngUI.text("КОМАНДА СЕРВЕРА"), x + 18, top + 105, 0xFF94A3B8, false);
        context.drawCenteredTextWithShadow(textRenderer, YngUI.text(fit(status, w - 30)), cx, top + 235, targetOnline() ? 0xFF94A3B8 : 0xFFFFB454);
        super.render(context, mouseX, mouseY, delta);
    }

    private String fit(String text, int maxWidth) {
        return YngUI.width(textRenderer, text) <= maxWidth ? text : YngUI.trim(textRenderer, text, maxWidth);
    }
}
