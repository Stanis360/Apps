package io.github.stanis360.stahlhimmel;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();
    public static final ModConfigSpec.DoubleValue POWER = B.comment("Faktor für den Strom aus allen Generatoren").defineInRange("strom", 1.0, 0.01, 100);
    public static final ModConfigSpec.DoubleValue USAGE = B.comment("Faktor für den Stromverbrauch aller Maschinen").defineInRange("verbrauch", 1.0, 0.01, 100);
    public static final ModConfigSpec.DoubleValue SPEED = B.comment("Faktor für das Tempo von Bohrturm, Schrottplatz und Solebecken").defineInRange("rohstoff_tempo", 1.0, 0.01, 100);
    public static final ModConfigSpec.LongValue START_ENERGY = B.comment("Strom in FE, den die Weltmaschine zum Anlaufen braucht").defineInRange("weltmaschine_fe", 20_000_000_000L, 1, Long.MAX_VALUE / 4);
    private static final ModConfigSpec.ConfigValue<List<? extends Integer>> ITEMS = rates("Itemkabel: Items pro Sekunde je Stufe", "kabel_items_pro_sekunde", 4, 16, 64, 256, 1024);
    private static final ModConfigSpec.ConfigValue<List<? extends Integer>> FLUIDS = rates("Flüssigkeitskabel: Millibucket pro Tick je Stufe", "kabel_mb_pro_tick", 50, 200, 800, 3200, 12_800);
    private static final ModConfigSpec.ConfigValue<List<? extends Integer>> ENERGY = rates("Stromkabel: FE pro Tick je Stufe", "kabel_fe_pro_tick", 256, 1536, 8192, 49_152, 1_000_000);
    public static final ModConfigSpec SPEC = B.build();

    private static final ModConfigSpec.Builder C = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue SOUNDS = C.comment("Eigene Geräusche der Maschinen").define("geraeusche", true);
    public static final ModConfigSpec.IntValue HUM = C.comment("Lautstärke laufender Maschinen in Prozent, 0 schaltet sie stumm").defineInRange("brummen", 40, 0, 100);
    public static final ModConfigSpec CLIENT_SPEC = C.build();

    private Config() {}

    private static ModConfigSpec.ConfigValue<List<? extends Integer>> rates(String comment, String name, Integer... values) {
        return B.comment(comment).defineList(name, List.of(values), () -> 1, v -> v instanceof Integer i && i > 0);
    }

    /** Vor dem Laden der Welt gelten die Standardwerte. */
    public static double get(ModConfigSpec.DoubleValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static long startEnergy() {
        return SPEC.isLoaded() ? START_ENERGY.get() : START_ENERGY.getDefault();
    }

    private static int at(ModConfigSpec.ConfigValue<List<? extends Integer>> list, int tier) {
        List<? extends Integer> values = SPEC.isLoaded() ? list.get() : list.getDefault();
        return values.isEmpty() ? 1 : values.get(Math.clamp(tier - 1, 0, values.size() - 1));
    }

    public static int itemsPerSecond(int tier) {
        return at(ITEMS, tier);
    }

    public static int fluidPerTick(int tier) {
        return at(FLUIDS, tier);
    }

    public static int energyPerTick(int tier) {
        return at(ENERGY, tier);
    }
}
