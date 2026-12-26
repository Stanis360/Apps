package io.github.stanis360.lagerkrake.net;

import io.github.stanis360.lagerkrake.Lagerkrake;
import io.github.stanis360.lagerkrake.menu.KrakenMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Ein Klick im Lagerfenster. {@code recipe} ist die Nummer eines gelernten Rezepts. */
public record KrakenAction(int containerId, Op op, int recipe, int value, ItemStack stack) implements CustomPacketPayload {
    public enum Op {
        TAKE, TAKE_HALF, TAKE_TO_INVENTORY, STORE, STORE_ONE, DEPOSIT, CLEAR_GRID, LEARN, FORGET, KEEP, ORDER, CANCEL
    }

    public static final Type<KrakenAction> TYPE = new Type<>(Lagerkrake.id("action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, KrakenAction> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, KrakenAction::containerId,
            ByteBufCodecs.idMapper(i -> Op.values()[Math.clamp(i, 0, Op.values().length - 1)], Op::ordinal), KrakenAction::op,
            ByteBufCodecs.VAR_INT, KrakenAction::recipe,
            ByteBufCodecs.VAR_INT, KrakenAction::value,
            ItemStack.OPTIONAL_STREAM_CODEC, KrakenAction::stack,
            KrakenAction::new);

    @Override
    public Type<KrakenAction> type() {
        return TYPE;
    }

    public static void handle(KrakenAction action, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof KrakenMenu menu && menu.containerId == action.containerId
                && menu.stillValid(player) && !player.isSpectator()) {
            menu.act(player, action);
        }
    }
}
