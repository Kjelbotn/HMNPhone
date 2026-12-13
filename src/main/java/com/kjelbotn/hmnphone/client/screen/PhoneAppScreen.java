package com.kjelbotn.hmnphone.client.screen;

import com.kjelbotn.hmnphone.config.PhoneClientConfig;
import com.kjelbotn.hmnphone.client.PhoneClientData;
import com.kjelbotn.hmnphone.common.PhoneNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** In-phone app pages backed by server-authoritative phone actions. */
public final class PhoneAppScreen extends Screen {
    private final Screen home;
    private final String appName;
    private final String subtitle;
    private final String description;
    private final int appId;
    private final String[] actions;
    private EditBox numberField;
    private EditBox messageField;
    private int left;
    private int top;
    private long lastSnapshotRequest;
    private String selectedConversationNumber = "";

    public PhoneAppScreen(Screen home, String appName, String subtitle, String description, int appId, String... actions) {
        super(Component.literal(appName));
        this.home = home;
        this.appName = appName;
        this.subtitle = subtitle;
        this.description = description;
        this.appId = appId;
        this.actions = actions;
    }

    @Override
    protected void init() {
        left = (width - 310) / 2;
        top = (height - 470) / 2;
        if (appId >= 0 && appId <= 4) {
            PhoneNetwork.requestSnapshot(appId);
            lastSnapshotRequest = System.currentTimeMillis();
        }
        if (appId == 0 || appId == 1 || appId == 2) {
            numberField = new EditBox(font, left + 28, top + 205, 254, 25, Component.literal("Telefonnummer"));
            numberField.setMaxLength(16);
            numberField.setHint(Component.literal("461 25 167"));
            addRenderableWidget(numberField);
        }
        if (appId == 1) {
            messageField = new EditBox(font, left + 28, top + 240, 254, 25, Component.literal("Melding"));
            messageField.setMaxLength(500);
            messageField.setHint(Component.literal("Skriv en melding…"));
            addRenderableWidget(messageField);
        }
        if (appId == 0) {
            addDialPad();
            addAction("Ring", left + 28, top + 355, 122, 27, () -> runNumberCommand("phone call "));
            addAction("Samtalelogg", left + 160, top + 355, 122, 27, () -> openRelatedApp(3));
            addAction("Svar", left + 28, top + 388, 78, 25, () -> runCommand("phone call answer"));
            addAction("Avvis", left + 110, top + 388, 78, 25, () -> runCommand("phone call decline"));
            addAction("Avslutt", left + 192, top + 388, 90, 25, () -> runCommand("phone call end"));
        } else if (appId == 1) {
            addAction("Send SMS", left + 28, top + 275, 254, 29, this::runMessageCommand);
            addAction("Alle meldinger", left + 28, top + 311, 254, 29, () -> { selectedConversationNumber = ""; PhoneNetwork.requestSnapshot(appId); });
        } else if (appId == 2) {
            addAction("Legg til kontakt", left + 28, top + 245, 254, 29, () -> runNumberCommand("phone contact add "));
            addAction("Fjern kontakt", left + 28, top + 280, 254, 29, () -> runNumberCommand("phone contact remove "));
            addAction("Vis kontakter", left + 28, top + 315, 254, 29, () -> PhoneNetwork.requestSnapshot(appId));
        } else if (appId == 3) {
            addAction("Oppdater", left + 28, top + 230, 254, 30, () -> PhoneNetwork.requestSnapshot(appId));
        } else if (appId == 4) {
            addAction("Oppdater varsler", left + 28, top + 230, 254, 30, () -> PhoneNetwork.requestSnapshot(appId));
            addAction("Åpne innboks", left + 28, top + 267, 254, 30, () -> openRelatedApp(1));
        } else {
            for (int i = 0; i < actions.length && i < 4; i++) {
                Button unavailable = Button.builder(Component.literal(actions[i] + " · Kommer senere"), button -> {})
                        .bounds(left + 28, top + 230 + i * 36, 254, 29).build();
                unavailable.active = false;
                addRenderableWidget(unavailable);
            }
        }
        addRenderableWidget(Button.builder(Component.literal("‹  Hjem"), button -> onClose())
                .bounds(left + 28, top + 430, 254, 25).build());
    }

    private void openRelatedApp(int target) {
        String[] names = {"Telefon", "Meldinger", "Kontakter", "Samtalelogg", "Varsler"};
        String[] subtitles = {"Ring spillere med HMN Phone", "SMS og samtaler", "Dine lagrede kontakter",
                "Innkommende og utgående anrop", "Nye meldinger og anrop"};
        String[] descriptions = {"Tast inn et nummer eller bruk snarveiene", "Send SMS til andre spillere",
                "Administrer telefonkontaktene dine", "Se hvem du har ringt og hvem som har ringt deg",
                "Hold oversikt over aktivitet på telefonen"};
        Minecraft.getInstance().setScreen(new PhoneAppScreen(home, names[target], subtitles[target],
                descriptions[target], target));
    }

    private void addDialPad() {
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#"};
        for (int i = 0; i < keys.length; i++) {
            final String key = keys[i];
            int column = i % 3;
            int row = i / 3;
            addAction(key, left + 50 + column * 72, top + 236 + row * 29, 62, 25,
                    () -> numberField.setValue(numberField.getValue() + key));
        }
    }

