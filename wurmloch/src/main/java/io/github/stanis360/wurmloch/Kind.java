package io.github.stanis360.wurmloch;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** Alle Maschinen mit den Werten, die sie voneinander unterscheiden. */
public enum Kind implements StringRepresentable {
    TINY_HOLE(0, 9, Power.NONE, false, 3),
    EXCAVATOR(1, 18, Power.USES, true, 7),
    ENDLESS_FALL(9, 9, Power.USES, true, 7),
    TRADE_GATE(9, 9, Power.NONE, true, 7),
    GRADIENT_TURBINE(2, 1, Power.MAKES, true, 7),
    SUN_WINDOW(0, 0, Power.MAKES, true, 7),
    COLLAPSE_GENERATOR(9, 0, Power.MAKES, true, 7),
    SPACE_PRESS(9, 3, Power.USES, false, 7),
    GARDEN_HOLE(3, 12, Power.USES, false, 7),
    PREY_HOLE(3, 12, Power.USES, false, 7),
    SUCTION_HOLE(0, 18, Power.USES, false, 7),
    BREAK_HOLE(0, 9, Power.USES, false, 7),
    PLACE_HOLE(9, 0, Power.USES, false, 7),
    SPRING_HOLE(0, 0, Power.USES, false, 7),
    LINK_HOLE(0, 0, Power.NONE, false, 7),
    ETERNAL_WORMHOLE(8, 9, Power.USES, true, 1),
    /** Die drei Fabriken fangen bei Stufe 3 an, vorher gibt es die Bauteile nicht. Jede Stufe braucht einen größeren Rahmen. */
    GIANT_SMELTER(9, 18, Power.USES, true, 7, 3, 0),
    PROCESSOR_FACTORY(9, 9, Power.USES, true, 7, 3, 0),
    CHEMISTRY_FACTORY(9, 18, Power.USES, true, 7, 3, 0),
    CONTROL_ROOM(0, 0, Power.NONE, true, 1),
    WORLD_EXCAVATOR(5, 18, Power.USES, true, 1, 1, 60_000_000),
    STAR_HEART(1, 0, Power.MAKES, true, 1, 1, 150_000_000);

    public enum Power { NONE, USES, MAKES }

    public static final int MAX_TIER = 7;
    private static final int[] MAKES_PER_TICK = {120, 800, 6_000, 50_000, 400_000, 3_000_000, 20_000_000};
    private static final int[] BIG_PER_TICK = {40, 250, 2_000, 15_000, 120_000, 900_000, 6_000_000};
    private static final int[] SMALL_PER_TICK = {20, 80, 400, 2_000, 8_000, 30_000, 120_000};

    public final int inputs;
    public final int outputs;
    public final Power power;
    /** Große Maschinen stehen auf einem Sockel und haben ein gezeichnetes Wurmloch darüber. */
    public final boolean big;
    public final int maxTier;
    public final int minTier;
    /** Fester Wert statt der Tabelle, für die Riesen nach dem Ende. */
    private final int fixedPower;

    Kind(int inputs, int outputs, Power power, boolean big, int maxTier) {
        this(inputs, outputs, power, big, maxTier, 1, 0);
    }

    Kind(int inputs, int outputs, Power power, boolean big, int maxTier, int minTier, int fixedPower) {
        this.inputs = inputs;
        this.outputs = outputs;
        this.power = power;
        this.big = big;
        this.maxTier = maxTier;
        this.minTier = minTier;
        this.fixedPower = fixedPower;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String getSerializedName() {
        return id();
    }

    /** FE pro Tick, die diese Stufe braucht oder liefert. */
    public int perTick(int tier) {
        return switch (power) {
            case NONE -> 0;
            case MAKES -> (int) Math.min(Integer.MAX_VALUE, base(tier) * Config.get(Config.POWER));
            case USES -> (int) Math.min(Integer.MAX_VALUE, base(tier) * Config.get(Config.USAGE));
        };
    }

    private int base(int tier) {
        return fixedPower > 0 ? fixedPower : (power == Power.MAKES ? MAKES_PER_TICK : big ? BIG_PER_TICK : SMALL_PER_TICK)[tier - 1];
    }

    public boolean isFactory() {
        return this == GIANT_SMELTER || this == PROCESSOR_FACTORY || this == CHEMISTRY_FACTORY;
    }

    public int capacity(int tier) {
        if (power == Power.NONE) {
            return 0;
        }
        int base = base(tier);
        return (int) Math.min(2_000_000_000L, Math.max(20_000L, base * (power == Power.MAKES ? 1200L : 400L)));
    }

    /** Halbmesser des gezeichneten Wurmlochs. */
    public static float radius(int tier) {
        return new float[]{0.9f, 1.3f, 1.8f, 2.4f, 3.2f, 4.2f, 5.4f}[tier - 1];
    }
}
