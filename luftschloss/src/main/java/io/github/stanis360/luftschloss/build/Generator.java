package io.github.stanis360.luftschloss.build;

import io.github.stanis360.luftschloss.plan.BuildKind;
import io.github.stanis360.luftschloss.plan.Option;
import io.github.stanis360.luftschloss.plan.Plan;
import io.github.stanis360.luftschloss.plan.RoofKind;
import io.github.stanis360.luftschloss.plan.Sketch;
import io.github.stanis360.luftschloss.plan.Style;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

/** Macht aus einem Plan das fertige Gebäude. Hängt nur vom Plan ab, nie von der Welt. */
public final class Generator {
    private static final int GARDEN_WIDTH = 5;

    private Generator() {}

    static Model build(Plan plan) {
        Canvas c = new Canvas();
        Palette p = new Palette(plan.style(), plan.accent());
        RandomSource random = RandomSource.create(plan.seed() * 341873128712L + 99);
        int w = plan.width();
        int d = plan.depth();
        int floors = plan.floors();
        boolean furniture = plan.has(Option.FURNITURE);
        RoofKind roof = plan.roof() == RoofKind.AUTO ? plan.style().roofKind : plan.roof();
        switch (plan.kind()) {
            case HOUSE -> house(c, p, plan, roof, random, houseShape(plan, random));
            case VILLA -> house(c, p, plan, roof, random, villaShape(plan, random));
            case TOWER_HOUSE -> {
                if (Math.floorMod(plan.seed(), 2) == 0) {
                    Landmarks.tower(c, p, Math.min(w, d) | 1, floors, roof, furniture, random);
                } else {
                    int[][] h = new int[w][d];
                    fill(h, 0, 0, w - 1, d - 1, floors);
                    if (w >= 9 && d >= 9 && floors > 3) {
                        // Breiter Fuß, schlanker Schaft
                        fill(h, 0, 0, w - 1, d - 1, Math.max(1, floors / 3));
                        fill(h, 1, 1, w - 2, d - 2, floors);
                    }
                    Shell shell = shell(c, p, plan, roof, random, h, 4);
                    shell.lowRoof = roof == RoofKind.FLAT || roof == RoofKind.BATTLEMENT ? roof : RoofKind.HIP;
                    shell.build();
                }
            }
            case CASTLE -> castle(c, p, plan, random);
            case HALL -> {
                if (roof.ordinal() > RoofKind.BATTLEMENT.ordinal()) {
                    Industry.build(c, p, plan, random);
                    break;
                }
                int[][] h = new int[w][d];
                fill(h, 0, 0, w - 1, d - 1, 1);
                Shell shell = shell(c, p, plan, roof == RoofKind.BATTLEMENT ? RoofKind.FLAT : roof == RoofKind.STEEP ? RoofKind.GABLE : roof, random, h, Math.max(6, floors * 4));
                shell.hall = true;
                shell.furniture = false;
                shell.build();
            }
            case GREENHOUSE -> {
                int[][] h = new int[w][d];
                fill(h, 0, 0, w - 1, d - 1, 1);
                Shell shell = shell(c, p, plan, w > 17 ? RoofKind.HIP : RoofKind.GABLE, random, h, 3 + floors);
                shell.glass = true;
                shell.porch = false;
                shell.furniture = false;
                shell.build();
                for (int x = 1; x < w - 1; x++) {
                    c.clear(x, 3 + floors, 1, x, 3 + floors, d - 2);
                }
                Landmarks.beds(c, p, w, d);
            }
            case WINDMILL -> Landmarks.windmill(c, p, w, floors, furniture, random);
            case LIGHTHOUSE -> Landmarks.lighthouse(c, p, w, floors, furniture, random);
            case TEMPLE -> Landmarks.temple(c, p, w, d, floors);
            case PAGODA -> Landmarks.pagoda(c, p, w, floors, furniture, random);
            case PAVILION -> Landmarks.pavilion(c, p, w, d, floors, roof);
            case FOUNTAIN -> Landmarks.fountain(c, p, w, floors);
            case BRIDGE -> Landmarks.bridge(c, p, w, d);
            case TREE -> Landmarks.bigTree(c, p, w, floors, random);
            case ISLAND_ONLY -> islandOnly(c, p, plan, random);
            case VILLAGE -> village(c, p, plan, random);
            case FACTORY, WAREHOUSE, LAB, DATACENTER, REACTOR, COOLING_TOWER, SILO, REFINERY, HANGAR, CONTROL_TOWER, MEGA_BLOCK, MEGA_DOME, MEGA_TERRACE ->
                    Industry.build(c, p, plan, random);
            case CLEAN_STARTER, CLEAN_ORE, CLEAN_SMELTER, CLEAN_CHEMISTRY, CLEAN_ELECTRONICS, CLEAN_LAB, CLEAN_BIO, CLEAN_POWER, CLEAN_DATACENTER, CLEAN_CRAFTING,
                 CLEAN_STORAGE, CLEAN_DRILL, CLEAN_HOME, CLEAN_COMPLEX, CLEAN_WORLD -> Cleanroom.build(c, p, plan);
            case SKETCH -> {
                w = Sketch.SIZE;
                d = Sketch.SIZE;
                sketch(c, p, plan, roof, random);
            }
        }
        if (plan.has(Option.ISLAND) && plan.kind() != BuildKind.ISLAND_ONLY) {
            Grounds.island(c, p, random, plan.kind() == BuildKind.TREE ? w / 3 : 3);
        }
        if (plan.kind().clean()) {
            Cleanroom.ducts(c, p); // nach der Insel, damit keine Erde im Kabelkanal liegt
        }
        if (plan.has(Option.CELLAR)) {
            Cellar.dig(c, p);
        }
        if (plan.kind().industrial() || plan.kind() == BuildKind.HALL || plan.has(Option.CELLAR)) {
            Lighting.fix(c, p.modern ? Blocks.SEA_LANTERN : Blocks.SHROOMLIGHT);
        }
        c.connect();
        Finisher.apply(c, p, plan);
        return center(c);
    }

