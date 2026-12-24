package io.github.stanis360.luftschloss.build;

import io.github.stanis360.luftschloss.plan.Plan;
import io.github.stanis360.luftschloss.plan.RoofKind;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntToDoubleFunction;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fabriken, Lager, Reaktoren und die großen Basen. Innen bleibt alles frei für Maschinen, Licht sitzt bündig in Boden und Dach.
 * Die Einerstelle der Würfelzahl wählt die Bauform, die Zehnerstelle die Fassade.
 */
final class Industry {
    enum Facade { STRIPS, BAYS, RIBS, CURTAIN, PANELS, DIAGONAL }

    private static final DyeColor[] ROOMS = {DyeColor.YELLOW, DyeColor.ORANGE, DyeColor.RED, DyeColor.PURPLE, DyeColor.BLUE, DyeColor.CYAN, DyeColor.LIME, DyeColor.MAGENTA};

    private final Canvas c;
    private final Palette p;
    private final RandomSource random;
    private final int w;
    private final int d;
    private final int floors;
    private final int form;
    private final Facade facade;
    private final Block light;
    private final RoofKind roof;

    private Industry(Canvas c, Palette p, Plan plan, RandomSource random) {
        this.c = c;
        this.p = p;
        this.random = random;
        w = plan.width();
        d = plan.depth();
        floors = plan.floors();
        form = Math.floorMod(plan.seed(), 10);
        facade = Facade.values()[Math.floorMod(plan.seed(), 1000) / 10 % Facade.values().length];
        roof = plan.roof();
        light = p.modern ? Blocks.SEA_LANTERN : Blocks.SHROOMLIGHT;
    }

    static void build(Canvas c, Palette p, Plan plan, RandomSource random) {
        Industry i = new Industry(c, p, plan, random);
        switch (plan.kind()) {
            case FACTORY -> i.factory();
            case HALL -> i.hall();
            case WAREHOUSE -> i.warehouse();
            case LAB -> i.lab();
            case DATACENTER -> i.datacenter();
            case REACTOR -> i.reactor();
            case COOLING_TOWER -> i.coolingTower();
            case SILO -> i.silos();
            case REFINERY -> i.refinery();
            case HANGAR -> i.hangar();
            case CONTROL_TOWER -> i.controlTower();
            case MEGA_BLOCK -> i.megaBlock();
            case MEGA_DOME -> i.megaDome();
            case MEGA_TERRACE -> i.megaTerrace();
            default -> throw new IllegalArgumentException(plan.kind().name());
        }
    }

    // ---------------------------------------------------------------- Bausteine

