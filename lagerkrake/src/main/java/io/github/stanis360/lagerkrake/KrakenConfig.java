package io.github.stanis360.lagerkrake;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class KrakenConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue SPEED;
    public static final ModConfigSpec.DoubleValue GROWTH;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        SPEED = b.comment("Faktor auf das Tempo beim Basteln").defineInRange("speed", 1.0, 0.01, 1000);
        GROWTH = b.comment("Faktor darauf, wie stark Futter die Krake wachsen lässt").defineInRange("growth", 1.0, 0, 1000);
        SPEC = b.build();
    }

    private KrakenConfig() {}
}
