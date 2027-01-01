package io.github.stanis360.bunkerwerk.welt;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Unzerstörbare Wand, wahlweise mit einem Streifen in der Farbe einer Halle. */
public final class PanzerbetonBlock extends Block {
    /** 0 ohne Streifen, sonst Platz der Halle ab 1. */
    public static final IntegerProperty STREIFEN = IntegerProperty.create("streifen", 0, 9);

    public PanzerbetonBlock(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(STREIFEN, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(STREIFEN);
    }
}
