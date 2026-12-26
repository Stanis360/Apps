package io.github.stanis360.waldriese.logic;

/** Alle Zahlen zu Größe, Tempo und Wachstum an einer Stelle. */
public final class GiantMath {
    public static final int STAGES = 5;
    public static final int HERD = 6;
    public static final int MAX_UPGRADE = 4;
    /** So viel muss ein Riese geerntet haben, um diese Größe zu erreichen. */
    private static final int[] GROWTH = {0, 300, 2500, 15000, 80000};
    private static final float[] SCALE = {0.55f, 0.95f, 1.5f, 2.3f, 3.3f};
    private static final double[] SPEED = {2.2, 2.8, 3.5, 4.4, 5.6};
    private static final double[] REACH = {1.1, 1.5, 2.1, 2.9, 3.8};
    private static final int[] SWEEP = {0, 1, 1, 2, 3};
    private static final int[] CAPACITY = {64, 192, 640, 2048, 8192};
    private static final int[] PULL_TICKS = {50, 42, 34, 28, 22};
    private static final double[] SONG = {0.35, 0.7, 1.4, 2.8, 5.6};
    private static final int[] SOIL = {81, 144, 225, 324, 484};
    private static final int[] HERD_ROOM = {1, 2, 3, 4, 6};

    private GiantMath() {}

    /** Größe von 0 bis 4. */
    public static int stage(int growth) {
        int stage = 0;
        while (stage < STAGES - 1 && growth >= GROWTH[stage + 1]) {
            stage++;
        }
        return stage;
    }

    public static int growthFor(int stage) {
        return GROWTH[stage];
    }

    public static float scale(int stage) {
        return SCALE[stage];
    }

    /** Blöcke je Tick. */
    public static double speed(int stage, int swift) {
        return SPEED[stage] * haste(swift) / 20;
    }

    public static double haste(int swift) {
        return 1 + 0.35 * swift;
    }

    /** So nah muss er an sein Ziel heran. */
    public static double reach(int stage) {
        return REACH[stage];
    }

    /** So viele Felder rundherum schafft er beim Säen und Ernten mit einem Griff. */
    public static int sweep(int stage) {
        return SWEEP[stage];
    }

    public static int capacity(int stage) {
        return CAPACITY[stage];
    }

    public static int pullTicks(int stage, int swift) {
        return Math.max(8, (int) Math.round(PULL_TICKS[stage] / haste(swift)));
    }

    public static int handTicks(int stage, int swift) {
        return Math.max(6, (int) Math.round(PULL_TICKS[stage] * 0.45 / haste(swift)));
    }

    /** Wachstumsschübe je Tick, die sein Lied den Pflanzen gibt. */
    public static double song(int stage, int rain) {
        return SONG[stage] * (1 + 0.5 * rain) / 20;
    }

    public static double yield(int basket) {
        return 1 + 0.5 * basket;
    }

    public static int soil(int eldest, int wide) {
        return (int) (SOIL[eldest] * (1 + 0.5 * wide));
    }

    public static int herdRoom(int eldest) {
        return HERD_ROOM[eldest];
    }

    /** Die Größe, die der Älteste für diesen Platz in der Herde braucht. */
    public static int stageForRoom(int place) {
        int stage = 0;
        while (HERD_ROOM[stage] <= place) {
            stage++;
        }
        return stage;
    }
}
