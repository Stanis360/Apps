package io.github.stanis360.sternweber;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    public static final ModConfigSpec.DoubleValue LIGHT;
    public static final ModConfigSpec.DoubleValue FALL_SPEED;
    public static final ModConfigSpec.DoubleValue ITEMS;
    public static final ModConfigSpec.IntValue MAX_EXTRA_TICKS;
    public static final ModConfigSpec.IntValue MAX_ISLET_RADIUS;
    public static final ModConfigSpec SERVER;

    public static final ModConfigSpec.BooleanValue SHOW_SKY;
    public static final ModConfigSpec.BooleanValue SHOW_CLOTH;
    public static final ModConfigSpec CLIENT;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        LIGHT = b.comment("Multiplikator auf das Sternenlicht (1 = normal)").defineInRange("light", 1.0, 0, 1000);
        FALL_SPEED = b.comment("Wie schnell Sternschnuppen fallen (1 = normal)").defineInRange("fall_speed", 1.0, 0.01, 1000);
        ITEMS = b.comment("Multiplikator auf Kronen und Ringe, also auf alles, was Gegenstände liefert").defineInRange("items", 1.0, 0, 1000);
        MAX_EXTRA_TICKS = b.comment("So viele zusätzliche Ticks pro Tick gibt eine Sanduhr einer Maschine höchstens (0 = aus)")
                .defineInRange("max_extra_ticks", 10, 0, 100);
        MAX_ISLET_RADIUS = b.comment("Größter Radius der Inseln, die ein Drachen erschafft").defineInRange("max_islet_radius", 11, 3, 24);
        SERVER = b.build();

        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        SHOW_SKY = c.comment("Sterne am Himmel zeichnen").define("show_sky", true);
        SHOW_CLOTH = c.comment("Das Stück Nachthimmel hinter den Sternen zeichnen").define("show_cloth", true);
        CLIENT = c.build();
    }

    private Config() {}
}
