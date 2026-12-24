package io.github.stanis360.himmelsherz.net;

import io.github.stanis360.himmelsherz.Himmelsherz;
import io.github.stanis360.himmelsherz.menu.PedestalMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Der Spieler legt fest, welchen Rohstoff das brennende Herz in diesem Feld endlos liefert. */
public record EndlessPayload(int container, int slot, ItemStack item) implements CustomPacketPayload {
    public static final Type<EndlessPayload> TYPE = new Type<>(Himmelsherz.id("endless"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EndlessPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, EndlessPayload::container,
            ByteBufCodecs.VAR_INT, EndlessPayload::slot,
            ItemStack.OPTIONAL_STREAM_CODEC, EndlessPayload::item,
            EndlessPayload::new);

    @Override
    public Type<EndlessPayload> type() {
        return TYPE;
    }

    public static void handle(EndlessPayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof PedestalMenu menu && menu.containerId == payload.container && menu.stillValid(context.player())) {
            menu.pedestal.setEndless(payload.slot, payload.item);
        }
    }
}
