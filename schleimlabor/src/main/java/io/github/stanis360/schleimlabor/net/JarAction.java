package io.github.stanis360.schleimlabor.net;

import io.github.stanis360.schleimlabor.Schleimlabor;
import io.github.stanis360.schleimlabor.menu.JarMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Ein Klick im Menü des Glases. {@code value}: 0 links, 1 rechts, 2 mit Umschalttaste. */
public record JarAction(int containerId, Op op, int index, int value, ResourceLocation work) implements CustomPacketPayload {
    public enum Op { INPUT, GEL, OUTPUT, SLIME, TANK, ORDER, SIDE, GROW }

    /** Steht dort, wo keine Arbeit gemeint ist, und hebt als Auftrag den alten auf. */
    public static final ResourceLocation NONE = Schleimlabor.id("none");
    public static final Type<JarAction> TYPE = new Type<>(Schleimlabor.id("action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, JarAction> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, JarAction::containerId,
            ByteBufCodecs.idMapper(i -> Op.values()[Math.clamp(i, 0, Op.values().length - 1)], Op::ordinal), JarAction::op,
            ByteBufCodecs.VAR_INT, JarAction::index,
            ByteBufCodecs.VAR_INT, JarAction::value,
            ResourceLocation.STREAM_CODEC, JarAction::work,
            JarAction::new);

    @Override
    public Type<JarAction> type() {
        return TYPE;
    }

    public static void handle(JarAction action, IPayloadContext context) {
        if (context.player().containerMenu instanceof JarMenu menu && menu.containerId == action.containerId && menu.stillValid(context.player())
                && !context.player().isSpectator()) {
            menu.jar.act(context.player(), action);
        }
    }
}
