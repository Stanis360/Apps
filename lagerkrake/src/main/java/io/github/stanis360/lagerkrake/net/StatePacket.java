package io.github.stanis360.lagerkrake.net;

import io.github.stanis360.lagerkrake.Lagerkrake;
import io.github.stanis360.lagerkrake.menu.KrakenMenu;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Gelernte Rezepte, Aufträge und Wachstum für das offene Fenster. */
public record StatePacket(int containerId, CompoundTag state) implements CustomPacketPayload {
    public static final Type<StatePacket> TYPE = new Type<>(Lagerkrake.id("state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StatePacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StatePacket::containerId, ByteBufCodecs.TRUSTED_COMPOUND_TAG, StatePacket::state, StatePacket::new);

    @Override
    public Type<StatePacket> type() {
        return TYPE;
    }

    public static void handle(StatePacket packet, IPayloadContext context) {
        if (context.player().containerMenu instanceof KrakenMenu menu && menu.containerId == packet.containerId) {
            menu.receive(packet.state);
        }
    }
}
