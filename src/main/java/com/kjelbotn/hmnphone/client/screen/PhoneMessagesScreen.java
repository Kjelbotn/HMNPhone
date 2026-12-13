package com.kjelbotn.hmnphone.client.screen;

import com.kjelbotn.hmnphone.client.PhoneClientData;
import com.kjelbotn.hmnphone.common.PhoneNetwork;
import com.kjelbotn.hmnphone.config.PhoneClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** iMessage-inspired conversations list and chat bubbles, kept inside the phone frame. */
public final class PhoneMessagesScreen extends Screen {
    private final Screen parent;
    private int left;
    private int top;
    private long lastSnapshotRequest;
    private String selectedNumber = "";
    private String selectedName = "";
    private boolean choosingContact;
    private EditBox composer;

    public PhoneMessagesScreen(Screen parent) {
        super(Component.literal("Meldinger"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        left = PhoneUi.left(width);
        top = PhoneUi.top(height);
        PhoneNetwork.requestSnapshot(1);
        lastSnapshotRequest = System.currentTimeMillis();
        createComposerIfNeeded();
    }

    private void createComposerIfNeeded() {
        if (selectedNumber.isBlank()) return;
        composer = new EditBox(font, left + 13, top + 181, PhoneUi.WIDTH - 47, 17,
                Component.literal("iMessage"));
        composer.setMaxLength(500);
        composer.setHint(Component.literal("iMessage"));
        composer.setBordered(false);
        composer.setTextColor(0xFFF5F7FB);
        composer.setTextColorUneditable(0xFF9EADC1);
        addRenderableWidget(composer);
    }

    private boolean dark() {
        return PhoneClientConfig.DARK_MODE.get();
    }

    private int primary() { return dark() ? 0xFFF5F7FB : 0xFF172337; }
    private int secondary() { return dark() ? 0xFFA9B6C8 : 0xFF64748B; }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = System.currentTimeMillis();
        if (now - lastSnapshotRequest >= 2500L) {
            PhoneNetwork.requestSnapshot(1);
            lastSnapshotRequest = now;
        }

        String heading = !selectedNumber.isBlank() ? selectedName
                : choosingContact ? "Ny melding" : "Meldinger";
        PhoneUi.drawPhone(g, font, left, top, heading, "", dark());
        if (!selectedNumber.isBlank() || choosingContact) {
            PhoneUi.drawString(g, font, "‹", left + 8, top + 27, primary(), false);
        }

        if (!selectedNumber.isBlank()) {
            renderConversation(g);
        } else if (choosingContact) {
            renderContactPicker(g);
        } else {
            renderConversationList(g);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void renderConversationList(GuiGraphics g) {
        PhoneUi.drawString(g, font, "Siste samtaler", left + 10, top + 51, secondary(), false);
        PhoneUi.fillCircle(g, left + PhoneUi.WIDTH - 16, top + 55, 8, 0xFF1688F8);
        PhoneUi.drawCenteredString(g, font, "+", left + PhoneUi.WIDTH - 16, top + 50, 0xFFFFFFFF);

        List<Conversation> rows = conversations();
        if (rows.isEmpty()) {
            PhoneUi.drawCenteredString(g, font, "Ingen meldinger ennå", left + PhoneUi.WIDTH / 2,
                    top + 105, secondary());
            PhoneUi.drawCenteredString(g, font, "Trykk + for å starte en samtale", left + PhoneUi.WIDTH / 2,
                    top + 121, secondary());
            return;
        }

        int maxRows = Math.min(5, rows.size());
        for (int i = 0; i < maxRows; i++) {
            Conversation item = rows.get(i);
            int y = top + 67 + i * 27;
            PhoneUi.fillCircle(g, left + 20, y + 9, 9, avatarColor(item.name()));
            PhoneUi.drawCenteredString(g, font, initials(item.name()), left + 20, y + 5, 0xFFFFFFFF);
            String name = font.plainSubstrByWidth(item.name(), 58);
            String preview = font.plainSubstrByWidth(item.preview(), 67);
            PhoneUi.drawString(g, font, name, left + 34, y, primary(), false);
            PhoneUi.drawString(g, font, preview, left + 34, y + 12, secondary(), false);
            if (i < maxRows - 1) {
                g.fill(left + 34, y + 25, left + PhoneUi.WIDTH - 8, y + 26,
                        dark() ? 0xFF293446 : 0xFFD9E0E9);
            }
        }
    }

    private void renderContactPicker(GuiGraphics g) {
        PhoneUi.drawString(g, font, "Velg mottaker", left + 10, top + 52, secondary(), false);
        List<PhoneClientData.Contact> contacts = PhoneClientData.contactEntries();
        if (contacts.isEmpty()) {
            PhoneUi.drawCenteredString(g, font, "Du har ingen kontakter ennå.", left + PhoneUi.WIDTH / 2,
                    top + 106, secondary());
            return;
        }
        int rows = Math.min(5, contacts.size());
        for (int i = 0; i < rows; i++) {
            PhoneClientData.Contact contact = contacts.get(i);
            int y = top + 68 + i * 26;
            PhoneUi.fillCircle(g, left + 20, y + 8, 9, avatarColor(contact.name()));
            PhoneUi.drawCenteredString(g, font, initials(contact.name()), left + 20, y + 4, 0xFFFFFFFF);
            PhoneUi.drawString(g, font, font.plainSubstrByWidth(contact.name(), 72),
                    left + 34, y + 3, primary(), false);
            PhoneUi.drawString(g, font, contact.number(), left + 34, y + 14, secondary(), false);
            if (i < rows - 1) {
                g.fill(left + 34, y + 24, left + PhoneUi.WIDTH - 8, y + 25,
                        dark() ? 0xFF293446 : 0xFFD9E0E9);
            }
        }
    }

    private void renderConversation(GuiGraphics g) {
        List<PhoneClientData.Message> messages = PhoneClientData.messageEntries().stream()
                .filter(message -> message.number().replace(" ", "").equals(selectedNumber))
                .toList();

        if (messages.isEmpty()) {
            PhoneUi.drawCenteredString(g, font, "iMessage", left + PhoneUi.WIDTH / 2, top + 105, secondary());
            PhoneUi.drawCenteredString(g, font, "Send den første meldingen", left + PhoneUi.WIDTH / 2,
                    top + 120, secondary());
        } else {
            int first = Math.max(0, messages.size() - 5);
            int row = 0;
            for (int i = first; i < messages.size(); i++) {
                PhoneClientData.Message message = messages.get(i);
                String text = font.plainSubstrByWidth(message.body(), 76);
                int bubbleWidth = Math.min(88, Math.max(34, font.width(text) + 12));
                int bubbleHeight = 18;
                int y = top + 57 + row * 23;
                int x = message.incoming() ? left + 8 : left + PhoneUi.WIDTH - 8 - bubbleWidth;
                int color = message.incoming()
                        ? (dark() ? 0xFF2B3442 : 0xFFE4E9F0)
                        : 0xFF087FF5;
                PhoneUi.fillRounded(g, x, y, bubbleWidth, bubbleHeight, 7, color);
                int textColor = message.incoming() && !dark() ? 0xFF1D2938 : 0xFFFFFFFF;
                PhoneUi.drawString(g, font, text, x + 6, y + 5, textColor, false);
                row++;
            }
        }

        PhoneUi.fillRounded(g, left + 8, top + 178, PhoneUi.WIDTH - 16, 22, 11,
                dark() ? 0xFF222D3B : 0xFFE3E9F1);
        PhoneUi.fillCircle(g, left + PhoneUi.WIDTH - 17, top + 189, 8, 0xFF1688F8);
        PhoneUi.drawCenteredString(g, font, "↑", left + PhoneUi.WIDTH - 17, top + 184, 0xFFFFFFFF);
    }

    private List<Conversation> conversations() {
        Map<String, Conversation> byNumber = new LinkedHashMap<>();
        for (PhoneClientData.Message message : PhoneClientData.messageEntries()) {
            String digits = message.number().replace(" ", "");
            if (digits.isBlank()) continue;
            Conversation existing = byNumber.get(digits);
            if (existing == null || message.timestamp() > existing.timestamp()) {
                byNumber.put(digits, new Conversation(message.name(), message.number(),
                        message.body(), message.timestamp()));
            }
        }
        List<Conversation> result = new ArrayList<>(byNumber.values());
        result.sort((a, b) -> Long.compare(b.timestamp(), a.timestamp()));
        return result;
    }

    private static int avatarColor(String name) {
        int[] colors = {0xFF547FC0, 0xFF8E66B8, 0xFF279B88, 0xFFBC7950, 0xFFB65A83};
        return colors[Math.floorMod(name == null ? 0 : name.hashCode(), colors.length)];
    }

    private static String initials(String name) {
        if (name == null || name.isBlank()) return "?";
        String clean = name.strip();
        return clean.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
    }

    private void openConversation(String name, String number) {
        selectedName = name == null || name.isBlank() ? "Melding" : name;
        selectedNumber = number == null ? "" : number.replace(" ", "").replace("-", "");
        choosingContact = false;
        clearWidgets();
        createComposerIfNeeded();
    }

    private void sendMessage() {
        if (composer == null || selectedNumber.isBlank()) return;
        String text = composer.getValue().strip();
        if (text.isBlank()) return;
        PhoneNetwork.sendAction("message", selectedNumber, text);
        composer.setValue("");
        PhoneNetwork.requestSnapshot(1);
        lastSnapshotRequest = System.currentTimeMillis();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        if (mouseX >= left + PhoneUi.WIDTH - 20 && mouseY >= top + 24 && mouseY <= top + 44) {
            Minecraft.getInstance().setScreen(null);
            return true;
        }

        if (!selectedNumber.isBlank()) {
            if (mouseX >= left + 5 && mouseX <= left + 30 && mouseY >= top + 24 && mouseY <= top + 45) {
                selectedNumber = "";
                selectedName = "";
                clearWidgets();
                return true;
            }
            if (mouseX >= left + PhoneUi.WIDTH - 31 && mouseY >= top + 178
                    && mouseY <= top + 202) {
                sendMessage();
                return true;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }

        if (mouseX >= left + PhoneUi.WIDTH - 28 && mouseY >= top + 46 && mouseY <= top + 65) {
            choosingContact = true;
            return true;
        }

        if (choosingContact) {
            List<PhoneClientData.Contact> contacts = PhoneClientData.contactEntries();
            for (int i = 0; i < Math.min(5, contacts.size()); i++) {
                int y = top + 68 + i * 26;
                if (mouseX >= left + 8 && mouseX <= left + PhoneUi.WIDTH - 8
                        && mouseY >= y && mouseY <= y + 24) {
                    PhoneClientData.Contact contact = contacts.get(i);
                    openConversation(contact.name(), contact.number());
                    return true;
                }
            }
            if (mouseX >= left + 5 && mouseX <= left + 30 && mouseY >= top + 24 && mouseY <= top + 45) {
                choosingContact = false;
                return true;
            }
            return true;
        }

        List<Conversation> rows = conversations();
        for (int i = 0; i < Math.min(5, rows.size()); i++) {
            int y = top + 67 + i * 27;
            if (mouseX >= left + 8 && mouseX <= left + PhoneUi.WIDTH - 8
                    && mouseY >= y && mouseY <= y + 25) {
                Conversation row = rows.get(i);
                openConversation(row.name(), row.number());
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!selectedNumber.isBlank() && (keyCode == 257 || keyCode == 335)) {
            sendMessage();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private record Conversation(String name, String number, String preview, long timestamp) {}
}
