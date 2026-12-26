package io.github.stanis360.waldriese.block;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.waldriese.WaldContent;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.Nullable;

/** Das Zuhause der Riesen. */
public final class NestBlock extends BaseEntityBlock {
    private static final MapCodec<NestBlock> CODEC = simpleCodec(NestBlock::new);
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 11, 16);

    public NestBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<NestBlock> codec() {
        return CODEC;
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
        return new NestBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, WaldContent.NEST_ENTITY.get(), (l, p, s, nest) -> nest.serverTick());
    }

    /** Beim Schleichen mit etwas in der Hand fragt Minecraft den Block nicht. Setzlinge soll das Nest trotzdem annehmen. */
    public static void allowSneaking(PlayerInteractEvent.RightClickBlock event) {
        if (event.getItemStack().is(WaldContent.SPROUT.get()) && event.getLevel().getBlockState(event.getPos()).getBlock() instanceof NestBlock) {
            event.setUseBlock(TriState.TRUE);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(WaldContent.SPROUT.get()) && level.getBlockEntity(pos) instanceof NestBlockEntity nest) {
            if (!level.isClientSide && nest.addGiant(player)) {
                stack.consume(1, player);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof NestBlockEntity nest) {
            nest.open(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Beim Abbauen kommt die ganze Herde mit, samt Saat und Ausbauten. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        ItemStack stack = new ItemStack(this);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof NestBlockEntity nest && !nest.isUntouched()) {
            nest.saveToItem(stack, params.getLevel().registryAccess());
        }
        return List.of(stack);
    }
}
