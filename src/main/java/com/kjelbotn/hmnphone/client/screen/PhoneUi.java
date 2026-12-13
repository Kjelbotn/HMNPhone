package com.kjelbotn.hmnphone.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import java.util.Locale;

/** Shared compact phone frame, rounded surfaces and purpose-built app icons. */
public final class PhoneUi {
    public static final int WIDTH = 124;
    public static final int HEIGHT = 230;
    public static final int MARGIN = 12;
    public static final int ICON_SIZE = 21;
    public static final int GRID_START_Y = 44;
    public static final int GRID_STEP_X = 35;
    public static final int GRID_STEP_Y = 29;

    private static final int[] ICON_COLORS = {
            0xFF24B76A, 0xFF2787E8, 0xFF4A9ED8, 0xFF69788E,
            0xFF9270E8, 0xFF3286A8, 0xFFFF3434, 0xFF7654C8,
            0xFF6E7E8F, 0xFFDA6AA6, 0xFF35A8A0, 0xFF4B8FBB,
            0xFF3987D8, 0xFFB76CE0, 0xFF65758A
    };

    public static final ResourceLocation PHONE_FONT = ResourceLocation.fromNamespaceAndPath("hmnphone", "phone");

    private PhoneUi() {}

    public static void drawString(GuiGraphics g, Font font, String text, int x, int y, int color, boolean shadow) {
        g.drawString(font, Component.literal(text).setStyle(Style.EMPTY.withFont(PHONE_FONT)), x, y, color, shadow);
    }

    public static void drawCenteredString(GuiGraphics g, Font font, String text, int x, int y, int color) {
        g.drawCenteredString(font, Component.literal(text).setStyle(Style.EMPTY.withFont(PHONE_FONT)), x, y, color);
    }

    public static int left(int screenWidth) {
        return screenWidth - WIDTH - MARGIN;
    }

    public static int top(int screenHeight) {
        return screenHeight - HEIGHT - MARGIN;
    }

    public static void drawPhone(GuiGraphics g, Font font, int x, int y, String title, String subtitle, boolean dark) {
        // Premium glass-and-metal device frame with a soft shadow and fine bezel.
        fillRounded(g, x - 5, y - 5, WIDTH + 10, HEIGHT + 10, 19, 0x65000000);
        fillRounded(g, x - 3, y - 3, WIDTH + 6, HEIGHT + 6, 18, 0xFF080B12);
        fillRounded(g, x - 1, y - 1, WIDTH + 2, HEIGHT + 2, 17, dark ? 0xFF465064 : 0xFFB7C2D0);
        fillRounded(g, x, y, WIDTH, HEIGHT, 16, dark ? 0xFF0A101A : 0xFFF8FAFD);
        fillRounded(g, x + 2, y + 2, WIDTH - 4, HEIGHT - 4, 15, dark ? 0xFF111B2A : 0xFFEAF0F8);
        // Subtle wallpaper gradient, rather than a flat pixel-art panel.
        for (int row = 0; row < HEIGHT - 8; row++) {
            float t = row / (float) HEIGHT;
            int topColor = dark ? 0xFF17283E : 0xFFF3F7FC;
            int bottomColor = dark ? 0xFF101A2A : 0xFFE0EAF5;
            g.fill(x + 4, y + 4 + row, x + WIDTH - 4, y + 5 + row,
                    blend(topColor, bottomColor, t));
        }
        // Side buttons and the Dynamic Island.
        fillRounded(g, x - 2, y + 45, 2, 21, 1, dark ? 0xFF536076 : 0xFF9BA8B9);
        fillRounded(g, x + WIDTH, y + 57, 2, 28, 1, dark ? 0xFF536076 : 0xFF9BA8B9);
        fillRounded(g, x + WIDTH / 2 - 15, y + 5, 30, 7, 4, 0xFF030508);
        fillCircle(g, x + WIDTH / 2 + 9, y + 8, 1, 0xFF18283A);

        int statusText = dark ? 0xFFF4F7FC : 0xFF1C2A3D;
        drawString(g, font, worldClock(), x + 10, y + 13, statusText, false);
        // Cellular reception, carrier dot and battery.
        int signalX = x + WIDTH - 39;
        for (int bar = 0; bar < 4; bar++) {
            int barHeight = 3 + bar * 2;
            fillRounded(g, signalX + bar * 4, y + 19 - barHeight, 2, barHeight, 1, statusText);
        }
        fillCircle(g, x + WIDTH - 18, y + 15, 2, statusText);
        fillRounded(g, x + WIDTH - 13, y + 11, 9, 7, 2, statusText);
        fillRounded(g, x + WIDTH - 11, y + 13, 5, 3, 1, dark ? 0xFF111B2A : 0xFFEAF0F8);
        g.fill(x + WIDTH - 3, y + 13, x + WIDTH - 2, y + 16, statusText);

        int primary = dark ? 0xFFF5F7FB : 0xFF172337;
        int secondary = dark ? 0xFFA9B6C8 : 0xFF64748B;
        if (title != null && !title.isBlank()) {
            String heading = font.plainSubstrByWidth(title, WIDTH - 34);
            drawCenteredString(g, font, heading, x + WIDTH / 2, y + 28, primary);
        }
        if (subtitle != null && !subtitle.isBlank()) {
            String line = font.plainSubstrByWidth(subtitle, WIDTH - 18);
            drawCenteredString(g, font, line, x + WIDTH / 2, y + 40, secondary);
        }
        drawString(g, font, "×", x + WIDTH - 13, y + 27, secondary, false);
    }

