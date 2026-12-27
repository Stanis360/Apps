package io.github.stanis360.lebendeswerk.logic;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Der Bauplan des Hauses für eine Größe. Kennt nichts von Minecraft. x zählt von links nach rechts, wenn man vor der Tür steht,
 * y nach oben, d von der Vorderwand nach hinten. Ein Raum ist innen 4 × 4 × 4, dazwischen liegt je ein Block Wand.
 */
public final class Plan {
    public enum Look { DARK, WHITE, BLACK, STONE, FLOOR, LAMP, GREEN, ROOF, GLASS, SMOKED, STEP, ROOF_STEP, ROOM, FITTING, BED_HEAD, BED_FOOT }

    public enum Side {
        BACK, FRONT, LEFT, RIGHT;

        /** Vierteldrehungen im Uhrzeigersinn, von oben gesehen. */
        public Side turn(int quarters) {
            List<Side> round = List.of(BACK, RIGHT, FRONT, LEFT);
            return round.get((round.indexOf(this) + quarters) % 4);
        }
    }

    /**
     * {@code chamber} gilt für alles, was in einem Raum steht. {@code side} ist bei Stufen die hohe Seite, bei Möbeln die Vorderseite. {@code top}: Die
     * Stufe hängt unter der Decke. {@code corner}: äußere Ecke einer Dachstufe, -1 links, 1 rechts.
     */
    public record Piece(Look look, int chamber, Side side, boolean top, int corner, Fitting fitting) {
        Piece(Look look, int chamber, Side side, boolean top) {
            this(look, chamber, side, top, 0, null);
        }
    }

    private record Key(int stage, Style style, Map<Integer, RoomKind.Use> rooms, boolean wing, boolean hall) {}

    public record Spot(int x, int y, int d) {}

    public static final int PITCH = 5;
    private static final int RACK_HEIGHT = 3;
    /** Der Grundstein liegt in der Türschwelle. */
    public static final Spot STONE = new Spot(7, 0, 0);
    /** Wo es aus dem Dach raucht. */
    public static final int CHIMNEY_X = 12;
    /** Ab dieser Größe gehört der AE2-Raum rechts am Haus immer dazu. Er teilt sich die Wand mit dem Haus. */
    public static final int WING = 6;
    /** Ab dieser Größe lässt er sich anbauen. */
    public static final int FIRST_WING = 2;
    /** Ab dieser Größe hat er hinten Nischen für große Bauwerke. */
    public static final int NICHE_STAGE = 4;
    /** Wie weit er in jeder Größe nach rechts und nach hinten reicht. */
    private static final int[] WING_RIGHTS = {0, 0, 26, 32, 32, 38, 44};
    private static final int[] WING_BACKS = {0, 0, 14, 14, 24, 24, 24};
    public static final int WING_LEFT = 4 * 5;
    public static final int WING_RIGHT = WING_LEFT + 24;
    /** Lichte Höhe im Flügel. Darüber liegen Decke und Dachgarten. */
    public static final int WING_HEIGHT = 8;
    /** Linke Kante der drei Doppelregale, jedes drei breit: Fächer, Rückgrat, Fächer. */
    public static final int[] AISLE_RACKS = {25, 31, 37};
    /** So groß darf ein Bauwerk von AE2 und seinen Zusätzen werden, und wo links die beiden Nischen an der Rückwand anfangen. */
    public static final int NICHE = 7;
    public static final int NICHE_FRONT = 17;
    public static final int[] NICHES = {23, 35};
    /** Der Quergang vor den Nischen fängt hinter dieser Wand an. */
    public static final int HALL_FRONT = NICHE_FRONT - 4;
    /** Bei der letzten Größe liegt am rechten Ende vom Quergang die dritte Nische in einem Anbau. */
    private static final int ANNEX_LEFT = WING_RIGHT + 2;
    private static final int ANNEX_FRONT = 12;
    public static final int DOOR_LEFT = 6;
    public static final int DOOR_RIGHT = 9;

