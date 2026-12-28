package io.github.stanis360.leerenwerk.versand;

import io.github.stanis360.leerenwerk.anlage.AnlagenBE;
import io.github.stanis360.leerenwerk.anlage.AnlagenMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Die letzte Belohnung: Strom ohne Ende. */
public final class SternenherzBE extends AnlagenBE {
    private static final int VOLL = 2_000_000_000;

    public SternenherzBE(BlockPos pos, BlockState state) {
        super("sternenherz", pos, state, new Mass(0, 0, 0, 0, 0, false, true));
    }

    @Override
    protected long stromPlatz() {
        return VOLL;
    }

    @Override
    protected boolean arbeiten() {
        strom.dazu(VOLL - strom.getEnergyStored(), false);
        lage = "laeuft";
        return true;
    }

    @Override
    public void faecher(AnlagenMenu m) {}
}
