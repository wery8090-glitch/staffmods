package com.yngstaff.client.ui;

import com.yngstaff.client.YngActionButton;
import com.yngstaff.client.YngUI;
import com.yngstaff.client.YngTheme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Locale;

/** Preset-based mute workflow: selection composes the command, sending still requires an explicit click. */
final class YngPresetPunishmentScreen extends Screen {
    private static final int RED = 0xFFEF4444;
    private static final List<Preset> PRESETS = List.of(
            new Preset("3.1", "1h", "Флуд / спам"),
            new Preset("3.3", "1h", "Капс"),
            new Preset("3.4", "2h", "Оскорбление игрока"),
            new Preset("3.5", "6h", "Оскорбление родных"),
            new Preset("3.6", "3h", "Клевета"),
            new Preset("3.8", "1d", "Призывы к суициду"),
            new Preset("4.1", "1d", "Оскорбление проекта"),
            new Preset("4.2", "1d", "Дезинформация")
    );

    private final Screen parent;
    private final String nickname;
    private final String sourceMessage;
    private TextFieldWidget commandField;
    private YngActionButton confirmButton;
    private String selectedRule = "3.1";
    private String status = "Выберите готовую причину; перед отправкой проверьте формат команды сервера.";

    YngPresetPunishmentScreen(Screen parent, String nickname, String sourceMessage) {
        super(YngUI.text("PRESET MUTE"));
        this.parent = parent;
        this.nickname = nickname;
        this.sourceMessage = sourceMessage;
    }

    @Override
    protected void init() {
        clearChildren();
        int panelW = Math.max(220, Math.min(560, width - 24));
        int panelH = 320;
        int x = (width - panelW) / 2;
        int top = Math.max(8, (height - panelH) / 2);
        int gap = 6;
        int buttonW = (panelW - 36 - gap) / 2;
        int startX = x + 12;
        int startY = top + 76;
        for (int i = 0; i < PRESETS.size(); i++) {
            Preset preset = PRESETS.get(i);
            int col = i % 2;
            int row = i / 2;
            String label = preset.rule + "  ·  " + preset.duration + "  ·  " + preset.reason;
            addDrawableChild(new YngActionButton(startX + col * (buttonW + gap), startY + row * 25,
                    buttonW, 22, YngUI.text(label), selectedRule.equals(preset.rule) ? YngTheme.accent() : 0xFF64748B,
                    () -> select(preset)));
        }

        commandField = new TextFieldWidget(textRenderer, x + 12, top + 190, panelW - 24, 25, YngUI.text("Server command"));
        commandField.setMaxLength(256);
        commandField.setText(commandFor(PRESETS.get(0)));
        commandField.setSuggestion("tempmute <nick> <duration> <rule>");
        commandField.setChangedListener(value -> refreshConfirmState());
        addDrawableChild(commandField);

        addDrawableChild(new YngActionButton(width / 2 - 166, top + 228, 158, 27,
                YngUI.text("ОТМЕНА"), YngTheme.accent(), () -> client.setScreen(parent)));
        confirmButton = new YngActionButton(width / 2 + 8, top + 228, 158, 27,
                YngUI.text("ПОДТВЕРДИТЬ МУТ"), RED, this::submit);
        addDrawableChild(confirmButton);
        refreshConfirmState();
    }

    private void select(Preset preset) {
        selectedRule = preset.rule;
        commandField.setText(commandFor(preset));
        status = "Выбрано: " + preset.rule + " · " + preset.duration + " · " + preset.reason;
        refreshConfirmState();
    }

    private String commandFor(Preset preset) {
        return "tempmute " + nickname + " " + preset.duration + " " + preset.rule;
    }

    private String normalizedCommand() {
        return commandField == null ? "" : commandField.getText().trim().replaceFirst("^/", "");
    }

    private boolean targetOnline() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.getNetworkHandler() != null && mc.getNetworkHandler().getPlayerList().stream()
                .anyMatch(entry -> entry.getProfile().name().equalsIgnoreCase(nickname));
    }

    private boolean valid() {
        if (!targetOnline() || commandField == null) return false;
        String command = normalizedCommand();
        if (command.isBlank() || command.length() > 256 || command.contains("\n") || command.contains("\r")) return false;
        String[] parts = command.split("\\s+");
        return parts.length >= 4 && (parts[0].equalsIgnoreCase("tempmute") || parts[0].equalsIgnoreCase("mute"))
                && parts[1].equalsIgnoreCase(nickname) && parts[2].matches("[0-9]+[smhdw]")
                && parts[3].matches("[0-9]+(?:\\.[0-9]+)?");
    }

    private void refreshConfirmState() {
        if (confirmButton != null) confirmButton.active = valid();
    }

    private void submit() {
        if (!valid()) {
            status = targetOnline() ? "Команда не прошла локальную проверку." : "Игрок больше не в списке сервера.";
            refreshConfirmState();
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.getNetworkHandler() == null) {
            status = "Нет активного соединения; команда не отправлена.";
            return;
        }
        mc.getNetworkHandler().sendChatCommand(normalizedCommand());
        status = "Команда отправлена; дождитесь ответа сервера.";
        client.setScreen(parent);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        refreshConfirmState();
        int panelW = Math.max(220, Math.min(560, width - 24));
        int x = (width - panelW) / 2;
        int top = Math.max(8, (height - 320) / 2);
        context.fill(0, 0, width, height, YngUI.BACKDROP);
        context.fill(x, top, x + panelW, top + 280, YngUI.PANEL);
        context.fill(x, top, x + panelW, top + 2, YngTheme.accent());
        context.drawCenteredTextWithShadow(textRenderer, YngUI.text("БЫСТРЫЙ МУТ · ГОТОВЫЕ ПРИЧИНЫ"), width / 2, top + 13, 0xFFF1F5F9);
        context.drawCenteredTextWithShadow(textRenderer, YngUI.text("ИГРОК: " + nickname), width / 2, top + 34, YngTheme.accent());
        context.drawCenteredTextWithShadow(textRenderer, YngUI.text(fit(sourceMessage, panelW - 28)), width / 2, top + 53, 0xFF94A3B8);
        context.drawText(textRenderer, YngUI.text("ВЫБЕРИТЕ ПРАВИЛО И СРОК"), x + 14, top + 65, 0xFF94A3B8, false);
        context.drawText(textRenderer, YngUI.text("КОМАНДА — ПРОВЕРЬТЕ ФОРМАТ ПЕРЕД ОТПРАВКОЙ"), x + 14, top + 178, 0xFF94A3B8, false);
        context.drawCenteredTextWithShadow(textRenderer, YngUI.text(fit(status, panelW - 24)), width / 2, top + 265, 0xFFFFC857);
        super.render(context, mouseX, mouseY, delta);
    }

    private String fit(String text, int maxWidth) {
        return YngUI.width(textRenderer, text) <= maxWidth ? text : YngUI.trim(textRenderer, text, maxWidth);
    }

    private record Preset(String rule, String duration, String reason) {}
}
