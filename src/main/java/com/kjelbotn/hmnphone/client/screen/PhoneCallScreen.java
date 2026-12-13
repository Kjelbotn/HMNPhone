package com.kjelbotn.hmnphone.client.screen;

import com.kjelbotn.hmnphone.client.PhoneClientData;
import com.kjelbotn.hmnphone.common.PhoneNetwork;
import com.kjelbotn.hmnphone.config.PhoneClientConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Incoming and active call UI rendered inside the same compact phone frame. */
public final class PhoneCallScreen extends Screen {
    private final Screen returnScreen;
    private String controlsState = "";
    private int left;
    private int top;

    public PhoneCallScreen(Screen returnScreen) {
        super(Component.literal("HMN Phone · Samtale"));
        this.returnScreen = returnScreen;
    }

    @Override
    protected void init() {
        left = PhoneUi.left(width);
        top = PhoneUi.top(height);
        PhoneClientData.CurrentCall call = PhoneClientData.currentCall();
        controlsState = call == null ? "ended" : call.status() + ":" + call.incoming();

        if (call == null) {
            addButton("Lukk", left + 13, top + 165, PhoneUi.WIDTH - 26, 18, this::onClose);
        } else if (call.incoming() && "RINGING".equals(call.status())) {
            addButton("Svar", left + 13, top + 153, 46, 19, () -> PhoneNetwork.sendAction("answer", "", ""));
            addButton("Avvis", left + 65, top + 153, 46, 19, () -> PhoneNetwork.sendAction("decline", "", ""));
        } else if ("ANSWERED".equals(call.status())) {
            addButton("Avslutt", left + 13, top + 153, PhoneUi.WIDTH - 26, 19,
                    () -> PhoneNetwork.sendAction("end", "", ""));
        } else if ("RINGING".equals(call.status())) {
            addButton("Avbryt", left + 13, top + 153, PhoneUi.WIDTH - 26, 19,
                    () -> PhoneNetwork.sendAction("cancel", "", ""));
        } else {
            addButton("Lukk", left + 13, top + 165, PhoneUi.WIDTH - 26, 18, this::onClose);
        }
    }

    private void addButton(String label, int x, int y, int width, int height, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label).withStyle(style -> style.withFont(PhoneUi.PHONE_FONT)), button -> action.run())
                .bounds(x, y, width, height).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        PhoneDataCall data = currentCallView();
        String nextState = data == null ? "ended" : data.status() + ":" + data.incoming();
        if (!nextState.equals(controlsState)) {
            clearWidgets();
            init();
        }

        PhoneUi.drawPhone(graphics, font, left, top, "Telefon", "Samtale", PhoneClientConfig.DARK_MODE.get());
        int center = left + PhoneUi.WIDTH / 2;
        int primary = PhoneClientConfig.DARK_MODE.get() ? 0xFFEAF0F8 : 0xFF233247;
        int secondary = PhoneClientConfig.DARK_MODE.get() ? 0xFF9EADC1 : 0xFF66768C;

        if (data == null) {
            PhoneUi.drawCenteredString(graphics, font, "Samtalen er avsluttet", center, top + 91, primary);
        } else {
            PhoneUi.drawCenteredString(graphics, font, "●", center, top + 64, 0xFF28C477);
            PhoneUi.drawCenteredString(graphics, font, data.name(), center, top + 91, primary);
            PhoneUi.drawCenteredString(graphics, font, data.number(), center, top + 108, secondary);
            String state = data.incoming() && "RINGING".equals(data.status()) ? "Innkommende anrop"
                    : "ANSWERED".equals(data.status()) ? "Tilkoblet" : "Ringer…";
            PhoneUi.drawCenteredString(graphics, font, state, center, top + 129, secondary);
        }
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

    private PhoneDataCall currentCallView() {
        PhoneClientData.CurrentCall call = PhoneClientData.currentCall();
        return call == null ? null : new PhoneDataCall(call.name(), call.number(), call.status(), call.incoming());
    }

    private record PhoneDataCall(String name, String number, String status, boolean incoming) {}

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(returnScreen);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
