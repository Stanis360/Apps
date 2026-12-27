package io.github.stanis360.lebendeswerk.net;

import io.github.stanis360.lebendeswerk.Lebendeswerk;
import io.github.stanis360.lebendeswerk.menu.WorkMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Ein Knopfdruck im Menü. {@code index} ist ein Raum, {@code program} ein Schalter, ein Stil, ein Wohnraum oder ein Ziel, {@code stack} etwas aus dem Vorrat. */
public record WorkAction(int containerId, Op op, int index, String program, ItemStack stack) implements CustomPacketPayload {
    public enum Op { TOGGLE, UPGRADE, GROW, TAKE, PUT, STYLE, ROOM, JOBS, STORE, GROWTH, WING, WISH, SEAT, LOOK }

    public static final Type<WorkAction> TYPE = new Type<>(Lebendeswerk.id("action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, WorkAction> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WorkAction::containerId,
            ByteBufCodecs.idMapper(i -> Op.values()[Math.clamp(i, 0, Op.values().length - 1)], Op::ordinal), WorkAction::op,
            ByteBufCodecs.VAR_INT, WorkAction::index,
            ByteBufCodecs.stringUtf8(256), WorkAction::program,
            ItemStack.OPTIONAL_STREAM_CODEC, WorkAction::stack,
            WorkAction::new);

    @Override
    public Type<WorkAction> type() {
        return TYPE;
    }

    public static void handle(WorkAction action, IPayloadContext context) {
        if (context.player().containerMenu instanceof WorkMenu menu && menu.containerId == action.containerId && menu.stillValid(context.player())
                && !context.player().isSpectator()) {
            menu.nest.act(context.player(), menu, action);
        }
    }
}
