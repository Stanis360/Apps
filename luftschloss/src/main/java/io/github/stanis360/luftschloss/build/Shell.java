package io.github.stanis360.luftschloss.build;

import io.github.stanis360.luftschloss.plan.RoofKind;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * Baut aus einer Karte "wie viele Stockwerke hat dieses Feld" ein fertiges Haus: Wände, Fenster, Türen, Treppen, Licht und Dach.
 * Generierte Häuser und gezeichnete Grundrisse laufen beide hier durch.
 */
final class Shell {
    record Cell(int x, int z) {}

    record Door(int x, int z, Direction out) {}

    /** Gerades Wandstück, Anfang und Ende sind Ecken. */
    private record Run(int x, int z, Direction out, Direction along, int length) {
        int x(int i) {
            return x + along.getStepX() * i;
        }

        int z(int i) {
            return z + along.getStepZ() * i;
        }
    }

    final Canvas c;
    final Palette p;
    final RandomSource random;
    final int[][] h;
    final int w;
    final int d;
    final int fh;
    final int max;
    RoofKind mainRoof;
    RoofKind towerRoof;
    /** Dach der niedrigeren Teile. */
    RoofKind lowRoof;
    boolean glass;
    boolean hall;
    boolean furniture;
    boolean porch = true;
    boolean balcony;
    boolean bushes;
    final List<Door> doors = new ArrayList<>();
    /** Kein Fenster, keine Möbel, kein Licht: Treppen, Türbereiche, Durchfahrten. Je Stockwerk. */
    final List<Set<Cell>> reserved = new ArrayList<>();

    Shell(Canvas c, Palette p, RandomSource random, int[][] h, int fh, RoofKind roof) {
        this.c = c;
        this.p = p;
        this.random = random;
        this.h = h;
        this.w = h.length;
        this.d = h[0].length;
        this.fh = fh;
        int top = 0;
        for (int[] row : h) {
            for (int v : row) {
                top = Math.max(top, v);
            }
        }
        max = top;
        mainRoof = roof;
        lowRoof = roof;
        towerRoof = roof == RoofKind.FLAT || roof == RoofKind.BATTLEMENT ? roof : RoofKind.STEEP;
        for (int i = 0; i <= max; i++) {
            reserved.add(new HashSet<>());
        }
    }

    int at(int x, int z) {
        return x < 0 || z < 0 || x >= w || z >= d ? 0 : h[x][z];
    }

