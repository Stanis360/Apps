package io.github.stanis360.leerenwerk.maschine;

import com.mojang.serialization.MapCodec;
import io.github.stanis360.leerenwerk.Inhalt;
import io.github.stanis360.leerenwerk.Register;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidUtil;
import org.jetbrains.annotations.Nullable;

public class MaschinenBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final IntegerProperty STUFE = IntegerProperty.create("stufe", 1, 5);
    public static final BooleanProperty AKTIV = BooleanProperty.create("aktiv");

    private final Inhalt.Maschine art;

    public MaschinenBlock(Inhalt.Maschine art, Properties p) {
        super(p.lightLevel(s -> s.getValue(AKTIV) ? 7 : 0));
        this.art = art;
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(STUFE, 1).setValue(AKTIV, false));
    }

    public Inhalt.Maschine art() {
        return art;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(p -> new MaschinenBlock(art, p));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, STUFE, AKTIV);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()).setValue(STUFE, ctx.getItemInHand().getOrDefault(Register.STUFE.get(), 1));
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity wer, ItemStack stack) {
        if (level.getBlockEntity(pos) instanceof MaschinenBE be && wer instanceof Player p) {
            be.me().besitzer(p);
        }
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation r) {
        return state.setValue(FACING, r.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror m) {
        return state.rotate(m.getRotation(state.getValue(FACING)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MaschinenBE(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> typ) {
        return level.isClientSide ? null : createTickerHelper(typ, Register.MASCHINENBE.get(), (l, p, s, be) -> be.tick());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        // Eimer füllen und leeren direkt an der Maschine
        if (level.getBlockEntity(pos) instanceof MaschinenBE be && FluidUtil.getFluidHandler(stack).isPresent()) {
            if (!level.isClientSide) {
                boolean ging = FluidUtil.interactWithFluidHandler(player, hand, be.fluidAussen());
                if (!ging) {
                    player.openMenu(be, pos);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MaschinenBE be) {
            player.openMenu(be, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private ItemStack alsItem(BlockState state, @Nullable BlockEntity be, @Nullable net.minecraft.core.HolderLookup.Provider p) {
        ItemStack stack = new ItemStack(this);
        if (state.getValue(STUFE) > 1) {
            stack.set(Register.STUFE.get(), state.getValue(STUFE));
        }
        if (p != null && be instanceof MaschinenBE m && !m.unberuehrt()) {
            net.minecraft.nbt.CompoundTag t = m.saveWithoutMetadata(p);
            t.remove("knoten");
            BlockEntity.addEntityType(t, be.getType());
            stack.set(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(t));
        }
        return stack;
    }

    /** Eine abgebaute Maschine behält Stufe, Inhalt und Einstellungen. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder b) {
        return List.of(alsItem(state, b.getOptionalParameter(LootContextParams.BLOCK_ENTITY), b.getLevel().registryAccess()));
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return alsItem(state, null, null);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof MaschinenBE be ? be.laeuft() ? 15 : 0 : 0;
    }

    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getVisualShape(BlockState s, BlockGetter l, BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    /** Nur im Client. Den Inhalt kennt leben.Regung. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource zufall) {
        io.github.stanis360.leerenwerk.leben.Regung.zeigen(state, level, pos, zufall);
    }
}
