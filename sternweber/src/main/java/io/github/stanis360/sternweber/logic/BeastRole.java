package io.github.stanis360.sternweber.logic;

import java.util.Locale;

/** Was ein Sternentier an einem Platz tut: abholen, hinbringen oder dort arbeiten. */
public enum BeastRole {
    TAKE(0x58B4FF), GIVE(0xFFC84A), WORK(0x5CE08A);

    /** Farbe des Rahmens um den Platz. */
    public final int rgb;

    BeastRole(int rgb) {
        this.rgb = rgb;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static BeastRole byIndex(int index) {
        return values()[Math.floorMod(index, values().length)];
    }
}
