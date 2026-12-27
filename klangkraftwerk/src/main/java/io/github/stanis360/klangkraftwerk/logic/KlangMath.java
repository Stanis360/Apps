package io.github.stanis360.klangkraftwerk.logic;

/** Alle Balance-Werte an einem Ort, ohne Minecraft-Klassen, damit sie sich einzeln testen lassen. */
public final class KlangMath {
    public static final int MAX_TIER = 5;
    public static final int MAX_BARS = 8;

    private static final int[] CRYSTALS = {3, 6, 9, 12, 16};
    private static final int[] TONES = {3, 4, 5, 6, 7};
    private static final int[] BARS = {2, 3, 4, 6, 8};
    private static final double[] CRYSTAL_POWER = {15, 32, 160, 570, 9_700};
    private static final int[] ENERGY_CAPACITY = {100_000, 2_000_000, 40_000_000, 400_000_000, 2_000_000_000};
    private static final double BOOK_BONUS = 0.04;
    private static final double SEED_POWER = 0.5;
    private static final double SILENT_POWER = 0.5;
    private static final int TICKS_PER_MINUTE = 1200;

    private KlangMath() {}

    public static int maxCrystals(int tier) {
        return CRYSTALS[tier - 1];
    }

    public static int maxTones(int tier) {
        return TONES[tier - 1];
    }

    public static int maxBars(int tier) {
        return BARS[tier - 1];
    }

    public static int energyCapacity(int tier) {
        return ENERGY_CAPACITY[tier - 1];
    }

    /** Strom pro Tick, den ein Kristall beisteuert, bevor das Lied ihn verstärkt. Ein Keim bringt die Hälfte. */
    public static double crystalPower(int tier, double growth) {
        return CRYSTAL_POWER[tier - 1] * (SEED_POWER + (1 - SEED_POWER) * growth);
    }

    public static double bookPower(int known) {
        return 1 + BOOK_BONUS * Integer.bitCount(known);
    }

    public static double upgradePower(int powerUpgrades, int echoUpgrades) {
        return (1 + 0.25 * powerUpgrades) * (1 + 0.15 * echoUpgrades);
    }

    public static double resonancePower(double resonance) {
        return SILENT_POWER + (1 - SILENT_POWER) * resonance;
    }

    /** Zuwachs der Resonanz pro Tick. Ein kleines Herz schwingt nach zwei Minuten voll, das größte nach zehn. */
    public static double resonancePerTick(int tier) {
        return 1.0 / (2 * TICKS_PER_MINUTE * tier);
    }

    /** Wachstum pro Tick. Ein Glaskristall ist nach drei Minuten reif, ein Sternkristall nach fünfzehn. */
    public static double growthPerTick(int crystalTier, int growthUpgrades) {
        return growthSpeed(growthUpgrades) / (3 * TICKS_PER_MINUTE * crystalTier);
    }

    /** Klangsplitter, die ein reifer Kristall pro Tick abwirft. */
    public static double shardsPerTick(int growthUpgrades) {
        return growthSpeed(growthUpgrades) / (1.5 * TICKS_PER_MINUTE);
    }

    private static double growthSpeed(int growthUpgrades) {
        return 1 + 0.3 * growthUpgrades;
    }

    /** 0 stumm, sonst 1 (Summen) bis 5 (Sphärenklang). */
    public static int stage(int tier, double resonance) {
        return Math.min(tier, 1 + (int) (resonance * tier));
    }
}
