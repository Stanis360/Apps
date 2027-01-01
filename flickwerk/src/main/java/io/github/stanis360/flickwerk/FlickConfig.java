package io.github.stanis360.flickwerk;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class FlickConfig {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    private static final List<ModConfigSpec.DoubleValue> RATES = List.of(
            B.comment("Haltbarkeit, die der kleine Talisman jedem Gegenstand pro Sekunde zurückgibt").defineInRange("small_per_second", 0.5, 0, 1000),
            B.comment("dasselbe für den mittleren").defineInRange("medium_per_second", 2.0, 0, 1000),
            B.comment("dasselbe für den großen").defineInRange("large_per_second", 10.0, 0, 1000));
    public static final ModConfigSpec.DoubleValue PER_MATERIAL =
            B.comment("Anteil der vollen Haltbarkeit, den ein Stück Material beim Craften repariert. 0 schaltet es ab")
                    .defineInRange("per_material", 0.34, 0, 1);

    public static final ModConfigSpec SPEC = B.build();

    private FlickConfig() {}

    public static double rate(int tier) {
        return RATES.get(tier - 1).get();
    }
}
