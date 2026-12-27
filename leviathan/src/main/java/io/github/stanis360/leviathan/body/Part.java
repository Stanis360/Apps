package io.github.stanis360.leviathan.body;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Ein bewegliches Stück des Körpers. Alle Würfel stehen in Koordinaten der Ruhehaltung. */
public final class Part {
    public enum Move { STILL, SPINE, FLAP, PADDLE, SWAY, PULSE, NOD, FAN }

    /** Ein Platz für Erz. {@code order} sagt, wann er geerntet wird. */
    public record Node(int x, int y, int z, int order) {}

    public final int parent;
    public final float pivotX;
    public final float pivotY;
    public final float pivotZ;
    public final Move move;
    /** Je nach Bewegung: Seite oder Lage auf der Wirbelsäule. */
    public final float side;
    public final float amount;
    public final float phase;
    public final Map<Integer, Mat> voxels = new LinkedHashMap<>();
    public final List<Node> nodes = new ArrayList<>();

    Part(int parent, double x, double y, double z, Move move, double side, double amount, double phase) {
        this.parent = parent;
        pivotX = (float) x;
        pivotY = (float) y;
        pivotZ = (float) z;
        this.move = move;
        this.side = (float) side;
        this.amount = (float) amount;
        this.phase = (float) phase;
    }

    public static int pack(int x, int y, int z) {
        return x + 128 << 16 | y + 128 << 8 | z + 128;
    }

    public static int x(int packed) {
        return (packed >> 16) - 128;
    }

    public static int y(int packed) {
        return (packed >> 8 & 255) - 128;
    }

    public static int z(int packed) {
        return (packed & 255) - 128;
    }
}
