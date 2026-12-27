package io.github.stanis360.weltenbaum.logic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * Bauplan des Baums für eine Größe. Alle Koordinaten sind relativ zum Wurzelherz. Kennt kein Minecraft, damit sich der
 * Plan ohne Spiel testen lässt.
 *
 * <p>Ab Größe 4 ist der Stamm hohl. Innen führt eine Wendeltreppe nach oben, und jeder Ast setzt genau dort an, wo die
 * Treppe vorbeikommt.
 */
public final class TreeShape {
    public enum Role { WOOD, GLOW, PLANK, STEP_LOW, STEP_HIGH, LANTERN, LEAF, DRAPE, DRAPE_TIP, CORD, FRUIT, CROWN_BUD, INNER }

    /** {@code order} zwischen 0 und etwa 1,5 sagt, wann der Block an der Reihe ist. */
    public record Cell(int x, int y, int z, Role role, int site, float order) {
        public int key() {
            return TreeShape.key(x, y, z);
        }
    }

    public record Center(double x, double y, double z, double radius, double height) {}

    private record Spec(int top, double trunk, double base, boolean hollow, double crown, double crownHeight,
                        double side, double sideHeight, double firstBranch, double pitch, double reach, double limb,
                        int cord, int drape, int roots) {}

    /** Zählt hoch, sobald derselbe Baum anders aussieht. Schon gewachsene Bäume bauen sich dann um. */
    public static final int VERSION = 1;

    private static final Spec[] SPECS = {
            new Spec(6, 0.4, 0.4, false, 2.7, 2.1, 1.7, 1.4, 3, 1, 2.6, 0, 0, 0, 3),
            new Spec(12, 0.5, 1.3, false, 4.6, 3.3, 3.2, 2.3, 6, 2.2, 4.6, 0, 1, 1, 3),
            new Spec(23, 1.5, 2.7, false, 7.2, 4.9, 5.2, 3.5, 10, 3, 7.4, 0.6, 1, 2, 5),
            new Spec(37, 4.1, 5.6, true, 10, 6.4, 7, 4.6, 15, 3, 11, 1, 1, 3, 6),
            new Spec(54, 4.6, 7.2, true, 13, 8, 8.6, 5.5, 20, 3.4, 14.5, 1.4, 2, 4, 7),
            new Spec(76, 5.4, 9.2, true, 16, 9.6, 10.6, 6.6, 26, 3.8, 19, 1.8, 2, 5, 8),
    };
    /** Maße bis Mod-Version 0.2.0. Nur mit ihnen lässt sich ein alter Baum sauber umbauen. */
    private static final Spec[] SPECS_0 = {
            new Spec(6, 0.4, 0.4, false, 2.7, 2.1, 1.7, 1.4, 3, 1, 2.6, 0, 0, 0, 0),
            SPECS[1],
            SPECS[2],
            new Spec(37, 3.4, 5, true, 10, 6.4, 7, 4.6, 15, 3, 11, 1, 1, 3, 6),
            new Spec(54, 4, 6.6, true, 13, 8, 8.6, 5.5, 20, 3.4, 14.5, 1.4, 2, 4, 7),
            new Spec(76, 4.8, 8.6, true, 16, 9.6, 10.6, 6.6, 26, 3.8, 19, 1.8, 2, 5, 8),
    };
    private static final double TURN = Math.toRadians(150);
    private static final double STAIR_START = Math.toRadians(130);
    private static final double ENTRANCE = Math.toRadians(90);

    public final int stage;
    public final long seed;
    /** Alle Zellen in der Reihenfolge, in der sie wachsen. */
    public final List<Cell> cells;
    /** Fruchtplätze je Ast. */
    public final List<List<Cell>> fruits;
    public final List<Center> centers;
    @Nullable
    public final Cell crownBud;
    private final Map<Integer, Cell> byKey;

    private TreeShape(int stage, long seed, Map<Integer, Cell> byKey, List<List<Cell>> fruits, List<Center> centers) {
        this.stage = stage;
        this.seed = seed;
        this.byKey = byKey;
        this.fruits = fruits;
        this.centers = centers;
        List<Cell> sorted = new ArrayList<>(byKey.values());
        sorted.sort(Comparator.comparingDouble(Cell::order).thenComparingInt(Cell::key));
        cells = Collections.unmodifiableList(sorted);
        crownBud = sorted.stream().filter(c -> c.role == Role.CROWN_BUD).findFirst().orElse(null);
    }

