package io.github.stanis360.vulkanzucht.logic;

import java.util.List;

/** Alle Formeln an einem Ort, ohne Minecraft-Klassen, damit sie sich einzeln testen lassen. */
public final class VolcanoMath {
    public static final int MAX_TIER = 5;
    public static final int MAX_CALDERAS = 10;
    public static final int MAX_VALVE = 100;
    /** Ab diesem Füllstand lässt sich ein Ausbruch von Hand zünden. */
    public static final double IGNITE_AT = 0.8;
    /** Ausbrüche bringen mehr Strom als Dampf, dafür muss man die Bomben fangen. */
    public static final double ERUPTION_BONUS = 1.25;
    /** So viel stärker ist der Ausbruch, mit dem der Berg einstürzt. */
    public static final double CALDERA_BONUS = 4;

    private static final int[] MAX_LAYERS = {4, 8, 13, 19, 26};
    private static final double BASE_FE_PER_TICK = 40;
    /** So viel heißer ist der höchste Berg gegenüber einem frischen Loch. */
    private static final double HEIGHT_GAIN = 1500;
    private static final long MIN_CAPACITY = 200_000;

    private VolcanoMath() {}

    /** Summe aller Schichten als Faktoren. */
    public record Bonus(double heat, double steam, double force, double hunger) {}

    public static Bonus bonus(List<Layer> layers) {
        int heat = 0;
        int steam = 0;
        int force = 0;
        int saving = 0;
        for (Layer layer : layers) {
            heat += layer.heat;
            steam += layer.steam;
            force += layer.force;
            saving += layer.saving;
        }
        return new Bonus(1 + heat / 100.0, 1 + steam / 100.0, 1 + force / 100.0, Math.max(0.25, 1 - saving / 100.0));
    }

    public static int maxLayers(int tier) {
        return MAX_LAYERS[tier - 1];
    }

    /** Stufe 1 (Fumarole) bis 5 (Weltenschmelze), sie hängt nur an der Höhe. */
    public static int stage(int layers) {
        for (int tier = 1; tier < MAX_TIER; tier++) {
            if (layers <= MAX_LAYERS[tier - 1]) {
                return tier;
            }
        }
        return MAX_TIER;
    }

    /** Druck, der pro Tick entsteht, gemessen in FE. */
    public static double heat(List<Layer> layers, int heatUpgrades, int calderas) {
        double base = BASE_FE_PER_TICK * Math.pow(HEIGHT_GAIN, layers.size() / (double) MAX_LAYERS[MAX_TIER - 1]);
        return base * bonus(layers).heat() * (1 + 0.25 * heatUpgrades) * (1 + 0.2 * calderas);
    }

    /** Ticks bis zum Ausbruch bei geschlossenem Ventil. */
    public static double cycleTicks(int layers, int bellows) {
        return (600 + 60 * layers) / (1 + 0.15 * bellows);
    }

    /** Futter pro Tick, gemessen in Bruchstein. */
    public static double hunger(List<Layer> layers, int savingUpgrades) {
        return 4 * Math.pow(1.22, layers.size()) / 1200 * bonus(layers).hunger() * (1 - 0.12 * savingUpgrades);
    }

    public static int bombs(int layers) {
        return 6 + layers;
    }

    /** Was eine Schicht aus dem Prägungsplatz kostet. */
    public static int layerCost(Layer layer, int layers) {
        int cost = 1 + layers / 5;
        return layer == Layer.STAR ? (cost + 1) / 2 : cost;
    }

    /** Strom eines vollen Ausbruchs, wenn jede Bombe gefangen wird. */
    public static double eruptionEnergy(double pressure, List<Layer> layers) {
        return pressure * ERUPTION_BONUS * bonus(layers).force();
    }

    /** Der Speicher fasst immer mehrere Ausbrüche. */
    public static long energyCapacity(double heat, List<Layer> layers, int bellows) {
        double eruption = eruptionEnergy(heat * cycleTicks(layers.size(), bellows), layers);
        double steam = heat * bonus(layers).steam() * 1200;
        return (long) Math.max(MIN_CAPACITY, Math.max(eruption * (CALDERA_BONUS + 1), steam));
    }

    public static int calderaTier(int calderas) {
        return calderas < 3 ? 3 : calderas < 6 ? 4 : 5;
    }

    public static boolean canCollapse(int tier, int layers, int calderas) {
        return calderas < MAX_CALDERAS && tier >= calderaTier(calderas) && layers >= maxLayers(tier);
    }

    /** Lava in mB pro Tick. */
    public static double lava(int layers) {
        return 0.5 * stage(layers) * stage(layers);
    }

    /** Welche Schicht beim Umschichten weicht, -1 wenn schon alle aus diesem Material sind. */
    public static int replaceIndex(List<Layer> layers, Layer with) {
        int best = -1;
        for (int i = 0; i < layers.size(); i++) {
            Layer layer = layers.get(i);
            if (layer != with && (best < 0 || layer.ordinal() < layers.get(best).ordinal())) {
                best = i;
            }
        }
        return best;
    }

    // ---------------------------------------------------------------- Form des Berges, für Bild und Menü

    public static double height(double layers) {
        return 4 + layers;
    }

    public static double footRadius(double layers) {
        return 5 + layers * 1.05;
    }

    public static double craterRadius(double layers) {
        return 1.6 + layers * 0.14;
    }

    /** Radius in der Höhe f, 0 ist der Fuß und 1 der Kraterrand. Unten flach, oben steil wie ein echter Schichtvulkan. */
    public static double radius(double layers, double f) {
        double crater = craterRadius(layers);
        return crater + (footRadius(layers) - crater) * Math.pow(1 - Math.min(1, Math.max(0, f)), 1.55);
    }
}
