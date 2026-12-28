package io.github.stanis360.leerenwerk.anlage;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.maschine.MaschinenBlock;
import java.util.List;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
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
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;
import org.jetbrains.annotations.Nullable;

/** Der Block jeder Anlage, die Zustände sind die der Maschinen. */
public class AnlagenBlock extends BaseEntityBlock {
    private final BiFunction<BlockPos, BlockState, ? extends BlockEntity> neu;

    public AnlagenBlock(BiFunction<BlockPos, BlockState, ? extends BlockEntity> neu, Properties p) {
        super(p.lightLevel(s -> s.getValue(MaschinenBlock.AKTIV) ? 7 : 0));
        this.neu = neu;
        registerDefaultState(stateDefinition.any().setValue(MaschinenBlock.FACING, Direction.NORTH).setValue(MaschinenBlock.STUFE, 1).setValue(MaschinenBlock.AKTIV, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(p -> new AnlagenBlock(neu, p));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(MaschinenBlock.FACING, MaschinenBlock.STUFE, MaschinenBlock.AKTIV);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(MaschinenBlock.FACING, ctx.getHorizontalDirection().getOpposite()).setValue(MaschinenBlock.STUFE, ctx.getItemInHand().getOrDefault(Register.STUFE.get(), 1));
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity wer, ItemStack stack) {
        if (level.getBlockEntity(pos) instanceof AnlagenBE be && wer instanceof Player p) {
            be.me.besitzer(p);
        }
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation r) {
        return state.setValue(MaschinenBlock.FACING, r.rotate(state.getValue(MaschinenBlock.FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror m) {
        return state.rotate(m.getRotation(state.getValue(MaschinenBlock.FACING)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return neu.apply(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> typ) {
        return level.isClientSide ? null : (l, p, s, be) -> {
            if (be instanceof AnlagenBE a) {
                a.tick();
            }
        };
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof AnlagenBE be)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (be.fluidAussen(null) != null && FluidUtil.getFluidHandler(stack).isPresent()) {
            if (!level.isClientSide && !FluidUtil.interactWithFluidHandler(player, hand, be.fluidAussen(null))) {
                player.openMenu(be, pos);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        // Gestänge und Brennstoff lassen sich direkt aus der Hand einlegen.
        if (be.ausDerHand(stack)) {
            if (!level.isClientSide) {
                int vorher = stack.getCount();
                ItemStack rest = be.rein.dazu(stack.copy(), false);
                if (rest.getCount() == vorher) {
                    player.openMenu(be, pos);
                } else {
                    stack.consume(vorher - rest.getCount(), player);
                    level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8f, 1);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof AnlagenBE be && !(player.isSecondaryUseActive() && be.schleichklick(player))) {
            player.openMenu(be, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private ItemStack alsItem(BlockState state) {
        ItemStack stack = new ItemStack(this);
        if (state.getValue(MaschinenBlock.STUFE) > 1) {
            stack.set(Register.STUFE.get(), state.getValue(MaschinenBlock.STUFE));
        }
        return stack;
    }

    /** Eine abgebaute Anlage behält Stufe, Inhalt und Einstellungen. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder b) {
        ItemStack stack = alsItem(state);
        if (b.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof AnlagenBE be) {
            CompoundTag t = be.fuersItem(b.getLevel().registryAccess());
            if (t != null) {
                BlockEntity.addEntityType(t, be.getType());
                stack.set(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(t));
            }
        }
        return List.of(stack);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return alsItem(state);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof AnlagenBE be ? be.signal() : 0;
    }

    @Override
    protected VoxelShape getVisualShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return Shapes.empty();
    }

    /** Nur im Client. Den Inhalt kennt leben.Regung. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource zufall) {
        io.github.stanis360.leerenwerk.leben.Regung.zeigen(state, level, pos, zufall);
    }
}
