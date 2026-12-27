package io.github.stanis360.schleichrohre;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class PipeConfig {
    public static final int LEVELS = 4;
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue FUNNEL_RANGE;
    private static final ModConfigSpec.ConfigValue<List<? extends Integer>> ITEMS;
    private static final ModConfigSpec.ConfigValue<List<? extends Integer>> FLUIDS;
    private static final ModConfigSpec.ConfigValue<List<? extends Integer>> ENERGY;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ITEMS = rates(b, "Gegenstände pro Sekunde für jedes Ende, das herausholt, je Tempostufe", "items_per_second", 16, 128, 640, 5120);
        FLUIDS = rates(b, "Millibucket pro Tick, je Tempostufe", "fluid_per_tick", 200, 1000, 5000, 50_000);
        ENERGY = rates(b, "FE pro Tick, je Tempostufe", "energy_per_tick", 1000, 16_000, 256_000, 4_000_000);
        FUNNEL_RANGE = b.comment("Wie weit der Saugtrichter in jede Richtung reicht, in Blöcken").defineInRange("funnel_range", 4, 1, 16);
        SPEC = b.build();
    }

    private PipeConfig() {}

    private static ModConfigSpec.ConfigValue<List<? extends Integer>> rates(ModConfigSpec.Builder b, String comment, String name, Integer... values) {
        return b.comment(comment).defineList(name, List.of(values), () -> 1, v -> v instanceof Integer i && i > 0);
    }

    private static int at(ModConfigSpec.ConfigValue<List<? extends Integer>> list, int level) {
        List<? extends Integer> values = list.get();
        return values.isEmpty() ? 1 : values.get(Math.min(level, values.size() - 1));
    }

    public static int itemsPerSecond(int level) {
        return at(ITEMS, level);
    }

    public static int fluidPerTick(int level) {
        return at(FLUIDS, level);
    }

    public static int energyPerTick(int level) {
        return at(ENERGY, level);
    }
}
