package io.github.stanis360.zeitriss.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

/**
 * Etwas, das aus einer Epoche kommt. {@code blocks} nennt Kandidaten der Reihe nach, entweder Ids oder Tags mit "#".
 * Der erste vorhandene gewinnt, er wird abgebaut wie in der Welt. {@code items} liefert stattdessen den Gegenstand
 * selbst. Fehlt alles, fällt der Eintrag still weg. {@code minTier} 6 heißt: erst nach einer Zeitenwende.
 */
public record EpochEntry(List<String> blocks, List<String> items, double weight, double depth, int minTier, boolean filler, int count) {
    private static final Codec<List<String>> IDS = Codec.STRING.validate(EpochEntry::validateId).listOf();

    public static final Codec<EpochEntry> CODEC = RecordCodecBuilder.<EpochEntry>create(i -> i.group(
            IDS.optionalFieldOf("blocks", List.of()).forGetter(EpochEntry::blocks),
            IDS.optionalFieldOf("items", List.of()).forGetter(EpochEntry::items),
            Codec.doubleRange(0, 10_000).fieldOf("weight").forGetter(EpochEntry::weight),
            Codec.doubleRange(0, 1000).optionalFieldOf("depth", 0.0).forGetter(EpochEntry::depth),
            Codec.intRange(1, 6).optionalFieldOf("min_tier", 1).forGetter(EpochEntry::minTier),
            Codec.BOOL.optionalFieldOf("filler", false).forGetter(EpochEntry::filler),
            Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(EpochEntry::count)
    ).apply(i, EpochEntry::new)).validate(e -> e.blocks.isEmpty() == e.items.isEmpty()
            ? DataResult.error(() -> "Genau eines von blocks und items angeben") : DataResult.success(e));

    private static DataResult<String> validateId(String s) {
        return ResourceLocation.read(s.startsWith("#") ? s.substring(1) : s).map(id -> s);
    }
}
