package io.github.stanis360.himmelsfluegel.logic;

/** Alle Zahlen rund ums Fliegen und Wachsen. Geschwindigkeiten in Blöcken je Sekunde. */
public final class WingMath {
    public static final int STAGES = 5;
    /** So viele Meter muss man seit der letzten Stufe geflogen sein. */
    private static final int[] METRES = {500, 15_000, 60_000, 200_000};
    /** So viel Metall kostet der Schritt auf die nächste Stufe. */
    private static final int[] METAL = {16, 16, 4, 4};
    private static final double[] BOOST = {0, 0, 40, 60, 90};
    private static final double[] BOOST_SECONDS = {0, 0, 10, 15, 30};
    private static final double REFILL_SECONDS = 8;
    /** Ist der Wind ganz leer, geht es erst mit so viel wieder los. */
    public static final float RESTART = 0.2f;
    public static final int FLAPS = 3;
    public static final int ROLL_TICKS = 12;
    public static final int ROLL_COOLDOWN = 25;
    public static final int HOME_HOLD_TICKS = 30;
    public static final int HOME_COOLDOWN = 100;
    /** So weit muss man über dem Nichts fallen, bis die Flügel zugreifen. */
    public static final float CATCH_AFTER = 16;
    public static final double SHOCK_RADIUS = 6;
    /** Weiter als das kommt niemand in einem Tick, alles darüber war ein Teleport. */
    public static final double LONGEST_STEP = 8;

    private WingMath() {}

    private static int index(int stage) {
        return Math.clamp(stage, 1, STAGES) - 1;
    }

    /** Meter bis zur nächsten Stufe, 0 auf der letzten. */
    public static int metresNeeded(int stage) {
        return stage >= STAGES ? 0 : METRES[index(stage)];
    }

    public static int metalNeeded(int stage) {
        return stage >= STAGES ? 0 : METAL[index(stage)];
    }

    public static double boostSpeed(int stage) {
        return BOOST[index(stage)];
    }

    /** Wie viel Wind ein Tick Boost verbraucht. Der ganze Vorrat ist 1. */
    public static float windUse(int stage, boolean tailwind) {
        double seconds = BOOST_SECONDS[index(stage)] * (tailwind ? 2 : 1);
        return seconds <= 0 ? 1 : (float) (1 / (seconds * 20));
    }

    public static float windGain() {
        return (float) (1 / (REFILL_SECONDS * 20));
    }

    public static float shockDamage(int stage) {
        return stage >= 5 ? 20 : 12;
    }
}
