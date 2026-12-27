package io.github.stanis360.spiegelinsel.net;

import io.github.stanis360.spiegelinsel.Spiegelinsel;
import io.github.stanis360.spiegelinsel.block.MirrorStore;
import io.github.stanis360.spiegelinsel.menu.MirrorMenu;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Das ganze Ausgabelager für ein offenes Menü. */
public record StoreListPayload(int containerId, List<Row> rows) implements CustomPacketPayload {
    public record Row(ItemStack item, long count, boolean discarded) {
        static final StreamCodec<RegistryFriendlyByteBuf, Row> CODEC = StreamCodec.composite(
                ItemStack.STREAM_CODEC, Row::item, ByteBufCodecs.VAR_LONG, Row::count, ByteBufCodecs.BOOL, Row::discarded, Row::new);
    }

    public static final Type<StoreListPayload> TYPE = new Type<>(Spiegelinsel.id("store_list"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StoreListPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StoreListPayload::containerId,
            Row.CODEC.apply(ByteBufCodecs.list()), StoreListPayload::rows,
            StoreListPayload::new);

    public static StoreListPayload of(int containerId, MirrorStore store) {
        return new StoreListPayload(containerId, store.entries().stream().map(e -> new Row(e.item, e.count(), e.discarded())).toList());
    }

    @Override
    public Type<StoreListPayload> type() {
        return TYPE;
    }

    public static void handle(StoreListPayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof MirrorMenu menu && menu.containerId == payload.containerId) {
            menu.setStored(payload.rows);
        }
    }
}
