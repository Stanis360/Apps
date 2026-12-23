package io.github.stanis360.albtraumfaenger.logic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Woraus ein Albtraum besteht. Die erste Angst gibt ihm den Körper. */
public record Nightmare(List<Fear> fears, int depth) {
    public static final Codec<Nightmare> CODEC = RecordCodecBuilder.create(i -> i.group(
            Fear.CODEC.listOf(1, DreamMath.MAX_FEARS).fieldOf("fears").forGetter(Nightmare::fears),
            Codec.intRange(1, 1000).fieldOf("depth").forGetter(Nightmare::depth)).apply(i, Nightmare::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Nightmare> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(Fear::unpack, Fear::pack), Nightmare::fears,
            ByteBufCodecs.VAR_INT, Nightmare::depth,
            Nightmare::new);

    public Nightmare {
        fears = List.copyOf(fears);
    }

    public Fear main() {
        return fears.getFirst();
    }

    public boolean has(Fear fear) {
        return fears.contains(fear);
    }

    public MutableComponent title() {
        return Component.translatable("nightmare.albtraumfaenger." + main().key());
    }
}
