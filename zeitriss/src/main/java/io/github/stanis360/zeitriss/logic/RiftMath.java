package io.github.stanis360.zeitriss.logic;

/** Alle Balance-Formeln an einem Ort, ohne Minecraft-Klassen, damit sie sich einzeln testen lassen. */
public final class RiftMath {
    public static final int MAX_TIER = 5;
    public static final int MAX_LOOPS = 6;
    public static final int MAX_LAYERS = 16;
    public static final int MAX_TURNS = 8;
    /** Bis zu dieser Öffnung kostet der Riss nichts, damit der Start ohne Brennstoff klappt. */
    public static final int FREE_OPENING = 25;
    public static final int MIN_OPENING = 5;
    public static final int MAX_OPENING = 100;
    /** Wer so tief kommt und sichert, bekommt das Relikt der Epoche. */
    public static final double RELIC_DEPTH = 100;
    /** Ab hier zündet eine Zeitenwende. */
    public static final double TURNING_DEPTH = 150;
    public static final int MIN_THRESHOLD = 20;
    public static final int MAX_THRESHOLD = 98;
    public static final int MAX_STABILIZERS = 4;
    public static final double ECHO_INSTABILITY = 75;
    /** Eine Zeitschleife spielt langsamer ab, als die echte Ernte war. */
    public static final double LOOP_SPEED = 0.25;
    public static final int TURNING_LOOT = 5;

    private static final double[] BLOCKS_PER_SECOND = {0.4, 0.85, 1.8, 3.4, 6};
    private static final double[] STABILIZER_STRENGTH = {0.35, 0.8, 1.6};
    private static final double[] RADIUS = {1.5, 2.4, 3.5, 4.75, 6.5};
    private static final long[] ENERGY = {200_000, 1_000_000, 4_000_000, 16_000_000, 64_000_000};
    private static final long[] STORAGE = {2_048, 16_384, 131_072, 1_048_576, Integer.MAX_VALUE};

    private RiftMath() {}

    private static int index(int tier) {
        return Math.clamp(tier, 1, MAX_TIER) - 1;
    }

    public static double radius(int tier) {
        return RADIUS[index(tier)];
    }

    /** Abstand der Rissmitte vom Fuß des Ankers. Der Zahnkranz der letzten Stufe braucht mehr Luft. */
    public static double height(int tier) {
        return 1.35 + radius(tier) * 1.12 + (tier >= MAX_TIER ? 2.3 : 0);
    }

    public static long energyCapacity(int tier) {
        return ENERGY[index(tier)];
    }

    /** So viel passt von jeder Sorte ins Lager. */
    public static long storagePerType(int tier) {
        return STORAGE[index(tier)];
    }

    public static int loopSlots(int tier) {
        return tier >= 5 ? MAX_LOOPS : tier == 4 ? 2 : 0;
    }

    /** Je weiter offen, je tiefer und je wackliger, desto mehr kommt heraus. */
    public static double blocksPerSecond(int tier, double opening, double depth, double instability, int pulls, int turns) {
        double shaky = instability / 100;
        return BLOCKS_PER_SECOND[index(tier)] * (0.4 + 1.2 * opening / 100) * (1 + Math.min(depth, 300) / 100)
                * (1 + shaky * shaky) * (1 + 0.25 * pulls) * (1 + 0.25 * turns);
    }

    /** Anteil der Blöcke, die wertvoll sind. Der Rest ist Gestein und Erde der Epoche. */
    public static double oreShare(int tier, double depth) {
        return Math.min(0.8, 0.22 + 0.03 * index(tier) + 0.35 * Math.min(depth, 150) / 100);
    }

    /** Ein Erz taucht ab seiner Tiefe auf und wird danach schnell häufiger. */
    public static double depthFactor(double depth, double oreDepth) {
        return depth < oreDepth ? 0 : oreDepth <= 0 ? 1 : Math.min(1, 0.15 + (depth - oreDepth) / 20);
    }

    public static double depthPerSecond(double opening, int depthUpgrades) {
        return (0.5 + opening / 100) * (1 + 0.15 * depthUpgrades);
    }

    public static double stabilizer(int mark, boolean powered) {
        return STABILIZER_STRENGTH[Math.clamp(mark, 1, 3) - 1] * (powered ? 1.25 : 1);
    }

    public static int stabilizerEnergyPerTick(int mark) {
        return new int[] {5, 40, 320}[Math.clamp(mark, 1, 3) - 1];
    }

    /** Ein Rahmen, der für die Epoche eigentlich zu gut ist, hält sie ruhiger. */
    public static double stability(double stabilizers, int tier, int epochTier) {
        return 1 + stabilizers + 0.3 * Math.max(0, tier - epochTier);
    }

    public static double instabilityPerSecond(double danger, double opening, double depth, double stability) {
        double open = 0.4 + 1.2 * Math.pow(opening / 100, 1.5);
        return 0.62 * danger * open * (1 + depth * depth / 3600) / stability;
    }

    /** Ein Zeitbeben. {@code roll} liegt zwischen 0 und 1. */
    public static double quake(double danger, double stability, double roll) {
        return (3 + 4 * roll) * Math.clamp(danger / stability, 0.35, 1.7);
    }

    public static double knotRelief(int tier) {
        return 7 + tier;
    }

    /** Anteil der Ernte, den ein Zusammenbruch übrig lässt. */
    public static double keptOnCollapse(int nets) {
        return Math.min(1, 0.4 + 0.15 * nets);
    }

    public static double energyPerBlock(double danger, double opening, int tier) {
        double over = Math.max(0, opening - FREE_OPENING);
        return over * over * danger * (0.4 + 0.6 * tier) / 40;
    }

    public static double loopEnergyPerBlock(int tier) {
        return 40 * tier;
    }

    /** Zeitsplitter für eine gesicherte Ernte. */
    public static int shards(double depth, int tier) {
        return (int) (depth / 25) * (1 + index(tier) / 2);
    }
}
