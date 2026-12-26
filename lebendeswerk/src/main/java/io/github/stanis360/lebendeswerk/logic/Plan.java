package io.github.stanis360.lebendeswerk.logic;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Der Bauplan des Hauses für eine Größe. Kennt nichts von Minecraft. x zählt von links nach rechts, wenn man vor der Tür steht,
 * y nach oben, d von der Vorderwand nach hinten. Ein Raum ist innen 4 × 4 × 4, dazwischen liegt je ein Block Wand.
 */
public final class Plan {
    public enum Look { DARK, WHITE, BLACK, STONE, FLOOR, LAMP, GREEN, GLASS, SMOKED, STEP, ROOM }

    public enum Side { BACK, FRONT, LEFT, RIGHT }

    /** {@code chamber} gilt nur für ROOM, {@code side} und {@code top} nur für STEP: die hohe Seite und ob die Stufe unter der Decke hängt. */
    public record Piece(Look look, int chamber, Side side, boolean top) {}

    public record Spot(int x, int y, int d) {}

    public static final int PITCH = 5;
    /** Der Grundstein liegt in der Türschwelle. */
    public static final Spot STONE = new Spot(7, 0, 0);
    public static final int DOOR_LEFT = 6;
    public static final int DOOR_RIGHT = 9;

    private static final Plan[] PLANS = new Plan[WorkMath.MAX_STAGE];

    public final Map<Spot, Piece> pieces = new LinkedHashMap<>();
    /** Platz, der beim Bauen frei sein muss und in dem man später herumläuft. */
    public final Set<Spot> hollow = new HashSet<>();
    public final Spot min;
    public final Spot max;
    /** Die Rückwand. */
    public final int back;
    private final int stage;

    public static synchronized Plan of(int stage) {
        Plan plan = PLANS[stage - 1];
        if (plan == null) {
            plan = PLANS[stage - 1] = new Plan(stage);
        }
        return plan;
    }

    private Plan(int stage) {
        this.stage = stage;
        back = (stage >= 3 ? 3 : 2) * PITCH;
        for (int c = 0; c < WorkMath.CHAMBERS; c++) {
            if (WorkMath.open(stage, c)) {
                slabs(c);
            }
        }
        for (int c = 0; c < WorkMath.CHAMBERS; c++) {
            if (WorkMath.open(stage, c)) {
                walls(WorkMath.floor(c), WorkMath.row(c), WorkMath.column(c));
            }
        }
        roofs();
        if (stage >= 2) {
            tower();
        }
        doors();
        for (int c = 0; c < WorkMath.CHAMBERS; c++) {
            if (WorkMath.open(stage, c)) {
                int x = WorkMath.column(c) * PITCH + 2;
                int y = WorkMath.floor(c) * PITCH + 1;
                int d = WorkMath.row(c) * PITCH + 2;
                Piece spot = new Piece(Look.ROOM, c, Side.BACK, false);
                for (int i = 0; i < 8; i++) {
                    put(x + (i & 1), y + (i >> 1 & 1), d + (i >> 2), spot);
                }
            }
        }
        pieces.remove(STONE);
        int[] a = {99, 99, 99};
        int[] b = {-99, -99, -99};
        for (Spot s : pieces.keySet()) {
            a = new int[] {Math.min(a[0], s.x), Math.min(a[1], s.y), Math.min(a[2], s.d)};
            b = new int[] {Math.max(b[0], s.x), Math.max(b[1], s.y), Math.max(b[2], s.d)};
        }
        min = new Spot(a[0], a[1], a[2]);
        max = new Spot(b[0], b[1], b[2]);
    }

    // ---------------------------------------------------------------- Werkzeug

    private void put(int x, int y, int d, Piece piece) {
        Spot spot = new Spot(x, y, d);
        pieces.put(spot, piece);
        hollow.remove(spot);
    }

