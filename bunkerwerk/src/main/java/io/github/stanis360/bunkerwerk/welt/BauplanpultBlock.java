package io.github.stanis360.bunkerwerk.welt;

import io.github.stanis360.bunkerwerk.Inhalt;
import io.github.stanis360.bunkerwerk.Register;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Gibt den Bauplan seiner Halle heraus, so oft man ihn verliert. */
public final class BauplanpultBlock extends Block {
    static final DirectionProperty SEITE = BlockStateProperties.HORIZONTAL_FACING;
    /** Platz der Halle in {@link Inhalt#HALLEN}. */
    public static final IntegerProperty HALLE = IntegerProperty.create("halle", 0, 8);
    private static final VoxelShape FORM = box(1, 0, 1, 15, 15, 15);

    public BauplanpultBlock(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(SEITE, Direction.NORTH).setValue(HALLE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(SEITE, HALLE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(SEITE, c.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return FORM;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
        if (!l.isClientSide) {
            String halle = Inhalt.HALLEN.get(s.getValue(HALLE)).id();
            ItemStack plan = new ItemStack(Register.ITEM.get("bauplan_" + halle).get());
            if (p.getInventory().contains(plan) || p.containerMenu.getCarried().is(plan.getItem())) {
                p.displayClientMessage(Component.translatable("text.bunkerwerk.pult.schon"), true);
            } else {
                l.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1, 0.9f);
                p.displayClientMessage(Component.translatable("text.bunkerwerk.pult.da", plan.getHoverName()), true);
                p.getInventory().placeItemBackInInventory(plan);
            }
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
}
