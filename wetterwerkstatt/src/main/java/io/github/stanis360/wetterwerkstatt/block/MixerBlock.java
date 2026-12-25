package io.github.stanis360.wetterwerkstatt.block;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.wetterwerkstatt.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class MixerBlock extends MachineBlock<MixerBlockEntity> {
    private static final MapCodec<MixerBlock> CODEC = simpleCodec(MixerBlock::new);

    public MixerBlock(Properties properties) {
        super(properties, () -> ModContent.MIXER_ENTITY.get(), (l, p, s, be) -> be.serverTick(), (l, p, s, be) -> be.clientTick(), box(1, 0, 1, 15, 16, 15));
    }

    @Override
    protected MapCodec<MixerBlock> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof MixerBlockEntity mixer) {
            server.openMenu(mixer, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
