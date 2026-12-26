package io.github.stanis360.lebendeswerkzeug.tool;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.lebendeswerkzeug.Content;
import io.github.stanis360.lebendeswerkzeug.logic.LifeMath;
import io.github.stanis360.lebendeswerkzeug.logic.Talent;
import io.github.stanis360.lebendeswerkzeug.logic.Trait;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.item.ItemStack;

/**
 * Alles, was ein lebendes Werkzeug ausmacht. Unveränderlich, weil es am Gegenstand hängt; geändert wird über {@link Edit}.
 *
 * @param practice Übung je {@link Talent}
 * @param traits   gewählte Fähigkeit je Stufe als Nummer von {@link Trait}, -1 heißt: noch nicht gewählt
 * @param off      ausgeschaltete Talente und Fähigkeiten als Bits
 * @param sap      Übung für den nächsten Ableger
 * @param boost    so viele Blöcke lang gräbt es nach einem besonderen Metall schneller
 */
public record Life(int stage, int food, int growth, List<Integer> practice, List<Integer> traits, int off, int buds, int sap, int boost, boolean snacks,
        Optional<UUID> owner, Optional<GlobalPos> home) {
    private static final Codec<List<Integer>> NUMBERS = Codec.INT.listOf();
    public static final Codec<Life> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, LifeMath.STAGES).fieldOf("stage").forGetter(Life::stage),
            Codec.INT.fieldOf("food").forGetter(Life::food),
            Codec.INT.optionalFieldOf("growth", 0).forGetter(Life::growth),
            NUMBERS.optionalFieldOf("practice", List.of()).forGetter(Life::practice),
            NUMBERS.optionalFieldOf("traits", List.of()).forGetter(Life::traits),
            Codec.INT.optionalFieldOf("off", 0).forGetter(Life::off),
            Codec.INT.optionalFieldOf("buds", 0).forGetter(Life::buds),
            Codec.INT.optionalFieldOf("sap", 0).forGetter(Life::sap),
            Codec.INT.optionalFieldOf("boost", 0).forGetter(Life::boost),
            Codec.BOOL.optionalFieldOf("snacks", false).forGetter(Life::snacks),
            UUIDUtil.CODEC.optionalFieldOf("owner").forGetter(Life::owner),
            GlobalPos.CODEC.optionalFieldOf("home").forGetter(Life::home)).apply(i, Life::new));
    public static final Life NEWBORN = new Life(1, 250, 0, List.of(), List.of(), 0, 0, 0, 0, false, Optional.empty(), Optional.empty());

    public static Life of(ItemStack stack) {
        return stack.getOrDefault(Content.LIFE.get(), NEWBORN);
    }

    public static boolean is(ItemStack stack) {
        return stack.getItem() instanceof LivingToolItem;
    }

    public int practice(Talent talent) {
        return talent.ordinal() < practice.size() ? practice.get(talent.ordinal()) : 0;
    }

    /** Talentstufe 0 bis 3, unabhängig vom Schalter. */
    public int level(Talent talent) {
        return talent.level(practice(talent), stage);
    }

    /** Was das Talent gerade bringt, 0 wenn nicht gelernt oder ausgeschaltet. */
    public int reach(Talent talent) {
        return isOff(talent.ordinal()) ? 0 : talent.reach(level(talent));
    }

    public boolean isOff(int bit) {
        return (off >> bit & 1) != 0;
    }

    /** Nummer der Fähigkeit auf dieser Stufe oder -1. */
    public int chosen(int atStage) {
        return atStage - 1 < traits.size() ? traits.get(atStage - 1) : -1;
    }

    public boolean has(Trait trait) {
        return chosen(trait.stage()) == trait.ordinal();
    }

    public boolean uses(Trait trait) {
        return has(trait) && !isOff(trait.bit());
    }

    /** Stufe, auf der noch gewählt werden darf, oder 0. */
    public int openChoice() {
        for (int s = 1; s <= stage; s++) {
            if (chosen(s) < 0) {
                return s;
            }
        }
        return 0;
    }

    public int maxFood() {
        return LifeMath.maxFood(stage);
    }

    public boolean hungry() {
        return food <= 0;
    }

    public boolean readyToGrow() {
        return stage < LifeMath.STAGES && growth >= LifeMath.growthNeeded(stage);
    }

    public Edit edit() {
        return new Edit(this);
    }

    public static final class Edit {
        public int stage;
        public int food;
        public int growth;
        public final int[] practice = new int[Talent.values().length];
        public final int[] traits = new int[LifeMath.STAGES];
        public int off;
        public int buds;
        public int sap;
        public int boost;
        public boolean snacks;
        public Optional<UUID> owner;
        public Optional<GlobalPos> home;

        private Edit(Life from) {
            stage = from.stage;
            food = from.food;
            growth = from.growth;
            for (Talent talent : Talent.values()) {
                practice[talent.ordinal()] = from.practice(talent);
            }
            for (int i = 0; i < traits.length; i++) {
                traits[i] = from.chosen(i + 1);
            }
            off = from.off;
            buds = from.buds;
            sap = from.sap;
            boost = from.boost;
            snacks = from.snacks;
            owner = from.owner;
            home = from.home;
        }

        private static List<Integer> list(int[] values) {
            List<Integer> out = new ArrayList<>(values.length);
            for (int value : values) {
                out.add(value);
            }
            return List.copyOf(out);
        }

        public Life done() {
            return new Life(stage, food, growth, list(practice), list(traits), off, buds, sap, boost, snacks, owner, home);
        }

        public void save(ItemStack stack) {
            stack.set(Content.LIFE.get(), done());
        }
    }
}
