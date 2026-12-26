package io.github.stanis360.lebendeswerk.logic;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/** Ein Modul für den Anzug. Jedes Stück, das man einsetzt, ist eine Stufe. Kennt nichts von Minecraft. */
public enum Graft {
    SIGHT(1, Part.HEAD),
    BREATH(1, Part.HEAD),
    FEED(1, Part.HEAD),
    FLIGHT(1, Part.CHEST),
    HEAL(3, Part.CHEST),
    STRIDE(3, Part.LEGS),
    JUMP(3, Part.FEET),
    SOFT(1, Part.FEET),
    MAGNET(1, Part.FEET),
    SHIELD(4, Part.HEAD, Part.CHEST, Part.LEGS, Part.FEET),
    STORE(4, Part.HEAD, Part.CHEST, Part.LEGS, Part.FEET);

    public enum Part { HEAD, CHEST, LEGS, FEET }

    public final int max;
    private final Set<Part> fits;

    Graft(int max, Part first, Part... more) {
        this.max = max;
        this.fits = EnumSet.of(first, more);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public boolean fits(Part part) {
        return fits.contains(part);
    }

    // ---------------------------------------------------------------- Zahlen

    /** So viel FE passt hinein, je Speicher viermal mehr. */
    public static int capacity(int store) {
        return 1_000_000 << 2 * store;
    }

    /** Welcher Anteil des Schadens verschwindet. Vier Teile mit je vier Stufen halten 90 % ab. */
    public static float shield(int levels) {
        return Math.min(0.9f, levels * 0.9f / 16);
    }

    /** Je halbem Herz, das der Anzug abhält. */
    public static final int COST_HURT = 1000;
    /** Je Sekunde. */
    public static final int COST_FLIGHT = 4000;
    public static final int COST_SIGHT = 100;
    public static final int COST_FOOD = 2000;
    public static final int COST_HEAL = 2000;
    /** So weit zieht der Magnet, in Blöcken. */
    public static final int MAGNET_RANGE = 7;
}
