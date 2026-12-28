package io.github.stanis360.bunkerwerk.maschine;

import io.github.stanis360.bunkerwerk.Inhalt;
import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.item.AusbauItem;
import io.github.stanis360.bunkerwerk.me.WerksBE;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidUtil;

public final class MaschinenBlock extends Block implements EntityBlock {
    public static final DirectionProperty SEITE = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty AN = BooleanProperty.create("an");
    public final Inhalt.Maschine art;

    public MaschinenBlock(Inhalt.Maschine art, Properties p) {
        super(p);
        this.art = art;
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

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
        return new MaschinenBE(pos, s);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        return l.isClientSide ? null : (level, pos, state, be) -> ((WerksBE) be).arbeiten();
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
    public void setPlacedBy(Level l, BlockPos pos, BlockState s, LivingEntity wer, ItemStack stapel) {
        if (!l.isClientSide && l.getBlockEntity(pos) instanceof MaschinenBE be) {
            be.stufe(stapel.getOrDefault(Register.STUFE.get(), 1));
            if (wer instanceof Player p) {
                be.besitzer(p);
            }
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack s, BlockState st, Level l, BlockPos pos, Player p, InteractionHand h, BlockHitResult hit) {
        if (s.getItem() instanceof AusbauItem) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (l.getBlockEntity(pos) instanceof MaschinenBE be && FluidUtil.getFluidHandler(s.copyWithCount(1)).isPresent()) {
            if (l.isClientSide || FluidUtil.interactWithFluidHandler(p, h, be.tanks)) {
                return ItemInteractionResult.sidedSuccess(l.isClientSide);
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
        if (p instanceof ServerPlayer sp && l.getBlockEntity(pos) instanceof WerksBE be) {
            be.oeffnen(sp);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState s, LootParams.Builder b) {
        List<ItemStack> l = super.getDrops(s, b);
        if (b.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MaschinenBE be && be.stufe() > 1) {
            l.stream().filter(i -> i.is(asItem())).forEach(i -> i.set(Register.STUFE.get(), be.stufe()));
        }
        return l;
    }

    @Override
    protected void onRemove(BlockState s, Level l, BlockPos pos, BlockState neu, boolean m) {
        if (!s.is(neu.getBlock()) && l.getBlockEntity(pos) instanceof MaschinenBE be) {
            for (ItemStack i : be.inhalt()) {
                while (!i.isEmpty()) {
                    popResource(l, pos, i.split(i.getMaxStackSize()));
                }
            }
        }
        super.onRemove(s, l, pos, neu, m);
    }
}
