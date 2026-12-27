package io.github.stanis360.leviathan;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class LevConfig {
    public static final ModConfigSpec.DoubleValue YIELD;
    public static final ModConfigSpec.DoubleValue SPEED;
    public static final ModConfigSpec.DoubleValue ENERGY;
    public static final ModConfigSpec.DoubleValue FOOD;
    public static final ModConfigSpec.BooleanValue RESCUE;
    public static final ModConfigSpec SERVER;

    public static final ModConfigSpec.IntValue WILD;
    public static final ModConfigSpec CLIENT;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        YIELD = b.comment("Multiplikator auf alle Erzmengen (1 = normal)").defineInRange("yield", 1.0, 0, 1000);
        SPEED = b.comment("Multiplikator auf das Tempo von Kran, Türmen und Brutnest (1 = normal)").defineInRange("speed", 1.0, 0.01, 1000);
        ENERGY = b.comment("Multiplikator auf den Stromverbrauch (0 = kostenlos)").defineInRange("energy", 1.0, 0, 100);
        FOOD = b.comment("Multiplikator auf den Appetit zahmer Leviathane").defineInRange("food", 1.0, 0.01, 100);
        RESCUE = b.comment("Fangen angedockte Leviathane abstürzende Spieler auf?").define("rescue", true);
        SERVER = b.build();

        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        WILD = c.comment("So viele wilde Leviathane schwimmen unter einem Kran. 0 hilft auf schwachen Rechnern.").defineInRange("wild", 7, 0, 24);
        CLIENT = c.build();
    }

    private LevConfig() {}
}
