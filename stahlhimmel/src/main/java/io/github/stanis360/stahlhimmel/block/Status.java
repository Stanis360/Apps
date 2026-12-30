package io.github.stanis360.stahlhimmel.block;

import java.util.Locale;

public enum Status {
    RUNNING, NEED, NEED_ITEM, NEED_FLUID, NEED_HEAD, NO_POWER, WEAK_POWER, FULL, NEED_TIER, NEED_FRAME, NO_HEAT, CHARGING, PAUSED, IDLE;

    public String key() {
        return "status.stahlhimmel." + name().toLowerCase(Locale.ROOT);
    }
}
