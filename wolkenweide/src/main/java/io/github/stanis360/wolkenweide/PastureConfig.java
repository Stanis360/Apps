package io.github.stanis360.wolkenweide;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class PastureConfig {
    public static final ModConfigSpec SERVER;
    public static final ModConfigSpec CLIENT;
    public static final ModConfigSpec.DoubleValue PRODUCTS;
    public static final ModConfigSpec.DoubleValue BREEDING;
    public static final ModConfigSpec.DoubleValue HUNGER;
    public static final ModConfigSpec.BooleanValue SHOW_ANIMALS;
    public static final ModConfigSpec.IntValue DISTANCE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        PRODUCTS = b.comment("Multiplikator auf alles, was die Tiere liefern (1 = normal)").defineInRange("products", 1.0, 0, 1000);
        BREEDING = b.comment("Wie schnell Tiere anlocken, züchten und Junge bekommen (1 = normal)").defineInRange("breeding", 1.0, 0.01, 1000);
        HUNGER = b.comment("Wie viel Futter die Herde frisst (1 = normal)").defineInRange("hunger", 1.0, 0, 100);
        SERVER = b.build();
        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        SHOW_ANIMALS = c.comment("Tiere auf der Wolke zeichnen. Ausschalten hilft auf schwachen Rechnern.").define("show_animals", true);
        DISTANCE = c.comment("Bis zu dieser Entfernung in Blöcken ist die Wolke zu sehen").defineInRange("distance", 128, 16, 512);
        CLIENT = c.build();
    }

    private PastureConfig() {}
}
