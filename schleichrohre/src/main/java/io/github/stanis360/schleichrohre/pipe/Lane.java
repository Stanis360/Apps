package io.github.stanis360.schleichrohre.pipe;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * Farbe einer Leitung. Jede Farbe hat ihre eigene Spur im Block, darum passen fünf nebeneinander.
 * Der Abstand gilt auf allen drei Achsen, so treffen sich Rohre auch um Ecken herum.
 */
public enum Lane implements StringRepresentable {
    ORANGE("orange", 8, 0xE8923A), BLUE("blue", 5, 0x3AB4E0), YELLOW("yellow", 11, 0xE6D03C), GREEN("green", 2, 0x6CC24A), RED("red", 14, 0xE0483E);

    public static final Lane[] ALL = values();
    public static final Codec<Lane> CODEC = StringRepresentable.fromEnum(Lane::values);
    public static final StreamCodec<ByteBuf, Lane> STREAM_CODEC = ByteBufCodecs.idMapper(i -> ALL[Math.clamp(i, 0, ALL.length - 1)], Lane::ordinal);

    public final String id;
    public final float offset;
    public final int color;

    Lane(String id, float offset, int color) {
        this.id = id;
        this.offset = offset;
        this.color = color;
    }

    public Lane next() {
        return ALL[(ordinal() + 1) % ALL.length];
    }

    @Override
    public String getSerializedName() {
        return id;
    }
}
