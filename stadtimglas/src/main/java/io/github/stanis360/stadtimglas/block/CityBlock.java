package io.github.stanis360.stadtimglas.block;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.stadtimglas.ModContent;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** Der Kern in der Mitte unter der Stadt. Beim Abbauen wandert die ganze Stadt in den Gegenstand. */
public final class CityBlock extends BaseEntityBlock {
    private static final MapCodec<CityBlock> CODEC = simpleCodec(CityBlock::new);

    public CityBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<CityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CityBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, ModContent.CITY_ENTITY.get(), (l, p, s, city) -> city.serverTick());
    }

    static int storedTier(ItemStack stack) {
        CustomData data = stack.getOrDefault(DataComponents.BLOCK_ENTITY_DATA, CustomData.EMPTY);
        return CityBlockEntity.readTier(data.copyTag());
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        int tier = storedTier(context.getItemInHand());
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        BlockPos obstacle = DomeShape.obstacle(context.getLevel(), pos, tier);
        if (obstacle != null) {
            tell(player, noSpace(context.getLevel(), obstacle, tier));
            return null;
        }
        if (player != null && DomeShape.parts(tier).stream()
                .anyMatch(part -> new AABB(pos.offset(part.offset())).intersects(player.getBoundingBox()))) {
            tell(player, Component.translatable("message.stadtimglas.step_back").withStyle(ChatFormatting.RED));
            return null;
        }
        return defaultBlockState();
    }

    static Component noSpace(Level level, BlockPos obstacle, int tier) {
        int width = io.github.stanis360.stadtimglas.logic.CityGrid.reach(tier) * 2 + 1;
        return Component.translatable("message.stadtimglas.no_space", width, width, level.getBlockState(obstacle).getBlock().getName(),
                obstacle.getX(), obstacle.getY(), obstacle.getZ()).withStyle(ChatFormatting.RED);
    }

    private static void tell(@Nullable Player player, Component text) {
        if (player != null && !player.level().isClientSide) {
            player.displayClientMessage(text, true);
        }
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof CityBlockEntity city) {
            city.settle();
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof CityBlockEntity city) {
            city.open(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        ItemStack stack = new ItemStack(this);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof CityBlockEntity city) {
            city.saveToItem(stack, params.getLevel().registryAccess());
        }
        return List.of(stack);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CityBlockEntity city) {
            city.dismantle();
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        CompoundTag tag = stack.getOrDefault(DataComponents.BLOCK_ENTITY_DATA, CustomData.EMPTY).copyTag();
        if (tag.isEmpty()) {
            lines.add(Component.translatable("block.stadtimglas.city.hint").withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Component.translatable("block.stadtimglas.city.stored", Component.translatable("gui.stadtimglas.tier." + storedTier(stack)),
                    (int) tag.getDouble("population")).withStyle(ChatFormatting.GOLD));
        }
    }
}
