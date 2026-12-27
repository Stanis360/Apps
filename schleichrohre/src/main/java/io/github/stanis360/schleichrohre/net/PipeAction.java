package io.github.stanis360.schleichrohre.net;

import io.github.stanis360.schleichrohre.Schleichrohre;
import io.github.stanis360.schleichrohre.menu.PipeMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Ein Klick im Menü. */
public record PipeAction(int containerId, Op op, int value, ItemStack stack) implements CustomPacketPayload {
    public enum Op { MODE, KIND, FILTER, DENY, MATCH, KEEP, ORDER, PRIORITY, REDSTONE, COPY, PASTE, SELECT }

    public static final Type<PipeAction> TYPE = new Type<>(Schleichrohre.id("action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PipeAction> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PipeAction::containerId,
            ByteBufCodecs.idMapper(i -> Op.values()[Math.clamp(i, 0, Op.values().length - 1)], Op::ordinal), PipeAction::op,
            ByteBufCodecs.VAR_INT, PipeAction::value,
            ItemStack.OPTIONAL_STREAM_CODEC, PipeAction::stack,
            PipeAction::new);

    @Override
    public Type<PipeAction> type() {
        return TYPE;
    }

    public static void handle(PipeAction action, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof PipeMenu menu && menu.containerId == action.containerId
                && menu.stillValid(player) && !player.isSpectator()) {
            menu.act(player, action);
        }
    }
}
