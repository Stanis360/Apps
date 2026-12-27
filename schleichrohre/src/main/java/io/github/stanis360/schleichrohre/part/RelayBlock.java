package io.github.stanis360.schleichrohre.part;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.schleichrohre.pipe.PipeBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Funkstück: Zwei davon, einmal verbunden, wirken wie ein Rohr dazwischen. */
public final class RelayBlock extends BaseEntityBlock {
    public static final BooleanProperty LINKED = BooleanProperty.create("linked");
    private static final MapCodec<RelayBlock> CODEC = simpleCodec(RelayBlock::new);
    private static final VoxelShape SHAPE = box(2, 2, 2, 14, 14, 14);

    public RelayBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LINKED, false));
    }

    @Override
    protected MapCodec<RelayBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LINKED);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RelayBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof RelayBlockEntity relay) {
            player.displayClientMessage(relay.describe(), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!next.is(this) && level.getBlockEntity(pos) instanceof RelayBlockEntity relay) {
            relay.unlink();
        }
        super.onRemove(state, level, pos, next, moved);
        if (!next.is(this) && !level.isClientSide) {
            PipeBlockEntity.around(level, pos);
        }
    }
}
