package io.github.stanis360.bunkerwerk.welt;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Das runde Tor am Ende des Gangs: 11 mal 11 Blöcke, der Durchgang ist ein Kreis mit 9 Blöcken Durchmesser. */
public final class TorBlock extends AnnahmeBlock {
    static final IntegerProperty X = IntegerProperty.create("spalte", 0, 10);
    static final IntegerProperty Y = IntegerProperty.create("zeile", 0, 10);

    public TorBlock(Properties p) {
        super(p, X, Y, 5, 10);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(SEITE, X, Y);
    }

    static boolean imKreis(int dx, int dy) {
        return dx * dx + dy * dy <= 20;
    }

    @Override
    boolean durchgang(int x, int y) {
        return imKreis(x - 5, y - 5);
    }

    @Override
    int breite() {
        return 11;
    }

    @Override
    int hoehe() {
        return 11;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos p, BlockState s) {
        return istKern(s) ? new TorBE(p, s) : null;
    }
}
