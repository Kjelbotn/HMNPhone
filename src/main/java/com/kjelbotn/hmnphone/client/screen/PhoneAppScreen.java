package com.kjelbotn.hmnphone.client.screen;

import com.kjelbotn.hmnphone.config.PhoneClientConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Shared in-phone app page with consistent navigation and visual styling. */
public final class PhoneAppScreen extends Screen {
    private final Screen home;
    private final String appName;
    private final String subtitle;
    private final String description;
    private final String[] actions;
    private int left;
    private int top;

    public PhoneAppScreen(Screen home, String appName, String subtitle, String description, String... actions) {
        super(Component.literal(appName));
        this.home = home;
        this.appName = appName;
        this.subtitle = subtitle;
        this.description = description;
        this.actions = actions;
    }

    @Override
    protected void init() {
        left = (width - 310) / 2;
        top = (height - 470) / 2;
        int y = top + 210;
        for (int i = 0; i < actions.length; i++) {
            final String action = actions[i];
            Button appAction = Button.builder(Component.literal(action), button -> {})
                    .bounds(left + 28, y + i * 38, 254, 30).build();
            appAction.active = false;
            addRenderableWidget(appAction);
        }
        addRenderableWidget(Button.builder(Component.literal("‹  Hjem"), button -> onClose())
                .bounds(left + 28, top + 410, 254, 30).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        int right = left + 310;
        int bottom = top + 470;
        boolean dark = PhoneClientConfig.DARK_MODE.get();
        graphics.fill(left - 4, top - 4, right + 4, bottom + 4, 0xFF08090D);
        graphics.fill(left, top, right, bottom, dark ? 0xFF151923 : 0xFFF0F3F8);
        graphics.fill(left + 1, top + 1, right - 1, top + 5, 0xFF252D3B);
        int primary = dark ? 0xFFFFFFFF : 0xFF172033;
        int secondary = dark ? 0xFF9CA9BD : 0xFF647087;
        graphics.drawString(font, "09:41", left + 18, top + 15, 0xFFFFFFFF, false);
        graphics.drawString(font, "HMN", right - 48, top + 15, 0xFFB8C5D8, false);
        graphics.drawCenteredString(font, appName, width / 2, top + 55, primary);
        graphics.drawCenteredString(font, subtitle, width / 2, top + 76, secondary);
        graphics.fill(left + 20, top + 112, right - 20, top + 185, dark ? 0xFF202938 : 0xFFE1E8F1);
        graphics.drawCenteredString(font, description, width / 2, top + 139, dark ? 0xFFE6EAF2 : 0xFF263247);
        graphics.drawCenteredString(font, "App-grensesnitt under utvikling", width / 2, top + 177, secondary);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(home);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
