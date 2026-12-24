package io.github.stanis360.luftschloss.build;

import io.github.stanis360.luftschloss.plan.Mat;
import io.github.stanis360.luftschloss.plan.RoofKind;
import java.util.List;
import java.util.function.IntToDoubleFunction;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Bauten, die kein normales Haus sind. Alle stehen im Feld von (0, 0) bis (w - 1, d - 1), der Sockel liegt auf 0. */
final class Landmarks {
    private Landmarks() {}

    static BlockState pillar(Block block) {
        return block.defaultBlockState();
    }

    private static boolean in(int dx, int dz, double r) {
        return dx * dx + dz * dz <= (r + 0.35) * (r + 0.35);
    }

    private static boolean ring(int dx, int dz, double r) {
        if (!in(dx, dz, r)) {
            return false;
        }
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                if (!in(dx + a, dz + b, r)) {
                    return true;
                }
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- Runde Türme

    interface Skin {
        Block at(int y, int dx, int dz);
    }

    /** Runder Turm mit Böden, Wendelleiter am Mittelpfeiler, Fenstern und Tür im Süden. Liefert die Höhe des obersten Bodens. */
    static int round(Canvas c, Palette p, int cx, int cz, int floors, int fh, IntToDoubleFunction shape, Skin skin, boolean furniture, RandomSource random) {
        // Das Erdgeschoss ist gerade, damit die Tür in einer Wand sitzt
        IntToDoubleFunction radius = y -> shape.applyAsDouble(y < fh ? 0 : y);
        int top = floors * fh;
        for (int y = 0; y <= top; y++) {
            double r = radius.applyAsDouble(y);
            int n = (int) Math.ceil(r) + 1;
            boolean deck = y % fh == 0;
            for (int dx = -n; dx <= n; dx++) {
                for (int dz = -n; dz <= n; dz++) {
                    if (!in(dx, dz, r)) {
                        continue;
                    }
                    if (ring(dx, dz, r)) {
                        boolean axis = dx == 0 || dz == 0;
                        boolean window = axis && y % fh >= 2 && y % fh <= 3 && y < top && !(y < fh && dz > 0);
                        c.set(cx + dx, y, cz + dz, y == 0 ? p.plinth.full() : window ? p.pane : skin.at(y, dx, dz));
                    } else {
                        c.set(cx + dx, y, cz + dz, deck ? p.floor.defaultBlockState() : Canvas.AIR);
                    }
                }
            }
        }
        c.fill(cx, 1, cz, cx, top, cz, p.frame);
        for (int y = 1; y <= top; y++) {
            c.set(cx, y, cz - 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        }
        int r0 = (int) Math.floor(radius.applyAsDouble(1) + 0.35);
        for (int x = -1; x <= 1; x++) {
            c.set(cx + x, 3, cz + r0, p.hasAccent && p.modern ? p.accent : p.frame);
            if (x != 0) {
                c.fill(cx + x, 1, cz + r0, cx + x, 2, cz + r0, p.hasAccent && p.modern ? p.accent : p.frame);
            }
        }
        BlockState door = p.style.door.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
        c.set(cx, 1, cz + r0, door);
        c.set(cx, 2, cz + r0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        for (int x = -1; x <= 1; x++) {
            c.set(cx + x, 0, cz + r0 + 1, Canvas.stairs(p.plinth.stairs(), Direction.NORTH));
        }
        for (int f = 0; f < floors; f++) {
            int y = f * fh;
            for (int s = -1; s <= 1; s += 2) {
                if (radius.applyAsDouble(y + fh - 1) >= 3) {
                    if (p.modern) {
                        c.set(cx + 2 * s, y + fh, cz, Blocks.SEA_LANTERN);
                    } else {
                        c.set(cx + 2 * s, y + fh - 1, cz, Canvas.hanging(p.lantern));
                    }
                } else {
                    c.set(cx + s, y + fh, cz, p.modern ? Blocks.SEA_LANTERN : Blocks.SHROOMLIGHT);
                }
            }
            if (furniture && radius.applyAsDouble(y + 1) >= 4) {
                Block[] set = {Blocks.BARREL, Blocks.BOOKSHELF, Blocks.CRAFTING_TABLE, Blocks.CARTOGRAPHY_TABLE, Blocks.CHISELED_BOOKSHELF};
                int e = (int) Math.floor(radius.applyAsDouble(y + 1) * 0.70);
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sz = -1; sz <= 1; sz += 2) {
                        if (c.empty(cx + sx * (e - 1), y + 1, cz + sz * (e - 1))) {
                            c.set(cx + sx * (e - 1), y + 1, cz + sz * (e - 1), set[random.nextInt(set.length)]);
                        }
                    }
                }
            }
        }
        return top;
    }

    /** Kegeldach. */
    static int cone(Canvas c, int cx, int y0, int cz, double r, int pitch, Mat roof, Mat trim) {
        int n = (int) Math.ceil(r) + 2;
        Roofs.Field field = new Roofs.Field(2 * n + 1, 2 * n + 1, 1);
        int top = 0;
        for (int dx = -n; dx <= n; dx++) {
            for (int dz = -n; dz <= n; dz++) {
                if (in(dx, dz, r + 1)) {
                    int t = (int) Math.max(0, Math.floor(r + 1.35 - Math.sqrt(dx * dx + dz * dz)));
                    field.raise(dx + n, dz + n, t * pitch, !in(dx, dz, r));
                    top = Math.max(top, t * pitch / 2);
                }
            }
        }
        Roofs.build(c, field, cx - n, y0, cz - n, roof, trim, null);
        return y0 + top;
    }

    static void tower(Canvas c, Palette p, int w, int floors, RoofKind roof, boolean furniture, RandomSource random) {
        int m = w / 2;
        double r = m - 1.0;
        int fh = 4;
        int bands = p.hasAccent ? 2 : 3;
        int top = round(c, p, m, m, floors, fh, y -> r, (y, dx, dz) -> y % (fh * bands) == 0 ? p.hasAccent && p.modern ? p.accent : p.frame : p.wall(y / fh, y / fh), furniture, random);
        double wide = r + 1;
        for (int dx = -m - 1; dx <= m + 1; dx++) {
            for (int dz = -m - 1; dz <= m + 1; dz++) {
                if (in(dx, dz, wide) && !in(dx, dz, r)) {
                    Direction in = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Direction.WEST : Direction.EAST : dz > 0 ? Direction.NORTH : Direction.SOUTH;
                    c.set(m + dx, top, m + dz, Canvas.stairsDown(p.trim.stairs(), in));
                }
            }
        }
        if (roof == RoofKind.FLAT || roof == RoofKind.BATTLEMENT) {
            for (int dx = -m; dx <= m; dx++) {
                for (int dz = -m; dz <= m; dz++) {
                    if (ring(dx, dz, wide)) {
                        if (p.modern && roof == RoofKind.FLAT) {
                            c.set(m + dx, top + 1, m + dz, p.pane);
                        } else {
                            c.set(m + dx, top + 1, m + dz, p.wall(1, 0));
                            if (Math.floorMod(dx + dz, 2) == 0) {
                                c.set(m + dx, top + 2, m + dz, p.wall(1, 0));
                            }
                        }
                    }
                }
            }
            c.fill(m, top + 1, m, m, top + 3, m, p.frame);
            c.set(m, top + 4, m, p.modern ? Blocks.SEA_LANTERN : p.lantern);
            c.set(m, top, m - 1, p.style.trapdoor.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                    .setValue(BlockStateProperties.HALF, net.minecraft.world.level.block.state.properties.Half.TOP));
            return;
        }
        // Offene Aussicht unter dem Kegeldach
        for (int dx = -m; dx <= m; dx++) {
            for (int dz = -m; dz <= m; dz++) {
                if (ring(dx, dz, r)) {
                    boolean post = (dx + dz) % 2 == 0;
                    c.set(m + dx, top + 1, m + dz, post ? p.frame : p.fence);
                    c.set(m + dx, top + 2, m + dz, post ? p.frame.defaultBlockState() : Canvas.AIR);
                    c.set(m + dx, top + 3, m + dz, p.frame);
                }
            }
        }
        int peak = cone(c, m, top + 4, m, r, roof == RoofKind.GABLE || roof == RoofKind.HIP ? 2 : 4, p.roof, p.trim);
        c.set(m, peak + 1, m, p.fence);
        c.set(m, peak + 2, m, Blocks.LIGHTNING_ROD);
        c.set(m, top + 3, m, p.lantern == Blocks.SEA_LANTERN ? p.lantern.defaultBlockState() : Canvas.hanging(p.lantern));
        c.set(m, top + 4, m, p.frame);
        for (int s = -1; s <= 1; s += 2) {
            c.set(m + s, top + 1, m, p.lantern);
        }
    }

    static void lighthouse(Canvas c, Palette p, int w, int floors, boolean furniture, RandomSource random) {
        int m = w / 2;
        double r0 = m - 0.5;
        double r1 = Math.max(2.6, r0 * 0.62);
        int fh = 4;
        int height = floors * fh;
        Block stripe = p.hasAccent ? p.accent : p.modern ? p.frame : Blocks.RED_CONCRETE;
        Block light = p.modern || p.hasAccent ? p.wall(1, 0) : Blocks.WHITE_CONCRETE;
        int top = round(c, p, m, m, floors, fh, y -> r0 + (r1 - r0) * y / height, (y, dx, dz) -> (y - 1) / 5 % 2 == 0 ? light : stripe, furniture, random);
        double deck = r1 + 1.6;
        int n = (int) Math.ceil(deck) + 1;
        for (int dx = -n; dx <= n; dx++) {
            for (int dz = -n; dz <= n; dz++) {
                if (in(dx, dz, deck) && !(dx == 0 && dz == -1)) {
                    c.set(m + dx, top, m + dz, p.trim.full());
                }
                if (ring(dx, dz, deck)) {
                    c.set(m + dx, top + 1, m + dz, p.modern ? p.pane : p.fence);
                }
                if (ring(dx, dz, r1 - 0.6)) {
                    boolean gap = dx == 0 && dz > 0;
                    c.fill(m + dx, top + 1, m + dz, m + dx, top + 4, m + dz, p.glass);
                    if (gap) {
                        c.clear(m + dx, top + 1, m + dz, m + dx, top + 2, m + dz);
                    }
                }
            }
        }
        c.set(m, top + 1, m, p.frame);
        c.fill(m, top + 2, m, m, top + 3, m, Blocks.SEA_LANTERN);
        c.set(m, top + 4, m, p.frame);
        int peak = cone(c, m, top + 5, m, r1, 2, p.roof, p.trim);
        c.set(m, peak + 1, m, Blocks.LIGHTNING_ROD);
    }

    static void windmill(Canvas c, Palette p, int w, int floors, boolean furniture, RandomSource random) {
        int m = w / 2;
        double r0 = m;
        double r1 = Math.max(2.8, m * 0.62);
        int fh = 4;
        int height = floors * fh;
        int top = round(c, p, m, m, floors, fh, y -> r0 + (r1 - r0) * y / height,
                (y, dx, dz) -> y < fh ? p.modern ? p.base : p.plinth.full() : y % fh == 0 ? p.frame : p.wall(y / fh, 0), furniture, random);
        int peak = cone(c, m, top + 1, m, r1, 2, p.roof, p.trim);
        c.set(m, peak + 1, m, Blocks.LIGHTNING_ROD);
        // Flügel vor der Südseite
        int hub = top - 1;
        int z = m + (int) Math.ceil(r1) + 2;
        c.fill(m, hub, m + 1, m, hub, z, Canvas.log(p.style.trunk, Direction.Axis.Z));
        int length = Math.min(hub - 3, m + 5);
        Block sail = p.hasAccent ? Palette.dyed(p.color, "wool") : Blocks.WHITE_WOOL;
        for (Direction dir : new Direction[] {Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST}) {
            Direction side = dir.getAxis() == Direction.Axis.Y ? dir == Direction.UP ? Direction.EAST : Direction.WEST : dir == Direction.EAST ? Direction.DOWN : Direction.UP;
            for (int i = 1; i <= length; i++) {
                int x = m + dir.getStepX() * i;
                int y = hub + dir.getStepY() * i;
                BlockState beam = p.style.trunk.defaultBlockState();
                c.set(x, y, z, beam.setValue(RotatedPillarBlock.AXIS, dir.getAxis()));
                if (i > 1) {
                    c.set(x + side.getStepX(), y + side.getStepY(), z, i % 4 == 1 ? p.style.frame : sail);
                    c.set(x + side.getStepX() * 2, y + side.getStepY() * 2, z, sail);
                }
            }
        }
        c.set(m, hub, z + 1, p.hasAccent ? p.accent : p.trim.full());
    }

    // ---------------------------------------------------------------- Tempel und Pagode

    static void temple(Canvas c, Palette p, int w, int d, int floors) {
        for (int s = 0; s < 3; s++) {
            for (int x = s; x < w - s; x++) {
                for (int z = s; z < d - s; z++) {
                    Direction in = z == d - 1 - s ? Direction.NORTH : z == s ? Direction.SOUTH : x == s ? Direction.EAST : x == w - 1 - s ? Direction.WEST : null;
                    c.set(x, s, z, in == null || s == 2 && false ? p.plinth.full().defaultBlockState() : Canvas.stairs(p.plinth.stairs(), in));
                }
            }
        }
        int x0 = 3;
        int z0 = 3;
        int x1 = w - 4;
        int z1 = d - 4;
        c.fill(x0, 2, z0, x1, 2, z1, p.floor);
        int top = 5 + floors * 2;
        c.clear(x0, 3, z0, x1, top, z1);
        int nx = Math.max(2, Math.round((x1 - x0) / 3f));
        int nz = Math.max(2, Math.round((z1 - z0) / 3f));
        for (int i = 0; i <= nx; i++) {
            for (int j = 0; j <= nz; j++) {
                if (i != 0 && j != 0 && i != nx && j != nz) {
                    continue;
                }
                int x = i * 2 <= nx ? x0 + Math.round(i * (x1 - x0) / (float) nx) : x1 - Math.round((nx - i) * (x1 - x0) / (float) nx);
                int z = j * 2 <= nz ? z0 + Math.round(j * (z1 - z0) / (float) nz) : z1 - Math.round((nz - j) * (z1 - z0) / (float) nz);
                c.fill(x, 3, z, x, top, z, p.frame);
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    c.soft(x + side.getStepX(), top, z + side.getStepZ(), Canvas.stairsDown(p.trim.stairs(), side.getOpposite()));
                }
            }
        }
        // Innenraum mit Säulengang außen herum
        int a0 = x0 + 3;
        int a1 = x1 - 3;
        int b0 = z0 + 3;
        int b1 = z1 - 4;
        if (a1 - a0 >= 4 && b1 - b0 >= 4) {
            c.walls(a0, 3, b0, a1, top, b1, p.wall(1, 0));
            c.posts(a0, 3, b0, a1, top, b1, p.trim.full());
            int cx = (a0 + a1) / 2;
            int e = (a1 - a0) % 2;
            c.clear(cx - 1, 3, b1, cx + 1 + e, top - 2, b1);
            c.fill(cx, 2, b0 + 2, cx + e, 2, d - 5, p.accent);
            c.fill(cx - 1, 3, b0 + 1, cx + 1 + e, 3, b0 + 1, p.trim.full());
            c.fill(cx, 4, b0 + 1, cx + e, 4, b0 + 1, p.lantern);
        }
        c.fill(x0 - 1, top + 1, z0 - 1, x1 + 1, top + 1, z1 + 1, p.trim.full());
        for (int x = x0 + 2; x < x1 - 1; x += 5) {
            for (int z = z0 + 1; z < z1; z += 5) {
                c.set(x, top + 1, z, p.modern ? Blocks.SEA_LANTERN : Blocks.OCHRE_FROGLIGHT);
            }
        }
        Roofs.Rect all = new Roofs.Rect(x0 - 1, z0 - 1, x1 + 1, z1 + 1, false);
        Roofs.Field field = new Roofs.Field(w, d, 1);
        Roofs.gable(field, List.of(all), 1, (x, z) -> true, (x, z) -> true);
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            int t = field.get(x, z0) / 2;
            for (int z : new int[] {z0 - 1, z1 + 1}) {
                if (t > 1) {
                    c.fill(x, top + 2, z, x, top + t, z, p.wall(1, 0));
                }
            }
        }
        int mid = (x0 + x1) / 2;
        Roofs.build(c, field, 0, top + 1, 0, p.roof, p.trim, null);
        if (field.get(mid, z0) >= 6) {
            c.fill(mid, top + 2, z1 + 1, mid + (x1 - x0) % 2, top + 2, z1 + 1, p.accent);
        }
    }

    static void pagoda(Canvas c, Palette p, int w, int floors, boolean furniture, RandomSource random) {
        int m = w / 2;
        int fh = 5;
        int half = m - 2;
        int shrink = half - 2 >= floors ? 1 : 0;
        for (int f = 0; f < floors; f++) {
            int r = Math.max(2, shrink == 1 ? half - f * Math.max(1, (half - 2) / floors) : half - f * (half - 2) / Math.max(1, floors - 1));
            int next = f + 1 < floors ? Math.max(2, shrink == 1 ? half - (f + 1) * Math.max(1, (half - 2) / floors) : half - (f + 1) * (half - 2) / Math.max(1, floors - 1)) : -1;
            int y = f * fh;
            c.fill(m - r, y, m - r, m + r, y, m + r, f == 0 ? p.plinth.full() : p.floor);
            c.fill(m - r + 1, y, m - r + 1, m + r - 1, y, m + r - 1, p.floor);
            c.walls(m - r, y + 1, m - r, m + r, y + 4, m + r, p.wall(f, f));
            c.clear(m - r + 1, y + 1, m - r + 1, m + r - 1, y + 4, m + r - 1);
            c.posts(m - r, y + 1, m - r, m + r, y + 4, m + r, p.frame);
            c.walls(m - r, y + 4, m - r, m + r, y + 4, m + r, p.hasAccent ? p.accent : p.frame);
            for (int s = -r + 2; s <= r - 2; s++) {
                if (r < 4 || Math.floorMod(s, 3) != 2 || Math.abs(s) < 2) {
                    c.fill(m + s, y + 2, m - r, m + s, y + 3, m - r, p.pane);
                    c.fill(m - r, y + 2, m + s, m - r, y + 3, m + s, p.pane);
                    c.fill(m + r, y + 2, m + s, m + r, y + 3, m + s, p.pane);
                    if (f > 0) {
                        c.fill(m + s, y + 2, m + r, m + s, y + 3, m + r, p.pane);
                    }
                }
            }
            // Geschwungenes Vordach, das bis unter das nächste Stockwerk reicht
            int size = 2 * r + 1;
            Roofs.Field field = new Roofs.Field(size, size, 2);
            for (int x = -2; x < size + 2; x++) {
                for (int z = -2; z < size + 2; z++) {
                    int t = Math.min(Math.min(x, z), Math.min(size - 1 - x, size - 1 - z)) + 2;
                    int gap = r - Math.max(Math.abs(x - r), Math.abs(z - r));
                    if (next < 0 || r - gap > next) {
                        field.raise(x, z, next < 0 ? t * (t > 2 ? 2 : 2) : Math.min(t, 2 + r - next) * 2, t == 0);
                    }
                }
            }
            Roofs.build(c, field, m - r, y + 4, m - r, p.roof, p.trim, null);
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sz = -1; sz <= 1; sz += 2) {
                    int x = m + sx * (r + 2);
                    int z = m + sz * (r + 2);
                    c.set(x, y + 4, z, p.trim.full());
                    c.set(x, y + 5, z, Canvas.slab(p.trim.slab(), false));
                    c.set(x, y + 3, z, Canvas.hanging(p.modern ? Blocks.LANTERN : p.lantern));
                }
            }
            if (next < 0) {
                c.fill(m, y + 6 + r, m, m, y + 9 + r, m, p.fence);
                c.set(m, y + 9 + r, m, p.hasAccent ? p.accent : Blocks.LIGHTNING_ROD);
            }
            c.set(m + 1, y, m, p.modern ? Blocks.SEA_LANTERN : Blocks.SHROOMLIGHT);
            if (furniture && r > 3) {
                c.set(m - r + 1, y + 1, m - r + 1, Blocks.BARREL);
                c.set(m + r - 1, y + 1, m - r + 1, Blocks.BOOKSHELF);
                c.set(m + r - 1, y + 1, m + r - 1, random.nextBoolean() ? Blocks.CRAFTING_TABLE : Blocks.LOOM);
                c.set(m - r + 1, y + 1, m + r - 1, Blocks.POTTED_BAMBOO);
            }
        }
        int high = (floors - 1) * fh;
        c.fill(m, 1, m, m, high + 1, m, p.frame);
        for (int y = 1; y <= high; y++) {
            c.set(m, y, m - 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        }
        BlockState door = p.style.door.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
        c.fill(m - 1, 1, m + half, m + 1, 3, m + half, p.frame);
        c.set(m, 1, m + half, door);
        c.set(m, 2, m + half, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        c.fill(m - 1, 0, m + half + 1, m + 1, 0, m + half + 1, Canvas.stairs(p.plinth.stairs(), Direction.NORTH));
    }

    // ---------------------------------------------------------------- Kleine Bauten

    static void pavilion(Canvas c, Palette p, int w, int d, int floors, RoofKind roof) {
        int top = 3 + floors;
        c.fill(0, 0, 0, w - 1, 0, d - 1, p.plinth.full());
        c.fill(1, 0, 1, w - 2, 0, d - 2, p.floor);
        c.clear(1, 1, 1, w - 2, top, d - 2);
        for (int x = 1; x < w - 1; x++) {
            for (int z = 1; z < d - 1; z++) {
                boolean ex = x == 1 || x == w - 2;
                boolean ez = z == 1 || z == d - 2;
                if (!ex && !ez) {
                    continue;
                }
                boolean open = ez && Math.abs(2 * x - (w - 1)) <= 3 || ex && Math.abs(2 * z - (d - 1)) <= 3;
                if (ex && ez) {
                    c.fill(x, 1, z, x, top, z, p.frame);
                } else if (!open) {
                    c.set(x, 1, z, p.fence);
                }
                c.set(x, top, z, p.hasAccent ? p.accent : p.frame);
            }
        }
        for (int x = Math.max(0, w / 2 - 1); x <= Math.min(w - 1, w / 2 + (w % 2 == 0 ? 0 : 1)); x++) {
            c.set(x, 0, d - 1, Canvas.stairs(p.plinth.stairs(), Direction.NORTH));
            c.set(x, 0, 0, Canvas.stairs(p.plinth.stairs(), Direction.SOUTH));
        }
        if (roof == RoofKind.FLAT || roof == RoofKind.BATTLEMENT) {
            c.fill(0, top + 1, 0, w - 1, top + 1, d - 1, Canvas.slab(p.trim.slab(), false));
            c.fill(2, top + 1, 2, w - 3, top + 1, d - 3, p.glass);
            c.walls(1, top + 1, 1, w - 2, top + 1, d - 2, p.trim.full());
        } else {
            Roofs.Field field = new Roofs.Field(w, d, 1);
            Roofs.Area all = (x, z) -> x > 0 && z > 0 && x < w - 1 && z < d - 1;
            Roofs.hip(field, roof == RoofKind.STEEP ? 4 : 2, 12, all, (x, z) -> x >= 0 && z >= 0 && x < w && z < d && !all.has(x, z), (x, z) -> false);
            Roofs.build(c, field, 0, top + 1, 0, p.roof, p.trim, null);
        }
        int cx = w / 2;
        int cz = d / 2;
        c.set(cx, 0, cz, p.modern ? Blocks.SEA_LANTERN : Blocks.SHROOMLIGHT);
        c.set(cx, 1, cz, Canvas.slab(p.trim.slab(), true));
        c.set(cx, 2, cz, Blocks.POTTED_AZALEA);
        c.set(cx - 1, 1, cz, Canvas.stairs(p.trim.stairs(), Direction.WEST));
        c.set(cx + 1, 1, cz, Canvas.stairs(p.trim.stairs(), Direction.EAST));
    }

    static void fountain(Canvas c, Palette p, int w, int floors) {
        int m = w / 2;
        double r = m - 0.2;
        Block dark = p.plinth.full();
        c.disc(m, 0, m, r + 0.2, dark.defaultBlockState());
        for (int dx = -m; dx <= m; dx++) {
            for (int dz = -m; dz <= m; dz++) {
                if (!in(dx, dz, r)) {
                    continue;
                }
                if (ring(dx, dz, r)) {
                    c.set(m + dx, 1, m + dz, p.hasAccent ? p.accent : p.trim.full());
                    if (dx * dz == 0 || Math.abs(dx) == Math.abs(dz)) {
                        c.set(m + dx, 2, m + dz, p.lantern);
                    }
                } else {
                    c.set(m + dx, 0, m + dz, (dx + dz) % 4 == 0 && dx % 2 == 0 ? Blocks.SEA_LANTERN : p.wall(1, 0));
                    c.set(m + dx, 1, m + dz, Blocks.WATER);
                }
            }
        }
        int top = 3 + floors * 2;
        c.fill(m, 1, m, m, top, m, p.frame);
        if (w >= 11) {
            int y = 3;
            c.disc(m, y, m, 2, p.trim.full().defaultBlockState());
            for (Direction side : Direction.Plane.HORIZONTAL) {
                c.set(m + side.getStepX(), 2, m + side.getStepZ(), Canvas.stairsDown(p.trim.stairs(), side.getOpposite()));
            }
            c.fill(m, 1, m, m, top, m, p.frame);
        }
        c.set(m, top + 1, m, Blocks.WATER);
    }

    static void bridge(Canvas c, Palette p, int w, int length) {
        double arch = Math.min(length / 7.0, 7);
        int[] y = new int[length];
        for (int z = 0; z < length; z++) {
            double t = 2.0 * z / (length - 1) - 1;
            y[z] = (int) Math.round(arch * (1 - t * t));
        }
        for (int z = 0; z < length; z++) {
            double t = 2.0 * z / (length - 1) - 1;
            int low = Math.min(y[z] - 1, (int) Math.round((arch + 3) * (1 - t * t * 1.25)) - 3);
            for (int x = 0; x < w; x++) {
                boolean side = x == 0 || x == w - 1;
                for (int fy = Math.max(-3, low); fy < y[z]; fy++) {
                    c.set(x, fy, z, side && p.hasAccent && fy == y[z] - 1 ? p.accent : p.plinth.full());
                }
                if (side) {
                    c.set(x, y[z], z, p.wall(1, 0));
                    boolean post = z % 6 == length / 2 % 6;
                    c.set(x, y[z] + 1, z, post ? p.frame : p.fence);
                    if (post) {
                        c.set(x, y[z] + 2, z, p.lantern);
                    }
                    continue;
                }
                boolean up = z + 1 < length && y[z + 1] > y[z];
                boolean down = z > 0 && y[z - 1] > y[z];
                c.clear(x, y[z] + 1, z, x, y[z] + 3, z);
                c.set(x, y[z], z, x * 2 == w - 1 && p.hasAccent ? p.accent : p.floor);
                if (up || down) {
                    c.set(x, y[z] + 1, z, Canvas.stairs(p.plinth.stairs(), up ? Direction.SOUTH : Direction.NORTH));
                }
            }
        }
    }

    static void bigTree(Canvas c, Palette p, int w, int floors, RandomSource random) {
        int m = w / 2;
        int height = 5 + floors * 3;
        double thick = Math.max(0.6, w / 14.0);
        Block log = p.style.trunk;
        for (int y = -2; y <= height; y++) {
            double r = thick * (1.25 - 0.6 * y / height) + (y < 2 ? 0.8 : 0);
            c.disc(m, y, m, r, log.defaultBlockState());
        }
        BlockState leaf = Canvas.leaves(p.style.leaves);
        double crown = m - 1.5;
        c.blob(m, height + 1, m, crown * 0.7, Math.max(2.2, crown * 0.5), leaf, random);
        int arms = 4 + w / 6;
        for (int i = 0; i < arms; i++) {
            double angle = i * Math.PI * 2 / arms + random.nextDouble() * 0.5;
            double reach = crown * (0.45 + random.nextDouble() * 0.2);
            int from = height - 2 - random.nextInt(Math.max(1, height / 3));
            int ex = 0;
            int ez = 0;
            int ey = from;
            for (double s = 0; s <= reach; s += 0.5) {
                ex = m + (int) Math.round(Math.cos(angle) * s);
                ez = m + (int) Math.round(Math.sin(angle) * s);
                ey = from + (int) Math.round(s * 0.55);
                c.set(ex, ey, ez, Canvas.log(log, Math.abs(Math.cos(angle)) > 0.7 ? Direction.Axis.X : Direction.Axis.Z));
            }
            double size = crown * 0.42 + random.nextDouble();
            c.blob(ex, ey + 1, ez, Math.max(2, size), Math.max(1.8, size * 0.7), leaf, random);
            int drop = ey - 1;
            while (drop > ey - 6 && c.get(ex, drop, ez).is(p.style.leaves)) {
                drop--;
            }
            if (c.empty(ex, drop, ez) && c.get(ex, drop + 1, ez).is(p.style.leaves)) {
                c.set(ex, drop, ez, Canvas.hanging(p.modern ? Blocks.LANTERN : p.lantern));
            }
        }
    }

    /** Beete, Wasser und Weg im Gewächshaus. */
    static void beds(Canvas c, Palette p, int w, int d) {
        int mid = w / 2;
        for (int x = 1; x < w - 1; x++) {
            for (int z = 1; z < d - 1; z++) {
                boolean way = Math.abs(x - mid) <= (w % 2 == 0 ? 1 : 1) && !(w % 2 == 0 && x == mid + 1) || z == d / 2;
                if (way) {
                    c.set(x, 0, z, x == mid && z % 6 == 3 ? p.modern ? Blocks.SEA_LANTERN : Blocks.SHROOMLIGHT : p.floor);
                } else if ((x < mid ? x : w - 1 - x) % 4 == 2 && z % 7 == 3) {
                    c.set(x, 0, z, Blocks.WATER);
                    c.set(x, -1, z, Blocks.DIRT);
                } else {
                    c.set(x, 0, z, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
                    c.set(x, -1, z, Blocks.DIRT);
                    c.set(x, 1, z, z % 2 == 0 ? Blocks.WHEAT : Blocks.CARROTS);
                }
            }
        }
    }
}
