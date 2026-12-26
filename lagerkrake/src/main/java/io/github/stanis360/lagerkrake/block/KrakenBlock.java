package io.github.stanis360.lagerkrake.block;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.lagerkrake.KrakenContent;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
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

/** Das Fass, in dem die Krake sitzt. */
public final class KrakenBlock extends BaseEntityBlock {
    private static final MapCodec<KrakenBlock> CODEC = simpleCodec(KrakenBlock::new);
    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 14, 15);

    public KrakenBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<KrakenBlock> codec() {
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
        return new KrakenBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, KrakenContent.KRAKEN_ENTITY.get(), (l, p, s, kraken) -> kraken.serverTick());
    }

    /** Beim Schleichen mit etwas in der Hand fragt Minecraft den Block nicht. Futter und Farbe soll er trotzdem bekommen. */
    public static void allowSneaking(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (event.getLevel().getBlockState(event.getPos()).getBlock() instanceof KrakenBlock
                && (KrakenContent.food(stack) > 0 || stack.getItem() instanceof DyeItem)) {
            event.setUseBlock(TriState.TRUE);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof KrakenBlockEntity kraken)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (KrakenContent.food(stack) > 0) {
            if (!level.isClientSide) {
                if (kraken.hungry()) {
                    int count = player.isShiftKeyDown() ? stack.getCount() : 1;
                    kraken.feed(stack, count);
                    stack.consume(count, player);
                } else {
                    player.displayClientMessage(Component.translatable("message.lagerkrake.not_hungry"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.getItem() instanceof DyeItem dye) {
            if (!level.isClientSide && kraken.dye(dye.getDyeColor().getTextureDiffuseColor() & 0xFFFFFF)) {
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1, 1);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof KrakenBlockEntity kraken) {
            kraken.open(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Beim Abbauen bleiben Größe, Farbe und Rezepte erhalten. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        ItemStack stack = new ItemStack(this);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof KrakenBlockEntity kraken && !kraken.isUntouched()) {
            kraken.saveToItem(stack, params.getLevel().registryAccess());
        }
        return List.of(stack);
    }
}
