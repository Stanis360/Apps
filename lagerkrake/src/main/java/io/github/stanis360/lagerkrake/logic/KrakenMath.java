package io.github.stanis360.lagerkrake.logic;

/** Alle Zahlen zum Wachstum an einer Stelle. */
public final class KrakenMath {
    public static final int MAX_STAGE = 4;
    private static final int[] FOOD = {0, 40, 200, 800};
    private static final int[] ARMS = {6, 12, 20, 32};
    private static final int[] BOXES = {24, 64, 128, 256};
    private static final int[] REACH = {8, 12, 16, 24};
    private static final int[] TICKS = {30, 15, 8, 4};

    private KrakenMath() {}

    public static int stage(double food) {
        int stage = 1;
        while (stage < MAX_STAGE && food >= FOOD[stage]) {
            stage++;
        }
        return stage;
    }

    /** Futter, das für diese Stufe insgesamt nötig ist. */
    public static int foodFor(int stage) {
        return FOOD[stage - 1];
    }

    /** Wie viele Kistenhaufen sie gleichzeitig hält. */
    public static int arms(int stage) {
        return ARMS[stage - 1];
    }

    /** Wie viele einzelne Kisten in allen Haufen zusammen zählen. */
    public static int boxes(int stage) {
        return BOXES[stage - 1];
    }

    public static int reach(int stage) {
        return REACH[stage - 1];
    }

    /** Dauer eines Handgriffs an der Werkbank. */
    public static int craftTicks(int stage, double speed) {
        return Math.max(1, (int) Math.round(TICKS[stage - 1] / speed));
    }
}
