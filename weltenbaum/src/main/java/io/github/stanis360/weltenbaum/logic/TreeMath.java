package io.github.stanis360.weltenbaum.logic;

/** Alle Zahlen zur Balance an einer Stelle. */
public final class TreeMath {
    public static final int MAX_STAGE = 6;
    public static final int MAX_SITES = 12;
    public static final int MAX_QUALITY = 6;
    /** Ab dieser Größe trägt der Wipfel Kronenfrüchte. */
    public static final int CROWN_FRUIT_STAGE = 5;
    public static final int WATER_PER_BLOCK = 5;
    public static final int WATER_PER_FRUIT = 20;
    public static final double SCION_CHANCE = 0.04;

    private static final int RIPEN_TICKS = 1200;
    private static final int CROWN_FRUIT_TICKS = 20 * 60 * 40;
    private static final double[] GROWTH = {0.12, 0.25, 0.5, 1.2, 2.2, 4};
    private static final int[] SITES = {2, 3, 5, 7, 9, 12};
    private static final int[] FRUITS = {3, 4, 5, 6, 7, 8};

    private TreeMath() {}

    /** Blöcke pro Tick, die der Baum wächst. */
    public static double blocksPerTick(int stage, int fertilizer) {
        return GROWTH[stage - 1] * (1 + 0.25 * fertilizer);
    }

    public static int sites(int stage) {
        return SITES[stage - 1];
    }

    public static int fruitsPerCrown(int stage) {
        return FRUITS[stage - 1];
    }

    /** Anteil der Reife, der pro Tick dazukommt. Ein hungriger oder durstiger Baum schafft nur ein Viertel. */
    public static double ripenPerTick(Sort sort, int fertilizer, boolean fed) {
        return (1 + 0.2 * fertilizer) / (RIPEN_TICKS * sort.ripenFactor) * (fed ? 1 : 0.25);
    }

    public static double crownFruitPerTick(int stage, int fertilizer) {
        return stage < CROWN_FRUIT_STAGE ? 0 : (stage - CROWN_FRUIT_STAGE + 1) * (1 + 0.2 * fertilizer) / CROWN_FRUIT_TICKS;
    }

    /** Früchte pro reifer Frucht am Baum. Jede Güte bringt die Hälfte mehr. */
    public static double fruitsPerHarvest(int quality, int sweetness) {
        return Math.pow(1.5, quality - 1) * (1 + 0.2 * sweetness);
    }

    /** So viele Pfropfreiser derselben Sorte kostet die nächste Güte. */
    public static int scionsForNextQuality(int quality) {
        return 1 << (quality - 1);
    }

    public static double upkeepFactor(int roots) {
        return 1 - 0.12 * roots;
    }

    public static double nutrientsPerBlock(int stage) {
        return stage == 1 ? 0.5 : 1;
    }

    public static int nutrientCapacity(int stage) {
        return 1000 << (2 * (stage - 1));
    }

    public static int waterCapacity(int stage) {
        return 8000 << stage;
    }

    /** Ticks zwischen zwei Früchten, die ein Erntekorb pflückt. Unter einem Tick gibt es mehrere auf einmal. */
    public static double ticksPerPick(int speed) {
        return 80 / Math.pow(1.6, speed);
    }

    public static int neighborA(int site, int sites) {
        return site == 0 ? -1 : site == 1 ? sites - 1 : site - 1;
    }

    /** Der Wipfel (Ast 0) ist mit allen Ästen benachbart, die übrigen bilden einen Ring. */
    public static boolean areNeighbors(int a, int b, int sites) {
        if (a == b || a >= sites || b >= sites) {
            return false;
        }
        return a == 0 || b == 0 || neighborA(a, sites) == b || neighborA(b, sites) == a;
    }
}
