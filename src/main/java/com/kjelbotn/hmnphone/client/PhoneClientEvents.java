package com.kjelbotn.hmnphone.client;

import com.kjelbotn.hmnphone.HMNPhone;
import com.kjelbotn.hmnphone.client.screen.PhoneHomeScreen;
import com.kjelbotn.hmnphone.client.screen.PhoneCallScreen;
import com.kjelbotn.hmnphone.common.PhoneNetwork;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = HMNPhone.MOD_ID, value = Dist.CLIENT)
public final class PhoneClientEvents {
    private static long lastSnapshotRequest;
    private PhoneClientEvents() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) return;

        long now = System.currentTimeMillis();
        if (now - lastSnapshotRequest >= 2000L) {
            PhoneNetwork.requestSnapshot(4);
            lastSnapshotRequest = now;
        }

        if (minecraft.screen == null) {
            while (PhoneKeyMappings.OPEN_PHONE.consumeClick()) {
                minecraft.setScreen(new PhoneHomeScreen());
            }
        }

        var call = PhoneClientData.currentCall();
        if (call != null && (("RINGING".equals(call.status()) && call.incoming())
                || "ANSWERED".equals(call.status()))) {
            if (!(minecraft.screen instanceof PhoneCallScreen)) {
                minecraft.setScreen(new PhoneCallScreen(minecraft.screen));
            }
        }
    }
}
