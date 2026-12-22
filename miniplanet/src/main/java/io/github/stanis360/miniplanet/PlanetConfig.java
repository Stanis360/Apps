package io.github.stanis360.miniplanet;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class PlanetConfig {
    public static final ModConfigSpec.DoubleValue GROWTH_SPEED;
    public static final ModConfigSpec.DoubleValue ORE_CHANCE;
    public static final ModConfigSpec.DoubleValue ENERGY_COST;
    public static final ModConfigSpec.DoubleValue LASER_SPEED;
    public static final ModConfigSpec.IntValue PLANET_HEIGHT;
    public static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        GROWTH_SPEED = b.comment("Wie schnell Planeten wachsen (1 = normal)")
                .defineInRange("growth_speed", 1.0, 0.01, 100);
        ORE_CHANCE = b.comment("Multiplikator auf den Erzanteil (1 = normal)")
                .defineInRange("ore_chance", 1.0, 0, 10);
        ENERGY_COST = b.comment("Multiplikator auf alle Energiekosten (0 = kostenlos)")
                .defineInRange("energy_cost", 1.0, 0, 100);
        LASER_SPEED = b.comment("Multiplikator auf die Geschwindigkeit der Bohrlaser")
                .defineInRange("laser_speed", 1.0, 0.01, 100);
        PLANET_HEIGHT = b.comment("Höhe der Planetenmitte über dem Anker. Nicht ändern, während ein Planet schwebt.")
                .defineInRange("planet_height", 13, 9, 60);
        SPEC = b.build();
    }

    private PlanetConfig() {}
}
