package io.github.stanis360.waldriese;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class GiantConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue GROWTH;
    public static final ModConfigSpec.DoubleValue SONG;
    public static final ModConfigSpec.DoubleValue YIELD;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        GROWTH = b.comment("Faktor darauf, wie schnell die Riesen größer werden").defineInRange("growth", 1.0, 0, 1000);
        SONG = b.comment("Faktor darauf, wie stark die Riesen Pflanzen wachsen lassen").defineInRange("song", 1.0, 0, 100);
        YIELD = b.comment("Faktor auf die Ernte").defineInRange("yield", 1.0, 0.01, 1000);
        SPEC = b.build();
    }

    private GiantConfig() {}
}
