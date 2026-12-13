package com.kjelbotn.hmnphone.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Persistent client-side preferences for the phone interface.
 */
public final class PhoneClientConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue DARK_MODE = BUILDER
            .comment("Use the dark appearance for HMN Phone.")
            .define("appearance.darkMode", true);

    public static final ModConfigSpec.BooleanValue NOTIFICATIONS_ENABLED = BUILDER
            .comment("Show phone notifications.")
            .define("notifications.enabled", true);

    public static final ModConfigSpec.BooleanValue UI_SOUNDS_ENABLED = BUILDER
            .comment("Enable interface sounds.")
            .define("sound.uiEnabled", true);

    public static final ModConfigSpec.BooleanValue VIBRATION_ENABLED = BUILDER
            .comment("Enable phone vibration feedback where supported.")
            .define("sound.vibrationEnabled", true);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private PhoneClientConfig() {}
}
