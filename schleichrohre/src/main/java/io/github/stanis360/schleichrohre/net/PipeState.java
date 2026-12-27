package io.github.stanis360.schleichrohre.net;

import io.github.stanis360.schleichrohre.Schleichrohre;
import io.github.stanis360.schleichrohre.menu.PipeMenu;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Einstellungen des offenen Endes und die Liste der ganzen Leitung. */
public record PipeState(int containerId, CompoundTag state) implements CustomPacketPayload {
    public static final Type<PipeState> TYPE = new Type<>(Schleichrohre.id("state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PipeState> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PipeState::containerId, ByteBufCodecs.TRUSTED_COMPOUND_TAG, PipeState::state, PipeState::new);

    @Override
    public Type<PipeState> type() {
        return TYPE;
    }

    public static void handle(PipeState packet, IPayloadContext context) {
        if (context.player().containerMenu instanceof PipeMenu menu && menu.containerId == packet.containerId) {
            menu.receive(packet.state);
        }
    }
}
