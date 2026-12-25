package io.github.stanis360.ameisenstaat.logic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;

/** Art und Eigenschaften einer Königin. Bei reinrassigen Königinnen sind beide Arten gleich. */
public record Queen(Species species, Species second, int speed, int fertility, int thrift, int strength, int generation) {
    private static final Codec<Integer> GENE = Codec.intRange(1, AntMath.MAX_GENE);
    public static final Codec<Queen> CODEC = RecordCodecBuilder.create(i -> i.group(
            Species.CODEC.fieldOf("species").forGetter(Queen::species),
            Species.CODEC.fieldOf("second").forGetter(Queen::second),
            GENE.fieldOf("speed").forGetter(Queen::speed),
            GENE.fieldOf("fertility").forGetter(Queen::fertility),
            GENE.fieldOf("thrift").forGetter(Queen::thrift),
            GENE.fieldOf("strength").forGetter(Queen::strength),
            Codec.INT.optionalFieldOf("generation", 1).forGetter(Queen::generation)).apply(i, Queen::new));
    public static final StreamCodec<ByteBuf, Queen> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);
    public static final Queen DEFAULT = new Queen(Species.MEADOW, Species.MEADOW, 2, 2, 2, 2, 1);
    public static final String[] GENES = {"speed", "fertility", "thrift", "strength"};

    public static Queen wild(Species species, RandomSource random) {
        return new Queen(species, species, wildGene(random), wildGene(random), wildGene(random), wildGene(random), 1);
    }

    private static int wildGene(RandomSource random) {
        return 1 + random.nextInt(4);
    }

    public Queen daughter(Queen father, RandomSource random) {
        Species first = random.nextBoolean() ? species : father.species;
        Species other = random.nextBoolean() ? father.second : second;
        if (other == first) {
            // Die Gabe des anderen Elternteils soll nicht verloren gehen, wenn es eine gibt.
            for (Species candidate : new Species[] {species, father.species, second, father.second}) {
                if (candidate != first) {
                    other = candidate;
                    break;
                }
            }
        }
        return new Queen(first, other, gene(speed, father.speed, random), gene(fertility, father.fertility, random),
                gene(thrift, father.thrift, random), gene(strength, father.strength, random), Math.max(generation, father.generation) + 1);
    }

    private static int gene(int mother, int father, RandomSource random) {
        return AntMath.inherit(mother, father, random.nextDouble(), random.nextDouble());
    }

    public int gene(int index) {
        return switch (index) {
            case 0 -> speed;
            case 1 -> fertility;
            case 2 -> thrift;
            default -> strength;
        };
    }

    public int sum() {
        return speed + fertility + thrift + strength;
    }

    /** Alle Eigenschaften voll ausgezüchtet. */
    public boolean empress() {
        return sum() == 4 * AntMath.MAX_GENE;
    }

    /** Wie viel schneller die Arbeit in dieser Kammer durch Art, Fleiß und Rang geht. */
    public double power(Chamber chamber) {
        double gift = species.likes(chamber) ? 1.5 : second.likes(chamber) ? 1.25 : 1;
        return AntMath.tempo(speed) * gift * (empress() ? 1.25 : 1);
    }
}
