package io.github.stanis360.traumaquarium.logic;

import org.jetbrains.annotations.Nullable;

/** Alle Zahlen der Mod an einem Ort. */
public final class ReefMath {
    public static final int MAX_TIER = 5;
    public static final int MAX_QUALITY = 10;
    public static final int MAX_CORAL = 5;
    public static final double CORAL_BONUS = 0.08;

    private static final int[] PLACES = {6, 10, 16, 24, 36};
    private static final int[] REACH = {32, 48, 64, 96, 128};
    /** Außenmaß und Höhe der Becken, die das Riffherz selbst bauen kann. */
    private static final int[] TANK_SIZE = {5, 7, 9, 11, 13};
    private static final int[] TANK_HEIGHT = {4, 5, 7, 8, 10};
    private static final int[] BREED_MINUTES = {1, 2, 4, 7, 12};
    private static final int[] CORAL_MINUTES = {10, 20, 40, 60};

    private ReefMath() {}

    public static int maxPlaces(int tier) {
        return PLACES[tier - 1];
    }

    /** Mehr Wasser gibt mehr Platz, aber immer langsamer. */
    public static int placesForWater(int water) {
        return (int) (0.61 * Math.pow(water, 0.59) + 1e-6);
    }

    public static int waterForPlaces(int places) {
        int water = Math.max(0, (int) Math.pow(places / 0.61, 1 / 0.59) - 2);
        while (placesForWater(water) < places) {
            water++;
        }
        return water;
    }

    public static int places(int tier, int water) {
        return Math.min(maxPlaces(tier), placesForWater(water));
    }

    public static int reach(int tier, double manta) {
        return (int) (REACH[tier - 1] * (1 + manta));
    }

    public static int tankSize(int size) {
        return TANK_SIZE[size - 1];
    }

    public static int tankHeight(int size) {
        return TANK_HEIGHT[size - 1];
    }

    public static double coralFactor(int coralLevel) {
        return 1 + CORAL_BONUS * coralLevel;
    }

    /** Wirkung einer Art. {@code whale} ist die Verstärkung durch den Sternenwal. */
    public static double effect(Species species, int quality, int coralLevel, double whale) {
        double value = species.perQuality * quality * coralFactor(coralLevel);
        return species == Species.STERNENWAL ? value : value * (1 + whale);
    }

    /** Dauer einer Brut in Ticks. */
    public static double breedTicks(Species child, int quality, double haste) {
        return BREED_MINUTES[child.tier - 1] * 1200.0 * (1 + 0.1 * (quality - 1)) / (1 + haste);
    }

    public static int breedFood(Species child) {
        return child.tier * 2;
    }

    /** Güte, die beide Eltern für diese Kreuzung mindestens brauchen. */
    public static int neededQuality(Species child) {
        return child.tier;
    }

    public static int pearls(Species species, int quality) {
        return species.tier + quality / 2;
    }

    /** Wachstum einer Koralle je Sekunde in Stufen, {@code growth} läuft von 1 bis {@link #MAX_CORAL}. */
    public static double coralGrowth(double growth) {
        int level = (int) growth;
        return level >= MAX_CORAL ? 0 : 1.0 / (CORAL_MINUTES[level - 1] * 60);
    }

    /** Eine Koralle wirft je Stufe eine Perle pro Stunde ab. */
    public static double coralPearls(int levels) {
        return levels / 3600.0;
    }

    public enum Match { NONE, CROSS, TOO_WEAK, REFINE, PERFECT }

    /** Was entsteht, wenn sich zwei Fische begegnen. */
    public record Brood(Match match, @Nullable Species child, int quality) {
        public boolean works() {
            return match == Match.CROSS || match == Match.REFINE || match == Match.PERFECT;
        }
    }

    public static Brood breed(Species a, int qualityA, Species b, int qualityB) {
        int weaker = Math.min(qualityA, qualityB);
        if (a == b) {
            return weaker >= MAX_QUALITY ? new Brood(Match.PERFECT, a, MAX_QUALITY) : new Brood(Match.REFINE, a, weaker + 1);
        }
        Species child = Species.child(a, b);
        if (child == null) {
            return new Brood(Match.NONE, null, 0);
        }
        return new Brood(weaker < neededQuality(child) ? Match.TOO_WEAK : Match.CROSS, child, 1);
    }

    /** Rundet so, dass im Mittel genau der Wert herauskommt. */
    public static int roundRandomly(double value, double random) {
        int whole = (int) Math.floor(value);
        return whole + (random < value - whole ? 1 : 0);
    }
}
