package io.github.stanis360.miniplanet.logic;

/** Alle Balance-Formeln an einem Ort, ohne Minecraft-Klassen, damit sie sich einzeln testen lassen. */
public final class PlanetMath {
    public static final int MAX_TIER = 5;
    public static final int MAX_SETTING = 100;
    /** Bis zu diesem Wert kosten Hitze und Druck nichts, damit der Start ohne Brennstoff klappt. */
    public static final int FREE_SETTING = 10;

    private static final double[] BLOCKS_PER_TICK = {1 / 30.0, 0.1, 0.25, 0.4, 0.6};
    private static final double BASE_MASS_PER_BLOCK = 2.0;

    /** Ein Mischplanet trägt etwas weniger Erz als ein gezielt eingestellter. */
    public static final double MIXED_YIELD = 0.8;
    /** Alles auf einmal zu züchten kostet mindestens so viel Energie wie Hitze und Druck auf diesem Wert. */
    private static final int MIXED_MIN_SETTING = 60;

    private PlanetMath() {}

    public static int clampTier(int tier) {
        return Math.max(1, Math.min(MAX_TIER, tier));
    }

    public static int radius(int tier) {
        return clampTier(tier) + 2;
    }

    public static double blocksPerTick(int tier, int growthUpgrades) {
        return BLOCKS_PER_TICK[clampTier(tier) - 1] * (1 + 0.25 * growthUpgrades);
    }

    /** Anteil der neuen Blöcke, die Erz werden, wenn Hitze und Druck genau passen. */
    public static double maxOreChance(int tier, double richnessUpgrades) {
        return Math.min(0.9, 0.22 + 0.08 * (clampTier(tier) - 1) + 0.03 * richnessUpgrades);
    }

    /** 1 bei exakt passender Einstellung, fällt mit dem Abstand glockenförmig gegen 0. */
    public static double closeness(double heat, double pressure, double oreHeat, double orePressure, double spread) {
        double dh = (heat - oreHeat) / spread;
        double dp = (pressure - orePressure) / spread;
        return Math.exp(-0.5 * (dh * dh + dp * dp));
    }

    public static double massPerBlock(int densityUpgrades) {
        return BASE_MASS_PER_BLOCK * (1 - 0.1 * densityUpgrades);
    }

    public static int massCapacity(int tier) {
        int t = clampTier(tier);
        return 4096 * t * t;
    }

    public static int energyCapacity(int tier) {
        return 400_000 * clampTier(tier);
    }

    public static int energyPerBlock(int tier, int heat, int pressure) {
        int h = Math.max(0, heat - FREE_SETTING);
        int p = Math.max(0, pressure - FREE_SETTING);
        return (h * h + p * p) * clampTier(tier) / 40;
    }

    public static int mixedEnergyPerBlock(int tier, int heat, int pressure) {
        return Math.max(energyPerBlock(tier, heat, pressure), energyPerBlock(tier, MIXED_MIN_SETTING, MIXED_MIN_SETTING));
    }

    /** Im Mischplaneten rücken häufige und seltene Erze näher zusammen, sonst bestünde er fast nur aus Eisen und Kohle. */
    public static double mixedWeight(double weight) {
        return Math.sqrt(weight);
    }
}
