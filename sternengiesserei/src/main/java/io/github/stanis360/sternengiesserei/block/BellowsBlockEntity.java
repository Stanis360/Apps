package io.github.stanis360.sternengiesserei.block;

import io.github.stanis360.sternengiesserei.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Hat keine Daten, gibt dem Renderer nur einen Platz. */
public final class BellowsBlockEntity extends BlockEntity {
    public BellowsBlockEntity(BlockPos pos, BlockState state) {
        super(Content.BELLOWS_ENTITY.get(), pos, state);
    }

    /** Ob der Tiegel dahinter gerade schmilzt. */
    public boolean pumping() {
        CrucibleBlockEntity crucible = level == null ? null
                : Crucibles.at(level, worldPosition.relative(getBlockState().getValue(BellowsBlock.FACING).getOpposite()));
        return crucible != null && crucible.working();
    }
}
