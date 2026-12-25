package com.dawnward.relic;

/** The planets the Planet Staff can fire. */
public enum Planet {
    MERCURY("Mercury", "Fast and light", 0xFFB0A89C, 3.0F, 6),
    VENUS("Venus", "Leaves a poison cloud", 0xFFE8B04A, 1.8F, 6),
    EARTH("Earth", "Heals you and grows plants", 0xFF3C8CDC, 1.6F, 8),
    MARS("Mars", "Explodes in flames", 0xFFD2502D, 2.0F, 12),
    JUPITER("Jupiter", "Huge shockwave", 0xFFD8A878, 1.1F, 20),
    SATURN("Saturn", "A wide ring slashes around it", 0xFFE6CD8C, 1.4F, 14),
    URANUS("Uranus", "Freezes the area", 0xFF8CE6E6, 1.5F, 10),
    NEPTUNE("Neptune", "Drags creatures together", 0xFF3C50D2, 1.5F, 10);

    public final String title;
    public final String power;
    public final int color;
    public final float speed;
    public final float damage;

    Planet(String title, String power, int color, float speed, float damage) {
        this.title = title;
        this.power = power;
        this.color = color;
        this.speed = speed;
        this.damage = damage;
    }

    public String id() {
        return "planet_" + name().toLowerCase(java.util.Locale.ROOT);
    }
}
