package io.github.stanis360.lebendeswerk.logic;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Wo der Körper im Raum steht. Das Nest liegt hinten unten in der Mitte, von dort wächst das Werk in Blickrichtung und nach oben.
 * Darunter bleibt eine Kammerhöhe frei für die Beine.
 */
public record Body(BlockPos nest, Direction facing, int stage, boolean small) {
    /** Rückgabe von {@link #chamberAt}, wenn der Kopf getroffen wurde. */
    public static final int HEAD = -2;
    public static final int NONE = -1;

    public int scale() {
        return WorkMath.scale(stage, small);
    }

    public int columns() {
        return WorkMath.columns(stage);
    }

    public int rows() {
        return WorkMath.rows(stage);
    }

    /** Breite in Blöcken, immer ungerade. */
    public int width() {
        return scale() == 1 ? 1 : 3;
    }

    public BlockPos at(int forward, int up, int right) {
        return nest.relative(facing, forward).above(up).relative(facing.getClockWise(), right);
    }

    public List<BlockPos> blocks() {
        List<BlockPos> out = new ArrayList<>();
        int s = scale();
        int side = width() / 2;
        for (int r = -side; r <= side; r++) {
            for (int f = 0; f < columns() * s; f++) {
                for (int u = 0; u < rows() * s; u++) {
                    out.add(at(f, s + u, r));
                }
            }
            for (int f = 0; f < s; f++) {
                for (int u = 0; u < s; u++) {
                    out.add(at(columns() * s + f, rows() * s + u, r));
                }
            }
        }
        return out;
    }

    /** Welche Kammer an dieser Stelle liegt. {@code point} liegt auf der Oberfläche eines Körperblocks {@code block}. */
    public int chamberAt(BlockPos block, Vec3 point) {
        // Ein Stück in den Block hinein, damit die Oberfläche zum richtigen Block zählt.
        Vec3 in = point.lerp(block.getCenter(), 0.01);
        Direction.Axis axis = facing.getAxis();
        double f = (axis.choose(in.x, 0, in.z) - axis.choose(nest.getX() + 0.5, 0, nest.getZ() + 0.5)) * facing.getAxisDirection().getStep() + 0.5;
        double u = in.y - nest.getY() - scale();
        int column = (int) Math.floor(f / scale());
        int row = (int) Math.floor(u / scale());
        if (column == columns()) {
            return HEAD;
        }
        return column < 0 || column > columns() || row < 0 || row >= rows() ? NONE : WorkMath.chamber(column, row);
    }

    /** Der Raum vor dem Maul, aus dem das Werk frisst und trinkt. */
    public AABB mouth() {
        int s = scale();
        int side = width() / 2;
        int front = (columns() + 1) * s;
        return AABB.encapsulatingFullBlocks(at(front, rows() * s - 1, -side), at(front + s - 1, (rows() + 1) * s - 1, side));
    }

    public Vec3 mouthCenter() {
        return mouth().getCenter();
    }

    public AABB bounds() {
        int s = scale();
        return AABB.encapsulatingFullBlocks(at(-2 * s, 0, -width()), at((columns() + 3) * s, (rows() + 2) * s, width()));
    }
}
