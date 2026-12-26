package io.github.stanis360.sternengiesserei.net;

import io.github.stanis360.sternengiesserei.Sternengiesserei;
import io.github.stanis360.sternengiesserei.menu.CrucibleMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Ein Knopfdruck im Menü. {@code index} ist eine Metallschicht, {@code alloy} ein Rezept. */
public record CrucibleAction(int containerId, Op op, int index, ResourceLocation alloy) implements CustomPacketPayload {
    public enum Op { BOTTOM, SPILL, REFINE, ALLOY, UPGRADE }

    /** Steht dort, wo kein Rezept gemeint ist. */
    public static final ResourceLocation NONE = Sternengiesserei.id("none");
    public static final Type<CrucibleAction> TYPE = new Type<>(Sternengiesserei.id("action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CrucibleAction> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CrucibleAction::containerId,
            ByteBufCodecs.idMapper(i -> Op.values()[Math.clamp(i, 0, Op.values().length - 1)], Op::ordinal), CrucibleAction::op,
            ByteBufCodecs.VAR_INT, CrucibleAction::index,
            ResourceLocation.STREAM_CODEC, CrucibleAction::alloy,
            CrucibleAction::new);

    @Override
    public Type<CrucibleAction> type() {
        return TYPE;
    }

    public static void handle(CrucibleAction action, IPayloadContext context) {
        if (context.player().containerMenu instanceof CrucibleMenu menu && menu.containerId == action.containerId && menu.stillValid(context.player())
                && !context.player().isSpectator()) {
            menu.crucible.act(context.player(), action);
        }
    }
}
