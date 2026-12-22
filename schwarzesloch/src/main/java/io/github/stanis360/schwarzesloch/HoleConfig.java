package io.github.stanis360.schwarzesloch;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class HoleConfig {
    public static final ModConfigSpec.DoubleValue LOOT;
    public static final ModConfigSpec.DoubleValue ENERGY;
    public static final ModConfigSpec.DoubleValue APPETITE;
    public static final ModConfigSpec.DoubleValue EXPERIENCE;
    public static final ModConfigSpec.BooleanValue TIME_LENS;
    public static final ModConfigSpec.IntValue TIME_LENS_MACHINES;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> TIME_LENS_EXCLUDED;
    public static final ModConfigSpec SERVER;

    public static final ModConfigSpec.BooleanValue SHOW_HOLE;
    public static final ModConfigSpec.BooleanValue SHOW_MOBS;
    public static final ModConfigSpec.DoubleValue VOLUME;
    public static final ModConfigSpec CLIENT;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        LOOT = b.comment("Multiplikator auf die Beute (1 = normal)").defineInRange("loot", 1.0, 0, 1000);
        ENERGY = b.comment("Multiplikator auf den Stromverbrauch (0 = kostenlos)").defineInRange("energy", 1.0, 0, 100);
        APPETITE = b.comment("Multiplikator auf den Masseverbrauch (0 = das Loch schrumpft nie)").defineInRange("appetite", 1.0, 0, 100);
        EXPERIENCE = b.comment("Multiplikator auf die Erfahrung (1 = normal)").defineInRange("experience", 1.0, 0, 100);
        TIME_LENS = b.comment("Darf die Zeitlinse Maschinen beschleunigen?").define("time_lens", true);
        TIME_LENS_MACHINES = b.comment("So viele Maschinen beschleunigt ein Loch höchstens").defineInRange("time_lens_machines", 48, 1, 1000);
        TIME_LENS_EXCLUDED = b.comment("Mods, deren Maschinen nie beschleunigt werden, zum Beispiel weil sie sonst Strom oder Rohstoffe verdoppeln")
                .defineListAllowEmpty("time_lens_excluded", List.of("schwarzesloch", "sturmzucht", "miniplanet", "weltenbaum", "stadtimglas", "sternweber",
                        "ae2", "extendedae", "advanced_ae", "fluxnetworks", "justdirethings", "mekanismgenerators"), () -> "", o -> o instanceof String);
        SERVER = b.build();

        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        SHOW_HOLE = c.comment("Loch und Scheibe zeichnen. Ausschalten hilft auf schwachen Rechnern.").define("show_hole", true);
        SHOW_MOBS = c.comment("Mobs zeichnen, die um das Loch kreisen").define("show_mobs", true);
        VOLUME = c.comment("Lautstärke des Brummens (0 = aus)").defineInRange("volume", 0.4, 0, 1);
        CLIENT = c.build();
    }

    private HoleConfig() {}
}
