package io.github.stanis360.wetterwerkstatt.block;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Gemeinsames aller Geräte: Tick, Form und Inhalt beim Abbauen. */
abstract class MachineBlock<T extends SyncedBlockEntity> extends BaseEntityBlock {
    private final Supplier<BlockEntityType<T>> type;
    private final BlockEntityTicker<T> server;
    private final BlockEntityTicker<T> client;
    private final VoxelShape shape;

    protected MachineBlock(Properties properties, Supplier<BlockEntityType<T>> type, BlockEntityTicker<T> server, BlockEntityTicker<T> client, VoxelShape shape) {
        super(properties);
        this.type = type;
        this.server = server;
        this.client = client;
        this.shape = shape;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return type.get().create(pos, state);
    }

    @Override
    public <E extends BlockEntity> BlockEntityTicker<E> getTicker(Level level, BlockState state, BlockEntityType<E> found) {
        return createTickerHelper(found, type.get(), level.isClientSide ? client : server);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof SyncedBlockEntity machine) {
                machine.dropContents();
            }
            super.onRemove(state, level, pos, newState, moved);
        }
    }
}
