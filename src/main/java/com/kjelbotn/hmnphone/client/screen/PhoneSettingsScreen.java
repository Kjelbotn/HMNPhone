package com.kjelbotn.hmnphone.client.screen;

import com.kjelbotn.hmnphone.config.PhoneClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Compact settings page rendered inside the HMN Phone frame. */
public final class PhoneSettingsScreen extends Screen {
    private final Screen parent;
    private int left;
    private int top;

    public PhoneSettingsScreen(Screen parent) {
        super(Component.literal("Innstillinger"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        left = PhoneUi.left(width);
        top = PhoneUi.top(height);
        int x = left + 12;
        int buttonWidth = PhoneUi.WIDTH - 24;
        int y = top + 68;

        addToggle(x, y, buttonWidth, darkModeLabel(), () -> {
            PhoneClientConfig.DARK_MODE.set(!PhoneClientConfig.DARK_MODE.get());
        });
        addToggle(x, y + 25, buttonWidth, notificationsLabel(), () -> {
            PhoneClientConfig.NOTIFICATIONS_ENABLED.set(!PhoneClientConfig.NOTIFICATIONS_ENABLED.get());
        });
        addToggle(x, y + 50, buttonWidth, soundLabel(), () -> {
            PhoneClientConfig.UI_SOUNDS_ENABLED.set(!PhoneClientConfig.UI_SOUNDS_ENABLED.get());
        });
        addToggle(x, y + 75, buttonWidth, vibrationLabel(), () -> {
            PhoneClientConfig.VIBRATION_ENABLED.set(!PhoneClientConfig.VIBRATION_ENABLED.get());
        });

        addRenderableWidget(Button.builder(Component.literal("‹  Tilbake").withStyle(style -> style.withFont(PhoneUi.PHONE_FONT)), button -> onClose())
                .bounds(x, top + 204, buttonWidth, 17).build());
    }

    private void addToggle(int x, int y, int width, Component label, Runnable action) {
        addRenderableWidget(Button.builder(label.copy().withStyle(style -> style.withFont(PhoneUi.PHONE_FONT)), button -> {
            action.run();
            button.setMessage(labelFor(button.getMessage().getString()));
        }).bounds(x, y, width, 21).build());
    }

    private Component labelFor(String current) {
        if (current.startsWith("Mørk modus")) return darkModeLabel();
        if (current.startsWith("Varsler")) return notificationsLabel();
        if (current.startsWith("Lyder")) return soundLabel();
        return vibrationLabel();
    }

    private static String enabled(boolean value) { return value ? "PÅ" : "AV"; }
    private static Component darkModeLabel() { return Component.literal("Mørk modus: " + enabled(PhoneClientConfig.DARK_MODE.get())); }
    private static Component notificationsLabel() { return Component.literal("Varsler: " + enabled(PhoneClientConfig.NOTIFICATIONS_ENABLED.get())); }
    private static Component soundLabel() { return Component.literal("Lyder: " + enabled(PhoneClientConfig.UI_SOUNDS_ENABLED.get())); }
    private static Component vibrationLabel() { return Component.literal("Vibrering: " + enabled(PhoneClientConfig.VIBRATION_ENABLED.get())); }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        PhoneUi.drawPhone(graphics, font, left, top, "Innstillinger", "Tilpass HMN Phone", PhoneClientConfig.DARK_MODE.get());
        int secondary = PhoneClientConfig.DARK_MODE.get() ? 0xFF9EADC1 : 0xFF66768C;
        PhoneUi.drawString(graphics, font, "UTSEENDE OG BRUK", left + 13, top + 58, secondary, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= left + PhoneUi.WIDTH - 19 && mouseY >= top + 25 && mouseY <= top + 43) {
            onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
