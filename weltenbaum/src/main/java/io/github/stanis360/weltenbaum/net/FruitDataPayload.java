package io.github.stanis360.weltenbaum.net;

import io.github.stanis360.weltenbaum.Weltenbaum;
import io.github.stanis360.weltenbaum.data.FruitLoot;
import io.github.stanis360.weltenbaum.logic.Sort;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Fruchtinhalte für das Sortenbuch im Menü. Die Datenpakete selbst kennt nur der Server. */
public record FruitDataPayload(List<List<Content>> bySort) implements CustomPacketPayload {
    /** {@code average} ist die mittlere Menge pro Frucht. */
    public record Content(Item item, float average) {
        static final StreamCodec<RegistryFriendlyByteBuf, Content> CODEC = StreamCodec.composite(
                ByteBufCodecs.registry(Registries.ITEM), Content::item,
                ByteBufCodecs.FLOAT, Content::average,
                Content::new);
    }

    public static final Type<FruitDataPayload> TYPE = new Type<>(Weltenbaum.id("fruit_data"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FruitDataPayload> CODEC = Content.CODEC
            .apply(ByteBufCodecs.list()).apply(ByteBufCodecs.list()).map(FruitDataPayload::new, FruitDataPayload::bySort);

    private static List<List<Content>> received = List.of();

    @Override
    public Type<FruitDataPayload> type() {
        return TYPE;
    }

    public static FruitDataPayload create() {
        List<List<Content>> all = new ArrayList<>();
        for (Sort sort : Sort.values()) {
            all.add(FruitLoot.INSTANCE.drops(sort).stream()
                    .map(d -> new Content(d.item(), (float) d.average()))
                    .sorted(Comparator.comparingDouble(Content::average).reversed()).toList());
        }
        return new FruitDataPayload(all);
    }

    public static void handle(FruitDataPayload payload, IPayloadContext context) {
        received = payload.bySort();
    }

    public static List<Content> contents(Sort sort) {
        return sort.ordinal() < received.size() ? received.get(sort.ordinal()) : List.of();
    }
}
