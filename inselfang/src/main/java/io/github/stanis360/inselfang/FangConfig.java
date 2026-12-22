package io.github.stanis360.inselfang;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class FangConfig {
    public static final ModConfigSpec.DoubleValue YIELD;
    public static final ModConfigSpec.DoubleValue SPEED;
    public static final ModConfigSpec.DoubleValue ENERGY;
    public static final ModConfigSpec.BooleanValue GUARDS;
    public static final ModConfigSpec.IntValue BLOCKS_PER_TICK;
    public static final ModConfigSpec SERVER;

    public static final ModConfigSpec.BooleanValue SHOW_SKY;
    public static final ModConfigSpec.IntValue SKY_WINCHES;
    public static final ModConfigSpec CLIENT;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        YIELD = b.comment("Multiplikator auf den Ertrag angedockter Inseln (1 = normal)").defineInRange("yield", 1.0, 0, 1000);
        SPEED = b.comment("Multiplikator auf das Tempo der Winde (1 = normal)").defineInRange("speed", 1.0, 0.01, 1000);
        ENERGY = b.comment("Multiplikator auf den Stromverbrauch (0 = kostenlos)").defineInRange("energy", 1.0, 0, 100);
        GUARDS = b.comment("Sollen auf größeren Inseln einzelne feindliche Mobs warten?").define("guards", true);
        BLOCKS_PER_TICK = b.comment("So viele Blöcke setzt eine Winde pro Tick, wenn eine Insel ankommt").defineInRange("blocks_per_tick", 1500, 50, 100_000);
        SERVER = b.build();

        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        SHOW_SKY = c.comment("Treibende Inseln am Himmel zeichnen. Ausschalten hilft auf schwachen Rechnern.").define("show_sky", true);
        SKY_WINCHES = c.comment("Nur für so viele Winden in der Nähe werden treibende Inseln gezeichnet").defineInRange("sky_winches", 3, 1, 32);
        CLIENT = c.build();
    }

    private FangConfig() {}
}
