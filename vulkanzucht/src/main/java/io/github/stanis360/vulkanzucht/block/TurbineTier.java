package io.github.stanis360.vulkanzucht.block;

import java.util.Locale;

/** Größere Turbinen schaffen mehr Strom pro Tick. */
public enum TurbineTier {
    MK1(400), MK2(10_000), MK3(300_000), MK4(10_000_000);

    public final int maxPerTick;

    TurbineTier(int maxPerTick) {
        this.maxPerTick = maxPerTick;
    }

    public String id() {
        return "turbine_" + name().toLowerCase(Locale.ROOT);
    }
}
