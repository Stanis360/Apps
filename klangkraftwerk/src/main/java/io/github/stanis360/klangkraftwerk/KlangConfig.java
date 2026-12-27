package io.github.stanis360.klangkraftwerk;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class KlangConfig {
    public static final ModConfigSpec.DoubleValue ENERGY;
    public static final ModConfigSpec.DoubleValue GROWTH_SPEED;
    public static final ModConfigSpec.DoubleValue RESONANCE_SPEED;
    public static final ModConfigSpec SERVER;

    public static final ModConfigSpec.IntValue VOLUME;
    public static final ModConfigSpec.BooleanValue SHOW_STRINGS;
    public static final ModConfigSpec.BooleanValue SHOW_SKY;
    public static final ModConfigSpec CLIENT;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ENERGY = b.comment("Multiplikator auf den Strom (1 = normal)").defineInRange("energy", 1.0, 0, 100);
        GROWTH_SPEED = b.comment("Wie schnell Kristalle wachsen und Splitter abwerfen (1 = normal)")
                .defineInRange("growth_speed", 1.0, 0.01, 1000);
        RESONANCE_SPEED = b.comment("Wie schnell die Resonanz steigt (1 = normal)").defineInRange("resonance_speed", 1.0, 0.01, 1000);
        SERVER = b.build();

        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        VOLUME = c.comment("Lautstärke der Musik in Prozent (0 = aus), auch im Menü des Klangherzens einstellbar")
                .defineInRange("volume", 30, 0, 100);
        SHOW_STRINGS = c.comment("Leuchtende Saiten und Klangwellen zeichnen").define("show_strings", true);
        SHOW_SKY = c.comment("Lichtbalken, Himmelsleuchten und Klangsphären großer Herzen zeichnen").define("show_sky", true);
        CLIENT = c.build();
    }

    private KlangConfig() {}
}