    private static Shell shell(Canvas c, Palette p, Plan plan, RoofKind roof, RandomSource random, int[][] h, int fh) {
        Shell shell = new Shell(c, p, random, h, fh, roof);
        shell.furniture = plan.has(Option.FURNITURE);
        shell.balcony = plan.has(Option.BALCONY);
        shell.bushes = plan.has(Option.GARDEN) || plan.has(Option.ISLAND);
        return shell;
    }

    static void fill(int[][] g, int x0, int z0, int x1, int z1, int value) {
        for (int x = Math.max(0, x0); x <= Math.min(g.length - 1, x1); x++) {
            for (int z = Math.max(0, z0); z <= Math.min(g[0].length - 1, z1); z++) {
                g[x][z] = value;
            }
        }
    }

    // ---------------------------------------------------------------- Häuser

    /** Grundriss mit Anbauten. Der Würfel entscheidet zwischen einfach, L, T und versetzten Blöcken. */
    private static int[][] houseShape(Plan plan, RandomSource random) {
        int w = plan.width();
        int d = plan.depth();
        int floors = plan.floors();
        int[][] h = new int[w][d];
        int low = Math.max(1, floors - 1);
        boolean mirror = random.nextBoolean();
        int layout = w < 10 || d < 9 ? 0 : random.nextInt(4);
        int half = Math.max(5, (int) Math.round(w * (0.42 + random.nextDouble() * 0.12)));
        int back = Math.max(5, (int) Math.round(d * (0.55 + random.nextDouble() * 0.1)));
        switch (layout) {
            case 1 -> { // L
                fill(h, 0, 0, w - 1, back - 1, floors);
                fill(h, 0, 0, half - 1, d - 1, floors);
            }
            case 2 -> { // T mit vorgezogener Mitte
                fill(h, 0, 0, w - 1, d - 3, floors);
                int inset = Math.max(3, (w - half) / 2);
                fill(h, inset, 0, w - 1 - inset, d - 1, floors);
            }
            case 3 -> { // hoher Teil und niedriger Anbau
                fill(h, 0, 0, w - 1, d - 1, low);
                fill(h, 0, 0, Math.max(half, w * 3 / 5) - 1, d - 1, floors);
                if (floors == 1) {
                    fill(h, half, back, w - 1, d - 1, 0);
                }
            }
            default -> fill(h, 0, 0, w - 1, d - 1, floors);
        }
        if (plan.has(Option.TOWER) && w >= 9 && d >= 7) {
            int size = w >= 15 && d >= 13 ? 7 : 5;
            fill(h, w - size, d - size, w - 1, d - 1, floors + 2);
        }
        return mirror ? mirrored(h) : h;
    }

