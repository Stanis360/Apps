package io.github.stanis360.sternengiesserei.block;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.logic.FoundryMath;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Blitzspule: jagt einen Stromstoß in das Mondsilber, das direkt daneben gegossen wird. */
public final class LightningCoilBlock extends BaseEntityBlock {
    /** Genug Strom für mindestens einen Barren. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final MapCodec<LightningCoilBlock> CODEC = simpleCodec(LightningCoilBlock::new);
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 16, 14);

    public LightningCoilBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    @Override
    protected MapCodec<LightningCoilBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LightningCoilBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Content.COIL_ENTITY.get(), (l, p, s, coil) -> coil.serverTick());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof LightningCoilBlockEntity coil) {
            player.displayClientMessage(Component.translatable("message.sternengiesserei.coil.info", FoundryMath.power(coil.energy()),
                    FoundryMath.power(FoundryMath.COIL_CAPACITY), coil.energy() / FoundryMath.surge(FoundryMath.INGOT)), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
