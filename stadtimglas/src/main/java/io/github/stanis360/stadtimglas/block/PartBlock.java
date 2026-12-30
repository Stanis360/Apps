package io.github.stanis360.stadtimglas.block;

import io.github.stanis360.stadtimglas.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Unsichtbarer Teil der Kuppel. Macht sie fest und leitet Klicks, Rohre und Abbau an den Kern weiter. */
public final class PartBlock extends Block {
    public static final IntegerProperty FILL = IntegerProperty.create("fill", 1, 16);
    private static final VoxelShape[] SHAPES = new VoxelShape[17];

    static {
        for (int i = 1; i <= 16; i++) {
            SHAPES[i] = Block.box(0, 0, 0, 16, i, 16);
        }
    }

    public PartBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FILL, 16));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FILL);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FILL)];
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        return 0;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        CityBlockEntity city = Cities.at(level, pos);
        if (city == null) {
            return InteractionResult.PASS;
        }
        city.open(player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return ModContent.CITY.toStack();
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block source, BlockPos from, boolean moved) {
        super.neighborChanged(state, level, pos, source, from, moved);
        if (!level.isClientSide && source != this) {
            CityBlockEntity city = Cities.at(level, pos);
            if (city != null) {
                city.touchNetwork();
            }
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            CityBlockEntity city = Cities.at(level, pos);
            if (city != null && !city.isDismantling()) {
                level.destroyBlock(city.getBlockPos(), true);
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
