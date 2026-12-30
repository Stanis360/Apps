package io.github.stanis360.stadtimglas;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class CityConfig {
    public static final ModConfigSpec.DoubleValue WORK_SPEED;
    public static final ModConfigSpec.DoubleValue GROWTH_SPEED;
    public static final ModConfigSpec.DoubleValue HUNGER;
    public static final ModConfigSpec.DoubleValue ENERGY_USE;
    public static final ModConfigSpec.IntValue WISH_MINUTES;
    public static final ModConfigSpec.IntValue TRADE_RANGE;
    public static final ModConfigSpec SERVER;

    public static final ModConfigSpec.BooleanValue SHOW_LIFE;
    public static final ModConfigSpec.IntValue DETAIL_DISTANCE;
    public static final ModConfigSpec CLIENT;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        WORK_SPEED = b.comment("Arbeitstempo der Einwohner (1 = normal)").defineInRange("work_speed", 1.0, 0.01, 1000);
        GROWTH_SPEED = b.comment("Wie schnell Einwohner zuziehen (1 = normal)").defineInRange("growth_speed", 1.0, 0.01, 1000);
        HUNGER = b.comment("Wie viel die Einwohner essen (0 = nichts)").defineInRange("hunger", 1.0, 0, 100);
        ENERGY_USE = b.comment("Stromverbrauch der Kraftwerke (0 = kostenlos)").defineInRange("energy_use", 1.0, 0, 100);
        WISH_MINUTES = b.comment("Minuten bis zum nächsten Wunsch").defineInRange("wish_minutes", 5, 1, 1000);
        TRADE_RANGE = b.comment("So viele Blöcke weit handeln Städte miteinander").defineInRange("trade_range", 64, 0, 256);
        SERVER = b.build();

        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        SHOW_LIFE = c.comment("Einwohner, Karren, Rauch und Bahn zeichnen. Ausschalten hilft auf schwachen Rechnern.").define("show_life", true);
        DETAIL_DISTANCE = c.comment("Bis zu dieser Entfernung werden Kleinigkeiten gezeichnet").defineInRange("detail_distance", 40, 8, 128);
        CLIENT = c.build();
    }

    private CityConfig() {}
}
