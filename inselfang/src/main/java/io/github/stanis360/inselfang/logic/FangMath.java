package io.github.stanis360.inselfang.logic;

/** Alle Formeln der Mod an einer Stelle, ohne Minecraft, damit sie sich leicht prüfen lassen. */
public final class FangMath {
    public static final int MAX_TIER = 6;
    public static final int MAX_SIZE = 6;
    public static final int MAX_CANDIDATES = 7;
    /** So lange bleibt eine Insel am Himmel, bevor sie weiterzieht. */
    public static final int DRIFT_TICKS = 6000;
    public static final int SHOOT_TICKS = 30;
    private static final int[] RADIUS = {0, 5, 7, 10, 14, 18, 23};

    private FangMath() {}

    public static int radius(int size) {
        return RADIUS[Math.clamp(size, 1, MAX_SIZE)];
    }

    /** Drei gleiche Inseln ergeben die nächste Größe. */
    public static long mass(int size) {
        long mass = 1;
        for (int i = 1; i < size; i++) {
            mass *= 3;
        }
        return mass;
    }

    /** Stufe aus der Masse. Nach oben offen, nur die sichtbare Größe hört bei {@link #MAX_SIZE} auf. */
    public static int level(long mass) {
        int level = 1;
        for (long left = mass; left >= 3; left /= 3) {
            level++;
        }
        return level;
    }

    public static int size(long mass, int tier) {
        return Math.min(Math.min(level(mass), MAX_SIZE), tier);
    }

    /** Fortschritt zur nächsten Stufe von 0 bis 1. */
    public static double levelProgress(long mass) {
        double floor = Math.pow(3, level(mass) - 1);
        return Math.clamp((mass - floor) / (2 * floor), 0, 1);
    }

    /** Grundzeit für das Heranziehen, in Ticks. */
    public static double pullTicks(int size) {
        return 800 * Math.pow(1.7, size - 1);
    }

    /** Fortschritt pro Tick beim Ziehen. Ohne Strom läuft die Winde langsam weiter. */
    public static double pullSpeed(int size, int tier, int motors, boolean powered) {
        double boost = Math.pow(1.5, tier - 1) * (powered ? 3 + motors : 1);
        return boost / pullTicks(size);
    }

    public static long pullEnergy(int size, int motors) {
        return Math.round(40 * Math.pow(3, size - 1) * (1 + motors * 0.5));
    }

    public static long energyCapacity(int tier) {
        return Math.round(50_000 * Math.pow(5, tier - 1));
    }

    public static int candidates(int lenses) {
        return Math.min(MAX_CANDIDATES, 3 + lenses);
    }

    /** Pause, bis an einem leeren Platz am Himmel eine neue Insel auftaucht. */
    public static int refillTicks(int lenses) {
        return 400 / (1 + lenses);
    }

    public static long storeLimit(int tier) {
        return 4096L * Math.round(Math.pow(5, tier - 1));
    }

    /**
     * Bis zur größten Größe zählt die Masse fast voll, danach bringt jede Stufe noch rund ein Viertel mehr.
     * Sonst würde eine Winde mit Steuermann nach ein paar Stunden jede andere Quelle überholen.
     */
    private static double massFactor(long mass) {
        long full = mass(MAX_SIZE);
        return Math.pow(Math.min(mass, full), 0.8) * Math.pow(Math.max(1, (double) mass / full), 0.2);
    }

    /** Aufschlag für jede andere Inselart in der Nähe. */
    public static double archipelago(int otherKinds) {
        return 1 + otherKinds * 0.1;
    }

    /** Gegenstände pro Minute, die eine angedockte Insel liefert. */
    public static double yieldPerMinute(long mass, double rarity, int harvest, int otherKinds, double research) {
        return 20 * massFactor(mass) * rarity * (1 + harvest * 0.5) * archipelago(otherKinds) * research;
    }

    /** Millibucket pro Sekunde für Inseln mit Quelle. */
    public static long fluidPerSecond(long mass, int harvest) {
        return Math.round(250 * massFactor(mass) * (1 + harvest * 0.5));
    }

    public static long tankCapacity(int tier) {
        return 16_000L * Math.round(Math.pow(4, tier - 1));
    }

    public static long shards(int size, int rarity) {
        return mass(size) * 2 * (1 + rarity);
    }

    /** Chancen für gewöhnlich, selten, episch, legendär. */
    public static double[] rarityChances(int lenses, int discoveredPercent) {
        double luck = 1 + lenses * 0.35 + discoveredPercent / 100.0;
        double legendary = Math.min(0.2, 0.01 * luck);
        double epic = Math.min(0.3, 0.05 * luck);
        double rare = Math.min(0.4, 0.18 * luck);
        return new double[] {1 - legendary - epic - rare, rare, epic, legendary};
    }

    /** Größere Inseln sind häufiger, sobald die Winde sie halten kann. */
    public static int pickSize(int tier, double roll) {
        double total = 0;
        for (int i = 1; i <= tier; i++) {
            total += Math.pow(1.35, i);
        }
        double left = roll * total;
        for (int i = 1; i <= tier; i++) {
            left -= Math.pow(1.35, i);
            if (left < 0) {
                return i;
            }
        }
        return tier;
    }
}
