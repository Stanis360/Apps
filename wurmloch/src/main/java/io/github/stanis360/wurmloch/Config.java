package io.github.stanis360.wurmloch;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Drei Stellschrauben für das ganze Pack. */
public final class Config {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();
    public static final ModConfigSpec.DoubleValue POWER = B.comment("Faktor für den Strom aus allen Stromlöchern")
            .defineInRange("strom", 1.0, 0.01, 100);
    public static final ModConfigSpec.DoubleValue USAGE = B.comment("Faktor für den Stromverbrauch aller Maschinen")
            .defineInRange("verbrauch", 1.0, 0.0, 100);
    public static final ModConfigSpec.DoubleValue YIELD = B.comment("Faktor für die Menge aus Bagger, Endlosfall, Garten- und Beuteloch")
            .defineInRange("ertrag", 1.0, 0.01, 100);
    public static final ModConfigSpec.LongValue ETERNAL_ENERGY = B.comment("Strom in FE, den das Ewige Wurmloch zum Öffnen braucht")
            .defineInRange("ewiges_wurmloch_fe", 2_000_000_000_000L, 1, Long.MAX_VALUE / 4);
    public static final ModConfigSpec SPEC = B.build();

    private Config() {}

    /** Vor dem Laden der Welt gelten die Standardwerte. */
    public static double get(ModConfigSpec.DoubleValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static long eternalEnergy() {
        return SPEC.isLoaded() ? ETERNAL_ENERGY.get() : ETERNAL_ENERGY.getDefault();
    }
}
