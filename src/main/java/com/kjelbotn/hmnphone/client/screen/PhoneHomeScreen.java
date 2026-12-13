package com.kjelbotn.hmnphone.client.screen;

import com.kjelbotn.hmnphone.client.PhoneClientData;
import com.kjelbotn.hmnphone.common.PhoneNetwork;
import com.kjelbotn.hmnphone.config.PhoneClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Compact, bottom-right HMN Phone launcher. The game world remains visible behind it. */
public final class PhoneHomeScreen extends Screen {
    private static final int[] LAUNCHER_APPS = {0, 1, 2, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, -1, 14};
    private enum Stage { OFF, WELCOME, SETUP, HOME }
    private Stage stage = Stage.OFF;
    private EditBox displayNameField;
    private String selectedNumber = "";
    private String inlineError = "";
    private boolean setupSubmitted;
    private long setupSubmittedAt;
    private long lastSnapshotRequest;

    public PhoneHomeScreen() {
        super(Component.literal("HMN Phone"));
    }

    @Override
    protected void init() {
        stage = PhoneClientData.loaded() && PhoneClientData.setupComplete() ? Stage.HOME : Stage.OFF;
        PhoneNetwork.requestSnapshot(4);
        lastSnapshotRequest = System.currentTimeMillis();
        if (stage == Stage.SETUP) createSetupField();
    }

    private int panelLeft() { return PhoneUi.left(width); }
    private int panelTop() { return PhoneUi.top(height); }

    private void createSetupField() {
        int x = panelLeft() + 13;
        int y = panelTop() + 75;
        displayNameField = new EditBox(font, x, y, PhoneUi.WIDTH - 26, 17, Component.literal("Navn"));
        displayNameField.setMaxLength(24);
        displayNameField.setHint(Component.literal("Navnet ditt"));
        addRenderableWidget(displayNameField);
    }

