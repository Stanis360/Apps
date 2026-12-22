package io.github.stanis360.spiegelinsel.logic;

/** Alle Zahlen der Mod an einer Stelle, ohne Minecraft und damit leicht zu testen. */
public final class MirrorMath {
    public static final int MAX_TIER = 5;
    public static final int MAX_RETURN_SETTING = 10;
    /** Mehr gibt der Spiegel nie zurück. Unter 100 % bleibt jeder Kreislauf aus Bauen und Zerlegen ein Verlust. */
    public static final double MAX_YIELD = 0.95;
    public static final int SHARD_VALUE = 100;
    public static final int DEEP_GLASS_TIER = 3;
    public static final double SHIMMER_PER_DEEP_GLASS = 10_000;
    /** So viel FE steckt der Blitzableiter in einen Schimmer. */
    public static final double ENERGY_PER_SHIMMER = 2_000;
    /** Ohne Strom arbeitet der Spiegel weiter, aber nur so schnell. */
    public static final double UNPOWERED_SPEED = 0.25;
    /** Abschreiben dauert länger als alles andere. */
    public static final double COPY_SPEED = 0.25;
    /** Was man aus der Ausgabe verwirft, wird zu so viel Schimmer. */
    public static final double DISCARD_SHIMMER = 0.25;
    public static final int DURABILITY_PER_SHIMMER = 50;

    private static final int BASE_TICKS = 100;
    private static final int BASE_ENERGY = 200;
    private static final int[] RADIUS = {8, 14, 20, 32, 48};
    private static final int[] MACHINES = {2, 4, 6, 9, 12};

    private MirrorMath() {}

    public static int radius(int tier) {
        return RADIUS[tier - 1];
    }

    /** So viele Maschinen je Art spiegelt der Kern höchstens. */
    public static int machineLimit(int tier) {
        return MACHINES[tier - 1];
    }

    private static double boost(int tempo, int twin) {
        return (1 + 0.25 * tempo) * Math.pow(1.5, twin);
    }

    /** Umkehrungen pro Tick für alle Maschinen einer Art zusammen. */
    public static double workPerTick(int tier, int machines, int tempo, int twin) {
        return Math.min(machines, machineLimit(tier)) * Math.pow(4, tier - 1) * boost(tempo, twin) / BASE_TICKS;
    }

    public static double energyPerWork(int saving) {
        return BASE_ENERGY * (1 - 0.12 * saving);
    }

    /** Strom, den die Blitzableiter pro Tick höchstens in Schimmer verwandeln. */
    public static long condensePerTick(int tier, int rods, int tempo, int twin) {
        return (long) (Math.min(rods, machineLimit(tier)) * 80 * Math.pow(6, tier - 1) * boost(tempo, twin));
    }

    public static double maxYield(int tier, int polish) {
        return Math.min(MAX_YIELD, 0.6 + 0.05 * polish + 0.02 * (tier - 1));
    }

    public static double yield(int tier, int polish, int setting) {
        return maxYield(tier, polish) * setting / MAX_RETURN_SETTING;
    }

    /** Schimmer für die Zutaten, die beim Zerlegen verloren gehen. */
    public static double shimmerForLoss(double units, double yield, int gleam) {
        return units * (1 - yield) * gleamFactor(gleam);
    }

    public static double gleamFactor(int gleam) {
        return 1 + 0.25 * gleam;
    }

    public static double shimmerCapacity(int tier) {
        return 1_000 * Math.pow(10, tier - 1);
    }

    public static long energyCapacity(int tier) {
        return (long) (200_000 * Math.pow(10, tier - 1));
    }

    public static long storeLimit(int tier) {
        return (long) (10_000 * Math.pow(10, tier - 1));
    }

    public static double repairCost(int damage) {
        return Math.ceil(damage / (double) DURABILITY_PER_SHIMMER);
    }

    /** Preis für die Abschrift einer Verzauberung. Jede weitere Stufe kostet mehr, denn mit anderen Mods gehen sie weit über V hinaus. */
    public static long copyCost(int anvilCost, int level) {
        return 500L * Math.max(1, anvilCost) * level * (level + 1) / 2;
    }
}
