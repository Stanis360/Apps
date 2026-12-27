package io.github.stanis360.miniplanet.logic;

/** Balance von Monden, Ring, Supernova, Schale und Sonnensystem. Ohne Minecraft-Klassen, damit testbar. */
public final class OrbitMath {
    public static final int MAX_NOVA = 8;
    public static final int MAX_VITALITY = 10;
    public static final int MOON_TIER = 3;
    public static final int RING_TIER = 4;
    public static final int MAX_MOON_LEVEL = 5;
    public static final int MAX_RING_SEGMENTS = 16;
    public static final int NOVA_MIN_SETTING = 95;
    public static final int NOVA_ENERGY = 1_500_000;
    public static final double GROWN_ENOUGH = 0.9;
    public static final int SHELL_PLATES = 96;
    public static final int OVERHEAT = 75;
    public static final int STAR_IGNITION_MASS = 100_000;
    public static final int STAR_PLANETS = 6;

    private static final double[] PLATE_POWER = {1, 5, 25, 500};
    private static final int BASE_SHELL_POWER = 800;

    private OrbitMath() {}

    // ---- Dauerhafte Verstärkung

    /** Jede Supernova macht den Kern für immer schneller. */
    public static double novaFactor(int nova) {
        return 1 + 0.25 * nova;
    }

    /** Früchte (aus dem Weltenbaum) erhöhen den Erzanteil dauerhaft um je 3 %. */
    public static double vitalityFactor(int vitality) {
        return 1 + 0.03 * vitality;
    }

    public static int novaLoot(int nova) {
        return 20_000 + 10_000 * nova;
    }

    public static int novaRemnants(int nova) {
        return 4 + 2 * nova;
    }

    // ---- Monde und Ring

    /** Masse, um von {@code level} auf die nächste Stufe zu wachsen. */
    public static int moonGrowthCost(int level) {
        return 5_000 << (2 * (level - 1));
    }

    public static double moonRollsPerSecond(int level, int nova) {
        return 0.25 * (1 << (level - 1)) * novaFactor(nova);
    }

    public static double ringRollsPerSecond(int segments, int nova) {
        return 0.125 * segments * novaFactor(nova);
    }

    // ---- Planetenschale

    /** Anteil der Kugel, der gerade wirklich zu ist. */
    public static double shellCover(int plates, int closedPercent) {
        return Math.min(1, plates / (double) SHELL_PLATES) * closedPercent / 100.0;
    }

    /** Temperatur, auf die sich die Schale langsam einpendelt. */
    public static double shellTargetHeat(double cover, double heat, int coolers) {
        return Math.max(0, 110 * cover * heat / 100.0 - 12 * coolers);
    }

    /** @param counts Platten je Sorte, von Kupfer bis Stern */
    public static double shellPower(int[] counts, int closedPercent, double heat, int tier, int nova, boolean overheated) {
        double strength = 0;
        int left = SHELL_PLATES;
        // Die besten Platten zählen zuerst.
        for (int i = PLATE_POWER.length - 1; i >= 0; i--) {
            int used = Math.min(left, counts[i]);
            strength += PLATE_POWER[i] * used;
            left -= used;
        }
        double size = Math.pow(PlanetMath.radius(tier) / (double) PlanetMath.radius(PlanetMath.MAX_TIER), 2);
        return BASE_SHELL_POWER * strength / SHELL_PLATES * closedPercent / 100.0 * (0.25 + 4.75 * heat / 100.0)
                * size * (1 + 0.5 * nova) * (overheated ? 0.5 : 1);
    }

    public static double shellMassPerSecond(double cover, int tier) {
        return 2 * cover * tier;
    }

    // ---- Sonnensystem

    public static double starBlocksPerSecond(int nova, int richness, int tier, int orbitUpgrades) {
        double size = Math.pow(PlanetMath.radius(tier) / (double) PlanetMath.radius(PlanetMath.MAX_TIER), 2);
        return 40 * size * novaFactor(nova) * (1 + 0.1 * richness) * (1 + 0.25 * orbitUpgrades);
    }

    public static double starMassPerSecond(int planets, int orbitUpgrades) {
        return 50 * planets * (1 + 0.25 * orbitUpgrades);
    }
}
