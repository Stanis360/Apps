package io.github.stanis360.schwarzesloch.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.schwarzesloch.logic.HoleMath;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

/** Welcher Mob im Schatten steckt und wie oft ihn das Loch schon zerrissen hat. Die Art bleibt als Name gespeichert, falls ihre Mod mal fehlt. */
public record ShadowData(ResourceLocation mob, long kills) {
    public static final Codec<ShadowData> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("mob").forGetter(ShadowData::mob),
            Codec.LONG.optionalFieldOf("kills", 0L).forGetter(ShadowData::kills)).apply(i, ShadowData::new));
    public static final StreamCodec<ByteBuf, ShadowData> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, ShadowData::mob, ByteBufCodecs.VAR_LONG, ShadowData::kills, ShadowData::new);

    public Optional<EntityType<?>> type() {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(mob);
    }

    public int level() {
        return HoleMath.level(kills);
    }

    /** Fortschritt zur nächsten Stufe von 0 bis 1. */
    public float progress() {
        int level = level();
        if (level >= HoleMath.MAX_LEVEL) {
            return 1;
        }
        long from = HoleMath.killsForLevel(level);
        return (float) (kills - from) / (HoleMath.killsForLevel(level + 1) - from);
    }
}
