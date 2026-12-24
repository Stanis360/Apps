package io.github.stanis360.luftschloss.net;

import io.github.stanis360.luftschloss.Luftschloss;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Antwort auf die Frage nach dem Material. */
public record StockPayload(List<Item> items, List<Integer> counts, boolean linked, boolean free) implements CustomPacketPayload {
    public static final Type<StockPayload> TYPE = new Type<>(Luftschloss.id("stock"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StockPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.registry(Registries.ITEM).apply(ByteBufCodecs.list(256)), StockPayload::items,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(256)), StockPayload::counts,
            ByteBufCodecs.BOOL, StockPayload::linked, ByteBufCodecs.BOOL, StockPayload::free, StockPayload::new);

    /** Wird vom Client gesetzt. */
    public static Consumer<StockPayload> receiver = payload -> {};

    @Override
    public Type<StockPayload> type() {
        return TYPE;
    }

    public static void handle(StockPayload payload, IPayloadContext context) {
        receiver.accept(payload);
    }
}