    public static int key(int x, int y, int z) {
        return (y + 512) << 20 | (x + 512) << 10 | (z + 512);
    }

    @Nullable
    public Cell at(int x, int y, int z) {
        return Math.abs(x) > 500 || Math.abs(y) > 500 || Math.abs(z) > 500 ? null : byKey.get(key(x, y, z));
    }

    /** Ungefähre Höhe bis über den Wipfel. */
    public static int height(int stage) {
        return (int) (SPECS[stage - 1].top + SPECS[stage - 1].crownHeight + 4);
    }

    /** Ungefährer Abstand der äußersten Blätter vom Stamm. */
    public static double spread(int stage) {
        Spec spec = SPECS[stage - 1];
        return spec.trunk + spec.reach + spec.side + 3;
    }

    public static TreeShape build(int stage, long seed) {
        return build(stage, seed, VERSION);
    }

    public static TreeShape build(int stage, long seed, int version) {
        return new Builder(stage, seed, version).build();
    }

    private static final class Builder {
        final int stage;
        final long seed;
        final int version;
        final Spec spec;
        final Random random;
        final Map<Integer, Cell> cells = new HashMap<>();
        /** Hier darf nichts wachsen: Hohlraum, Eingang, Ausgänge auf die Äste. */
        final Set<Integer> open = new HashSet<>();
        final List<Center> centers = new ArrayList<>();
        final List<List<Cell>> fruits = new ArrayList<>();
        final double phase;
        /** Obere Kante des Stamms. Bei hohlen Bäumen ist dort die Aussichtsplattform. */
        final int trunkTop;

        Builder(int stage, long seed, int version) {
            this.stage = stage;
            this.seed = seed;
            this.version = version;
            spec = (version == 0 ? SPECS_0 : SPECS)[stage - 1];
            random = new Random(seed * 31 + stage);
            phase = random.nextDouble() * Math.PI * 2;
            trunkTop = spec.hollow ? (int) Math.round(spec.top + spec.crownHeight * 0.8) : spec.top;
        }

        TreeShape build() {
            open.add(key(0, 0, 0));
            if (spec.hollow) {
                hollowTrunk();
            }
            trunk();
            int sites = TreeMath.sites(stage);
            centers.add(new Center(0, spec.top, 0, spec.crown, spec.crownHeight));
            for (int site = 1; site < sites; site++) {
                branch(site, sites);
            }
            roots();
            if (spec.hollow) {
                stairs();
                summit();
            }
            for (int site = 0; site < sites; site++) {
                crown(site);
            }
            for (int site = 0; site < sites; site++) {
                drapes(site);
            }
            for (int site = 0; site < sites; site++) {
                fruits(site);
            }
            return new TreeShape(stage, seed, cells, fruits, List.copyOf(centers));
        }

        float at(double y) {
            return (float) (0.75 * Math.max(0, y) / trunkTop);
        }

        void put(int x, int y, int z, Role role, int site, double order) {
            int key = key(x, y, z);
            if (!open.contains(key)) {
                cells.putIfAbsent(key, new Cell(x, y, z, role, site, (float) order));
            }
        }

        void replace(int x, int y, int z, Role role, double order) {
            int key = key(x, y, z);
            open.remove(key);
            cells.put(key, new Cell(x, y, z, role, -1, (float) order));
        }

        // ------------------------------------------------------------ Stamm

        double trunkRadius(double y, double angle) {
            double flare = Math.exp(-Math.max(0, y) / (1.2 + spec.base * 0.9));
            double radius = spec.trunk + (spec.base - spec.trunk) * flare;
            // Rippen laufen leicht verdreht am Stamm hoch und werden unten zu Wurzelansätzen.
            double ribs = Math.cos(angle * 5 + phase + y * 0.09) * (0.07 + 0.2 * flare);
            double lean = Math.sin(angle * 2 - y * 0.13 + phase) * 0.05;
            return radius * (1 + (spec.trunk > 1 ? ribs + lean : 0));
        }