    /** Gleichmäßig verteilte Stellen, höchstens sieben Felder auseinander. */
    private static List<Integer> spots(int from, int to) {
        int length = to - from + 1;
        int n = Math.max(1, (length + 6) / 7);
        List<Integer> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            list.add(from + (2 * i + 1) * length / (2 * n));
        }
        return list;
    }

    private void lights(int x0, int z0, int x1, int z1, int y) {
        for (int x : spots(x0, x1)) {
            for (int z : spots(z0, z1)) {
                c.set(x, y, z, light);
            }
        }
    }

    private void frame(int x0, int z0, int x1, int z1, int y, Block block) {
        c.walls(x0, y, z0, x1, y, z1, block);
    }

    private void floor(int x0, int z0, int x1, int z1, int y, Block line) {
        c.fill(x0, y, z0, x1, y, z1, p.floor);
        if (x1 - x0 >= 10 && z1 - z0 >= 10) {
            frame(x0 + 3, z0 + 3, x1 - 3, z1 - 3, y, line);
        }
        lights(x0 + 1, z0 + 1, x1 - 1, z1 - 1, y);
    }

    private void deck(int x0, int z0, int x1, int z1, int y) {
        c.fill(x0, y, z0, x1, y, z1, p.deck);
        lights(x0 + 1, z0 + 1, x1 - 1, z1 - 1, y);
        frame(x0, z0, x1, z1, y, p.trim.full());
        for (int x = x0; x <= x1; x++) {
            c.set(x, y + 1, z0, Canvas.slab(p.trim.slab(), false));
            c.set(x, y + 1, z1, Canvas.slab(p.trim.slab(), false));
        }
        for (int z = z0; z <= z1; z++) {
            c.set(x0, y + 1, z, Canvas.slab(p.trim.slab(), false));
            c.set(x1, y + 1, z, Canvas.slab(p.trim.slab(), false));
        }
    }

    /** Raum mit Boden auf y0, Wänden und Flachdach auf y1. */
    private void box(int x0, int z0, int x1, int z1, int y0, int y1, Facade look, int storey) {
        floor(x0, z0, x1, z1, y0, p.accent);
        if (y0 == 0) {
            frame(x0, z0, x1, z1, 0, p.plinth.full());
        } else {
            frame(x0, z0, x1, z1, y0, p.trim.full());
        }
        c.clear(x0 + 1, y0 + 1, z0 + 1, x1 - 1, y1 - 1, z1 - 1);
        facade(x0, z0, x1, z1, y0 + 1, y1 - 1, look, storey);
        deck(x0, z0, x1, z1, y1);
    }

    private void facade(int x0, int z0, int x1, int z1, int y0, int y1, Facade look, int storey) {
        for (Direction out : Direction.Plane.HORIZONTAL) {
            Direction along = out.getClockWise();
            int x = out == Direction.SOUTH || out == Direction.EAST ? x1 : x0;
            int z = out == Direction.SOUTH || out == Direction.WEST ? z1 : z0;
            int length = out.getAxis() == Direction.Axis.Z ? x1 - x0 + 1 : z1 - z0 + 1;
            int bays = Math.max(1, Math.round((length - 1) / 5f));
            boolean[] post = new boolean[length];
            for (int k = 0; k <= bays; k++) {
                post[Math.round(k * (length - 1) / (float) bays)] = true;
            }
            for (int i = 0; i < length; i++) {
                int px = x + along.getStepX() * i;
                int pz = z + along.getStepZ() * i;
                boolean corner = i == 0 || i == length - 1;
                for (int y = y0; y <= y1; y++) {
                    c.set(px, y, pz, wall(look, i, y - y0, y1 - y0 + 1, corner, post[i], storey));
                }
                if (look == Facade.BAYS && post[i] && !corner) {
                    c.fill(px + out.getStepX(), y0 - 1, pz + out.getStepZ(), px + out.getStepX(), y1, pz + out.getStepZ(), p.accent);
                    c.set(px + out.getStepX(), y1 + 1, pz + out.getStepZ(), Canvas.slab(p.trim.slab(), false));
                }
            }
        }
    }

    private Block wall(Facade look, int i, int y, int high, boolean corner, boolean post, int storey) {
        Block plain = p.wall(y < 4 ? 0 : 1, i / 7);
        int level = Math.floorMod(y, storey);
        boolean top = y == high - 1;
        return switch (look) {
            case STRIPS -> corner ? p.frame : top ? p.accent : level == 2 || level == 3 ? p.glass : level == storey - 1 ? p.accent : plain;
            case BAYS -> corner || post ? p.frame : top ? p.accent : level >= 1 && level < storey - 2 ? p.glass : plain;
            case RIBS -> corner ? p.accent : top || y == 0 ? p.frame : i % 3 == 0 ? p.frame : level == storey - 2 && high > 4 ? p.glass : plain;
            case CURTAIN -> corner || post ? p.frame : top || level == storey - 1 ? p.accent : p.glass;
            case PANELS -> corner || top ? p.frame : post ? p.accent : (i / 2 + y / 3) % 4 == 0 && y > 0 ? p.glass : (i / 5 + y / 3) % 2 == 0 ? plain : p.wall(0, i / 5 + 3);
            case DIAGONAL -> corner || top ? p.frame : Math.floorMod(i + y, 9) < 2 ? p.accent : Math.floorMod(i + y, 9) == 5 && y > 1 ? p.glass : plain;
        };
    }

    /** Tor aus Glas mit Rahmen in der Akzentfarbe, Stufe davor und Vordach. */
    private void gate(int x, int z, Direction out, int half, int high) {
        Direction side = out.getClockWise();
        int ox = out.getStepX();
        int oz = out.getStepZ();
        for (int s = -half - 1; s <= half + 1; s++) {
            int gx = x + side.getStepX() * s;
            int gz = z + side.getStepZ() * s;
            boolean rim = Math.abs(s) == half + 1;
            for (int y = 1; y <= high + 1; y++) {
                c.set(gx, y, gz, rim || y == high + 1 ? p.accent : p.glass);
                for (int k = 1; k <= 2; k++) {
                    c.set(gx + ox * k, y, gz + oz * k, Canvas.AIR);
                    if (!rim && y <= high) {
                        c.set(gx - ox * k, y, gz - oz * k, Canvas.AIR);
                    }
                }
            }
            boolean door = half < 2 ? s == 0 : Math.abs(s) == 1;
            if (door) {
                c.door(gx, 1, gz, p.style.door, out.getOpposite());
            } else if (half >= 2 && s == 0) {
                c.fill(gx, 1, gz, gx, 2, gz, p.accent);
            }
            c.set(gx, 0, gz, p.plinth.full());
            c.set(gx + ox, 0, gz + oz, p.plinth.full());
            c.set(gx + ox * 2, 0, gz + oz * 2, Canvas.stairs(p.plinth.stairs(), out.getOpposite()));
            c.set(gx + ox, high + 2, gz + oz, p.trim.full());
            c.set(gx + ox * 2, high + 2, gz + oz * 2, Canvas.slab(p.trim.slab(), true));
        }
    }

    /** Zwei Felder breite Treppe nach Osten, für jedes Stockwerk an der gleichen Stelle. {@code open} zeigt zur freien Seite. */
    private void stairs(int x, int z, int y, int fh, int levels, int open, boolean bothSides) {
        stairs(c, p, x, z, y, fh, levels, open, bothSides);
    }

    static void stairs(Canvas c, Palette p, int x, int z, int y, int fh, int levels, int open, boolean bothSides) {
        int first = Math.max(0, fh - 4);
        for (int l = 0; l < levels; l++) {
            int base = y + l * fh;
            for (int i = 0; i < fh; i++) {
                for (int s = 0; s < 2; s++) {
                    if (i >= first && i < fh - 1) {
                        c.set(x + i, base + fh, z + s, Canvas.AIR);
                    }
                    c.set(x + i, base + 1 + i, z + s, Canvas.stairs(p.trim.stairs(), Direction.EAST));
                    if (i > 0) {
                        c.set(x + i, base + i, z + s, Canvas.stairsDown(p.trim.stairs(), Direction.WEST));
                    }
                }
            }
        }
        int top = y + levels * fh + 1;
        for (int i = first; i < fh; i++) {
            c.set(x + i, top, open > 0 ? z + 2 : z - 1, p.pane);
            if (bothSides) {
                c.set(x + i, top, open > 0 ? z - 1 : z + 2, p.pane);
            }
        }
        c.set(x + first - 1, top, z, p.pane);
        c.set(x + first - 1, top, z + 1, p.pane);
    }

    /** Leiter an einer Außenwand durch die Decke in einen Aufbau. {@code in} zeigt von der Wand in den Raum. */
    private void hatch(int wallX, int z, int in, int y0, int y1) {
        for (int y = y0; y <= y1; y++) {
            c.set(wallX, y, z, p.frame);
            c.set(wallX + in, y, z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, in > 0 ? Direction.EAST : Direction.WEST));
        }
    }

    private void chimney(int x, int z, int y0, int y1) {
        for (int y = y0; y <= y1; y++) {
            Block block = y >= y1 - 1 || (y1 - y) % 7 == 4 ? p.accent : y < y0 + 2 ? p.plinth.full() : p.wall(1, 0);
            c.ring(x, y, z, 1.5, block.defaultBlockState());
        }
        c.set(x, y1 - 1, z, p.plinth.full());
        c.set(x, y1, z, Blocks.CAMPFIRE);
    }

    private void antenna(int x, int y, int z, int high) {
        c.set(x, y, z, p.frame);
        c.fill(x, y + 1, z, x, y + high, z, p.fence);
        c.set(x, y + high + 1, z, Blocks.LIGHTNING_ROD);
    }

    /** Lüfter, Klimageräte und Antennen auf dem Dach. Lampen bleiben frei. */
    private void units(int x0, int z0, int x1, int z1, int y) {
        for (int x = x0 + 2; x + 3 <= x1 - 2; x += 7) {
            for (int z = z0 + 2; z + 3 <= z1 - 2; z += 7) {
                int what = random.nextInt(5);
                if (what == 0) {
                    put(x, y, z, 3, 2, 1, p.trim.full());
                    put(x, y + 1, z, 3, 1, 1, p.accent);
                } else if (what == 1) {
                    put(x, y, z, 2, 2, 2, p.wall(1, 0));
                    put(x, y + 2, z, 2, 2, 1, p.accent);
                } else if (what == 2 && c.empty(x, y, z)) {
                    antenna(x, y, z, 3);
                } else if (what == 3) {
                    put(x, y, z, 3, 1, 1, p.frame);
                    put(x, y, z + 2, 3, 1, 1, p.frame);
                }
            }
        }
    }

    private void put(int x, int y, int z, int a, int b, int high, Block block) {
        for (int i = 0; i < a; i++) {
            for (int j = 0; j < b; j++) {
                for (int k = 0; k < high; k++) {
                    if (!c.get(x + i, y - 1, z + j).is(light) && !c.empty(x + i, y + k - 1, z + j)) {
                        c.soft(x + i, y + k, z + j, block.defaultBlockState());
                    }
                }
            }
        }
    }

    /** Glasaufbau, der Tageslicht in die Halle lässt. */
    private void skylight(int x0, int z0, int x1, int z1, int y) {
        c.fill(x0, y, z0, x1, y, z1, Canvas.AIR);
        frame(x0, z0, x1, z1, y, p.accent);
        c.clear(x0 + 1, y + 1, z0 + 1, x1 - 1, y + 1, z1 - 1);
        c.walls(x0, y + 1, z0, x1, y + 1, z1, p.glass);
        c.fill(x0, y + 2, z0, x1, y + 2, z1, p.glass);
        frame(x0, z0, x1, z1, y + 2, p.accent);
        lights(x0, z0, x0, z1, y + 2);
        lights(x1, z0, x1, z1, y + 2);
    }

    /** Sheddach: steile Glasflächen nach Norden, flache Schrägen nach Süden. */
    private void sawtooth(int x0, int z0, int x1, int z1, int y) {
        c.clear(x0 + 1, y, z0 + 1, x1 - 1, y + 1, z1 - 1);
        for (int z = z0; z <= z1; z++) {
            int k = (z - z0) % 6;
            int half = 5 - k;
            int top = y + half / 2;
            for (int x = x0; x <= x1; x++) {
                boolean side = x == x0 || x == x1;
                for (int b = y; b < top; b++) {
                    c.set(x, b, z, side || z == z1 ? p.wall(1, z / 7) : k == 0 ? p.glass : Blocks.AIR);
                }
                for (int b = top + 1; b <= y + 3; b++) {
                    c.set(x, b, z, Canvas.AIR);
                }
                if (k == 0 || side) {
                    c.set(x, top, z, side ? p.accent : p.trim.full());
                } else {
                    c.set(x, top, z, Canvas.slab(p.roof.slab(), half % 2 == 1));
                }
            }
            if (k == 0) {
                for (int x : spots(x0 + 1, x1 - 1)) {
                    c.set(x, top, z, light);
                }
            }
        }
    }

    /** Tonnendach, bei {@code rise} gleich der halben Breite ein Halbkreis. */
    private void barrel(int x0, int z0, int x1, int z1, int y, int rise, Block skin) {
        double middle = (x0 + x1) / 2.0;
        double half = (x1 - x0) / 2.0 + 0.3;
        int[] high = new int[x1 - x0 + 3];
        for (int x = x0; x <= x1; x++) {
            double t = (x - middle) / half;
            high[x - x0 + 1] = (int) Math.round(rise * Math.sqrt(Math.max(0, 1 - t * t)));
        }
        List<Integer> ribs = spots(z0, z1);
        for (int x = x0; x <= x1; x++) {
            int h = high[x - x0 + 1];
            int lower = Math.min(high[x - x0], high[x - x0 + 2]);
            int from = x == x0 || x == x1 ? 0 : Math.min(h, lower + 1);
            for (int z = z0; z <= z1; z++) {
                boolean end = z == z0 || z == z1;
                boolean rib = end || ribs.contains(z);
                for (int b = 0; b <= rise + 1; b++) {
                    if (b >= from && b <= h) {
                        boolean sky = !rib && Math.abs(x - middle) <= half / 4;
                        c.set(x, y + b, z, rib ? p.accent : sky ? p.glass : skin);
                    } else if (b < h) {
                        c.set(x, y + b, z, end ? p.glass : Blocks.AIR);
                    } else {
                        c.set(x, y + b, z, Canvas.AIR);
                    }
                }
            }
            if (x == (x0 + x1) / 2 || (x - x0) % 5 == 2) {
                for (int z : ribs) {
                    c.set(x, y + h, z, light);
                }
            }
        }
    }

    /** Runder Behälter, innen hohl und beleuchtet. */
    private void tank(int x, int z, int r, int y0, int y1, boolean cone, boolean door) {
        double radius = r + 0.4;
        c.disc(x, y0, z, radius, p.plinth.full().defaultBlockState());
        c.set(x, y0, z, light);
        for (int y = y0 + 1; y < y1; y++) {
            c.disc(x, y, z, radius, Canvas.AIR);
            Block block = y == y0 + 1 ? p.frame : (y1 - y) % 6 == 2 ? p.accent : p.wall(1, (x + z) / 7);
            c.ring(x, y, z, radius, block.defaultBlockState());
        }
        if (cone) {
            for (int i = 0; i <= r; i++) {
                c.disc(x, y1 + i, z, radius - i, (i == 0 ? p.accent : p.roof.full()).defaultBlockState());
            }
            c.set(x, y1 + r, z, light);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                c.set(x + side.getStepX() * r, y1, z + side.getStepZ() * r, light);
            }
        } else {
            c.disc(x, y1, z, radius, p.deck.defaultBlockState());
            c.ring(x, y1, z, radius, p.accent.defaultBlockState());
            c.set(x, y1, z, light);
        }
        for (int y = y0 + 1; y <= y1; y++) {
            c.set(x + r, y, z, y == y1 ? light : p.frame);
            c.set(x + r + 1, y, z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));
        }
        if (door) {
            c.fill(x - 1, y0 + 1, z + r, x + 1, y0 + 3, z + r, p.accent);
            c.door(x, y0 + 1, z + r, p.style.door, Direction.NORTH);
        }
    }

    private void sphere(int x, int y, int z, int r) {
        for (int a = -r; a <= r; a++) {
            for (int b = -r; b <= r; b++) {
                for (int e = -r; e <= r; e++) {
                    double dist = Math.sqrt(a * a + b * b + e * e);
                    if (dist <= r + 0.4 && dist > r - 0.8) {
                        c.set(x + a, y + b, z + e, b == 0 ? p.accent : p.wall(1, (x + z) / 7));
                    }
                }
            }
        }
        c.set(x, y + r, z, light);
        for (int a : new int[] {-1, 1}) {
            for (int e : new int[] {-1, 1}) {
                int o = Math.max(1, Math.round(r * 0.7f));
                c.fill(x + a * o, 1, z + e * o, x + a * o, y, z + e * o, p.frame);
            }
        }
    }

    /** Rohr aus geraden Stücken: erst hoch, dann quer, dann wieder runter. */
    private void pipe(int x0, int y0, int z0, int x1, int y1, int z1, int top) {
        for (int y = y0; y <= top; y++) {
            c.soft(x0, y, z0, p.accent.defaultBlockState());
        }
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            c.soft(x, top, z0, p.accent.defaultBlockState());
        }
        for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
            c.soft(x1, top, z, p.accent.defaultBlockState());
        }
        for (int y = y1; y <= top; y++) {
            c.soft(x1, y, z1, p.accent.defaultBlockState());
        }
    }

    /** Selbst gewähltes Dach auf einem rechteckigen Bau, dessen Flachdach auf y liegt. */
    private void roof(int x0, int z0, int x1, int z1, int y) {
        switch (roof) {
            case SHED -> sawtooth(x0, z0, x1, z1, y);
            case BARREL -> barrel(x0, z0, x1, z1, y, Math.max(3, (x1 - x0) / 4), p.deck);
            case GLASS -> skylight(x0 + 1, z0 + 1, x1 - 1, z1 - 1, y);
            case GABLE, HIP, STEEP -> slope(x0, z0, x1, z1, y);
            case BATTLEMENT -> {
                for (int x = x0; x <= x1; x++) {
                    for (int z = z0; z <= z1; z++) {
                        if (x == x0 || x == x1 || z == z0 || z == z1) {
                            c.set(x, y + 1, z, p.trim.full());
                            if ((x + z) % 3 != 0) {
                                c.set(x, y + 2, z, p.accent);
                            }
                        }
                    }
                }
            }
            default -> units(x0, z0, x1, z1, y + 1);
        }
    }

    /** Sattel-, Walm- oder Spitzdach in halben Stufen, innen offen. */
    private void slope(int x0, int z0, int x1, int z1, int y) {
        boolean along = z1 - z0 >= x1 - x0;
        int rise = roof == RoofKind.STEEP ? 2 : 1;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int a = Math.min(x - x0, x1 - x);
                int b = Math.min(z - z0, z1 - z);
                int half = (roof == RoofKind.HIP ? Math.min(a, b) : along ? a : b) * rise + 1;
                int top = y + half / 2;
                boolean end = roof != RoofKind.HIP && (along ? b : a) == 0;
                for (int k = y; k < top; k++) {
                    c.set(x, k, z, end ? k > y + 1 && k < top - 1 ? p.glass : p.wall(1, 0) : Blocks.AIR);
                }
                c.set(x, top + 1, z, Canvas.AIR);
                c.set(x, top, z, end ? p.accent : roof == RoofKind.STEEP ? p.roof.full() : Blocks.AIR);
                if (!end && roof != RoofKind.STEEP) {
                    c.set(x, top, z, Canvas.slab(p.roof.slab(), half % 2 == 1));
                }
            }
        }
        for (int x : spots(x0 + 1, x1 - 1)) {
            for (int z : spots(z0 + 1, z1 - 1)) {
                for (int k = y; k < y + 60; k++) {
                    if (c.empty(x, k + 1, z) && !c.empty(x, k, z)) {
                        c.set(x, k, z, light);
                        break;
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- Fabriken

    private void hall() {
        int high = Math.max(6, floors * 4);
        box(0, 0, w - 1, d - 1, 0, high, facade, 6);
        roof(0, 0, w - 1, d - 1, high);
        gate((w - 1) / 2, d - 1, Direction.SOUTH, 2, 3);
    }

    /** Fabrik mit selbst gewähltem Dach. Die Bauform bestimmt dann nur noch, was daneben steht. */
    private void plainFactory(int high) {
        box(0, 0, w - 1, d - 1, 0, high, facade, 6);
        roof(0, 0, w - 1, d - 1, high);
        gate((w - 1) / 2, d - 1, Direction.SOUTH, 2, 4);
        if (form % 3 == 0) {
            chimney(-3, 3, 0, high + 12);
            chimney(-3, 9, 0, high + 9);
        } else if (form % 3 == 1) {
            tank(-6, 5, 3, 0, high - 1, true, true);
            tank(-6, 14, 3, 0, high - 1, true, true);
        } else {
            box(-8, 2, 0, Math.min(d - 3, 14), 0, 6, facade, 6);
            c.clear(0, 1, 5, 0, 4, 9);
        }
    }

    private void factory() {
        int high = 5 + floors * 3;
        int storey = 6;
        int middle = (w - 1) / 2;
        if (roof != RoofKind.AUTO) {
            plainFactory(high);
            return;
        }
        switch (form % 7) {
            case 0 -> { // Sheddach mit zwei Schornsteinen
                box(0, 0, w - 1, d - 1, 0, high, facade, storey);
                sawtooth(0, 0, w - 1, d - 1, high);
                gate(middle, d - 1, Direction.SOUTH, 2, 4);
                chimney(-3, 3, 0, high + 12);
                chimney(-3, 9, 0, high + 9);
            }
            case 1 -> { // Halle mit Büroturm
                int office = Math.max(7, w / 3);
                box(0, 0, w - 1, d - 1, 0, high, facade, storey);
                if (w - office > 11) {
                    int from = office + 2;
                    skylight(from + (w - from) / 3, 4, w - 1 - (w - from) / 3, d - 5, high);
                }
                units(office, 0, w - 1, d - 1, high + 1);
                box(0, d - office, office - 1, d - 1, high, high + 7, Facade.CURTAIN, 6);
                antenna(3, high + 8, d - 4, 4);
                hatch(0, d - 3, 1, 1, high);
                gate(Math.max(middle, 4), d - 1, Direction.SOUTH, 2, 4);
            }
            case 2 -> { // Haupthalle, Anbau und Silos
                int split = d * 3 / 5;
                box(0, 0, w - 1, split, 0, high, facade, storey);
                units(0, 0, w - 1, split, high + 1);
                int wing = w * 3 / 5;
                box(0, split, wing - 1, d - 1, 0, 7, facade, storey);
                c.clear(3, 1, split, wing - 4, 5, split);
                gate((wing - 1) / 2, d - 1, Direction.SOUTH, 2, 4);
                int r = Math.max(2, Math.min((w - wing) / 4, (d - split) / 2 - 1));
                tank(wing + r + 1, split + r + 2, r, 0, high - 1, true, r >= 3);
                pipe(wing + r + 1, high + r, split + r + 2, wing + r + 1, high + 1, split - 2, high + r + 2);
            }
            case 3 -> { // Zwillingshallen mit Glasmitte
                int third = (w - 5) / 2;
                box(third - 1, 2, w - third, d - 3, 0, high - 2, Facade.CURTAIN, storey);
                box(0, 0, third - 1, d - 1, 0, high, facade, storey);
                box(w - third, 0, w - 1, d - 1, 0, high, facade, storey);
                c.clear(third - 1, 1, 5, third - 1, 5, d - 6);
                c.clear(w - third, 1, 5, w - third, 5, d - 6);
                sawtooth(0, 0, third - 1, d - 1, high);
                sawtooth(w - third, 0, w - 1, d - 1, high);
                gate(middle, d - 3, Direction.SOUTH, 1, 3);
            }
            case 4 -> { // Tonnendach
                box(0, 0, w - 1, d - 1, 0, high - 2, facade, storey);
                barrel(0, 0, w - 1, d - 1, high - 2, Math.max(3, w / 4), p.deck);
                gate(middle, d - 1, Direction.SOUTH, 2, 4);
                chimney(w + 2, 4, 0, high + w / 4 + 6);
            }
            case 5 -> { // gestuft, hinten hoch
                int step = d / 3;
                box(0, 0, w - 1, d - 1, 0, 8, facade, storey);
                box(0, 0, w - 1, d - 1 - step, 0, high + 2, facade, storey);
                c.clear(3, 1, d - 1 - step, w - 4, 6, d - 1 - step);
                box(0, 0, w - 1, step, high + 2, high + 7, Facade.STRIPS, 6);
                hatch(0, 3, 1, 1, high + 2);
                units(0, d - step, w - 1, d - 1, 9);
                units(0, step + 1, w - 1, d - 1 - step, high + 3);
                gate(middle, d - 1, Direction.SOUTH, 2, 4);
                for (int x = 3; x < w - 3; x += 6) {
                    pipe(x, 9, d - step + 1, x, high, d - step + 1, high);
                }
            }
            default -> { // Halle in einem Außenskelett
                box(1, 0, w - 2, d - 1, 0, high, facade == Facade.BAYS ? Facade.RIBS : facade, storey);
                for (int z : spots(0, d - 1)) {
                    c.fill(-1, 0, z, -1, high + 3, z, p.accent);
                    c.fill(w, 0, z, w, high + 3, z, p.accent);
                    c.fill(-1, high + 3, z, w, high + 3, z, p.accent);
                }
                skylight(w / 3, 3, w - 1 - w / 3, d - 4, high);
                c.clear(w / 3, high + 3, 1, w - 1 - w / 3, high + 3, 1);
                gate(middle, d - 1, Direction.SOUTH, 2, 4);
            }
        }
    }

    private void warehouse() {
        int high = 6 + floors * 3;
        Facade look = facade == Facade.CURTAIN ? Facade.RIBS : facade;
        box(0, 0, w - 1, d - 1, 0, high, look, 6);
        int middle = (w - 1) / 2;
        switch (roof != RoofKind.AUTO ? 9 : form % 4) {
            case 9 -> roof(0, 0, w - 1, d - 1, high);
            case 0 -> {
                if (w > 14) {
                    skylight(w / 3, 4, w - 1 - w / 3, d - 5, high);
                }
                units(0, 0, w / 3 - 1, d - 1, high + 1);
            }
            case 1 -> sawtooth(0, 0, w - 1, d - 1, high);
            case 2 -> { // Hochregalturm hinten
                int back = Math.max(7, d / 3);
                c.clear(1, high, 1, w - 2, high + 1, back - 1);
                facade(0, 0, w - 1, back, high, high + 8, Facade.RIBS, 6);
                deck(0, 0, w - 1, back, high + 9);
                units(0, back + 1, w - 1, d - 1, high + 1);
            }
            default -> barrel(0, 0, w - 1, d - 1, high, Math.max(3, w / 5), p.deck);
        }
        if (high >= 11 && w >= 21 && d >= 21) {
            gallery(0, 0, w - 1, d - 1, 5, 1);
            int x = middle - 2;
            stairs(x, 1, 0, 5, 1, 1, false);
        }
        gate(middle, d - 1, Direction.SOUTH, 2, 4);
        for (int s : new int[] {-1, 1}) { // Laderampen
            for (int x = middle + s * 9; x > 3 && x < w - 4; x += s * 7) {
                gate(x, d - 1, Direction.SOUTH, 1, 3);
            }
        }
    }

    /** Umlaufende Galerie, fünf Felder breit mit Geländer. */
    private void gallery(int x0, int z0, int x1, int z1, int fh, int levels) {
        for (int l = 1; l <= levels; l++) {
            int y = l * fh;
            for (int x = x0 + 1; x < x1; x++) {
                for (int z = z0 + 1; z < z1; z++) {
                    int in = Math.min(Math.min(x - x0, x1 - x), Math.min(z - z0, z1 - z));
                    if (in <= 5) {
                        c.set(x, y, z, in == 5 ? p.trim.full() : p.floor);
                        if (in == 5) {
                            c.set(x, y + 1, z, p.pane);
                        }
                    }
                }
            }
            for (int x : spots(x0 + 1, x1 - 1)) {
                c.set(x, y, z0 + 4, light);
                c.set(x, y, z1 - 3, light);
            }
            for (int z : spots(z0 + 1, z1 - 1)) {
                c.set(x0 + 3, y, z, light);
                c.set(x1 - 3, y, z, light);
            }
        }
    }

    private void lab() {
        int fh = 5;
        Facade look = facade == Facade.RIBS ? Facade.CURTAIN : facade;
        int shape = form % 4;
        for (int f = 0; f < floors; f++) {
            int left = 0;
            int right = w - 1;
            int front = d - 1;
            if (shape == 0) { // versetzte Kisten
                left = f % 2 == 0 ? 0 : 3;
                right = f % 2 == 0 ? w - 4 : w - 1;
            } else if (shape == 1) { // Terrassen
                front = Math.max(9, d - 1 - f * 3);
            } else if (shape == 2 && f > 0) { // Turm auf breitem Sockel
                left = w / 5;
                right = w - 1 - w / 5;
                front = Math.max(9, d * 3 / 4);
            }
            box(left, 0, right, front, f * fh, (f + 1) * fh, f == 0 && shape == 2 ? Facade.BAYS : look, fh);
            if (shape == 1 && f > 0) {
                int old = Math.max(9, d - 1 - (f - 1) * 3);
                if (old - front >= 3) {
                    c.door(w / 2, f * fh + 1, front, p.style.door, Direction.NORTH);
                }
            }
        }
        int roof = floors * fh + 1;
        int last = shape == 1 ? Math.max(9, d - 1 - (floors - 1) * 3) : d - 1;
        if (floors > 1) {
            stairs((w - fh) / 2, 1, 0, fh, floors - 1, 1, false);
        }
        units(w / 4, 0, w - 1 - w / 4, Math.min(last, d * 3 / 4), roof);
        gate((shape == 0 ? w - 4 : w - 1) / 2, d - 1, Direction.SOUTH, 1, 3);
    }

    private void datacenter() {
        int fh = 6;
        int top = floors * fh;
        int cx = (w - 1) / 2;
        int cz = (d - 1) / 2;
        int hole = Math.max(3, Math.min(w, d) / 6);
        for (int f = 0; f < floors; f++) {
            box(0, 0, w - 1, d - 1, f * fh, (f + 1) * fh, facade == Facade.CURTAIN ? Facade.PANELS : facade, fh);
        }
        if (d - 1 - cz - hole > 0) {
            for (int f = 1; f < floors; f++) {
                hole(cx - hole, cz - hole, cx + hole, cz + hole, f * fh);
            }
        }
        // Leuchtende Säulen um den Platz für den Kern
        for (int a : new int[] {-1, 1}) {
            for (int b : new int[] {-1, 1}) {
                for (int y = 1; y < top; y++) {
                    c.set(cx + a * (hole + 1), y, cz + b * (hole + 1), y % 3 == 0 ? light : p.accent);
                }
            }
        }
        frame(cx - hole, cz - hole, cx + hole, cz + hole, 0, p.accent);
        if (floors > 1) {
            stairs(cx - 2, 1, 0, fh, floors - 1, 1, false);
        }
        switch (form % 3) {
            case 0 -> skylight(cx - hole, cz - hole, cx + hole, cz + hole, top);
            case 1 -> {
                box(0, 0, w - 1, Math.max(6, d / 4), top, top + 6, Facade.RIBS, 6);
                hatch(0, 3, 1, top - fh + 1, top);
                units(0, d / 4 + 2, w - 1, d - 1, top + 1);
            }
            default -> {
                int size = w < 27 ? 2 : 4;
                for (int x : new int[] {-1, w - size}) {
                    for (int z : new int[] {-1, d - size}) {
                        c.walls(x, 0, z, x + size, top + 4, z + size, p.wall(1, 0));
                        c.fill(x, top + 4, z, x + size, top + 4, z + size, p.accent);
                        c.set(x + size / 2, top + 4, z + size / 2, light);
                        c.set(x + size / 2, 0, z + size / 2, light);
                    }
                }
                skylight(cx - hole, cz - hole, cx + hole, cz + hole, top);
            }
        }
        gate(cx, d - 1, Direction.SOUTH, 2, 3);
    }

    /** Öffnung in einer Decke mit Geländer. */
    private void hole(int x0, int z0, int x1, int z1, int y) {
        c.fill(x0, y, z0, x1, y, z1, Canvas.AIR);
        frame(x0 - 1, z0 - 1, x1 + 1, z1 + 1, y, p.accent);
        for (int x : spots(x0, x1)) {
            c.set(x, y, z0 - 1, light);
            c.set(x, y, z1 + 1, light);
        }
        frame(x0 - 1, z0 - 1, x1 + 1, z1 + 1, y + 1, p.pane);
    }

    // ---------------------------------------------------------------- Runde Bauten

    private void reactor() {
        int shape = form % 3;
        int r = Math.min(w - 1, d - 8) / 2;
        int cx = (w - 1) / 2;
        int cz = r;
        int wall = 4 + floors * 2;
        double radius = r + 0.4;
        int front = Math.min(cx, 6);
        box(cx - front, cz, cx + front, d - 1, 0, 7, facade, 6);
        c.disc(cx, 0, cz, radius, p.floor.defaultBlockState());
        c.ring(cx, 0, cz, radius, p.plinth.full().defaultBlockState());
        c.ring(cx, 0, cz, r * 0.6, p.accent.defaultBlockState());
        for (int y = 1; y <= wall; y++) {
            c.disc(cx, y, cz, radius, Canvas.AIR);
            ribbed(cx, y, cz, radius, y == wall || y == 1);
        }
        int top;
        if (shape == 2) { // flacher Deckel mit Ring
            top = wall + 1;
            c.disc(cx, top, cz, radius + 1, p.trim.full().defaultBlockState());
            c.disc(cx, top, cz, radius - 1, p.deck.defaultBlockState());
            c.disc(cx, top, cz, r * 0.4, p.glass.defaultBlockState());
            c.ring(cx, top + 1, cz, r * 0.4 + 1, p.accent.defaultBlockState());
            for (int x : spots(cx - r, cx + r)) {
                for (int z : spots(cz - r, cz + r)) {
                    if (Math.hypot(x - cx, z - cz) <= r + 1 && Math.hypot(x - cx, z - cz) > r * 0.4 + 1) {
                        c.set(x, top, z, light);
                    }
                }
            }
        } else {
            dome(cx, wall + 1, cz, r, shape == 1 ? p.glass : p.wall(1, 0));
            top = wall + r + 1;
            antenna(cx, top + 1, cz, 3);
        }
        for (int x : spots(cx - r, cx + r)) {
            for (int z : spots(cz - r, cz + r)) {
                if (Math.hypot(x - cx, z - cz) < r - 0.7) {
                    c.set(x, 0, z, light);
                }
            }
        }
        // Durchgang vom Vorbau in die Kuppel
        c.clear(cx - 2, 1, cz + r - 2, cx + 2, 4, cz + r + 1);
        for (int s : new int[] {-3, 3}) {
            c.fill(cx + s, 1, cz + r, cx + s, 5, cz + r, p.accent);
        }
        gate(cx, d - 1, Direction.SOUTH, 2, 4);
        if (r >= 7) {
            chimney(cx - r - 2, cz + r - 2, 0, wall + r + 4);
            chimney(cx + r + 2, cz + r - 2, 0, wall + r + 4);
            pipe(cx - r - 2, 3, cz + r - 4, cx - r + 1, 3, cz, 4);
        }
    }

    private void ribbed(int cx, int y, int cz, double radius, boolean band) {
        int r = (int) Math.ceil(radius);
        int ribs = Math.max(8, r / 2 * 4);
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                double dist = Math.hypot(x, z);
                if (dist <= radius && dist > radius - 1.1) {
                    double turn = (Math.atan2(z, x) / (2 * Math.PI) + 1) * ribs;
                    boolean rib = Math.abs(turn - Math.round(turn)) * 2 * Math.PI * radius / ribs < 0.6;
                    c.set(cx + x, y, cz + z, band || rib ? p.accent : y % 5 == 3 ? p.glass : p.wall(y < 4 ? 0 : 1, (int) turn));
                }
            }
        }
    }

    private void dome(int cx, int y, int cz, int r, Block skin) {
        double radius = r + 0.4;
        for (int b = 0; b <= r; b++) {
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    double dist = Math.sqrt(x * x + b * b + z * z);
                    if (dist > radius) {
                        continue;
                    }
                    if (dist <= radius - 1.2) {
                        c.set(cx + x, y + b, cz + z, Canvas.AIR);
                        continue;
                    }
                    boolean rib = x == 0 || z == 0 || r > 15 && Math.abs(x) == Math.abs(z) || r > 25 && b % 12 == 0;
                    // Oben ist die Kuppel flach genug zum Stehen, dort sitzt Licht
                    boolean lamp = Math.floorMod(x, 5) == 0 && Math.floorMod(z, 5) == 0 && skin != p.glass || x == 0 && z == 0;
                    c.set(cx + x, y + b, cz + z, lamp ? light : rib ? p.accent : skin);
                }
            }
        }
        if (skin == p.glass) {
            for (int k = 0; k < 12; k++) {
                for (int b = 4; b < r; b += 6) {
                    double flat = Math.sqrt(radius * radius - b * b) - 0.5;
                    int x = (int) Math.round(Math.cos(k * Math.PI / 6) * flat);
                    int z = (int) Math.round(Math.sin(k * Math.PI / 6) * flat);
                    if (!c.empty(cx + x, y + b, cz + z)) {
                        c.set(cx + x, y + b, cz + z, light);
                    }
                }
            }
        }
    }

    private void coolingTower() {
        int r = (w - 1) / 2;
        int high = floors * 6;
        double throat = r * (form % 2 == 0 ? 0.62 : 0.74);
        double yt = high * 0.72;
        IntToDoubleFunction shape = y -> {
            double grow = Math.sqrt((r + 0.4) * (r + 0.4) / (throat * throat) - 1) / yt;
            double t = (Math.max(y, 5) - 5) * yt / (yt - 5);
            return throat * Math.sqrt(1 + (t - yt) * (t - yt) * grow * grow);
        };
        c.disc(r, 0, r, r + 0.4, p.floor.defaultBlockState());
        c.ring(r, 0, r, r + 0.4, p.plinth.full().defaultBlockState());
        c.ring(r, 0, r, r * 0.55, p.accent.defaultBlockState());
        for (int y = 1; y <= high; y++) {
            double radius = shape.applyAsDouble(y);
            c.disc(r, y, r, radius, Canvas.AIR);
            Block block = y > high - 2 || y == 5 ? p.accent : form >= 5 && y % 8 >= 5 ? p.frame : y < 5 ? p.base : p.wall(1, y / 4);
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    double dist = Math.hypot(x, z);
                    if (dist <= radius && dist > radius - 1.5) {
                        c.set(r + x, y, r + z, block);
                    }
                }
            }
        }
        for (int k = 0; k < 8; k++) {
            double radius = shape.applyAsDouble(high) - 0.6;
            c.set(r + (int) Math.round(Math.cos(k * Math.PI / 4) * radius), high, r + (int) Math.round(Math.sin(k * Math.PI / 4) * radius), light);
        }
        for (int x : spots(1, 2 * r - 1)) {
            for (int z : spots(1, 2 * r - 1)) {
                if (Math.hypot(x - r, z - r) < r - 1) {
                    c.set(x, 0, z, light);
                }
            }
        }
        gate(r, 2 * r, Direction.SOUTH, 1, 3);
    }

    private void silos() {
        int shape = form % 4;
        int r = Math.min(w, d) >= 27 ? 5 : Math.min(w, d) >= 15 ? 4 : 3;
        int cell = 2 * r + 4;
        int nx = Math.max(1, (w + 1) / cell);
        int nz = Math.max(1, (d + 1) / cell);
        int high = 6 + floors * 3;
        int x1 = nx * cell;
        int z1 = nz * cell;
        c.clear(0, 1, 0, x1, high, z1);
        c.fill(0, 0, 0, x1, 0, z1, p.plinth.full());
        lights(1, 1, x1 - 1, z1 - 1, 0);
        frame(0, 0, x1, z1, 0, p.accent);
        int last = -1;
        for (int i = 0; i < nx; i++) {
            for (int j = 0; j < nz; j++) {
                int x = i * cell + r + 2;
                int z = j * cell + r + 2;
                boolean ball = shape == 1 || shape == 3 && (i + j) % 2 == 1;
                int top = shape == 2 ? high : high - (i + 2 * j) % 3 * 2;
                if (ball) {
                    sphere(x, r + 3, z, r);
                } else {
                    tank(x, z, r, 0, top, shape != 2, true);
                }
                if (i > 0) {
                    int y = ball || last < 0 ? 4 : Math.min(top, last) - 2;
                    for (int k = x - cell; k <= x; k++) {
                        c.soft(k, y, z - 1, p.accent.defaultBlockState());
                    }
                }
                last = ball ? -1 : top;
                if (shape == 2) {
                    c.ring(x, high + 1, z, r + 0.4, p.pane.defaultBlockState());
                    c.set(x + r, high + 1, z, Canvas.AIR);
                }
            }
        }
        for (int x = 0; x <= x1; x++) {
            c.set(x, 0, z1 + 1, Canvas.stairs(p.plinth.stairs(), Direction.NORTH));
        }
    }

    // ---------------------------------------------------------------- Offene Anlagen

    private void refinery() {
        int fh = 5;
        c.clear(0, 1, 0, w - 1, floors * fh + 1, d - 1);
        c.fill(0, 0, 0, w - 1, 0, d - 1, p.plinth.full());
        lights(1, 1, w - 2, d - 2, 0);
        frame(0, 0, w - 1, d - 1, 0, p.accent);
        List<Integer> px = posts(w);
        List<Integer> pz = posts(d);
        for (int f = 1; f < floors; f++) {
            int y = f * fh;
            int back = Math.max(9, d - 1 - (form % 3 == 1 ? (f - 1) * 4 : 0));
            c.fill(0, y, 0, w - 1, y, back, p.deck);
            lights(1, 1, w - 2, back - 1, y);
            frame(0, 0, w - 1, back, y, p.accent);
            frame(0, 0, w - 1, back, y + 1, p.pane);
        }
        int top = floors * fh - 1;
        for (int x : px) {
            for (int z : pz) {
                for (int y = 1; y <= top; y++) {
                    boolean under = z == 0 || y < (floors - 1) * fh && (!c.empty(x, (y / fh + 1) * fh, z));
                    if (under && (z > 3 || z == 0)) {
                        c.set(x, y, z, p.frame);
                    }
                }
            }
        }
        for (int x : px) {
            c.set(x, top, 0, light);
        }
        // Kolonnen durch alle Ebenen
        int n = 0;
        for (int x = 5; x < w - 4; x += 8) {
            int z = d / 2 + (n % 2 == 0 ? 1 : -1);
            int high = floors * fh + 3 + n % 3 * 3;
            tank(x, z, 2, 0, high, form % 2 == 0, false);
            for (int f = 1; f < floors; f++) {
                c.set(x + 4, f * fh, z, light);
            }
            if (n > 0) {
                pipe(x - 8, high - 6, z, x, high - 6, z, high - 5);
            }
            n++;
        }
        if (floors > 1) {
            stairs((w - fh) / 2, 1, 0, fh, floors - 1, 1, false);
        }
        chimney(-3, 3, 0, floors * fh + 12);
        for (int x = 0; x < w; x++) {
            c.set(x, 0, d, Canvas.stairs(p.plinth.stairs(), Direction.NORTH));
        }
    }

    private static List<Integer> posts(int length) {
        int n = Math.max(1, Math.round((length - 1) / 7f));
        List<Integer> list = new ArrayList<>();
        for (int i = 0; i <= n; i++) {
            list.add(Math.round(i * (length - 1) / (float) n));
        }
        return list;
    }

    private void hangar() {
        int rise = Math.min(w / 2, 5 + floors * 3);
        floor(0, 0, w - 1, d - 1, 0, p.accent);
        frame(0, 0, w - 1, d - 1, 0, p.plinth.full());
        int base = form % 2 == 0 ? 3 : 1;
        c.clear(1, 1, 1, w - 2, base, d - 2);
        c.walls(0, 1, 0, w - 1, base, d - 1, p.base);
        barrel(0, 0, w - 1, d - 1, base + 1, rise, form % 3 == 0 ? p.wall(1, 0) : form % 3 == 1 ? p.deck : p.roof.full());
        int half = Math.min(w / 5, 5);
        gate((w - 1) / 2, d - 1, Direction.SOUTH, half, Math.max(3, Math.min(6, rise - 3)));
        if (form >= 5) { // Anbau an der Seite
            box(-7, 3, 0, d - 4, 0, 6, facade, 6);
            c.clear(0, 1, d / 2 - 1, 0, 3, d / 2 + 1);
        }
    }

    private void controlTower() {
        int fh = 5;
        int big = (w - 1) / 2;
        int r = Math.max(3, big / 2);
        int m = big;
        int top = (floors - 1) * fh;
        for (int f = 0; f < floors - 1; f++) {
            int y0 = f * fh;
            c.disc(m, y0, m, r + 0.4, p.floor.defaultBlockState());
            c.ring(m, y0, m, r + 0.4, (f == 0 ? p.plinth.full() : p.accent).defaultBlockState());
            c.set(m, y0, m, light);
            for (int y = y0 + 1; y < y0 + fh; y++) {
                c.disc(m, y, m, r + 0.4, Canvas.AIR);
                c.ring(m, y, m, r + 0.4, p.wall(1, f * 2).defaultBlockState());
            }
            for (Direction side : new Direction[] {Direction.EAST, Direction.WEST, Direction.SOUTH}) {
                c.fill(m + side.getStepX() * r, y0 + 1, m + side.getStepZ() * r, m + side.getStepX() * r, y0 + fh - 1, m + side.getStepZ() * r, form % 2 == 0 ? p.glass : p.accent);
            }
        }
        // Kanzel, die sich nach oben öffnet
        for (int i = 1; i <= big - r; i++) {
            c.disc(m, top - i, m, big - i + 0.4, p.trim.full().defaultBlockState());
            c.disc(m, top - i, m, r - 0.7, Canvas.AIR);
        }
        for (int f = 1; f < floors - 1; f++) { // Zwischenböden, die die Kanzel überdeckt hat
            c.disc(m, f * fh, m, r - 0.7, p.floor.defaultBlockState());
            c.set(m, f * fh, m, light);
        }
        c.disc(m, top, m, big + 0.4, p.floor.defaultBlockState());
        c.ring(m, top, m, big + 0.4, p.accent.defaultBlockState());
        for (int y = top + 1; y < top + fh; y++) {
            c.disc(m, y, m, big + 0.4, Canvas.AIR);
            c.ring(m, y, m, big + 0.4, (y == top + 1 ? p.wall(1, 0) : p.glass).defaultBlockState());
        }
        c.disc(m, top + fh, m, big + 1.4, p.trim.full().defaultBlockState());
        c.disc(m, top + fh, m, big + 0.4, p.deck.defaultBlockState());
        for (int y : new int[] {top, top + fh}) {
            for (int x : spots(0, 2 * big)) {
                for (int z : spots(0, 2 * big)) {
                    if (Math.hypot(x - m, z - m) < big - 0.7) {
                        c.set(x, y, z, light);
                    }
                }
            }
        }
        c.disc(m, top + fh + 1, m, Math.max(1.5, r - 1), p.accent.defaultBlockState());
        c.set(m, top + fh + 1, m, light);
        antenna(m, top + fh + 2, m, 5);
        for (int y = 1; y <= top; y++) {
            c.set(m, y, m - r, p.frame);
            c.set(m, y, m - r + 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        }
        gate(m, m + r, Direction.SOUTH, 0, 2);
    }

    // ---------------------------------------------------------------- Riesige Basen

    /** Großer Block: Lichthof in der Mitte, auf jeder Ebene acht Hallen mit eigener Bodenfarbe, vier Ecktürme. */
    private void megaBlock() {
        int fh = 8;
        int ax0 = w / 3;
        int ax1 = w - 1 - w / 3;
        int az0 = d / 3;
        int az1 = d - 1 - d / 3;
        int top = floors * fh;
        for (int f = 0; f < floors; f++) {
            int y = f * fh;
            box(0, 0, w - 1, d - 1, y, y + fh, facade, fh);
            c.fill(1, y, 1, w - 2, y, d - 2, p.floor);
            int[] xs = {0, ax0, ax1, w - 1};
            int[] zs = {0, az0, az1, d - 1};
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 3; j++) {
                    if (i == 1 && j == 1) {
                        continue;
                    }
                    int room = j == 0 ? i : j == 2 ? 6 - i : i == 2 ? 3 : 7;
                    frame(xs[i] + 3, zs[j] + 3, xs[i + 1] - 3, zs[j + 1] - 3, y, Palette.dyed(ROOMS[(room + f * 3) % ROOMS.length], "concrete"));
                    lights(xs[i] + 1, zs[j] + 1, xs[i + 1] - 1, zs[j + 1] - 1, y);
                }
            }
            // Trennwände mit breiten Durchgängen, zum Lichthof hin offen
            for (int x : new int[] {ax0, ax1}) {
                partition(x, 1, x, az0, y, fh);
                partition(x, az1, x, d - 2, y, fh);
            }
            for (int z : new int[] {az0, az1}) {
                partition(1, z, ax0, z, y, fh);
                partition(ax1, z, w - 2, z, y, fh);
            }
            if (f > 0) {
                hole(ax0 + 3, az0 + 3, ax1 - 3, az1 - 3, y);
            }
        }
        core(ax0 + 3, az0 + 3, ax1 - 3, az1 - 3);
        skylight(ax0 + 1, az0 + 1, ax1 - 1, az1 - 1, top);
        int tower = Math.max(7, w / 8);
        for (int x : new int[] {0, w - tower}) {
            for (int z : new int[] {0, d - tower}) {
                box(x, z, x + tower - 1, z + tower - 1, top, top + (form % 2 == 0 ? 6 : z == 0 ? 11 : 6), Facade.CURTAIN, 6);
                antenna(x + tower / 2 + 1, top + (form % 2 == 0 ? 7 : z == 0 ? 12 : 7), z + tower / 2 + 1, 5);
                hatch(x == 0 ? 0 : w - 1, z + 3, x == 0 ? 1 : -1, top - fh + 1, top);
            }
        }
        units(tower + 1, 1, w - tower - 2, az0 - 1, top + 1);
        units(tower + 1, az1 + 1, w - tower - 2, d - 2, top + 1);
        if (floors > 1) {
            stairs((w - fh) / 2, 1, 0, fh, floors - 1, 1, false);
        }
        gate((w - 1) / 2, d - 1, Direction.SOUTH, 4, 5);
        gate(0, (d - 1) / 2, Direction.WEST, 2, 4);
        gate(w - 1, (d - 1) / 2, Direction.EAST, 2, 4);
    }

    private void partition(int x0, int z0, int x1, int z1, int y, int fh) {
        c.fill(x0, y + 1, z0, x1, y + fh - 1, z1, p.wall(1, 0));
        c.fill(x0, y + 2, z0, x1, y + 2, z1, p.frame);
        int mx = (x0 + x1) / 2;
        int mz = (z0 + z1) / 2;
        int a = x0 == x1 ? 0 : 1;
        int b = 1 - a;
        c.fill(mx - 4 * a, y + 1, mz - 4 * b, mx + 4 * a, y + 6, mz + 4 * b, p.accent);
        c.fill(mx - 3 * a, y + 1, mz - 3 * b, mx + 3 * a, y + 5, mz + 3 * b, Canvas.AIR);
    }

    /** Freier Platz für das ME-System: heller Rahmen im Boden und vier Leuchtsäulen. */
    private void core(int x0, int z0, int x1, int z1) {
        c.fill(x0, 0, z0, x1, 0, z1, p.frame);
        frame(x0, z0, x1, z1, 0, p.accent);
        frame(x0 + 2, z0 + 2, x1 - 2, z1 - 2, 0, p.accent);
        lights(x0 + 1, z0 + 1, x1 - 1, z1 - 1, 0);
        for (int x : new int[] {x0, x1}) {
            for (int z : new int[] {z0, z1}) {
                for (int y = 1; y <= 6; y++) {
                    c.set(x, y, z, y % 3 == 0 ? light : p.accent);
                }
            }
        }
    }

    /** Kuppelbasis: runde Halle mit Galerien, Turm in der Mitte und vier Seitenhallen. */
    private void megaDome() {
        int fh = 7;
        int arm = Math.max(9, w / 6);
        int r = (Math.min(w, d) - 1) / 2 - arm;
        int cx = (w - 1) / 2;
        int cz = (d - 1) / 2;
        int wall = floors * fh;
        double radius = r + 0.4;
        int half = Math.max(6, r / 2);
        // Seitenhallen zuerst, die Rundhalle schneidet sich hinein
        box(cx - half, cz, cx + half, d - 1, 0, fh + 1, facade, 7);
        box(cx - half, 0, cx + half, cz, 0, fh + 1, facade, 7);
        box(cx, cz - half, w - 1, cz + half, 0, fh + 1, facade, 7);
        box(0, cz - half, cx, cz + half, 0, fh + 1, facade, 7);
        c.disc(cx, 0, cz, radius, p.floor.defaultBlockState());
        c.ring(cx, 0, cz, radius, p.plinth.full().defaultBlockState());
        for (int k = 0; k < 8; k++) {
            Block color = Palette.dyed(ROOMS[k], "concrete");
            for (double a = k * Math.PI / 4 + 0.08; a < (k + 1) * Math.PI / 4 - 0.08; a += 0.01) {
                c.set(cx + (int) Math.round(Math.cos(a) * r * 0.72), 0, cz + (int) Math.round(Math.sin(a) * r * 0.72), color);
            }
        }
        for (int y = 1; y <= wall; y++) {
            c.disc(cx, y, cz, radius, Canvas.AIR);
            ribbed(cx, y, cz, radius, y == wall || y == 1);
        }
        dome(cx, wall + 1, cz, r, form % 2 == 0 ? p.glass : p.wall(1, 0));
        round(cx, cz, r, 0, 0);
        int inner = r - 8;
        for (int f = 1; f < floors; f++) {
            int y = f * fh;
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    double dist = Math.hypot(x, z);
                    if (dist <= radius - 1.1 && dist > inner) {
                        c.set(cx + x, y, cz + z, dist <= inner + 1.1 ? p.accent : p.floor);
                        if (dist <= inner + 1.1) {
                            c.set(cx + x, y + 1, cz + z, p.pane);
                        }
                    }
                }
            }
            round(cx, cz, r, inner + 1.2, y);
        }
        if (floors > 1) {
            stairs(cx - 3, cz - r + 2, 0, fh, floors - 1, 1, true);
        }
        // Turm für das ME-System
        int core = Math.max(4, r / 5);
        for (int f = 0; f < floors; f++) {
            int y = f * fh;
            if (f > 0) {
                c.disc(cx, y, cz, core + 0.4, p.floor.defaultBlockState());
                c.ring(cx, y, cz, core + 0.4, p.accent.defaultBlockState());
                c.ring(cx, y + 1, cz, core + 0.4, p.pane.defaultBlockState());
                for (int z = cz + core; z <= cz + inner + 1; z++) { // Brücke zur Galerie
                    c.fill(cx - 2, y, z, cx + 2, y, z, p.floor);
                    c.set(cx - 2, y + 1, z, p.pane);
                    c.set(cx + 2, y + 1, z, p.pane);
                    c.clear(cx - 1, y + 1, z, cx + 1, y + 1, z);
                    if ((z - cz - core) % 6 == 2) {
                        c.set(cx, y, z, light);
                    }
                }
            } else {
                c.disc(cx, 0, cz, core + 0.4, p.frame.defaultBlockState());
                c.ring(cx, 0, cz, core + 0.4, p.accent.defaultBlockState());
            }
            c.set(cx, y, cz, light);
            for (int[] at : new int[][] {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}}) {
                int o = Math.round(core * 0.7f);
                for (int b = 1; b <= (f == floors - 1 ? 4 : fh - 1); b++) {
                    c.set(cx + at[0] * o, y + b, cz + at[1] * o, b % 3 == 0 ? light : p.accent);
                }
            }
        }
        // Durchgänge in die vier Seitenhallen
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Direction along = side.getClockWise();
            for (int k = r - 3; k <= r + 1; k++) {
                for (int s = -4; s <= 4; s++) {
                    int x = cx + side.getStepX() * k + along.getStepX() * s;
                    int z = cz + side.getStepZ() * k + along.getStepZ() * s;
                    for (int y = 1; y <= 6; y++) {
                        boolean rim = Math.abs(s) == 4 || y == 6;
                        if (!rim) {
                            if (side != Direction.NORTH || k >= r) {
                                c.set(x, y, z, Canvas.AIR);
                            }
                        } else if (k == r) {
                            c.set(x, y, z, p.accent);
                        }
                    }
                }
            }
        }
        gate(cx, d - 1, Direction.SOUTH, 3, 4);
        gate(0, cz, Direction.WEST, 2, 4);
        gate(w - 1, cz, Direction.EAST, 2, 4);
    }

    private void round(int cx, int cz, int r, double inner, int y) {
        for (int x : spots(cx - r, cx + r)) {
            for (int z : spots(cz - r, cz + r)) {
                double dist = Math.hypot(x - cx, z - cz);
                if (dist < r - 0.7 && dist > inner) {
                    c.set(x, y, z, light);
                }
            }
        }
        if (inner > 0) { // Auf der schmalen Galerie zusätzlich rundum
            int n = Math.max(12, r);
            for (int k = 0; k < n; k++) {
                double a = 2 * Math.PI * k / n;
                c.set(cx + (int) Math.round(Math.cos(a) * (r - 4)), y, cz + (int) Math.round(Math.sin(a) * (r - 4)), light);
            }
        }
    }

    /** Terrassenbasis: jede Ebene kleiner als die darunter, begrünte Terrassen, Treppe im Kern. */
    private void megaTerrace() {
        int fh = 7;
        int step = Math.max(2, Math.min((Math.min(w, d) - 21) / (2 * Math.max(1, floors - 1)), 7));
        int cx = (w - 1) / 2;
        int cz = (d - 1) / 2;
        for (int f = 0; f < floors; f++) {
            int in = f * step;
            int x0 = form % 3 == 1 ? in / 2 : in;
            int z0 = form % 3 == 2 ? 0 : in;
            int x1 = w - 1 - (form % 3 == 1 ? in / 2 : in);
            int z1 = d - 1 - in;
            int y = f * fh;
            box(x0, z0, x1, z1, y, y + fh, f % 2 == 0 ? facade : Facade.CURTAIN, fh);
            Block line = Palette.dyed(ROOMS[f % ROOMS.length], "concrete");
            frame(x0 + 3, z0 + 3, x1 - 3, z1 - 3, y, line);
            lights(x0 + 1, z0 + 1, x1 - 1, z1 - 1, y);
            if (f > 0) {
                // Tür auf die Terrasse
                c.door(cx, y + 1, z1, p.style.door, Direction.NORTH);
                if (step >= 4) {
                    for (int x = x0; x <= x1; x++) {
                        if (Math.abs(x - cx) > 2 && x % 7 < 4) {
                            c.soft(x, y + 1, z1 + step - 1, Canvas.leaves(p.style.leaves));
                        }
                    }
                }
            }
        }
        int top = floors * fh;
        int last = (floors - 1) * step;
        if (floors > 1) {
            stairs(cx - 3, cz - 4, 0, fh, floors - 1, 1, true);
        }
        core(cx - 4, cz + 1, cx + 4, Math.min(cz + 9, d - 1 - last - 3));
        int crown = Math.max(3, (Math.min(w, d) - 2 * last) / 5);
        int back = form % 3 == 2 ? (d - 1 - last) / 2 : cz;
        skylight(cx - crown, back - crown, cx + crown, back + crown, top);
        for (int a : new int[] {-1, 1}) {
            antenna(cx + a * (crown + 2), top + 1, back, 6);
        }
        gate(cx, d - 1, Direction.SOUTH, 4, 4);
    }
}
