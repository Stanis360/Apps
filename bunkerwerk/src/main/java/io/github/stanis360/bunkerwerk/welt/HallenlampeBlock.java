package io.github.stanis360.bunkerwerk.welt;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Wandlampe neben der Tür: rot, solange die Halle zu ist, dann grün. */
public final class HallenlampeBlock extends Block {
    static final DirectionProperty SEITE = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty OFFEN = BooleanProperty.create("offen");
    private static final Map<Direction, VoxelShape> FORM = Map.of(Direction.NORTH, box(4, 3, 11, 12, 13, 16), Direction.SOUTH, box(4, 3, 0, 12, 13, 5),
            Direction.WEST, box(11, 3, 4, 16, 13, 12), Direction.EAST, box(0, 3, 4, 5, 13, 12));

    public HallenlampeBlock(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(SEITE, Direction.NORTH).setValue(OFFEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(SEITE, OFFEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(SEITE, c.getClickedFace().getAxis().isHorizontal() ? c.getClickedFace() : c.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return FORM.get(s.getValue(SEITE));
    }
}
