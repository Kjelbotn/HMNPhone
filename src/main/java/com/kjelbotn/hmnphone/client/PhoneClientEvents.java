package com.kjelbotn.hmnphone.client;

import com.kjelbotn.hmnphone.HMNPhone;
import com.kjelbotn.hmnphone.client.screen.PhoneHomeScreen;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = HMNPhone.MOD_ID, value = Dist.CLIENT)
public final class PhoneClientEvents {
    private PhoneClientEvents() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.player == null || minecraft.level == null || minecraft.screen != null) {
            return;
        }

        while (PhoneKeyMappings.OPEN_PHONE.consumeClick()) {
            minecraft.setScreen(new PhoneHomeScreen());
        }
    }
}
