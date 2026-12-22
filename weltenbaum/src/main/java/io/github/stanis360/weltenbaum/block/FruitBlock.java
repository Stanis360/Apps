package io.github.stanis360.weltenbaum.block;

import io.github.stanis360.weltenbaum.ModContent;
import io.github.stanis360.weltenbaum.logic.Sort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Frucht am Baum. Reift nicht selbst, das Wurzelherz stellt ihr Alter. */
public final class FruitBlock extends Block implements TreePart {
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    public static final int RIPE = 3;
    private static final VoxelShape[] SHAPES = {Block.box(6, 11, 6, 10, 16, 10), Block.box(5, 8, 5, 11, 16, 11),
            Block.box(4, 5, 4, 12, 16, 12), Block.box(3, 2, 3, 13, 16, 13)};

    public final Sort sort;

    public FruitBlock(Sort sort, Properties properties) {
        super(properties);
        this.sort = sort;
        registerDefaultState(defaultBlockState().setValue(AGE, 0));
    }

    @Override
    public boolean isNatural(BlockState state) {
        return true;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(AGE)];
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return ModContent.FRUIT_ITEMS.get(sort).toStack();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(AGE) < RIPE) {
            return TreePart.use(state, level, pos, player);
        }
        if (level instanceof ServerLevel server) {
            HeartBlockEntity heart = TreeIndex.find(server, pos);
            if (heart != null) {
                heart.harvestAt(pos).forEach(stack -> ItemHandlerHelper.giveItemToPlayer(player, stack));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return TreePart.useItem(stack, state, level, pos, player, hand);
    }

    /** Auch abgeschlagene Früchte zählen als geerntet und wachsen nach. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel server) {
            HeartBlockEntity heart = TreeIndex.find(server, pos);
            if (heart != null) {
                heart.harvestAt(pos).forEach(stack -> popResource(level, pos, stack));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(AGE) == RIPE && random.nextInt(12) == 0) {
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.1 + random.nextDouble() * 0.5,
                    pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0, -0.01, 0);
        }
    }
}
