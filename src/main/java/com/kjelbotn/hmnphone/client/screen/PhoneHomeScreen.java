package com.kjelbotn.hmnphone.client.screen;

import com.kjelbotn.hmnphone.config.PhoneClientConfig;
import com.kjelbotn.hmnphone.client.PhoneClientData;
import com.kjelbotn.hmnphone.common.PhoneNetwork;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * First-pass phone shell. App navigation and live app content will be added
 * as independent screens/components in subsequent development steps.
 */
public final class PhoneHomeScreen extends Screen {
    private static final int PHONE_WIDTH = 310;
    private static final int PHONE_HEIGHT = 470;
    private static final int PHONE_MARGIN = 20;
    private long lastSnapshotRequest;
    private enum Stage { OFF, WELCOME, SETUP, HOME }
    private Stage stage = Stage.OFF;
    private EditBox displayNameField;
    private String selectedNumber = "";
    private boolean setupSubmitted;
    private long setupSubmittedAt;

    public PhoneHomeScreen() {
        super(Component.literal("HMN Phone"));
    }

    @Override
    protected void init() {
        stage = PhoneClientData.loaded() && PhoneClientData.setupComplete() ? Stage.HOME : Stage.OFF;
        PhoneNetwork.requestSnapshot(4);
        lastSnapshotRequest = System.currentTimeMillis();
    }

    private void enterSetup() {
        stage = Stage.SETUP;
        clearWidgets();
        int panelLeft = width - PHONE_WIDTH - PHONE_MARGIN;
        int panelTop = height - PHONE_HEIGHT - PHONE_MARGIN;
        displayNameField = new EditBox(font, panelLeft + 43, panelTop + 154, 224, 22, Component.literal("Navn"));
        displayNameField.setMaxLength(24);
        displayNameField.setHint(Component.literal("Navnet ditt på mobilen"));
        addRenderableWidget(displayNameField);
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
        } else if (setupSubmitted && now - setupSubmittedAt > 3000L) {
            setupSubmitted = false;
            if (minecraft != null && minecraft.player != null)
                minecraft.player.displayClientMessage(Component.literal("§cKunne ikke lagre oppsettet. Velg et annet nummer og prøv igjen."), false);
        }
        if (now - lastSnapshotRequest >= 2500L) {
            PhoneNetwork.requestSnapshot(4);
            lastSnapshotRequest = now;
        }
        if (stage == Stage.OFF || stage == Stage.WELCOME || stage == Stage.SETUP) {
            renderOnboarding(graphics, mouseX, mouseY, partialTick);
            return;
        }

        int left = this.width - PHONE_WIDTH - PHONE_MARGIN;
        int top = this.height - PHONE_HEIGHT - PHONE_MARGIN;
        int right = left + PHONE_WIDTH;
        int bottom = top + PHONE_HEIGHT;

        // Device frame and screen.
        graphics.fill(left - 4, top - 4, right + 4, bottom + 4, 0xFF08090D);
        graphics.fill(left, top, right, bottom, PhoneClientConfig.DARK_MODE.get() ? 0xFF151923 : 0xFFF0F3F8);
        graphics.fill(left + 1, top + 1, right - 1, top + 5, 0xFF252D3B);

        // Status bar.
        graphics.drawString(this.font, "09:41", left + 18, top + 15, 0xFFFFFFFF, false);
        graphics.drawString(this.font, "HMN", right - 48, top + 15, 0xFFB8C5D8, false);

        // Header and date.
        graphics.drawCenteredString(this.font, "HMN Phone", left + PHONE_WIDTH / 2, top + 49, PhoneClientConfig.DARK_MODE.get() ? 0xFFFFFFFF : 0xFF172033);
        graphics.drawCenteredString(this.font, "Din verden. I lomma.", left + PHONE_WIDTH / 2, top + 66, PhoneClientConfig.DARK_MODE.get() ? 0xFF9CA9BD : 0xFF647087);
        if (PhoneClientData.loaded()) {
            graphics.drawCenteredString(this.font, PhoneClientData.phoneName() + "  ·  " + PhoneClientData.number(), left + PHONE_WIDTH / 2, top + 83, PhoneClientConfig.DARK_MODE.get() ? 0xFF8290A6 : 0xFF7B8799);
        }

