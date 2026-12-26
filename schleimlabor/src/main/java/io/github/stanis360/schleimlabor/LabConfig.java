package io.github.stanis360.schleimlabor;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class LabConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue SPEED;
    public static final ModConfigSpec.DoubleValue BONUS;
    public static final ModConfigSpec.DoubleValue GROWING;
    public static final ModConfigSpec.DoubleValue BREEDING;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> PREFERRED;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        SPEED = b.comment("Faktor auf das Arbeitstempo aller Schleime").defineInRange("speed", 1.0, 0, 1000);
        BONUS = b.comment("Faktor auf das, was die Anlage Ertrag obendrauf gibt").defineInRange("bonus", 1.0, 0, 100);
        GROWING = b.comment("Faktor auf die Kosten fürs Wachsen").defineInRange("growing_cost", 1.0, 0, 64);
        BREEDING = b.comment("Faktor auf das Tempo beim Kreuzen und Schlüpfen").defineInRange("breeding_speed", 1.0, 0.01, 1000);
        PREFERRED = b.comment("Kommt eine Platte in mehreren Mods vor, gilt die aus der Mod, die hier zuerst steht")
                .defineListAllowEmpty("preferred_mods", List.of("minecraft", "alltheores", "allthemodium", "sternengiesserei", "kubejs", "mekanism"),
                        () -> "minecraft", o -> o instanceof String);
        SPEC = b.build();
    }

    private LabConfig() {}
}
