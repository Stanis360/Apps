package io.github.stanis360.weltenbaum.block;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.weltenbaum.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidUtil;
import org.jetbrains.annotations.Nullable;

/** Das Wurzelherz: gepflanzt ein Setzling, später der leuchtende Kern am Fuß des Baums. */
public final class HeartBlock extends BaseEntityBlock {
    public static final BooleanProperty GROWN = BooleanProperty.create("grown");
    private static final MapCodec<HeartBlock> CODEC = simpleCodec(HeartBlock::new);

    public HeartBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(GROWN, false));
    }

    @Override
    protected MapCodec<HeartBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(GROWN);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HeartBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? createTickerHelper(type, ModContent.HEART_ENTITY.get(), (l, p, s, heart) -> heart.clientTick())
                : createTickerHelper(type, ModContent.HEART_ENTITY.get(), (l, p, s, heart) -> heart.serverTick());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof HeartBlockEntity heart) {
            if (player.isSecondaryUseActive()) {
                heart.shake(serverPlayer);
            } else {
                player.openMenu(heart, pos);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Wassereimer und Dünger lassen sich direkt hineingeben, ohne das Menü zu öffnen. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof HeartBlockEntity heart)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (FluidUtil.getFluidHandler(stack).isPresent()) {
            return level.isClientSide || FluidUtil.interactWithFluidHandler(player, hand, heart.waterInput())
                    ? ItemInteractionResult.sidedSuccess(level.isClientSide) : ItemInteractionResult.CONSUME;
        }
        if (HeartBlockEntity.nutrientValue(stack) > 0) {
            if (!level.isClientSide && heart.feed(stack)) {
                stack.consume(1, player);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** Ausgegraben nimmt das Herz alles mit: Äste, Güte, Vorräte und Upgrades. So lässt sich der Baum umpflanzen. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof HeartBlockEntity heart) {
            ItemStack stack = new ItemStack(this);
            if (heart.isWorthKeeping()) {
                heart.saveToItem(stack, level.registryAccess());
            }
            if (!player.isCreative() || heart.isWorthKeeping()) {
                popResource(level, pos, stack);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof HeartBlockEntity heart) {
            heart.witherAway();
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0) {
            level.addParticle(TreeLeavesBlock.glimmer(0xFFC24A), pos.getX() - 0.2 + random.nextDouble() * 1.4, pos.getY() + random.nextDouble(),
                    pos.getZ() - 0.2 + random.nextDouble() * 1.4, 0, 0.012, 0);
        }
    }
}
