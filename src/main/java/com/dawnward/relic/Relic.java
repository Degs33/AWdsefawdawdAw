package com.dawnward.relic;

/** Every relic: its id and the vanilla item that sets its recipe apart. */
public enum Relic {
    GRUDGE_BOTTLE, IOU_CONTRACT, BALANCE_SCALES, TETHER_SPOOL, MARIONETTE_CROSS,
    YESTERDAY_STAKE, AFTERIMAGE_REEL, CONDUCTOR_BATON, STILL_CAMERA, SHADOW_STAPLER,
    RUMOR_QUILL, ECHO_SHELL, TRAIT_MASK, HEX_SPOON, PICKPOCKET_LINE,
    FALL_JAR, LEVEL_LINE, BRIDGE_LOOM, LADDER_SPOOL, CINDER_GLOVE,
    HOLLOW_KNOCKER, WEATHER_JAR, HOMECOMING_KNOT, CHAOS_DIE, BEAT_METRONOME;

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
