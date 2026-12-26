package io.github.stanis360.sternengiesserei.block;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.logic.FoundryMath;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** Blitzspeicher: Alle, die sich berühren, teilen sich einen Vorrat und leiten den Strom ohne Grenze weiter. */
public final class LightningCellBlock extends BaseEntityBlock {
    public static final int FULL = 4;
    public static final IntegerProperty CHARGE = IntegerProperty.create("charge", 0, FULL);
    private static final MapCodec<LightningCellBlock> CODEC = simpleCodec(LightningCellBlock::new);

    public LightningCellBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any().setValue(CHARGE, 0);
        for (Direction side : Direction.values()) {
            state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), false);
        }
        registerDefaultState(state);
    }

    @Override
    protected MapCodec<LightningCellBlock> codec() {
        return CODEC;
    }

    /** Die sechs Seiten: {@code true} heißt, hier drückt der Speicher Strom hinaus. */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CHARGE);
        PipeBlock.PROPERTY_BY_DIRECTION.values().forEach(builder::add);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LightningCellBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Content.CELL_ENTITY.get(), (l, p, s, cell) -> cell.serverTick());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.getBlockEntity(pos) instanceof LightningCellBlockEntity cell) {
            cell.setEnergy(stack.getOrDefault(Content.CELL_ENERGY, 0L));
        }
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        ItemStack stack = new ItemStack(this);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof LightningCellBlockEntity cell && cell.energy() > 0) {
            stack.set(Content.CELL_ENERGY, cell.energy());
        }
        return List.of(stack);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide || !(level.getBlockEntity(pos) instanceof LightningCellBlockEntity cell)) {
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (player.isSecondaryUseActive()) {
            var side = PipeBlock.PROPERTY_BY_DIRECTION.get(hit.getDirection());
            level.setBlock(pos, state.cycle(side), 3);
            level.playSound(null, pos, SoundEvents.COPPER_BULB_TURN_ON, SoundSource.BLOCKS, 0.7f, state.getValue(side) ? 0.8f : 1.3f);
            player.displayClientMessage(Component.translatable("message.sternengiesserei.cell." + (state.getValue(side) ? "off" : "on")), true);
        } else {
            List<LightningCellBlockEntity> group = cell.group();
            player.displayClientMessage(Component.translatable("message.sternengiesserei.cell.info", FoundryMath.power(LightningCellBlockEntity.stored(group)),
                    FoundryMath.power(group.size() * FoundryMath.CELL_CAPACITY), group.size()), true);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof LightningCellBlockEntity cell ? (int) (15 * (cell.energy() / (double) FoundryMath.CELL_CAPACITY)) : 0;
    }
}
