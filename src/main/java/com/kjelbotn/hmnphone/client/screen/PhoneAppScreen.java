package com.kjelbotn.hmnphone.client.screen;

import com.kjelbotn.hmnphone.client.PhoneClientData;
import com.kjelbotn.hmnphone.common.PhoneNetwork;
import com.kjelbotn.hmnphone.config.PhoneClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Compact in-phone app pages with server-backed phone actions. */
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
        left = PhoneUi.left(width);
        top = PhoneUi.top(height);
        if (appId >= 0 && appId <= 4) {
            PhoneNetwork.requestSnapshot(appId);
            lastSnapshotRequest = System.currentTimeMillis();
        }

        if (appId == 0 || appId == 1 || appId == 2) {
            numberField = new EditBox(font, left + 13, top + 66, PhoneUi.WIDTH - 26, 17, Component.literal("Telefonnummer"));
            numberField.setMaxLength(16);
            numberField.setHint(Component.literal("123 45 678"));
            addRenderableWidget(numberField);
        }
        if (appId == 1) {
            messageField = new EditBox(font, left + 13, top + 88, PhoneUi.WIDTH - 26, 17, Component.literal("Melding"));
            messageField.setMaxLength(500);
            messageField.setHint(Component.literal("Skriv en SMS…"));
            addRenderableWidget(messageField);
            addAction("Send SMS", left + 13, top + 111, PhoneUi.WIDTH - 26, 18, this::runMessageCommand);
        } else if (appId == 0) {
            addDialPad();
            addAction("Ring", left + 13, top + 171, PhoneUi.WIDTH - 26, 19, this::runCall);
        } else if (appId == 2) {
            addAction("Legg til kontakt", left + 13, top + 88, PhoneUi.WIDTH - 26, 18,
                    () -> runNumberAction("contact_add"));
            addAction("Fjern kontakt", left + 13, top + 109, PhoneUi.WIDTH - 26, 18,
                    () -> runNumberAction("contact_remove"));
        } else if (appId == 3) {
            addAction("Oppdater", left + 13, top + 224, PhoneUi.WIDTH - 26, 18,
                    () -> PhoneNetwork.requestSnapshot(appId));
        } else if (appId == 4) {
            addAction("Åpne meldinger", left + 13, top + 106, PhoneUi.WIDTH - 26, 19, () -> openRelatedApp(1));
            addAction("Samtalelogg", left + 13, top + 130, PhoneUi.WIDTH - 26, 19, () -> openRelatedApp(3));
        } else {
            addAction("Tilgjengelig senere", left + 13, top + 118, PhoneUi.WIDTH - 26, 19, () -> {});
        }

        addRenderableWidget(Button.builder(Component.literal("‹  Hjem"), button -> onClose())
                .bounds(left + 13, top + 236, PhoneUi.WIDTH - 26, 18).build());
    }

    private void addDialPad() {
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#"};
        for (int i = 0; i < keys.length; i++) {
            String key = keys[i];
            int column = i % 3;
            int row = i / 3;
            addAction(key, left + 20 + column * 37, top + 88 + row * 20, 30, 17,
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

    private void runNumberAction(String action) {
        if (!number().matches("\\d{8}")) {
            showError("Nummeret må ha 8 siffer.");
            return;
        }
        PhoneNetwork.sendAction(action, number(), "");
        PhoneNetwork.requestSnapshot(appId);
    }

    private void runCall() {
        if (!number().matches("\\d{8}")) {
            showError("Nummeret må ha 8 siffer.");
            return;
        }
        PhoneNetwork.sendAction("call", number(), "");
        PhoneNetwork.requestSnapshot(0);
    }

    private void runMessageCommand() {
        if (!number().matches("\\d{8}") || message().isBlank()) {
            showError("Fyll inn nummer og melding.");
            return;
        }
        PhoneNetwork.sendAction("message", number(), message());
        messageField.setValue("");
        PhoneNetwork.requestSnapshot(appId);
    }

    private void showError(String text) {
        if (minecraft != null && minecraft.player != null) {
            minecraft.player.displayClientMessage(Component.literal("§c" + text), false);
        }
    }

    private void openRelatedApp(int target) {
        String[] names = {"Telefon", "Meldinger", "Kontakter", "Samtalelogg", "Varsler"};
        String[] subtitles = {"Ring spillere", "SMS og samtaler", "Dine kontakter", "Anropshistorikk", "Aktivitet"};
        String[] descriptions = {"Tast inn et nummer", "Send SMS", "Administrer kontakter", "Se anrop", "Varsler"};
        Minecraft.getInstance().setScreen(new PhoneAppScreen(home, names[target], subtitles[target],
                descriptions[target], target));
    }

    private static String formatNumber(String value) {
        if (value == null || value.length() != 8) return value == null ? "" : value;
        return value.substring(0, 3) + " " + value.substring(3, 5) + " " + value.substring(5);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        long now = System.currentTimeMillis();
        if (appId >= 0 && appId <= 4 && now - lastSnapshotRequest >= 2500L) {
            PhoneNetwork.requestSnapshot(appId);
            lastSnapshotRequest = now;
        }

        PhoneUi.drawPhone(graphics, font, left, top, appName, PhoneClientData.loaded()
                ? PhoneClientData.number() : "Kobler til mobilen…", PhoneClientConfig.DARK_MODE.get());
        int primary = PhoneClientConfig.DARK_MODE.get() ? 0xFFEAF0F8 : 0xFF233247;
        int secondary = PhoneClientConfig.DARK_MODE.get() ? 0xFF9EADC1 : 0xFF66768C;

        if (appId == 0 || appId == 1 || appId == 2) {
            graphics.drawString(font, "NUMMER", left + 13, top + 56, secondary, false);
        }

        if (appId == 1) {
            graphics.drawString(font, "MELDING", left + 13, top + 79, secondary, false);
        }

        if (appId == 0) {
            graphics.drawCenteredString(font, "Tast inn nummer", left + PhoneUi.WIDTH / 2, top + 187, secondary);
        } else if (appId == 1) {
            var entries = PhoneClientData.messageEntries().stream()
                    .filter(item -> selectedConversationNumber.isBlank()
                            || item.number().replace(" ", "").equals(selectedConversationNumber))
                    .toList();
            drawRows(graphics, entries.stream().map(item ->
                    (item.incoming() ? "Fra " : "Til ") + item.name() + ": " + item.body()).toList(),
                    top + 141, 6, 12, primary, secondary);
        } else if (appId == 2) {
            graphics.drawString(font, "KONTAKTER", left + 13, top + 132, secondary, false);
            drawRows(graphics, PhoneClientData.contacts(), top + 145, 6, 13, primary, secondary);
        } else if (appId == 3) {
            graphics.drawString(font, "SISTE ANROP", left + 13, top + 57, secondary, false);
            drawRows(graphics, PhoneClientData.calls(), top + 73, 9, 17, primary, secondary);
        } else if (appId == 4) {
            graphics.drawCenteredString(font, "Uleste meldinger", left + PhoneUi.WIDTH / 2, top + 72, secondary);
            graphics.drawCenteredString(font, Integer.toString(PhoneClientData.unread()), left + PhoneUi.WIDTH / 2, top + 87, primary);
            graphics.drawCenteredString(font, "Ubesvarte anrop", left + PhoneUi.WIDTH / 2, top + 154, secondary);
            graphics.drawCenteredString(font, Integer.toString(PhoneClientData.missed()), left + PhoneUi.WIDTH / 2, top + 169, primary);
        } else {
            graphics.drawCenteredString(font, font.plainSubstrByWidth(description, PhoneUi.WIDTH - 20), left + PhoneUi.WIDTH / 2, top + 86, primary);
            graphics.drawCenteredString(font, "Denne appen er under utvikling.", left + PhoneUi.WIDTH / 2, top + 101, secondary);
        }

        if (!PhoneClientData.loaded() && appId <= 4) {
            graphics.drawCenteredString(font, "Henter data…", left + PhoneUi.WIDTH / 2, top + 215, secondary);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawRows(GuiGraphics graphics, java.util.List<String> rows, int y, int maxRows, int step,
                          int primary, int secondary) {
        if (rows.isEmpty()) {
            graphics.drawString(font, "Ingen oppføringer ennå.", left + 13, y, secondary, false);
            return;
        }
        int first = Math.max(0, rows.size() - maxRows);
        for (int i = first; i < rows.size(); i++) {
            String line = font.plainSubstrByWidth(rows.get(i), PhoneUi.WIDTH - 26);
            int lineY = y + (i - first) * step;
            PhoneUi.fillRounded(graphics, left + 10, lineY - 2, PhoneUi.WIDTH - 20, step - 1, 4,
                    PhoneClientConfig.DARK_MODE.get() ? 0xFF202B3B : 0xFFE2EAF3);
            graphics.drawString(font, line, left + 14, lineY, primary, false);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= left + PhoneUi.WIDTH - 19 && mouseY >= top + 25 && mouseY <= top + 43) {
            onClose();
            return true;
        }
        if (button == 0 && (appId == 1 || appId == 2) && numberField != null) {
            int listY = appId == 1 ? top + 141 : top + 145;
            int maxRows = 6;
            if (mouseX >= left + 10 && mouseX <= left + PhoneUi.WIDTH - 10
                    && mouseY >= listY - 3 && mouseY < listY + maxRows * 13) {
                int row = (int) ((mouseY - listY) / 13);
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
