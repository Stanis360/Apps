package io.github.stanis360.sternweber.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.sternweber.logic.Shape;
import io.github.stanis360.sternweber.logic.StarColor;
import java.util.List;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Woran der Stab gebunden ist und was er wirken kann. Die Liste ist eine Kopie vom Webstuhl für die Anzeige. */
public record WandData(GlobalPos loom, int selected, double light, List<Spell> spells) {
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
            Spell.CODEC.listOf().fieldOf("spells").forGetter(WandData::spells)).apply(i, WandData::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, WandData> STREAM_CODEC = StreamCodec.composite(
            GlobalPos.STREAM_CODEC, WandData::loom,
            ByteBufCodecs.VAR_INT, WandData::selected,
            ByteBufCodecs.DOUBLE, WandData::light,
            Spell.STREAM_CODEC.apply(ByteBufCodecs.list()), WandData::spells,
            WandData::new);

    public Spell current() {
        return spells.isEmpty() ? null : spells.get(Math.floorMod(selected, spells.size()));
    }

    WandData select(int index) {
        return new WandData(loom, spells.isEmpty() ? 0 : Math.floorMod(index, spells.size()), light, spells);
    }
}
