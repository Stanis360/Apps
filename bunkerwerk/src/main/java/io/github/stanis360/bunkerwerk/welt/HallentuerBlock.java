package io.github.stanis360.bunkerwerk.welt;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Schiebetür, 5 breit und 4 hoch, mit einem Rahmen links, rechts und oben. */
public final class HallentuerBlock extends AnnahmeBlock {
    static final IntegerProperty X = IntegerProperty.create("spalte", 0, 6);
    static final IntegerProperty Y = IntegerProperty.create("zeile", 0, 4);
    private static final Map<Direction.Axis, VoxelShape> FLUEGEL = Map.of(Direction.Axis.Z, box(0, 0, 4, 16, 16, 12), Direction.Axis.X, box(4, 0, 0, 12, 16, 16));

    public HallentuerBlock(Properties p) {
        super(p, X, Y, 3, 4);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(SEITE, X, Y);
    }

    @Override
    boolean durchgang(int x, int y) {
        return x > 0 && x < 6 && y < 4;
    }

    @Override
    int breite() {
        return 7;
    }

    @Override
    int hoehe() {
        return 5;
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return durchgang(s.getValue(X), s.getValue(Y)) ? FLUEGEL.get(s.getValue(SEITE).getAxis()) : Shapes.block();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos p, BlockState s) {
        return istKern(s) ? new HallentuerBE(p, s) : null;
    }
}
