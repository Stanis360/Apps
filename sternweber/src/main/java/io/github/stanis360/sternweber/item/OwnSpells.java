package io.github.stanis360.sternweber.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.sternweber.logic.OwnSpell;
import io.github.stanis360.sternweber.logic.Shape;
import io.github.stanis360.sternweber.logic.StarColor;
import io.github.stanis360.sternweber.logic.StarMath;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Die eigenen Zauber eines Stabs.
 *
 * @param spells  immer {@link OwnSpell#SLOTS} Plätze, freie sind leer
 * @param storage Kiste, in die violette Sterne einlagern
 * @param level   Stufe, die der Himmel den eigenen Zaubern gibt
 * @param focus   Farbe, die am Himmel überwiegt, oder -1
 */
public record OwnSpells(List<OwnSpell> spells, Optional<GlobalPos> storage, int level, int focus) {
    private static final Codec<Shape> SHAPE = Codec.INT.xmap(i -> Shape.values()[Math.floorMod(i, Shape.values().length)], Shape::ordinal);
    public static final Codec<OwnSpell> SPELL_CODEC = RecordCodecBuilder.create(i -> i.group(
            SHAPE.fieldOf("shape").forGetter(OwnSpell::shape),
            Codec.INT.xmap(StarColor::byIndex, StarColor::ordinal).listOf().fieldOf("colors").forGetter(OwnSpell::colors)).apply(i, OwnSpell::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, OwnSpell> SPELL_STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(i -> Shape.values()[Math.floorMod(i, Shape.values().length)], Shape::ordinal), OwnSpell::shape,
            ByteBufCodecs.VAR_INT.map(StarColor::byIndex, StarColor::ordinal).apply(ByteBufCodecs.list(OwnSpell.MAX_STARS)), OwnSpell::colors,
            OwnSpell::new);

    static final Codec<OwnSpells> CODEC = RecordCodecBuilder.create(i -> i.group(
            SPELL_CODEC.listOf().fieldOf("spells").forGetter(OwnSpells::spells),
            GlobalPos.CODEC.optionalFieldOf("storage").forGetter(OwnSpells::storage),
            Codec.INT.optionalFieldOf("level", 1).forGetter(OwnSpells::level),
            Codec.INT.optionalFieldOf("focus", -1).forGetter(OwnSpells::focus)).apply(i, OwnSpells::new));
    static final StreamCodec<RegistryFriendlyByteBuf, OwnSpells> STREAM_CODEC = StreamCodec.composite(
            SPELL_STREAM_CODEC.apply(ByteBufCodecs.list()), OwnSpells::spells,
            ByteBufCodecs.optional(GlobalPos.STREAM_CODEC), OwnSpells::storage,
            ByteBufCodecs.VAR_INT, OwnSpells::level,
            ByteBufCodecs.INT, OwnSpells::focus,
            OwnSpells::new);

    public static final OwnSpells NONE = new OwnSpells(List.of(), Optional.empty(), 1, -1);

    public OwnSpells {
        List<OwnSpell> all = new ArrayList<>(spells.subList(0, Math.min(spells.size(), OwnSpell.SLOTS)));
        while (all.size() < OwnSpell.SLOTS) {
            all.add(OwnSpell.EMPTY);
        }
        spells = List.copyOf(all);
    }

    /** Stufe dieses Zaubers, mit dem Vorteil der Farbe, die am Himmel überwiegt. */
    public int levelOf(OwnSpell spell) {
        return level + (!spell.isEmpty() && spell.colors().getFirst().ordinal() == focus ? StarMath.FOCUS_BONUS : 0);
    }

    /** Nummern der Plätze, auf denen ein Zauber liegt. */
    public List<Integer> filled() {
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < spells.size(); i++) {
            if (!spells.get(i).isEmpty()) {
                slots.add(i);
            }
        }
        return slots;
    }

    OwnSpells with(int slot, OwnSpell spell) {
        List<OwnSpell> all = new ArrayList<>(spells);
        all.set(slot, spell);
        return new OwnSpells(all, storage, level, focus);
    }

    OwnSpells withStorage(GlobalPos pos) {
        return new OwnSpells(spells, Optional.of(pos), level, focus);
    }

    OwnSpells withSky(int newLevel, int newFocus) {
        return new OwnSpells(spells, storage, newLevel, newFocus);
    }
}
