package io.github.stanis360.stahlhimmel.cable;

import io.github.stanis360.stahlhimmel.Stahlhimmel;
import io.github.stanis360.stahlhimmel.cable.CableMenu;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Einstellungen des offenen Endes und die Liste der ganzen Leitung. */
public record CableState(int containerId, CompoundTag state) implements CustomPacketPayload {
    public static final Type<CableState> TYPE = new Type<>(Stahlhimmel.id("cable_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CableState> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CableState::containerId, ByteBufCodecs.TRUSTED_COMPOUND_TAG, CableState::state, CableState::new);

    @Override
    public Type<CableState> type() {
        return TYPE;
    }

    public static void handle(CableState packet, IPayloadContext context) {
        if (context.player().containerMenu instanceof CableMenu menu && menu.containerId == packet.containerId) {
            menu.receive(packet.state);
        }
    }
}
