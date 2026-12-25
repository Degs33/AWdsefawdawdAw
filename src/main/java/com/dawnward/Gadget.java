package com.dawnward;

public enum Gadget {
    FOAM_HOSE(0), PULSE_BLASTER(6), ARC_CASTER(30), GRAVITY_GAUNTLET(10), SINGULARITY_GRENADE(160), RAIL_LANCE(40);

    public final int cooldown;

    Gadget(int cooldown) { this.cooldown = cooldown; }

    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
}