        double innerRadius(double y) {
            return Math.max(2.3, spec.trunk - (version == 0 ? 1.4 : 1.9));
        }

        void hollowTrunk() {
            int r = (int) Math.ceil(spec.trunk);
            for (int y = 0; y <= trunkTop; y++) {
                for (int x = -r; x <= r; x++) {
                    for (int z = -r; z <= r; z++) {
                        if (Math.hypot(x, z) <= innerRadius(y) + 0.2) {
                            open.add(key(x, y, z));
                        }
                    }
                }
            }
            carve(ENTRANCE, 0, spec.base * 1.5, stage >= 6 ? 1.5 : 1.1, stage >= 5 ? 4 : 3);
        }

        /** Schneidet einen Durchgang vom Hohlraum nach außen. */
        void carve(double angle, int floor, double length, double halfWidth, int height) {
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            int r = (int) Math.ceil(length) + 1;
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    double along = x * cos + z * sin;
                    double across = Math.abs(z * cos - x * sin);
                    if (along > 0 && along <= length && across <= halfWidth) {
                        // Oben rund, damit es wie ein Astloch aussieht.
                        int top = across > halfWidth - 0.6 ? height - 1 : height;
                        for (int y = 0; y < top; y++) {
                            open.add(key(x, floor + y, z));
                            cells.remove(key(x, floor + y, z));
                        }
                    }
                }
            }
        }

        void trunk() {
            int r = (int) Math.ceil(spec.base * 1.4) + 1;
            for (int y = spec.hollow || stage == 3 ? 0 : 1; y <= trunkTop; y++) {
                for (int x = -r; x <= r; x++) {
                    for (int z = -r; z <= r; z++) {
                        double angle = Math.atan2(z, x);
                        double distance = Math.hypot(x, z);
                        double radius = trunkRadius(y, angle);
                        if (distance > radius + 0.25) {
                            continue;
                        }
                        // In Größe 3 bleibt vorne eine Nische frei, in der das Herz leuchtet.
                        if (stage == 3 && y <= 1 && z > 0 && Math.abs(x) <= 0) {
                            open.add(key(x, y, z));
                            continue;
                        }
                        // Volles Holz muss nur so dick sein, dass man nicht hindurchsieht.
                        if (spec.hollow && distance < innerRadius(y) + 0.2) {
                            continue;
                        }
                        Role role = vein(angle, y, distance, radius) || stairLight(angle, y, distance) ? Role.GLOW
                                : lining(x, y, z, distance) ? Role.INNER : Role.WOOD;
                        put(x, y, z, role, -1, at(y) + distance * 0.002);
                    }
                }
            }
        }

        /** Innenseite der Wand, aber nur wo außen noch Rinde davor sitzt. */
        boolean lining(int x, int y, int z, double distance) {
            return version > 0 && spec.hollow && distance < innerRadius(y) + 1.3
                    && inTrunk(x + Integer.signum(x), y + 1, z) && inTrunk(x, y + 1, z + Integer.signum(z));
        }

        boolean inTrunk(int x, int y, int z) {
            return Math.hypot(x, z) <= trunkRadius(y, Math.atan2(z, x)) + 0.25;
        }

        /** Alle paar Stufen leuchtet innen ein Holzblock in der Wand neben der Treppe. */
        boolean stairLight(double angle, int y, double distance) {
            return spec.hollow && y % 5 == 3 && distance < innerRadius(y) + 1.1
                    && Math.abs(Math.IEEEremainder(angle - stairAngle(y - 1.5), Math.PI * 2)) < 0.16;
        }

        /** Leuchtende Adern winden sich als dünne, unterbrochene Linien um den Stamm. */
        boolean vein(double angle, double y, double distance, double radius) {
            if (stage < 3 || distance < radius - 0.9) {
                return false;
            }
            double turn = angle * 2 + y * 0.24 + phase;
            double line = Math.abs(Math.sin(turn / 2));
            return line < 0.7 / radius && Math.sin(y * 0.5 + phase * 3) > -0.6;
        }

        void roots() {
            for (int i = 0; i < spec.roots; i++) {
                double angle = phase + i * Math.PI * 2 / spec.roots + random.nextDouble() * 0.5;
                if (Math.abs(Math.IEEEremainder(angle - ENTRANCE, Math.PI * 2)) < 0.5) {
                    angle += 0.6;
                }
                if (stage == 1) {
                    // Beim jungen Baum liegen die Wurzeln gerade am Stamm, sonst hängen sie nur an einer Kante.
                    angle = ENTRANCE + (i + 1) * Math.PI / 2;
                }
                double from = stage == 1 ? 1 : spec.base * 0.8;
                double x = Math.cos(angle) * from;
                double z = Math.sin(angle) * from;
                // Der Wurzelanlauf fällt schnell auf den Boden ab.
                double y = stage >= 3 ? 1.4 + stage * 0.3 : stage - 1;
                double slope = stage >= 3 ? 0.42 : 0.5;
                double length = stage == 1 ? 0.7 + random.nextDouble() * 0.6 : spec.base * 0.7 + 1.5 + random.nextDouble() * 2.5;
                double down = 0.02;
                double bend = stage == 1 ? 0 : (random.nextDouble() - 0.5) * 0.12;
                int depth = stage == 1 ? 1 : 10 + stage * 5;
                for (double s = 0; y > -depth && s < (stage == 1 ? length : length + depth * 1.6); s += 0.6) {
                    double thick = Math.max(0.35, (stage >= 5 ? 1.5 : stage >= 3 ? 1 : 0.5) * (1 - s / (length + depth * 1.6)));
                    // Erst flach über den Boden, dann nach unten in die Leere.
                    blob(x, y, z, thick, Role.WOOD, 0.02 + s * 0.004);
                    if (s > length) {
                        down = Math.min(0.985, down + 0.16);
                    }
                    angle += bend;
                    double flat = Math.sqrt(Math.max(0.04, 1 - down * down));
                    x += Math.cos(angle) * 0.6 * flat;
                    z += Math.sin(angle) * 0.6 * flat;
                    y = s > length ? y - 0.6 * down : Math.max(0, y - 0.6 * slope);
                }
            }
        }

        void blob(double x, double y, double z, double radius, Role role, double order) {
            int r = (int) Math.ceil(radius);
            int cx = (int) Math.round(x);
            int cy = (int) Math.round(y);
            int cz = (int) Math.round(z);
            for (int dx = -r; dx <= r; dx++) {
                for (int dy = -r; dy <= r; dy++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0
                                || Math.sqrt(sq(cx + dx - x) + sq(cy + dy - y) + sq(cz + dz - z)) <= radius) {
                            put(cx + dx, cy + dy, cz + dz, role, -1, order);
                        }
                    }
                }
            }
        }

        // ------------------------------------------------------------ Äste

        double stairAngle(double y) {
            return STAIR_START + y / spec.pitch * TURN;
        }

        void branch(int site, int sites) {
            double y0 = spec.firstBranch + (site - 1) * spec.pitch;
            double angle = stairAngle(y0);
            double share = sites <= 2 ? 0 : (site - 1) / (double) (sites - 2);
            double reach = spec.reach * (1.08 - 0.3 * share);
            double size = spec.side * (1.08 - 0.2 * share);
            double rise = stage == 1 ? 1 : 1.5 + reach * 0.22;
            double wall = spec.trunk;
            double length = wall + reach;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            Center center = new Center(cos * length, y0 + rise + spec.sideHeight * 0.35, sin * length, size, spec.sideHeight * (1.05 - 0.12 * share));
            centers.add(center);

            if (spec.hollow) {
                carve(angle, (int) Math.round(y0) + 1, wall + 2.2, 1.0, 3);
            }
            double start = spec.hollow ? innerRadius(y0) + 0.6 : 0;
            for (double s = start; s <= length; s += 0.4) {
                double t = Math.max(0, (s - wall) / reach);
                double y = y0 + rise * t * t;
                double thick = spec.limb == 0 ? 0.3 : spec.limb * (1 - 0.55 * t) + 0.2;
                double order = at(y0) + 0.12 * t;
                // Die Oberkante bleibt auf Laufhöhe, der Ast wird nur nach unten dicker.
                blob(cos * s, y - thick * 0.6, sin * s, thick, Role.WOOD, order);
            }
            twigs(center, angle, at(y0) + 0.12);
            if (spec.hollow) {
                balcony(angle, (int) Math.round(y0), wall, at(y0) + 0.1);
            }
        }

        /** In der Krone verzweigt sich der Ast, sonst schwebt das Laub von unten gesehen frei in der Luft. */
        void twigs(Center c, double angle, double order) {
            int count = stage < 3 ? 0 : 5;
            for (int i = 0; i < count; i++) {
                double a = angle + (i - 2) * 0.75;
                for (double s = 0; s < c.radius * 0.55; s += 0.5) {
                    put((int) Math.round(c.x + Math.cos(a) * s), (int) Math.round(c.y - c.height * 0.25 + s * 0.25),
                            (int) Math.round(c.z + Math.sin(a) * s), Role.WOOD, -1, order + s * 0.004);
                }
            }
        }

        /** Kleine Holzplattform, wo die Treppe auf den Ast hinausführt. */
        void balcony(double angle, int floor, double wall, double order) {
            double cx = Math.cos(angle) * (wall + 1.4);
            double cz = Math.sin(angle) * (wall + 1.4);
            double radius = stage >= 5 ? 2.7 : 2.2;
            int r = (int) Math.ceil(radius + wall + 2);
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    double inside = Math.hypot(x, z);
                    if (Math.hypot(x - cx, z - cz) <= radius && inside > innerRadius(floor) + 0.2) {
                        replace(x, floor, z, Role.PLANK, order);
                        for (int y = 1; y <= 3; y++) {
                            if (inside > wall + 0.6) {
                                open.add(key(x, floor + y, z));
                                cells.remove(key(x, floor + y, z));
                            }
                        }
                    }
                }
            }
            // Laterne unter der Plattform, beleuchtet den Weg darunter.
            int lx = (int) Math.round(cx * 1.12);
            int lz = (int) Math.round(cz * 1.12);
            put(lx, floor - 1, lz, Role.LANTERN, -1, order + 0.02);
        }

        void stairs() {
            double mid = (innerRadius(0) + 1) / 2 + 0.35;
            for (double y = 0; y < trunkTop; y += 0.5) {
                double from = stairAngle(y);
                double to = stairAngle(y + 0.5);
                int block = (int) Math.floor(y);
                Role role = y - block < 0.25 ? Role.STEP_LOW : Role.STEP_HIGH;
                for (double a = from; a < to + 0.02; a += 0.06) {
                    for (double r = mid - 0.7; r <= innerRadius(y) + 0.3; r += 0.35) {
                        int x = (int) Math.round(Math.cos(a) * r);
                        int z = (int) Math.round(Math.sin(a) * r);
                        int key = key(x, block, z);
                        if ((x != 0 || z != 0) && !cells.containsKey(key) && Math.hypot(x, z) <= innerRadius(y) + 0.2) {
                            replace(x, block, z, role, at(y) + 0.02);
                        }
                    }
                }
            }
        }

        /** Aussichtsplattform über dem Wipfel. In ihrer Mitte wächst die Kronenfrucht. */
        void summit() {
            double radius = spec.trunk + (stage >= 6 ? 2.4 : 1.6);
            int r = (int) Math.ceil(radius);
            double last = stairAngle(trunkTop);
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    double d = Math.hypot(x, z);
                    if (d > radius) {
                        continue;
                    }
                    double behind = Math.IEEEremainder(Math.atan2(z, x) - last, Math.PI * 2);
                    boolean hatch = d > 0.8 && d <= innerRadius(trunkTop) + 0.2 && behind < 0.2 && behind > -2.4;
                    for (int y = 1; y <= 9; y++) {
                        open.add(key(x, trunkTop + y, z));
                    }
                    if (hatch) {
                        continue;
                    }
                    replace(x, trunkTop, z, d <= 0.8 ? Role.GLOW : Role.PLANK, 0.8 + d * 0.005);
                    if (d > radius - 0.9 && Math.floorMod(x * 3 + z * 5, 7) == 0) {
                        replace(x, trunkTop + 1, z, Role.LANTERN, 0.85);
                    }
                }
            }
            if (stage >= TreeMath.CROWN_FRUIT_STAGE) {
                replace(0, trunkTop + 1, 0, Role.CROWN_BUD, 1.6);
            }
        }

        // ------------------------------------------------------------ Laub

        void crown(int site) {
            Center c = centers.get(site);
            // Eine Krone besteht aus einem großen und mehreren kleinen Büscheln, das gibt eine unregelmäßige Form.
            List<double[]> puffs = new ArrayList<>();
            boolean top = site == 0;
            puffs.add(new double[] {c.x, c.y, c.z, c.radius * 0.8, c.height * 0.85});
            int count = stage == 1 ? 3 : 5 + stage / 2;
            double turn = random.nextDouble() * Math.PI * 2;
            for (int i = 0; i < count; i++) {
                double a = turn + i * Math.PI * 2 / count + (random.nextDouble() - 0.5) * 0.4;
                double d = c.radius * (0.42 + random.nextDouble() * 0.2);
                double size = c.radius * (0.42 + random.nextDouble() * 0.16);
                puffs.add(new double[] {c.x + Math.cos(a) * d, c.y + c.height * (random.nextDouble() * 0.7 - 0.4),
                        c.z + Math.sin(a) * d, size, size * (top ? 0.8 : 0.72)});
            }
            if (stage >= 2) {
                puffs.add(new double[] {c.x + (random.nextDouble() - 0.5) * c.radius * 0.4, c.y + c.height * 0.55,
                        c.z + (random.nextDouble() - 0.5) * c.radius * 0.4, c.radius * 0.5, c.height * 0.55});
            }
            int r = (int) Math.ceil(c.radius * 1.4) + 1;
            int h = (int) Math.ceil(c.height * 1.6) + 1;
            int cx = (int) Math.round(c.x);
            int cy = (int) Math.round(c.y);
            int cz = (int) Math.round(c.z);
            double start = site == 0 ? 0.8 : at(c.y) + 0.14;
            for (int x = cx - r; x <= cx + r; x++) {
                for (int y = cy - h; y <= cy + h; y++) {
                    for (int z = cz - r; z <= cz + r; z++) {
                        double depth = depth(puffs, x, y, z);
                        double rough = (hash(x, y, z) - 0.6) * 0.26;
                        // Innen hohl: Das sieht niemand, und der Baum braucht nur halb so viele Blöcke.
                        double shell = stage < 3 ? 1 : 2.4 / c.radius;
                        if (depth > rough && depth < shell + 0.05) {
                            double far = Math.sqrt(sq(x - c.x) + sq(y - c.y) + sq(z - c.z)) / c.radius;
                            put(x, y, z, Role.LEAF, site, start + far * 0.25);
                        }
                    }
                }
            }
        }

        /** 0 am Rand, 1 in der Mitte des nächsten Büschels, negativ außerhalb. */
        static double depth(List<double[]> puffs, double x, double y, double z) {
            double best = -9;
            for (double[] p : puffs) {
                double dy = y - p[1];
                // Die Unterseite ist flacher als die Oberseite.
                double height = dy < 0 ? p[4] * 0.75 : p[4];
                best = Math.max(best, 1 - Math.sqrt(sq((x - p[0]) / p[3]) + sq(dy / height) + sq((z - p[2]) / p[3])));
            }
            return best;
        }

        /** Unterster Laubblock dieser Krone in der Säule oder {@code Integer.MIN_VALUE}. */
        int underside(int site, int x, int z) {
            Center c = centers.get(site);
            for (int y = (int) (c.y - c.height * 1.6) - 1; y <= c.y + 1; y++) {
                Cell cell = cells.get(key(x, y, z));
                if (cell != null) {
                    return cell.role == Role.LEAF && cell.site == site ? y : Integer.MIN_VALUE;
                }
            }
            return Integer.MIN_VALUE;
        }

        boolean free(int x, int y, int z) {
            int key = key(x, y, z);
            return !cells.containsKey(key) && !open.contains(key);
        }

        void drapes(int site) {
            if (spec.drape == 0) {
                return;
            }
            Center c = centers.get(site);
            int r = (int) Math.ceil(c.radius * 1.3);
            int cx = (int) Math.round(c.x);
            int cz = (int) Math.round(c.z);
            for (int x = cx - r; x <= cx + r; x++) {
                for (int z = cz - r; z <= cz + r; z++) {
                    double edge = Math.hypot(x - c.x, z - c.z) / c.radius;
                    double chance = edge > 0.75 ? 0.4 : 0.08;
                    if (hash(x, site, z) > chance) {
                        continue;
                    }
                    int bottom = underside(site, x, z);
                    if (bottom == Integer.MIN_VALUE) {
                        continue;
                    }
                    int length = 1 + (int) (hash(z, site + 7, x) * spec.drape);
                    for (int i = 1; i <= length && free(x, bottom - i, z); i++) {
                        boolean tip = i == length || !free(x, bottom - i - 1, z);
                        put(x, bottom - i, z, tip ? Role.DRAPE_TIP : Role.DRAPE, site, 1.2 + i * 0.03);
                    }
                }
            }
        }

        void fruits(int site) {
            Center c = centers.get(site);
            int wanted = TreeMath.fruitsPerCrown(stage);
            List<Cell> found = new ArrayList<>();
            List<int[]> columns = new ArrayList<>();
            int r = (int) Math.ceil(c.radius * 1.2);
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    columns.add(new int[] {(int) Math.round(c.x) + x, (int) Math.round(c.z) + z});
                }
            }
            Collections.shuffle(columns, random);
            // Erst weit auseinander, bei Platzmangel enger, zur Not hängt die Frucht statt einer Ranke.
            for (double spacing : new double[] {c.radius * 0.7, c.radius * 0.45, 1.5, 1}) {
                for (boolean overDrapes : new boolean[] {false, true}) {
                    for (int[] column : columns) {
                        if (found.size() == wanted) {
                            fruits.add(List.copyOf(found));
                            return;
                        }
                        tryFruit(site, column[0], column[1], spacing, overDrapes, found);
                    }
                }
            }
            fruits.add(List.copyOf(found));
        }

        void tryFruit(int site, int x, int z, double spacing, boolean overDrapes, List<Cell> found) {
            Center c = centers.get(site);
            double centerDistance = Math.hypot(x - c.x, z - c.z);
            if (centerDistance > c.radius * 0.95 || site == 0 && centerDistance < spec.trunk + 1.2
                    || found.stream().anyMatch(f -> Math.hypot(f.x - x, f.z - z) < spacing)) {
                return;
            }
            if (overDrapes) {
                for (int y = (int) (c.y - c.height * 2) - 8; y < c.y; y++) {
                    Cell cell = cells.get(key(x, y, z));
                    if (cell != null && (cell.role == Role.DRAPE || cell.role == Role.DRAPE_TIP) && cell.site == site) {
                        cells.remove(key(x, y, z));
                    }
                }
            }
            int bottom = underside(site, x, z);
            if (bottom == Integer.MIN_VALUE) {
                return;
            }
            int cord = spec.cord == 0 ? 0 : (int) (hash(x, 99, z) * (spec.cord + 1));
            // Zwei Blöcke Luft darunter, damit die Frucht frei hängt.
            for (int i = 1; i <= cord + 2; i++) {
                if (!free(x, bottom - i, z)) {
                    return;
                }
            }
            for (int i = 1; i <= cord; i++) {
                put(x, bottom - i, z, Role.CORD, site, 1.3);
            }
            Cell fruit = new Cell(x, bottom - cord - 1, z, Role.FRUIT, site, 1.35f);
            cells.put(fruit.key(), fruit);
            found.add(fruit);
        }

        double hash(int x, int y, int z) {
            long h = seed ^ x * 341873128712L ^ y * 132897987541L ^ z * 42317861L;
            h = (h ^ h >>> 31) * 0x7FB5D329728EA185L;
            h = (h ^ h >>> 27) * 0x81DADEF4BC2DD44DL;
            return ((h ^ h >>> 33) & 0xFFFFFF) / (double) 0x1000000;
        }

        static double sq(double v) {
            return v * v;
        }
    }

    @Override
    public String toString() {
        int[] counts = new int[Role.values().length];
        cells.forEach(c -> counts[c.role.ordinal()]++);
        return "Größe " + stage + ": " + cells.size() + " Blöcke " + Arrays.toString(counts);
    }
}
