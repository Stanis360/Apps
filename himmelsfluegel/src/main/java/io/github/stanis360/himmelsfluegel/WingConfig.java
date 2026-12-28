package io.github.stanis360.himmelsfluegel;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class WingConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue GROWTH;

    public static final ModConfigSpec CLIENT_SPEC;
    public static final ModConfigSpec.BooleanValue DOUBLE_TAP;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        GROWTH = b.comment("Faktor auf jeden geflogenen Meter, 2 lässt die Flügel doppelt so schnell wachsen").defineInRange("growth", 1.0, 0, 1000);
        SPEC = b.build();
        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        DOUBLE_TAP = c.comment("Doppeltipp auf eine Bewegungstaste löst im Flug einen Dash aus. Die eigene Taste geht immer").define("doubleTap", true);
        CLIENT_SPEC = c.build();
    }

    private WingConfig() {}
}
