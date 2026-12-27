package io.github.stanis360.miniplanet.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Größe eines Mondes und wie viel Masse er schon für die nächste Stufe gesammelt hat. */
public record MoonData(int level, int fed) {
    public static final MoonData NEW = new MoonData(1, 0);
    public static final Codec<MoonData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 5).fieldOf("level").forGetter(MoonData::level),
            Codec.INT.optionalFieldOf("fed", 0).forGetter(MoonData::fed)
    ).apply(i, MoonData::new));
    public static final StreamCodec<ByteBuf, MoonData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MoonData::level, ByteBufCodecs.VAR_INT, MoonData::fed, MoonData::new);
}
