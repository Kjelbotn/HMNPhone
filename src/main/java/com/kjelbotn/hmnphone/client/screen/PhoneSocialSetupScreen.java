package com.kjelbotn.hmnphone.client.screen;

import com.kjelbotn.hmnphone.client.PhoneClientData;
import com.kjelbotn.hmnphone.common.PhoneNetwork;
import com.kjelbotn.hmnphone.config.PhoneClientConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

/** Registration screen for Minegram and SnapCraft. Passwords are hashed server-side. */
public final class PhoneSocialSetupScreen extends Screen {
    private final Screen home;
    private final String platform;
    private final String title;
    private EditBox usernameField;
    private EditBox passwordField;
    private long lastRequest;
    private int left;
    private int top;
    private String inlineError = "";

    public PhoneSocialSetupScreen(Screen home, String platform, String title) {
        super(Component.literal(title));
        this.home = home;
        this.platform = platform;
        this.title = title;
    }

    @Override
    protected void init() {
        left = PhoneUi.left(width);
        top = PhoneUi.top(height);
        PhoneNetwork.requestSnapshot(4);
        lastRequest = System.currentTimeMillis();
        addRenderableWidget(Button.builder(Component.literal("‹  Hjem").withStyle(style -> style.withFont(PhoneUi.PHONE_FONT)), button -> onClose())
                .bounds(left + 13, top + 204, PhoneUi.WIDTH - 26, 17).build());
        if (registered()) return;

        usernameField = new EditBox(font, left + 13, top + 82, PhoneUi.WIDTH - 26, 16, Component.literal("Brukernavn"));
        usernameField.setMaxLength(20);
        usernameField.setHint(Component.literal("3–20 tegn"));
        addRenderableWidget(usernameField);

        passwordField = new EditBox(font, left + 13, top + 119, PhoneUi.WIDTH - 26, 16, Component.literal("Passord"));
        passwordField.setMaxLength(64);
        passwordField.setHint(Component.literal("Velg tullepassord"));
        passwordField.setFormatter((value, cursor) ->
                FormattedCharSequence.forward("*".repeat(value.length()), Style.EMPTY));
        addRenderableWidget(passwordField);

        addRenderableWidget(Button.builder(Component.literal("Opprett konto").withStyle(style -> style.withFont(PhoneUi.PHONE_FONT)), button -> register())
                .bounds(left + 13, top + 145, PhoneUi.WIDTH - 26, 18).build());
    }

    private boolean registered() {
        return platform.equals("minegram") ? PhoneClientData.minegramRegistered() : PhoneClientData.snapcraftRegistered();
    }

    private void register() {
        String username = usernameField.getValue().strip();
        String password = passwordField.getValue();
        if (!username.matches("[A-Za-z0-9_]{3,20}") || password.length() < 4 || password.length() > 64) {
            inlineError = "Sjekk brukernavn/passord.";
            return;
        }
        PhoneNetwork.sendAction("social_register_" + platform, username, password);
        passwordField.setValue("");
        inlineError = "Oppretter konto…";
        PhoneNetwork.requestSnapshot(4);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (System.currentTimeMillis() - lastRequest >= 2000L) {
            PhoneNetwork.requestSnapshot(4);
            lastRequest = System.currentTimeMillis();
        }
        if (registered() && usernameField != null) {
            clearWidgets();
            usernameField = null;
            passwordField = null;
            addRenderableWidget(Button.builder(Component.literal("‹  Hjem").withStyle(style -> style.withFont(PhoneUi.PHONE_FONT)), button -> onClose())
                    .bounds(left + 13, top + 204, PhoneUi.WIDTH - 26, 17).build());
        }

        PhoneUi.drawPhone(graphics, font, left, top, title,
                registered() ? "Konto klar" : "Opprett konto", PhoneClientConfig.DARK_MODE.get());
        int center = left + PhoneUi.WIDTH / 2;
        int primary = PhoneClientConfig.DARK_MODE.get() ? 0xFFEAF0F8 : 0xFF233247;
        int secondary = PhoneClientConfig.DARK_MODE.get() ? 0xFF9EADC1 : 0xFF66768C;

        if (registered()) {
            String username = platform.equals("minegram") ? PhoneClientData.minegramUsername() : PhoneClientData.snapcraftUsername();
            PhoneUi.drawCenteredString(graphics, font, "@" + username, center, top + 91, 0xFF8BE2B0);
            PhoneUi.drawCenteredString(graphics, font, "Automatisk innlogging", center, top + 115, primary);
            PhoneUi.drawCenteredString(graphics, font, "via Minecraft-kontoen.", center, top + 130, secondary);
            PhoneUi.drawCenteredString(graphics, font, "Du trenger ikke logge inn igjen.", center, top + 153, secondary);
        } else {
            PhoneUi.drawString(graphics, font, "BRUKERNAVN", left + 13, top + 71, secondary, false);
            PhoneUi.drawString(graphics, font, "PASSORD", left + 13, top + 108, secondary, false);
            PhoneUi.drawCenteredString(graphics, font, "Bruk gjerne et køddepassord.", center, top + 171, 0xFFFFD27A);
            PhoneUi.drawCenteredString(graphics, font, "Ikke gjenbruk passord.", center, top + 184, secondary);
            if (!inlineError.isBlank()) PhoneUi.drawCenteredString(graphics, font, inlineError, center, top + 194, 0xFFFF8585);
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

    @Override
    public void onClose() {
        if (passwordField != null) passwordField.setValue("");
        if (minecraft != null) minecraft.setScreen(home);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
