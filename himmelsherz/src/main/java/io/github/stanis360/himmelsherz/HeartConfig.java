package io.github.stanis360.himmelsherz;

import io.github.stanis360.himmelsherz.data.Goal;
import io.github.stanis360.himmelsherz.logic.HeartMath;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class HeartConfig {
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.DoubleValue AMOUNT;
    private static final ModConfigSpec.DoubleValue ENERGY;
    private static final ModConfigSpec.IntValue RITUAL_POWER;
    private static final ModConfigSpec.DoubleValue RITUAL_MINUTES;
    public static final ModConfigSpec.BooleanValue FLICKER;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        AMOUNT = b.comment("Faktor auf alle geforderten Mengen. 0.5 halbiert den Weg zum Himmelsherz.")
                .defineInRange("amount", 1.0, 0.001, 100);
        ENERGY = b.comment("Strom, den das Herz vor dem Ritual aufnimmt, in Billionen FE")
                .defineInRange("energy", 40.0, 0.000001, 1_000_000);
        RITUAL_POWER = b.comment("Strom pro Tick während des Rituals, in FE")
                .defineInRange("ritual_power", 40_000_000, 1, 1_000_000_000);
        RITUAL_MINUTES = b.comment("Dauer des Rituals in Minuten")
                .defineInRange("ritual_minutes", 10.0, 0.05, 600);
        FLICKER = b.comment("Flackernde Himmelssäulen, die man während des Rituals berühren muss")
                .define("flicker", true);
        SPEC = b.build();
    }

    private HeartConfig() {}

    public static long needed(Goal.Need need) {
        return HeartMath.scaled(need.count(), AMOUNT.get());
    }

    public static long energy() {
        return Math.max(1, (long) (ENERGY.get() * 1e12));
    }

    public static long ritualPower() {
        return RITUAL_POWER.get();
    }

    public static int ritualTicks() {
        return Math.max(1, (int) (RITUAL_MINUTES.get() * 1200));
    }
}
