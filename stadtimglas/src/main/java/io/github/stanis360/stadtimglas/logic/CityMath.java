package io.github.stanis360.stadtimglas.logic;

/** Alle Zahlen zur Balance an einer Stelle. */
public final class CityMath {
    /** Im Rathaus kommen die ersten Siedler unter. */
    public static final int START_HOUSING = 2;
    public static final int CRAFT_WORK = 8;
    public static final int SMELT_WORK = 12;
    public static final int BUILD_TICKS = 160;
    /** So lange reicht einem Einwohner ein Nahrungspunkt. */
    public static final int TICKS_PER_FOOD = 2400;
    public static final int VARIETY_MAX = 5;
    public static final double POWER_BONUS = 3;
    public static final int[] AMOUNTS = {1, 4, 16, 64, 256, 1024, 4096, 16384, 65536, Integer.MAX_VALUE};
    private static final int[] PER_BUILDING = {4, 6, 10, 18, 32};
    private static final int[] NEEDED = {0, 16, 80, 250, 700};
    private static final int[] BUILD_COST = {1, 2, 3, 4, 6};

    private CityMath() {}

    /** Bewohner je Wohnhaus und Arbeitsplätze je Betrieb. */
    public static int perBuilding(int tier) {
        return PER_BUILDING[tier - 1];
    }

    public static int buildCostFactor(int tier) {
        return BUILD_COST[tier - 1];
    }

    /** So viele Einwohner braucht es für den Ausbau auf diese Stufe. */
    public static int populationFor(int tier) {
        return NEEDED[tier - 1];
    }

    public static int stockLimit(int tier) {
        return 1024 << 2 * (tier - 1);
    }

    public static int orderSlots(int tier) {
        return Math.min(8, 2 + tier * 2);
    }

    public static int energyCapacity(int tier) {
        return 50_000 * perBuilding(tier);
    }

    /** Zielwert der Zufriedenheit von 0,1 bis 1. */
    public static double happiness(boolean hungry, int variety, double green, double soot, boolean joy) {
        double value = 0.45 + 0.05 * Math.min(variety, VARIETY_MAX) + 0.25 * green - 0.25 * soot + (joy ? 0.15 : 0);
        return Math.clamp(hungry ? value - 0.4 : value, 0.1, 1);
    }

    /** Arbeit pro Tick. Jeder Arbeiter schafft bei voller Zufriedenheit einen Punkt pro Sekunde, mit Strom vier. */
    public static double workPerTick(double workers, double happiness, double poweredShare) {
        return workers * happiness * (1 + POWER_BONUS * poweredShare) / 20;
    }

    /** Neue Einwohner alle fünf Sekunden. */
    public static double growth(double population, int housing) {
        return Math.max(0, Math.min(housing - population, 1 + population * 0.03));
    }

    /** FE pro Tick, damit ein Einwohner mit Maschinen arbeitet. */
    public static int energyPerCitizen(int tier) {
        return 5 * tier;
    }

    /** Zusätzliche Barren beim Schmelzen von rohem Erz. */
    public static double oreBonus(int tier) {
        return 0.25 * (tier - 1);
    }

    /** Smaragde pro Minute. */
    public static double taxes(int markets, double happiness, int tier) {
        return markets * happiness * perBuilding(tier) / 8.0;
    }

    /** Nächste Menge in der Liste, auch wenn der jetzige Wert nicht darin steht. */
    public static int nextAmount(int amount, boolean up) {
        if (up) {
            for (int step : AMOUNTS) {
                if (step > amount) {
                    return step;
                }
            }
            return amount;
        }
        for (int i = AMOUNTS.length - 1; i >= 0; i--) {
            if (AMOUNTS[i] < amount) {
                return AMOUNTS[i];
            }
        }
        return AMOUNTS[0];
    }
}
