package io.github.stanis360.vulkanzucht.block;

import io.github.stanis360.vulkanzucht.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** Gemeinsames von Turbine und Lavakelch: Beide gehören zum nächsten Kern und geben seinen Strom ab. */
public abstract class TapBlock extends BaseEntityBlock {
    TapBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TapBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? createTickerHelper(type, ModContent.TAP_ENTITY.get(), (l, p, s, tap) -> tap.clientTick())
                : createTickerHelper(type, ModContent.TAP_ENTITY.get(), (l, p, s, tap) -> tap.serverTick());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof TapBlockEntity tap) {
            player.displayClientMessage(tap.describe(), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
