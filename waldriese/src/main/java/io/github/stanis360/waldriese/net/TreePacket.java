package io.github.stanis360.waldriese.net;

import io.github.stanis360.waldriese.Waldriese;
import io.github.stanis360.waldriese.entity.GiantEntity;
import io.github.stanis360.waldriese.entity.LiftedTree;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Zeigt den Spielern, wie ein Riese einen Baum ausreißt. */
public record TreePacket(int giant, BlockPos base, int ticks, Map<BlockPos, BlockState> blocks) implements CustomPacketPayload {
    private static final int MAX_BLOCKS = 900;

    public static final Type<TreePacket> TYPE = new Type<>(Waldriese.id("tree"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TreePacket> CODEC = StreamCodec.ofMember(TreePacket::write, TreePacket::read);

    public static TreePacket of(int giant, BlockPos base, int ticks, Map<BlockPos, BlockState> shell) {
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        for (var entry : shell.entrySet()) {
            if (blocks.size() >= MAX_BLOCKS) {
                break;
            }
            blocks.put(entry.getKey().subtract(base), entry.getValue());
        }
        return new TreePacket(giant, base, ticks, blocks);
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(giant);
        buf.writeBlockPos(base);
        buf.writeVarInt(ticks);
        buf.writeVarInt(blocks.size());
        blocks.forEach((pos, state) -> {
            buf.writeByte(pos.getX());
            buf.writeByte(pos.getY());
            buf.writeByte(pos.getZ());
            buf.writeVarInt(Block.getId(state));
        });
    }

    private static TreePacket read(RegistryFriendlyByteBuf buf) {
        int giant = buf.readVarInt();
        BlockPos base = buf.readBlockPos();
        int ticks = buf.readVarInt();
        int count = Math.min(buf.readVarInt(), MAX_BLOCKS);
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            blocks.put(new BlockPos(buf.readByte(), buf.readByte(), buf.readByte()), Block.stateById(buf.readVarInt()));
        }
        return new TreePacket(giant, base, ticks, blocks);
    }

    @Override
    public Type<TreePacket> type() {
        return TYPE;
    }

    public static void handle(TreePacket packet, IPayloadContext context) {
        if (context.player().level().getEntity(packet.giant) instanceof GiantEntity giant) {
            giant.lift(new LiftedTree(packet.base, packet.blocks, Math.max(6, packet.ticks)));
        }
    }
}
