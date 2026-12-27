package io.github.stanis360.miniplanet.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

/**
 * Ein Erz im Planeten. {@code blocks} listet Kandidaten der Reihe nach, entweder Block-IDs oder Tags mit "#". Der erste
 * vorhandene gewinnt. Fehlt alles, wird das Erz still ausgelassen, damit die Mod auch ohne andere Mods läuft.
 * {@code minTier} 6 heißt: gibt es nur im Sonnensystem.
 */
public record OreEntry(List<String> blocks, double weight, double heat, double pressure, double spread, int minTier) {
    public static final Codec<OreEntry> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.validate(OreEntry::validateId).listOf().fieldOf("blocks").forGetter(OreEntry::blocks),
            Codec.doubleRange(0, 10_000).fieldOf("weight").forGetter(OreEntry::weight),
            Codec.doubleRange(0, 100).fieldOf("heat").forGetter(OreEntry::heat),
            Codec.doubleRange(0, 100).fieldOf("pressure").forGetter(OreEntry::pressure),
            Codec.doubleRange(1, 200).optionalFieldOf("spread", 14.0).forGetter(OreEntry::spread),
            Codec.intRange(1, 6).optionalFieldOf("min_tier", 1).forGetter(OreEntry::minTier)
    ).apply(i, OreEntry::new));

    public static final Codec<List<OreEntry>> FILE_CODEC = CODEC.listOf().fieldOf("ores").codec();

    private static com.mojang.serialization.DataResult<String> validateId(String s) {
        return ResourceLocation.read(s.startsWith("#") ? s.substring(1) : s).map(id -> s);
    }
}
