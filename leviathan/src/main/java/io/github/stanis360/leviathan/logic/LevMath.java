package io.github.stanis360.leviathan.logic;

/** Alle Balance-Formeln an einem Ort, ohne Minecraft-Klassen, damit sie sich einzeln testen lassen. */
public final class LevMath {
    public static final int MAX_TIER = 6;
    public static final int ZONES = 7;
    public static final int MAX_LEVEL = 10;
    public static final int MAX_GENE = 10;
    public static final int MAX_MOLTS = 8;
    /** So lange kann man nach dem Biss anschlagen. */
    public static final int BITE_TICKS = 50;
    public static final double STRIKE_BONUS = 1.3;
    public static final double TROPHY_FACTOR = 2.5;
    public static final int MAX_LINEAGE = 3;
    public static final int MAX_TOWERS = 4;
    public static final double HUNGRY = 0.1;

    private static final int[] ZONE_TIER = {1, 1, 2, 3, 4, 5, 6};
    private static final double[] CATCH = {6, 8, 13, 22, 45, 100, 220};
    private static final double[] DOCK = {0.15, 0.2, 0.4, 0.8, 1.6, 3.2, 6};
    private static final double[] APPETITE = {0.1, 0.12, 0.2, 0.35, 0.6, 1, 1.8};
    private static final int[] TOWER_ORES = {1, 4, 8, 24};
    private static final int[] TOWER_TICKS = {100, 80, 60, 40};
    private static final int[] TOWER_ENERGY = {2_000, 12_000, 40_000, 160_000};

    private LevMath() {}

    private static int zone(int zone) {
        return Math.clamp(zone, 1, ZONES) - 1;
    }

    /** Kettenstufe, die bis in diese Zone reicht. */
    public static int tierFor(int zone) {
        return ZONE_TIER[zone(zone)];
    }

    public static int deepestZone(int tier) {
        int deepest = 1;
        for (int z = 1; z <= ZONES; z++) {
            if (tierFor(z) <= tier) {
                deepest = z;
            }
        }
        return deepest;
    }

    /** So viele Blöcke unter dem Kran hängt der Köder. */
    public static int depth(int zone) {
        return 13 + 8 * (zone(zone) + 1);
    }

    // ---- Kran

    public static double winchSpeed(int tier, int zone, int motors) {
        return (1 + 0.5 * motors) * (1 + 0.15 * Math.max(0, tier - tierFor(zone)));
    }

    public static double sinkTicks(int zone) {
        return 50 + 20 * (zone(zone) + 1);
    }

    public static double haulTicks(int zone) {
        return 110 + 30 * (zone(zone) + 1);
    }

    /** Mittlere Wartezeit auf den Biss. */
    public static double waitTicks(int lures, boolean baited) {
        return 380 / (1 + 0.5 * lures) * (baited ? 1 : 1.8);
    }

    public static double catchOres(int zone, double mass, boolean struck, int hooks) {
        return CATCH[zone(zone)] * mass * (struck ? STRIKE_BONUS : 1) * (1 + 0.25 * hooks);
    }

    public static double trophyChance(int lures) {
        return 0.04 + 0.03 * lures;
    }

    /** Anteil des Fangs, den die Ernteklauen pro Tick lösen. */
    public static double clawShare(int claws, boolean powered) {
        return claws <= 0 ? 0 : claws / 240.0 * (powered ? 1.5 : 1);
    }

    public static long craneEnergy(int tier) {
        return 100_000L << 2 * (Math.clamp(tier, 1, MAX_TIER) - 1);
    }

    public static long motorCost(int motors, int zone) {
        return 20L * motors * (zone(zone) + 1);
    }

    public static long clawCost(int claws, int zone) {
        return 10L * claws * (zone(zone) + 1);
    }

    public static long storeLimit(int tier) {
        return 4096L << 3 * (Math.clamp(tier, 1, MAX_TIER) - 1);
    }

    public static int feedNeeded(int zone) {
        return 16 + 16 * zone(zone);
    }

    /** Schuppen, die ein Fang verliert. */
    public static int scales(int zone, double mass) {
        return (int) Math.max(1, Math.round((1 + 0.5 * zone(zone)) * mass));
    }

    // ---- Harpunenturm

    public static int towerOres(int mark) {
        return TOWER_ORES[Math.clamp(mark, 1, 4) - 1];
    }

    public static int towerTicks(int mark) {
        return TOWER_TICKS[Math.clamp(mark, 1, 4) - 1];
    }

    public static int towerEnergy(int mark) {
        return TOWER_ENERGY[Math.clamp(mark, 1, 4) - 1];
    }

    // ---- Zahme Leviathane

    public static double levelFactor(int level) {
        return 1 + 0.2 * (level - 1);
    }

    public static double moltFactor(int molts) {
        return 1 + 0.25 * molts;
    }

    public static double herdFactor(int otherSpecies) {
        return 1 + 0.05 * otherSpecies;
    }

    public static double dockRate(int zone, int level, int rich, int molts, int brushes, int otherSpecies) {
        return DOCK[zone(zone)] * levelFactor(level) * (1 + 0.15 * rich) * moltFactor(molts) * (1 + 0.25 * brushes) * herdFactor(otherSpecies);
    }

    /** Futter pro Sekunde. */
    public static double appetite(int zone, int level, int thrift, int feeders) {
        return APPETITE[zone(zone)] * (1 + 0.1 * (level - 1)) * (1 - 0.06 * thrift) * (1 - 0.15 * feeders);
    }

    /** Futter, um von {@code level} auf die nächste Stufe zu wachsen. */
    public static double levelCost(int level, int molts) {
        return 30 * Math.pow(level, 1.5) * moltFactor(molts);
    }

    public static double growthFactor(int growth) {
        return 1 + 0.2 * growth;
    }

    /** Wie groß ein Tier aussieht. */
    public static double size(int level, int growth, int molts) {
        return 0.7 + 0.045 * (level - 1) + 0.025 * growth + 0.03 * molts;
    }

    public static int elderScales(int molts) {
        return 2 + molts;
    }

    /** Erze, die bei einer Häutung abfallen, in Sekunden normaler Ernte. */
    public static double moltOres(double rate) {
        return 1_000 + rate * 900;
    }

    public static int breedFood(int zone) {
        return 64 * (zone(zone) + 1);
    }

    public static int breedTicks(int zone) {
        return 600 + 300 * zone(zone);
    }

    /** Erbanlage eines Jungtiers. {@code roll} liegt zwischen 0 und 1. */
    public static int inherit(int a, int b, double roll) {
        int best = Math.max(a, b);
        return Math.clamp(roll < 0.55 ? best + 1 : roll < 0.9 ? best : best - 1, 0, MAX_GENE);
    }
}
