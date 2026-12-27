package io.github.stanis360.leerenwerk.anlage;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;

/** Zieht Schrott an Bord, der durch die Leere treibt. */
public final class MagnetkranBE extends FoerderBE {
    public MagnetkranBE(BlockPos pos, BlockState state) {
        super("magnetkran", pos, state, 0, 18);
    }

    @Override
    protected int ticks() {
        return 60;
    }

    @Override
    protected int fe() {
        return 30;
    }

    @Override
    protected Map<Item, Double> chancen() {
        return Bohrplan.kranChancen();
    }
}
