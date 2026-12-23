package io.github.stanis360.stadtimglas.client;

import io.github.stanis360.stadtimglas.client.CityMesh.Layer;
import io.github.stanis360.stadtimglas.logic.BuildingType;
import io.github.stanis360.stadtimglas.logic.CityGrid;
import java.util.Random;

/** Entwirft die Häuser, Straßen und den Sockel. Gleicher Platz und gleiche Stufe geben immer dasselbe Haus. */
final class Architect {
    static final int GRASS = 0, SOIL = 1, ROAD = 2, COBBLE = 3, PAVE = 4, WATER = 5, WHEAT = 6, CARROT = 7;
    static final int TIMBER = 8, BRICK = 9, WOOD = 10, STONE = 11, WHITE_TOWER = 12, GLASS_TOWER = 13, DARK_TOWER = 14, HALL = 15;
    static final int RED_ROOF = 24, DARK_ROOF = 25, BLUE_ROOF = 26, FLAT_ROOF = 27, METAL = 28, OAK = 29, BRASS = 30, LEAVES = 31;
    static final int LOG = 32, FURNACE = 33, FIRE = 34, RED_AWNING = 35, YELLOW_AWNING = 36, COIL = 37, PLAIN = 38, SCAFFOLD = 39;
    static final int CRATE = 40, GOLD = 41, CYAN = 42, SANDSTONE = 43, COLUMN = 44, CLOCK = 45, RAIL = 46, FLOWERS = 47, STEEL = 48, GREENHOUSE = 49;
    static final int HALO = 50, TEAL_TOWER = 52, BRONZE_TOWER = 53, DECO_TOWER = 54, ONYX_TOWER = 55, WALNUT = 56;

    private static final int WHITE = CityMesh.WHITE;
    private static final int[] LEAF_TINTS = {WHITE, 0xFFE8FFD0, 0xFFD0F0C8, 0xFFFFE0A0, 0xFFFFC8DC};
    /** Putzfarben, Dachfarben und Blüten. So sehen auch gleiche Häuser verschieden aus. */
    private static final int[] PLASTER = {WHITE, WHITE, 0xFFFFE2B8, 0xFFFFD0C0, 0xFFD6E8F4, 0xFFDDF0D0, 0xFFFFF0A8, 0xFFE8D8F0};
    private static final int[] SHINGLES = {WHITE, WHITE, 0xFFFFD8B0, 0xFFE0D0D8, 0xFFFFECC8};
    private static final int[] BLOSSOMS = {0xFFF2D13C, 0xFFE8554D, 0xFFFFFFFF, 0xFFC06BE0, 0xFFFF9BC4, 0xFFFFA040};
    static final double WALK = 0.012;

    private final CityMesh m;
    private final int tier;
    private final double cell;

    Architect(CityMesh mesh, int tier) {
        m = mesh;
        this.tier = tier;
        cell = CityGrid.cell(tier);
    }

    // ---------------------------------------------------------------- Boden und Sockel

    void ground() {
        double r = CityGrid.radius(tier);
        m.origin(0, 0, 0, 0);
        disc(GRASS, 0, r - 0.05, 0);
        disc(tier >= 3 ? RAIL : COBBLE, r - 0.22, r - 0.08, 0.008);
        for (int line = 0; line <= CityGrid.HALF; line += 2) {
            street(CityGrid.center(tier, line) + cell / 2 + CityGrid.ROAD / 2);
        }
        rim(r);
        pedestal(r);
        knob(r);
    }

    /** Zwei Straßen in jeder Richtung mit diesem Abstand zur Mitte. */
    private void street(double distance) {
        double r = CityGrid.radius(tier) - 0.2;
        if (distance >= r - 0.1) {
            return;
        }
        for (int side = -1; side <= 1; side += 2) {
            double at = side * distance;
            double half = Math.sqrt(r * r - at * at);
            double w = CityGrid.ROAD / 2 - 0.008;
            int tile = tier < 3 ? COBBLE : ROAD;
            int pieces = (int) Math.ceil(half * 2 / CityMesh.TILE);
            for (int i = 0; i < pieces; i++) {
                double a = -half + half * 2 * i / pieces;
                double b = -half + half * 2 * (i + 1) / pieces;
                m.quad(tile, WHITE, 0, 0, 1, 0.3f, a, 0.006, at + w, b, 0.006, at + w, b, 0.006, at - w, a, 0.006, at - w);
                m.quad(tile, WHITE, 0, 0, 0.3f, 1, at - w, 0.007, b, at + w, 0.007, b, at + w, 0.007, a, at - w, 0.007, a);
            }
            if (tier >= 3) {
                for (double t = -half + 0.1; t < half - 0.1; t += 0.16) {
                    m.on(Layer.DETAIL).quad(PLAIN, 0xFFF0E8C8, 0, 0, 0.1f, 0.1f, t, 0.009, at + 0.006, t + 0.07, 0.009, at + 0.006, t + 0.07, 0.009, at - 0.006, t, 0.009, at - 0.006);
                    m.quad(PLAIN, 0xFFF0E8C8, 0, 0, 0.1f, 0.1f, at - 0.006, 0.0095, t + 0.07, at + 0.006, 0.0095, t + 0.07, at + 0.006, 0.0095, t, at - 0.006, 0.0095, t);
                }
                m.on(Layer.MAIN);
            }
            if (tier >= 4) {
                crossings(at, half);
            }
        }
    }

    /** Zebrastreifen vor jeder Kreuzung. */
    private void crossings(double at, double half) {
        m.on(Layer.DETAIL);
        for (int line = 0; line <= CityGrid.HALF; line += 2) {
            double cross = CityGrid.center(tier, line) + cell / 2 + CityGrid.ROAD / 2;
            for (int side = -1; side <= 1; side += 2) {
                for (int end = -1; end <= 1; end += 2) {
                    double t = side * cross + end * (CityGrid.ROAD / 2 + 0.035);
                    if (Math.abs(t) > half - 0.12) {
                        continue;
                    }
                    for (int i = -2; i <= 2; i++) {
                        double s = at + i * 0.028;
                        m.quad(PLAIN, 0xFFF2F0EA, 0, 0, 0.1f, 0.1f, t - 0.025, 0.0105, s + 0.008, t + 0.025, 0.0105, s + 0.008, t + 0.025, 0.0105, s - 0.008, t - 0.025, 0.0105, s - 0.008);
                        m.quad(PLAIN, 0xFFF2F0EA, 0, 0, 0.1f, 0.1f, s - 0.008, 0.011, t + 0.025, s + 0.008, 0.011, t + 0.025, s + 0.008, 0.011, t - 0.025, s - 0.008, 0.011, t - 0.025);
                    }
                }
            }
        }
        m.on(Layer.MAIN);
    }

    private void disc(int tile, double inner, double outer, double y) {
        int segments = segments(outer);
        int rings = Math.max(1, (int) Math.round((outer - inner) / CityMesh.TILE));
        for (int ring = 0; ring < rings; ring++) {
            double r0 = inner + (outer - inner) * ring / rings;
            double r1 = inner + (outer - inner) * (ring + 1) / rings;
            for (int i = 0; i < segments; i++) {
                double a = Math.PI * 2 * i / segments;
                double b = Math.PI * 2 * (i + 1) / segments;
                m.quad(tile, WHITE, 0, 0, 1, 1, Math.cos(b) * r1, y, Math.sin(b) * r1, Math.cos(a) * r1, y, Math.sin(a) * r1,
                        Math.cos(a) * r0, y, Math.sin(a) * r0, Math.cos(b) * r0, y, Math.sin(b) * r0);
            }
        }
    }

    private static int segments(double radius) {
        return Math.max(64, (int) Math.round(radius * 2.5) * 4);
    }

