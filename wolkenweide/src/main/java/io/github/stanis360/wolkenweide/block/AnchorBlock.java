package io.github.stanis360.wolkenweide.block;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.wolkenweide.ModContent;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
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

/** Der Poller mit dem Seil. Er steht auf einer Kiste und hält die Wolke fest. */
public final class AnchorBlock extends BaseEntityBlock {
    private static final MapCodec<AnchorBlock> CODEC = simpleCodec(AnchorBlock::new);
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 12, 14);

    public AnchorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<AnchorBlock> codec() {
        return CODEC;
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AnchorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModContent.ANCHOR_ENTITY.get(), (l, p, s, anchor) -> anchor.serverTick());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide && placer instanceof Player player && level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor) {
            anchor.setOwner(player.getUUID());
        }
    }

    /** Beim Schleichen fragt Minecraft den Block sonst gar nicht erst. */
    public static void allowSneaking(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().getBlockState(event.getPos()).getBlock() instanceof AnchorBlock && AnchorBlockEntity.wants(event.getItemStack())) {
            event.setUseBlock(TriState.TRUE);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor && anchor.useByHand(player, hand, stack)) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof AnchorBlockEntity anchor) {
            anchor.open(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Die ganze Weide bleibt im Anker, wenn man ihn abbaut. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        ItemStack stack = ModContent.ANCHOR_ITEM.toStack();
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof AnchorBlockEntity anchor && !anchor.untouched()) {
            anchor.saveToItem(stack, params.getLevel().registryAccess());
        }
        return List.of(stack);
    }
}
