package io.github.stanis360.schleimlabor.block;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.schleimlabor.Content;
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
import org.jetbrains.annotations.Nullable;

/** Das Schleimglas. */
public final class JarBlock extends BaseEntityBlock {
    private static final MapCodec<JarBlock> CODEC = simpleCodec(JarBlock::new);

    public JarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<JarBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new JarBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, Content.JAR_ENTITY.get(), level.isClientSide ? (l, p, s, jar) -> jar.clientTick() : (l, p, s, jar) -> jar.serverTick());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof JarBlockEntity jar && jar.useByHand(stack, player, hand)) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof JarBlockEntity jar && !(player.isSecondaryUseActive() && player.getMainHandItem().isEmpty() && jar.takeOut(player))
                && !level.isClientSide) {
            jar.open(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Beim Abbauen bleibt alles im Glas, auch der Schleim. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        ItemStack stack = new ItemStack(this);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof JarBlockEntity jar && !jar.isUntouched()) {
            jar.saveToItem(stack, params.getLevel().registryAccess());
        }
        return List.of(stack);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** Wie voll die Ausgabe ist. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof JarBlockEntity jar ? jar.signal() : 0;
    }
}
