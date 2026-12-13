package com.kjelbotn.hmnphone.client;

import com.kjelbotn.hmnphone.HMNPhone;
import com.kjelbotn.hmnphone.client.screen.PhoneAppScreen;
import com.kjelbotn.hmnphone.client.screen.PhoneCallScreen;
import com.kjelbotn.hmnphone.client.screen.PhoneHomeScreen;
import com.kjelbotn.hmnphone.client.screen.PhoneMessagesScreen;
import com.kjelbotn.hmnphone.client.screen.PhoneSettingsScreen;
import com.kjelbotn.hmnphone.client.screen.PhoneSocialSetupScreen;
import com.kjelbotn.hmnphone.common.PhoneNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Client-side phone hotkey, sync and blur guard. */
@EventBusSubscriber(modid = HMNPhone.MOD_ID, value = Dist.CLIENT)
public final class PhoneClientEvents {
    private static long lastSnapshotRequest;
    private static Integer previousMenuBlur;
    private PhoneClientEvents() {}

    private static boolean isPhoneScreen(Screen screen) {
        return screen instanceof PhoneHomeScreen
                || screen instanceof PhoneAppScreen
                || screen instanceof PhoneCallScreen
                || screen instanceof PhoneSettingsScreen
                || screen instanceof PhoneSocialSetupScreen;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();

        // Minecraft's menu blur is a client option. Temporarily disable it only while HMN Phone is open.
        if (isPhoneScreen(minecraft.screen)) {
            if (previousMenuBlur == null) {
                previousMenuBlur = minecraft.options.menuBackgroundBlurriness().get();
            }
            if (minecraft.options.menuBackgroundBlurriness().get() != 0) {
                minecraft.options.menuBackgroundBlurriness().set(0);
            }
        } else if (previousMenuBlur != null) {
            minecraft.options.menuBackgroundBlurriness().set(previousMenuBlur);
            previousMenuBlur = null;
        }

        if (minecraft.player == null || minecraft.level == null) return;

        long now = System.currentTimeMillis();
        if (now - lastSnapshotRequest >= 2000L) {
            PhoneNetwork.requestSnapshot(4);
            lastSnapshotRequest = now;
        }

        boolean phoneOpen = isPhoneScreen(minecraft.screen);
        if (phoneOpen) {
            while (PhoneKeyMappings.OPEN_PHONE.consumeClick()) {
                minecraft.setScreen(null);
            }
        } else if (minecraft.screen == null) {
            while (PhoneKeyMappings.OPEN_PHONE.consumeClick()) {
                if (previousMenuBlur == null) {
                    previousMenuBlur = minecraft.options.menuBackgroundBlurriness().get();
                }
                minecraft.options.menuBackgroundBlurriness().set(0);
                minecraft.setScreen(new PhoneHomeScreen());
            }
        }

        var call = PhoneClientData.currentCall();
        if (call != null && ("RINGING".equals(call.status()) || "ANSWERED".equals(call.status()))) {
            if (!(minecraft.screen instanceof PhoneCallScreen)) {
                minecraft.setScreen(new PhoneCallScreen(minecraft.screen));
            }
        }
    }
}
