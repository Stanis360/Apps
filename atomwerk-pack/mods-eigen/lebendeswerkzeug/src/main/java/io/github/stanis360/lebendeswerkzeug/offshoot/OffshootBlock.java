package io.github.stanis360.lebendeswerkzeug.offshoot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.lebendeswerkzeug.Content;
import io.github.stanis360.lebendeswerkzeug.tool.Goals;
import io.github.stanis360.lebendeswerkzeug.tool.Growth;
import io.github.stanis360.lebendeswerkzeug.tool.Life;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Ein Ableger. Er schaut nach {@link #FACING} und hat den Rücken an der Kiste, auf die er gesetzt wurde. */
public final class OffshootBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    private static final VoxelShape SHAPE = Block.box(1, 1, 1, 15, 15, 15);
    final Kind kind;

    public OffshootBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    public Kind kind() {
        return kind;
    }

    @Override
    protected MapCodec<OffshootBlock> codec() {
        return RecordCodecBuilder.mapCodec(i -> i.group(com.mojang.serialization.Codec.INT.xmap(n -> Kind.values()[n], Kind::ordinal).fieldOf("kind").forGetter(OffshootBlock::kind),
                propertiesCodec()).apply(i, OffshootBlock::new));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.getBlockEntity(pos) instanceof OffshootBlockEntity offshoot) {
            offshoot.gene = stack.getOrDefault(Content.GENE.get(), Gene.PLAIN);
            offshoot.owner = placer == null ? null : placer.getUUID();
            offshoot.changed();
        }
        if (placer instanceof ServerPlayer player) {
            Goals.give(player, kind.id());
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!Life.is(stack) || !(level.getBlockEntity(pos) instanceof OffshootBlockEntity offshoot)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (player instanceof ServerPlayer server) {
            Gene gene = Gene.of(Life.of(stack));
            if (gene.stage() >= offshoot.gene.stage() && !gene.equals(offshoot.gene)) {
                offshoot.gene = gene;
                offshoot.changed();
                Growth.say(player, Component.translatable("message.lebendeswerkzeug.offshoot_grown", gene.stage()).withStyle(ChatFormatting.GREEN));
                Growth.sound(player, SoundEvents.BONE_MEAL_USE, 1);
                Goals.give(server, "offshoot_grown");
            } else {
                level.setBlockAndUpdate(pos, state.cycle(FACING));
                Growth.sound(player, SoundEvents.ITEM_FRAME_ROTATE_ITEM, 1);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof OffshootBlockEntity offshoot) {
            server.openMenu(offshoot, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private ItemStack stackWith(@Nullable BlockEntity entity) {
        ItemStack stack = new ItemStack(this);
        if (entity instanceof OffshootBlockEntity offshoot) {
            stack.set(Content.GENE.get(), offshoot.gene);
        }
        return stack;
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return stackWith(level.getBlockEntity(pos));
    }

    @Override
    protected java.util.List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder params) {
        return java.util.List.of(stackWith(params.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY)));
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof OffshootBlockEntity offshoot) {
            for (int i = 0; i < offshoot.items.getSlots(); i++) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), offshoot.items.getStackInSlot(i));
            }
        }
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof OffshootBlockEntity offshoot) {
            offshoot.signal(level.hasNeighborSignal(pos));
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OffshootBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, Content.OFFSHOOT_ENTITY.get(), level.isClientSide ? OffshootBlockEntity::clientTick : OffshootBlockEntity::serverTick);
    }

    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int value) {
        return level.getBlockEntity(pos) instanceof OffshootBlockEntity offshoot && offshoot.triggerEvent(id, value);
    }
}
