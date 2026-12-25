package com.dawnward;

public enum GemPower {
    COMET_HOOK(15),
    BLINK_SHARD(60),
    GALE_FAN(50),
    FROST_LANTERN(120),
    EMBER_BRAND(120),
    MENDING_CHIME(300),
    SKYBOUND_ANKLET(40),
    DASH_CRYSTAL(30),
    GRAVITY_ORB(140),
    STARFALL_ROD(100),
    MOONVEIL(400),
    TIDE_PEARL(400),
    SUN_PRISM(40),
    SEEKER_LENS(200),
    DRIFT_BELL(200),
    STONE_SIGIL(500),
    VERDANT_SEED(100),
    LIFT_CRYSTAL(140),
    SWAP_MIRROR(80),
    CLEARWATER_DROP(300);

    public final int cooldown;

    GemPower(int cooldown) {
        this.cooldown = cooldown;
    }

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
