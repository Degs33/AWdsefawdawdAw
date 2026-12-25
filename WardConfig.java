package com.dawnward;

import net.minecraftforge.common.ForgeConfigSpec;

public final class WardConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue MAX_PLACED, BUBBLE_TICKS, BUBBLE_COOLDOWN, THROW_COOLDOWN;
    public static final ForgeConfigSpec.DoubleValue MAX_SIZE, THROW_SPEED, FLIGHT_SPEED;
    public static final ForgeConfigSpec.BooleanValue STAMINA;
    public static final ForgeConfigSpec.IntValue STAMINA_TICKS, MOTES;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        MAX_PLACED = b.defineInRange("maxPlacedWards", 3, 1, 16);
        MAX_SIZE = b.defineInRange("maxWardRadius", 3.0, 1.0, 6.0);
        THROW_SPEED = b.defineInRange("throwSpeed", 1.1, 0.3, 2.5);
        THROW_COOLDOWN = b.defineInRange("throwCooldownTicks", 20, 0, 1200);
        BUBBLE_TICKS = b.defineInRange("bubbleDurationTicks", 160, 20, 1200);
        BUBBLE_COOLDOWN = b.defineInRange("bubbleCooldownTicks", 400, 0, 6000);
        FLIGHT_SPEED = b.defineInRange("maxFlightSpeed", 1.6, 0.5, 3.0);
        STAMINA = b.define("flightStamina", true);
        STAMINA_TICKS = b.defineInRange("staminaTicks", 600, 100, 12000);
        MOTES = b.defineInRange("wardMotes", 600, 100, 1500);
        SPEC = b.build();
    }

    private WardConfig() {}
}
