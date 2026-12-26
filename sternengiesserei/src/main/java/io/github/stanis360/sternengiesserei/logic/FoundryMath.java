package io.github.stanis360.sternengiesserei.logic;

/** Alle Zahlen der Gießerei. Mengen in mB, ein Barren sind 90. */
public final class FoundryMath {
    public static final int INGOT = 90;
    public static final int MAX_LEVEL = 5;
    public static final int MAX_WIDTH = 5;
    public static final int MAX_HEIGHT = 6;
    public static final int MAX_BELLOWS = 8;
    public static final int WHEEL_LEVELS = 4;
    /** Ein mB Lava brennt so viele Ticks, wie im Ofen auch. */
    public static final int TICKS_PER_LAVA = 20;
    public static final int LAVA_TANK = 16000;

    private static final double[] SPEED = {1, 4, 16, 64, 256};
    private static final int[] YIELD = {135, 160, 180, 225, 270};
    private static final double[] FUEL = {100, 60, 30, 12, 4};
    private static final double[] STARLIGHT = {1, 0.5, 0.25, 0.1, 0.025};
    private static final int[] CAPACITY = {1440, 2880, 5760, 11520, 23040};
    private static final int[] TAP = {30, 120, 500, 2000, 10000};
    private static final int[] WHEEL = {4, 20, 100, 500};
    /** Was der Ausbau auf Stufe 2 bis 5 an flüssigem Metall kostet, in Barren. */
    private static final int[] UPGRADE = {16, 32, 48, 24};
    /** Barren für den Ausbau des Gießrads auf Stufe 2 bis 4. */
    private static final int[] WHEEL_UPGRADE = {8, 8, 8};

    private FoundryMath() {}

    /** Geschmolzene Barren-Portionen pro Sekunde. */
    public static double speed(int level, int bellows) {
        return SPEED[level - 1] * (1 + 0.5 * Math.min(bellows, MAX_BELLOWS));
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
