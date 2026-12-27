package io.github.stanis360.sternweber.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.sternweber.logic.OwnSpell;
import io.github.stanis360.sternweber.logic.Shape;
import io.github.stanis360.sternweber.logic.StarColor;
import java.util.List;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.Nullable;

/**
 * Woran der Stab gebunden ist und was er wirken kann.
 *
 * @param selected erst zählen die Sternbilder, danach die eigenen Zauber
 * @param guide    Nummer des Sternentiers, dem man gerade seine Plätze zeigt, sonst -1
 * @param spells   Kopie der Sternbilder vom Webstuhl für die Anzeige
 */
public record WandData(GlobalPos loom, int selected, double light, List<Spell> spells, OwnSpells own, int guide) {
    /**
     * @param cells Zellen der Sterne auf der Himmelskarte
     * @param links je zwei Nummern aus cells hintereinander
     */
    public record Spell(int shape, int color, int level, List<Integer> cells, List<Integer> links) {
        static final Codec<Spell> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("shape").forGetter(Spell::shape),
                Codec.INT.fieldOf("color").forGetter(Spell::color),
                Codec.INT.fieldOf("level").forGetter(Spell::level),
                Codec.INT.listOf().fieldOf("cells").forGetter(Spell::cells),
                Codec.INT.listOf().fieldOf("links").forGetter(Spell::links)).apply(i, Spell::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Spell> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Spell::shape,
                ByteBufCodecs.VAR_INT, Spell::color,
                ByteBufCodecs.VAR_INT, Spell::level,
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Spell::cells,
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Spell::links,
                Spell::new);

        public Shape shapeType() {
            return Shape.values()[Math.floorMod(shape, Shape.values().length)];
        }

        public StarColor starColor() {
            return StarColor.byIndex(color);
        }
    }

    public static final Codec<WandData> CODEC = RecordCodecBuilder.create(i -> i.group(
            GlobalPos.CODEC.fieldOf("loom").forGetter(WandData::loom),
            Codec.INT.fieldOf("selected").forGetter(WandData::selected),
            Codec.DOUBLE.fieldOf("light").forGetter(WandData::light),
            Spell.CODEC.listOf().fieldOf("spells").forGetter(WandData::spells),
            OwnSpells.CODEC.optionalFieldOf("own", OwnSpells.NONE).forGetter(WandData::own),
            Codec.INT.optionalFieldOf("guide", -1).forGetter(WandData::guide)).apply(i, WandData::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, WandData> STREAM_CODEC = StreamCodec.composite(
            GlobalPos.STREAM_CODEC, WandData::loom,
            ByteBufCodecs.VAR_INT, WandData::selected,
            ByteBufCodecs.DOUBLE, WandData::light,
            Spell.STREAM_CODEC.apply(ByteBufCodecs.list()), WandData::spells,
            OwnSpells.STREAM_CODEC, WandData::own,
            ByteBufCodecs.INT, WandData::guide,
            WandData::new);

    /** Zahl aller Zauber, zwischen denen das Mausrad wechselt. */
    public int size() {
        return spells.size() + own.filled().size();
    }

    /** Das gewählte Sternbild, null bei einem eigenen Zauber. */
    @Nullable
    public Spell current() {
        return selected < spells.size() ? spells.get(selected) : null;
    }

    /** Platz des gewählten eigenen Zaubers, sonst -1. */
    public int currentSlot() {
        int index = selected - spells.size();
        List<Integer> filled = own.filled();
        return index >= 0 && index < filled.size() ? filled.get(index) : -1;
    }

    @Nullable
    public OwnSpell currentOwn() {
        int slot = currentSlot();
        return slot < 0 ? null : own.spells().get(slot);
    }

    WandData select(int index) {
        return new WandData(loom, size() == 0 ? 0 : Math.floorMod(index, size()), light, spells, own, guide);
    }

    /** Wählt den eigenen Zauber auf diesem Platz, falls dort einer liegt. */
    WandData selectSlot(int slot) {
        int index = own.filled().indexOf(slot);
        return index < 0 ? select(selected) : select(spells.size() + index);
    }

    WandData withOwn(OwnSpells newOwn) {
        return new WandData(loom, selected, light, spells, newOwn, guide);
    }

    public WandData withGuide(int beast) {
        return new WandData(loom, selected, light, spells, own, beast);
    }
}
