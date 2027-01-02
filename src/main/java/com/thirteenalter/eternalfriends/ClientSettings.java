package com.thirteenalter.eternalfriends;

import net.neoforged.neoforge.common.ModConfigSpec;

final class ClientSettings {
    static final ModConfigSpec SPEC;
    static final ModConfigSpec.DoubleValue SOUL_PULSE_INTENSITY, HEARTBEAT_VOLUME;
    static final ModConfigSpec.BooleanValue REDUCED_MOTION, CRITICAL_HEALTH_WARNING, RECOVERY_NOTIFICATIONS, RECOVERY_HUD;

    static {
        var builder = new ModConfigSpec.Builder();
        SOUL_PULSE_INTENSITY = builder.defineInRange("soulPulseIntensity", 1.0, 0.0, 1.0);
        HEARTBEAT_VOLUME = builder.defineInRange("heartbeatVolume", 1.0, 0.0, 1.0);
        REDUCED_MOTION = builder.define("reducedMotion", false);
        CRITICAL_HEALTH_WARNING = builder.define("criticalHealthWarning", true);
        RECOVERY_NOTIFICATIONS = builder.define("recoveryNotifications", true);
        RECOVERY_HUD = builder.define("recoveryHud", true);
        SPEC = builder.build();
    }

    private ClientSettings() {}
}