    private void enterSetup() {
        stage = Stage.SETUP;
        inlineError = "";
        clearWidgets();
        createSetupField();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        long now = System.currentTimeMillis();
        if ((stage == Stage.OFF || stage == Stage.WELCOME) && PhoneClientData.loaded() && PhoneClientData.setupComplete()) {
            stage = Stage.HOME;
        }
        if (stage == Stage.SETUP && PhoneClientData.setupComplete()) {
            stage = Stage.HOME;
            setupSubmitted = false;
            clearWidgets();
        } else if (setupSubmitted && now - setupSubmittedAt > 3500L) {
            setupSubmitted = false;
            inlineError = "Kunne ikke lagre. Prøv igjen.";
        }
        if (now - lastSnapshotRequest >= 2000L) {
            PhoneNetwork.requestSnapshot(4);
            lastSnapshotRequest = now;
        }

        int left = panelLeft();
        int top = panelTop();
        PhoneUi.drawPhone(graphics, font, left, top, "", "", PhoneClientConfig.DARK_MODE.get());

        switch (stage) {
            case OFF -> renderOff(graphics, left, top);
            case WELCOME -> renderWelcome(graphics, left, top);
            case SETUP -> renderSetup(graphics, left, top);
            case HOME -> renderHome(graphics, left, top);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderOff(GuiGraphics g, int left, int top) {
        int center = left + PhoneUi.WIDTH / 2;
        PhoneUi.drawCenteredString(g, font, "Telefonen er slått av", center, top + 78, 0xFFBCC8D8);
        PhoneUi.fillRounded(g, center - 20, top + 104, 40, 40, 20, 0xFF25364A);
        PhoneUi.fillRounded(g, center - 17, top + 107, 34, 34, 17, 0xFF16A765);
        PhoneUi.drawCenteredString(g, font, "⏻", center, top + 118, 0xFFFFFFFF);
        PhoneUi.drawCenteredString(g, font, "Trykk for å slå på", center, top + 153, 0xFF9EADC0);
    }

    private void renderWelcome(GuiGraphics g, int left, int top) {
        int center = left + PhoneUi.WIDTH / 2;
        PhoneUi.drawCenteredString(g, font, "Velkommen!", center, top + 68, 0xFFF4F7FB);
        PhoneUi.drawCenteredString(g, font, "Din egen mobil i HMN.", center, top + 91, 0xFFB7C5D8);
        PhoneUi.drawCenteredString(g, font, "Velg navn og nummer.", center, top + 104, 0xFFB7C5D8);
        PhoneUi.drawPillButton(g, font, left + 13, top + 134, PhoneUi.WIDTH - 26, 21, "Start oppsett", 0xFF16A765);
        PhoneUi.drawCenteredString(g, font, "Du kan endre apper senere", center, top + 169, 0xFF8F9DB0);
    }

    private static String formatNumber(String value) {
        if (value == null || value.length() != 8) return value == null ? "" : value;
        return value.substring(0, 3) + " " + value.substring(3, 5) + " " + value.substring(5);
    }

    private void renderSetup(GuiGraphics g, int left, int top) {
        int center = left + PhoneUi.WIDTH / 2;
        PhoneUi.drawCenteredString(g, font, "Sett opp mobilen", center, top + 55, 0xFFF4F7FB);
        PhoneUi.drawString(g, font, "VISNINGSNAVN", left + 14, top + 65, 0xFF9EADC0, false);
        PhoneUi.drawString(g, font, "VELG NUMMER", left + 14, top + 98, 0xFF9EADC0, false);
        var choices = PhoneClientData.numberChoices();
        for (int i = 0; i < choices.size(); i++) {
            int y = top + 108 + i * 17;
            boolean selected = choices.get(i).equals(selectedNumber);
            PhoneUi.fillRounded(g, left + 13, y, PhoneUi.WIDTH - 26, 14, 5,
                    selected ? 0xFF176D4B : 0xFF263449);
            PhoneUi.drawString(g, font, formatNumber(choices.get(i)), left + 20, y + 3, 0xFFF3F6FA, false);
            if (selected) PhoneUi.drawString(g, font, "✓", left + PhoneUi.WIDTH - 24, y + 3, 0xFF8BE2B0, false);
        }
        if (choices.isEmpty()) {
            PhoneUi.drawCenteredString(g, font, "Henter numre…", center, top + 139, 0xFFB7C5D8);
        }
        PhoneUi.drawPillButton(g, font, left + 13, top + 197, PhoneUi.WIDTH - 26, 18,
                setupSubmitted ? "Lagrer…" : "Fullfør oppsett", 0xFF16A765);
        if (!inlineError.isBlank()) PhoneUi.drawCenteredString(g, font, inlineError, center, top + 218, 0xFFFF8585);
    }

    private void renderHome(GuiGraphics g, int left, int top) {
        int startX = left + 5;
        int startY = top + PhoneUi.GRID_START_Y;
        PhoneUi.drawString(g, font, "Hjem", left + 10, top + 29,
                PhoneClientConfig.DARK_MODE.get() ? 0xFFF4F7FC : 0xFF26364B, false);
        PhoneUi.drawString(g, font, "Din verden", left + 10, top + 39,
                PhoneClientConfig.DARK_MODE.get() ? 0xFF9EADC1 : 0xFF718198, false);
        for (int slot = 0; slot < LAUNCHER_APPS.length; slot++) {
            int appId = LAUNCHER_APPS[slot];
            if (appId < 0) continue;
            int column = slot % 3;
            int row = slot / 3;
            int x = startX + column * PhoneUi.GRID_STEP_X;
            int y = startY + row * PhoneUi.GRID_STEP_Y;
            boolean badge = PhoneClientConfig.NOTIFICATIONS_ENABLED.get()
                    && ((appId == 1 && PhoneClientData.unread() > 0)
                    || (appId == 0 && PhoneClientData.missed() > 0));
            PhoneUi.drawAppIcon(g, font, appId, x + 9, y, badge);
            String label = PhoneUi.appName(appId);
            PhoneUi.drawCenteredString(g, font, font.plainSubstrByWidth(label, 36), x + 19, y + 21,
                    PhoneClientConfig.DARK_MODE.get() ? 0xFFE7EDF7 : 0xFF263448);
        }

        // Translucent iOS-style dock with the three everyday apps.
        PhoneUi.fillRounded(g, left + 8, top + 197, PhoneUi.WIDTH - 16, 25, 12,
                PhoneClientConfig.DARK_MODE.get() ? 0xC8324054 : 0xC9FFFFFF);
        PhoneUi.drawAppIcon(g, font, 0, left + 17, top + 199, false);
        PhoneUi.drawAppIcon(g, font, 1, left + 52, top + 199, PhoneClientData.unread() > 0);
        PhoneUi.drawAppIcon(g, font, 2, left + 87, top + 199, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int left = panelLeft();
        int top = panelTop();
        if (mouseX < left || mouseX > left + PhoneUi.WIDTH || mouseY < top || mouseY > top + PhoneUi.HEIGHT)
            return super.mouseClicked(mouseX, mouseY, button);

        // Small close control in the status/header area.
        if (mouseX >= left + PhoneUi.WIDTH - 18 && mouseY >= top + 25 && mouseY <= top + 43) {
            Minecraft.getInstance().setScreen(null);
            return true;
        }

        if (stage == Stage.OFF) {
            if (mouseY >= top + 102 && mouseY <= top + 150) {
                stage = PhoneClientData.loaded() && PhoneClientData.setupComplete() ? Stage.HOME : Stage.WELCOME;
            }
            return true;
        }
        if (stage == Stage.WELCOME) {
            if (mouseY >= top + 130 && mouseY <= top + 158) enterSetup();
            return true;
        }
        if (stage == Stage.SETUP) {
            var choices = PhoneClientData.numberChoices();
            for (int i = 0; i < choices.size(); i++) {
                int y = top + 108 + i * 17;
                if (mouseX >= left + 13 && mouseX <= left + PhoneUi.WIDTH - 13
                        && mouseY >= y && mouseY <= y + 14) {
                    selectedNumber = choices.get(i);
                    return true;
                }
            }
            if (mouseY >= top + 197 && mouseY <= top + 216 && !setupSubmitted) {
                String name = displayNameField == null ? "" : displayNameField.getValue().strip();
                if (name.isBlank() || selectedNumber.isBlank()) {
                    inlineError = "Velg navn og nummer først.";
                } else {
                    setupSubmitted = true;
                    setupSubmittedAt = System.currentTimeMillis();
                    inlineError = "";
                    PhoneNetwork.sendAction("setup", selectedNumber, name);
                    PhoneNetwork.requestSnapshot(4);
                }
                return true;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }

        int gridLeft = left + 5;
        int gridTop = top + PhoneUi.GRID_START_Y;
        for (int slot = 0; slot < LAUNCHER_APPS.length; slot++) {
            int appId = LAUNCHER_APPS[slot];
            if (appId < 0) continue;
            int x = gridLeft + (slot % 3) * PhoneUi.GRID_STEP_X;
            int y = gridTop + (slot / 3) * PhoneUi.GRID_STEP_Y;
            if (mouseX >= x && mouseX <= x + 37 && mouseY >= y - 1 && mouseY <= y + 27) {
                if (appId == 14) Minecraft.getInstance().setScreen(new PhoneSettingsScreen(this));
                else openApp(appId);
                return true;
            }
        }

        int dockY = top + 200;
        if (mouseY >= dockY && mouseY <= dockY + 19 && mouseX >= left + 9 && mouseX <= left + PhoneUi.WIDTH - 9) {
            int dockIndex = Math.min(2, Math.max(0, (int) ((mouseX - left - 9) / 32)));
            openApp(dockIndex);
            return true;
        }
        return true;
    }

    private void openApp(int index) {
        String[] names = {"Telefon", "Meldinger", "Kontakter", "Samtalelogg", "Varsler",
                "Kart", "YouTube", "Twitch", "Kamera", "Minegram", "SnapCraft", "Nettleser",
                "App Store", "Musikk"};
        String[] subtitles = {"Ring andre spillere", "SMS og samtaler", "Dine lagrede kontakter",
                "Innkommende og utgående", "Aktivitet på telefonen", "Finn frem i verden",
                "Videoer fra verden", "Direktesendinger", "Ta bilder i Minecraft", "Del øyeblikk",
                "Bilder og meldinger", "Søk på nettet", "Apper til mobilen", "Musikk og spillelister"};
        String[] descriptions = {"Tast inn et nummer og ring", "Send SMS til andre spillere",
                "Administrer telefonkontaktene dine", "Se anropshistorikken din",
                "Uleste meldinger og ubesvarte anrop", "Kartfunksjonen kommer senere",
                "Videofunksjonen kommer senere", "Direktesendinger kommer senere",
                "Kameraet kommer senere", "Opprett Minegram-konto", "Opprett SnapCraft-konto",
                "Nettleseren kommer senere", "Appbutikken kommer senere", "Musikkspilleren kommer senere"};
        String[][] actions = {
                {"Ring", "Siste anrop", "Svar", "Avslutt"}, {"Send SMS", "Innboks"}, {"Legg til kontakt", "Fjern kontakt"},
                {"Oppdater"}, {"Oppdater"}, {"Åpne kart"}, {"Utforsk videoer"}, {"Se direktesendinger"},
                {"Ta bilde"}, {"Ny publisering"}, {"Ta bilde"}, {"Søk"}, {"Installerte apper"}, {"Spilles nå"}
        };
        if (index == 1) {
            Minecraft.getInstance().setScreen(new PhoneMessagesScreen(this));
            return;
        }
        if (index == 9) {
            Minecraft.getInstance().setScreen(new PhoneSocialSetupScreen(this, "minegram", "Minegram"));
            return;
        }
        if (index == 10) {
            Minecraft.getInstance().setScreen(new PhoneSocialSetupScreen(this, "snapcraft", "SnapCraft"));
            return;
        }
        Minecraft.getInstance().setScreen(new PhoneAppScreen(this, names[index], subtitles[index],
                descriptions[index], index, actions[index]));
    }

    @Override
    public void onClose() {
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