    private static int[][] villaShape(Plan plan, RandomSource random) {
        int w = plan.width();
        int d = plan.depth();
        int floors = plan.floors();
        int[][] h = new int[w][d];
        int wing = Math.max(5, w / 4);
        if (plan.style().modern()) {
            // Gestapelte, versetzte Quader mit Terrassen
            fill(h, 0, 2, w - 1, d - 1, 1);
            int cut = Math.max(4, w / 3);
            fill(h, w - cut, d - Math.max(4, d / 3), w - 1, d - 1, 0);
            for (int f = 2; f <= floors; f++) {
                int in = (f - 1) * 2;
                // Jedes Stockwerk behält Platz für einen Raum, auch ganz oben
                int from = Math.min(in > 2 ? in + 1 : 0, w / 3);
                fill(h, from, 0, Math.max(from + 6, w - 1 - cut * (f - 1) / 2 - 1), Math.max(7, d - 1 - in * 2), f);
            }
            if (plan.has(Option.TOWER)) {
                fill(h, 0, 0, 5, 5, floors + 1);
            }
            return random.nextBoolean() ? mirrored(h) : h;
        }
        fill(h, 0, 3, w - 1, d - 4, floors - 1);
        fill(h, 0, 0, wing - 1, d - 1, floors - 1);
        fill(h, w - wing, 0, w - 1, d - 1, floors - 1);
        fill(h, wing, 1, w - 1 - wing, d - 3, floors);
        if (plan.has(Option.TOWER)) {
            fill(h, 0, d - 5, 4, d - 1, floors + 1);
            fill(h, w - 5, d - 5, w - 1, d - 1, floors + 1);
        }
        return h;
    }

    private static int[][] mirrored(int[][] h) {
        int[][] out = new int[h.length][];
        for (int x = 0; x < h.length; x++) {
            out[x] = h[h.length - 1 - x];
        }
        return out;
    }

    private static void house(Canvas c, Palette p, Plan plan, RoofKind roof, RandomSource random, int[][] h) {
        Shell shell = shell(c, p, plan, roof, random, h, 4);
        if (roof == RoofKind.BATTLEMENT) {
            shell.mainRoof = p.modern ? RoofKind.FLAT : RoofKind.BATTLEMENT;
        }
        shell.build();
        if (plan.has(Option.CHIMNEY) && !p.modern) {
            chimney(c, p, h, random);
        }
        if (plan.has(Option.GARDEN)) {
            garden(c, p, h, shell.front(), random);
        }
    }

