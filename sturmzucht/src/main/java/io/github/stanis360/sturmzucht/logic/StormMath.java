package io.github.stanis360.sturmzucht.logic;

/** Alle Balance-Formeln an einem Ort, ohne Minecraft-Klassen, damit sie sich einzeln testen lassen. */
public final class StormMath {
    public static final int MAX_TIER = 5;
    public static final int MAX_SETTING = 100;
    public static final int SIZE_PER_STAGE = 20;
    public static final double MAX_SIZE = MAX_TIER * SIZE_PER_STAGE;
    /** Erst ab dieser Größe blitzt es. */
    public static final double MIN_STRIKE_SIZE = 1;

    /** Stromfaktor je Staubstufe, 0 heißt ohne Staub. */
    private static final double[] DUST_FACTOR = {0.5, 1, 3, 8, 15, 25};
    private static final int[] ENERGY_CAPACITY = {100_000, 2_000_000, 40_000_000, 400_000_000, 2_000_000_000};
    private static final double BASE_FE_PER_TICK = 80;
    /** So viel stärker ist der größte Sturm gegenüber einem ausgewachsenen Wölkchen. */
    private static final double SIZE_GAIN = 1500;

    private StormMath() {}

    public static int maxDust() {
        return DUST_FACTOR.length - 1;
    }

    /** Größe, auf die der Sturm zuläuft. Fehlt Wasser oder Wärme ganz, bleibt der Himmel leer. */
    public static double targetSize(int tier, int water, int heat) {
        return Math.min(tier * SIZE_PER_STAGE, Math.sqrt((double) water * heat));
    }

    /** Stufe 0 (kein Sturm) bis 5 (Ewiger Sturm). */
    public static int stage(double size) {
        return size <= 0 ? 0 : (int) Math.min(MAX_TIER, Math.ceil(size / SIZE_PER_STAGE));
    }

    /** Durchschnittlicher Strom, wenn jeder Blitz gefangen wird. */
    public static double energyPerTick(double size, int dust, int powerUpgrades, int speedUpgrades) {
        double base = size < SIZE_PER_STAGE
                ? BASE_FE_PER_TICK * size / SIZE_PER_STAGE
                : BASE_FE_PER_TICK * Math.pow(SIZE_GAIN, (size - SIZE_PER_STAGE) / (MAX_SIZE - SIZE_PER_STAGE));
        return base * DUST_FACTOR[dust] * (1 + 0.25 * powerUpgrades) * speedFactor(speedUpgrades);
    }

    /** Viel Wärme macht viele schwache Blitze, viel Wasser wenige starke. Der Strom insgesamt bleibt gleich. */
    public static double strikesPerSecond(double size, int water, int heat, int speedUpgrades) {
        double character = Math.max(0.5, Math.min(2, Math.sqrt(heat / (double) Math.max(1, water))));
        return Math.max(0.2, size / 25) * character * speedFactor(speedUpgrades);
    }

    private static double speedFactor(int speedUpgrades) {
        return 1 + 0.15 * speedUpgrades;
    }

    /** Wasser in mB und Wärme in Brenn-Ticks, beides pro Tick. */
    public static double upkeep(double size, int savingUpgrades) {
        double stages = Math.max(0.5, size / SIZE_PER_STAGE);
        return 0.25 * stages * stages * savingFactor(savingUpgrades);
    }

    /** Anteil eines Staubs, der pro Tick verbraucht wird. */
    public static double dustPerTick(double size, int savingUpgrades) {
        return Math.max(0.5, size / SIZE_PER_STAGE) / 600 * savingFactor(savingUpgrades);
    }

    private static double savingFactor(int savingUpgrades) {
        return 1 - 0.12 * savingUpgrades;
    }

    public static int energyCapacity(int tier) {
        return ENERGY_CAPACITY[tier - 1];
    }

    public static int waterCapacity(int tier) {
        return 4_000 * tier * tier;
    }

    /** Eine sehr heiße Ladung Brennstoff soll auf jeder Stufe hineinpassen. */
    public static int warmthCapacity(int tier) {
        return 20_000 * tier;
    }
}