    private void put(int x, int y, int d, Look look) {
        put(x, y, d, new Piece(look, -1, Side.BACK, false));
    }

    private void step(int x, int y, int d, Side side, boolean top) {
        put(x, y, d, new Piece(Look.STEP, -1, side, top));
    }

    private void box(int x0, int y0, int d0, int x1, int y1, int d1, Look look) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int d = d0; d <= d1; d++) {
                    put(x, y, d, look);
                }
            }
        }
    }

    private void clear(int x0, int y0, int d0, int x1, int y1, int d1) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int d = d0; d <= d1; d++) {
                    Spot spot = new Spot(x, y, d);
                    pieces.remove(spot);
                    hollow.add(spot);
                }
            }
        }
    }

    private boolean open(int floor, int row, int column) {
        return WorkMath.open(stage, floor, row, column);
    }

    // ---------------------------------------------------------------- Räume

    private void slabs(int chamber) {
        int x = WorkMath.column(chamber) * PITCH;
        int y = WorkMath.floor(chamber) * PITCH;
        int d = WorkMath.row(chamber) * PITCH;
        box(x, y, d, x + PITCH, y, d + PITCH, y == 0 ? Look.STONE : Look.FLOOR);
        box(x, y + PITCH, d, x + PITCH, y + PITCH, d + PITCH, Look.FLOOR);
        for (int h = y == 0 ? 1 : 0; h < 2; h++) {
            put(x + 1, y + h * PITCH, d + 1, Look.LAMP);
            put(x + 4, y + h * PITCH, d + 4, Look.LAMP);
        }
        clear(x + 1, y + 1, d + 1, x + 4, y + 4, d + 4);
    }

    private static Look outside(int floor) {
        return floor == 0 ? Look.DARK : floor == 1 ? Look.WHITE : Look.BLACK;
    }

    private void walls(int f, int r, int c) {
        int x0 = c * PITCH;
        int y0 = f * PITCH + 1;
        int d0 = r * PITCH;
        for (int i = 0; i < 4; i++) {
            int dc = i & 1;
            int dr = i >> 1;
            // Ein Pfeiler mitten im Haus ist innen weiß.
            boolean inner = open(f, r + dr - 1, c + dc - 1) && open(f, r + dr - 1, c + dc) && open(f, r + dr, c + dc - 1) && open(f, r + dr, c + dc);
            box(x0 + dc * PITCH, y0, d0 + dr * PITCH, x0 + dc * PITCH, y0 + 3, d0 + dr * PITCH, inner ? Look.WHITE : outside(f));
        }
        for (Side side : Side.values()) {
            int nr = r + (side == Side.BACK ? 1 : side == Side.FRONT ? -1 : 0);
            int nc = c + (side == Side.LEFT ? -1 : side == Side.RIGHT ? 1 : 0);
            boolean across = side == Side.BACK || side == Side.FRONT;
            for (int i = 1; i <= 4; i++) {
                int x = across ? x0 + i : side == Side.LEFT ? x0 : x0 + PITCH;
                int d = across ? side == Side.FRONT ? d0 : d0 + PITCH : d0 + i;
                if (open(f, nr, nc)) {
                    arch(x, y0, d, i, across);
                } else {
                    for (int y = 0; y < 4; y++) {
                        put(x, y0 + y, d, window(f, c, side, i, y) ? f == 2 ? Look.SMOKED : Look.GLASS : outside(f));
                    }
                }
            }
        }
    }

    /** Ein Bogen zum Nachbarraum: oben zu, in den Ecken eine umgedrehte Stufe. */
    private void arch(int x, int y0, int d, int i, boolean across) {
        clear(x, y0, d, x, y0 + 2, d);
        put(x, y0 + 3, d, Look.WHITE);
        if (i == 1 || i == 4) {
            step(x, y0 + 2, d, across ? i == 1 ? Side.LEFT : Side.RIGHT : i == 1 ? Side.FRONT : Side.BACK, true);
        }
    }

    private boolean window(int f, int c, Side side, int i, int y) {
        boolean middle = i == 2 || i == 3;
        boolean low = y == 1 || y == 2;
        if (f == 2) {
            return true;
        }
        if (side == Side.FRONT) {
            // Wo die Augen sitzen, bleibt die Wand zu.
            return f == 1 ? c % 2 == 1 : c == 3 || stage > 1 && low && middle;
        }
        return f == 0 ? low : middle;
    }

    // ---------------------------------------------------------------- Dächer, Rahmen, Treppenturm

    private void roofs() {
        int right = 3 * PITCH;
        if (stage == 1) {
            rim(-1, PITCH, -2, right + 1, back + 1, 0, right, 0, back);
            garden(0, PITCH + 1, 0, right, back);
            return;
        }
        if (stage >= 3) {
            // Der Anbau rechts trägt eine Terrasse, in der Residenz ein Stockwerk höher.
            int x = right + PITCH;
            int y = stage == 5 ? 2 * PITCH : PITCH;
            box(right + 1, y, 0, x, y, back, Look.BLACK);
            box(x + 1, y, -1, x + 1, y, back + 1, Look.BLACK);
            box(right + 1, y, -1, x, y, -1, Look.BLACK);
            box(right + 1, y, back + 1, x, y, back + 1, Look.BLACK);
            lamps(right, y, back);
            fence(right + 1, y + 1, 0, x, back, false);
            clear(right, y + 1, 7, right, y + 3, 8);
        }
        if (stage == 3) {
            // Hinten auf dem Erdgeschoss liegt ein Garten.
            garden(0, PITCH + 1, 2 * PITCH + 1, right, back);
        }
        int depth = stage >= 4 ? back : 2 * PITCH;
        // Der weiße Rahmen um das Gesicht
        for (int d = -2; d < 0; d++) {
            box(-1, PITCH, d, right + 1, PITCH, d, Look.WHITE);
            box(-1, 2 * PITCH, d, right + 1, 2 * PITCH, d, Look.WHITE);
            box(-1, PITCH, d, -1, 2 * PITCH, d, Look.WHITE);
            box(right + 1, PITCH, d, right + 1, 2 * PITCH, d, Look.WHITE);
        }
        if (stage < 4) {
            rim(0, 2 * PITCH, 0, right + 1, depth + 1, 0, right, 0, depth);
            garden(0, 2 * PITCH + 1, 0, right, depth);
            return;
        }
        if (stage == 5) {
            rim(0, 3 * PITCH, -1, right + 1, back + 1, 0, right, 0, back);
            garden(0, 3 * PITCH + 1, 0, right, back);
            return;
        }
        fence(0, 2 * PITCH + 1, -2, right, PITCH - 1, true);
        box(10, 2 * PITCH + 1, 0, 14, 2 * PITCH + 1, 1, Look.GREEN);
        clear(7, 2 * PITCH + 1, PITCH, 8, 2 * PITCH + 3, PITCH);
        rim(0, 3 * PITCH, PITCH - 1, right + 1, back + 1, 0, right, PITCH, back);
        garden(0, 3 * PITCH + 1, PITCH, right, back);
    }

    /** Schwarze Dachkante, die über die Wände hinausragt. */
    private void rim(int x0, int y, int d0, int x1, int d1, int inX0, int inX1, int inD0, int inD1) {
        for (int x = x0; x <= x1; x++) {
            for (int d = d0; d <= d1; d++) {
                boolean covered = x > inX0 && x < inX1 && d > inD0 && d < inD1;
                if (!covered) {
                    put(x, y, d, Look.BLACK);
                }
            }
        }
    }

    private void garden(int x0, int y, int d0, int x1, int d1) {
        box(x0, y, d0, x1, y, d1, Look.BLACK);
        box(x0 + 1, y, d0 + 1, x1 - 1, y, d1 - 1, Look.GREEN);
    }

    private void lamps(int x, int y, int depth) {
        for (int d = 0; d < depth; d += PITCH) {
            put(x + 1, y, d + 1, Look.LAMP);
            put(x + 4, y, d + 4, Look.LAMP);
        }
    }

    /** Ein Geländer aus Glas vorn und rechts, auf Wunsch ohne Rückseite. */
    private void fence(int x0, int y, int d0, int x1, int d1, boolean frontOnly) {
        box(x0, y, d0, x1, y, d0, Look.GLASS);
        if (frontOnly) {
            box(x1, y, d0, x1, y, d1, Look.GLASS);
            box(x0, y, d0, x0, y, 0, Look.GLASS);
        } else {
            box(x1, y, d0, x1, y, d1, Look.GLASS);
            box(x0, y, d1, x1, y, d1, Look.GLASS);
        }
    }

    /** Links neben dem Haus: eine Treppe nach hinten hinauf, ab der Villa eine zweite wieder nach vorn. */
    private void tower() {
        int top = (stage >= 4 ? 3 : 2) * PITCH;
        int depth = 2 * PITCH;
        box(-5, 0, 0, -1, 0, depth, Look.STONE);
        clear(-4, 1, 1, -1, top - 1, depth - 1);
        box(-5, 1, 0, -5, top - 1, depth, Look.DARK);
        box(-5, 1, 0, -1, top - 1, 0, Look.DARK);
        box(-5, 1, depth, -1, top - 1, depth, Look.DARK);
        box(-4, 1, 0, -2, top - 2, 0, Look.SMOKED);
        box(-5, 2, 3, -5, top - 2, 7, Look.SMOKED);
        box(-5, top, 0, -1, top, depth, Look.BLACK);
        put(-3, top, 5, Look.LAMP);
        put(-3, 0, 2, Look.LAMP);
        for (int i = 0; i < PITCH; i++) {
            for (int k = 0; k < 2; k++) {
                step(-4 + k, 1 + i, 3 + i, Side.BACK, false);
                if (stage >= 4) {
                    step(-2 + k, PITCH + 1 + i, 7 - i, Side.FRONT, false);
                }
            }
        }
        box(-4, PITCH, 8, -1, PITCH, 9, Look.FLOOR);
        put(-1, PITCH, 9, Look.LAMP);
        clear(0, 1, 1, 0, 3, 2);
        clear(0, PITCH + 1, 8, 0, PITCH + 3, 9);
        if (stage >= 4) {
            if (stage == 4) {
                // Neben der Terrasse bekommt der Turm eine eigene Wand mit Tür.
                box(0, 2 * PITCH + 1, 0, 0, top - 1, PITCH - 1, Look.DARK);
                box(0, top, 0, 0, top, PITCH - 1, Look.BLACK);
            }
            clear(0, 2 * PITCH + 1, 1, 0, 2 * PITCH + 3, 2);
            box(-4, 2 * PITCH, 1, -1, 2 * PITCH, 2, Look.FLOOR);
            put(-4, 2 * PITCH, 1, Look.LAMP);
        }
    }

    private void doors() {
        clear(DOOR_LEFT, 1, 0, DOOR_RIGHT, 3, 0);
        box(DOOR_LEFT, 4, 0, DOOR_RIGHT, 4, 0, Look.BLACK);
        for (int x = DOOR_LEFT; x <= DOOR_RIGHT; x++) {
            step(x, 0, -1, Side.BACK, false);
        }
        clear(DOOR_LEFT, 1, -2, DOOR_RIGHT, 3, -1);
        clear(7, 1, back, 8, 3, back);
        step(7, 0, back + 1, Side.FRONT, false);
        step(8, 0, back + 1, Side.FRONT, false);
        clear(7, 1, back + 1, 8, 3, back + 1);
    }
}
