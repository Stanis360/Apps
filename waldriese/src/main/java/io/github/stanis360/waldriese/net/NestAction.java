package io.github.stanis360.waldriese.net;

import io.github.stanis360.waldriese.Waldriese;
import io.github.stanis360.waldriese.menu.NestMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Ein Klick im Nestfenster. {@code value} ist bei {@code FORGET} die Nummer des Saatfachs. */
public record NestAction(int containerId, Op op, int value) implements CustomPacketPayload {
    public enum Op { LEAVES, THICK, PAUSE, SHOW, FORGET }

    public static final Type<NestAction> TYPE = new Type<>(Waldriese.id("action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NestAction> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, NestAction::containerId,
            ByteBufCodecs.idMapper(i -> Op.values()[Math.clamp(i, 0, Op.values().length - 1)], Op::ordinal), NestAction::op,
            ByteBufCodecs.VAR_INT, NestAction::value,
            NestAction::new);

    @Override
    public Type<NestAction> type() {
        return TYPE;
    }

    public static void handle(NestAction action, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof NestMenu menu && menu.containerId == action.containerId
                && menu.stillValid(player) && !player.isSpectator()) {
            menu.act(player, action);
        }
    }
}
