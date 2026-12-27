package io.github.stanis360.miniplanet;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class PlanetConfig {
    public static final ModConfigSpec.DoubleValue GROWTH_SPEED;
    public static final ModConfigSpec.DoubleValue ORE_CHANCE;
    public static final ModConfigSpec.DoubleValue ENERGY_COST;
    public static final ModConfigSpec.DoubleValue LASER_SPEED;
    public static final ModConfigSpec.IntValue PLANET_HEIGHT;
    public static final ModConfigSpec.DoubleValue NOVA_LOOT;
    public static final ModConfigSpec.IntValue NOVA_REST;
    public static final ModConfigSpec.DoubleValue MOON_SPEED;
    public static final ModConfigSpec.DoubleValue SHELL_POWER;
    public static final ModConfigSpec.DoubleValue STAR_SPEED;
    public static final ModConfigSpec.BooleanValue CAPSULE_NEEDS_NOVA;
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
        NOVA_LOOT = b.comment("Multiplikator auf die Beute einer Supernova")
                .defineInRange("nova_loot", 1.0, 0, 100);
        NOVA_REST = b.comment("So viele Minuten kühlt der Kern nach einer Supernova ab, bevor die nächste zündet (0 = keine Pause)")
                .defineInRange("nova_rest_minutes", 20, 0, 1440);
        MOON_SPEED = b.comment("Multiplikator auf die Ausbeute von Monden und Ring")
                .defineInRange("moon_speed", 1.0, 0, 100);
        SHELL_POWER = b.comment("Multiplikator auf den Strom der Planetenschale")
                .defineInRange("shell_power", 1.0, 0, 1000);
        STAR_SPEED = b.comment("Multiplikator auf die Ausbeute des Sonnensystems")
                .defineInRange("star_speed", 1.0, 0, 100);
        CAPSULE_NEEDS_NOVA = b.comment("true: Nur Planeten der Kernstufe 5 mit mindestens einer Supernova passen in die Planetenkapsel.",
                        "false: Jeder ausgewachsene Planet passt hinein, kleine Planeten liefern im Sonnensystem entsprechend weniger.")
                .define("capsule_needs_nova", true);
        SPEC = b.build();
    }

    private PlanetConfig() {}
}