    boolean edge(int x, int z, int floor) {
        if (at(x, z) <= floor) {
            return false;
        }
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                if (at(x + a, z + b) <= floor) {
                    return true;
                }
            }
        }
        return false;
    }

    boolean inside(int x, int z, int floor) {
        return at(x, z) > floor && !edge(x, z, floor);
    }

    private boolean corner(int x, int z, int floor) {
        boolean ns = at(x, z - 1) <= floor || at(x, z + 1) <= floor;
        boolean ew = at(x - 1, z) <= floor || at(x + 1, z) <= floor;
        return ns && ew;
    }

    void build() {
        if (max == 0) {
            return;
        }
        for (int f = 0; f < max; f++) {
            storey(f);
        }
        if (doors.isEmpty()) {
            autoDoor();
        }
        for (Door door : doors) {
            Set<Cell> ground = reserved.get(0);
            for (int i = 0; i <= 2; i++) {
                ground.add(new Cell(door.x - door.out.getStepX() * i, door.z - door.out.getStepZ() * i));
            }
        }
        for (int f = 0; f < max; f++) {
            for (Run run : runs(f)) {
                facade(run, f);
            }
        }
        for (Door door : doors) {
            entrance(door);
        }
        for (int k = 1; k <= max; k++) {
            for (List<Cell> region : regions(k)) {
                roof(k, region);
            }
        }
        for (int f = 0; f + 1 < max; f++) {
            for (List<Cell> room : rooms(f + 1)) {
                stairs(f, room);
            }
        }
        for (int f = 0; f < max; f++) {
            for (List<Cell> room : rooms(f)) {
                light(f, room);
                if (furniture) {
                    Interior.furnish(this, f, room);
                }
            }
        }
        if (bushes) {
            plantBushes();
        }
    }

    // ---------------------------------------------------------------- Rohbau

    private void storey(int f) {
        int y0 = f * fh;
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                if (at(x, z) <= f) {
                    continue;
                }
                if (edge(x, z, f)) {
                    c.set(x, y0, z, f == 0 ? p.plinth.full().defaultBlockState() : band(x, z, f, false));
                    Block block = !p.modern && corner(x, z, f) ? p.frame : glass ? p.glass : p.wall(f, (x + z) / 7);
                    c.fill(x, y0 + 1, z, x, y0 + fh - 1, z, block);
                } else {
                    c.set(x, y0, z, p.floor);
                    c.clear(x, y0 + 1, z, x, y0 + fh - 1, z);
                }
                if (at(x, z) == f + 1) {
                    c.set(x, y0 + fh, z, edge(x, z, f) ? band(x, z, f, true) : p.floor.defaultBlockState());
                }
            }
        }
    }

    private BlockState band(int x, int z, int f, boolean top) {
        // Mit Akzentfarbe läuft der oberste Streifen farbig um das Haus.
        Block block = p.hasAccent && p.modern && top ? p.accent : p.frame;
        BlockState state = block.defaultBlockState();
        if (state.hasProperty(RotatedPillarBlock.AXIS)) {
            boolean alongX = at(x - 1, z) > f && at(x + 1, z) > f && (at(x, z - 1) <= f || at(x, z + 1) <= f);
            return state.setValue(RotatedPillarBlock.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z);
        }
        return state;
    }

    private List<Run> runs(int f) {
        List<Run> runs = new ArrayList<>();
        for (Direction out : Direction.Plane.HORIZONTAL) {
            Direction along = out.getAxis() == Direction.Axis.Z ? Direction.EAST : Direction.SOUTH;
            for (int x = 0; x < w; x++) {
                for (int z = 0; z < d; z++) {
                    if (!faces(x, z, out, f) || faces(x - along.getStepX(), z - along.getStepZ(), out, f)) {
                        continue;
                    }
                    int n = 1;
                    while (faces(x + along.getStepX() * n, z + along.getStepZ() * n, out, f)) {
                        n++;
                    }
                    runs.add(new Run(x, z, out, along, n));
                }
            }
        }
        return runs;
    }

    private boolean faces(int x, int z, Direction out, int f) {
        return at(x, z) > f && at(x + out.getStepX(), z + out.getStepZ()) <= f;
    }

    private void autoDoor() {
        Run best = null;
        for (Run run : runs(0)) {
            if (run.out == Direction.SOUTH && run.length >= 3
                    && (best == null || run.length > best.length + 2 || run.z > best.z && run.length >= best.length - 2)) {
                best = run;
            }
        }
        if (best == null) {
            return;
        }
        int wide = hall ? best.length % 2 == 0 ? 4 : 5 : best.length % 2 == 0 ? 2 : 1;
        wide = Math.min(wide, best.length - 2);
        for (int i = 0; i < wide; i++) {
            int at = (best.length - wide) / 2 + i;
            doors.add(new Door(best.x(at), best.z(at), best.out));
        }
    }

    // ---------------------------------------------------------------- Fassade

    private void facade(Run run, int f) {
        int n = run.length;
        if (n < 4 && !(n == 3 && fh > 2)) {
            return;
        }
        int y = f * fh;
        int bays = Math.max(1, Math.round((n - 1) / (p.modern ? 6f : 5f)));
        int[] posts = new int[bays + 1];
        for (int i = 0; i <= bays; i++) {
            posts[i] = i * 2 <= bays ? Math.round(i * (n - 1) / (float) bays) : n - 1 - posts[bays - i];
        }
        int ox = run.out.getStepX();
        int oz = run.out.getStepZ();
        for (int i = 1; i < bays; i++) {
            int x = run.x(posts[i]);
            int z = run.z(posts[i]);
            if (hall) {
                // Pfeiler vor der Wand geben langen Hallen Tiefe
                c.fill(x + ox, 0, z + oz, x + ox, fh - 1, z + oz, p.hasAccent ? p.accent : p.frame);
                c.set(x + ox, fh, z + oz, Canvas.stairs(p.trim.stairs(), run.out.getOpposite()));
            }
            if (!p.modern || hall || glass) {
                c.fill(x, y + 1, z, x, y + fh - 1, z, p.frame);
            }
        }
        // Ein farbiger Streifen über die ganze Höhe, immer an der gleichen Stelle der Vorderseite
        int stripe = p.modern && !hall && p.hasAccent && run.out.getAxis() == Direction.Axis.Z && bays > 1 ? 1 : -1;
        for (int i = 0; i < bays; i++) {
            int from = posts[i] + 1;
            int to = posts[i + 1] - 1;
            int room = to - from + 1;
            if (room < 1) {
                continue;
            }
            if (p.colorful && !p.hasAccent) {
                for (int s = i == 0 ? 0 : from; s <= (i == bays - 1 ? n - 1 : to + 1); s++) {
                    c.fill(run.x(s), y + 1, run.z(s), run.x(s), y + fh - 1, run.z(s), p.wall(f, i + run.out.get2DDataValue() * 2));
                }
            }
            if (glass) {
                continue;
            }
            int wide = p.modern ? hall ? room : room >= 3 ? room : 1 : room >= 5 ? 3 : room == 4 ? 2 : room >= 2 ? room % 2 == 0 ? 2 : 1 : n == 3 ? 1 : 0;
            int start = from + (room - wide) / 2;
            boolean solid = p.modern && !hall && bays > 2 && Math.floorMod(Math.min(i, bays - 1 - i) + f, 3) == 1 && run.out != Direction.SOUTH;
            int low = y + (p.modern && !hall && (f > 0 || run.out == Direction.SOUTH) ? 1 : 2);
            int high = y + fh - (hall ? 2 : 1);
            if (hall) {
                low = y + Math.max(2, fh / 2 - 1);
            }
            boolean clear = true;
            for (int s = start - 1; s <= start + wide; s++) {
                clear &= !doorNear(run.x(s), run.z(s), f);
            }
            if (!clear && f == 0 && !hall || solid) {
                continue;
            }
            for (int s = 0; s < wide; s++) {
                int x = run.x(start + s);
                int z = run.z(start + s);
                if (!clear && low <= doorTop()) {
                    low = doorTop() + 1;
                }
                if (low <= high) {
                    c.fill(x, low, z, x, high, z, p.pane);
                }
            }
            if (i == stripe - 1 && posts[i + 1] < n - 1) {
                int x = run.x(posts[i + 1]);
                int z = run.z(posts[i + 1]);
                c.fill(x, y + (f == 0 ? 0 : 1), z, x, y + fh, z, p.accent);
            }
            if (!p.modern && !hall && fh <= 5) {
                ornaments(run, f, start, wide, low, high, room, from);
            }
        }
        terraceDoor(run, f);
    }

    /** Fensterbank, Blumenkasten und Läden. */
    private void ornaments(Run run, int f, int start, int wide, int low, int high, int room, int from) {
        int ox = run.out.getStepX();
        int oz = run.out.getStepZ();
        for (int s = 0; s < wide; s++) {
            int x = run.x(start + s) + ox;
            int z = run.z(start + s) + oz;
            if (f > 0 || low > 2) {
                c.soft(x, low - 1, z, Canvas.stairsDown(p.trim.stairs(), run.out.getOpposite()));
            } else {
                c.soft(x, low - 1, z, Canvas.slab(p.trim.slab(), true));
            }
        }
        if (room - wide < 2 || p.style.trapdoor == null) {
            return;
        }
        for (int side : new int[] {start - 1, start + wide}) {
            for (int y = low; y <= high; y++) {
                c.soft(run.x(side) + ox, y, run.z(side) + oz, p.style.trapdoor.defaultBlockState().setValue(TrapDoorBlock.FACING, run.out)
                        .setValue(TrapDoorBlock.OPEN, true).setValue(TrapDoorBlock.HALF, y == low ? Half.BOTTOM : Half.TOP));
            }
        }
    }

    private boolean doorNear(int x, int z, int f) {
        if (f != 0) {
            return false;
        }
        for (Door door : doors) {
            if (Math.abs(door.x - x) + Math.abs(door.z - z) == 0) {
                return true;
            }
        }
        return false;
    }

    private int doorTop() {
        return hall ? Math.min(5, fh - 2) + 1 : 3;
    }

    /** Tür auf ein begehbares Flachdach nebenan. */
    private void terraceDoor(Run run, int f) {
        if (f == 0 || run.length < 3 || lowRoof != RoofKind.FLAT && lowRoof != RoofKind.BATTLEMENT) {
            return;
        }
        for (int off = 0; off < run.length / 2; off++) {
            int i = run.length / 2 + (off % 2 == 0 ? off / 2 : -off / 2 - 1);
            int x = run.x(i);
            int z = run.z(i);
            int bx = x - run.out.getStepX();
            int bz = z - run.out.getStepZ();
            if (i > 0 && i < run.length - 1 && at(x + run.out.getStepX(), z + run.out.getStepZ()) == f
                    && at(x + run.out.getStepX() * 2, z + run.out.getStepZ() * 2) >= f && inside(bx, bz, f) && !reserved.get(f).contains(new Cell(bx, bz))) {
                door(x, f * fh + 1, z, run.out, false);
                c.set(x, f * fh + 3, z, wallAt(x, z, f));
                reserved.get(f).add(new Cell(bx, bz));
                return;
            }
        }
    }

    private BlockState wallAt(int x, int z, int f) {
        return p.wall(f, (x + z) / 7).defaultBlockState();
    }

    private void door(int x, int y, int z, Direction out, boolean right) {
        BlockState state = p.style.door.defaultBlockState().setValue(DoorBlock.HINGE, right ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT);
        state = state.setValue(DoorBlock.FACING, out.getOpposite());
        c.set(x, y, z, state);
        c.set(x, y + 1, z, state.setValue(DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
    }

    private boolean hasDoor(int x, int z) {
        return doorNear(x, z, 0);
    }

    private void entrance(Door door) {
        Direction out = door.out;
        Direction right = out.getOpposite().getClockWise();
        int x = door.x;
        int z = door.z;
        int ox = out.getStepX();
        int oz = out.getStepZ();
        int top = doorTop();
        boolean last = !hasDoor(x + right.getStepX(), z + right.getStepZ());
        boolean first = !hasDoor(x - right.getStepX(), z - right.getStepZ());
        Block surround = p.hasAccent && p.modern ? p.accent : p.frame;
        if (hall) {
            c.clear(x, 1, z, x, top - 1, z);
            c.set(x, 0, z, p.plinth.full());
        } else {
            door(x, 1, z, out, last && !first);
        }
        c.set(x, top, z, surround);
        for (int s : new int[] {first ? -1 : 0, last ? 1 : 0}) {
            int sx = x + right.getStepX() * s;
            int sz = z + right.getStepZ() * s;
            if (s != 0 && edge(sx, sz, 0)) {
                c.fill(sx, 1, sz, sx, top, sz, surround);
            }
        }
        c.set(x + ox, 0, z + oz, Canvas.stairs(p.plinth.stairs(), out.getOpposite()));
        c.clear(x + ox, 1, z + oz, x + ox, top - 1, z + oz);
        if (hall) {
            for (int s = first ? -1 : 0; s <= (last ? 1 : 0); s++) {
                for (int k = 1; k <= 2; k++) {
                    c.set(x + right.getStepX() * s + ox * k, top + 1, z + right.getStepZ() * s + oz * k, Canvas.slab(p.trim.slab(), false));
                }
            }
            return;
        }
        if (!porch) {
            return;
        }
        if (balcony && max > 1 && at(x + ox, z + oz) == 0 && inside(x - ox, z - oz, 1)) {
            balcony(door, right, first, last);
        } else {
            canopy(door, right, first, last);
        }
    }

    /** Vordach auf zwei Pfosten. */
    private void canopy(Door door, Direction right, boolean first, boolean last) {
        int ox = door.out.getStepX();
        int oz = door.out.getStepZ();
        for (int s = first ? -1 : 0; s <= (last ? 1 : 0); s++) {
            int x = door.x + right.getStepX() * s;
            int z = door.z + right.getStepZ() * s;
            for (int k = 1; k <= 2; k++) {
                if (p.modern) {
                    c.set(x + ox * k, 4, z + oz * k, Canvas.slab(p.trim.slab(), false));
                } else {
                    c.set(x + ox * k, k == 1 ? 4 : 3, z + oz * k, Canvas.stairs(p.roof.stairs(), door.out.getOpposite()));
                }
            }
            c.set(x + ox * 2, 0, z + oz * 2, s == 0 ? Canvas.stairs(p.plinth.stairs(), door.out.getOpposite()) : p.plinth.full().defaultBlockState());
            c.set(x + ox, 0, z + oz, p.plinth.full());
            if (s != 0) {
                c.fill(x + ox * 2, 1, z + oz * 2, x + ox * 2, p.modern ? 3 : 2, z + oz * 2, p.modern ? p.frame : p.fence);
            }
        }
        if (first && !p.modern) {
            c.set(door.x + ox, 3, door.z + oz, Canvas.hanging(p.lantern));
        }
    }

    private void balcony(Door door, Direction right, boolean first, boolean last) {
        int ox = door.out.getStepX();
        int oz = door.out.getStepZ();
        for (int s = first ? -2 : 0; s <= (last ? 2 : 0); s++) {
            int x = door.x + right.getStepX() * s;
            int z = door.z + right.getStepZ() * s;
            for (int k = 1; k <= 3; k++) {
                c.set(x + ox * k, fh, z + oz * k, k == 3 || Math.abs(s) == 2 ? p.trim.full() : p.floor);
                c.set(x + ox * k, 0, z + oz * k, k == 3 && Math.abs(s) < 2 ? Canvas.stairs(p.plinth.stairs(), door.out.getOpposite()) : p.plinth.full().defaultBlockState());
                c.clear(x + ox * k, fh + 1, z + oz * k, x + ox * k, fh + 3, z + oz * k);
                if (k == 3 || Math.abs(s) == 2) {
                    c.set(x + ox * k, fh + 1, z + oz * k, p.modern ? p.pane : p.fence);
                }
            }
            if (Math.abs(s) == 2) {
                c.fill(x + ox * 3, 1, z + oz * 3, x + ox * 3, fh - 1, z + oz * 3, p.frame);
            }
        }
        if (first) {
            door(door.x, fh + 1, door.z, door.out, false);
            reserved.get(1).add(new Cell(door.x - ox, door.z - oz));
            if (!p.modern) {
                c.set(door.x + ox * 2, fh - 1, door.z + oz * 2, Canvas.hanging(p.lantern));
            }
        }
    }

    // ---------------------------------------------------------------- Dach

    private List<List<Cell>> regions(int k) {
        return components((x, z) -> at(x, z) == k);
    }

    private List<List<Cell>> rooms(int f) {
        return components((x, z) -> inside(x, z, f));
    }

    private List<List<Cell>> components(Roofs.Area area) {
        boolean[][] seen = new boolean[w][d];
        List<List<Cell>> out = new ArrayList<>();
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                if (seen[x][z] || !area.has(x, z)) {
                    continue;
                }
                List<Cell> part = new ArrayList<>();
                Deque<Cell> open = new ArrayDeque<>();
                open.add(new Cell(x, z));
                seen[x][z] = true;
                while (!open.isEmpty()) {
                    Cell cell = open.poll();
                    part.add(cell);
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        int nx = cell.x + side.getStepX();
                        int nz = cell.z + side.getStepZ();
                        if (nx >= 0 && nz >= 0 && nx < w && nz < d && !seen[nx][nz] && area.has(nx, nz)) {
                            seen[nx][nz] = true;
                            open.add(new Cell(nx, nz));
                        }
                    }
                }
                out.add(part);
            }
        }
        return out;
    }

    private void roof(int k, List<Cell> cells) {
        Set<Cell> set = new HashSet<>(cells);
        Roofs.Area region = (x, z) -> set.contains(new Cell(x, z));
        Roofs.Area around = (x, z) -> {
            if (at(x, z) >= k) {
                return false;
            }
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    if (set.contains(new Cell(x + a, z + b))) {
                        return true;
                    }
                }
            }
            return false;
        };
        int x0 = cells.stream().mapToInt(Cell::x).min().orElse(0);
        int x1 = cells.stream().mapToInt(Cell::x).max().orElse(0);
        int z0 = cells.stream().mapToInt(Cell::z).min().orElse(0);
        int z1 = cells.stream().mapToInt(Cell::z).max().orElse(0);
        int span = Math.min(x1 - x0, z1 - z0) + 1;
        RoofKind kind = k < max ? lowRoof : span <= 8 && max > 2 ? towerRoof : mainRoof;
        int y = k * fh;
        if (kind == RoofKind.FLAT) {
            flat(k, cells, around);
            return;
        }
        if (kind == RoofKind.BATTLEMENT) {
            battlement(k, cells, around);
            return;
        }
        Roofs.Field field = new Roofs.Field(w, d, 2);
        List<Roofs.Rect> rects = kind == RoofKind.HIP ? List.of() : Roofs.split(w, d, region);
        int pitch = kind == RoofKind.STEEP && span <= 11 ? 4 : span > 19 ? 1 : 2;
        boolean square = kind == RoofKind.STEEP && Math.abs(x1 - x0 - z1 + z0) <= 2 && span <= 9;
        if (kind == RoofKind.HIP || square || rects.size() > 7) {
            Roofs.hip(field, pitch, pitch == 1 ? 14 : 9, region, around, (x, z) -> at(x, z) > k);
        } else {
            Roofs.gable(field, rects, pitch, region, around);
        }
        for (Cell cell : cells) {
            int top = y + Math.floorDiv(field.get(cell.x, cell.z), 2);
            boolean wall = edge(cell.x, cell.z, k - 1) && facesOut(cell, k);
            if (wall) {
                Block block = glass ? p.glass : p.wall(k, (cell.x + cell.z) / 7);
                c.fill(cell.x, y + 1, cell.z, cell.x, top - 1, cell.z, block);
            } else {
                c.clear(cell.x, hall ? y : y + 1, cell.z, cell.x, top - 1, cell.z);
            }
        }
        gableWindows(field, cells, k, y);
        BlockState pane = glass ? p.glass.defaultBlockState() : null;
        Roofs.build(c, field, 0, y, 0, p.roof, p.trim, pane);
        if (square && !glass) {
            finial(field, cells, y);
        }
        if (!hall && !glass) {
            atticLight(field, cells, k, y);
        }
    }

    private boolean facesOut(Cell cell, int k) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (at(cell.x + side.getStepX(), cell.z + side.getStepZ()) < k) {
                return true;
            }
        }
        return false;
    }

    private void gableWindows(Roofs.Field field, List<Cell> cells, int k, int y) {
        for (Cell cell : cells) {
            int u = field.get(cell.x, cell.z);
            if (u < 8 || glass) {
                continue;
            }
            for (Direction out : Direction.Plane.HORIZONTAL) {
                Direction side = out.getClockWise();
                int left = field.get(cell.x + side.getStepX(), cell.z + side.getStepZ());
                int right = field.get(cell.x - side.getStepX(), cell.z - side.getStepZ());
                boolean peak = left <= u && right <= u && (left < u || right < u);
                if (at(cell.x + out.getStepX(), cell.z + out.getStepZ()) < k && field.rim(cell.x + out.getStepX(), cell.z + out.getStepZ()) && peak) {
                    c.fill(cell.x, y + 2, cell.z, cell.x, y + Math.min(3, u / 2 - 2), cell.z, p.pane);
                }
            }
        }
    }

    private void finial(Roofs.Field field, List<Cell> cells, int y) {
        Cell best = cells.stream().max(Comparator.comparingInt(cell -> field.get(cell.x, cell.z))).orElseThrow();
        int top = y + Math.floorDiv(field.get(best.x, best.z), 2);
        c.set(best.x, top, best.z, p.trim.full());
        c.set(best.x, top + 1, best.z, p.fence);
        c.set(best.x, top + 2, best.z, Blocks.LIGHTNING_ROD);
    }

    private void atticLight(Roofs.Field field, List<Cell> cells, int k, int y) {
        List<Cell> high = cells.stream().filter(cell -> field.get(cell.x, cell.z) >= 6 && !edge(cell.x, cell.z, k - 1))
                .sorted(Comparator.comparingInt((Cell cell) -> -field.get(cell.x, cell.z))).toList();
        List<Cell> lit = new ArrayList<>();
        for (Cell cell : high) {
            if (lit.stream().noneMatch(l -> Math.abs(l.x - cell.x) + Math.abs(l.z - cell.z) < 8)) {
                lit.add(cell);
                c.set(cell.x, y + 1, cell.z, p.lantern);
            }
        }
    }

    private void flat(int k, List<Cell> cells, Roofs.Area around) {
        int y = k * fh;
        boolean terrace = k < max;
        for (Cell cell : cells) {
            boolean rim = facesOut(cell, k) || cornerOut(cell, k);
            if (!rim) {
                c.set(cell.x, y, cell.z, hall && !p.modern && skylight(cell) ? p.glass : terrace ? p.floor : p.modern ? p.deck : p.plinth.full());
            } else if (terrace) {
                c.set(cell.x, y + 1, cell.z, p.modern ? p.pane : p.fence);
            } else {
                c.set(cell.x, y + 1, cell.z, Canvas.slab(p.trim.slab(), false));
            }
        }
        if (hall) {
            if (p.modern) {
                lantern(cells, y);
            }
            return;
        }
        for (int x = -1; x <= w; x++) {
            for (int z = -1; z <= d; z++) {
                if (around.has(x, z)) {
                    c.soft(x, y, z, Canvas.slab(p.trim.slab(), true));
                }
            }
        }
        if (!terrace && p.modern) {
            roofGarden(cells, k, y);
        }
    }

    /** Aufgesetztes Lichtband in der Mitte des Hallendachs. */
    private void lantern(List<Cell> cells, int y) {
        int half = Math.max(1, w / 8);
        int x0 = w / 2 - half;
        int x1 = w - 1 - x0;
        int z0 = 4;
        int z1 = d - 5;
        if (x0 < 3 || z1 - z0 < 4) {
            return;
        }
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean rim = x == x0 || x == x1 || z == z0 || z == z1;
                boolean post = rim && (z - z0) % 5 == 0 && (x == x0 || x == x1) || (x == x0 || x == x1) && (z == z0 || z == z1);
                c.set(x, y, z, rim ? p.frame.defaultBlockState() : Canvas.AIR);
                c.fill(x, y + 1, z, x, y + 2, z, rim ? post ? p.frame : p.glass : Blocks.AIR);
                c.set(x, y + 3, z, rim ? p.hasAccent ? p.accent : p.frame : p.wall(1, 0));
            }
        }
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                c.soft(x, y + 3, z, Canvas.slab(p.trim.slab(), true));
            }
        }
    }

    /** Oberlichter: lange Glasstreifen im Hallendach. */
    private boolean skylight(Cell cell) {
        int m = Math.floorMod(cell.x, 6);
        return at(cell.x - 2, cell.z) > 0 && at(cell.x + 2, cell.z) > 0 && at(cell.x, cell.z - 3) > 0 && at(cell.x, cell.z + 3) > 0
                && (m == 2 || m == 3) && Math.floorMod(cell.z, 8) != 0;
    }

    private void roofGarden(List<Cell> cells, int k, int y) {
        for (Cell cell : cells) {
            if (facesOut(cell, k) || cornerOut(cell, k) || !planter(cell, k)) {
                continue;
            }
            c.set(cell.x, y + 1, cell.z, Canvas.leaves(p.style.leaves));
        }
    }

    /** Grünstreifen am Dachrand, in jeder Ecke unterbrochen. */
    private boolean planter(Cell cell, int k) {
        boolean near = false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int x = cell.x + side.getStepX();
            int z = cell.z + side.getStepZ();
            near |= at(x, z) == k && facesOut(new Cell(x, z), k);
        }
        return near && Math.floorMod(cell.x + cell.z, 7) < 3;
    }

    private boolean cornerOut(Cell cell, int k) {
        for (int a = -1; a <= 1; a += 2) {
            for (int b = -1; b <= 1; b += 2) {
                if (at(cell.x + a, cell.z + b) < k) {
                    return true;
                }
            }
        }
        return false;
    }

    private void battlement(int k, List<Cell> cells, Roofs.Area around) {
        int y = k * fh;
        for (Cell cell : cells) {
            c.set(cell.x, y, cell.z, edge(cell.x, cell.z, k - 1) ? p.plinth.full() : p.floor);
            c.clear(cell.x, y + 1, cell.z, cell.x, y + 2, cell.z);
        }
        for (int x = -1; x <= w; x++) {
            for (int z = -1; z <= d; z++) {
                if (!around.has(x, z)) {
                    continue;
                }
                Direction in = null;
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    if (at(x + side.getStepX(), z + side.getStepZ()) == k) {
                        in = side;
                    }
                }
                if (in == null) {
                    in = at(x + 1, z + 1) == k || at(x + 1, z - 1) == k ? Direction.EAST : Direction.WEST;
                }
                c.set(x, y, z, Canvas.stairsDown(p.trim.stairs(), in));
                c.set(x, y + 1, z, p.wall(1, (x + z) / 7));
                if (Math.floorMod(x + z, 2) == 0) {
                    c.set(x, y + 2, z, p.wall(1, (x + z) / 7));
                } else {
                    c.set(x, y + 2, z, Canvas.slab(p.trim.slab(), false));
                }
            }
        }
        // Leiter aufs Dach, wenn es innen Platz gibt
        List<Cell> room = cells.stream().filter(cell -> inside(cell.x, cell.z, k - 1)).toList();
        if (!room.isEmpty() && ladder(k - 1, room)) {
            for (Cell cell : room) {
                if (c.get(cell.x, y, cell.z).getBlock() instanceof LadderBlock) {
                    Direction facing = c.get(cell.x, y, cell.z).getValue(LadderBlock.FACING);
                    c.set(cell.x, y, cell.z, p.style.trapdoor.defaultBlockState().setValue(TrapDoorBlock.FACING, facing).setValue(TrapDoorBlock.HALF, Half.TOP));
                }
            }
        }
        List<Cell> lit = new ArrayList<>();
        for (Cell cell : cells) {
            if (facesOut(cell, k) && corner(cell.x, cell.z, k - 1) && lit.stream().noneMatch(l -> Math.abs(l.x - cell.x) + Math.abs(l.z - cell.z) < 6)) {
                lit.add(cell);
                c.soft(cell.x, y + 1, cell.z, p.lantern.defaultBlockState());
            }
        }
    }

    // ---------------------------------------------------------------- Treppen und Licht

    private void stairs(int f, List<Cell> room) {
        Set<Cell> up = new HashSet<>(room);
        Set<Cell> busy = reserved.get(f);
        Set<Cell> busyUp = reserved.get(f + 1);
        Cell best = null;
        Direction bestDir = null;
        double score = -1;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            for (Cell start : room) {
                boolean ok = true;
                int walls = 0;
                for (int i = -1; i <= fh && ok; i++) {
                    Cell cell = new Cell(start.x + dir.getStepX() * i, start.z + dir.getStepZ() * i);
                    ok = inside(cell.x, cell.z, f) && !busy.contains(cell) && (i < 0 || up.contains(cell) && !busyUp.contains(cell));
                    Direction side = dir.getClockWise();
                    walls += edge(cell.x + side.getStepX(), cell.z + side.getStepZ(), f) || edge(cell.x - side.getStepX(), cell.z - side.getStepZ(), f) ? 1 : 0;
                }
                double value = walls + random.nextDouble() * 0.9;
                if (ok && value > score) {
                    score = value;
                    best = start;
                    bestDir = dir;
                }
            }
        }
        if (best == null) {
            ladder(f, room);
            return;
        }
        int y = f * fh;
        for (int i = -1; i <= fh; i++) {
            Cell cell = new Cell(best.x + bestDir.getStepX() * i, best.z + bestDir.getStepZ() * i);
            busy.add(cell);
            if (i >= 0) {
                busyUp.add(cell);
            }
            if (i < 0 || i >= fh) {
                continue;
            }
            c.set(cell.x, y + 1 + i, cell.z, Canvas.stairs(p.trim.stairs(), bestDir));
            if (i > 0 && i < fh - 1) {
                c.set(cell.x, y + i, cell.z, Canvas.stairsDown(p.trim.stairs(), bestDir.getOpposite()));
            }
            if (i < fh - 1) {
                // Auch über der ersten Stufe offen, sonst stößt man sich beim Hochgehen den Kopf
                c.set(cell.x, y + fh, cell.z, Canvas.AIR);
            }
        }
    }

    private boolean ladder(int f, List<Cell> room) {
        for (Cell cell : room) {
            if (!inside(cell.x, cell.z, f) || reserved.get(f).contains(cell) || f + 1 <= max && f + 1 < reserved.size() && reserved.get(f + 1).contains(cell)) {
                continue;
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                int bx = cell.x + side.getStepX();
                int bz = cell.z + side.getStepZ();
                Direction turn = side.getClockWise();
                boolean nook = edge(cell.x + turn.getStepX(), cell.z + turn.getStepZ(), f) || edge(cell.x - turn.getStepX(), cell.z - turn.getStepZ(), f);
                if (!edge(bx, bz, f) || !nook || !inside(cell.x - side.getStepX(), cell.z - side.getStepZ(), f)) {
                    continue;
                }
                int y = f * fh;
                for (int i = 1; i <= fh; i++) {
                    if (c.get(bx, y + i, bz).is(p.pane)) {
                        c.set(bx, y + i, bz, wallAt(bx, bz, f));
                    }
                    c.set(cell.x, y + i, cell.z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, side.getOpposite()));
                }
                // Auch der Platz davor bleibt frei, sonst verstellen Möbel die Leiter
                Cell front = new Cell(cell.x - side.getStepX(), cell.z - side.getStepZ());
                for (int g = f; g <= f + 1 && g < reserved.size(); g++) {
                    reserved.get(g).add(cell);
                    reserved.get(g).add(front);
                }
                return true;
            }
        }
        return false;
    }

    private int depth(Cell cell, int f) {
        int n = 1;
        while (inside(cell.x - n, cell.z, f) && inside(cell.x + n, cell.z, f) && inside(cell.x, cell.z - n, f) && inside(cell.x, cell.z + n, f)) {
            n++;
        }
        return n;
    }

    private void light(int f, List<Cell> room) {
        List<Cell> order = new ArrayList<>(room);
        if (!hall) {
            order.sort(Comparator.comparingInt(cell -> -Math.min(3, depth(cell, f))));
        }
        List<Cell> lit = new ArrayList<>();
        int ceiling = (f + 1) * fh;
        for (Cell cell : order) {
            if (reserved.get(f).contains(cell) && !hall || f + 1 < reserved.size() && reserved.get(f + 1).contains(cell)
                    || lit.stream().anyMatch(l -> Math.max(Math.abs(l.x - cell.x), Math.abs(l.z - cell.z)) < 6)) {
                continue;
            }
            if (hall) {
                if (Math.floorMod(cell.x, 6) != 2 || Math.floorMod(cell.z, 6) != 2) {
                    continue;
                }
                c.set(cell.x, 0, cell.z, p.modern ? Blocks.SEA_LANTERN : Blocks.SHROOMLIGHT);
            } else if (p.modern || glass) {
                if (!glass) {
                    c.set(cell.x, ceiling, cell.z, Blocks.SEA_LANTERN);
                }
            } else {
                c.set(cell.x, ceiling - 1, cell.z, Canvas.hanging(p.lantern));
            }
            lit.add(cell);
        }
        if (hall) {
            hallFloor(room, f);
        }
    }

    /** Farbige Linie rundum, dahinter ist Platz für Maschinen an der Wand. */
    private void hallFloor(List<Cell> room, int f) {
        for (Cell cell : room) {
            if (depthTo(cell, f) == 3 && !c.get(cell.x, 0, cell.z).is(Blocks.SEA_LANTERN)) {
                c.set(cell.x, 0, cell.z, p.accent);
            }
        }
    }

    private int depthTo(Cell cell, int f) {
        for (int n = 1; n <= 4; n++) {
            for (int a = -n; a <= n; a++) {
                for (int b = -n; b <= n; b++) {
                    if (Math.max(Math.abs(a), Math.abs(b)) == n && !inside(cell.x + a, cell.z + b, f)) {
                        return n;
                    }
                }
            }
        }
        return 5;
    }

    private void plantBushes() {
        for (Run run : runs(0)) {
            for (int i = 0; i < run.length; i++) {
                int x = run.x(i) + run.out.getStepX();
                int z = run.z(i) + run.out.getStepZ();
                boolean way = false;
                for (Door door : doors) {
                    way |= Math.abs(door.x - x) + Math.abs(door.z - z) < 4;
                }
                if (!way && random.nextInt(5) < 2 && c.empty(x, 0, z) && c.empty(x, 1, z)) {
                    c.set(x, 0, z, Canvas.leaves(p.style.leaves));
                }
            }
        }
    }

    BlockPos front() {
        return doors.isEmpty() ? null : new BlockPos(doors.get(doors.size() / 2).x, 0, doors.get(doors.size() / 2).z);
    }
}
