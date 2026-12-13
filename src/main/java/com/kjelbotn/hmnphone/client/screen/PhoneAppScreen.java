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

/** Compact app pages sized to the HMN Phone device. */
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
            numberField = new EditBox(font, left + 13, top + 57, PhoneUi.WIDTH - 26, 16,
                    Component.literal("Telefonnummer"));
            numberField.setMaxLength(16);
            numberField.setHint(Component.literal("123 45 678"));
            addRenderableWidget(numberField);
        }

        if (appId == 1) {
            messageField = new EditBox(font, left + 13, top + 80, PhoneUi.WIDTH - 26, 16,
                    Component.literal("Melding"));
            messageField.setMaxLength(500);
            messageField.setHint(Component.literal("Skriv SMS…"));
            addRenderableWidget(messageField);
            addAction("Send SMS", left + 13, top + 102, PhoneUi.WIDTH - 26, 17, this::runMessageCommand);
        } else if (appId == 0) {
            addDialPad();
            addAction("Ring", left + 13, top + 151, PhoneUi.WIDTH - 26, 18, this::runCall);
            addAction("Siste anrop  ›", left + 13, top + 174, PhoneUi.WIDTH - 26, 17,
                    () -> openRelatedApp(3));
        } else if (appId == 2) {
            addAction("Legg til", left + 13, top + 81, 46, 17, () -> runNumberAction("contact_add"));
            addAction("Fjern", left + 65, top + 81, 46, 17, () -> runNumberAction("contact_remove"));
        } else if (appId > 4) {
            addAction(actions.length > 0 ? actions[0] : "Åpne", left + 13, top + 119,
                    PhoneUi.WIDTH - 26, 18, () -> {});
        }

        addRenderableWidget(Button.builder(Component.literal("‹  Hjem").withStyle(style -> style.withFont(PhoneUi.PHONE_FONT)), button -> onClose())
                .bounds(left + 13, top + 204, PhoneUi.WIDTH - 26, 17).build());
    }

    private void addDialPad() {
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#"};
        for (int i = 0; i < keys.length; i++) {
            String key = keys[i];
            int column = i % 3;
            int row = i / 3;
            addAction(key, left + 16 + column * 34, top + 80 + row * 17, 28, 15,
                    () -> numberField.setValue(numberField.getValue() + key));
        }
    }

    private void addAction(String label, int x, int y, int width, int height, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label).withStyle(style -> style.withFont(PhoneUi.PHONE_FONT)), button -> action.run())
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
        if (target == 1) {
            Minecraft.getInstance().setScreen(new PhoneMessagesScreen(home));
        } else {
            Minecraft.getInstance().setScreen(new PhoneAppScreen(home, names[target], subtitles[target],
                    descriptions[target], target));
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        long now = System.currentTimeMillis();
        if (appId >= 0 && appId <= 4 && now - lastSnapshotRequest >= 2500L) {
            PhoneNetwork.requestSnapshot(appId);
            lastSnapshotRequest = now;
        }

        PhoneUi.drawPhone(graphics, font, left, top, appName, "",
                PhoneClientConfig.DARK_MODE.get());
        int center = left + PhoneUi.WIDTH / 2;
        int primary = PhoneClientConfig.DARK_MODE.get() ? 0xFFEAF0F8 : 0xFF233247;
        int secondary = PhoneClientConfig.DARK_MODE.get() ? 0xFF9EADC1 : 0xFF66768C;

        if (appId == 0 || appId == 1 || appId == 2) {
            PhoneUi.drawString(graphics, font, "NUMMER", left + 13, top + 47, secondary, false);
        }
        if (appId == 1) {
            PhoneUi.drawString(graphics, font, "MELDING", left + 13, top + 70, secondary, false);
        }

        if (appId == 0) {
            String recentCall = PhoneClientData.calls().isEmpty()
                    ? "Ingen anrop ennå"
                    : font.plainSubstrByWidth(PhoneClientData.calls().get(PhoneClientData.calls().size() - 1),
                            PhoneUi.WIDTH - 16);
            PhoneUi.drawCenteredString(graphics, font, recentCall, center, top + 195, secondary);
        } else if (appId == 1) {
            var entries = PhoneClientData.messageEntries().stream()
                    .filter(item -> selectedConversationNumber.isBlank()
                            || item.number().replace(" ", "").equals(selectedConversationNumber))
                    .toList();
            drawRows(graphics, entries.stream().map(item ->
                    (item.incoming() ? "Fra " : "Til ") + item.name() + ": " + item.body()).toList(),
                    top + 125, 6, 12, primary, secondary);
        } else if (appId == 2) {
            PhoneUi.drawString(graphics, font, "KONTAKTER", left + 13, top + 105, secondary, false);
            drawRows(graphics, PhoneClientData.contacts(), top + 119, 6, 12, primary, secondary);
        } else if (appId == 3) {
            PhoneUi.drawString(graphics, font, "SISTE ANROP", left + 13, top + 56, secondary, false);
            drawRows(graphics, PhoneClientData.calls(), top + 72, 8, 15, primary, secondary);
        } else if (appId == 4) {
            PhoneUi.drawCenteredString(graphics, font, "Uleste SMS", center, top + 73, secondary);
            PhoneUi.drawCenteredString(graphics, font, Integer.toString(PhoneClientData.unread()), center, top + 89, primary);
            PhoneUi.drawCenteredString(graphics, font, "Ubesvarte anrop", center, top + 133, secondary);
            PhoneUi.drawCenteredString(graphics, font, Integer.toString(PhoneClientData.missed()), center, top + 149, primary);
            addNoticeHint(graphics, top, secondary);
        } else {
            PhoneUi.drawCenteredString(graphics, font, font.plainSubstrByWidth(description, PhoneUi.WIDTH - 18),
                    center, top + 83, primary);
            PhoneUi.drawCenteredString(graphics, font, "Kommer senere", center, top + 101, secondary);
        }

        if (!PhoneClientData.loaded() && appId <= 4) {
            PhoneUi.drawCenteredString(graphics, font, "Henter data…", center, top + 187, secondary);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void addNoticeHint(GuiGraphics graphics, int panelTop, int secondary) {
        PhoneUi.drawCenteredString(graphics, font, "Telefonen er oppdatert", left + PhoneUi.WIDTH / 2,
                panelTop + 178, secondary);
    }

    private void drawRows(GuiGraphics graphics, java.util.List<String> rows, int y, int maxRows, int step,
                          int primary, int secondary) {
        if (rows.isEmpty()) {
            PhoneUi.drawString(graphics, font, "Ingen oppføringer.", left + 13, y, secondary, false);
            return;
        }
        int first = Math.max(0, rows.size() - maxRows);
        for (int i = first; i < rows.size(); i++) {
            String line = font.plainSubstrByWidth(rows.get(i), PhoneUi.WIDTH - 26);
            int lineY = y + (i - first) * step;
            PhoneUi.fillRounded(graphics, left + 10, lineY - 2, PhoneUi.WIDTH - 20, step - 1, 4,
                    PhoneClientConfig.DARK_MODE.get() ? 0xFF202B3B : 0xFFE2EAF3);
            PhoneUi.drawString(graphics, font, line, left + 14, lineY, primary, false);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= left + PhoneUi.WIDTH - 19 && mouseY >= top + 25 && mouseY <= top + 43) {
            onClose();
            return true;
        }
        if (button == 0 && (appId == 1 || appId == 2) && numberField != null) {
            int listY = appId == 1 ? top + 125 : top + 119;
            int step = 12;
            int maxRows = 6;
            if (mouseX >= left + 10 && mouseX <= left + PhoneUi.WIDTH - 10
                    && mouseY >= listY - 3 && mouseY < listY + maxRows * step) {
                int row = (int) ((mouseY - listY) / step);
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
