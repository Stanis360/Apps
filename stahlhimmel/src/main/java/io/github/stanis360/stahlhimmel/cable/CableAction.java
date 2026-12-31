package io.github.stanis360.stahlhimmel.cable;

import io.github.stanis360.stahlhimmel.Stahlhimmel;
import io.github.stanis360.stahlhimmel.cable.CableMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Ein Klick im Menü. */
public record CableAction(int containerId, Op op, int value, ItemStack stack) implements CustomPacketPayload {
    public enum Op { MODE, FILTER, DENY, MATCH, KEEP, ORDER, PRIORITY, REDSTONE, COPY, PASTE, SELECT }

    public static final Type<CableAction> TYPE = new Type<>(Stahlhimmel.id("cable_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CableAction> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CableAction::containerId,
            ByteBufCodecs.idMapper(i -> Op.values()[Math.clamp(i, 0, Op.values().length - 1)], Op::ordinal), CableAction::op,
            ByteBufCodecs.VAR_INT, CableAction::value,
            ItemStack.OPTIONAL_STREAM_CODEC, CableAction::stack,
            CableAction::new);

    @Override
    public Type<CableAction> type() {
        return TYPE;
    }

    public static void handle(CableAction action, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof CableMenu menu && menu.containerId == action.containerId
                && menu.stillValid(player) && !player.isSpectator()) {
            menu.act(player, action);
        }
    }
}
