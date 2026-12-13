package com.kjelbotn.hmnphone.client.screen;

import com.kjelbotn.hmnphone.client.PhoneClientData;
import com.kjelbotn.hmnphone.common.PhoneNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

/** Registration screen for HMN social apps. Credentials are hashed server-side. */
public final class PhoneSocialSetupScreen extends Screen {
    private final Screen home;
    private final String platform;
    private final String title;
    private EditBox usernameField;
    private EditBox passwordField;
    private long lastRequest;

    public PhoneSocialSetupScreen(Screen home, String platform, String title) {
        super(Component.literal(title));
        this.home = home;
        this.platform = platform;
        this.title = title;
    }

    @Override
    protected void init() {
        PhoneNetwork.requestSnapshot(4);
        lastRequest = System.currentTimeMillis();
        if (registered()) return;
        int panelLeft = width - 310;
        int panelTop = height - 260;
        int center = panelLeft + 145;
        usernameField = new EditBox(font, center - 110, panelTop + 82, 220, 24, Component.literal("Brukernavn"));
        usernameField.setMaxLength(20);
        usernameField.setHint(Component.literal("3–20 tegn, bokstaver/tall/_"));
        addRenderableWidget(usernameField);
        passwordField = new EditBox(font, center - 110, panelTop + 118, 220, 24, Component.literal("Passord"));
        passwordField.setMaxLength(64);
        passwordField.setHint(Component.literal("Velg et tullepassord"));
        passwordField.setFormatter((value, cursor) ->
                FormattedCharSequence.forward("*".repeat(value.length()), Style.EMPTY));
        addRenderableWidget(passwordField);
        addRenderableWidget(Button.builder(Component.literal("Opprett konto"), button -> register())
                .bounds(center - 110, panelTop + 154, 220, 27).build());
    }

    private boolean registered() {
        return platform.equals("minegram") ? PhoneClientData.minegramRegistered() : PhoneClientData.snapcraftRegistered();
    }

    private void register() {
        String username = usernameField.getValue().strip();
        String password = passwordField.getValue();
        if (!username.matches("[A-Za-z0-9_]{3,20}") || password.length() < 4 || password.length() > 64) {
            if (minecraft != null && minecraft.player != null)
                minecraft.player.displayClientMessage(Component.literal("§cBrukernavn må ha 3–20 tegn. Passord må ha 4–64 tegn."), false);
            return;
        }
        PhoneNetwork.sendAction("social_register_" + platform, username, password);
        passwordField.setValue("");
        PhoneNetwork.requestSnapshot(4);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (System.currentTimeMillis() - lastRequest >= 2500L) {
            PhoneNetwork.requestSnapshot(4);
            lastRequest = System.currentTimeMillis();
        }
        if (registered() && usernameField != null) {
            clearWidgets();
            usernameField = null;
            passwordField = null;
        }
        int center = width - 165;
        int top = height - 145;
        graphics.fill(center - 145, top - 115, center + 145, top + 125, 0xFF151923);
        graphics.drawCenteredString(font, title, center, top - 90, 0xFFFFFFFF);
        if (registered()) {
            String username = platform.equals("minegram") ? PhoneClientData.minegramUsername() : PhoneClientData.snapcraftUsername();
            graphics.drawCenteredString(font, "@" + username, center, top - 15, 0xFF8DE0AA);
            graphics.drawCenteredString(font, "Du logges inn automatisk med Minecraft-kontoen din.", center, top + 12, 0xFFB8C5D8);
            graphics.drawCenteredString(font, "Du trenger ikke logge inn igjen.", center, top + 31, 0xFFB8C5D8);
        } else {
            graphics.drawCenteredString(font, "Opprett kontoen din", center, top - 67, 0xFFB8C5D8);
            graphics.drawCenteredString(font, "Bruk gjerne et rent køddepassord.", center, top + 76, 0xFFFFD27A);
            graphics.drawCenteredString(font, "Ikke bruk passordet fra andre tjenester.", center, top + 92, 0xFF9CA9BD);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        if (passwordField != null) passwordField.setValue("");
        if (minecraft != null) minecraft.setScreen(home);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
