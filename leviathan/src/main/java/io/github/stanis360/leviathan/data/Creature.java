package io.github.stanis360.leviathan.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.leviathan.body.Species;
import io.github.stanis360.leviathan.logic.LevMath;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;

/**
 * Ein zahmer Leviathan. {@code lineage} enthält alle Arten, deren Erze er trägt, als Bits.
 * Die drei Erbanlagen gehen von 0 bis 10.
 */
public record Creature(Species species, int lineage, int level, double xp, int rich, int thrift, int growth, int molts) {
    private static final Codec<Species> SPECIES = Codec.STRING.xmap(id -> {
        for (Species species : Species.values()) {
            if (species.id().equals(id)) {
                return species;
            }
        }
        return Species.PEBBLEFIN;
    }, Species::id);

    public static final Codec<Creature> CODEC = RecordCodecBuilder.create(i -> i.group(
            SPECIES.fieldOf("species").forGetter(Creature::species),
            Codec.INT.optionalFieldOf("lineage", 0).forGetter(Creature::lineage),
            Codec.intRange(1, LevMath.MAX_LEVEL).optionalFieldOf("level", 1).forGetter(Creature::level),
            Codec.DOUBLE.optionalFieldOf("xp", 0.0).forGetter(Creature::xp),
            Codec.INT.optionalFieldOf("rich", 0).forGetter(Creature::rich),
            Codec.INT.optionalFieldOf("thrift", 0).forGetter(Creature::thrift),
            Codec.INT.optionalFieldOf("growth", 0).forGetter(Creature::growth),
            Codec.INT.optionalFieldOf("molts", 0).forGetter(Creature::molts)
    ).apply(i, Creature::new));

    public static final StreamCodec<ByteBuf, Creature> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    public Creature {
        lineage |= species.bit();
        rich = Math.clamp(rich, 0, LevMath.MAX_GENE);
        thrift = Math.clamp(thrift, 0, LevMath.MAX_GENE);
        growth = Math.clamp(growth, 0, LevMath.MAX_GENE);
        molts = Math.clamp(molts, 0, LevMath.MAX_MOLTS);
    }

    /** Wildfang mit zufälligen, eher schwachen Anlagen. */
    public static Creature wild(Species species, RandomSource random, boolean trophy) {
        int bonus = trophy ? 2 : 0;
        return new Creature(species, species.bit(), 1, 0, random.nextInt(3) + bonus, random.nextInt(3) + bonus, random.nextInt(3) + bonus, 0);
    }

    public static Creature child(Creature a, Creature b, RandomSource random) {
        int lineage = a.lineage;
        for (Species species : Species.inMask(b.lineage)) {
            if (Integer.bitCount(lineage) < LevMath.MAX_LINEAGE) {
                lineage |= species.bit();
            }
        }
        return new Creature(a.species, lineage, 1, 0, LevMath.inherit(a.rich, b.rich, random.nextDouble()),
                LevMath.inherit(a.thrift, b.thrift, random.nextDouble()), LevMath.inherit(a.growth, b.growth, random.nextDouble()),
                (a.molts + b.molts) / 2);
    }

    /** Füttert das Tier. Überschüssiges verfällt auf der höchsten Stufe. */
    public Creature fed(double food) {
        double gained = xp + food * LevMath.growthFactor(growth);
        int reached = level;
        while (reached < LevMath.MAX_LEVEL && gained >= LevMath.levelCost(reached, molts)) {
            gained -= LevMath.levelCost(reached, molts);
            reached++;
        }
        return new Creature(species, lineage, reached, reached >= LevMath.MAX_LEVEL ? 0 : gained, rich, thrift, growth, molts);
    }

    public Creature molted() {
        return new Creature(species, lineage, 1, 0, rich, thrift, growth, molts + 1);
    }

    public boolean canMolt() {
        return level >= LevMath.MAX_LEVEL && molts < LevMath.MAX_MOLTS;
    }

    public double levelProgress() {
        return level >= LevMath.MAX_LEVEL ? 1 : xp / LevMath.levelCost(level, molts);
    }

    public double size() {
        return LevMath.size(level, growth, molts);
    }

    public boolean hybrid() {
        return Integer.bitCount(lineage) > 1;
    }
}
