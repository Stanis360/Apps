package io.github.stanis360.ameisenstaat.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/** Was Nest und Ameisenglas gemeinsam haben: eine Vorderseite und ein Rahmen, der nur außen um die Wand läuft. */
public final class GlassShape {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty UP = BooleanProperty.create("up");
    public static final BooleanProperty DOWN = BooleanProperty.create("down");
    /** Von vorne gesehen. */
    public static final BooleanProperty LEFT = BooleanProperty.create("left");
    public static final BooleanProperty RIGHT = BooleanProperty.create("right");

    private GlassShape() {}

    static void add(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, UP, DOWN, LEFT, RIGHT);
    }

    static BlockState start(BlockState state) {
        return state.setValue(FACING, Direction.NORTH).setValue(UP, false).setValue(DOWN, false).setValue(LEFT, false).setValue(RIGHT, false);
    }

    public static boolean isWall(BlockState state) {
        return state.getBlock() instanceof AntGlassBlock || state.getBlock() instanceof NestBlock;
    }

    /** Die Richtung, die für jemanden vor dem Glas rechts ist. */
    public static Direction right(Direction facing) {
        return facing.getCounterClockWise();
    }

    static BlockState place(BlockState state, BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        // Wer an eine Wand anbaut, will sie fortsetzen, egal von wo aus geklickt wird.
        BlockPos clicked = context.getClickedPos().relative(context.getClickedFace().getOpposite());
        BlockState against = context.getLevel().getBlockState(clicked);
        if (isWall(against) && context.getClickedFace() != against.getValue(FACING)) {
            facing = against.getValue(FACING);
        }
        return connect(state.setValue(FACING, facing), context.getLevel(), context.getClickedPos());
    }

    static BlockState connect(BlockState state, BlockGetter level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        Direction right = right(facing);
        return state.setValue(UP, joins(level, pos.above(), facing)).setValue(DOWN, joins(level, pos.below(), facing))
                .setValue(LEFT, joins(level, pos.relative(right.getOpposite()), facing)).setValue(RIGHT, joins(level, pos.relative(right), facing));
    }

    static boolean joins(BlockGetter level, BlockPos pos, Direction facing) {
        BlockState state = level.getBlockState(pos);
        return isWall(state) && state.getValue(FACING) == facing;
    }
}
