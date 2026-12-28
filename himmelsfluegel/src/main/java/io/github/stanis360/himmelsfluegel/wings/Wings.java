package io.github.stanis360.himmelsfluegel.wings;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.himmelsfluegel.Content;
import io.github.stanis360.himmelsfluegel.logic.Look;
import io.github.stanis360.himmelsfluegel.logic.Trick;
import io.github.stanis360.himmelsfluegel.logic.WingMath;
import java.util.Optional;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Ein Paar Flügel, am Gegenstand oder auf dem Rücken eines Spielers.
 *
 * @param stage  1 bis 5, 0 heißt: keine Flügel
 * @param metres geflogen seit der letzten Stufe
 * @param off    ausgeschaltete Tricks als Bits
 * @param tried  schon getragene Arten als Bits
 * @param hidden unsichtbar, solange man am Boden steht
 * @param home   Ziel des Heimflugs, sonst gilt der Einstiegspunkt
 */
public record Wings(int stage, double metres, int look, int off, int tried, boolean hidden, Optional<GlobalPos> home) {
    public static final Codec<Wings> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(0, WingMath.STAGES).fieldOf("stage").forGetter(Wings::stage),
            Codec.DOUBLE.optionalFieldOf("metres", 0.0).forGetter(Wings::metres),
            Codec.INT.optionalFieldOf("look", 0).forGetter(Wings::look),
            Codec.INT.optionalFieldOf("off", 0).forGetter(Wings::off),
            Codec.INT.optionalFieldOf("tried", 0).forGetter(Wings::tried),
            Codec.BOOL.optionalFieldOf("hidden", false).forGetter(Wings::hidden),
            GlobalPos.CODEC.optionalFieldOf("home").forGetter(Wings::home)).apply(i, Wings::new));
    public static final Wings NONE = new Wings(0, 0, 0, 0, 0, false, Optional.empty());
    public static final Wings FLUFF = new Wings(1, 0, Look.FIRST.ordinal(), 0, 0, false, Optional.empty());

    public static Wings of(Player player) {
        return player.getData(Content.WORN);
    }

    public static Wings of(ItemStack stack) {
        return stack.getOrDefault(Content.WINGS.get(), FLUFF);
    }

    public static void set(Player player, Wings wings) {
        player.setData(Content.WORN, wings);
    }

    public boolean worn() {
        return stage > 0;
    }

    public Look style() {
        return Look.of(look);
    }

    public boolean knows(Trick trick) {
        return stage >= trick.stage();
    }

    public boolean uses(Trick trick) {
        return knows(trick) && (off & trick.bit()) == 0;
    }

    public boolean readyToGrow() {
        return worn() && stage < WingMath.STAGES && metres >= WingMath.metresNeeded(stage);
    }

    public Wings withStage(int next) {
        return new Wings(next, 0, look, off, tried, hidden, home);
    }

    public Wings withMetres(double next) {
        return new Wings(stage, stage >= WingMath.STAGES ? next : Math.min(next, WingMath.metresNeeded(stage)), look, off, tried, hidden, home);
    }

    public Wings withLook(int next) {
        return new Wings(stage, metres, Look.of(next).ordinal(), off, tried | 1 << Look.of(next).ordinal(), hidden, home);
    }

    public Wings toggled(Trick trick) {
        return new Wings(stage, metres, look, off ^ trick.bit(), tried, hidden, home);
    }

    public Wings withHidden(boolean next) {
        return new Wings(stage, metres, look, off, tried, next, home);
    }

    public Wings withHome(Optional<GlobalPos> next) {
        return new Wings(stage, metres, look, off, tried, hidden, next);
    }

    public ItemStack toStack() {
        ItemStack stack = Content.ITEM.toStack();
        stack.set(Content.WINGS.get(), this);
        return stack;
    }
}
