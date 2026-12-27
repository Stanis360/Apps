package io.github.stanis360.himmelsfluegel;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class WingConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue GROWTH;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        GROWTH = b.comment("Faktor auf jeden geflogenen Meter, 2 lässt die Flügel doppelt so schnell wachsen").defineInRange("growth", 1.0, 0, 1000);
        SPEC = b.build();
    }

    private WingConfig() {}
}