    /** Bäume, Büsche und Blumen auf dem Streifen, auf dem kein Bauplatz liegt. */
    private void rim(double r) {
        Random random = new Random(tier * 97L);
        double free = r - (tier >= 3 ? 0.34 : 0.3);
        double lot = cell / 2 + 0.05;
        double road = CityGrid.ROAD / 2 + 0.05;
        java.util.List<double[]> taken = new java.util.ArrayList<>();
        for (int n = 0; n < r * r * 40; n++) {
            double a = random.nextDouble() * Math.PI * 2;
            double d = Math.sqrt(random.nextDouble()) * free;
            double x = Math.cos(a) * d;
            double z = Math.sin(a) * d;
            boolean blocked = Math.abs(x) < lot && Math.abs(z) < lot || taken.stream().anyMatch(t -> Math.hypot(t[0] - x, t[1] - z) < 0.15);
            for (int line = 0; line <= CityGrid.HALF && !blocked; line += 2) {
                double street = CityGrid.center(tier, line) + cell / 2 + CityGrid.ROAD / 2;
                blocked = street < r - 0.3 && (Math.abs(Math.abs(x) - street) < road || Math.abs(Math.abs(z) - street) < road);
            }
            for (int other : CityGrid.lots(tier)) {
                blocked |= Math.abs(CityGrid.center(tier, CityGrid.column(other)) - x) < lot && Math.abs(CityGrid.center(tier, CityGrid.row(other)) - z) < lot;
            }
            if (blocked) {
                continue;
            }
            taken.add(new double[] {x, z});
            double room = CityGrid.domeHeight(tier, Math.abs(x) + 0.09, Math.abs(z) + 0.09) - 0.06;
            m.origin(x, -WALK + 0.001, z, 0);
            int kind = random.nextInt(10);
            if (kind < 4 && room > 0.18) {
                tree(0, 0, 0.17 + random.nextDouble() * 0.14, room, random);
            } else if (kind < 6) {
                m.on(Layer.DETAIL).block(LEAVES, LEAF_TINTS[random.nextInt(LEAF_TINTS.length)], 0, WALK, 0, 0.09, 0.06, 0.08);
                m.block(LEAVES, WHITE, 0.045, WALK, 0.03, 0.06, 0.04, 0.06);
            } else if (kind == 6) {
                m.on(Layer.DETAIL).block(COBBLE, WHITE, 0, WALK, 0, 0.07, 0.035, 0.05);
                m.block(COBBLE, 0xFFDDDDDD, 0.035, WALK, 0.025, 0.04, 0.02, 0.04);
            } else {
                for (int i = 0; i < 5; i++) {
                    flower((random.nextDouble() - 0.5) * 0.14, (random.nextDouble() - 0.5) * 0.14, WALK, random);
                }
            }
            m.on(Layer.MAIN);
        }
        m.origin(0, 0, 0, 0);
    }

    private void flower(double x, double z, double y, Random random) {
        double tall = 0.014 + random.nextDouble() * 0.014;
        m.on(Layer.DETAIL).block(LEAVES, WHITE, x, y, z, 0.006, tall, 0.006);
        m.block(PLAIN, BLOSSOMS[random.nextInt(BLOSSOMS.length)], x, y + tall, z, 0.018, 0.01, 0.018);
    }

    /** Nussholz mit Messingbändern auf einem dunklen Metallfuß, oben ein Messingring als Fassung für das Glas. */
    private void pedestal(double r) {
        ring(METAL, r * 0.8, r * 0.8, -1, -0.45, CityMesh.TILE);
        ring(BRASS, r * 0.86, r * 0.86, -1, -0.92, CityMesh.TILE);
        ledge(BRASS, r * 0.8, r * 0.86, -0.92, true);
        ring(BRASS, r * 0.84, r * 0.84, -0.5, -0.45, CityMesh.TILE);
        ledge(METAL, r * 0.78, r * 1.03, -0.45, false);
        ring(WALNUT, r + 0.03, r + 0.03, -0.42, -0.05, CityMesh.TILE);
        ring(BRASS, r + 0.045, r + 0.045, -0.45, -0.405, CityMesh.TILE);
        ledge(BRASS, r + 0.02, r + 0.045, -0.405, true);
        ledge(WALNUT, r - 0.05, r + 0.03, -0.05, true);
        int straps = Math.max(12, (int) Math.round(r * 2 * Math.PI / 1.0) / 4 * 4);
        for (int i = 0; i < straps; i++) {
            double a = Math.PI * 2 * (i + 0.5) / straps;
            strap(a, 0.045, r + 0.047, -0.41, -0.03, BRASS);
            strap(a, 0.012, r + 0.056, -0.345, -0.315, GOLD);
            strap(a, 0.012, r + 0.056, -0.135, -0.105, GOLD);
        }
        ring(BRASS, r + 0.055, r + 0.05, -0.05, 0.0, CityMesh.TILE);
        ledge(BRASS, r + 0.01, r + 0.05, 0.0, true);
        ring(BRASS, r + 0.015, r + 0.01, 0, 0.035, CityMesh.TILE);
        ledge(BRASS, r - 0.06, r + 0.01, 0.035, true);
        ring(BRASS, -(r - 0.06), -(r - 0.06), 0, 0.035, CityMesh.TILE);
    }

    /** Kleine Platte außen am Rand, halb so breit wie angegeben zu jeder Seite. */
    private void strap(double angle, double half, double r, double y0, double y1, int tile) {
        double turn = half / r;
        double ax = Math.cos(angle - turn), az = Math.sin(angle - turn), bx = Math.cos(angle + turn), bz = Math.sin(angle + turn);
        double in = r - 0.03;
        m.quad(tile, WHITE, 0, 0, 0.3f, 1, bx * r, y0, bz * r, ax * r, y0, az * r, ax * r, y1, az * r, bx * r, y1, bz * r);
        m.quad(tile, 0xFFCCCCCC, 0, 0, 0.1f, 1, ax * r, y0, az * r, ax * in, y0, az * in, ax * in, y1, az * in, ax * r, y1, az * r);
        m.quad(tile, 0xFFCCCCCC, 0, 0, 0.1f, 1, bx * in, y0, bz * in, bx * r, y0, bz * r, bx * r, y1, bz * r, bx * in, y1, bz * in);
        m.quad(tile, WHITE, 0, 0, 0.3f, 0.1f, bx * r, y1, bz * r, ax * r, y1, az * r, ax * in, y1, az * in, bx * in, y1, bz * in);
    }

    /** Messingknauf oben auf der Glasglocke. */
    private void knob(double r) {
        double s = 0.55 + tier * 0.15;
        double y = r - 0.03;
        m.on(Layer.DETAIL);
        m.block(BRASS, WHITE, 0, y, 0, 0.2 * s, 0.035 * s, 0.2 * s);
        m.block(GOLD, WHITE, 0, y + 0.035 * s, 0, 0.12 * s, 0.03 * s, 0.12 * s);
        m.block(BRASS, WHITE, 0, y + 0.065 * s, 0, 0.06 * s, 0.04 * s, 0.06 * s);
        m.block(GOLD, WHITE, 0, y + 0.105 * s, 0, 0.13 * s, 0.09 * s, 0.13 * s);
        m.block(GOLD, 0xFFFFF0C0, 0, y + 0.12 * s, 0, 0.16 * s, 0.06 * s, 0.09 * s);
        m.block(GOLD, 0xFFFFF0C0, 0, y + 0.12 * s, 0, 0.09 * s, 0.06 * s, 0.16 * s);
        m.block(GOLD, WHITE, 0, y + 0.195 * s, 0, 0.07 * s, 0.02 * s, 0.07 * s);
        m.on(Layer.MAIN);
    }

