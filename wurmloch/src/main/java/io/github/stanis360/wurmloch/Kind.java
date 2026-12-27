package io.github.stanis360.wurmloch;

import java.util.Locale;

/** Alle Maschinen mit den Werten, die sie voneinander unterscheiden. */
public enum Kind {
    TINY_HOLE(0, 9, Power.NONE, false, 3),
    EXCAVATOR(1, 18, Power.USES, true, 6),
    ENDLESS_FALL(9, 9, Power.USES, true, 6),
    TRADE_GATE(9, 9, Power.NONE, true, 6),
    GRADIENT_TURBINE(2, 1, Power.MAKES, true, 6),
    SUN_WINDOW(0, 0, Power.MAKES, true, 6),
    COLLAPSE_GENERATOR(9, 0, Power.MAKES, true, 6),
    SPACE_PRESS(9, 3, Power.USES, false, 6),
    GARDEN_HOLE(3, 12, Power.USES, false, 6),
    PREY_HOLE(3, 12, Power.USES, false, 6),
    SUCTION_HOLE(0, 18, Power.USES, false, 6),
    BREAK_HOLE(0, 9, Power.USES, false, 6),
    PLACE_HOLE(9, 0, Power.USES, false, 6),
    SPRING_HOLE(0, 0, Power.USES, false, 6),
    LINK_HOLE(0, 0, Power.NONE, false, 6),
    ETERNAL_WORMHOLE(8, 9, Power.USES, true, 1);

    public enum Power { NONE, USES, MAKES }

    public static final int MAX_TIER = 6;
    private static final int[] MAKES_PER_TICK = {120, 800, 6_000, 50_000, 400_000, 3_000_000};
    private static final int[] BIG_PER_TICK = {40, 250, 2_000, 15_000, 120_000, 900_000};
    private static final int[] SMALL_PER_TICK = {20, 80, 400, 2_000, 8_000, 30_000};

    public final int inputs;
    public final int outputs;
    public final Power power;
    /** Große Maschinen stehen auf einem Sockel und haben ein gezeichnetes Wurmloch darüber. */
    public final boolean big;
    public final int maxTier;

    Kind(int inputs, int outputs, Power power, boolean big, int maxTier) {
        this.inputs = inputs;
        this.outputs = outputs;
        this.power = power;
        this.big = big;
        this.maxTier = maxTier;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** FE pro Tick, die diese Stufe braucht oder liefert. */
    public int perTick(int tier) {
        int i = tier - 1;
        return switch (power) {
            case NONE -> 0;
            case MAKES -> (int) Math.min(Integer.MAX_VALUE, MAKES_PER_TICK[i] * Config.get(Config.POWER));
            case USES -> (int) Math.min(Integer.MAX_VALUE, (big ? BIG_PER_TICK : SMALL_PER_TICK)[i] * Config.get(Config.USAGE));
        };
    }

    public int capacity(int tier) {
        if (power == Power.NONE) {
            return 0;
        }
        int base = power == Power.MAKES ? MAKES_PER_TICK[tier - 1] : (big ? BIG_PER_TICK : SMALL_PER_TICK)[tier - 1];
        return (int) Math.min(2_000_000_000L, Math.max(20_000L, base * (power == Power.MAKES ? 1200L : 400L)));
    }

    /** Halbmesser des gezeichneten Wurmlochs. */
    public static float radius(int tier) {
        return new float[]{0.9f, 1.3f, 1.8f, 2.4f, 3.2f, 4.2f}[tier - 1];
    }
}
