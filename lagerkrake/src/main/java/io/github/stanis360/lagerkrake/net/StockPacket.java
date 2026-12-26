package io.github.stanis360.lagerkrake.net;

import io.github.stanis360.lagerkrake.Lagerkrake;
import io.github.stanis360.lagerkrake.menu.KrakenMenu;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Was sich im Lager geändert hat. Anzahl 0 heißt, die Sorte ist weg. */
public record StockPacket(int containerId, boolean fresh, List<Entry> entries) implements CustomPacketPayload {
    public record Entry(ItemStack stack, long count) {
        static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC = StreamCodec.composite(
                ItemStack.STREAM_CODEC, Entry::stack, ByteBufCodecs.VAR_LONG, Entry::count, Entry::new);
    }

    public static final Type<StockPacket> TYPE = new Type<>(Lagerkrake.id("stock"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StockPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StockPacket::containerId,
            ByteBufCodecs.BOOL, StockPacket::fresh,
            Entry.CODEC.apply(ByteBufCodecs.list()), StockPacket::entries,
            StockPacket::new);

    @Override
    public Type<StockPacket> type() {
        return TYPE;
    }

    public static void handle(StockPacket packet, IPayloadContext context) {
        if (context.player().containerMenu instanceof KrakenMenu menu && menu.containerId == packet.containerId) {
            menu.receive(packet);
        }
    }
}