    private static void chimney(Canvas c, Palette p, int[][] h, RandomSource random) {
        int w = h.length;
        int d = h[0].length;
        List<Shell.Cell> spots = new ArrayList<>();
        for (int x = 1; x < w - 1; x++) {
            for (int z = 1; z < d - 1; z++) {
                if (h[x][z] > 0 && h[x][z] == h[x - 1][z] && h[x][z] == h[x + 1][z] && h[x][z] == h[x][z - 1] && h[x][z] == h[x][z + 1] && (z < d / 2)) {
                    spots.add(new Shell.Cell(x, z));
                }
            }
        }
        if (spots.isEmpty()) {
            return;
        }
        Shell.Cell spot = spots.get(random.nextInt(spots.size()));
        int from = h[spot.x()][spot.z()] * 4 + 1;
        int roof = from;
        for (int y = from; y < from + 40; y++) {
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    roof = c.empty(spot.x() + a, y, spot.z() + b) ? roof : Math.max(roof, y);
                }
            }
        }
        Block stone = p.plinth.full();
        c.fill(spot.x(), from, spot.z(), spot.x(), roof + 2, spot.z(), stone);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            c.soft(spot.x() + side.getStepX(), roof + 2, spot.z() + side.getStepZ(), Canvas.stairsDown(p.plinth.stairs(), side.getOpposite()));
        }
        c.set(spot.x(), roof + 3, spot.z(), Blocks.CAMPFIRE);
    }

    private static void garden(Canvas c, Palette p, int[][] h, BlockPos door, RandomSource random) {
        int m = GARDEN_WIDTH;
        int w = h.length + 2 * m;
        int d = h[0].length + 2 * m;
        int[][] g = new int[w][d];
        for (int[] row : g) {
            java.util.Arrays.fill(row, Sketch.GARDEN);
        }
        for (int x = 0; x < h.length; x++) {
            for (int z = 0; z < h[0].length; z++) {
                if (h[x][z] > 0) {
                    g[x + m][z + m] = h[x][z];
                }
            }
        }
        int gate = -1;
        if (door != null) {
            gate = door.getX() + m;
            for (int z = door.getZ() + m + 1; z < d; z++) {
                g[gate][z] = Sketch.PATH;
            }
        }
        // Teich in einer hinteren Ecke, wenn neben dem Haus Platz ist
        int px = random.nextBoolean() ? 2 : w - 7;
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 4; z++) {
                boolean corner = (x == 0 || x == 4) && (z == 0 || z == 3);
                if (!corner && z + 1 < m - 1) {
                    g[px + x][z + 1] = Sketch.POND;
                }
            }
        }
        Canvas yard = new Canvas();
        c.blocks.long2ObjectEntrySet().forEach(e -> yard.blocks.put(BlockPos.offset(e.getLongKey(), m, 0, m), e.getValue()));
        Grounds.lay(yard, p, random, g);
        c.blocks.clear();
        yard.blocks.long2ObjectEntrySet().forEach(e -> c.blocks.put(BlockPos.offset(e.getLongKey(), -m, 0, -m), e.getValue()));
        if (gate >= 0) {
            Grounds.gate(c, p, gate - m, d - 1 - m);
        }
    }

    private static void sketch(Canvas c, Palette p, Plan plan, RoofKind roof, RandomSource random) {
        Sketch sketch = plan.sketch();
        int n = Sketch.SIZE;
        int[][] h = new int[n][n];
        int[][] g = new int[n][n];
        for (int x = 0; x < n; x++) {
            for (int z = 0; z < n; z++) {
                int type = sketch.get(x, z) & ~Sketch.DOOR;
                g[x][z] = type;
                h[x][z] = type <= Sketch.MAX_FLOORS ? type : 0;
            }
        }
        Shell shell = shell(c, p, plan, roof, random, h, 4);
        for (int x = 0; x < n; x++) {
            for (int z = 0; z < n; z++) {
                if ((sketch.get(x, z) & Sketch.DOOR) == 0 || h[x][z] == 0) {
                    continue;
                }
                for (Direction out : new Direction[] {Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.NORTH}) {
                    if (shell.at(x + out.getStepX(), z + out.getStepZ()) == 0) {
                        shell.doors.add(new Shell.Door(x, z, out));
                        break;
                    }
                }
            }
        }
        shell.porch = shell.doors.isEmpty();
        shell.build();
        if (plan.has(Option.CHIMNEY) && !p.modern) {
            chimney(c, p, h, random);
        }
        Grounds.lay(c, p, random, g);
    }

    // ---------------------------------------------------------------- Burg

    private static void castle(Canvas c, Palette p, Plan plan, RandomSource random) {
        int w = plan.width();
        int d = plan.depth();
        int floors = plan.floors();
        int[][] h = new int[w][d];
        int wall = 4;
        int t = 7;
        fill(h, 2, 2, w - 3, d - 3, floors);
        fill(h, 2 + wall, 2 + wall, w - 3 - wall, d - 3 - wall, 0);
        for (int[] at : new int[][] {{0, 0}, {w - t, 0}, {0, d - t}, {w - t, d - t}}) {
            fill(h, at[0], at[1], at[0] + t - 1, at[1] + t - 1, floors + 2);
        }
        int mid = w / 2;
        // Torhaus mit zwei Türmen
        fill(h, mid - 6, d - 3 - wall, mid - 2, d - 1, floors + 1);
        fill(h, mid + 2, d - 3 - wall, mid + 6, d - 1, floors + 1);
        // Wohnturm an der Rückwand
        int kw = Math.max(9, w / 3 | 1);
        int kd = Math.max(9, d / 3);
        fill(h, mid - kw / 2, 0, mid + kw / 2, kd, floors + 1);
        boolean spires = plan.roof() != RoofKind.FLAT && plan.roof() != RoofKind.BATTLEMENT && !p.modern;
        Shell shell = new Shell(c, p, random, h, 4, RoofKind.BATTLEMENT);
        shell.furniture = plan.has(Option.FURNITURE);
        shell.porch = false;
        shell.mainRoof = spires ? RoofKind.STEEP : RoofKind.BATTLEMENT;
        shell.towerRoof = shell.mainRoof;
        shell.doors.add(new Shell.Door(mid, kd, Direction.SOUTH));
        shell.doors.add(new Shell.Door(2 + wall - 1, d / 2, Direction.EAST));
        shell.doors.add(new Shell.Door(w - 2 - wall, d / 2, Direction.WEST));
        for (int z = d - 3 - wall; z < d; z++) {
            for (int x = mid - 2; x <= mid + 2; x++) {
                shell.reserved.get(0).add(new Shell.Cell(x, z));
            }
        }
        shell.build();
        // Durchfahrt
        int gz0 = d - 2 - wall;
        int gz1 = d - 3;
        c.fill(mid - 2, 1, gz0, mid - 2, 3, gz1, p.frame);
        c.fill(mid + 2, 1, gz0, mid + 2, 3, gz1, p.frame);
        c.clear(mid - 1, 1, gz0 - 1, mid + 1, 3, d - 1);
        c.fill(mid - 1, 0, gz0, mid + 1, 0, gz1, p.plinth.full());
        c.fill(mid - 1, 3, gz1, mid + 1, 3, gz1, Blocks.IRON_BARS);
        c.set(mid, 3, gz1 - 1, Canvas.hanging(p.modern ? Blocks.LANTERN : p.lantern));
        // Hof
        int[][] g = new int[w][d];
        fill(g, 2 + wall, 2 + wall, w - 3 - wall, d - 3 - wall, Sketch.GARDEN);
        fill(g, mid - 1, 2 + wall, mid + 1, d - 3 - wall, Sketch.PATH);
        fill(g, 2 + wall, d / 2 - 1, w - 3 - wall, d / 2 + 1, Sketch.PATH);
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                g[x][z] = h[x][z] > 0 ? h[x][z] : g[x][z];
            }
        }
        Grounds.lay(c, p, random, g);
        for (int z = d - 3; z < d + 2; z++) {
            for (int x = mid - 1; x <= mid + 1; x++) {
                c.set(x, z > gz1 ? -1 : 0, z, p.plinth.full());
            }
        }
        c.fill(mid - 1, 0, gz1 + 1, mid + 1, 0, gz1 + 1, Canvas.stairs(p.plinth.stairs(), Direction.NORTH));
        c.fill(mid - 1, 0, gz0 - 1, mid + 1, 0, gz0 - 1, Canvas.stairs(p.plinth.stairs(), Direction.SOUTH));
    }

    // ---------------------------------------------------------------- Dorf und Insel

    private static void village(Canvas c, Palette p, Plan plan, RandomSource random) {
        int w = plan.width();
        int d = plan.depth();
        int lotW = w / 3;
        int lotD = d / 3;
        int[][] g = new int[w][d];
        fill(g, 0, 0, w - 1, d - 1, Sketch.GARDEN);
        fill(g, lotW - 1, 0, lotW, d - 1, Sketch.PATH);
        fill(g, w - lotW - 1, 0, w - lotW, d - 1, Sketch.PATH);
        fill(g, 0, lotD - 1, w - 1, lotD, Sketch.PATH);
        fill(g, 0, d - lotD - 1, w - 1, d - lotD, Sketch.PATH);
        int index = random.nextInt(8);
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                int cx = i * w / 3 + lotW / 2;
                int cz = j * d / 3 + lotD / 2;
                Plan part;
                Rotation turn;
                if (i == 1 && j == 1) {
                    part = Plan.standard(BuildKind.FOUNTAIN, plan.style(), plan.seed()).withSize(Math.min(11, lotW - 6), 0, 1);
                    turn = Rotation.NONE;
                } else {
                    index++;
                    BuildKind kind = index % 8 == 0 && !p.modern ? BuildKind.WINDMILL : index % 8 == 4 ? BuildKind.TOWER_HOUSE : BuildKind.HOUSE;
                    int size = lotW - 6;
                    int deep = lotD - 7;
                    // Häuser zeigen mit der Tür zum Platz oder zum Weg
                    turn = j == 0 ? Rotation.NONE : j == 2 ? Rotation.CLOCKWISE_180 : i == 0 ? Rotation.COUNTERCLOCKWISE_90 : Rotation.CLOCKWISE_90;
                    boolean quarter = j == 1;
                    int floors = kind == BuildKind.HOUSE ? Math.max(1, plan.floors() - random.nextInt(2)) : kind == BuildKind.WINDMILL ? 3 : plan.floors() + 2;
                    part = Plan.standard(kind, plan.style(), random.nextInt(10000)).withRoof(plan.roof())
                            .withSize(kind == BuildKind.HOUSE ? quarter ? deep + 1 : size : 9, kind == BuildKind.HOUSE ? quarter ? size - 1 : deep : 9, floors);
                }
                int accent = plan.accent() >= 0 || plan.style() != Style.COLORFUL ? plan.accent() : new int[] {14, 1, 4, 5, 9, 11, 10, 2}[(i * 3 + j) % 8];
                part = part.withAccent(accent).withOptions(plan.options() & ~Option.ISLAND.bit() & ~Option.GARDEN.bit() | Option.CHIMNEY.bit());
                Model model = build(part);
                for (Long2ObjectMap.Entry<BlockState> e : model.blocks.long2ObjectEntrySet()) {
                    BlockPos pos = BlockPos.of(e.getLongKey()).rotate(turn);
                    c.set(cx + pos.getX(), pos.getY(), cz + pos.getZ(), Model.turn(e.getValue(), turn));
                    if (pos.getY() == 0 && !e.getValue().isAir()) {
                        int x = cx + pos.getX();
                        int z = cz + pos.getZ();
                        if (x >= 0 && z >= 0 && x < w && z < d) {
                            g[x][z] = 1;
                        }
                    }
                }
            }
        }
        // Weg von jeder Haustür zur Straße
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                if (g[x][z] == Sketch.PATH && c.empty(x, 0, z) && x % 9 == 4 && z % 9 == 4) {
                    c.set(x, 0, z, p.fence);
                    c.set(x, 1, z, p.lantern);
                }
            }
        }
        for (int[] at : new int[][] {{lotW - 2, lotD - 2}, {w - lotW + 1, lotD - 2}, {lotW - 2, d - lotD + 1}, {w - lotW + 1, d - lotD + 1}}) {
            if (c.empty(at[0], 0, at[1])) {
                c.set(at[0], 0, at[1], p.frame);
                c.set(at[0], 1, at[1], p.fence);
                c.set(at[0], 2, at[1], p.fence);
                c.set(at[0], 3, at[1], p.lantern);
            }
        }
        Grounds.lay(c, p, random, g);
    }

    private static void islandOnly(Canvas c, Palette p, Plan plan, RandomSource random) {
        int w = plan.width();
        int d = plan.depth();
        double phase = random.nextDouble() * 6;
        int[][] g = new int[w][d];
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                double dx = (x - (w - 1) / 2.0) / (w / 2.0);
                double dz = (z - (d - 1) / 2.0) / (d / 2.0);
                double angle = Math.atan2(dz, dx);
                double edge = 0.86 + 0.09 * Math.sin(angle * 3 + phase) + 0.05 * Math.sin(angle * 5 - phase);
                if (Math.sqrt(dx * dx + dz * dz) < edge) {
                    c.set(x, -1, z, Blocks.GRASS_BLOCK);
                    g[x][z] = Sketch.GARDEN;
                }
            }
        }
        Grounds.island(c, p, random, 0);
        if (plan.has(Option.GARDEN)) {
            for (int i = 0; i < w * d / 90; i++) {
                int x = 4 + random.nextInt(Math.max(1, w - 8));
                int z = 4 + random.nextInt(Math.max(1, d - 8));
                if (g[x][z] != 0 && c.empty(x, 3, z)) {
                    Grounds.tree(c, p, x, z, random);
                }
            }
        }
    }

    /** Verschiebt die Mitte des Grundrisses auf (0, 0). */
    private static Model center(Canvas c) {
        int x0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int z0 = Integer.MAX_VALUE;
        int z1 = Integer.MIN_VALUE;
        for (long key : c.blocks.keySet()) {
            x0 = Math.min(x0, BlockPos.getX(key));
            x1 = Math.max(x1, BlockPos.getX(key));
            z0 = Math.min(z0, BlockPos.getZ(key));
            z1 = Math.max(z1, BlockPos.getZ(key));
        }
        if (x0 > x1) {
            return new Model(new Long2ObjectOpenHashMap<>(), List.of(), List.of());
        }
        int sx = -Math.floorDiv(x0 + x1, 2);
        int sz = -Math.floorDiv(z0 + z1, 2);
        Long2ObjectOpenHashMap<BlockState> moved = new Long2ObjectOpenHashMap<>(c.blocks.size());
        c.blocks.long2ObjectEntrySet().forEach(e -> moved.put(BlockPos.offset(e.getLongKey(), sx, 0, sz), e.getValue()));
        return new Model(moved, c.pads.stream().map(pad -> new Model.Pad(pad.pos().offset(sx, 0, sz), pad.width(), pad.depth(), pad.height())).toList(),
                c.cables.longStream().sorted().mapToObj(key -> BlockPos.of(BlockPos.offset(key, sx, 0, sz))).toList());
    }
}
