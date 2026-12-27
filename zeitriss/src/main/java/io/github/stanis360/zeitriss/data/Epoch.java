package io.github.stanis360.zeitriss.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

/** Eine Epoche. {@code order} legt die Reihenfolge fest, jede öffnet sich erst mit dem Relikt der vorigen. */
public record Epoch(int order, int minTier, double danger, int color, Optional<ResourceLocation> relic, List<ResourceLocation> echoes,
                    List<EpochEntry> entries) {
    public static final Codec<Epoch> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("order").forGetter(Epoch::order),
            Codec.intRange(1, 5).fieldOf("min_tier").forGetter(Epoch::minTier),
            Codec.doubleRange(0, 1000).fieldOf("danger").forGetter(Epoch::danger),
            Codec.STRING.xmap(s -> Integer.parseInt(s.replace("#", ""), 16), c -> String.format("#%06x", c)).fieldOf("color").forGetter(Epoch::color),
            ResourceLocation.CODEC.optionalFieldOf("relic").forGetter(Epoch::relic),
            ResourceLocation.CODEC.listOf().optionalFieldOf("echoes", List.of()).forGetter(Epoch::echoes),
            EpochEntry.CODEC.listOf().fieldOf("entries").forGetter(Epoch::entries)
    ).apply(i, Epoch::new));
}