    /** Converts the world's 24,000-tick day cycle to a readable HH:mm clock. */
    public static String worldClock() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return "--:--";
        long timeOfDay = Math.floorMod(minecraft.level.getDayTime() + 6_000L, 24_000L);
        int hour = (int) (timeOfDay / 1_000L);
        int minute = (int) ((timeOfDay % 1_000L) * 60L / 1_000L);
        return String.format(Locale.ROOT, "%02d:%02d", hour, minute);
    }

    private static int blend(int from, int to, float amount) {
        int a = (int) (((from >>> 24) & 255) * (1 - amount) + ((to >>> 24) & 255) * amount);
        int r = (int) (((from >>> 16) & 255) * (1 - amount) + ((to >>> 16) & 255) * amount);
        int gr = (int) (((from >>> 8) & 255) * (1 - amount) + ((to >>> 8) & 255) * amount);
        int b = (int) ((from & 255) * (1 - amount) + (to & 255) * amount);
        return (a << 24) | (r << 16) | (gr << 8) | b;
    }

    public static void fillRounded(GuiGraphics g, int x, int y, int width, int height, int radius, int color) {
        if (width <= 0 || height <= 0) return;
        int r = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
        if (r == 0) {
            g.fill(x, y, x + width, y + height, color);
            return;
        }
        for (int row = 0; row < height; row++) {
            int inset = 0;
            if (row < r) {
                double dy = r - row - 0.5;
                inset = Math.max(0, r - (int) Math.floor(Math.sqrt(Math.max(0.0, r * r - dy * dy))));
            } else if (row >= height - r) {
                double dy = row - (height - r) + 0.5;
                inset = Math.max(0, r - (int) Math.floor(Math.sqrt(Math.max(0.0, r * r - dy * dy))));
            }
            g.fill(x + inset, y + row, x + width - inset, y + row + 1, color);
        }
    }

    public static void fillCircle(GuiGraphics g, int centerX, int centerY, int radius, int color) {
        for (int row = -radius; row <= radius; row++) {
            int half = (int) Math.floor(Math.sqrt(radius * radius - row * row));
            g.fill(centerX - half, centerY + row, centerX + half + 1, centerY + row + 1, color);
        }
    }

    public static void drawAppIcon(GuiGraphics g, Font font, int index, int x, int y, boolean badge) {
        int color = ICON_COLORS[index % ICON_COLORS.length];
        fillRounded(g, x + 1, y + 2, ICON_SIZE, ICON_SIZE, 7, 0x35000000);
        fillRounded(g, x - 1, y - 1, ICON_SIZE + 2, ICON_SIZE + 2, 7, 0x26FFFFFF);
        fillRounded(g, x, y, ICON_SIZE, ICON_SIZE, 6, color);
        // Soft glass sheen gives the icons depth without a chunky pixel border.
        fillRounded(g, x + 1, y + 1, ICON_SIZE - 2, 8, 5, 0x25FFFFFF);
        int white = 0xFFFFFFFF;
        int dark = 0xFF263345;
        switch (index) {
            case 0 -> { // Phone handset.
                fillRounded(g, x + 5, y + 4, 5, 6, 2, white);
                fillRounded(g, x + 12, y + 12, 5, 6, 2, white);
                g.fill(x + 8, y + 8, x + 15, y + 15, white);
                g.fill(x + 9, y + 9, x + 13, y + 13, color);
            }
            case 1 -> { // Message bubble.
                fillRounded(g, x + 4, y + 5, 14, 11, 3, white);
                g.fill(x + 5, y + 14, x + 8, y + 18, white);
                g.fill(x + 7, y + 9, x + 15, y + 10, color);
                g.fill(x + 7, y + 12, x + 13, y + 13, color);
            }
            case 2 -> { // Contact portrait.
                fillCircle(g, x + 11, y + 7, 4, white);
                fillRounded(g, x + 4, y + 12, 14, 8, 4, white);
            }
            case 3 -> { // Call history clock.
                fillCircle(g, x + 11, y + 11, 8, white);
                fillCircle(g, x + 11, y + 11, 6, color);
                g.fill(x + 10, y + 5, x + 12, y + 12, white);
                g.fill(x + 11, y + 10, x + 16, y + 12, white);
            }
            case 4 -> { // Notification bell.
                fillRounded(g, x + 6, y + 6, 10, 11, 4, white);
                g.fill(x + 4, y + 15, x + 18, y + 17, white);
                fillCircle(g, x + 11, y + 19, 2, white);
            }
            case 5 -> { // Map pin.
                fillCircle(g, x + 11, y + 9, 7, white);
                fillCircle(g, x + 11, y + 9, 3, color);
                g.fill(x + 8, y + 13, x + 14, y + 17, white);
                g.fill(x + 10, y + 16, x + 12, y + 19, white);
            }
            case 6 -> { // Video play.
                fillRounded(g, x + 3, y + 5, 16, 12, 4, white);
                g.fill(x + 9, y + 8, x + 10, y + 15, color);
                g.fill(x + 10, y + 9, x + 12, y + 14, color);
                g.fill(x + 12, y + 10, x + 14, y + 13, color);
            }
            case 7 -> { // Live stream / chat.
                fillRounded(g, x + 4, y + 4, 14, 14, 3, white);
                g.fill(x + 6, y + 17, x + 9, y + 20, white);
                g.fill(x + 8, y + 8, x + 10, y + 14, color);
                g.fill(x + 13, y + 8, x + 15, y + 14, color);
            }
            case 8 -> { // Camera.
                fillRounded(g, x + 3, y + 6, 16, 12, 3, white);
                fillRounded(g, x + 7, y + 4, 7, 4, 2, white);
                fillCircle(g, x + 11, y + 12, 5, color);
                fillCircle(g, x + 11, y + 12, 3, white);
                fillCircle(g, x + 11, y + 12, 1, color);
            }
            case 9 -> { // Minegram photo / social feed.
                fillRounded(g, x + 4, y + 4, 12, 12, 3, white);
                fillCircle(g, x + 13, y + 7, 2, color);
                g.fill(x + 6, y + 13, x + 9, y + 10, color);
                g.fill(x + 8, y + 11, x + 15, y + 15, color);
                g.fill(x + 5, y + 17, x + 16, y + 18, white);
            }
            case 10 -> { // SnapCraft ghost.
                fillRounded(g, x + 5, y + 3, 10, 14, 5, white);
                g.fill(x + 5, y + 10, x + 15, y + 17, white);
                g.fill(x + 4, y + 14, x + 7, y + 19, white);
                g.fill(x + 9, y + 14, x + 12, y + 18, white);
                g.fill(x + 14, y + 14, x + 17, y + 19, white);
                fillCircle(g, x + 8, y + 9, 1, color);
                fillCircle(g, x + 13, y + 9, 1, color);
            }
            case 11 -> { // Browser globe.
                fillCircle(g, x + 11, y + 11, 8, white);
                fillCircle(g, x + 11, y + 11, 6, color);
                g.fill(x + 4, y + 10, x + 18, y + 12, white);
                g.fill(x + 10, y + 4, x + 12, y + 18, white);
            }
            case 12 -> { // App store bag.
                fillRounded(g, x + 4, y + 7, 14, 12, 3, white);
                g.fill(x + 7, y + 5, x + 9, y + 9, white);
                g.fill(x + 13, y + 5, x + 15, y + 9, white);
                g.fill(x + 8, y + 11, x + 14, y + 13, color);
            }
            case 13 -> { // Music note.
                g.fill(x + 12, y + 4, x + 15, y + 15, white);
                g.fill(x + 8, y + 6, x + 15, y + 8, white);
                fillCircle(g, x + 8, y + 16, 4, white);
                fillCircle(g, x + 15, y + 14, 3, white);
            }
            case 14 -> { // Settings gear.
                fillCircle(g, x + 11, y + 11, 8, white);
                fillCircle(g, x + 11, y + 11, 4, color);
                g.fill(x + 10, y + 2, x + 12, y + 5, white);
                g.fill(x + 10, y + 17, x + 12, y + 20, white);
                g.fill(x + 2, y + 10, x + 5, y + 12, white);
                g.fill(x + 17, y + 10, x + 20, y + 12, white);
            }
        }
        if (badge) {
            fillCircle(g, x + ICON_SIZE - 1, y + 1, 4, 0xFFFF4D57);
            g.fill(x + ICON_SIZE - 2, y - 2, x + ICON_SIZE, y + 3, 0xFFFF4D57);
        }
    }

    public static String appName(int index) {
        return switch (index) {
            case 0 -> "Tlf";
            case 1 -> "SMS";
            case 2 -> "Kont";
            case 3 -> "Logg";
            case 4 -> "Varsel";
            case 5 -> "Kart";
            case 6 -> "YT";
            case 7 -> "Twitch";
            case 8 -> "Foto";
            case 9 -> "Mineg";
            case 10 -> "Snap";
            case 11 -> "Web";
            case 12 -> "Store";
            case 13 -> "Musikk";
            case 14 -> "Innst.";
            default -> "";
        };
    }

    public static void drawPillButton(GuiGraphics g, Font font, int x, int y, int width, int height, String label, int color) {
        fillRounded(g, x, y, width, height, Math.min(6, height / 2), color);
        String text = font.plainSubstrByWidth(label, width - 8);
        drawCenteredString(g, font, text, x + width / 2, y + (height - 8) / 2, 0xFFFFFFFF);
    }
}
