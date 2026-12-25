package com.dawnward;

import net.minecraftforge.common.ForgeConfigSpec;

public final class WardConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue MAX_PLACED, BUBBLE_TICKS, BUBBLE_COOLDOWN, THROW_COOLDOWN;
    public static final ForgeConfigSpec.DoubleValue MAX_SIZE, THROW_SPEED;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        MAX_PLACED = b.defineInRange("maxPlacedWards", 3, 1, 16);
        MAX_SIZE = b.defineInRange("maxWardRadius", 3.0, 1.0, 6.0);
        THROW_SPEED = b.defineInRange("throwSpeed", 1.1, 0.3, 2.5);
        THROW_COOLDOWN = b.defineInRange("throwCooldownTicks", 20, 0, 1200);
        BUBBLE_TICKS = b.defineInRange("bubbleDurationTicks", 160, 20, 1200);
        BUBBLE_COOLDOWN = b.defineInRange("bubbleCooldownTicks", 400, 0, 6000);
        SPEC = b.build();
    }

    private WardConfig() {}
}
