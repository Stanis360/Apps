package io.github.stanis360.ameisenstaat;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class AntConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue WORK;
    public static final ModConfigSpec.DoubleValue HUNGER;
    public static final ModConfigSpec.DoubleValue GROWTH;
    public static final ModConfigSpec.DoubleValue DIGGING;
    public static final ModConfigSpec.DoubleValue JELLY;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        WORK = b.comment("Faktor auf das Arbeitstempo aller Kammern").defineInRange("work", 1.0, 0, 1000);
        HUNGER = b.comment("Faktor auf den Futterverbrauch, 0 schaltet Hunger aus").defineInRange("hunger", 1.0, 0, 1000);
        GROWTH = b.comment("Faktor auf das Wachstum des Volks").defineInRange("growth", 1.0, 0, 1000);
        DIGGING = b.comment("Faktor auf das Tempo beim Graben").defineInRange("digging", 1.0, 0.01, 1000);
        JELLY = b.comment("Faktor auf die Menge Königinnengelee").defineInRange("jelly", 1.0, 0, 1000);
        SPEC = b.build();
    }

    private AntConfig() {}
}
