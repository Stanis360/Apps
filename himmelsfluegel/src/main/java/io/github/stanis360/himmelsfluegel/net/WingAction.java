package io.github.stanis360.himmelsfluegel.net;

import io.github.stanis360.himmelsfluegel.Himmelsfluegel;
import io.github.stanis360.himmelsfluegel.logic.Mode;
import io.github.stanis360.himmelsfluegel.wings.Growth;
import io.github.stanis360.himmelsfluegel.wings.Wearing;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Ein Klick im Menü oder ein Flugmanöver. */
public record WingAction(Op op, int value) implements CustomPacketPayload {
    public enum Op {
        /** Neuer Zustand in der Luft, {@code value} ist die Nummer von {@link Mode}. */
        MODE,
        FLY_HOME, GROW, TOGGLE, LOOK, HIDE, SET_HOME, TAKE_OFF
    }

    public static final Type<WingAction> TYPE = new Type<>(Himmelsfluegel.id("action"));
    public static final StreamCodec<FriendlyByteBuf, WingAction> CODEC = StreamCodec.composite(
            ByteBufCodecs.idMapper(i -> Op.values()[Math.clamp(i, 0, Op.values().length - 1)], Op::ordinal), WingAction::op,
            ByteBufCodecs.VAR_INT, WingAction::value,
            WingAction::new);

    @Override
    public Type<WingAction> type() {
        return TYPE;
    }

    public static void handle(WingAction action, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()) {
            action.run(player);
        }
    }

    public void run(ServerPlayer player) {
        switch (op) {
            case MODE -> Wearing.request(player, Mode.of(value));
            case FLY_HOME -> Wearing.flyHome(player);
            case GROW -> Growth.grow(player);
            case TOGGLE -> Growth.toggle(player, value);
            case LOOK -> Growth.look(player, value);
            case HIDE -> Growth.hide(player);
            case SET_HOME -> Growth.home(player);
            case TAKE_OFF -> Growth.takeOff(player);
        }
    }
}
