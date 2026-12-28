package io.github.stanis360.lebendeswerk.logic;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Wo das Haus in der Welt steht. Der Grundstein liegt in der Türschwelle, {@code facing} zeigt von der Tür nach hinten. */
public record Body(BlockPos nest, Direction facing, Plan plan) {
    /** Rückgabe von {@link #chamberAt}, wenn ein Auge getroffen wurde. */
    public static final int FACE = -2;
    public static final int NONE = -1;

    public Body(BlockPos nest, Direction facing, int stage) {
        this(nest, facing, Plan.of(stage));
    }

    public int stage() {
        return plan.stage;
    }

    public BlockPos at(int x, int y, int d) {
        return nest.relative(facing, d).above(y).relative(facing.getClockWise(), x - Plan.STONE.x());
    }

    public BlockPos at(Plan.Spot spot) {
        return at(spot.x(), spot.y(), spot.d());
    }

    public Plan.Spot spot(BlockPos pos) {
        BlockPos off = pos.subtract(nest);
        Direction right = facing.getClockWise();
        return new Plan.Spot(off.getX() * right.getStepX() + off.getZ() * right.getStepZ() + Plan.STONE.x(), off.getY(), off.getX() * facing.getStepX() + off.getZ() * facing.getStepZ());
    }

    /** Welcher Raum zu diesem Block gehört. Nur der Platz in der Mitte und Möbel zählen, Wände gehören zu keinem Raum. */
    public int chamberAt(BlockPos pos) {
        Plan.Spot spot = spot(pos);
        Plan.Piece piece = plan.pieces.get(spot);
        if (piece == null) {
            return NONE;
        }
        int eyes = plan.stage == 1 ? 0 : Plan.PITCH;
        boolean face = spot.d() == 0 && spot.y() > eyes && spot.y() < eyes + Plan.PITCH && (spot.x() > 0 && spot.x() < 5 || spot.x() > 10 && spot.x() < 15);
        return face ? FACE : piece.chamber();
    }

    /** Die Türöffnung und die Stufe davor. Was hier liegt, wird gefressen. */
    public AABB mouth() {
        return AABB.encapsulatingFullBlocks(at(Plan.DOOR_LEFT, 0, -2), at(Plan.DOOR_RIGHT, 3, 0));
    }

    public Vec3 mouthCenter() {
        return AABB.encapsulatingFullBlocks(at(Plan.DOOR_LEFT, 3, -1), at(Plan.DOOR_RIGHT, 3, -1)).getCenter();
    }

    /** An der Vorderwand neben der Tür: hier stehen Kisten, aus denen das Haus frisst, und Wasser, das es trinkt. */
    public List<BlockPos> front() {
        return strip(-1);
    }

    /** An der Rückwand neben der Hintertür: hier stellt das Haus Fertiges ab. */
    public List<BlockPos> rear() {
        return strip(plan.back + 1);
    }

    private List<BlockPos> strip(int d) {
        List<BlockPos> out = new ArrayList<>();
        for (int y = 0; y < 2; y++) {
            for (int x = 3; x <= 12; x++) {
                if (!plan.pieces.containsKey(new Plan.Spot(x, y, d))) {
                    out.add(at(x, y, d));
                }
            }
        }
        return out;
    }

    public AABB bounds() {
        return AABB.encapsulatingFullBlocks(at(plan.min), at(plan.max));
    }
}
