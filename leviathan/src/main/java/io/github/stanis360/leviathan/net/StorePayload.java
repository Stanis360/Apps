package io.github.stanis360.leviathan.net;

import io.github.stanis360.leviathan.Leviathan;
import io.github.stanis360.leviathan.block.Store;
import io.github.stanis360.leviathan.menu.MachineMenu;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Das ganze Lager für ein offenes Menü. */
public record StorePayload(int containerId, List<Row> rows) implements CustomPacketPayload {
    public record Row(ItemStack item, long count, boolean discarded) {
        static final StreamCodec<RegistryFriendlyByteBuf, Row> CODEC = StreamCodec.composite(
                ItemStack.STREAM_CODEC, Row::item, ByteBufCodecs.VAR_LONG, Row::count, ByteBufCodecs.BOOL, Row::discarded, Row::new);
    }

    public static final Type<StorePayload> TYPE = new Type<>(Leviathan.id("store"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StorePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StorePayload::containerId, Row.CODEC.apply(ByteBufCodecs.list()), StorePayload::rows, StorePayload::new);

    public static StorePayload of(int containerId, Store store) {
        return new StorePayload(containerId, store.entries().stream().map(e -> new Row(e.item, e.count(), e.discarded())).toList());
    }

    @Override
    public Type<StorePayload> type() {
        return TYPE;
    }

    public static void handle(StorePayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof MachineMenu<?> menu && menu.containerId == payload.containerId) {
            menu.setRows(payload.rows);
        }
    }
}
