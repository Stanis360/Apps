package io.github.stanis360.bunkerwerk.anlage;

import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.item.AusbauItem;
import io.github.stanis360.bunkerwerk.maschine.MaschinenBlock;
import io.github.stanis360.bunkerwerk.me.WerksBE;
import java.util.List;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;

/** Der Kern einer Anlage. Große Anlagen haben ringsum {@link AnlagenteilBlock Füllblöcke}, Akku und Tank sind nur dieser eine Block. */
public final class AnlagenBlock extends Block implements EntityBlock {
    public static final DirectionProperty SEITE = MaschinenBlock.SEITE;
    public static final BooleanProperty AN = MaschinenBlock.AN;
    public final String id;
    public final boolean gross;
    private final BiFunction<BlockPos, BlockState, AnlagenBE> bau;

    public AnlagenBlock(String id, boolean gross, BiFunction<BlockPos, BlockState, AnlagenBE> bau, Properties p) {
        super(p);
        this.id = id;
        this.gross = gross;
        this.bau = bau;
        registerDefaultState(defaultBlockState().setValue(SEITE, Direction.NORTH).setValue(AN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(SEITE, AN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(SEITE, c.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState s, Rotation r) {
        return s.setValue(SEITE, r.rotate(s.getValue(SEITE)));
    }

    @Override
    protected BlockState mirror(BlockState s, Mirror m) {
        return rotate(s, m.getRotation(s.getValue(SEITE)));
    }

    /** Die Form der Zelle {@code v} neben dem Kern, aus dem Modell abgelesen. */
    VoxelShape form(BlockState s, Vec3i v) {
        return Formen.von(id, s.getValue(SEITE), v);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return form(s, Vec3i.ZERO);
    }

    @Override
    protected float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) {
        return 1;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) {
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
        return bau.apply(pos, s);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        return l.isClientSide ? null : (level, pos, state, be) -> ((WerksBE) be).arbeiten();
    }

    @Override
    public void setPlacedBy(Level l, BlockPos pos, BlockState s, LivingEntity wer, ItemStack stapel) {
        if (l.isClientSide) {
            return;
        }
        if (gross) {
            Anlagen.teileSetzen(l, pos);
        }
        if (l.getBlockEntity(pos) instanceof AnlagenBE be) {
            be.stufe(stapel.getOrDefault(Register.STUFE.get(), 1));
            CustomData d = stapel.get(DataComponents.CUSTOM_DATA);
            if (d != null) {
                be.auspacken(d.copyTag(), l.registryAccess());
            }
            if (wer instanceof Player p) {
                be.besitzer(p);
            }
        }
    }

    static ItemInteractionResult benutzen(ItemStack s, Level l, AnlagenBE be, Player p, InteractionHand h) {
        if (be.fluide() != null && FluidUtil.getFluidHandler(s.copyWithCount(1)).isPresent()) {
            if (l.isClientSide || FluidUtil.interactWithFluidHandler(p, h, be.vonHand())) {
                return ItemInteractionResult.sidedSuccess(l.isClientSide);
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    static InteractionResult oeffnen(Level l, AnlagenBE be, Player p) {
        if (p instanceof ServerPlayer sp) {
            be.oeffnen(sp);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack s, BlockState st, Level l, BlockPos pos, Player p, InteractionHand h, BlockHitResult hit) {
        if (s.getItem() instanceof AusbauItem) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        return l.getBlockEntity(pos) instanceof AnlagenBE be ? benutzen(s, l, be, p, h) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
        return l.getBlockEntity(pos) instanceof AnlagenBE be ? oeffnen(l, be, p) : InteractionResult.PASS;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState s, LootParams.Builder b) {
        List<ItemStack> l = super.getDrops(s, b);
        if (b.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof AnlagenBE be) {
            CompoundTag t = be.einpacken(b.getLevel().registryAccess());
            for (ItemStack i : l) {
                if (i.is(asItem())) {
                    if (be.stufe() > 1) {
                        i.set(Register.STUFE.get(), be.stufe());
                    }
                    if (!t.isEmpty()) {
                        i.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
                    }
                }
            }
        }
        return l;
    }

    @Override
    protected void onRemove(BlockState s, Level l, BlockPos pos, BlockState neu, boolean m) {
        boolean weg = !s.is(neu.getBlock());
        if (weg && l.getBlockEntity(pos) instanceof AnlagenBE be) {
            for (ItemStack i : be.inhalt()) {
                ItemStack rest = i.copy();
                while (!rest.isEmpty()) {
                    popResource(l, pos, rest.split(rest.getMaxStackSize()));
                }
            }
        }
        super.onRemove(s, l, pos, neu, m);
        if (weg && gross && !l.isClientSide) {
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                BlockState t = l.getBlockState(p);
                if (t.getBlock() instanceof AnlagenteilBlock && Anlagen.kernPos(t, p).equals(pos)) {
                    l.setBlock(p, Blocks.AIR.defaultBlockState(), UPDATE_ALL);
                }
            }
        }
    }
}
