package io.github.stanis360.lebendeswerkzeug.logic;

/** Alle Zahlen des Werkzeugs. Stufen zählen von 1 bis 5. */
public final class LifeMath {
    public static final int STAGES = 5;
    private static final int[] FOOD = {500, 1500, 5000, 20000, 80000};
    private static final int[] GROWTH = {150, 1000, 4000, 12000};
    private static final int[] METAL = {32, 16, 16, 16};
    private static final float[] SPEED = {7, 10, 15, 24, 40};
    private static final double[] DAMAGE = {6, 8, 11, 15, 22};
    private static final int[] BUDS = {0, 2, 4, 8, 16};
    private static final int[] INTERVAL = {20, 10, 5, 2, 1};
    private static final int[] WORK = {1, 1, 1, 2, 4};
    /** Übung, nach der ein neuer Ableger wächst. */
    public static final int BUD_COST = 150;
    /** So viel Metall kostet das Umlernen einer Fähigkeit. */
    public static final int RELEARN = 4;
    public static final float HUNGRY = 0.25f;
    public static final float QUICK = 1.4f;
    public static final float BOOST = 1.5f;

    private LifeMath() {}

    private static int index(int stage) {
        return Math.clamp(stage, 1, STAGES) - 1;
    }

    public static int maxFood(int stage) {
        return FOOD[index(stage)];
    }

    /** Übung bis zur nächsten Stufe, 0 bei der letzten. */
    public static int growthNeeded(int stage) {
        return stage >= STAGES ? 0 : GROWTH[index(stage)];
    }

    /** Barren für das Wachsen auf die nächste Stufe. */
    public static int metalNeeded(int stage) {
        return stage >= STAGES ? 0 : METAL[index(stage)];
    }

    public static double damage(int stage) {
        return DAMAGE[index(stage)];
    }

    public static float speed(int stage, boolean quick, boolean boosted, boolean hungry) {
        return SPEED[index(stage)] * (quick ? QUICK : 1) * (boosted ? BOOST : 1) * (hungry ? HUNGRY : 1);
    }

    public static int talentCap(int stage) {
        return stage <= 1 ? 1 : stage <= 3 ? 2 : 3;
    }

    public static int maxBuds(int stage) {
        return BUDS[index(stage)];
    }

    /** Kürzester Takt eines Ablegers in Ticks. */
    public static int interval(int stage) {
        return INTERVAL[index(stage)];
    }

    /** Blöcke, die ein Ableger je Takt schafft. */
    public static int work(int stage) {
        return WORK[index(stage)];
    }

    /** Größte Fläche eines Ablegers: 0 heißt ein Block, 1 heißt 3 x 3. */
    public static int area(int stage) {
        return stage >= 5 ? 2 : stage >= 3 ? 1 : 0;
    }

    /** Wie viele Stücke Futter gefressen werden: nie mehr, als hineinpasst, aber mindestens eines, solange Platz ist. */
    public static int bites(int food, int max, int value, int available) {
        if (food >= max || value <= 0) {
            return 0;
        }
        return Math.min(available, Math.max(1, (max - food) / value));
    }
}
