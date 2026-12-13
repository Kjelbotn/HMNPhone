package com.kjelbotn.hmnphone.client.screen;

import com.kjelbotn.hmnphone.client.PhoneClientData;
import com.kjelbotn.hmnphone.common.PhoneNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Full-screen incoming and active call interface. */
public final class PhoneCallScreen extends Screen {
    private final Screen returnScreen;
    private String controlsState = "";

    public PhoneCallScreen(Screen returnScreen) {
        super(Component.literal("HMN Phone · Samtale"));
        this.returnScreen = returnScreen;
    }

    @Override
    protected void init() {
        int center = width / 2;
        int top = height / 2;
        PhoneClientData.CurrentCall call = PhoneClientData.currentCall();
        controlsState = call == null ? "ended" : call.status() + ":" + call.incoming();
        if (call == null) {
            addRenderableWidget(Button.builder(Component.literal("Lukk"), button -> onClose())
                    .bounds(center - 90, top + 75, 180, 24).build());
            return;
        }
        if (call.incoming() && "RINGING".equals(call.status())) {
            addRenderableWidget(Button.builder(Component.literal("Svar"), button ->
                    PhoneNetwork.sendAction("answer", "", ""))
                    .bounds(center - 100, top + 75, 95, 30).build());
            addRenderableWidget(Button.builder(Component.literal("Avvis"), button ->
                    PhoneNetwork.sendAction("decline", "", ""))
                    .bounds(center + 5, top + 75, 95, 30).build());
        } else if ("ANSWERED".equals(call.status())) {
            addRenderableWidget(Button.builder(Component.literal("Avslutt samtale"), button ->
                    PhoneNetwork.sendAction("end", "", ""))
                    .bounds(center - 100, top + 75, 200, 30).build());
        } else if ("RINGING".equals(call.status())) {
            addRenderableWidget(Button.builder(Component.literal("Avbryt anrop"), button ->
                    PhoneNetwork.sendAction("cancel", "", ""))
                    .bounds(center - 100, top + 75, 200, 30).build());
        } else {
            addRenderableWidget(Button.builder(Component.literal("Lukk"), button -> onClose())
                    .bounds(center - 90, top + 75, 180, 24).build());
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        int center = width / 2;
        int top = height / 2;
        PhoneClientData.CurrentCall call = PhoneClientData.currentCall();
        String nextControlsState = call == null ? "ended" : call.status() + ":" + call.incoming();
        if (!nextControlsState.equals(controlsState)) {
            clearWidgets();
            init();
        }
        graphics.fill(center - 155, top - 125, center + 155, top + 120, 0xFF151923);
        graphics.drawCenteredString(font, "HMN PHONE", center, top - 100, 0xFF9CA9BD);
        if (call == null) {
            graphics.drawCenteredString(font, "Samtalen er avsluttet", center, top - 20, 0xFFFFFFFF);
        } else {
            graphics.drawCenteredString(font, call.name(), center, top - 45, 0xFFFFFFFF);
            graphics.drawCenteredString(font, call.number(), center, top - 22, 0xFFB8C5D8);
            String state = call.incoming() && "RINGING".equals(call.status())
                    ? "Innkommende anrop…" : "ANSWERED".equals(call.status()) ? "Samtalen er tilkoblet" : "Ringer…";
            graphics.drawCenteredString(font, state, center, top + 12, 0xFF9CA9BD);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(returnScreen);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
