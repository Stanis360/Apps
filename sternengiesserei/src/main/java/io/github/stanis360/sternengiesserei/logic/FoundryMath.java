package io.github.stanis360.sternengiesserei.logic;

import java.util.Locale;

/** Alle Zahlen der Gießerei. Mengen in mB, ein Barren sind 90. */
public final class FoundryMath {
    public static final int INGOT = 90;
    public static final int MAX_LEVEL = 5;
    public static final int MAX_WIDTH = 5;
    public static final int MAX_HEIGHT = 6;
    public static final int MAX_BELLOWS = 8;
    public static final int WHEEL_LEVELS = 5;
    /** So viele FE fasst eine Blitzspule. */
    public static final int COIL_CAPACITY = 200_000_000;
    /** So viele FE fasst ein einzelner Blitzspeicher. */
    public static final long CELL_CAPACITY = 50_000_000_000L;
    /** Ab dieser Größe macht das Schwarze Loch Leerenstahl, und so viele FE kostet ein Barren. Steht auch im Rezept in tools/assets.py. */
    public static final int VOID_STAGE = 3;
    public static final long VOID_ENERGY = 10_000_000;
    private static final long SURGE_PER_INGOT = 2_000_000;
    /** Ein mB Lava brennt so viele Ticks, wie im Ofen auch. */
    public static final int TICKS_PER_LAVA = 20;
    public static final int LAVA_TANK = 16000;

    private static final double[] SPEED = {1, 4, 16, 64, 256};
    private static final int[] YIELD = {135, 160, 180, 225, 270};
    private static final double[] FUEL = {100, 60, 30, 12, 4};
    private static final double[] STARLIGHT = {1, 0.5, 0.25, 0.1, 0.025};
    private static final int[] CAPACITY = {1440, 2880, 5760, 11520, 23040};
    private static final int[] TAP = {30, 120, 500, 2000, 10000};
    private static final int[] WHEEL = {4, 20, 100, 500, 2000};
    /** Was der Ausbau auf Stufe 2 bis 5 an flüssigem Metall kostet, in Barren. */
    private static final int[] UPGRADE = {16, 32, 48, 24};
    /** Barren für den Ausbau des Gießrads auf Stufe 2 bis 5. */
    private static final int[] WHEEL_UPGRADE = {8, 8, 8, 16};

    private FoundryMath() {}

    /** Geschmolzene Barren-Portionen pro Sekunde. Ein Mondbalg zählt wie vier Blasebälge, belegt aber nur einen der acht Plätze. */
    public static double speed(int level, int bellows, int moonBellows) {
        int moon = Math.min(moonBellows, MAX_BELLOWS);
        return SPEED[level - 1] * (1 + 0.5 * Math.min(bellows, MAX_BELLOWS - moon) + 2 * moon);
    }

    /** FE, die aus so viel mB Mondsilber Blitzgold machen. */
    public static long surge(int amount) {
        return SURGE_PER_INGOT * amount / INGOT;
    }

    /** Große Strommengen kurz und lesbar, zum Beispiel 12,5 G. */
    public static String power(long energy) {
        String[] units = {"", " k", " M", " G", " T", " P"};
        double value = energy;
        int unit = 0;
        while (value >= 1000 && unit < units.length - 1) {
            value /= 1000;
            unit++;
        }
        String number = String.format(Locale.GERMANY, unit == 0 ? "%.0f" : "%.1f", value);
        return (number.endsWith(",0") ? number.substring(0, number.length() - 2) : number) + units[unit];
    }

    /** So viel mB gibt ein Rohmetall, das im Ofen genau einen Barren gäbe. Sternenlicht legt ein Drittel drauf. */
    public static int yield(int level, boolean starlight) {
        int base = YIELD[level - 1];
        return starlight ? base * 4 / 3 : base;
    }

    /** Brenndauer in Ofen-Ticks je Barren-Portion. */
    public static double fuel(int level) {
        return FUEL[level - 1];
    }

    /** Sternenlicht in mB je Rohmetall. */
    public static double starlight(int level) {
        return STARLIGHT[level - 1];
    }

    public static int capacity(int level, int blocks) {
        return CAPACITY[level - 1] * blocks;
    }

    /** mB pro Tick, die ein Zapfhahn durchlässt. */
    public static int tap(int level) {
        return TAP[level - 1];
    }

    public static int upgradeCost(int level) {
        return UPGRADE[level - 1] * INGOT;
    }

    /** Durchschnittlicher Abstand zwischen zwei Sternschnuppen in Ticks. */
    public static double starInterval(int openColumns) {
        return 1000 / Math.sqrt(openColumns);
    }

    /** Sternenlicht in mB, das eine Sternschnuppe mitbringt. */
    public static int star(int level) {
        return 100 * level;
    }

    /** Gegossene Teile pro Sekunde. */
    public static int wheel(int level) {
        return WHEEL[level - 1];
    }

    public static int wheelUpgrade(int level) {
        return WHEEL_UPGRADE[level - 1];
    }

    /** Wie lange ein Guss auf dem Tisch oder im Becken abkühlt, in Ticks. */
    public static int cooling(int amount, boolean cooled) {
        int ticks = Math.clamp(20 + amount / 12, 20, 80);
        return cooled ? ticks / 2 : ticks;
    }

    /** Verteilt {@code total} so gleichmäßig wie möglich, ohne dass jemand mehr bekommt, als er fassen kann. */
    public static int[] share(int total, int[] room) {
        int[] out = new int[room.length];
        int left = total;
        while (left > 0) {
            int open = 0;
            for (int i = 0; i < room.length; i++) {
                open += out[i] < room[i] ? 1 : 0;
            }
            if (open == 0) {
                break;
            }
            int each = Math.max(1, left / open);
            for (int i = 0; i < room.length && left > 0; i++) {
                int add = Math.min(left, Math.min(each, room[i] - out[i]));
                out[i] += add;
                left -= add;
            }
        }
        return out;
    }
}
