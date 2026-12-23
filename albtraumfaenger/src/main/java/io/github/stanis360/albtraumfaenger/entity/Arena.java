package io.github.stanis360.albtraumfaenger.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Findet den Boden, auf dem gekämpft wird. */
final class Arena {
    private static final int UP = 3;
    private static final int DOWN = 10;

    private Arena() {}

    /** Höhe des Bodens an dieser Stelle, {@code NaN} über dem Nichts. */
    static double ground(Level level, double x, double y, double z) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(x, y + UP, z).mutable();
        for (int i = 0; i < UP + DOWN; i++) {
            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
            boolean free = level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
            if (!shape.isEmpty() && free) {
                return pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
            }
            pos.move(0, -1, 0);
        }
        return Double.NaN;
    }
}
