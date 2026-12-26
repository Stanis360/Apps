package io.github.stanis360.wolkenweide.net;

import io.github.stanis360.wolkenweide.Wolkenweide;
import io.github.stanis360.wolkenweide.block.AnchorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Etwas wandert am Seil entlang, nur zum Ansehen. */
public record LoadPacket(BlockPos anchor, ItemStack stack, boolean up) implements CustomPacketPayload {
    public static final Type<LoadPacket> TYPE = new Type<>(Wolkenweide.id("load"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LoadPacket> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, LoadPacket::anchor, ItemStack.STREAM_CODEC, LoadPacket::stack, ByteBufCodecs.BOOL, LoadPacket::up, LoadPacket::new);

    @Override
    public Type<LoadPacket> type() {
        return TYPE;
    }

    public static void handle(LoadPacket packet, IPayloadContext context) {
        if (context.player().level().getBlockEntity(packet.anchor) instanceof AnchorBlockEntity anchor) {
            anchor.carry(packet.stack, packet.up);
        }
    }
}
