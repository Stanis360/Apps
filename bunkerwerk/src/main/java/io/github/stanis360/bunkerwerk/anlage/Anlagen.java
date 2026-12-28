package io.github.stanis360.bunkerwerk.anlage;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/** Die elf großen Anlagen. */
public final class Anlagen {
    private Anlagen() {}

    /** Das Gerät an dieser Stelle. Bei großen Anlagen führt jeder der 27 Blöcke zum Kern. */
    @Nullable
    public static BlockEntity kern(BlockGetter l, BlockPos p) {
        return l.getBlockEntity(p);
    }
}
