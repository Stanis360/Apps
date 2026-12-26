package io.github.stanis360.lagerkrake.net;

import io.github.stanis360.lagerkrake.Lagerkrake;
import io.github.stanis360.lagerkrake.block.KrakenBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Ein Gegenstand wandert über einen Arm, nur zum Ansehen. */
public record ArmPacket(BlockPos kraken, int arm, ItemStack stack, boolean toChest) implements CustomPacketPayload {
    public static final Type<ArmPacket> TYPE = new Type<>(Lagerkrake.id("arm"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ArmPacket> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ArmPacket::kraken, ByteBufCodecs.VAR_INT, ArmPacket::arm, ItemStack.STREAM_CODEC, ArmPacket::stack,
            ByteBufCodecs.BOOL, ArmPacket::toChest, ArmPacket::new);

    @Override
    public Type<ArmPacket> type() {
        return TYPE;
    }

    public static void handle(ArmPacket packet, IPayloadContext context) {
        if (context.player().level().getBlockEntity(packet.kraken) instanceof KrakenBlockEntity kraken) {
            kraken.carry(packet.arm, packet.stack, packet.toChest);
        }
    }
}