    private static final int REMEMBERED = 64;
    private static final Map<Key, Plan> PLANS = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, Plan> eldest) {
            return size() > REMEMBERED;
        }
    };

    public final Map<Spot, Piece> pieces = new LinkedHashMap<>();
    /** Platz, der beim Bauen frei sein muss und in dem man später herumläuft. */
    public final Set<Spot> hollow = new HashSet<>();
    /** Im Rechenzentrum: was zusammen an einem Nerv hängt, also ein Regalfeld, die Terminals an einer Stirnseite oder eine Nische. */
    public final List<List<Spot>> bays = new ArrayList<>();
    /** Regale der Lagerräume mit ihrer Nummer. In jedem Raum zählt die Reihe auf Augenhöhe zuerst. */
    public final Map<Spot, Integer> racks = new LinkedHashMap<>();
    public final Spot min;
    public final Spot max;
    /** Die Rückwand. */
    public final int back;
    /** Oberster Block des Kamins, 0 ohne Kamin. */
    public int chimney;
    public final int stage;
    /** Ob der AE2-Raum steht, und seine rechte und hintere Wand. */
    public final boolean wing;
    public final int wingRight;
    public final int wingBack;
    /** Die rechte Wand vom Quergang. Er kann weiter reichen als die Regale davor. */
    public final int hallRight;
    /** Ob die dritte Nische steht. */
    public final boolean annex;
    public final Style style;
    /** Wohnräume. Wo nichts steht, ist Platz für ein Organ. */
    public final Map<Integer, RoomKind.Use> rooms;

    public static Plan of(int stage) {
        return of(stage, Style.MODERN, Map.of(), false, false);
    }

    /** {@code hall}: Der Quergang hat ab der Villa seine volle Breite mit zwei Nischen, bei der letzten Größe dazu die dritte. Häuser aus 0.8 haben das noch nicht. */
    public static synchronized Plan of(int stage, Style style, Map<Integer, RoomKind.Use> rooms, boolean wing, boolean hall) {
        boolean built = stage >= WING || wing && stage >= FIRST_WING;
        Key key = new Key(stage, style, Map.copyOf(rooms), built, built && hall && stage >= NICHE_STAGE);
        Plan plan = PLANS.get(key);
        if (plan == null) {
            plan = new Plan(key);
            PLANS.put(key, plan);
        }
        return plan;
    }

    private Plan(Key key) {
        stage = key.stage;
        style = key.style;
        rooms = key.rooms;
        wing = key.wing;
        wingRight = wing ? WING_RIGHTS[stage] : 0;
        wingBack = wing ? WING_BACKS[stage] : 0;
        hallRight = key.hall ? WING_RIGHT : wingRight;
        annex = key.hall && stage >= WING;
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
        rooms.forEach((chamber, use) -> {
            if (WorkMath.open(stage, chamber)) {
                furnish(chamber, use);
            }
        });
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

    private void step(int x, int y, int d, Side side, Look look, int corner) {
        put(x, y, d, new Piece(look, -1, side, false, corner, null));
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

    // ---------------------------------------------------------------- Wohnräume

    public RoomKind.Use use(int chamber) {
        return rooms.getOrDefault(chamber, RoomKind.Use.DEFAULT);
    }

    private void furnish(int chamber, RoomKind.Use use) {
        if (use.kind() == RoomKind.ORGAN) {
            return;
        }
        int x0 = WorkMath.column(chamber) * PITCH + 1;
        int y = WorkMath.floor(chamber) * PITCH + 1;
        int d0 = WorkMath.row(chamber) * PITCH + 1;
        clear(x0 + 1, y, d0 + 1, x0 + 2, y + 1, d0 + 2);
        // Das Kopfende sucht sich eine geschlossene Wand.
        List<Side> heads = new ArrayList<>();
        for (Side side : new Side[] {Side.BACK, Side.RIGHT, Side.LEFT, Side.FRONT}) {
            heads.add(gaps(x0, y, d0, side) == 0 ? (int) heads.stream().filter(s -> gaps(x0, y, d0, s) == 0).count() : heads.size(), side);
        }
        Side head = heads.get(use.turn());
        boolean wall = gaps(x0, y, d0, head) == 0;
        for (RoomKind.Item item : wall ? use.kind().wall : use.kind().island) {
            int x = switch (head) {
                case BACK -> item.u();
                case RIGHT -> item.v();
                case FRONT -> 3 - item.u();
                case LEFT -> 3 - item.v();
            };
            int d = switch (head) {
                case BACK -> item.v();
                case RIGHT -> 3 - item.u();
                case FRONT -> 3 - item.v();
                case LEFT -> item.u();
            };
            if (keepsWayFree(x0, y, d0, x, d)) {
                for (int up = 0; up < (item.fitting() == Fitting.RACK ? RACK_HEIGHT : 1); up++) {
                    put(x0 + x, y + up, d0 + d, new Piece(item.look(), chamber, head.turn(item.turn()), false, 0, item.fitting()));
                }
            }
        }
        for (int up : new int[] {1, 0, 2}) {
            for (int d = 3; d >= 0; d--) {
                for (int x = 0; x < 4; x++) {
                    Spot spot = new Spot(x0 + x, y + up, d0 + d);
                    if (pieces.containsKey(spot) && pieces.get(spot).fitting() == Fitting.RACK) {
                        racks.put(spot, racks.size());
                    }
                }
            }
        }
    }

    /** Vor einem Durchgang steht nichts. Nur in die Ecken eines breiten Bogens passt noch etwas. */
    private boolean keepsWayFree(int x0, int y, int d0, int x, int d) {
        boolean corner = (x == 0 || x == 3) && (d == 0 || d == 3);
        for (Side side : Side.values()) {
            boolean edge = switch (side) {
                case BACK -> d == 3;
                case FRONT -> d == 0;
                case LEFT -> x == 0;
                case RIGHT -> x == 3;
            };
            if (edge && gap(x0, y, d0, side, side == Side.BACK || side == Side.FRONT ? x : d) && !(corner && gaps(x0, y, d0, side) == 4)) {
                return false;
            }
        }
        return true;
    }

    private int gaps(int x0, int y, int d0, Side side) {
        int n = 0;
        for (int i = 0; i < 4; i++) {
            n += gap(x0, y, d0, side, i) ? 1 : 0;
        }
        return n;
    }

    /** Ob in dieser Wand an der Stelle {@code i} ein Durchgang ist. */
    private boolean gap(int x0, int y, int d0, Side side, int i) {
        return hollow.contains(switch (side) {
            case BACK -> new Spot(x0 + i, y, d0 + 4);
            case FRONT -> new Spot(x0 + i, y, d0 - 1);
            case LEFT -> new Spot(x0 - 1, y, d0 + i);
            case RIGHT -> new Spot(x0 + 4, y, d0 + i);
        });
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
            top(PITCH + 1, right, 0, back, -2);
            return;
        }
        if (stage >= 3) {
            // Der Anbau rechts trägt eine Terrasse, in der Residenz ein Stockwerk höher.
            int x = right + PITCH;
            int y = stage >= 5 ? 2 * PITCH : PITCH;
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
        if (wing) {
            wing();
        }
        if (stage < 4) {
            rim(0, 2 * PITCH, 0, right + 1, depth + 1, 0, right, 0, depth);
            top(2 * PITCH + 1, right, 0, depth, -2);
            return;
        }
        if (stage >= 5) {
            rim(0, 3 * PITCH, -1, right + 1, back + 1, 0, right, 0, back);
            top(3 * PITCH + 1, right, 0, back, -1);
            return;
        }
        fence(0, 2 * PITCH + 1, -2, right, PITCH - 1, true);
        box(10, 2 * PITCH + 1, 0, 14, 2 * PITCH + 1, 1, Look.GREEN);
        clear(7, 2 * PITCH + 1, PITCH, 8, 2 * PITCH + 3, PITCH);
        rim(0, 3 * PITCH, PITCH - 1, right + 1, back + 1, 0, right, PITCH, back);
        top(3 * PITCH + 1, right, PITCH, back, PITCH - 1);
    }

    /** Was oben auf dem Haus liegt: ein Garten, ein Giebeldach oder ein Walmdach. {@code front} ist die vorderste Kante. */
    private void top(int y, int right, int d0, int d1, int front) {
        switch (style) {
            case MODERN, CRYSTAL -> garden(0, y, d0, right, d1);
            case WOOD -> {
                gable(y, right, d0, d1, front);
                // Der Kamin
                chimney = Math.max(y + 5, y + CHIMNEY_X / 2 + 1);
                box(CHIMNEY_X, y, back - 3, CHIMNEY_X, chimney, back - 3, Look.STONE);
                put(CHIMNEY_X, chimney, back - 3, Look.DARK);
            }
            case CHERRY -> hip(-1, y, front, right + 1, d1 + 1);
        }
    }

    private void gable(int y, int right, int d0, int d1, int front) {
        int a = -1;
        int b = right + 1;
        for (int h = y; a <= b; h++, a += 2, b -= 2) {
            for (int d = front; d <= d1 + 1; d++) {
                if (a == b) {
                    put(a, h, d, Look.ROOF);
                    continue;
                }
                step(a, h, d, Side.RIGHT, Look.ROOF_STEP, 0);
                step(b, h, d, Side.LEFT, Look.ROOF_STEP, 0);
                if (a + 1 < b) {
                    put(a + 1, h, d, Look.ROOF);
                    put(b - 1, h, d, Look.ROOF);
                }
            }
            for (int x = a + 2; x <= b - 2; x++) {
                Look wall = h > y && h < y + 3 && Math.abs(2 * x - right) <= 6 - 2 * (h - y) ? Look.SMOKED : Look.WHITE;
                put(x, h, d0, wall);
                put(x, h, d1, wall);
            }
        }
    }

    private void hip(int x0, int y, int d0, int x1, int d1) {
        for (int k = 0; x0 + 2 * k <= x1 - 2 * k && d0 + 2 * k <= d1 - 2 * k; k++) {
            int a = x0 + 2 * k;
            int b = x1 - 2 * k;
            int c = d0 + 2 * k;
            int e = d1 - 2 * k;
            if (b - a < 2 || e - c < 2) {
                // Der First
                box(a, y + k, c, b, y + k, e, Look.ROOF);
                return;
            }
            for (int x = a; x <= b; x++) {
                step(x, y + k, c, Side.BACK, Look.ROOF_STEP, x == a ? 1 : x == b ? -1 : 0);
                step(x, y + k, e, Side.FRONT, Look.ROOF_STEP, x == a ? -1 : x == b ? 1 : 0);
            }
            for (int d = c + 1; d < e; d++) {
                step(a, y + k, d, Side.RIGHT, Look.ROOF_STEP, 0);
                step(b, y + k, d, Side.LEFT, Look.ROOF_STEP, 0);
            }
            box(a + 1, y + k, c + 1, b - 1, y + k, c + 1, Look.ROOF);
            box(a + 1, y + k, e - 1, b - 1, y + k, e - 1, Look.ROOF);
            box(a + 1, y + k, c + 1, a + 1, y + k, e - 1, Look.ROOF);
            box(b - 1, y + k, c + 1, b - 1, y + k, e - 1, Look.ROOF);
        }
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

    /**
     * Der AE2-Raum rechts am Haus. Voll ausgebaut sind es drei Doppelregale und zwei Wandregale mit Fächern für einzelne Maschinen, Terminals an den Stirnseiten und
     * hinten drei Nischen für Controller, Quantencomputer und Montagematrix. Ein kleineres Haus hat davon den linken vorderen Teil. Kein Fach zieht beim Wachsen um.
     */
    private void wing() {
        int left = WING_LEFT;
        int right = wingRight;
        int deep = wingBack;
        int roof = 2 * PITCH;
        // Neben einem niedrigen Haus steht der Raum höher und braucht seine linke Wand ganz.
        boolean tall = stage >= 5;
        boolean niches = deep > NICHE_FRONT;
        int hall = hallRight;
        // Reicht der Quergang weiter als die Regale, ist der Raum hinten breiter als vorn.
        boolean wide = hall > right;
        int turn = wide ? HALL_FRONT : deep;
        int aisle = Math.min(NICHE_FRONT, deep);
        if (stage < 3) {
            passage();
        }
        box(left + 1, 0, 0, right, 0, turn, Look.STONE);
        box(left, 0, stage < 3 ? 0 : back + 1, left, 0, deep, Look.STONE);
        if (wide) {
            box(left + 1, 0, turn, hall, 0, deep, Look.STONE);
            box(right, 1, turn, hall, WING_HEIGHT, turn, Look.DARK);
            box(hall, 1, turn, hall, WING_HEIGHT, deep, Look.DARK);
            box(left + 1, 0, turn + 1, hall - 1, 0, deep - 1, Look.FLOOR);
            clear(left + 1, 1, turn + 1, hall - 1, WING_HEIGHT, deep - 1);
        }
        box(left + 1, 0, 1, right - 1, 0, wide ? turn : deep - 1, Look.FLOOR);
        clear(left + 1, 1, 1, right - 1, WING_HEIGHT, wide ? turn : deep - 1);
        for (int x = left + 1; x <= right; x++) {
            boolean post = x == right || x == 25 || x == 30 || x == 34 || x == 39;
            box(x, 1, 0, x, WING_HEIGHT, 0, post ? Look.BLACK : Look.GLASS);
        }
        box(left + 1, 1, deep, hall, WING_HEIGHT, deep, Look.DARK);
        for (int d = 1; d < turn; d++) {
            box(right, 1, d, right, WING_HEIGHT, d, Look.DARK);
            if (d < aisle && d % 4 != 1) {
                box(right, 7, d, right, WING_HEIGHT, d, Look.SMOKED);
            }
        }
        if (tall) {
            box(left, 1, 1, left, 4, back, Look.DARK);
            box(left, 1, back + 1, left, WING_HEIGHT + 1, deep, Look.DARK);
        } else {
            box(left, 1, 0, left, WING_HEIGHT + 1, deep, Look.DARK);
        }
        // Decke und Dachgarten
        box(left + 1, WING_HEIGHT + 1, 0, right, WING_HEIGHT + 1, turn, Look.FLOOR);
        box(left + 1, WING_HEIGHT + 1, 0, right, WING_HEIGHT + 1, 0, Look.WHITE);
        box(left + 1, roof, -1, right + 1, roof, wide ? turn : deep + 1, Look.BLACK);
        if (wide) {
            box(left + 1, WING_HEIGHT + 1, turn, hall, WING_HEIGHT + 1, deep, Look.FLOOR);
            box(right + 1, roof, turn - 1, hall + 1, roof, turn - 1, Look.BLACK);
            box(left + 1, roof, turn, hall + 1, roof, deep + 1, Look.BLACK);
            box(left + 2, roof, turn + 1, hall - 1, roof, deep - 1, Look.GREEN);
        }
        box(left - 1, roof, tall ? back + 1 : -1, left, roof, deep + 1, Look.BLACK);
        box(left + 2, roof, 1, right - 1, roof, wide ? turn : deep - 1, Look.GREEN);
        for (int x = left + 4; x < hall; x += 6) {
            for (int d = x < right ? 3 : 15; d < deep; d += 6) {
                put(x, roof, d, Look.LAMP);
            }
        }
        if (tall) {
            // Von der Terrasse geht es auf den Dachgarten.
            box(left + 1, roof + 1, 0, right, roof + 1, 0, Look.GLASS);
            box(right, roof + 1, 0, right, roof + 1, turn, Look.GLASS);
            if (wide) {
                box(right, roof + 1, turn, hall, roof + 1, turn, Look.GLASS);
                box(hall, roof + 1, turn, hall, roof + 1, deep, Look.GLASS);
            }
            box(left, roof + 1, deep, hall, roof + 1, deep, Look.GLASS);
            box(left, roof + 1, back, left, roof + 1, deep, Look.GLASS);
            clear(left, roof + 1, 1, left, roof + 3, back - 1);
        }
        // Licht in den Gängen
        for (int x = left + 3; x < hall; x += 6) {
            int first = x < right ? 2 : HALL_FRONT + 1;
            for (int d = first; d < aisle; d += 2) {
                put(x, 0, d, Look.LAMP);
            }
            for (int d = first; d < aisle; d += 3) {
                box(x - 1, WING_HEIGHT + 1, d, x + 1, WING_HEIGHT + 1, d, Look.LAMP);
            }
        }
        // Doppelregale. Vom letzten steht beim kleinen Raum nur die linke Hälfte.
        for (int x : AISLE_RACKS) {
            if (x >= right) {
                break;
            }
            boolean both = x + 2 < right;
            box(x, 1, 3, both ? x + 2 : x, 6, 12, Look.BLACK);
            bay(x, 2, 3, both ? x + 2 : x, 4, 3);
            for (int d = 5; d < 12; d += 4) {
                bay(x, 1, d, x, 5, d + 2);
                if (both) {
                    bay(x + 2, 1, d, x + 2, 5, d + 2);
                }
                box(x, 6, d + 1, both ? x + 2 : x, 6, d + 1, Look.LAMP);
            }
        }
        // Wandregale, links in der Mitte die Tür zum Haus
        for (int x : right == WING_RIGHT ? new int[] {left + 1, right - 1} : new int[] {left + 1}) {
            box(x, 1, 1, x, 6, 13, Look.BLACK);
            for (int d = 2; d < 13; d += 4) {
                if (x == left + 1 && d == 6) {
                    clear(left, 1, 6, x, 3, 8);
                } else {
                    bay(x, 1, d, x, 5, d + 2);
                }
                put(x, 6, d + 1, Look.LAMP);
            }
        }
        if (niches) {
            // Rückwand mit den Nischen
            box(left + 1, 1, NICHE_FRONT, hall - 1, WING_HEIGHT, deep - 1, Look.BLACK);
            for (int x : NICHES) {
                if (x + NICHE > hall) {
                    break;
                }
                box(x, 0, NICHE_FRONT, x + NICHE - 1, 0, deep - 1, Look.STONE);
                bay(x, 1, NICHE_FRONT, x + NICHE - 1, NICHE, deep - 1);
                box(x + 3, 2, deep, x + 3, 6, deep, Look.LAMP);
                box(x, 0, NICHE_FRONT - 1, x + NICHE - 1, 0, NICHE_FRONT - 1, Look.BLACK);
            }
            if (hall > 34) {
                bay(31, 1, NICHE_FRONT, 33, 5, NICHE_FRONT);
                put(32, 6, NICHE_FRONT, Look.LAMP);
            }
        }
        if (annex) {
            annex();
        }
        if (right > 34) {
            // Eigener Eingang von vorn
            clear(31, 1, 0, 33, 3, 0);
            box(31, 4, 0, 33, 4, 0, Look.BLACK);
            clear(31, 1, -2, 33, 3, -1);
            for (int x = 31; x <= 33; x++) {
                step(x, 0, -1, Side.BACK, false);
            }
        }
    }

    /** Die dritte Nische rechts am Ende vom Quergang. */
    private void annex() {
        int x0 = ANNEX_LEFT - 1;
        int x1 = ANNEX_LEFT + NICHE;
        int d0 = ANNEX_FRONT - 1;
        int d1 = ANNEX_FRONT + NICHE;
        int roof = 2 * PITCH;
        box(x0, 0, d0, x1, 0, d1, Look.STONE);
        box(x0, 1, d0, x1, WING_HEIGHT, d1, Look.DARK);
        box(x0, WING_HEIGHT + 1, d0, x1, WING_HEIGHT + 1, d1, Look.FLOOR);
        box(x0 + 1, roof, d0 - 1, x1 + 1, roof, d1 + 1, Look.BLACK);
        box(x0 + 1, roof, d0 + 1, x1 - 1, roof, d1 - 1, Look.GREEN);
        clear(WING_RIGHT, 1, HALL_FRONT + 1, x0, NICHE, NICHE_FRONT - 1);
        box(WING_RIGHT, 0, HALL_FRONT + 1, x0, 0, NICHE_FRONT - 1, Look.BLACK);
        bay(ANNEX_LEFT, 1, ANNEX_FRONT, x1 - 1, NICHE, d1 - 1);
        box(x1, 2, ANNEX_FRONT + 3, x1, 6, ANNEX_FRONT + 3, Look.LAMP);
    }

    /** Beim zweistöckigen Haus fehlt der Anbau noch, dort führt ein verglaster Gang hinüber. Später steht an seiner Stelle ein Raum. */
    private void passage() {
        int x0 = 3 * PITCH + 1;
        int x1 = WING_LEFT;
        box(x0, 0, PITCH, x1, 0, 2 * PITCH, Look.FLOOR);
        box(x0, PITCH, PITCH, x1, PITCH, 2 * PITCH, Look.BLACK);
        for (int d : new int[] {PITCH, 2 * PITCH}) {
            box(x0, 1, d, x1, PITCH - 1, d, Look.GLASS);
        }
        put(x0 + 1, 0, PITCH + 1, Look.LAMP);
        put(x1 - 1, 0, 2 * PITCH - 1, Look.LAMP);
        clear(x0, 1, PITCH + 1, x1 - 1, PITCH - 1, 2 * PITCH - 1);
        clear(x0 - 1, 1, 6, x0 - 1, 3, 8);
    }

    private void bay(int x0, int y0, int d0, int x1, int y1, int d1) {
        clear(x0, y0, d0, x1, y1, d1);
        List<Spot> spots = new ArrayList<>();
        for (int y = y0; y <= y1; y++) {
            for (int d = d0; d <= d1; d++) {
                for (int x = x0; x <= x1; x++) {
                    spots.add(new Spot(x, y, d));
                }
            }
        }
        bays.add(List.copyOf(spots));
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
