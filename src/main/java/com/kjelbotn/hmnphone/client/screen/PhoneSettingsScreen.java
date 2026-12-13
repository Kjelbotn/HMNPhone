package com.kjelbotn.hmnphone.client.screen;

import com.kjelbotn.hmnphone.config.PhoneClientConfig;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * First functional settings page. Values are backed by NeoForge's client
 * config and therefore persist between game sessions.
 */
public final class PhoneSettingsScreen extends Screen {
    private final Screen parent;
    private int panelLeft;
    private int panelTop;

    public PhoneSettingsScreen(Screen parent) {
        super(Component.literal("Innstillinger"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        panelLeft = (this.width - 310) / 2;
        panelTop = (this.height - 430) / 2;

        int buttonX = panelLeft + 25;
        int buttonWidth = 260;
        int buttonHeight = 28;
        int gap = 39;
        int y = panelTop + 105;

        addRenderableWidget(Button.builder(darkModeLabel(), button -> {
            PhoneClientConfig.DARK_MODE.set(!PhoneClientConfig.DARK_MODE.get());
            button.setMessage(darkModeLabel());
        }).bounds(buttonX, y, buttonWidth, buttonHeight).build());

        addRenderableWidget(Button.builder(notificationsLabel(), button -> {
            PhoneClientConfig.NOTIFICATIONS_ENABLED.set(!PhoneClientConfig.NOTIFICATIONS_ENABLED.get());
            button.setMessage(notificationsLabel());
        }).bounds(buttonX, y + gap, buttonWidth, buttonHeight).build());

        addRenderableWidget(Button.builder(soundLabel(), button -> {
            PhoneClientConfig.UI_SOUNDS_ENABLED.set(!PhoneClientConfig.UI_SOUNDS_ENABLED.get());
            button.setMessage(soundLabel());
        }).bounds(buttonX, y + gap * 2, buttonWidth, buttonHeight).build());

        addRenderableWidget(Button.builder(vibrationLabel(), button -> {
            PhoneClientConfig.VIBRATION_ENABLED.set(!PhoneClientConfig.VIBRATION_ENABLED.get());
            button.setMessage(vibrationLabel());
        }).bounds(buttonX, y + gap * 3, buttonWidth, buttonHeight).build());

        addRenderableWidget(Button.builder(Component.literal("Ferdig"), button -> onClose())
                .bounds(buttonX, panelTop + 355, buttonWidth, 30).build());
    }

    private static Component darkModeLabel() {
        return Component.literal("Mørkt utseende: " + enabled(PhoneClientConfig.DARK_MODE.get()));
    }

    private static Component notificationsLabel() {
        return Component.literal("Varsler: " + enabled(PhoneClientConfig.NOTIFICATIONS_ENABLED.get()));
    }

    private static Component soundLabel() {
        return Component.literal("Grensesnittlyder: " + enabled(PhoneClientConfig.UI_SOUNDS_ENABLED.get()));
    }

    private static Component vibrationLabel() {
        return Component.literal("Vibrering: " + enabled(PhoneClientConfig.VIBRATION_ENABLED.get()));
    }

    private static String enabled(boolean value) {
        return value ? "PÅ" : "AV";
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);

        int left = panelLeft;
        int top = panelTop;
        int right = left + 310;
        int bottom = top + 430;
        int panelColor = PhoneClientConfig.DARK_MODE.get() ? 0xFF171D29 : 0xFFF0F3F8;
        int primaryText = PhoneClientConfig.DARK_MODE.get() ? 0xFFFFFFFF : 0xFF172033;
        int secondaryText = PhoneClientConfig.DARK_MODE.get() ? 0xFF9EACC1 : 0xFF647087;

        graphics.fill(left - 4, top - 4, right + 4, bottom + 4, 0xFF08090D);
        graphics.fill(left, top, right, bottom, panelColor);
        graphics.drawCenteredString(this.font, "Innstillinger", this.width / 2, top + 30, primaryText);
        graphics.drawCenteredString(this.font, "Tilpass HMN Phone", this.width / 2, top + 51, secondaryText);
        graphics.drawString(this.font, "UTSEENDE OG BRUK", left + 25, top + 82, secondaryText);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
