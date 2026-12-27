package io.github.stanis360.zeitriss.block;

import io.github.stanis360.zeitriss.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Tut selbst nichts. So findet der Anker seine Säulen, ohne die Umgebung Block für Block abzusuchen. */
public final class StabilizerBlockEntity extends BlockEntity {
    public StabilizerBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.STABILIZER_ENTITY.get(), pos, state);
    }

    public int mark() {
        return getBlockState().getBlock() instanceof StabilizerBlock block ? block.mark : 1;
    }
}
