package com.kjelbotn.hmnphone;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/**
 * Main entry point for HMN Phone.
 *
 * The phone is a virtual client interface; no physical phone item or block
 * is registered. Multiplayer features will be backed by server-authoritative
 * data and explicit network payloads.
 */
@Mod(HMNPhone.MOD_ID)
public final class HMNPhone {
    public static final String MOD_ID = "hmnphone";
    public static final Logger LOGGER = LogUtils.getLogger();

    public HMNPhone(IEventBus modEventBus) {
        LOGGER.info("HMN Phone is initializing.");
    }
}
