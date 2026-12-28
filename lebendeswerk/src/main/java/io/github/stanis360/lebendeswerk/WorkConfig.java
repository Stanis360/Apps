package io.github.stanis360.lebendeswerk;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class WorkConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue SPEED;
    public static final ModConfigSpec.IntValue ENERGY;
    public static final ModConfigSpec.BooleanValue DRINKS;
    public static final ModConfigSpec.BooleanValue EATS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> PREFERRED;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        SPEED = b.comment("Faktor auf das Tempo aller Organe").defineInRange("speed", 1.0, 0.01, 1000);
        ENERGY = b.comment("Strom für einen einfachen Vorgang in FE, 0 schaltet den Verbrauch aus").defineInRange("energy", 1000, 0, 1_000_000);
        DRINKS = b.comment("Ob das Werk aus Wasser vor seinem Maul trinkt").define("drinks", true);
        EATS = b.comment("Ob das Werk frisst, was vor seinem Maul liegt oder in einer Kiste davor steckt").define("eats", true);
        PREFERRED = b.comment("Kommt Staub oder Barren in mehreren Mods vor, gilt der aus der Mod, die hier zuerst steht")
                .defineListAllowEmpty("preferred_mods", List.of("minecraft", "alltheores", "allthemodium", "kubejs", "mekanism", "lebendeswerk"),
                        () -> "minecraft", o -> o instanceof String);
        SPEC = b.build();
    }

    private WorkConfig() {}

    public static double speed() {
        return SPEC.isLoaded() ? SPEED.get() : SPEED.getDefault();
    }

    public static int energy() {
        return SPEC.isLoaded() ? ENERGY.get() : ENERGY.getDefault();
    }
}
