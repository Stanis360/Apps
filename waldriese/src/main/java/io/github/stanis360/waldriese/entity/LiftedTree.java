package io.github.stanis360.waldriese.entity;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Ein ausgerissener Baum auf dem Weg vom Boden in den Korb. Gibt es nur zum Ansehen. */
public final class LiftedTree {
    public final BlockPos base;
    public final Map<BlockPos, BlockState> blocks;
    public final int length;
    public int age;

    /** {@code blocks} zählt vom Fuß des Baums aus. */
    public LiftedTree(BlockPos base, Map<BlockPos, BlockState> blocks, int length) {
        this.base = base;
        this.blocks = blocks;
        this.length = length;
    }
}
