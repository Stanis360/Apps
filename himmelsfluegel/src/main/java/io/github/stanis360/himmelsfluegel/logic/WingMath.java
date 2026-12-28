package io.github.stanis360.himmelsfluegel.logic;

/** Alle Zahlen rund ums Fliegen und Wachsen. Geschwindigkeiten in Blöcken je Sekunde. */
public final class WingMath {
    public static final int STAGES = 5;
    /** So viele Meter muss man seit der letzten Stufe geflogen sein. */
    private static final int[] METRES = {150, 3_000, 10_000, 25_000};
    /** So viel Metall kostet der Schritt auf die nächste Stufe. */
    private static final int[] METAL = {16, 8, 8, 4};
    private static final double[] BOOST = {0, 0, 40, 60, 90};
    private static final double[] BOOST_SECONDS = {0, 0, 10, 15, 30};
    private static final double REFILL_SECONDS = 8;
    /** Ist der Wind ganz leer, geht es erst mit so viel wieder los. */
    public static final float RESTART = 0.2f;
    public static final int FLAPS = 3;
    /** So lange schiebt ein Dash, ab Stufe 4 zur Seite genau eine Rolle lang. */
    public static final int DASH_TICKS = 12;
    /** Erst danach geht der nächste. */
    public static final int DASH_COOLDOWN = 14;
    /** Schub im ersten Tick, in Blöcken je Tick. */
    private static final double[] DASH = {0, 2, 2.3, 2.6, 2.9};
    private static final int[] DASH_CHARGES = {0, 1, 2, 3, 3};
    private static final double[] DASH_SECONDS = {3, 3, 3, 2.5, 2};
    public static final int HOME_HOLD_TICKS = 24;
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

    /** Der Schub beginnt mit voller Kraft und läuft weich aus. */
    public static double dashStep(int stage, int tick) {
        double left = Math.clamp(1 - tick / (DASH_TICKS + 1.0), 0, 1);
        return DASH[index(stage)] * left * left;
    }

    public static int dashCharges(int stage) {
        return DASH_CHARGES[index(stage)];
    }

    public static float dashGain(int stage) {
        return (float) (1 / (DASH_SECONDS[index(stage)] * 20));
    }

    public static float shockDamage(int stage) {
        return stage >= 5 ? 20 : 12;
    }
}
