package io.github.stanis360.bunkerwerk.zentrale;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Ein Stück Bildwand. Der Rahmen sitzt nur dort, wo die Wand aufhört. */
public final class GrossbildschirmBlock extends ZentralenBlock {
    public static final BooleanProperty LINKS = BooleanProperty.create("links");
    public static final BooleanProperty RECHTS = BooleanProperty.create("rechts");
    public static final BooleanProperty OBEN = BooleanProperty.create("oben");
    public static final BooleanProperty UNTEN = BooleanProperty.create("unten");
    private static final Map<Direction, VoxelShape> FORM = Map.of(Direction.NORTH, box(0, 0, 12, 16, 16, 16), Direction.SOUTH, box(0, 0, 0, 16, 16, 4),
            Direction.WEST, box(12, 0, 0, 16, 16, 16), Direction.EAST, box(0, 0, 0, 4, 16, 16));

    public GrossbildschirmBlock(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(LINKS, true).setValue(RECHTS, true).setValue(OBEN, true).setValue(UNTEN, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(LINKS, RECHTS, OBEN, UNTEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        // An eine vorhandene Bildwand angesetzt übernimmt er deren Richtung
        BlockState an = c.getLevel().getBlockState(c.getClickedPos().relative(c.getClickedFace().getOpposite()));
        if (an.is(this) && c.getClickedFace().getAxis() != an.getValue(SEITE).getAxis()) {
            return defaultBlockState().setValue(SEITE, an.getValue(SEITE));
        }
        return c.getClickedFace().getAxis().isHorizontal() ? defaultBlockState().setValue(SEITE, c.getClickedFace()) : super.getStateForPlacement(c);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return FORM.get(s.getValue(SEITE));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
        return new GrossbildschirmBE(pos, s);
    }

    @Override
    protected void neighborChanged(BlockState s, Level l, BlockPos pos, Block b, BlockPos von, boolean m) {
        super.neighborChanged(s, l, pos, b, von, m);
        if (!l.isClientSide && l.getBlockEntity(pos) instanceof GrossbildschirmBE be) {
            be.wandPruefen();
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack s, BlockState st, Level l, BlockPos pos, Player p, InteractionHand h, BlockHitResult hit) {
        // Mit Blöcken in der Hand will man meistens weiterbauen
        if (s.isEmpty() || h != InteractionHand.MAIN_HAND || s.getItem() instanceof BlockItem b && b.getBlock() == this) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (p instanceof ServerPlayer sp && l.getBlockEntity(pos) instanceof GrossbildschirmBE be) {
            be.wareZeigen(sp, s);
        }
        return ItemInteractionResult.sidedSuccess(l.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
        if (p.getMainHandItem().is(asItem())) {
            return InteractionResult.PASS;
        }
        if (p instanceof ServerPlayer sp && l.getBlockEntity(pos) instanceof GrossbildschirmBE be) {
            be.weiter(sp, p.isShiftKeyDown() ? -1 : 1);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
}
