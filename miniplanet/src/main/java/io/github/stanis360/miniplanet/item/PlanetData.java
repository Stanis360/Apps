package io.github.stanis360.miniplanet.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.miniplanet.logic.PlanetMath;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Ein eingefangener Planet in seiner Kapsel. */
public record PlanetData(int heat, int pressure, int richness, int nova, int tier, boolean mixed) {
    public static final Codec<PlanetData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(0, 100).fieldOf("heat").forGetter(PlanetData::heat),
            Codec.intRange(0, 100).fieldOf("pressure").forGetter(PlanetData::pressure),
            Codec.intRange(0, 100).optionalFieldOf("richness", 0).forGetter(PlanetData::richness),
            Codec.intRange(0, 100).optionalFieldOf("nova", 0).forGetter(PlanetData::nova),
            Codec.intRange(1, PlanetMath.MAX_TIER).optionalFieldOf("tier", PlanetMath.MAX_TIER).forGetter(PlanetData::tier),
            Codec.BOOL.optionalFieldOf("mixed", false).forGetter(PlanetData::mixed)
    ).apply(i, PlanetData::new));
    public static final StreamCodec<ByteBuf, PlanetData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PlanetData::heat, ByteBufCodecs.VAR_INT, PlanetData::pressure,
            ByteBufCodecs.VAR_INT, PlanetData::richness, ByteBufCodecs.VAR_INT, PlanetData::nova,
            ByteBufCodecs.VAR_INT, PlanetData::tier, ByteBufCodecs.BOOL, PlanetData::mixed, PlanetData::new);

    public PlanetData(int heat, int pressure, int richness, int nova, int tier) {
        this(heat, pressure, richness, nova, tier, false);
    }
}
