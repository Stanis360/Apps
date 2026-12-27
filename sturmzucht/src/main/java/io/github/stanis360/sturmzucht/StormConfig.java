package io.github.stanis360.sturmzucht;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class StormConfig {
    public static final ModConfigSpec.DoubleValue ENERGY;
    public static final ModConfigSpec.DoubleValue GROWTH_SPEED;
    public static final ModConfigSpec.DoubleValue UPKEEP;
    public static final ModConfigSpec.BooleanValue STRAY_DAMAGE;
    public static final ModConfigSpec.IntValue STORM_HEIGHT;
    public static final ModConfigSpec SERVER;

    public static final ModConfigSpec.DoubleValue THUNDER_VOLUME;
    public static final ModConfigSpec.BooleanValue SHOW_STORM;
    public static final ModConfigSpec CLIENT;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ENERGY = b.comment("Multiplikator auf den Strom pro Blitz (1 = normal)").defineInRange("energy", 1.0, 0, 100);
        GROWTH_SPEED = b.comment("Wie schnell Stürme wachsen (1 = normal)").defineInRange("growth_speed", 1.0, 0.01, 1000);
        UPKEEP = b.comment("Multiplikator auf Wasser, Wärme und Staub (0 = kostenlos)").defineInRange("upkeep", 1.0, 0, 100);
        STRAY_DAMAGE = b.comment("Verletzen verirrte Blitze Spieler und Monster? Blöcke bleiben immer heil.").define("stray_damage", true);
        STORM_HEIGHT = b.comment("Höhe der Wolke über dem Kessel").defineInRange("storm_height", 15, 10, 60);
        SERVER = b.build();

        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        THUNDER_VOLUME = c.comment("Lautstärke des Donners (0 = aus)").defineInRange("thunder_volume", 0.35, 0, 1);
        SHOW_STORM = c.comment("Wolke zeichnen. Ausschalten hilft auf schwachen Rechnern.").define("show_storm", true);
        CLIENT = c.build();
    }

    private StormConfig() {}
}