        // App grid.
        String[][] apps = {
                {"Telefon", "Meldinger", "Kontakter", "Samtalelogg"},
                {"Varsler", "Kart", "YouTube", "Twitch"},
                {"Kamera", "Minegram", "SnapCraft", "Nettleser"},
                {"App Store", "Musikk", "Innstillinger", ""}
        };
        int[] colors = {
                0xFF35B96F, 0xFF3987E8, 0xFF43A6D9, 0xFFE34D4D,
                0xFF7653C7, 0xFF6D829B, 0xFFB85D91, 0xFFF1C928,
                0xFF65758B, 0xFF4B9BCE, 0xFF43A88C, 0xFF7B8494,
                0xFF3987E8, 0xFF6B7280, 0xFFE0A23B, 0xFF65758B
        };

        int cellWidth = 66;
        int cellHeight = 66;
        int gapX = 8;
        int startX = left + (PHONE_WIDTH - (cellWidth * 4 + gapX * 3)) / 2;
        int startY = top + 101;

        for (int index = 0; index < 15; index++) {
            int column = index % 4;
            int row = index / 4;
            int x = startX + column * (cellWidth + gapX);
            int y = startY + row * cellHeight;

            graphics.fill(x + 11, y, x + 55, y + 44, 0xFF252D3B);
            graphics.fill(x + 12, y + 1, x + 54, y + 43, colors[index]);
            graphics.drawCenteredString(this.font, appSymbol(index), x + 33, y + 14, 0xFFFFFFFF);
            graphics.drawCenteredString(this.font, apps[row][column], x + 33, y + 48, PhoneClientConfig.DARK_MODE.get() ? 0xFFE6EAF2 : 0xFF263247);

            // Small live notification badges on the relevant app icons.
            int badge = index == 1 ? PhoneClientData.unread() : (index == 0 || index == 3) ? PhoneClientData.missed() : 0;
            if (PhoneClientConfig.NOTIFICATIONS_ENABLED.get() && badge > 0) {
                int badgeRight = x + 59;
                graphics.fill(badgeRight - 15, y - 4, badgeRight + 1, y + 12, 0xFFE5484D);
                graphics.drawCenteredString(this.font, badge > 9 ? "9+" : Integer.toString(badge), badgeRight - 7, y - 1, 0xFFFFFFFF);
            }
        }

        // Dock.
        int dockTop = bottom - 66;
        graphics.fill(left + 15, dockTop, right - 15, bottom - 15, 0xAA30394A);
        graphics.drawCenteredString(this.font, "Telefon   SMS   Kontakter   Kamera",
                this.width / 2, dockTop + 24, 0xFFFFFFFF);

