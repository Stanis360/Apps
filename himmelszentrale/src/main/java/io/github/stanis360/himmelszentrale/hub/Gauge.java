package io.github.stanis360.himmelszentrale.hub;

import io.github.stanis360.himmelszentrale.logic.Trend;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;

/**
 * Ein Messwert. Mit {@code max} wird daraus ein Balken, ohne steht nur die Zahl da.
 *
 * @param supply ob das ein Vorrat ist, der leer werden kann. Nur dann wird geschätzt, wie lange er reicht.
 * @param secondsLeft geschätzte Restzeit oder {@link Trend#UNKNOWN}
 */
public record Gauge(String key, long value, long max, int color, Unit unit, boolean supply, int secondsLeft) {
    public enum Unit { NONE, PERCENT, ENERGY, ENERGY_RATE, PER_MINUTE, MILLIBUCKET }

    public static final int MASS = 0xD9A066;
    public static final int WATER = 0x5AB4F0;
    public static final int HEAT = 0xFF8A4C;
    public static final int ENERGY = 0xFFD84D;
    public static final int LIFE = 0x7BE495;
    public static final int MAGIC = 0xB48CFF;

    public static final StreamCodec<FriendlyByteBuf, Gauge> STREAM_CODEC = StreamCodec.of((buf, g) -> {
        buf.writeUtf(g.key);
        buf.writeVarLong(g.value);
        buf.writeVarLong(g.max);
        buf.writeInt(g.color);
        buf.writeEnum(g.unit);
        buf.writeBoolean(g.supply);
        buf.writeInt(g.secondsLeft);
    }, buf -> new Gauge(buf.readUtf(), buf.readVarLong(), buf.readVarLong(), buf.readInt(), buf.readEnum(Unit.class), buf.readBoolean(), buf.readInt()));

    public Component label() {
        return Component.translatable("gauge.himmelszentrale." + key);
    }

    /** 0 bis 1, oder negativ, wenn es kein Balken ist. */
    public float share() {
        return max <= 0 ? -1 : Math.clamp(value / (float) max, 0, 1);
    }

    public Gauge withSecondsLeft(int seconds) {
        return new Gauge(key, value, max, color, unit, supply, seconds);
    }
}