    private void addAction(String label, int x, int y, int width, int height, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), button -> action.run())
                .bounds(x, y, width, height).build());
    }

    private String number() {
        return numberField == null ? "" : numberField.getValue().replace(" ", "").replace("-", "");
    }

    private String message() {
        return messageField == null ? "" : messageField.getValue().strip();
    }

    private void runNumberCommand(String prefix) {
        if (!number().matches("\\d{8}")) {
            showLocalError("Skriv inn et gyldig nummer med 8 siffer.");
            return;
        }
        String action = prefix.startsWith("phone call ") ? "call"
                : prefix.startsWith("phone contact add ") ? "contact_add" : "contact_remove";
        PhoneNetwork.sendAction(action, number(), "");
        PhoneNetwork.requestSnapshot(appId);
    }

    private void runMessageCommand() {
        if (!number().matches("\\d{8}") || message().isBlank()) {
            showLocalError("Fyll inn et gyldig nummer og en melding.");
            return;
        }
        PhoneNetwork.sendAction("message", number(), message());
        messageField.setValue("");
        PhoneNetwork.requestSnapshot(appId);
    }

    private void showLocalError(String text) {
        if (minecraft != null && minecraft.player != null) {
            minecraft.player.displayClientMessage(Component.literal("§c" + text), false);
        }
    }

    private void runCommand(String command) {
        String action = switch (command) {
            case "phone call answer" -> "answer";
            case "phone call decline" -> "decline";
            case "phone call end" -> "end";
            default -> "";
        };
        if (!action.isEmpty()) PhoneNetwork.sendAction(action, "", "");
        if (appId >= 0 && appId <= 4) PhoneNetwork.requestSnapshot(appId);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        long now = System.currentTimeMillis();
        if (appId >= 0 && appId <= 4 && now - lastSnapshotRequest >= 2500L) {
            PhoneNetwork.requestSnapshot(appId);
            lastSnapshotRequest = now;
        }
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
        if (appId >= 0 && appId <= 4) {
            graphics.drawString(font, "MITT NUMMER: " + PhoneClientData.number(), left + 24, top + 171, secondary, false);
            java.util.List<String> rows = switch (appId) {
                case 2 -> PhoneClientData.contacts();
                case 3 -> PhoneClientData.calls();
                case 4 -> java.util.List.of("Uleste meldinger: " + PhoneClientData.unread(), "Ubesvarte anrop: " + PhoneClientData.missed());
                case 1 -> PhoneClientData.messageEntries().stream()
                        .filter(item -> selectedConversationNumber.isBlank()
                                || item.number().replace(" ", "").equals(selectedConversationNumber))
                        .map(item -> (item.incoming() ? "Fra " : "Til ") + item.name() + ": " + item.body())
                        .toList();
                default -> java.util.List.of();
            };
            int listY = appId == 1 || appId == 2 ? top + 350 : appId == 4 ? top + 310 : top + 275;
            int maxRows = appId == 3 ? 7 : appId == 1 || appId == 2 ? 4 : 5;
            if (!PhoneClientData.loaded()) {
                graphics.drawString(font, "Henter data fra serveren…", left + 24, listY, secondary, false);
            } else if (rows.isEmpty() && appId != 0) {
                graphics.drawString(font, "Ingen oppføringer ennå.", left + 24, listY, secondary, false);
            } else {
                int first = Math.max(0, rows.size() - maxRows);
                for (int i = first; i < rows.size(); i++) {
                    String line = font.plainSubstrByWidth(rows.get(i), 250);
                    graphics.drawString(font, line, left + 24, listY + (i - first) * 15, primary, false);
                }
            }
        }
        if (appId == 0 || appId == 1 || appId == 2) graphics.drawString(font, "NUMMER", left + 28, top + 192, secondary);
        if (appId == 1) graphics.drawString(font, "MELDING", left + 28, top + 229, secondary);
        if (appId == 1 || appId == 2) graphics.drawString(font,
                appId == 1 ? (selectedConversationNumber.isBlank() ? "Trykk på en melding for å åpne samtalen." : "Samtale med " + selectedConversationNumber)
                        : "Trykk på en oppføring for å velge nummer.",
                left + 24, top + 337, secondary, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && (appId == 1 || appId == 2) && numberField != null) {
            int listY = top + 350;
            int maxRows = 4;
            if (mouseX >= left + 18 && mouseX <= left + 292 && mouseY >= listY - 3 && mouseY < listY + maxRows * 15) {
                int row = (int) ((mouseY - listY) / 15);
                if (appId == 2) {
                    var entries = PhoneClientData.contactEntries();
                    int first = Math.max(0, entries.size() - maxRows);
                    int index = first + row;
                    if (index >= 0 && index < entries.size()) {
                        numberField.setValue(entries.get(index).number().replace(" ", ""));
                        selectedConversationNumber = entries.get(index).number().replace(" ", "");
                        return true;
                    }
                } else {
                    var entries = PhoneClientData.messageEntries().stream()
                            .filter(item -> selectedConversationNumber.isBlank()
                                    || item.number().replace(" ", "").equals(selectedConversationNumber))
                            .toList();
                    int first = Math.max(0, entries.size() - maxRows);
                    int index = first + row;
                    if (index >= 0 && index < entries.size()) {
                        numberField.setValue(entries.get(index).number().replace(" ", ""));
                        selectedConversationNumber = entries.get(index).number().replace(" ", "");
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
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
