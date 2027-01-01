package io.github.stanis360.atomwerk.machine;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Woran es liegt. Jede Zeile sagt auch, was zu tun ist. */
public enum Status {
    RUNS(0x2FB57A), NO_RING(0xE0524A), OPEN_RING(0xE08A2A), RING_SMALL(0xE08A2A), NO_INPUT(0xE08A2A), NO_POWER(0xE0524A), NOBODY(0x6F8796), FULL(0x6F8796),
    LIMIT(0x6F8796), NO_CHOICE(0xE08A2A), WAITS(0x3C8FC4), NO_WATER(0xE0524A), OFF(0x6F8796);

    public static final Status[] ALL = values();
    public final int color;

    Status(int color) {
        this.color = color;
    }

    public MutableComponent text() {
        return Component.translatable("status.atomwerk." + name().toLowerCase(java.util.Locale.ROOT));
    }
}
