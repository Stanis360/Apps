package io.github.stanis360.lebendeswerkzeug.egg;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.lebendeswerkzeug.Content;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Das Metall-Ei. Neben Feuer, Lava oder einem brennenden Ofen schlüpft daraus das Werkzeug. */
public final class EggBlock extends BaseEntityBlock {
    public static final IntegerProperty CRACKS = IntegerProperty.create("cracks", 0, 3);
    private static final MapCodec<EggBlock> CODEC = simpleCodec(EggBlock::new);
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 11, 12);

    public EggBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(CRACKS, 0));
    }

    @Override
    protected MapCodec<EggBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CRACKS);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        // Der EggRenderer zeichnet das Modell, weil es wackelt.
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (placer instanceof Player player && level.getBlockEntity(pos) instanceof EggBlockEntity egg) {
            egg.owner = player.getUUID();
            egg.setChanged();
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof EggBlockEntity egg) {
            player.displayClientMessage(egg.isWarm() ? Component.translatable("message.lebendeswerkzeug.egg_warm", egg.secondsLeft())
                    : Component.translatable("message.lebendeswerkzeug.egg_cold").withStyle(ChatFormatting.AQUA), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EggBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, Content.EGG_ENTITY.get(), level.isClientSide ? EggBlockEntity::clientTick : EggBlockEntity::serverTick);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.lebendeswerkzeug.egg").withStyle(ChatFormatting.GRAY));
    }
}
