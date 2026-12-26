package io.github.stanis360.lebendeswerkzeug.offshoot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.lebendeswerkzeug.logic.LifeMath;
import io.github.stanis360.lebendeswerkzeug.logic.Trait;
import io.github.stanis360.lebendeswerkzeug.tool.Life;
import java.util.List;

/** Was ein Ableger vom Werkzeug geerbt hat: die Stufe und wie es mit Beute umgeht. */
public record Gene(int stage, int traits) {
    public static final List<Trait> INHERITED = List.of(Trait.SMELT, Trait.SILK, Trait.FORTUNE, Trait.DOUBLE);
    public static final Codec<Gene> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, LifeMath.STAGES).fieldOf("stage").forGetter(Gene::stage),
            Codec.INT.optionalFieldOf("traits", 0).forGetter(Gene::traits)).apply(i, Gene::new));
    public static final Gene PLAIN = new Gene(2, 0);

    public static Gene of(Life life) {
        int traits = 0;
        for (Trait trait : INHERITED) {
            if (life.uses(trait)) {
                traits |= 1 << trait.ordinal();
            }
        }
        return new Gene(Math.max(2, life.stage()), traits);
    }

    public boolean has(Trait trait) {
        return (traits >> trait.ordinal() & 1) != 0;
    }

    /** Ein gedachtes Werkzeug mit denselben Eigenschaften. */
    Life life() {
        Life.Edit life = Life.NEWBORN.edit();
        life.stage = stage;
        life.food = 1;
        for (Trait trait : INHERITED) {
            if (has(trait)) {
                life.traits[trait.stage() - 1] = trait.ordinal();
            }
        }
        return life.done();
    }
}