        graphics.drawCenteredString(this.font, "ESC  ·  Lukk telefon", this.width / 2, bottom + 15, 0xFF9CA9BD);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderOnboarding(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int left = width - PHONE_WIDTH - PHONE_MARGIN;
        int top = height - PHONE_HEIGHT - PHONE_MARGIN;
        int right = left + PHONE_WIDTH;
        int bottom = top + PHONE_HEIGHT;
        graphics.fill(left - 4, top - 4, right + 4, bottom + 4, 0xFF08090D);
        graphics.fill(left, top, right, bottom, 0xFF101722);
        graphics.drawCenteredString(font, "HMN", left + PHONE_WIDTH / 2, top + 35, 0xFFB8C5D8);

        if (stage == Stage.OFF) {
            graphics.drawCenteredString(font, "HMN Phone", left + PHONE_WIDTH / 2, top + 170, 0xFFFFFFFF);
            graphics.drawCenteredString(font, "Telefonen er slått av", left + PHONE_WIDTH / 2, top + 195, 0xFF9CA9BD);
            graphics.fill(left + PHONE_WIDTH / 2 - 38, top + 245, left + PHONE_WIDTH / 2 + 38, top + 321, 0xFF263448);
            graphics.fill(left + PHONE_WIDTH / 2 - 34, top + 249, left + PHONE_WIDTH / 2 + 34, top + 317, 0xFF35B96F);
            graphics.drawCenteredString(font, "⏻", left + PHONE_WIDTH / 2, top + 270, 0xFFFFFFFF);
            graphics.drawCenteredString(font, "Trykk for å slå på", left + PHONE_WIDTH / 2, top + 340, 0xFFE6EAF2);
        } else if (stage == Stage.WELCOME) {
            graphics.drawCenteredString(font, "Velkommen!", left + PHONE_WIDTH / 2, top + 145, 0xFFFFFFFF);
            graphics.drawCenteredString(font, "La oss sette opp din HMN Phone.", left + PHONE_WIDTH / 2, top + 177, 0xFFB8C5D8);
            graphics.drawCenteredString(font, "Du får ditt eget nummer og navn.", left + PHONE_WIDTH / 2, top + 198, 0xFFB8C5D8);
            graphics.fill(left + PHONE_WIDTH / 2 - 105, top + 260, left + PHONE_WIDTH / 2 + 105, top + 300, 0xFF35B96F);
            graphics.drawCenteredString(font, "Start oppsett", left + PHONE_WIDTH / 2, top + 274, 0xFFFFFFFF);
        } else {
            graphics.drawCenteredString(font, "Sett opp mobilen", left + PHONE_WIDTH / 2, top + 68, 0xFFFFFFFF);
            graphics.drawCenteredString(font, "Velg visningsnavn og telefonnummer", left + PHONE_WIDTH / 2, top + 91, 0xFFB8C5D8);
            graphics.drawString(font, "NAVN", left + 42, top + 118, 0xFF9CA9BD);
            graphics.drawString(font, "VELG ET NUMMER", left + 42, top + 174, 0xFF9CA9BD);
            var choices = PhoneClientData.numberChoices();
            for (int i = 0; i < choices.size(); i++) {
                int y = top + 197 + i * 31;
                boolean selected = choices.get(i).equals(selectedNumber);
                graphics.fill(left + 38, y, right - 38, y + 25, selected ? 0xFF267A55 : 0xFF263448);
                graphics.drawString(font, choices.get(i), left + 50, y + 8, 0xFFFFFFFF);
                if (selected) graphics.drawString(font, "✓", right - 58, y + 7, 0xFFFFFFFF);
            }
            if (choices.isEmpty()) graphics.drawCenteredString(font, "Henter ledige numre…", left + PHONE_WIDTH / 2, top + 220, 0xFFB8C5D8);
            graphics.fill(left + 38, bottom - 54, right - 38, bottom - 20, 0xFF35B96F);
            graphics.drawCenteredString(font, setupSubmitted ? "Lagrer oppsett…" : "Fullfør oppsett", left + PHONE_WIDTH / 2, bottom - 42, 0xFFFFFFFF);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private static String appSymbol(int index) {
        return switch (index) {
            case 0 -> "☎";
            case 1 -> "✉";
            case 2 -> "♙";
            case 3 -> "◷";
            case 4 -> "●";
            case 5 -> "⌖";
            case 6 -> "▶";
            case 7 -> "◉";
            case 8 -> "◎";
            case 9 -> "◎";
            case 10 -> "✦";
            case 11 -> "⌕";
            case 12 -> "A";
            case 13 -> "♫";
            case 14 -> "⚙";
            default -> "•";
        };
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && stage != Stage.HOME) {
            int panelLeft = width - PHONE_WIDTH - PHONE_MARGIN;
            int top = height - PHONE_HEIGHT - PHONE_MARGIN;
            if (stage == Stage.OFF && mouseX >= panelLeft + PHONE_WIDTH / 2 - 45 && mouseX <= panelLeft + PHONE_WIDTH / 2 + 45
                    && mouseY >= top + 240 && mouseY <= top + 325) {
                stage = PhoneClientData.loaded() && PhoneClientData.setupComplete() ? Stage.HOME : Stage.WELCOME;
                return true;
            }
            if (stage == Stage.WELCOME && mouseY >= top + 250 && mouseY <= top + 310) {
                enterSetup();
                return true;
            }
            if (stage == Stage.SETUP) {
                var choices = PhoneClientData.numberChoices();
                for (int i = 0; i < choices.size(); i++) {
                    int y = top + 197 + i * 31;
                    if (mouseY >= y && mouseY <= y + 25) {
                        selectedNumber = choices.get(i);
                        return true;
                    }
                }
                if (mouseX >= panelLeft + 38 && mouseX <= panelLeft + PHONE_WIDTH - 38
                        && mouseY >= top + PHONE_HEIGHT - 54 && mouseY <= top + PHONE_HEIGHT - 20 && !setupSubmitted) {
                    String name = displayNameField == null ? "" : displayNameField.getValue().strip();
                    if (name.isBlank() || selectedNumber.isBlank()) {
                        if (minecraft != null && minecraft.player != null)
                            minecraft.player.displayClientMessage(Component.literal("§cVelg navn og telefonnummer først."), false);
                    } else {
                        setupSubmitted = true;
                        setupSubmittedAt = System.currentTimeMillis();
                        PhoneNetwork.sendAction("setup", selectedNumber, name);
                        PhoneNetwork.requestSnapshot(4);
                    }
                    return true;
                }
                return super.mouseClicked(mouseX, mouseY, button);
            }
        }
        if (button == 0) {
            int top = this.height - PHONE_HEIGHT - PHONE_MARGIN;
            int panelLeft = this.width - PHONE_WIDTH - PHONE_MARGIN;
            int startX = panelLeft + (PHONE_WIDTH - (66 * 4 + 8 * 3)) / 2;
            int startY = top + 101;
            for (int index = 0; index < 15; index++) {
                int x = startX + (index % 4) * 74;
                int y = startY + (index / 4) * 66;
                if (mouseX >= x && mouseX <= x + 66 && mouseY >= y && mouseY <= y + 62) {
                    if (index == 14) Minecraft.getInstance().setScreen(new PhoneSettingsScreen(this));
                    else openApp(index);
                    return true;
                }
            }
            int dockTop = top + PHONE_HEIGHT - 66;
            if (mouseY >= dockTop && mouseY <= dockTop + 51) {
                int dockIndex = (int) ((mouseX - (panelLeft + 15)) / 70);
                if (dockIndex >= 0 && dockIndex < 4) {
                    openApp(dockIndex == 2 ? 2 : dockIndex == 3 ? 8 : dockIndex);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void openApp(int index) {
        String[] names = {"Telefon", "Meldinger", "Kontakter", "Samtalelogg", "Varsler",
                "Kart", "YouTube", "Twitch", "Kamera", "Minegram", "SnapCraft", "Nettleser",
                "App Store", "Musikk"};
        String[] subtitles = {"Ring spillere med HMN Phone", "SMS og samtaler", "Dine lagrede kontakter",
                "Innkommende og utgående anrop", "Nye meldinger og anrop", "Finn frem i verden",
                "Videoer fra verden", "Direktesendinger", "Ta bilder i Minecraft", "Del øyeblikk",
                "Korte bilder og meldinger", "Søk på nettet", "Finn apper", "Musikk og spillelister"};
        String[] descriptions = {"Tast inn et nummer eller bruk snarveiene", "Send SMS til andre spillere",
                "Administrer telefonkontaktene dine", "Se hvem du har ringt og hvem som har ringt deg",
                "Hold oversikt over aktivitet på telefonen", "Kart og posisjoner", "Se videoer med lyd",
                "Se direktesendinger", "Kameraet ditt", "Del bilder med andre spillere",
                "Send bilder til venner", "Nettleser", "Apper til HMN Phone", "Spill av musikk"};
        String[][] actions = {
                {"Ring", "Siste anrop", "Svar", "Avslutt"}, {"Ny melding", "Innboks", "Sendt"},
                {"Legg til kontakt", "Fjern kontakt", "Vis kontakter"}, {"Oppdater samtalelogg"},
                {"Oppdater varsler"}, {"Åpne kart", "Markører"}, {"Utforsk videoer", "Abonnementer"},
                {"Se direktesendinger", "Følger"}, {"Ta bilde", "Bilder"}, {"Ny publisering", "Aktivitetsfeed"},
                {"Ta bilde", "Send til kontakt"}, {"Søk"}, {"Installerte apper", "Butikk"}, {"Spilles nå", "Spillelister"}
        };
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
    public boolean isPauseScreen() {
        return false;
    }
}
