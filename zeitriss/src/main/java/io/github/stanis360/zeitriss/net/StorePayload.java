package io.github.stanis360.zeitriss.net;

import io.github.stanis360.zeitriss.Zeitriss;
import io.github.stanis360.zeitriss.block.RiftStore;
import io.github.stanis360.zeitriss.menu.AnchorMenu;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Lager oder ungesicherte Ernte für ein offenes Menü. */
public record StorePayload(int containerId, boolean haul, List<Row> rows) implements CustomPacketPayload {
    public record Row(ItemStack item, long count, boolean dropped) {
        static final StreamCodec<RegistryFriendlyByteBuf, Row> CODEC = StreamCodec.composite(
                ItemStack.STREAM_CODEC, Row::item, ByteBufCodecs.VAR_LONG, Row::count, ByteBufCodecs.BOOL, Row::dropped, Row::new);
    }

    public static final Type<StorePayload> TYPE = new Type<>(Zeitriss.id("store"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StorePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StorePayload::containerId, ByteBufCodecs.BOOL, StorePayload::haul,
            Row.CODEC.apply(ByteBufCodecs.list()), StorePayload::rows, StorePayload::new);

    public static StorePayload of(int containerId, boolean haul, RiftStore store) {
        return new StorePayload(containerId, haul, store.entries().stream().map(e -> new Row(e.item, e.count(), e.dropped())).toList());
    }

    @Override
    public Type<StorePayload> type() {
        return TYPE;
    }

    public static void handle(StorePayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof AnchorMenu menu && menu.containerId == payload.containerId) {
            menu.setRows(payload.haul, payload.rows);
        }
    }
}