    /** Ring von außen gesehen, bei negativem Radius von innen. */
    private void ring(int tile, double r0, double r1, double y0, double y1, double width) {
        boolean inside = r0 < 0;
        double lower = Math.abs(r0);
        double upper = Math.abs(r1);
        int n = segments(lower);
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * (inside ? i : i + 1) / n;
            double b = Math.PI * 2 * (inside ? i + 1 : i) / n;
            m.quad(tile, WHITE, 0, 0, 1, (float) Math.min(1, (y1 - y0) / width), Math.cos(a) * lower, y0, Math.sin(a) * lower, Math.cos(b) * lower, y0, Math.sin(b) * lower,
                    Math.cos(b) * upper, y1, Math.sin(b) * upper, Math.cos(a) * upper, y1, Math.sin(a) * upper);
        }
    }

    private void ledge(int tile, double inner, double outer, double y, boolean up) {
        int n = segments(outer);
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * (up ? i + 1 : i) / n;
            double b = Math.PI * 2 * (up ? i : i + 1) / n;
            m.quad(tile, WHITE, 0, 0, 1, 0.3f, Math.cos(a) * outer, y, Math.sin(a) * outer, Math.cos(b) * outer, y, Math.sin(b) * outer,
                    Math.cos(b) * inner, y, Math.sin(b) * inner, Math.cos(a) * inner, y, Math.sin(a) * inner);
        }
    }

    // ---------------------------------------------------------------- Häuser

    void lot(int lot, BuildingType type) {
        Random random = new Random(lot * 7919L + tier * 31L);
        random.nextInt();
        double room = CityGrid.headroom(tier, lot) - 0.04;
        m.origin(CityGrid.center(tier, CityGrid.column(lot)), 0, CityGrid.center(tier, CityGrid.row(lot)), facing(lot));
        m.on(Layer.MAIN);
        double h = cell / 2 - 0.012;
        boolean green = type == null || type == BuildingType.PARK || type == BuildingType.FARM;
        int side = green || tier < 3 ? GRASS : PAVE;
        m.walls(side, WHITE, -h, 0, -h, h, WALK, h, CityMesh.TILE, CityMesh.TILE);
        m.floor(type == null || type == BuildingType.PARK ? FLOWERS : side, WHITE, h, WALK);
        if (type == null) {
            if (random.nextInt(3) == 0) {
                tree((random.nextDouble() - 0.5) * h, (random.nextDouble() - 0.5) * h, 0.16 + random.nextDouble() * 0.08, room, random);
            }
            for (int i = 0; i < 5; i++) {
                flower((random.nextDouble() - 0.5) * h * 1.7, (random.nextDouble() - 0.5) * h * 1.7, WALK, random);
            }
            m.on(Layer.MAIN);
            return;
        }
        double near = 1 - CityGrid.distance(tier, lot) / CityGrid.radius(tier);
        switch (type) {
            case HOME -> home(random, h, near, room);
            case WORKSHOP -> workshop(random, h, room);
            case SMELTER -> smelter(random, h, room);
            case FARM -> farm(random, h, room);
            case PARK -> park(random, h, room);
            case MARKET -> market(random, h, room);
            case POWER -> power(h, room);
        }
        m.on(Layer.MAIN);
    }

    /** Die Vorderseite zeigt zur nächsten Straße. */
    private static int facing(int lot) {
        int column = CityGrid.column(lot);
        int row = CityGrid.row(lot);
        boolean alongX = (column * 3 + row * 5 & 1) == 0;
        if (alongX) {
            return row == 0 ? 0 : (Math.abs(row) % 2 == 1) == row > 0 ? 2 : 0;
        }
        return column == 0 ? 1 : (Math.abs(column) % 2 == 1) == column > 0 ? 1 : 3;
    }

    private void home(Random random, double h, double near, double room) {
        double most = new double[] {1.4, 2.8, 6, 12, 27}[tier - 1];
        int floors = (int) Math.max(1, Math.round((0.18 + 0.82 * Math.pow(near, 1.3)) * most * (0.7 + random.nextDouble() * 0.5)));
        double storey = 0.17;
        floors = (int) Math.min(floors, Math.max(1, Math.floor((room - 0.16) / storey)));
        if (floors <= 3) {
            cottage(random, h, floors, storey);
        } else if (floors <= 5) {
            townhouse(random, h, floors, storey);
        } else {
            tower(random, h, floors, storey, room);
        }
    }

    private void cottage(Random random, double h, int floors, double storey) {
        int wall = new int[] {TIMBER, TIMBER, BRICK, WOOD, STONE}[random.nextInt(5)];
        int paint = wall == TIMBER ? PLASTER[random.nextInt(PLASTER.length)] : WHITE;
        int shingle = SHINGLES[random.nextInt(SHINGLES.length)];
        int roof = new int[] {RED_ROOF, RED_ROOF, BLUE_ROOF, DARK_ROOF}[random.nextInt(4)];
        double x = h * (0.72 + random.nextDouble() * 0.1);
        double z = h * (0.52 + random.nextDouble() * 0.12);
        double back = -h * 0.18;
        double top = WALK + floors * storey;
        double peak = 0.1 + random.nextDouble() * 0.05;
        m.facade(wall, paint, true, -x, WALK, back - z, x, top, back + z, x * 2, storey * 2);
        m.gable(roof, wall == TIMBER ? PLAIN : wall, shingle, paint, -x, back - z, x, back + z, top, peak, 0.03);
        // Blumenkästen unter den Fenstern
        m.on(Layer.DETAIL);
        for (int i = -1; i <= 1; i += 2) {
            m.block(LOG, WHITE, i * x * 0.5, WALK + 0.028, back + z + 0.012, x * 0.55, 0.014, 0.02);
            m.block(PLAIN, BLOSSOMS[random.nextInt(BLOSSOMS.length)], i * x * 0.5, WALK + 0.042, back + z + 0.012, x * 0.5, 0.012, 0.016);
        }
        m.on(Layer.MAIN);
        double side = random.nextBoolean() ? 1 : -1;
        m.block(BRICK, 0xFFCCCCCC, side * x * 0.55, top + peak * 0.2, back - z * 0.4, 0.05, peak * 1.1, 0.05);
        m.block(PLAIN, 0xFF8A8078, side * x * 0.55, top + peak * 1.3, back - z * 0.4, 0.062, 0.012, 0.062);
        m.chimneys.add(m.spot(side * x * 0.55, top + peak * 1.3, back - z * 0.4, 0));
        door(0, back + z);
        m.on(Layer.DETAIL);
        // Weg, Zaun und ein Busch im Vorgarten.
        m.top(COBBLE, WHITE, -0.025, back + z, 0.025, h, WALK + 0.002);
        for (double fx = -h + 0.01; fx < h; fx += 0.065) {
            if (Math.abs(fx) > 0.045) {
                m.block(PLAIN, 0xFFF4EBDD, fx, WALK, h - 0.012, 0.012, 0.045, 0.01);
            }
        }
        m.block(LEAVES, LEAF_TINTS[random.nextInt(LEAF_TINTS.length)], side * h * 0.6, WALK, h * 0.72, 0.08, 0.06, 0.07);
        if (random.nextBoolean()) {
            m.block(LEAVES, WHITE, -side * h * 0.65, WALK, h * 0.72, 0.06, 0.05, 0.06);
        }
        m.on(Layer.MAIN);
    }

    private void door(double x, double z) {
        m.on(Layer.DETAIL).block(LOG, 0xFFFFFFFF, x, WALK, z, 0.06, 0.1, 0.012);
        m.block(GOLD, WHITE, x + 0.018, WALK + 0.045, z + 0.007, 0.01, 0.01, 0.006);
        m.on(Layer.MAIN);
    }

    private void townhouse(Random random, double h, int floors, double storey) {
        int wall = new int[] {BRICK, STONE, TIMBER, SANDSTONE}[random.nextInt(4)];
        int paint = wall == BRICK ? WHITE : PLASTER[random.nextInt(PLASTER.length)];
        int roof = new int[] {RED_ROOF, DARK_ROOF, BLUE_ROOF}[random.nextInt(3)];
        double x = h * 0.84;
        double z = h * 0.7;
        double top = WALK + floors * storey;
        double back = -h * 0.12;
        m.facade(wall, paint, true, -x, WALK, back - z, x, top, back + z, x * 2, storey * 2);
        m.box(PLAIN, PLAIN, 0xFFE6DCC6, -x - 0.015, top, back - z - 0.015, x + 0.015, top + 0.025, back + z + 0.015);
        if (random.nextInt(3) > 0) {
            m.gable(roof, PLAIN, SHINGLES[random.nextInt(SHINGLES.length)], paint, -x, back - z, x, back + z, top + 0.025, 0.13, 0.015);
        } else {
            m.top(FLAT_ROOF, WHITE, -x, back - z, x, back + z, top + 0.027);
            roofClutter(random, x, z, back, top + 0.027);
        }
        m.block(BRICK, 0xFFCCCCCC, x * 0.6, top, back - z * 0.5, 0.06, 0.16, 0.06);
        m.chimneys.add(m.spot(x * 0.6, top + 0.17, back - z * 0.5, 0));
        door(0, back + z);
        m.on(Layer.DETAIL).block(RED_AWNING, WHITE, 0, WALK + 0.11, back + z + 0.025, x * 1.2, 0.02, 0.06);
        for (int side = -1; side <= 1; side += 2) {
            m.block(LEAVES, WHITE, side * h * 0.8, WALK, h * 0.82, 0.05, 0.05, 0.05);
        }
        m.on(Layer.MAIN);
    }

    private void tower(Random random, double h, int floors, double storey, double room) {
        int[] walls = floors <= 8 ? new int[] {WHITE_TOWER, GLASS_TOWER, DARK_TOWER, BRICK, SANDSTONE, DECO_TOWER, TEAL_TOWER}
                : new int[] {WHITE_TOWER, GLASS_TOWER, DARK_TOWER, WHITE_TOWER, TEAL_TOWER, BRONZE_TOWER, DECO_TOWER, DECO_TOWER, ONYX_TOWER, GLASS_TOWER};
        int wall = walls[random.nextInt(walls.length)];
        int paint = wall == WHITE_TOWER || wall == DECO_TOWER || wall == SANDSTONE ? PLASTER[random.nextInt(4)] : WHITE;
        double x = h * (0.76 + random.nextDouble() * 0.12);
        double y = WALK;
        m.box(PLAIN, FLAT_ROOF, wall == DARK_TOWER || wall == ONYX_TOWER ? 0xFF6A6A74 : 0xFFD8D2C6, -h * 0.94, y, -h * 0.94, h * 0.94, y + 0.02, h * 0.94);
        y += 0.02;
        lobby(random, x, y);
        // In manchen Häusern schlafen schon alle.
        boolean lit = random.nextInt(6) > 0;
        int trim = switch (wall) {
            case DARK_TOWER, BRONZE_TOWER -> 0xFFE0B25C;
            case GLASS_TOWER -> 0xFFCFE4F0;
            case ONYX_TOWER -> 0xFF5AD0E8;
            case BRICK -> 0xFFE9DCC4;
            default -> 0xFFF4F0E6;
        };
        double top = y + floors * storey;
        switch (floors <= 6 ? 0 : random.nextInt(5)) {
            case 1 -> round(random, wall, paint, trim, lit, x, y, floors, storey, room);
            case 2 -> {
                // Zwei verschieden hohe Scheiben
                double low = y + Math.round(floors * (0.6 + random.nextDouble() * 0.2)) * storey;
                double cut = x * (random.nextDouble() * 0.4 - 0.2);
                mass(wall, paint, trim, lit, -x, y, -x * 0.8, cut, top, x, storey);
                mass(wall, paint, trim, lit, cut, y, -x, x, low, x * 0.75, storey);
                roofClutter(random, (x - cut) / 2, x * 0.8, 0, low, (x + cut) / 2);
                mast(random, (cut - x) / 2, 0, top, room);
            }
            case 3 -> slanted(wall, paint, trim, lit, x, y, floors, storey, room);
            case 4 -> {
                stepped(random, wall, paint, trim, lit, x, y, floors, storey, room, true);
            }
            default -> stepped(random, wall, paint, trim, lit, x, y, floors, storey, room, false);
        }
        if (tier >= 4 && random.nextInt(4) == 0) {
            // Leuchtreklame an der Hauswand
            int color = NEON[random.nextInt(NEON.length)];
            double at = (random.nextBoolean() ? 1 : -1) * x * 0.62;
            double from = y + storey * 1.3;
            m.on(Layer.DETAIL).block(METAL, WHITE, at, from - 0.01, x + 0.03, 0.05, storey * 2 + 0.02, 0.02);
            m.on(Layer.GLOW);
            for (int i = 0; i < 4; i++) {
                m.block(PLAIN, i % 2 == 0 ? color : 0xFFFFFFFF, at, from + storey * 0.5 * i + 0.01, x + 0.034, 0.034, storey * 0.5 - 0.02, 0.022);
            }
            m.halo(at, WALK + 0.03, x + 0.08, 0.22, color & 0xFFFFFF | 0x90000000);
            m.on(Layer.MAIN);
        }
    }

    private static final int[] NEON = {0xFFFF4FA0, 0xFF45E0FF, 0xFFFFC23C, 0xFF7CFF6B, 0xFFB57BFF};

    /** Läden im Erdgeschoss. */
    private void lobby(Random random, double x, double y) {
        double e = x + 0.012;
        m.box(PLAIN, PLAIN, 0xFF4A4650, -e, y, -e, e, y + 0.13, e);
        for (Layer layer : new Layer[] {Layer.DETAIL, Layer.WINDOWS}) {
            m.on(layer);
            int color = layer == Layer.DETAIL ? 0xFFA8CFDC : 0xFFFFDC94;
            double g = e + (layer == Layer.DETAIL ? 0.002 : 0.004);
            for (int i = -1; i <= 1; i++) {
                double a = i * e * 0.62 - e * 0.25;
                double b = a + e * 0.5;
                double lo = y + 0.02;
                double hi = y + 0.095;
                m.quad(PLAIN, color, 0, 0, 0.2f, 0.2f, a, lo, g, b, lo, g, b, hi, g, a, hi, g);
                m.quad(PLAIN, color, 0, 0, 0.2f, 0.2f, b, lo, -g, a, lo, -g, a, hi, -g, b, hi, -g);
                m.quad(PLAIN, color, 0, 0, 0.2f, 0.2f, g, lo, b, g, lo, a, g, hi, a, g, hi, b);
                m.quad(PLAIN, color, 0, 0, 0.2f, 0.2f, -g, lo, a, -g, lo, b, -g, hi, b, -g, hi, a);
            }
        }
        m.on(Layer.DETAIL).block(random.nextBoolean() ? RED_AWNING : YELLOW_AWNING, WHITE, 0, y + 0.1, e + 0.025, e * 1.1, 0.018, 0.05);
        m.on(Layer.MAIN);
    }

    /** Ein Baukörper mit Fenstern, flachem Dach und heller Dachkante. */
    private void mass(int wall, int paint, int trim, boolean lit, double x0, double y0, double z0, double x1, double y1, double z1, double storey) {
        m.facade(wall, paint, lit, x0, y0, z0, x1, y1, z1, cell * 0.8, storey * 2);
        m.top(FLAT_ROOF, WHITE, x0, z0, x1, z1, y1);
        m.on(Layer.DETAIL);
        double e = 0.012;
        double lo = y1 - 0.012;
        double hi = y1 + 0.02;
        m.box(PLAIN, PLAIN, trim, x0 - e, lo, z0 - e, x1 + e, hi, z0 + e);
        m.box(PLAIN, PLAIN, trim, x0 - e, lo, z1 - e, x1 + e, hi, z1 + e);
        m.box(PLAIN, PLAIN, trim, x0 - e, lo, z0 + e, x0 + e, hi, z1 - e);
        m.box(PLAIN, PLAIN, trim, x1 - e, lo, z0 + e, x1 + e, hi, z1 - e);
        m.on(Layer.MAIN);
    }

    private void stepped(Random random, int wall, int paint, int trim, boolean lit, double x, double y, int floors, double storey, double room, boolean crown) {
        int steps = floors > 9 ? 3 : floors > 7 ? 2 : 1;
        double shrink = 0.72 + random.nextDouble() * 0.12;
        int left = floors;
        for (int step = 0; step < steps; step++) {
            int part = step == steps - 1 ? left : Math.max(1, (int) Math.round(floors * (step == 0 ? 0.5 : 0.3)));
            left -= part;
            double top = y + part * storey;
            mass(wall, paint, trim, lit, -x, y, -x, x, top, x, storey);
            y = top;
            x *= shrink;
        }
        x /= shrink;
        double spire = Math.min(0.55, room - y - 0.16);
        if (crown && spire > 0.15) {
            // Spitze wie bei den alten Wolkenkratzern
            m.block(PLAIN, trim, 0, y, 0, x * 1.5, 0.05, x * 1.5);
            m.spire(random.nextBoolean() ? GOLD : BLUE_ROOF, WHITE, 0, 0, x * 0.72, y + 0.05, spire);
            m.block(GOLD, WHITE, 0, y + spire, 0, 0.018, 0.1, 0.018);
        } else {
            mast(random, 0, 0, y, floors > 8 ? room : 0);
            if (floors <= 8) {
                roofClutter(random, x, x, 0, y, 0);
            }
        }
    }

    /** Antenne mit rotem Licht, wenn unter dem Glas noch Platz ist. */
    private void mast(Random random, double x, double z, double y, double room) {
        double tall = Math.min(0.25 + random.nextDouble() * 0.2, room - y - 0.1);
        if (tall < 0.1) {
            return;
        }
        m.block(STEEL, WHITE, x, y, z, 0.12, 0.05, 0.12);
        m.block(STEEL, WHITE, x, y + 0.05, z, 0.018, tall, 0.018);
        m.on(Layer.GLOW).block(PLAIN, 0xFFFF5040, x, y + 0.05 + tall, z, 0.028, 0.028, 0.028);
        m.on(Layer.MAIN);
    }

    private void round(Random random, int wall, int paint, int trim, boolean lit, double r, double y, int floors, double storey, double room) {
        double top = y + floors * storey;
        cylinder(wall, paint, lit, r, y, top, storey * 2);
        cylinder(PLAIN, trim, false, r + 0.014, top - 0.02, top + 0.025, storey * 2);
        double y1 = top + 0.025;
        cylinder(wall, paint, lit, r * 0.6, y1, y1 + storey, storey * 2);
        cylinder(PLAIN, trim, false, r * 0.62, y1 + storey, y1 + storey + 0.02, storey * 2);
        m.solid(-r * 0.8, y, -r * 0.8, r * 0.8, top, r * 0.8);
        mast(random, 0, 0, y1 + storey + 0.02, room);
    }

    /** Achteckiger Turm mit Deckel. */
    private void cylinder(int tile, int color, boolean lit, double r, double y0, double y1, double storeys) {
        int n = 8;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * (i + 0.5) / n;
            double b = Math.PI * 2 * (i - 0.5) / n;
            double ax = Math.cos(a) * r, az = Math.sin(a) * r, bx = Math.cos(b) * r, bz = Math.sin(b) * r;
            double side = Math.hypot(ax - bx, az - bz);
            m.wall(tile, color, ax, az, bx, bz, y0, y1, side, storeys);
            if (lit) {
                double e = 1 + 0.004 / r;
                m.on(Layer.WINDOWS).wall(tile + 8, WHITE, ax * e, az * e, bx * e, bz * e, y0, y1, side, storeys);
                m.on(Layer.MAIN);
            }
            m.quad(FLAT_ROOF, tile == PLAIN ? color : WHITE, 0.2f, 0.2f, 0.8f, 0.8f, ax, y1, az, bx, y1, bz, 0, y1, 0, 0, y1, 0);
        }
    }

    /** Hochhaus mit schrägem Glasdach. */
    private void slanted(int wall, int paint, int trim, boolean lit, double x, double y, int floors, double storey, double room) {
        double top = y + (floors - 1) * storey;
        double peak = Math.min(top + x * 1.5, room - 0.04);
        m.facade(wall, paint, lit, -x, y, -x, x, top, x, cell * 0.8, storey * 2);
        m.quad(GREENHOUSE, 0xFFD0F0FF, 0, 0, 1, 1, -x, top, x, x, top, x, x, peak, -x, -x, peak, -x);
        int plain = switch (wall) {
            case GLASS_TOWER -> 0xFF4F86AD;
            case DARK_TOWER -> 0xFF4B4A55;
            case TEAL_TOWER -> 0xFF3F9AA0;
            case BRONZE_TOWER -> 0xFFA3733C;
            case ONYX_TOWER -> 0xFF262B3A;
            default -> 0xFFE9E2D2;
        };
        m.wall(PLAIN, plain, x, -x, -x, -x, top, peak, x * 2, storey * 2);
        m.quad(PLAIN, plain, 0, 0, 1, 1, x, top, x, x, top, -x, x, peak, -x, x, peak, -x);
        m.quad(PLAIN, plain, 0, 0, 1, 1, -x, top, -x, -x, top, x, -x, peak, -x, -x, peak, -x);
        m.on(Layer.DETAIL);
        m.block(PLAIN, trim, 0, peak - 0.01, -x, x * 2 + 0.024, 0.025, 0.024);
        m.block(PLAIN, trim, 0, top - 0.012, x, x * 2 + 0.024, 0.025, 0.024);
        m.on(Layer.WINDOWS).quad(PLAIN, 0xFFBFEFFF, 0, 0, 1, 1, -x * 0.9, top + 0.006, x * 0.93, x * 0.9, top + 0.006, x * 0.93,
                x * 0.9, top + 0.006 + (peak - top) * 0.12, x * 0.7, -x * 0.9, top + 0.006 + (peak - top) * 0.12, x * 0.7);
        m.on(Layer.MAIN);
    }

    private void roofClutter(Random random, double x, double z, double back, double y) {
        roofClutter(random, x, z, back, y, 0);
    }

    private void roofClutter(Random random, double x, double z, double back, double y, double middle) {
        m.on(Layer.DETAIL);
        m.block(STEEL, WHITE, middle + x * 0.5, y, back - z * 0.5, 0.07, 0.045, 0.06);
        m.block(STEEL, 0xFFCCD2D8, middle + x * 0.5, y, back - z * 0.05, 0.05, 0.035, 0.05);
        switch (random.nextInt(5)) {
            case 0 -> {
                // Wassertank auf Stelzen
                for (int i = 0; i < 4; i++) {
                    m.block(LOG, WHITE, middle - x * 0.35 + (i % 2 * 2 - 1) * 0.03, y, back + (i / 2 * 2 - 1) * 0.03, 0.012, 0.05, 0.012);
                }
                m.block(OAK, WHITE, middle - x * 0.35, y + 0.05, back, 0.09, 0.08, 0.09);
                m.spire(DARK_ROOF, WHITE, middle - x * 0.35, back, 0.055, y + 0.13, 0.035);
            }
            case 1 -> {
                // Dachgarten
                m.block(GRASS, WHITE, middle - x * 0.25, y, back + z * 0.1, x * 1.1, 0.012, z * 1.3);
                m.block(LOG, WHITE, middle - x * 0.45, y, back - z * 0.2, 0.014, 0.05, 0.014);
                m.block(LEAVES, WHITE, middle - x * 0.45, y + 0.05, back - z * 0.2, 0.08, 0.07, 0.08);
                m.block(LEAVES, 0xFFFFC8DC, middle - x * 0.1, y + 0.01, back + z * 0.45, 0.06, 0.04, 0.05);
                for (int i = 0; i < 4; i++) {
                    flower(middle - x * (0.6 - i * 0.2), back + z * (0.25 + i % 2 * 0.2), y + 0.012, random);
                }
            }
            case 2 -> {
                // Sonnenkollektoren
                for (int i = 0; i < 3; i++) {
                    double pz = back - z * 0.55 + i * z * 0.5;
                    double px = middle - x * 0.25;
                    double w = x * 0.5;
                    m.quad(BLUE_ROOF, 0xFF8090D8, 0, 0, 1, 1, px - w, y + 0.008, pz + 0.045, px + w, y + 0.008, pz + 0.045, px + w, y + 0.05, pz - 0.03, px - w, y + 0.05, pz - 0.03);
                    m.block(STEEL, WHITE, px, y, pz - 0.028, w * 2, 0.045, 0.006);
                }
            }
            case 3 -> {
                // Becken mit Liegen
                m.block(PLAIN, WHITE, middle - x * 0.2, y, back + z * 0.15, x * 1.1, 0.014, z * 0.8);
                m.block(WATER, WHITE, middle - x * 0.2, y + 0.002, back + z * 0.15, x * 0.95, 0.014, z * 0.62);
                m.block(PLAIN, 0xFFE8554D, middle - x * 0.4, y, back + z * 0.75, 0.05, 0.014, 0.022);
                m.block(PLAIN, 0xFFF2D13C, middle, y, back + z * 0.75, 0.05, 0.014, 0.022);
            }
            default -> {
                // Landeplatz
                m.block(PLAIN, 0xFF4A4E58, middle - x * 0.15, y, back + z * 0.1, x * 1.2, 0.014, z * 1.2);
                double s = Math.min(x, z);
                for (int i = -1; i <= 1; i += 2) {
                    m.block(PLAIN, WHITE, middle - x * 0.15 + i * s * 0.22, y + 0.001, back + z * 0.1, s * 0.09, 0.015, s * 0.6);
                }
                m.block(PLAIN, WHITE, middle - x * 0.15, y + 0.001, back + z * 0.1, s * 0.4, 0.015, s * 0.09);
            }
        }
        m.on(Layer.MAIN);
    }

    private void workshop(Random random, double h, double room) {
        double storey = 0.18;
        int floors = (int) Math.clamp(Math.floor((room - 0.2) / storey), 1, new int[] {1, 1, 2, 3, 4}[tier - 1]);
        double x = h * 0.88;
        double z = h * 0.66;
        double back = -h * 0.24;
        double top = WALK + floors * storey;
        int wall = tier == 1 ? WOOD : HALL;
        m.facade(wall, WHITE, true, -x, WALK, back - z, x, top, back + z, wall == HALL ? x : x * 2, storey * 2);
        // Sägezahndach mit Oberlichtern
        int teeth = 3;
        for (int i = 0; i < teeth; i++) {
            double a = -x + x * 2 * i / teeth;
            double b = -x + x * 2 * (i + 1) / teeth;
            double p = top + 0.1;
            m.quad(DARK_ROOF, WHITE, 0, 0, 1, 0.6f, a, top, back + z, b, p, back + z, b, p, back - z, a, top, back - z);
            m.quad(GREENHOUSE, WHITE, 0, 0, 1, 0.4f, b, top, back + z, b, top, back - z, b, p, back - z, b, p, back + z);
            m.quad(wall, WHITE, 0.3f, 0, 0.45f, 0.1f, a, top, back + z, b, top, back + z, b, p, back + z, a, top, back + z);
            m.quad(wall, WHITE, 0.3f, 0, 0.45f, 0.1f, b, top, back - z, a, top, back - z, a, top, back - z, b, p, back - z);
        }
        m.block(LOG, WHITE, 0, WALK, back + z, 0.15, 0.13, 0.014);
        m.block(YELLOW_AWNING, WHITE, 0, WALK + 0.135, back + z + 0.035, 0.22, 0.018, 0.09);
        m.on(Layer.DETAIL);
        // Hof mit Kisten, Balken und Amboss
        m.block(CRATE, WHITE, h * 0.7, WALK, h * 0.72, 0.09, 0.09, 0.09);
        m.block(CRATE, 0xFFEEDDCC, h * 0.45, WALK, h * 0.78, 0.07, 0.07, 0.07);
        m.block(CRATE, WHITE, h * 0.66, WALK + 0.09, h * 0.74, 0.06, 0.06, 0.06);
        for (int i = 0; i < 3; i++) {
            m.block(LOG, WHITE, -h * 0.62, WALK + (i == 2 ? 0.035 : 0), h * (i == 2 ? 0.73 : 0.66 + i * 0.16), 0.2, 0.035, 0.036);
        }
        m.block(METAL, 0xFFDDDDDD, 0.02 + random.nextDouble() * 0.05, WALK, h * 0.75, 0.06, 0.04, 0.035);
        m.on(Layer.MAIN);
    }

    private void smelter(Random random, double h, double room) {
        double x = h * 0.8;
        double z = h * 0.6;
        double back = -h * 0.22;
        double top = Math.min(room - 0.25, WALK + 0.2 + tier * 0.035);
        m.box(FURNACE, FLAT_ROOF, WHITE, -x, WALK, back - z, x, top, back + z);
        m.gable(DARK_ROOF, FURNACE, WHITE, WHITE, -x, back - z, x, back + z, top, 0.08, 0.02);
        m.halo(0, WALK + 0.006, back + z + 0.1, 0.32, 0xC0FF8A30);
        // Glühende Ofentore leuchten immer
        for (int side = -1; side <= 1; side += 2) {
            double cx = side * x * 0.45;
            m.on(Layer.GLOW).quad(FIRE, WHITE, 0, 0, 1, 1, cx - 0.055, WALK, back + z + 0.004, cx + 0.055, WALK, back + z + 0.004,
                    cx + 0.055, WALK + 0.11, back + z + 0.004, cx - 0.055, WALK + 0.11, back + z + 0.004);
        }
        m.on(Layer.MAIN);
        double tall = Math.min(room - 0.02, top + 0.2 + tier * 0.05);
        int stacks = tier >= 3 ? 2 : 1;
        for (int i = 0; i < stacks; i++) {
            double cx = stacks == 1 ? x * 0.5 : (i == 0 ? -1 : 1) * x * 0.55;
            double height = tall - i * 0.07;
            m.box(BRICK, FIRE, 0xFFD8C8C0, cx - 0.05, top - 0.02, back - z * 0.5 - 0.05, cx + 0.05, height, back - z * 0.5 + 0.05);
            m.block(PLAIN, 0xFFE8E0D8, cx, height - 0.05, back - z * 0.5, 0.115, 0.025, 0.115);
            m.chimneys.add(m.spot(cx, height, back - z * 0.5, 1));
        }
        m.on(Layer.DETAIL);
        m.block(SOIL, 0xFF555555, -h * 0.55, WALK, h * 0.72, 0.13, 0.05, 0.1);
        m.block(SOIL, 0xFF444444, -h * 0.55, WALK + 0.05, h * 0.72, 0.07, 0.03, 0.05);
        int[] metals = {0xFFFFC070, 0xFFE8EEF5, 0xFFFF9868};
        for (int i = 0; i < 3; i++) {
            m.block(STEEL, metals[random.nextInt(3)], h * 0.55, WALK + i * 0.025, h * 0.72, 0.12 - i * 0.03, 0.022, 0.08);
        }
        m.on(Layer.MAIN);
    }

    private void farm(Random random, double h, double room) {
        if (tier >= 4 && random.nextInt(3) == 0) {
            // Gewächshaus
            m.box(GREENHOUSE, GREENHOUSE, WHITE, -h * 0.85, WALK, -h * 0.8, h * 0.85, WALK + 0.14, h * 0.8);
            m.gable(GREENHOUSE, GREENHOUSE, WHITE, WHITE, -h * 0.85, -h * 0.8, h * 0.85, h * 0.8, WALK + 0.14, 0.12, 0);
            return;
        }
        double e = h * 0.95;
        double y = WALK + 0.01;
        field(random.nextBoolean() ? WHEAT : CARROT, -e, -0.02, -0.03, e, y, random);
        field(random.nextInt(3) == 0 ? CARROT : WHEAT, 0.03, -0.02, e, e, y, random);
        m.top(WATER, WHITE, -0.03, -0.02, 0.03, e, y - 0.004);
        // Scheune oder Windmühle an der Rückseite
        if (random.nextInt(3) == 0 && room > 0.55) {
            double hub = 0.36;
            m.walls(STONE, WHITE, -0.08, WALK, -h * 0.5 - 0.08, 0.08, 0.12, -h * 0.5 + 0.08, 0.5, 0.5);
            m.block(PLAIN, 0xFFF2E8D5, 0, 0.12, -h * 0.5, 0.13, 0.25, 0.13);
            m.spire(RED_ROOF, WHITE, 0, -h * 0.5, 0.085, 0.37, 0.1);
            m.mills.add(m.spot(0, hub, -h * 0.5 + 0.085, m.turn()));
        } else {
            double x = h * 0.5;
            m.walls(PLAIN, 0xFFB5402F, -x, WALK, -h * 0.9, x, 0.14, -h * 0.35, 0.5, 0.5);
            m.gable(DARK_ROOF, PLAIN, WHITE, 0xFFB5402F, -x, -h * 0.9, x, -h * 0.35, 0.14, 0.09, 0.025);
            m.on(Layer.DETAIL).block(PLAIN, 0xFFF4EDE0, 0, WALK, -h * 0.35, 0.09, 0.09, 0.012);
            m.block(GOLD, 0xFFF0D890, h * 0.72, WALK, -h * 0.5, 0.08, 0.06, 0.08);
            m.block(GOLD, 0xFFF0D890, -h * 0.74, WALK, -h * 0.62, 0.08, 0.06, 0.08);
        }
        m.on(Layer.MAIN);
    }

    private void field(int tile, double x0, double z0, double x1, double z1, double y, Random random) {
        m.box(SOIL, tile, WHITE, x0, WALK, z0, x1, y, z1);
        m.on(Layer.DETAIL);
        for (double x = x0 + 0.03; x < x1 - 0.01; x += 0.055) {
            for (double z = z0 + 0.03; z < z1 - 0.01; z += 0.055) {
                double height = tile == WHEAT ? 0.045 + random.nextDouble() * 0.02 : 0.02 + random.nextDouble() * 0.012;
                m.block(tile == WHEAT ? GOLD : LEAVES, tile == WHEAT ? 0xFFF0D070 : WHITE, x, y, z, 0.022, height, 0.022);
            }
        }
        m.on(Layer.MAIN);
    }

    private void park(Random random, double h, double room) {
        double pondX = (random.nextBoolean() ? 1 : -1) * h * 0.4;
        double pondZ = h * 0.35;
        m.box(COBBLE, COBBLE, WHITE, pondX - 0.1, WALK, pondZ - 0.09, pondX + 0.1, WALK + 0.012, pondZ + 0.09);
        m.top(WATER, WHITE, pondX - 0.08, pondZ - 0.07, pondX + 0.08, pondZ + 0.07, WALK + 0.014);
        double[][] spots = {{-pondX, h * 0.45}, {-h * 0.55, -h * 0.5}, {h * 0.5, -h * 0.55}, {0, -h * 0.1}};
        int trees = 3 + random.nextInt(2);
        for (int i = 0; i < trees; i++) {
            tree(spots[i][0] + (random.nextDouble() - 0.5) * 0.05, spots[i][1] + (random.nextDouble() - 0.5) * 0.05,
                    0.2 + random.nextDouble() * 0.12 + tier * 0.012, room, random);
        }
        m.on(Layer.DETAIL);
        m.block(COLUMN, WHITE, pondX, WALK, pondZ, 0.03, 0.06, 0.03);
        m.block(CYAN, 0xFFE0F4FF, pondX, WALK + 0.06, pondZ, 0.02, 0.03, 0.02);
        m.block(OAK, WHITE, 0, WALK + 0.025, h * 0.8, 0.12, 0.012, 0.035);
        m.block(OAK, WHITE, 0, WALK, h * 0.8 - 0.02, 0.12, 0.06, 0.01);
        m.on(Layer.MAIN);
    }

    private void tree(double x, double z, double height, double room, Random random) {
        double total = Math.min(height, room);
        int tint = LEAF_TINTS[random.nextInt(LEAF_TINTS.length)];
        double trunk = total * 0.4;
        m.block(LOG, WHITE, x, WALK, z, 0.032, trunk + 0.02, 0.032);
        if (random.nextInt(4) == 0) {
            // Tanne aus drei Stufen
            for (int i = 0; i < 3; i++) {
                m.block(LEAVES, 0xFFB8D8C0, x, WALK + trunk * 0.6 + i * total * 0.22, z, 0.17 - i * 0.05, total * 0.2, 0.17 - i * 0.05);
            }
            return;
        }
        m.block(LEAVES, tint, x, WALK + trunk, z, 0.17, total * 0.36, 0.17);
        m.block(LEAVES, tint, x, WALK + trunk + total * 0.36, z, 0.1, total * 0.2, 0.1);
        m.on(Layer.DETAIL).block(LEAVES, tint, x + 0.05, WALK + trunk + 0.02, z + 0.05, 0.12, total * 0.2, 0.12);
        m.on(Layer.MAIN);
    }

    private void market(Random random, double h, double room) {
        if (tier >= 3) {
            // Markthalle
            double x = h * 0.9;
            m.walls(COLUMN, WHITE, -x, WALK, -h * 0.9, x, 0.17, -h * 0.05, 0.5, 0.5);
            m.gable(RED_AWNING, COLUMN, WHITE, WHITE, -x, -h * 0.9, x, -h * 0.05, 0.17, 0.12, 0.03);
            m.on(Layer.GLOW).block(PLAIN, 0xFFFFE0A0, 0, WALK, -h * 0.05, 0.12, 0.11, 0.012);
            m.on(Layer.MAIN);
        } else {
            stall(-h * 0.5, -h * 0.5, RED_AWNING, random);
            stall(h * 0.5, -h * 0.5, YELLOW_AWNING, random);
        }
        stall(-h * 0.5, h * 0.5, YELLOW_AWNING, random);
        stall(h * 0.5, h * 0.5, RED_AWNING, random);
        m.halo(0, WALK + 0.006, h * 0.3, h * 1.3, 0xA0FFC870);
        m.on(Layer.DETAIL).block(CRATE, WHITE, 0, WALK, h * 0.1 + 0.04, 0.06, 0.06, 0.06);
        m.block(LOG, WHITE, 0, WALK, h * 0.6, 0.02, 0.28, 0.02);
        m.block(PLAIN, 0xFF3FB56B, 0.05, WALK + 0.2, h * 0.6, 0.09, 0.06, 0.008);
        m.on(Layer.MAIN);
    }

    private void stall(double x, double z, int awning, Random random) {
        double w = 0.085;
        for (int i = 0; i < 4; i++) {
            m.block(LOG, WHITE, x + (i % 2 * 2 - 1) * w * 0.9, WALK, z + (i / 2 * 2 - 1) * w * 0.8, 0.014, i < 2 ? 0.17 : 0.14, 0.014);
        }
        m.quad(awning, WHITE, 0, 0, 1, 1, x - w - 0.01, 0.145, z + w + 0.015, x + w + 0.01, 0.145, z + w + 0.015,
                x + w + 0.01, 0.19, z - w - 0.01, x - w - 0.01, 0.19, z - w - 0.01);
        m.quad(awning, 0xFFAAAAAA, 0, 0, 1, 1, x + w + 0.01, 0.143, z + w + 0.015, x - w - 0.01, 0.143, z + w + 0.015,
                x - w - 0.01, 0.188, z - w - 0.01, x + w + 0.01, 0.188, z - w - 0.01);
        m.block(OAK, WHITE, x, WALK, z + 0.02, w * 1.7, 0.06, 0.05);
        m.on(Layer.DETAIL);
        int[] goods = {0xFFE8554D, 0xFFF2A03C, 0xFF5BB84A, 0xFFF2D13C, 0xFF8E6BD8};
        for (int i = 0; i < 4; i++) {
            m.block(PLAIN, goods[random.nextInt(goods.length)], x - w * 0.6 + i * w * 0.4, WALK + 0.06, z + 0.02, 0.022, 0.022, 0.03);
        }
        m.on(Layer.MAIN);
    }

    private void power(double h, double room) {
        double top = 0.17;
        m.box(METAL, FLAT_ROOF, WHITE, -h * 0.85, WALK, -h * 0.85, h * 0.85, top, h * 0.3);
        m.on(Layer.GLOW).quad(CYAN, WHITE, 0, 0, 1, 0.2f, -h * 0.7, 0.09, h * 0.3 + 0.004, h * 0.7, 0.09, h * 0.3 + 0.004,
                h * 0.7, 0.125, h * 0.3 + 0.004, -h * 0.7, 0.125, h * 0.3 + 0.004);
        m.on(Layer.MAIN);
        double tall = Math.min(room - 0.1, 0.42 + tier * 0.03);
        for (int side = -1; side <= 1; side += 2) {
            double cx = side * h * 0.45;
            double cz = -h * 0.3;
            m.block(COIL, WHITE, cx, top, cz, 0.1, tall - top - 0.06, 0.1);
            m.block(STEEL, WHITE, cx, tall - 0.06, cz, 0.15, 0.03, 0.15);
            m.on(Layer.GLOW).block(CYAN, WHITE, cx, tall - 0.03, cz, 0.07, 0.07, 0.07);
            m.on(Layer.MAIN);
            m.sparks.add(m.spot(cx, tall + 0.01, cz, side));
        }
        m.on(Layer.DETAIL);
        for (int i = -1; i <= 1; i++) {
            m.block(STEEL, WHITE, i * h * 0.5, WALK, h * 0.65, 0.07, 0.06, 0.07);
            m.block(COIL, WHITE, i * h * 0.5, WALK + 0.06, h * 0.65, 0.03, 0.04, 0.03);
        }
        m.on(Layer.MAIN);
    }

    /** Das Rathaus wächst mit jeder Stufe und steht immer in der Mitte. */
    void townHall() {
        m.origin(0, 0, 0, 0);
        m.on(Layer.MAIN);
        double h = cell / 2 - 0.012;
        double top = CityGrid.headroom(tier, CityGrid.CENTER) - 0.12;
        double body = new double[] {0.3, 0.42, 0.62, 0.85, 1.3}[tier - 1];
        double tower = Math.min(top, new double[] {0.8, 1.25, 1.95, 2.8, 4.6}[tier - 1]);
        m.box(PAVE, PAVE, WHITE, -h, 0, -h, h, 0.02, h);
        m.box(COLUMN, PAVE, WHITE, -h * 0.94, 0.02, -h * 0.94, h * 0.94, 0.05, h * 0.94);
        double x = h * 0.8;
        m.facade(SANDSTONE, WHITE, true, -x, 0.05, -x, x, body, x, x * 2, 0.36);
        m.box(PLAIN, FLAT_ROOF, 0xFFF4EBD2, -x - 0.02, body, -x - 0.02, x + 0.02, body + 0.03, x + 0.02);
        double y = body + 0.03;
        double w = x * 0.62;
        double belfry = tower - w * 1.5 - 0.16;
        m.facade(SANDSTONE, WHITE, true, -w, y, -w, w, belfry, w, w * 2, 0.36);
        m.box(GOLD, GOLD, WHITE, -w - 0.015, belfry, -w - 0.015, w + 0.015, belfry + 0.02, w + 0.015);
        // Uhr auf allen vier Seiten
        double c = Math.min(w * 0.8, 0.13);
        double cy = belfry - c - 0.03;
        double e = w + 0.008;
        m.on(Layer.GLOW);
        m.quad(CLOCK, WHITE, 0, 0, 1, 1, -c, cy - c, e, c, cy - c, e, c, cy + c, e, -c, cy + c, e);
        m.quad(CLOCK, WHITE, 0, 0, 1, 1, e, cy - c, c, e, cy - c, -c, e, cy + c, -c, e, cy + c, c);
        m.quad(CLOCK, WHITE, 0, 0, 1, 1, c, cy - c, -e, -c, cy - c, -e, -c, cy + c, -e, c, cy + c, -e);
        m.quad(CLOCK, WHITE, 0, 0, 1, 1, -e, cy - c, -c, -e, cy - c, c, -e, cy + c, c, -e, cy + c, -c);
        m.on(Layer.MAIN);
        m.spire(BLUE_ROOF, WHITE, 0, 0, w + 0.03, belfry + 0.02, w * 1.5);
        double peak = belfry + 0.02 + w * 1.5;
        m.block(GOLD, WHITE, 0, peak - 0.02, 0, 0.02, 0.12, 0.02);
        m.block(PLAIN, 0xFFD8403A, 0.045, peak + 0.045, 0, 0.08, 0.05, 0.008);
        m.on(Layer.DETAIL);
        for (int i = -2; i <= 2; i++) {
            m.block(COLUMN, WHITE, i * x * 0.42, 0.05, x + 0.02, 0.022, 0.15, 0.022);
        }
        m.block(COLUMN, WHITE, 0, 0.2, x + 0.02, x * 1.9, 0.02, 0.045);
        m.on(Layer.MAIN);
    }

    /** Laternen an den Kreuzungen. */
    void lamps() {
        m.origin(0, 0, 0, 0);
        double r = CityGrid.radius(tier) - 0.3;
        double d = cell / 2 + CityGrid.ROAD / 2;
        int most = CityGrid.HALF;
        for (int i = -most; i <= most; i += 2) {
            for (int j = -most; j <= most; j += 2) {
                double x = CityGrid.center(tier, i) + (i < 0 ? -d : d);
                double z = CityGrid.center(tier, j) + (j < 0 ? -d : d);
                if (Math.hypot(x, z) > r) {
                    continue;
                }
                double lx = x + (x < 0 ? 1 : -1) * CityGrid.ROAD * 0.5;
                double lz = z + (z < 0 ? 1 : -1) * CityGrid.ROAD * 0.5;
                m.on(Layer.DETAIL).block(METAL, WHITE, lx, 0, lz, 0.012, 0.15, 0.012);
                m.block(PLAIN, 0xFFE8D8A8, lx, 0.15, lz, 0.03, 0.03, 0.03);
                m.halo(lx, 0.018, lz, 0.34, 0xB0FFC870);
                m.on(Layer.WINDOWS).block(PLAIN, 0xFFFFE9A8, lx, 0.149, lz, 0.034, 0.034, 0.034);
            }
        }
        m.on(Layer.MAIN);
    }
}
