package io.github.stanis360.sternengiesserei;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class FoundryConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue SPEED;
    public static final ModConfigSpec.DoubleValue FUEL;
    public static final ModConfigSpec.DoubleValue YIELD;
    public static final ModConfigSpec.DoubleValue STARS;
    public static final ModConfigSpec.DoubleValue DAMAGE;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> PREFERRED;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        SPEED = b.comment("Faktor auf das Schmelztempo").defineInRange("speed", 1.0, 0, 1000);
        FUEL = b.comment("Faktor auf den Brennstoff, 0 schaltet ihn aus").defineInRange("fuel", 1.0, 0, 1000);
        YIELD = b.comment("Faktor auf das, was Erz und Rohmetall mehr geben als im Ofen. 0 heißt: genau ein Barren wie im Ofen")
                .defineInRange("extra_yield", 1.0, 0, 100);
        STARS = b.comment("Faktor auf die Zahl der Sternschnuppen").defineInRange("stars", 1.0, 0, 1000);
        DAMAGE = b.comment("Schaden pro halbe Sekunde für alles, was im flüssigen Metall steht").defineInRange("damage", 3.0, 0, 1000);
        PREFERRED = b.comment("Kommt ein Barren in mehreren Mods vor, gilt der aus der Mod, die hier zuerst steht")
                .defineListAllowEmpty("preferred_mods", List.of("minecraft", "sternengiesserei", "alltheores", "allthemodium", "kubejs", "mekanism"),
                        () -> "minecraft", o -> o instanceof String);
        SPEC = b.build();
    }

    private FoundryConfig() {}
}
