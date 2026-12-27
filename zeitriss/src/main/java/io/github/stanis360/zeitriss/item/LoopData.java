package io.github.stanis360.zeitriss.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.zeitriss.logic.RiftMath;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/**
 * Eine aufgezeichnete Ernte: was in jeder Sekunde herauskam. Mehrere Lagen sind mehrere Ernten übereinander, ihre
 * Mengen sind schon zusammengezählt.
 */
public record LoopData(ResourceLocation epoch, int color, int layers, double depth, List<Entry> entries) {
    public static final int MAX_ENTRIES = 96;

    public record Entry(Item item, double perSecond) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(Entry::item),
                Codec.DOUBLE.fieldOf("per_second").forGetter(Entry::perSecond)).apply(i, Entry::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.registry(Registries.ITEM), Entry::item, ByteBufCodecs.DOUBLE, Entry::perSecond, Entry::new);
    }

    public static final Codec<LoopData> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("epoch").forGetter(LoopData::epoch),
            Codec.INT.fieldOf("color").forGetter(LoopData::color),
            Codec.intRange(1, 1024).fieldOf("layers").forGetter(LoopData::layers),
            Codec.DOUBLE.fieldOf("depth").forGetter(LoopData::depth),
            Entry.CODEC.listOf().fieldOf("entries").forGetter(LoopData::entries)).apply(i, LoopData::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, LoopData> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, LoopData::epoch, ByteBufCodecs.INT, LoopData::color, ByteBufCodecs.VAR_INT, LoopData::layers,
            ByteBufCodecs.DOUBLE, LoopData::depth, Entry.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_ENTRIES)), LoopData::entries, LoopData::new);

    /** Alle Gegenstände pro Sekunde in voller Geschwindigkeit, über alle Lagen. */
    public double rate() {
        double sum = 0;
        for (Entry entry : entries) {
            sum += entry.perSecond;
        }
        return sum;
    }

    public double ratePerLayer() {
        return rate() / layers;
    }

    public boolean canStack(LoopData other) {
        return epoch.equals(other.epoch) && layers + other.layers <= RiftMath.MAX_LAYERS;
    }

    public LoopData stack(LoopData other) {
        return combine(1, other, layers + other.layers);
    }

    /** Ersetzt eine durchschnittliche Lage durch die neue Ernte. */
    public LoopData replaceLayer(LoopData fresh) {
        return combine(1 - 1.0 / layers, fresh, layers);
    }

    private LoopData combine(double keep, LoopData other, int newLayers) {
        Map<Item, Double> sum = new LinkedHashMap<>();
        entries.forEach(e -> sum.merge(e.item, e.perSecond * keep, Double::sum));
        other.entries.forEach(e -> sum.merge(e.item, e.perSecond, Double::sum));
        return new LoopData(epoch, color, newLayers, Math.max(depth, other.depth), sorted(sum));
    }

    /** Größte Mengen zuerst, zu Seltenes fällt am Ende weg. */
    public static List<Entry> sorted(Map<Item, Double> rates) {
        List<Entry> list = new ArrayList<>();
        rates.forEach((item, rate) -> {
            if (rate > 1e-9) {
                list.add(new Entry(item, rate));
            }
        });
        list.sort(Comparator.comparingDouble(Entry::perSecond).reversed());
        return List.copyOf(list.subList(0, Math.min(MAX_ENTRIES, list.size())));
    }
}
