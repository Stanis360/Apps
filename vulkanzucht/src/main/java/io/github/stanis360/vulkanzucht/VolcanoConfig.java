package io.github.stanis360.vulkanzucht;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class VolcanoConfig {
    public static final ModConfigSpec.DoubleValue ENERGY;
    public static final ModConfigSpec.DoubleValue SPEED;
    public static final ModConfigSpec.DoubleValue HUNGER;
    public static final ModConfigSpec.DoubleValue BYPRODUCTS;
    public static final ModConfigSpec.BooleanValue BOMB_DAMAGE;
    public static final ModConfigSpec SERVER;

    public static final ModConfigSpec.DoubleValue VOLUME;
    public static final ModConfigSpec.DoubleValue SHAKE;
    public static final ModConfigSpec.BooleanValue SHOW_VOLCANO;
    public static final ModConfigSpec.BooleanValue SHOW_SMOKE;
    public static final ModConfigSpec CLIENT;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ENERGY = b.comment("Multiplikator auf den Strom (1 = normal)").defineInRange("energy", 1.0, 0, 100);
        SPEED = b.comment("Wie schnell es zum Ausbruch kommt (1 = normal). Der Strom bleibt gleich.").defineInRange("speed", 1.0, 0.05, 100);
        HUNGER = b.comment("Multiplikator auf den Futterverbrauch (0 = kostenlos)").defineInRange("hunger", 1.0, 0, 100);
        BYPRODUCTS = b.comment("Multiplikator auf Glutsplitter, Vulkanglas und Lava").defineInRange("byproducts", 1.0, 0, 100);
        BOMB_DAMAGE = b.comment("Verletzen verirrte Lavabomben Spieler und Monster? Blöcke bleiben immer heil.").define("bomb_damage", true);
        SERVER = b.build();

        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        VOLUME = c.comment("Lautstärke von Grollen und Ausbrüchen (0 = aus)").defineInRange("volume", 0.6, 0, 1);
        SHAKE = c.comment("Wie stark die Kamera bei Ausbrüchen wackelt (0 = gar nicht)").defineInRange("shake", 0.5, 0, 1);
        SHOW_VOLCANO = c.comment("Vulkan zeichnen. Ausschalten hilft auf schwachen Rechnern.").define("show_volcano", true);
        SHOW_SMOKE = c.comment("Rauch und Aschewolke zeichnen").define("show_smoke", true);
        CLIENT = c.build();
    }

    private VolcanoConfig() {}
}
