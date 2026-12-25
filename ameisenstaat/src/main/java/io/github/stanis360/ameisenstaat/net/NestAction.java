package io.github.stanis360.ameisenstaat.net;

import io.github.stanis360.ameisenstaat.Ameisenstaat;
import io.github.stanis360.ameisenstaat.menu.NestMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Ein Knopfdruck im Menü. {@code target} ist eine Zelle oder die Lage einer Kiste. */
public record NestAction(int containerId, Op op, long target, int value, ItemStack stack) implements CustomPacketPayload {
    public enum Op {
        DIG, FILL_IN, UPGRADE, PRIORITY, SMELT_MODE, KEEP, LIST, CLEAR_LIST,
        DEPOT_MODE, DEPOT_FILTER, DEPOT_LEARN, FLIGHT, SWAP_QUEENS
    }

    public static final Type<NestAction> TYPE = new Type<>(Ameisenstaat.id("action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NestAction> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, NestAction::containerId,
            ByteBufCodecs.idMapper(i -> Op.values()[Math.clamp(i, 0, Op.values().length - 1)], Op::ordinal), NestAction::op,
            ByteBufCodecs.VAR_LONG, NestAction::target,
            ByteBufCodecs.VAR_INT, NestAction::value,
            ItemStack.OPTIONAL_STREAM_CODEC, NestAction::stack,
            NestAction::new);

    @Override
    public Type<NestAction> type() {
        return TYPE;
    }

    public static void handle(NestAction action, IPayloadContext context) {
        if (context.player().containerMenu instanceof NestMenu menu && menu.containerId == action.containerId && menu.stillValid(context.player())
                && !context.player().isSpectator()) {
            menu.nest.act(context.player(), action);
        }
    }
}
