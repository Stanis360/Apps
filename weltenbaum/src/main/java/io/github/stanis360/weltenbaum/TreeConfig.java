package io.github.stanis360.weltenbaum;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class TreeConfig {
    public static final ModConfigSpec.DoubleValue GROWTH_SPEED;
    public static final ModConfigSpec.DoubleValue RIPEN_SPEED;
    public static final ModConfigSpec.DoubleValue FRUIT_YIELD;
    public static final ModConfigSpec.DoubleValue UPKEEP;
    public static final ModConfigSpec.DoubleValue SCION_CHANCE;
    public static final ModConfigSpec.IntValue BASKET_RANGE;
    public static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        GROWTH_SPEED = b.comment("Wie schnell der Baum wächst (1 = normal)").defineInRange("growth_speed", 1.0, 0.01, 100);
        RIPEN_SPEED = b.comment("Wie schnell Früchte reifen (1 = normal)").defineInRange("ripen_speed", 1.0, 0.01, 100);
        FRUIT_YIELD = b.comment("Multiplikator auf die Zahl der geernteten Früchte").defineInRange("fruit_yield", 1.0, 0.1, 100);
        UPKEEP = b.comment("Multiplikator auf Wasser- und Nährstoffverbrauch (0 = kostenlos)").defineInRange("upkeep", 1.0, 0, 100);
        SCION_CHANCE = b.comment("Multiplikator auf die Chance, beim Ernten ein Pfropfreis zu bekommen").defineInRange("scion_chance", 1.0, 0, 25);
        BASKET_RANGE = b.comment("Waagerechte Reichweite des Erntekorbs bis zum Wurzelherz").defineInRange("basket_range", 32, 4, 96);
        SPEC = b.build();
    }

    private TreeConfig() {}
}
