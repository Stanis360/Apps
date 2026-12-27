package io.github.stanis360.luftschloss.build;

import io.github.stanis360.luftschloss.plan.BuildKind;
import io.github.stanis360.luftschloss.plan.Option;
import io.github.stanis360.luftschloss.plan.Plan;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

/**
 * Reinraum-Fabriken. Außen vorstehende Rahmen, Glas und Lichtstreifen, innen markierte Stellplätze und dahinter ein Kabelkanal:
 * eine Rinne unter Gittern, die alle Plätze verbindet und unter der Haustür nach draußen führt.
 * Die Rückseite liegt bei z = 0, die Vorderseite mit der Tür bei z = d - 1.
 */
final class Cleanroom {
    private static final int FRONT = 0;
    private static final int BACK = 1;
    private static final int LEFT = 2;
    private static final int RIGHT = 3;

    private final Canvas c;
    private final Palette p;
    private final Block plate;
    private final Block tile;
    private final Block frame;
    private final Block glass;
    private final Block strip;
    private final Block grate;
    private final Block light = Blocks.SEA_LANTERN;
    /** Außenmaße des Hauptgebäudes, immer ungerade, damit die Tür in der Mitte sitzt. */
    private final int w;
    private final int d;
    private final int cx;
    private final int floors;
    private final int seed;

    private Cleanroom(Canvas c, Palette p, int width, int depth, int floors, int seed) {
        this.c = c;
        this.p = p;
        plate = p.wall;
        tile = p.floor == plate ? p.deck : p.floor;
        frame = p.frame == plate ? p.plinth.full() : p.frame;
        glass = p.glass;
        strip = p.strip;
        grate = p.grate;
        w = width - 1 | 1;
        d = depth - 1 | 1;
        cx = w / 2;
        this.floors = floors;
        this.seed = seed;
    }

    static void build(Canvas c, Palette p, Plan plan) {
        new Cleanroom(c, p, plan.width(), plan.depth(), plan.floors(), plan.seed()).build(plan.kind(), plan.has(Option.FURNITURE));
    }

    private void build(BuildKind kind, boolean furniture) {
        switch (kind) {
            case CLEAN_ORE -> ore();
            case CLEAN_SMELTER -> smelter();
            case CLEAN_CHEMISTRY -> chemistry();
            case CLEAN_ELECTRONICS -> electronics();
            case CLEAN_LAB -> lab();
            case CLEAN_BIO -> bio();
            case CLEAN_POWER -> power();
            case CLEAN_DATACENTER -> datacenter();
            case CLEAN_CRAFTING -> crafting();
            case CLEAN_STORAGE -> storage();
            case CLEAN_DRILL -> drill();
            case CLEAN_HOME -> home(furniture);
            case CLEAN_COMPLEX -> complex();
            case CLEAN_WORLD -> world();
            default -> starter();
        }
    }

    // ---------------------------------------------------------------- Kabelkanäle

    /** Merkt eine Zelle vor. {@code y} ist die Höhe des Bodens, die Rinne liegt einen Block tiefer. */
    private void duct(int x, int y, int z) {
        c.cables.add(BlockPos.asLong(x, y - 1, z));
    }

    private void ducts(int x0, int y, int z0, int x1, int z1) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                duct(x, y, z);
            }
        }
    }

    /** Gräbt alle vorgemerkten Kanäle: Gitter oben, Luft, feste Wände und fester Boden. */
    static void ducts(Canvas c, Palette p) {
        Block frame = p.frame;
        for (long cell : c.cables) {
            int x = BlockPos.getX(cell);
            int y = BlockPos.getY(cell);
            int z = BlockPos.getZ(cell);
            if (!c.cables.contains(BlockPos.asLong(x, y + 1, z))) {
                c.set(x, y + 1, z, p.grate);
            }
            c.set(x, y, z, Canvas.AIR);
            if (!c.cables.contains(BlockPos.asLong(x, y - 1, z)) && c.empty(x, y - 1, z)) {
                c.set(x, y - 1, z, frame);
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                int a = x + side.getStepX();
                int b = z + side.getStepZ();
                // Unter der Haustür bleibt das Ende offen, dort schließt das nächste Gebäude an
                if (!c.cables.contains(BlockPos.asLong(a, y, b)) && c.empty(a, y, b) && !c.empty(a, y + 1, b)) {
                    c.set(a, y, b, frame);
                }
            }
        }
    }

    // ---------------------------------------------------------------- Stellplätze

    /** Heller Platz mit Warnstreifen ringsum. Streifen ersetzen nur Bodenfliesen, nie Wände. */
    private void pad(int x, int z, int width, int depth, int y, int height) {
        for (int a = x - 1; a <= x + width; a++) {
            for (int b = z - 1; b <= z + depth; b++) {
                boolean inside = a >= x && a < x + width && b >= z && b < z + depth;
                if (inside || c.get(a, y, b).is(tile)) {
                    c.set(a, y, b, inside ? plate : p.hazard);
                }
            }
        }
        c.clear(x, y + 1, z, x + width - 1, y + height, z + depth - 1);
        c.pads.add(new Model.Pad(new BlockPos(x, y + 1, z), width, depth, height));
    }

    /** Wie viele Plätze mit einem Streifen dazwischen auf die Länge passen. */
    private static int count(int length, int size) {
        return Math.max(0, (length + 1) / (size + 1));
    }

    private void padsAlongX(int x0, int x1, int z, int size, int y, int height) {
        int n = count(x1 - x0 + 1, size);
        int start = x0 + (x1 - x0 + 1 - (n * (size + 1) - 1)) / 2;
        for (int i = 0; i < n; i++) {
            pad(start + i * (size + 1), z, size, size, y, height);
        }
    }

    private int padsAlongZ(int x, int z0, int z1, int size, int y, int height) {
        int n = count(z1 - z0 + 1, size);
        for (int i = 0; i < n; i++) {
            pad(x, z0 + i * (size + 1), size, size, y, height);
        }
        return z0 + n * (size + 1) - 2;
    }

    /** Eine Reihe an der Rückwand, davor Doppelreihen mit Mittelgang. */
    private void streets(int x0, int z0, int x1, int z1, int size, int height) {
        ducts(x0, 0, z0, x1, z0);
        padsAlongX(x0, x1, z0 + 1, size, 0, height);
        // Zwischen zwei Plätzen nach vorne, damit keiner vom Kanal geteilt wird
        int gap = count(x1 - x0 + 1, size) % 2 == 0 ? cx : cx + (size + 1) / 2;
        ducts(gap, 0, z0, gap, z0 + size + 2);
        ducts(cx, 0, z0 + size + 2, gap, z0 + size + 2);
        ducts(cx, 0, z0 + size + 2, cx, d + 1);
        int z = z0 + size + 2 + 3;
        for (; z + 2 * size + 2 + 4 <= z1; z += 2 * size + 3 + 3) {
            int channel = z + size + 1;
            ducts(x0 + 1, 0, channel, x1 - 1, channel);
            for (int row : new int[] {z + 1, channel + 1}) {
                padsAlongX(x0 + 1, cx - 3, row, size, 0, height);
                padsAlongX(cx + 3, x1 - 1, row, size, 0, height);
            }
        }
    }

    /** Reihen an beiden Seitenwänden, dazwischen so viele Doppelreihen, wie mit breiten Gängen passen. */
    private void columns(int x0, int z0, int x1, int z1, int size, int height) {
        columns(x0, z0, x1, z1, size, height, true);
    }

    private void columns(int x0, int z0, int x1, int z1, int size, int height, boolean islands) {
        ducts(x0, 0, z0, x1, z0);
        ducts(x0, 0, z0, x0, padsAlongZ(x0 + 1, z0 + 2, z1 - 1, size, 0, height));
        ducts(x1, 0, z0, x1, padsAlongZ(x1 - size, z0 + 2, z1 - 1, size, 0, height));
        int a = x0 + size + 2;
        int free = x1 - size - 2 - a + 1;
        int island = 2 * size + 3;
        int n = islands ? Math.max(0, (free - 3) / (island + 3)) : 0;
        int aisles = free - n * island;
        int left = a;
        for (int i = 0; i < n; i++) {
            // Gänge von beiden Seiten gleich breit, der Rest geht in die Mitte
            int before = i < (n + 1) / 2 ? aisles / (n + 1) * (i + 1) : aisles - aisles / (n + 1) * (n - i);
            left = a + before + i * island;
            int channel = left + size + 1;
            int end = padsAlongZ(left + 1, z0 + 4, z1 - 4, size, 0, height);
            padsAlongZ(channel + 1, z0 + 4, z1 - 4, size, 0, height);
            ducts(channel, 0, z0, channel, end);
        }
        ducts(cx, 0, z0, cx, d + 1);
    }

    /** Regalreihe entlang z: links und rechts Platz für Laufwerke oder Fässer, dazwischen der Kabelgang. */
    private void rack(int x, int z0, int z1, int deep, int height, boolean lamps) {
        int right = x + deep + 1;
        int channel = x + deep;
        for (int side : new int[] {x, right}) {
            pad(side, z0 + 1, deep, z1 - z0 - 1, 0, height);
        }
        for (int z : new int[] {z0, z1}) {
            for (int side : new int[] {x, right}) {
                c.fill(side, 0, z, side + deep - 1, height + 1, z, frame);
                c.set(side + (deep - 1) / 2, height, z, strip);
                c.set(side + (deep - 1) / 2, 2, z, strip);
            }
            c.fill(x, height + 1, z, right + deep - 1, height + 1, z, frame);
        }
        for (int z = z0 + 1; z < z1; z++) {
            c.set(channel, height + 1, z, (z - z0) % 5 == 2 && lamps ? light : frame);
        }
        ducts(channel, 0, z0, channel, z1);
    }

    // ---------------------------------------------------------------- Baukörper

    /** Ein Quader mit Boden auf Höhe {@code y} und freier Innenhöhe {@code h}. Die Rahmen stehen einen Block vor. */
    private record Box(int x0, int z0, int x1, int z1, int y, int h) {
        int roof() {
            return y + h + 1;
        }

        int cx() {
            return (x0 + x1) / 2;
        }

        int length(int side) {
            return side <= BACK ? x1 - x0 + 1 : z1 - z0 + 1;
        }
    }

    private void put(Box b, int side, int i, int y, int out, Block block) {
        put(b, side, i, y, out, block.defaultBlockState());
    }

    private void put(Box b, int side, int i, int y, int out, BlockState state) {
        switch (side) {
            case FRONT -> c.set(b.x0 + i, y, b.z1 + out, state);
            case BACK -> c.set(b.x0 + i, y, b.z0 - out, state);
            case LEFT -> c.set(b.x0 - out, y, b.z0 + i, state);
            default -> c.set(b.x1 + out, y, b.z0 + i, state);
        }
    }

    /** Achsen der Rahmen, spiegelbildlich und mit einem Feld genau in der Mitte. */
    private int[] posts(int length, int ideal) {
        // Jeder zweite Dreierblock der Würfelzahl stellt die Rahmen enger
        if (ideal >= 5 && Math.floorMod(seed / 3, 2) == 1) {
            ideal--;
        }
        int n = Math.max(1, Math.round((length - 1) / (float) ideal));
        if (n % 2 == 0) {
            n++;
        }
        while (n > 1 && (length - 1) / n < 4) {
            n -= 2;
        }
        int[] posts = new int[n + 1];
        for (int i = 0; i <= n / 2; i++) {
            posts[i] = i * (length - 1) / n;
            posts[n - i] = length - 1 - posts[i];
        }
        return posts;
    }

    /**
     * Boden, Wände und leerer Innenraum. {@code look} beschreibt die Felder von der Ecke zur Mitte:
     * G Glas, W Glas über einer Brüstung, P Platten, V Platten mit senkrechtem Licht, L Lüftungsgitter.
     */
    private void shell(Box b, String front, String sides, String back, int ideal, boolean skirt) {
        c.clear(b.x0, b.y + 1, b.z0, b.x1, b.roof() - 1, b.z1);
        c.fill(b.x0, b.y, b.z0, b.x1, b.y, b.z1, frame);
        c.fill(b.x0 + 1, b.y, b.z0 + 1, b.x1 - 1, b.y, b.z1 - 1, tile);
        wall(b, FRONT, front, ideal);
        wall(b, BACK, back, ideal);
        wall(b, LEFT, sides, ideal);
        wall(b, RIGHT, sides, ideal);
        if (skirt) {
            c.walls(b.x0, b.y - 1, b.z0, b.x1, b.y - 1, b.z1, plate);
            c.walls(b.x0 + 1, b.y - 2, b.z0 + 1, b.x1 - 1, b.y - 2, b.z1 - 1, frame);
        }
    }

    private void wall(Box b, int side, String look, int ideal) {
        int[] posts = posts(b.length(side), ideal);
        int bays = posts.length - 1;
        int tiers = b.h <= 8 ? 1 : b.h <= 15 ? 2 : 3;
        for (int i = 0; i < b.length(side); i++) {
            put(b, side, i, b.y, 1, frame);
            put(b, side, i, b.roof(), 1, frame);
            put(b, side, i, b.roof(), 0, frame);
        }
        for (int k = 0; k < bays; k++) {
            char type = variant(look.charAt(Math.min(Math.min(k, bays - 1 - k), look.length() - 1)));
            for (int t = 0; t < tiers; t++) {
                int low = b.y + 1 + b.h * t / tiers;
                int high = b.y + b.h * (t + 1) / tiers;
                for (int i = posts[k] + 1; i < posts[k + 1]; i++) {
                    int middle = Math.min(i - posts[k], posts[k + 1] - i);
                    int half = (posts[k + 1] - posts[k]) / 2;
                    for (int y = low; y <= high; y++) {
                        put(b, side, i, y, 0, bay(type, y - low, b.h <= 5 ? Math.max(high - y, y == high ? 0 : 2) : high - y, middle >= half, middle >= Math.max(2, half - 1), t == 0));
                    }
                    if (t > 0) {
                        put(b, side, i, low - 1, 1, plate);
                    }
                }
            }
        }
        for (int k = 0; k < bays; k++) {
            put(b, side, (posts[k] + posts[k + 1]) / 2, b.y, 1, light); // Strahler unter jedem Feld
        }
        for (int k = 0; k <= bays; k++) {
            for (int y = b.y + 1; y < b.roof(); y++) {
                put(b, side, posts[k], y, 0, frame);
                put(b, side, posts[k], y, 1, y == b.roof() - 1 ? strip : Math.floorMod(seed / 6, 2) == 1 ? frame : plate);
            }
        }
    }

    /** Die Würfelzahl tauscht Glas und Platten. Mit 0 bleibt die Fassade wie entworfen. */
    private char variant(char type) {
        String from = "GWPVL";
        String to = switch (Math.floorMod(seed, 3)) {
            case 1 -> "WGVPV";
            case 2 -> "GVWGW";
            default -> from;
        };
        return to.charAt(from.indexOf(type));
    }

    private Block bay(char type, int up, int down, boolean center, boolean inner, boolean ground) {
        if (down == 0) {
            return strip;
        }
        return switch (type) {
            case 'G' -> glass;
            case 'W' -> up == 0 && ground || down == 1 ? plate : glass;
            case 'V' -> center && up > 0 && down > 1 ? strip : plate;
            case 'L' -> inner && up > 0 && down > 1 ? grate : plate;
            default -> plate;
        };
    }

    /** Flaches Dach mit Rippen, Attika und bündigen Lampen, die nach unten und nach oben leuchten. */
    private void flat(Box b, int ideal) {
        int y = b.roof();
        c.fill(b.x0 + 1, y, b.z0 + 1, b.x1 - 1, y, b.z1 - 1, plate);
        for (int post : posts(b.length(LEFT), ideal)) {
            c.fill(b.x0, y, b.z0 + post, b.x1, y, b.z0 + post, frame);
        }
        c.walls(b.x0, y + 1, b.z0, b.x1, y + 1, b.z1, strip);
        c.posts(b.x0, y + 1, b.z0, b.x1, y + 1, b.z1, frame);
        lamps(b.x0 + 1, b.z0 + 1, b.x1 - 1, b.z1 - 1, y);
    }

    private void lamps(int x0, int z0, int x1, int z1, int y) {
        for (int x : spread(x0, x1, 6)) {
            for (int z : spread(z0, z1, 6)) {
                if (!c.empty(x, y, z)) {
                    c.set(x, y, z, light);
                }
            }
        }
    }

    /** Gleichmäßig verteilte Stellen, spiegelbildlich, mit höchstens {@code step} Abstand. */
    private static int[] spread(int from, int to, int step) {
        int n = Math.max(1, (to - from + 1 + step - 1) / step);
        int[] spots = new int[n];
        for (int i = 0; i < n; i++) {
            spots[i] = i < (n + 1) / 2 ? from + (int) ((i + 0.5) * (to - from + 1) / n) : from + to - spots[n - 1 - i];
        }
        return spots;
    }

    /** Verglaster Aufbau über einem offenen Schlitz im Dach. */
    private void lantern(int x0, int z0, int x1, int z1, int y, int high) {
        c.clear(x0 + 1, y, z0 + 1, x1 - 1, y + high, z1 - 1);
        c.walls(x0, y, z0, x1, y, z1, frame);
        c.walls(x0, y + 1, z0, x1, y + high, z1, glass);
        c.posts(x0, y + 1, z0, x1, y + high, z1, frame);
        boolean alongZ = z1 - z0 >= x1 - x0;
        for (int post : posts(alongZ ? z1 - z0 + 1 : x1 - x0 + 1, 5)) {
            c.fill(alongZ ? x0 : x0 + post, y + 1, alongZ ? z0 + post : z0, alongZ ? x0 : x0 + post, y + high, alongZ ? z0 + post : z0, frame);
            c.fill(alongZ ? x1 : x0 + post, y + 1, alongZ ? z0 + post : z1, alongZ ? x1 : x0 + post, y + high, alongZ ? z0 + post : z1, frame);
        }
        c.fill(x0, y + high + 1, z0, x1, y + high + 1, z1, frame);
        c.fill(x0 + 1, y + high + 1, z0 + 1, x1 - 1, y + high + 1, z1 - 1, plate);
        lamps(x0 + 1, z0 + 1, x1 - 1, z1 - 1, y + high + 1);
    }

    /** Sägezahndach quer zur Halle: steile Glasflächen, dahinter abfallende Platten. */
    private void saw(Box b, int ideal) {
        int length = b.x1 - b.x0 + 1;
        int n = Math.max(2, Math.round(length / 6f));
        int base = b.roof();
        c.clear(b.x0 + 1, base, b.z0 + 1, b.x1 - 1, base, b.z1 - 1);
        int[] ribs = posts(b.length(LEFT), ideal);
        for (int k = 0; k < n; k++) {
            int from = b.x0 + k * length / n;
            int to = b.x0 + (k + 1) * length / n - 1;
            int size = to - from + 1;
            for (int x = from; x <= to; x++) {
                int y = base + (to - x) * 4 / (size - 1);
                int next = x == to ? y : base + (to - x - 1) * 4 / (size - 1);
                for (int z = b.z0; z <= b.z1; z++) {
                    boolean gable = z == b.z0 || z == b.z1;
                    for (int fill = gable ? base : Math.min(y, next + 1); fill <= y; fill++) {
                        c.set(x, fill, z, gable ? fill == y ? frame : plate : plate);
                    }
                    if (x == from) {
                        for (int fill = base; fill < y; fill++) {
                            c.set(x, fill, z, gable ? frame : glass);
                        }
                        c.set(x, y, z, plate);
                    }
                }
                for (int rib : ribs) {
                    if (x == from) {
                        c.fill(x, base, b.z0 + rib, x, y - 1, b.z0 + rib, frame);
                    }
                }
                if (x == from + size / 2) {
                    for (int z : spread(b.z0 + 1, b.z1 - 1, 7)) {
                        c.set(x, y, z, light);
                    }
                    for (int z : new int[] {b.z0, b.z1}) {
                        c.fill(from + 1, base + 1, z, x - 1, base + 1, z, strip);
                    }
                }
            }
        }
        for (int z = b.z0; z <= b.z1; z++) {
            c.set(b.x1, base, z, frame);
        }
    }

    /** Tonnendach über die Breite. */
    private void vault(Box b, int rise, Block skin, int ideal) {
        int base = b.roof();
        double half = (b.x1 - b.x0) / 2.0;
        c.clear(b.x0 + 1, base, b.z0 + 1, b.x1 - 1, base + rise, b.z1 - 1);
        int[] ribs = posts(b.length(LEFT), ideal);
        int last = base;
        for (int x = b.x0; x <= b.cx(); x++) {
            double off = (b.cx() - x) / half;
            int top = base + (int) Math.round(rise * Math.sqrt(Math.max(0, 1 - off * off)));
            int low = x == b.x0 ? base : Math.min(top, last + 1);
            last = top;
            for (int mirror : new int[] {x, b.x0 + b.x1 - x}) {
                for (int z = b.z0; z <= b.z1; z++) {
                    boolean gable = z == b.z0 || z == b.z1;
                    int post = java.util.Arrays.binarySearch(ribs, z - b.z0);
                    for (int y = gable ? base : low; y <= top; y++) {
                        boolean edge = y >= low;
                        c.set(mirror, y, z, edge ? gable ? frame : post >= 0 || x == b.cx() ? skin == plate ? frame : plate : skin : y == base ? frame : glass);
                    }
                    // Lampen am First, dort sieht man sie von innen und außen
                    if (x == b.cx() && !gable && (z - b.z0) % 5 == 3) {
                        c.set(mirror, top, z, light);
                    }
                }
            }
        }
        for (int x : new int[] {b.cx() - (int) (half / 2), b.cx() + (int) (half / 2)}) {
            c.fill(x, base + 1, b.z1, x, base + (int) (rise * 0.8), b.z1, frame);
            c.fill(x, base + 1, b.z0, x, base + (int) (rise * 0.8), b.z0, frame);
        }
    }

    /** Eingang in der Mitte der Vorderseite: Glasfront, zwei Schiebetüren mit Trittplatten, davor ein Vordach und ein kleiner Platz. */
    private void portal(Box b, int high) {
        int x = b.cx();
        int z = b.z1;
        c.fill(x - 3, b.y, z, x + 3, b.y + high + 1, z + 2, frame);
        c.fill(x - 2, b.y + 1, z, x + 2, b.y + high, z + 2, Canvas.AIR);
        c.fill(x - 2, b.y + 1, z, x + 2, b.y + high, z, glass);
        c.fill(x - 2, b.y + high, z, x + 2, b.y + high, z, strip);
        c.fill(x - 2, b.y + high + 1, z + 2, x + 2, b.y + high + 1, z + 2, strip);
        c.fill(x - 2, b.y + high + 1, z + 1, x + 2, b.y + high + 1, z + 1, plate);
        c.set(x, b.y + high + 1, z + 1, light);
        c.fill(x - 2, b.y, z + 1, x + 2, b.y, z + 2, tile);
        for (int side : new int[] {-1, 1}) {
            c.fill(x + side, b.y + 3, z, x + side, b.y + 3, z, frame);
            c.door(x + side, b.y + 1, z, Blocks.IRON_DOOR, Direction.NORTH);
            c.set(x + side, b.y + 1, z + 1, Blocks.STONE_PRESSURE_PLATE);
            c.set(x + side, b.y + 1, z - 1, Blocks.STONE_PRESSURE_PLATE);
        }
        c.set(x, b.y + 3, z, frame);
        if (b.y == 0) {
            c.fill(x - 3, -1, z + 1, x + 3, -1, z + 2, frame);
            c.fill(x - 2, -2, z + 1, x + 2, -2, z + 2, frame);
        }
    }

    /** Ring von genau einem Block Stärke. */
    private void hoop(int x, int y, int z, double radius, BlockState state) {
        int r = (int) Math.ceil(radius);
        for (int a = -r; a <= r; a++) {
            for (int b = -r; b <= r; b++) {
                if (a * a + b * b <= radius * radius && ((Math.abs(a) + 1) * (Math.abs(a) + 1) + b * b > radius * radius || a * a + (Math.abs(b) + 1) * (Math.abs(b) + 1) > radius * radius)) {
                    c.set(x + a, y, z + b, state);
                }
            }
        }
    }

    /** Runder Tank mit Fenster. */
    private void tank(int x, int z, double radius, int y0, int y1, boolean clear) {
        int r = (int) radius;
        for (int y = y0; y <= y1; y++) {
            c.disc(x, y, z, radius, Canvas.AIR);
            boolean ring = y == y0 || y == y1;
            hoop(x, y, z, radius, (ring ? frame : (y - y0) % 4 == 3 ? strip : clear ? glass : plate).defaultBlockState());
            if (!ring && (y - y0) % 4 != 3) {
                c.set(x, y, z + r, glass);
                c.set(x, y, z - r, glass);
                c.set(x + r, y, z, glass);
                c.set(x - r, y, z, glass);
            }
        }
        c.disc(x, y0, z, radius, frame.defaultBlockState());
        c.disc(x, y1 + 1, z, radius - 0.9, plate.defaultBlockState());
        c.disc(x, y1, z, radius - 1, plate.defaultBlockState());
        c.disc(x, y1 + 2, z, radius - 1.8, plate.defaultBlockState());
        c.set(x, y1 + 2, z, light);
        c.fill(x, y0, z, x, clear ? y1 : y0, z, light);
    }

    /** Schornstein mit Warnring und Licht an der Spitze. */
    private void stack(int x, int z, int y0, int y1) {
        for (int y = y0; y <= y1; y++) {
            boolean foot = y < y0 + 3;
            Block block = y >= y1 - 1 || foot && y == y0 + 2 ? frame : y == y1 - 3 || y == y1 - 4 ? p.hazard : (y1 - y) % 5 == 2 ? strip : plate;
            c.ring(x, y, z, foot ? 2.3 : 1.5, block.defaultBlockState());
        }
        c.disc(x, y0, z, 2.3, frame.defaultBlockState());
        c.set(x, y1 - 1, z, light);
        c.set(x, y1, z, grate);
    }

    /** Lüftungsgerät auf dem Dach, {@code y} ist die erste freie Höhe. */
    private void unit(int x, int z, int width, int depth, int y) {
        c.fill(x, y, z, x + width - 1, y + 1, z + depth - 1, plate);
        c.fill(x, y, z, x + width - 1, y, z + depth - 1, frame);
        if (width > 2 && depth > 2) {
            c.fill(x + 1, y + 1, z + 1, x + width - 2, y + 1, z + depth - 2, light);
            c.fill(x + 1, y + 2, z + 1, x + width - 2, y + 2, z + depth - 2, grate);
            c.walls(x, y + 1, z, x + width - 1, y + 1, z + depth - 1, strip);
            c.posts(x, y + 1, z, x + width - 1, y + 1, z + depth - 1, plate);
            c.walls(x, y + 2, z, x + width - 1, y + 2, z + depth - 1, plate);
        }
    }

    private void antenna(int x, int y, int z, int high) {
        c.set(x, y, z, frame);
        c.fill(x, y + 1, z, x, y + high, z, Blocks.IRON_BARS);
        c.set(x, y + high + 1, z, light);
    }

    /** Lampen im Boden auf den Gängen, nur wo noch gewöhnliche Fliesen liegen. */
    private void floorLights(Box b, int step) {
        for (int x : spread(b.x0 + 1, b.x1 - 1, step)) {
            for (int z : spread(b.z0 + 1, b.z1 - 1, step)) {
                if (c.get(x, b.y, z).is(tile) && !c.cables.contains(BlockPos.asLong(x, b.y - 1, z)) && c.empty(x, b.y + 1, z)) {
                    c.set(x, b.y, z, light);
                }
            }
        }
    }

    /** Laufsteg an der Wand mit eigenem Kabelkanal: Boden, Geländer aus Scheiben. */
    private void walkway(int x0, int z0, int x1, int z1, int y) {
        c.fill(x0, y, z0, x1, y, z1, tile);
    }

    private void rail(int x0, int z0, int x1, int z1, int y) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                c.set(x, y, z, frame);
                c.set(x, y + 1, z, p.pane);
            }
        }
    }

    // ---------------------------------------------------------------- Die einzelnen Gebäude

    private void starter() {
        Box b = new Box(0, 0, w - 1, d - 1, 0, 2 + 2 * floors);
        shell(b, "GG", "GW", "PW", 6, false);
        flat(b, 6);
        lantern(3, d / 2 - 1, w - 4, d / 2 + 1, b.roof(), 1);
        portal(b, 3);
        if (w >= 17) {
            columns(1, 1, w - 2, d - 2, 3, b.h);
        } else {
            streets(1, 1, w - 2, d - 2, 3, b.h);
        }
    }

    private void ore() {
        Box b = new Box(0, 0, w - 1, d - 1, 0, 4 + 2 * floors);
        shell(b, "WG", "PL", "PV", 6, true);
        saw(b, 6);
        portal(b, 4);
        streets(1, 1, w - 2, d - 2, 3, b.h);
        floorLights(b, 8);
        // Zwei Erzbunker neben der Halle, mit Förderbrücke
        int x = w + 4;
        int z = d / 2;
        for (int side : new int[] {-3, 3}) {
            tank(x, z + side, 2.3, 0, b.h + 2, false);
        }
        c.fill(w, b.h - 2, z - 1, x, b.h - 2, z + 1, frame);
        c.fill(w, b.h, z - 1, x, b.h, z + 1, frame);
        c.fill(w, b.h - 1, z - 1, x, b.h - 1, z + 1, glass);
        c.fill(w, b.h - 1, z, x, b.h - 1, z, light);
        c.fill(w, 0, z - 5, x + 2, 0, z + 5, frame);
    }

    private void smelter() {
        Box b = new Box(0, 0, w - 1, d - 1, 0, 6 + 2 * floors);
        shell(b, "LWG", "LW", "PL", 6, true);
        saw(b, 6);
        portal(b, 4);
        columns(1, 1, w - 2, d - 2, w >= 25 ? 5 : 3, b.h - 3);
        floorLights(b, 7);
        int top = b.roof() + 11 + floors * 2;
        for (int x : new int[] {w / 4, w - 1 - w / 4}) {
            stack(x, -4, 0, top);
            c.fill(x - 1, b.h - 3, -2, x + 1, b.h - 1, -1, frame);
            c.fill(x, b.h - 2, -2, x, b.h - 2, -1, light);
        }
        // Kranbahn unter dem Dach
        for (int x : new int[] {w / 2 - 5, w / 2 + 5}) {
            c.fill(x, b.roof() - 1, 1, x, b.roof() - 1, d - 2, frame);
        }
        int crane = d / 3;
        c.fill(w / 2 - 5, b.roof() - 1, crane, w / 2 + 5, b.roof() - 1, crane, p.hazard);
        c.fill(cx, b.roof() - 3, crane, cx, b.roof() - 2, crane, Blocks.IRON_BARS);
        c.set(cx, b.roof() - 4, crane, light);
    }

    private void chemistry() {
        Box b = new Box(0, 0, w - 1, d - 1, 0, 9 + 2 * floors);
        shell(b, "WGG", "WG", "PW", 6, true);
        flat(b, 6);
        lantern(6, d / 2 - 2, w - 7, d / 2 + 2, b.roof(), 2);
        portal(b, 4);
        columns(1, 1, w - 2, d - 5, 3, 4);
        gallery(b, 6);
        floorLights(b, 7);
        // Tankreihe links, mit Rohrbrücke in die Halle
        int high = b.roof() - 1;
        int n = 0;
        for (int z = 3; z <= d - 4; z += 7) {
            tank(-5, z, 2.8, 0, n++ % 2 == 0 ? high : high - 4, true);
            c.fill(-3, 4, z, -1, 4, z, frame);
            c.set(-2, 4, z, strip);
        }
        c.fill(-8, 0, 0, -1, 0, d - 1, frame);
        for (int z = 3; z <= d - 4; z += 7) {
            c.disc(-5, 0, z, 2.8, frame.defaultBlockState());
        }
        for (int z = 6; z <= d - 4; z += 7) {
            c.set(-2, 0, z, light);
        }
    }

    /** Galerie an Rückwand und Seiten mit Stellplätzen, Kabelkanal und einer Treppe an der Vorderwand. */
    private void gallery(Box b, int y) {
        int x0 = b.x0 + 1;
        int x1 = b.x1 - 1;
        int z0 = b.z0 + 1;
        int z1 = b.z1 - 1;
        int deep = 6;
        walkway(x0, z0, x1, z0 + deep, y);
        walkway(x0, z0, x0 + deep, z1, y);
        walkway(x1 - deep, z0, x1, z1, y);
        rail(x0 + deep, z0 + deep, x1 - deep, z0 + deep, y);
        rail(x0 + deep, z0 + deep, x0 + deep, z1, y);
        rail(x1 - deep, z0 + deep, x1 - deep, z1, y);
        int height = b.roof() - y - 1;
        padsAlongX(x0 + deep, x1 - deep, z0 + 1, 3, y, height);
        ducts(x0, y, z0, x1, z0);
        ducts(x0, y, z0, x0, padsAlongZ(x0 + 1, z0 + 2, z1 - 4, 3, y, height));
        ducts(x1, y, z0, x1, padsAlongZ(x1 - 3, z0 + 2, z1 - 4, 3, y, height));
        // Steigschacht für Kabel in beiden hinteren Ecken
        for (int x : new int[] {x0, x1}) {
            for (int up = 0; up < y; up++) {
                c.cables.add(BlockPos.asLong(x, up - 1, z0));
            }
        }
        for (int x : spread(x0, x1, 7)) {
            if (c.get(x, y, z0 + deep - 1).is(tile)) {
                c.set(x, y, z0 + deep - 1, light);
            }
        }
        for (int z : spread(z0 + deep, z1, 6)) {
            c.set(x0 + deep - 1, y, z, light);
            c.set(x1 - deep + 1, y, z, light);
        }
        int start = x1 - deep - y;
        Industry.stairs(c, p, start, z1 - 1, 0, y, 1, 0, false);
        c.fill(x1 - deep, y + 1, z1 - 1, x1 - deep, y + 1, z1, Canvas.AIR);
        c.fill(x1 - deep, y, z1 - 1, x1 - deep, y, z1, tile);
        for (int i = 0; i < y; i++) {
            c.clear(start + i, y + 1, z1 - 2, start + i, y + 1, z1);
        }
        c.clear(start - 1, y + 1, z1 - 1, start - 1, y + 1, z1);
    }

    private void electronics() {
        Box b = new Box(0, 0, w - 1, d - 1, 0, 4 + floors);
        shell(b, "GG", "GW", "PW", 5, true);
        flat(b, 5);
        columns(1, 1, w - 2, d - 2, 3, b.h);
        floorLights(b, 7);
        // Schleuse vor dem Eingang
        Box lock = new Box(cx - 4, d - 1, cx + 4, d + 4, 0, 4);
        shell(lock, "G", "W", "P", 8, true);
        flat(lock, 8);
        c.fill(cx - 3, 1, d - 1, cx + 3, 3, d - 1, glass);
        c.fill(cx - 3, 4, d - 1, cx + 3, b.h, d - 1, frame);
        for (int side : new int[] {-1, 1}) {
            c.door(cx + side, 1, d - 1, Blocks.IRON_DOOR, Direction.NORTH);
            c.set(cx + side, 1, d, Blocks.STONE_PRESSURE_PLATE);
            c.set(cx + side, 1, d - 2, Blocks.STONE_PRESSURE_PLATE);
            c.set(cx + side, 3, d - 1, frame);
        }
        c.clear(cx - 3, 5, d, cx + 3, 5, d + 3);
        c.fill(cx - 4, 5, d - 1, cx + 4, 5, d + 4, plate);
        c.walls(cx - 4, 5, d - 1, cx + 4, 5, d + 4, frame);
        c.set(cx, 5, d + 2, light);
        portal(lock, 3);
        ducts(cx, 0, d, cx, d + 6);
        // Filteranlagen in Reihen auf dem Dach
        for (int x : spread(3, w - 6, 6)) {
            for (int z : spread(3, d - 6, 6)) {
                unit(x, z, 3, 3, b.roof() + 1);
            }
        }
    }

    private void lab() {
        Box b = new Box(0, 0, w - 1, d - 1, 0, Math.min(5 + floors, d - 13)); // die Treppe braucht Tiefe
        shell(b, "WG", "GW", "PW", 5, true);
        flat(b, 5);
        portal(b, 4);
        columns(1, 1, w - 2, d - 2, 3, b.h, false);
        // Oben ein versetzter Glaskasten, davor die Dachterrasse
        int y = b.roof();
        Box up = new Box(-2, -2, w - 7, d - 8, y, 5);
        shell(up, "GG", "GG", "WG", 5, false);
        flat(up, 5);
        c.fill(up.x0 + 1, y - 1, up.z0 + 1, up.x1 - 1, y - 1, -1, Canvas.AIR);
        int x0 = up.x0 + 1;
        int z0 = up.z0 + 1;
        ducts(x0, y, z0, up.x1 - 1, z0);
        padsAlongX(x0, up.x1 - 3, z0 + 1, 3, y, up.h);
        // Steigschacht zum Kanal im Erdgeschoss
        ducts(up.x1 - 1, y, z0, up.x1 - 1, 1);
        for (int level = -1; level < y; level++) {
            c.cables.add(BlockPos.asLong(up.x1 - 1, level, 1));
        }
        for (int x : spread(up.x0 + 1, up.x1 - 1, 7)) {
            c.set(x, y, up.z1 - 1, light);
        }
        // Tür auf die Terrasse
        int door = up.x1 - 3;
        c.door(door, y + 1, up.z1, Blocks.IRON_DOOR, Direction.NORTH);
        c.set(door, y + 1, up.z1 + 1, Blocks.STONE_PRESSURE_PLATE);
        c.set(door, y + 1, up.z1 - 1, Blocks.STONE_PRESSURE_PLATE);
        c.clear(door, y + 1, up.z1 + 2, door, y + 3, up.z1 + 2);
        for (int x = 1; x < w - 1; x++) {
            for (int z = 0; z < d; z++) {
                if (z > up.z1 + 1 || x > up.x1 + 1) {
                    if (!c.get(x, y, z).is(light)) {
                        c.set(x, y, z, x == 1 || x == w - 2 || z == 0 || z == d - 1 ? frame : tile);
                    }
                }
            }
        }
        c.walls(0, y + 1, 0, w - 1, y + 1, d - 1, p.pane);
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                if (x <= up.x1 + 1 && z <= up.z1 + 1 && c.get(x, y + 1, z).is(p.pane)) {
                    c.set(x, y + 1, z, x > up.x0 && x < up.x1 && z > up.z0 && z < up.z1 ? Canvas.AIR : c.get(x, y + 1, z));
                }
            }
        }
        shellAgain(up);
        c.door(door, y + 1, up.z1, Blocks.IRON_DOOR, Direction.NORTH);
        floorLights(b, 7);
        stairsNorth(cx + 2, up.z1 - 1, y);
        dish(w - 5, y + 1, 4);
    }

    /** Treppe vom Boden bis zur Höhe {@code y}, zwei breit ab {@code x}, steigt nach hinten an. */
    private void stairsNorth(int x, int z, int y) {
        Canvas part = new Canvas();
        Industry.stairs(part, p, 0, 0, 0, y, 1, 1, true);
        part.blocks.long2ObjectEntrySet().forEach(e -> c.set(x + BlockPos.getZ(e.getLongKey()), BlockPos.getY(e.getLongKey()), z - BlockPos.getX(e.getLongKey()),
                Model.turn(e.getValue(), Rotation.COUNTERCLOCKWISE_90)));
    }

    /** Zeichnet die Wände eines Aufbaus neu, wenn Geländer hineinragen. */
    private void shellAgain(Box b) {
        wall(b, FRONT, "GG", 5);
        wall(b, LEFT, "GG", 5);
        wall(b, RIGHT, "GG", 5);
        wall(b, BACK, "WG", 5);
        c.walls(b.x0, b.roof() + 1, b.z0, b.x1, b.roof() + 1, b.z1, plate);
    }

    /** Parabolantenne. */
    private void dish(int x, int y, int z) {
        c.fill(x, y, z, x, y + 2, z, frame);
        c.fill(x - 1, y + 3, z, x + 1, y + 3, z, plate);
        c.fill(x, y + 3, z - 1, x, y + 3, z + 1, plate);
        c.ring(x, y + 4, z, 2.3, plate.defaultBlockState());
        c.set(x, y + 4, z, strip);
        c.set(x, y + 5, z, Blocks.IRON_BARS);
        c.set(x, y + 6, z, light);
    }

    private void bio() {
        Box b = new Box(0, 0, w - 1, d - 1, 0, 3 + floors);
        shell(b, "GG", "GG", "WG", 5, true);
        vault(b, Math.min(9, w / 3 + 1), glass, 5);
        portal(b, 3);
        int x1 = w - 2;
        // Links Maschinen, rechts und in der Mitte Beete
        ducts(1, 0, 1, x1, 1);
        ducts(1, 0, 1, 1, padsAlongZ(2, 3, d - 3, 3, 0, b.h));
        ducts(cx, 0, 1, cx, d + 1);
        int end = d - 5;
        for (int x = cx + 2; x <= x1; x++) {
            for (int z = 3; z <= end; z++) {
                boolean border = x == cx + 2 || z == 3 || z == end || z % 8 == 3;
                c.set(x, border ? 1 : 0, z, border ? frame : Blocks.DIRT);
                c.set(x, border ? 0 : -1, z, frame);
                if (!border) {
                    c.set(x, 1, z, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
                    if (z % 8 == 7 && x == (cx + 3 + x1) / 2) {
                        c.set(x, 1, z, Blocks.WATER);
                    }
                }
            }
        }
        for (int z : spread(3, end, 6)) {
            c.set(cx - 1, 0, z, light);
            c.set(cx + 2, 1, z, light);
        }
    }

    private void power() {
        Box b = new Box(0, 0, w - 1, d - 1, 0, 13 + 2 * floors);
        shell(b, "VWG", "VWW", "PV", 6, true);
        int rise = 6;
        vault(b, rise, plate, 6);
        portal(b, 4);
        columnsAround(b);
        floorLights(b, 7);
        // Großes Rad in der Front
        int y = 5 + (b.h - 5) / 2 + 1;
        int r = Math.min(6, (b.h - 5) / 2 + 1);
        for (int a = -r - 1; a <= r + 1; a++) {
            for (int q = -r - 1; q <= r + 1; q++) {
                double dist = Math.sqrt(a * a + q * q);
                if (dist > r + 1.3) {
                    continue;
                }
                boolean rim = dist > r - 0.6 && dist <= r + 0.4;
                boolean hub = dist < 1.5;
                boolean axis = a == 0 || q == 0;
                c.set(cx + a, y + q, d - 1, dist > r + 0.4 ? plate : rim ? frame : glass);
                c.set(cx + a, y + q, d, rim ? axis ? strip : frame : hub || axis && dist < r ? plate : Blocks.AIR);
                if (hub) {
                    c.set(cx + a, y + q, d + 1, a == 0 && q == 0 ? light : frame);
                }
            }
        }
        // Kühltürme auf den Schultern der Halle
        for (int x : new int[] {-4, w + 3}) {
            for (int z = 5; z <= d - 6; z += 9) {
                tank(x, z, 2.8, 0, b.h - 2, false);
                c.fill(Math.min(x, x < 0 ? -1 : w), 6, z, Math.max(x, x < 0 ? -1 : w), 6, z, frame);
                c.disc(x, 6, z, 1.5, plate.defaultBlockState());
            }
            c.fill(Math.min(x, x < 0 ? -1 : w), 0, 1, Math.max(x, x < 0 ? -1 : w), 0, d - 2, frame);
            for (int z = 5; z <= d - 6; z += 9) {
                c.disc(x, 0, z, 2.8, frame.defaultBlockState());
            }
        }
    }

    /** Ein großer Platz für das Schwungrad in der Mitte, ringsum kleinere Plätze. */
    private void columnsAround(Box b) {
        int x1 = w - 2;
        int height = Math.min(b.h, 12);
        ducts(1, 0, 1, x1, 1);
        ducts(1, 0, 1, 1, padsAlongZ(2, 3, d - 3, 3, 0, height));
        ducts(x1, 0, 1, x1, padsAlongZ(x1 - 3, 3, d - 3, 3, 0, height));
        int big = 9;
        int z = Math.max(5, d / 2 - 6);
        int n = Math.max(1, (d - 6 - z) / (big + 4));
        for (int i = 0; i < n; i++) {
            pad(cx - big / 2, z + i * (big + 4), big, big, 0, height);
        }
        for (int side : new int[] {cx - big / 2 - 2, cx + big / 2 + 2}) {
            ducts(side, 0, 1, side, z + n * (big + 4) - 3);
        }
        ducts(cx - big / 2 - 2, 0, z + n * (big + 4) - 3, cx + big / 2 + 2, z + n * (big + 4) - 3);
        ducts(cx, 0, z + n * (big + 4) - 3, cx, d + 1);
    }

    private void datacenter() {
        Box b = new Box(0, 0, w - 1, d - 1, 0, 5 + floors);
        shell(b, "VVW", "VW", "VP", 4, true);
        flat(b, 6);
        portal(b, 4);
        // Controllerhalle: ein hoher Glaswürfel, der durch das Dach ragt
        int half = 5;
        Box hall = new Box(cx - half - 1, 3, cx + half + 1, 3 + 2 * half + 2, 0, b.h + 5);
        c.clear(hall.x0, 1, hall.z0, hall.x1, hall.h, hall.z1);
        c.walls(hall.x0, 0, hall.z0, hall.x1, 0, hall.z1, frame);
        for (int side = FRONT; side <= RIGHT; side++) {
            int[] posts = posts(hall.length(side), 4);
            for (int i = 0; i < hall.length(side); i++) {
                boolean post = java.util.Arrays.binarySearch(posts, i) >= 0;
                for (int y = 1; y <= hall.h; y++) {
                    put(hall, side, i, y, 0, post ? frame : y == hall.h || y == b.roof() + 1 ? strip : glass);
                }
                put(hall, side, i, hall.roof(), 1, frame);
                put(hall, side, i, b.roof(), 0, frame);
            }
        }
        flat(hall, 4);
        c.clear(cx - 1, 1, hall.z1, cx + 1, 3, hall.z1);
        c.fill(cx - 1, 4, hall.z1, cx + 1, 4, hall.z1, strip);
        pad(cx - 3, hall.z0 + 3, 7, 7, 0, hall.h);
        for (int x : new int[] {hall.x0 + 1, hall.x1 - 1}) {
            for (int z : spread(hall.z0 + 1, hall.z1 - 1, 5)) {
                c.set(x, 0, z, light);
            }
        }
        // Kanal: Rückwand, Seiten, Querverbindung vor der Controllerhalle, Regale
        int cross = hall.z1 + 2;
        ducts(1, 0, 1, w - 2, 1);
        ducts(1, 0, 1, 1, cross);
        ducts(w - 2, 0, 1, w - 2, cross);
        ducts(1, 0, cross, w - 2, cross);
        ducts(cx, 0, hall.z0 + 10, cx, d + 1);
        padsAlongZ(2, 3, cross - 2, 3, 0, b.h);
        padsAlongZ(w - 5, 3, cross - 2, 3, 0, b.h);
        int z0 = cross + 2;
        int z1 = d - 5;
        int room = cx - 3; // links und rechts vom Mittelgang
        int n = (room + 1) / 6;
        int gap = room - n * 3;
        for (int i = 0; i < n; i++) {
            int x = 1 + gap * (i + 1) / (n + 1) + i * 3;
            for (int left : new int[] {x, w - 3 - x}) {
                rack(left, z0, z1, 1, 3, true);
                ducts(left + 1, 0, cross, left + 1, z0);
            }
        }
        floorLights(b, 7);
        for (int x : new int[] {3, w - 6}) {
            for (int z : spread(cross, d - 6, 8)) {
                unit(x, z, 3, 3, b.roof() + 1);
            }
        }
    }

    private void crafting() {
        Box b = new Box(0, 0, w - 1, d - 1, 0, 6 + floors);
        shell(b, "PWG", "PWG", "PV", 6, true);
        flat(b, 6);
        portal(b, 4);
        columns(1, 1, w - 2, d - 2, w >= 29 ? 5 : 3, b.h);
        floorLights(b, 7);
        // Gestufte Glaspyramide über der Mitte
        int y = b.roof();
        int half = Math.min(w, d) / 2 - 5;
        for (int step = 0; half - step * 2 >= 3 && step < 5; step++) {
            int r = half - step * 2;
            int z = d / 2;
            c.clear(cx - r + 1, y + step * 2, z - r + 1, cx + r - 1, y + step * 2 + 1, z + r - 1);
            c.walls(cx - r, y + step * 2, z - r, cx + r, y + step * 2, z + r, frame);
            c.walls(cx - r, y + step * 2 + 1, z - r, cx + r, y + step * 2 + 1, z + r, glass);
            c.posts(cx - r, y + step * 2 + 1, z - r, cx + r, y + step * 2 + 1, z + r, frame);
            c.fill(cx - r, y + step * 2 + 2, z - r, cx + r, y + step * 2 + 2, z + r, plate);
            c.walls(cx - r, y + step * 2 + 2, z - r, cx + r, y + step * 2 + 2, z + r, strip);
            for (int a : new int[] {cx - r + 1, cx + r - 1}) {
                for (int e : new int[] {z - r + 1, z + r - 1}) {
                    c.set(a, y + step * 2 + 2, e, light);
                }
            }
            c.set(cx, y + step * 2 + 2, z, light);
        }
    }

    private void storage() {
        Box b = new Box(0, 0, w - 1, d - 1, 0, 5 + 2 * floors);
        shell(b, "VWG", "PVW", "PV", 6, true);
        vault(b, Math.min(7, w / 5 + 1), plate, 6);
        portal(b, 4);
        int z0 = 4;
        int z1 = d - 6;
        ducts(1, 0, 2, w - 2, 2);
        ducts(cx, 0, 2, cx, d + 1);
        int room = cx - 3;
        int n = (room + 1) / 8;
        int gap = room - n * 5;
        for (int i = 0; i < n; i++) {
            int x = 1 + gap * (i + 1) / (n + 1) + i * 5;
            for (int left : new int[] {x, w - 5 - x}) {
                rack(left, z0, z1, 2, 5, true);
                ducts(left + 2, 0, 2, left + 2, z0);
            }
        }
        floorLights(b, 6);
        // Laderampen an beiden Seiten
        for (int side : new int[] {LEFT, RIGHT}) {
            int[] posts = posts(d, 6);
            for (int k = 1; k < posts.length - 2; k += 2) {
                for (int i = posts[k] + 1; i < posts[k + 1]; i++) {
                    for (int y = 1; y <= 4; y++) {
                        put(b, side, i, y, 0, y == 4 ? strip : grate);
                    }
                    for (int out = 1; out <= 3; out++) {
                        put(b, side, i, 0, out, out == 3 ? p.hazard : frame);
                    }
                    put(b, side, i, 5, 1, frame);
                    put(b, side, i, 5, 2, frame);
                }
                put(b, side, (posts[k] + posts[k + 1]) / 2, 5, 2, light);
            }
        }
    }

    private void drill() {
        // Hinten die Plattform über dem Nichts, vorne das Steuerhaus
        int size = Math.min(w, d - 11);
        size = size - 1 | 1;
        int x0 = cx - size / 2;
        int x1 = cx + size / 2;
        int mz = size / 2;
        int z1 = size - 1;
        c.clear(x0, 1, 0, x1, 18 + 6 * floors, z1);
        c.fill(x0, 0, 0, x1, 0, z1, tile);
        c.walls(x0, 0, 0, x1, 0, z1, frame);
        c.walls(x0, -1, 0, x1, -1, z1, plate);
        c.walls(x0 + 1, -2, 1, x1 - 1, -2, z1 - 1, frame);
        c.walls(x0, 1, 0, x1, 1, z1, p.pane);
        for (int[] corner : new int[][] {{x0, 0}, {x1, 0}, {x0, z1}, {x1, z1}}) {
            c.fill(corner[0], 1, corner[1], corner[0], 2, corner[1], frame);
            c.set(corner[0], 3, corner[1], light);
        }
        // Träger unter der Plattform bis zum Steuerhaus
        for (int x : new int[] {cx - 4, cx + 4}) {
            c.fill(x, -2, 1, x, -1, d - 2, frame);
            for (int z = 4; z < d - 5; z++) {
                c.set(x, -3, z, frame);
                if (z % 4 < 2 && z > 6 && z < d - 8) {
                    c.set(x, -4, z, plate);
                }
            }
        }
        // Bohrturm: drei Stufen, jede mit vier Beinen, Kreuzen im 45-Grad-Winkel und einem Riegel darüber
        int high = 18 + 6 * (floors - 1);
        for (int from = 0, r = 5; from < high; from += 2 * r, r = Math.max(3, r - 1)) {
            for (int up = 1; up <= 2 * r && from + up <= high; up++) {
                int y = from + up;
                boolean belt = up == 2 * r || y == high;
                for (int a = -r; a <= r; a++) {
                    boolean leg = Math.abs(a) == r;
                    if (!leg && !belt && Math.abs(a) != Math.abs(r - up)) {
                        continue;
                    }
                    Block block = belt && a == 0 ? strip : leg || belt ? frame : plate;
                    for (int[] cell : new int[][] {{a, -r}, {a, r}, {-r, a}, {r, a}}) {
                        c.set(cx + cell[0], y, mz + cell[1], block);
                    }
                }
            }
        }
        // Kopf mit Lichtband
        c.fill(cx - 4, high + 1, mz - 4, cx + 4, high + 1, mz + 4, plate);
        c.walls(cx - 4, high + 1, mz - 4, cx + 4, high + 1, mz + 4, frame);
        c.fill(cx - 4, high + 2, mz - 4, cx + 4, high + 3, mz + 4, Canvas.AIR);
        c.walls(cx - 4, high + 2, mz - 4, cx + 4, high + 2, mz + 4, strip);
        c.walls(cx - 4, high + 3, mz - 4, cx + 4, high + 3, mz + 4, plate);
        c.fill(cx - 4, high + 4, mz - 4, cx + 4, high + 4, mz + 4, plate);
        c.walls(cx - 4, high + 4, mz - 4, cx + 4, high + 4, mz + 4, frame);
        for (int a : new int[] {-2, 2}) {
            for (int e : new int[] {-2, 2}) {
                c.set(cx + a, high + 1, mz + e, light);
                c.set(cx + a, high + 4, mz + e, light);
            }
        }
        c.fill(cx - 1, high + 1, mz - 1, cx + 1, high + 1, mz + 1, grate);
        antenna(cx, high + 5, mz, 4);
        // Loch über dem Nichts, 3 x 3, ringsum Warnstreifen und Kabelkanal
        c.walls(cx - 2, 0, mz - 2, cx + 2, 0, mz + 2, p.hazard);
        c.walls(cx - 2, -1, mz - 2, cx + 2, -1, mz + 2, frame);
        c.clear(cx - 1, -2, mz - 1, cx + 1, 0, mz + 1);
        c.pads.add(new Model.Pad(new BlockPos(cx - 1, 1, mz - 1), 3, 3, high - 1));
        for (int a = -3; a <= 3; a++) {
            for (int[] cell : new int[][] {{a, -3}, {a, 3}, {-3, a}, {3, a}}) {
                duct(cx + cell[0], 0, mz + cell[1]);
            }
        }
        ducts(cx, 0, mz + 3, cx, d + 1);
        ducts(x0 + 1, 0, mz, cx - 3, mz);
        ducts(cx + 3, 0, mz, x1 - 1, mz);
        for (int x : new int[] {x0 + 2, x1 - 2}) {
            for (int z : spread(1, z1 - 1, 7)) {
                c.set(x, 0, z, light);
            }
        }
        if (size >= 19) {
            for (int z : new int[] {mz - 4, mz + 2}) {
                pad(x0 + 1, z - 1, 2, 3, 0, 4);
                pad(x1 - 2, z - 1, 2, 3, 0, 4);
            }
        }
        // Steuerhaus
        Box b = new Box(cx - 7, z1 + 1, cx + 7, d - 1, 0, 5);
        shell(b, "WG", "WG", "WG", 5, true);
        flat(b, 5);
        portal(b, 3);
        c.fill(cx - 2, 1, b.z0, cx + 2, 4, b.z0, glass);
        c.fill(cx - 2, 0, b.z0 - 1, cx + 2, 0, b.z0 - 1, tile);
        c.clear(cx - 2, 1, b.z0 - 1, cx + 2, 5, b.z0 - 1);
        for (int side : new int[] {-1, 1}) {
            c.door(cx + side, 1, b.z0, Blocks.IRON_DOOR, Direction.SOUTH);
            c.set(cx + side, 1, b.z0 + 1, Blocks.STONE_PRESSURE_PLATE);
            c.set(cx + side, 1, b.z0 - 1, Blocks.STONE_PRESSURE_PLATE);
        }
        int bz = (b.z0 + b.z1) / 2;
        for (int x : new int[] {cx - 6, cx + 4}) {
            pad(x, bz - 1, 3, 3, 0, 5);
        }
        ducts(cx - 3, 0, bz, cx + 3, bz);
        antenna(cx + 6, 7, b.z0 + 1, 4);
    }

    private void home(boolean furniture) {
        int fh = 4 + floors;
        Box b = new Box(2, 0, w - 1, d - 1, 0, fh);
        shell(b, "WG", "GW", "PW", 5, false);
        flat(b, 5);
        // Obergeschoss ragt nach links und vorne über
        int y = b.roof();
        Box up = new Box(-2, 0, w - 6, d - 3, y, 4);
        shell(up, "GG", "GW", "PW", 5, false);
        flat(up, 5);
        c.fill(up.x0, y - 1, up.z0, 0, y - 1, up.z1, frame);
        c.fill(up.x0, y - 1, up.z0 + 1, 0, y - 1, up.z1 - 1, plate);
        for (int z : new int[] {up.z0, up.z1}) {
            c.fill(up.x0, 0, z, up.x0, y - 2, z, frame);
        }
        for (int z = 1; z < d - 1; z++) {
            for (int x = up.x1 + 2; x < w - 1; x++) {
                c.set(x, y, z, (z - 1) % 5 == 2 && x == w - 3 ? light : tile);
            }
        }
        c.fill(w - 1, y + 1, 0, w - 1, y + 1, d - 1, p.pane);
        c.fill(up.x1 + 2, y + 1, 0, w - 1, y + 1, 0, p.pane);
        c.fill(2, y + 1, d - 1, w - 1, y + 1, d - 1, p.pane);
        int door = up.z1 - 3;
        c.door(up.x1, y + 1, door, Blocks.IRON_DOOR, Direction.WEST);
        c.fill(up.x1, y + 3, door, up.x1, y + 3, door, frame);
        c.set(up.x1 - 1, y + 1, door, Blocks.STONE_PRESSURE_PLATE);
        c.set(up.x1 + 1, y + 1, door, Blocks.STONE_PRESSURE_PLATE);
        c.set(up.x1 + 1, y, door, frame);
        portal(b, 3);
        Industry.stairs(c, p, 4, 1, 0, y, 1, 1, false);
        for (int x : spread(up.x0 + 1, up.x1 - 1, 7)) {
            c.set(x, y, up.z1 - 1, light);
        }
        if (!furniture) {
            return;
        }
        // Oben schlafen und lesen
        BlockState bed = Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.WEST);
        int bedside = up.z1 - 3;
        c.set(up.x0 + 2, y + 1, bedside, bed);
        c.set(up.x0 + 1, y + 1, bedside, bed.setValue(BedBlock.PART, BedPart.HEAD));
        for (int z : new int[] {bedside - 1, bedside + 1}) {
            c.set(up.x0 + 1, y + 1, z, plate);
            c.set(up.x0 + 1, y + 2, z, Blocks.POTTED_AZALEA);
        }
        c.fill(up.x0 + 3, y + 1, bedside - 1, up.x0 + 4, y + 1, bedside + 1, p.carpet);
        c.fill(up.x1 - 1, y + 1, up.z0 + 1, up.x1 - 1, y + 2, up.z0 + 3, Blocks.BOOKSHELF);
        // Unten Werkbank, Theke und Sitzecke mit Blick nach draußen
        c.set(w - 2, 1, 2, Blocks.CRAFTING_TABLE);
        c.fill(w - 2, 1, 3, w - 2, 1, 5, plate);
        c.set(w - 2, 2, 5, Blocks.POTTED_AZALEA);
        for (int x = w - 6; x < w - 3; x++) {
            c.set(x, 1, 1, Canvas.stairs(p.trim.stairs(), Direction.NORTH));
        }
        c.fill(w - 6, 1, 2, w - 4, 1, 4, p.carpet);
        c.set(w - 5, 1, 3, plate);
        planter(4, d - 4);
    }

    // ---------------------------------------------------------------- Komplettwerk

    /** Baut ein anderes Gebäude auf ein eigenes Zeichenbrett und stellt es gedreht dazu. (x, z) ist die Mitte seiner Vorderkante. */
    private void wing(BuildKind kind, int width, int depth, int levels, Rotation turn, int x, int z) {
        Canvas part = new Canvas();
        Cleanroom room = new Cleanroom(part, p, width, depth, levels, seed);
        room.build(kind, false);
        int px = room.cx;
        int pz = room.d + 1;
        part.blocks.long2ObjectEntrySet().forEach(e -> {
            BlockPos pos = new BlockPos(BlockPos.getX(e.getLongKey()) - px, BlockPos.getY(e.getLongKey()), BlockPos.getZ(e.getLongKey()) - pz).rotate(turn).offset(x, 0, z);
            if (!e.getValue().isAir() || c.empty(pos.getX(), pos.getY(), pos.getZ()) || pos.getY() > 0) {
                c.blocks.put(pos.asLong(), Model.turn(e.getValue(), turn));
            }
        });
        for (Model.Pad pad : part.pads) {
            BlockPos a = pad.pos().offset(-px, 0, -pz).rotate(turn).offset(x, 0, z);
            BlockPos b = pad.pos().offset(pad.width() - 1 - px, 0, pad.depth() - 1 - pz).rotate(turn).offset(x, 0, z);
            c.pads.add(new Model.Pad(new BlockPos(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ())), Math.abs(a.getX() - b.getX()) + 1,
                    Math.abs(a.getZ() - b.getZ()) + 1, pad.height()));
        }
        for (long cell : part.cables) {
            BlockPos pos = BlockPos.of(cell);
            c.cables.add(pos.offset(-px, 0, -pz).rotate(turn).offset(x, 0, z).asLong());
        }
    }

    private void complex() {
        int s = w;
        int m = s / 2;
        // Platte mit Rand, darauf Straßen und Plätze
        c.fill(0, 0, 0, s - 1, 0, s - 1, tile);
        c.walls(0, 0, 0, s - 1, 0, s - 1, frame);
        c.walls(0, -1, 0, s - 1, -1, s - 1, plate);
        c.walls(1, -2, 1, s - 2, -2, s - 2, frame);
        for (int i = 8; i < s - 4; i += 8) {
            c.fill(i, 0, 1, i, 0, s - 2, frame);
            c.fill(1, 0, i, s - 2, 0, i, frame);
        }
        for (int x = 8; x < s - 4; x += 8) {
            for (int z = 8; z < s - 4; z += 8) {
                c.set(x, 0, z, light);
            }
        }
        for (int i = 4; i < s - 2; i += 8) {
            for (int[] cell : new int[][] {{i, 0}, {i, s - 1}, {0, i}, {s - 1, i}}) {
                c.set(cell[0], 0, cell[1], light);
            }
        }
        int near = m - 14;
        int far = m + 14;
        int level = (floors + 1) / 2;
        wing(BuildKind.CLEAN_POWER, 33, 27, floors, Rotation.NONE, m, near);
        wing(BuildKind.CLEAN_SMELTER, 27, 25, floors, Rotation.COUNTERCLOCKWISE_90, near, m + 2);
        wing(BuildKind.CLEAN_CHEMISTRY, 29, 23, level, Rotation.CLOCKWISE_90, far, m + 6);
        wing(BuildKind.CLEAN_DATACENTER, 31, 27, level, Rotation.CLOCKWISE_180, 17, m + 19);
        wing(BuildKind.CLEAN_CRAFTING, 25, 23, level, Rotation.CLOCKWISE_180, s - 16, m + 23);
        wing(BuildKind.CLEAN_LAB, 21, 19, 1, Rotation.NONE, 13, near - 9);
        wing(BuildKind.CLEAN_BIO, 17, 19, 1, Rotation.NONE, s - 11, near - 9);
        // Hauptkanal verbindet alle Häuser
        ducts(m, 0, near, m, m + 18);
        ducts(near, 0, m + 2, m, m + 2);
        ducts(m, 0, m + 6, far, m + 6);
        ducts(17, 0, m + 18, m, m + 18);
        ducts(17, 0, m + 18, 17, m + 19);
        ducts(far - 1, 0, m + 6, far - 1, m + 22);
        ducts(far - 1, 0, m + 22, s - 16, m + 22);
        ducts(s - 16, 0, m + 22, s - 16, m + 23);
        ducts(13, 0, near - 9, 13, near + 1);
        ducts(13, 0, near + 1, m, near + 1);
        ducts(s - 11, 0, near - 9, s - 11, near - 3);
        ducts(far + 4, 0, near - 3, s - 11, near - 3);
        ducts(far + 4, 0, near - 3, far + 4, near + 1);
        ducts(m, 0, near + 1, far + 4, near + 1);
        // Lichtmasten und Baumkübel an der Allee
        for (int side : new int[] {-1, 1}) {
            for (int z = m + 24; z < s - 3; z += 9) {
                mast(m + side * 6, z, 7);
                if (z + 4 < s - 2) {
                    planter(m + side * 6, z + 4);
                }
            }
            mast(m + side * 9, m - 4, 11);
            mast(m + side * 9, m + 11, 11);
            planter(m + side * 5, m - 4);
            planter(m + side * 5, m + 11);
        }
        // Tor
        c.fill(m - 6, 1, s - 2, m - 5, 8, s - 1, frame);
        c.fill(m + 5, 1, s - 2, m + 6, 8, s - 1, frame);
        c.fill(m - 6, 9, s - 2, m + 6, 10, s - 1, plate);
        c.fill(m - 6, 9, s - 1, m + 6, 9, s - 1, strip);
        c.fill(m - 5, 10, s - 2, m + 5, 10, s - 2, light);
        for (int i = 0; i < s; i++) {
            for (int[] cell : new int[][] {{i, 0}, {i, s - 1}, {0, i}, {s - 1, i}}) {
                if (c.empty(cell[0], 1, cell[1]) && !(cell[1] == s - 1 && Math.abs(i - m) < 5)) {
                    c.set(cell[0], 1, cell[1], p.pane);
                }
            }
        }
    }

    private void mast(int x, int z, int high) {
        c.set(x, 1, z, frame);
        c.fill(x, 2, z, x, high - 1, z, plate);
        c.set(x, high, z, light);
        c.set(x, high + 1, z, frame);
        c.set(x, high - 1, z, strip);
    }

    /** Weißer Kübel mit einem kleinen Baum. */
    private void planter(int x, int z) {
        c.fill(x - 1, 1, z - 1, x + 1, 1, z + 1, plate);
        c.set(x, 1, z, Blocks.DIRT);
        c.fill(x, 2, z, x, 4, z, Blocks.BIRCH_LOG);
        BlockState leaf = Canvas.leaves(Blocks.AZALEA_LEAVES);
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                c.soft(x + a, 4, z + b, leaf);
                if (a == 0 || b == 0) {
                    c.soft(x + a, 5, z + b, leaf);
                }
            }
        }
        c.soft(x, 6, z, leaf);
    }

    // ---------------------------------------------------------------- Halle der Weltmaschine

    private interface Round {
        BlockState at(int x, int z, int bay);
    }

    /**
     * Ein Ring aus einzelnen Blöcken. {@code bay} ist 0 auf einer Achse der 16 Rahmen und zählt sonst das Feld zwischen zwei Rahmen von 1 bis 16.
     */
    private void drum(int m, int y, double radius, double thick, Round block) {
        int r = (int) Math.ceil(radius);
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                double dist = Math.sqrt(x * x + z * z);
                if (dist > radius || dist <= radius - thick && inner(x, z, radius)) {
                    continue;
                }
                double turn = (Math.atan2(z, x) / (2 * Math.PI) + 1) * 16;
                double off = Math.abs(turn - Math.rint(turn)) * 2 * Math.PI * dist / 16;
                c.set(m + x, y, m + z, block.at(x, z, off < 0.75 ? 0 : 1 + Math.floorMod((int) Math.floor(turn), 16)));
            }
        }
    }

    private static boolean inner(int x, int z, double radius) {
        int a = Math.abs(x) + 1;
        int b = Math.abs(z) + 1;
        return a * a + z * z <= radius * radius && x * x + b * b <= radius * radius;
    }

    private void world() {
        int m = w / 2;
        int r = m - 2;
        int h = 19 + floors;
        double radius = r + 0.3;
        // Vier Türme an den Schrägen
        int side = (int) Math.round((r + 2) * 0.72);
        for (int x : new int[] {-side, side}) {
            for (int z : new int[] {-side, side}) {
                tank(m + x, m + z, 3.4, 0, h - 3, false);
            }
        }
        for (int y = 1; y <= h; y++) {
            c.disc(m, y, m, radius, Canvas.AIR);
        }
        c.disc(m, 0, m, radius + 1, frame.defaultBlockState());
        c.disc(m, 0, m, radius - 1, tile.defaultBlockState());
        drum(m, -1, radius, 1, (x, z, bay) -> plate.defaultBlockState());
        drum(m, -2, radius - 1, 1, (x, z, bay) -> frame.defaultBlockState());
        for (int y = 1; y <= h; y++) {
            int tier = y % 7;
            boolean band = tier == 0;
            drum(m, y, radius, 1, (x, z, bay) -> (bay == 0 ? frame : band ? strip : bay % 2 == 0 && tier > 1 && tier < 6 ? glass : plate).defaultBlockState());
            boolean belt = y == h || tier == 0;
            drum(m, y, radius + 1, 1, (x, z, bay) -> bay == 0 ? (belt ? strip : plate).defaultBlockState() : c.get(m + x, 1, m + z));
        }
        drum(m, 0, radius + 1, 1, (x, z, bay) -> (bay == 0 ? frame : (x * 5 + z * 3) % 7 == 0 ? light : frame).defaultBlockState());
        drum(m, h + 1, radius + 1, 2, (x, z, bay) -> frame.defaultBlockState());
        drum(m, h + 2, radius, 1, (x, z, bay) -> strip.defaultBlockState());
        // Glaskuppel mit Rippen
        int rise = r * 3 / 4;
        double last = radius;
        for (int i = 1; i <= rise; i++) {
            double now = Math.sqrt(1 - Math.pow((i - 1) / (double) rise, 2)) * (radius - 1);
            double next = i == rise ? -1 : Math.sqrt(1 - Math.pow(i / (double) rise, 2)) * (radius - 1);
            int level = i;
            drum(m, h + 1 + i + 1, now, Math.max(1, now - next), (x, z, bay) -> (bay == 0 ? level % 5 == 3 ? light : plate : level == rise ? plate : glass).defaultBlockState());
            last = now;
        }
        c.disc(m, h + rise + 3, m, Math.min(4.3, last), frame.defaultBlockState());
        c.disc(m, h + rise + 3, m, 2.3, light.defaultBlockState());
        antenna(m, h + rise + 4, m, 5);
        // Stellplätze unten: in der Mitte die Weltmaschine
        int loop = 9;
        pad(m - 7, m - 7, 15, 15, 0, h);
        for (int a = -loop; a <= loop; a++) {
            for (int[] cell : new int[][] {{a, -loop}, {a, loop}, {-loop, a}, {loop, a}}) {
                duct(m + cell[0], 0, m + cell[1]);
            }
        }
        ducts(m, 0, m + loop, m, m + r + 2);
        int up = 8;
        int edge = r - 7;
        // Galerie ringsum
        drum(m, up, radius - 1, r - 1 - edge, (x, z, bay) -> tile.defaultBlockState());
        for (int row = r - 7; row <= r - 7; row++) {
            padsAlongX(m - 7, m + 7, m - row, 3, 0, up - 3);
            padsAlongZ(m - row, m - 7, m + 7, 3, 0, up - 3);
            padsAlongZ(m + row - 2, m - 7, m + 7, 3, 0, up - 3);
        }
        padsAlongX(m - 5, m + 5, m - r + 2, 3, up, h - up);
        padsAlongZ(m - r + 2, m - 5, m + 5, 3, up, h - up);
        padsAlongZ(m + r - 4, m - 5, m + 5, 3, up, h - up);
        for (int y : new int[] {0, up}) {
            int line = y == 0 ? r - 4 : r - 5;
            for (int a = -8; a <= 8; a++) {
                for (int[] cell : new int[][] {{a, -line}, {-line, a}, {line, a}}) {
                    duct(m + cell[0], y, m + cell[1]);
                }
            }
        }
        for (int a = loop; a <= r - 4; a++) {
            duct(m + 8, 0, m - a);
            duct(m - a, 0, m - 8);
            duct(m + a, 0, m - 8);
        }
        for (int y = -1; y < up; y++) {
            c.cables.add(BlockPos.asLong(m + 8, y, m - r + 5));
            c.cables.add(BlockPos.asLong(m - r + 5, y, m - 8));
            c.cables.add(BlockPos.asLong(m + r - 5, y, m - 8));
        }
        drum(m, up, edge + 0.3, 1, (x, z, bay) -> frame.defaultBlockState());
        drum(m, up + 1, edge + 0.3, 1, (x, z, bay) -> p.pane.defaultBlockState());
        for (int i = 0; i < 16; i++) {
            double angle = (i + 0.5) * Math.PI / 8;
            c.set(m + (int) Math.round(Math.cos(angle) * (edge + 1.5)), up, m + (int) Math.round(Math.sin(angle) * (edge + 1.5)), light);
        }
        int start = m + r - 15;
        Industry.stairs(c, p, start, m + 11, 0, up, 1, 1, true);
        c.clear(start + 2, up + 1, m + 11, start + up, up + 3, m + 12);
        for (int x = -r; x <= r; x += 5) {
            for (int z = -r; z <= r; z += 5) {
                if (x * x + z * z < (r - 2) * (r - 2) && c.get(m + x, 0, m + z).is(tile) && c.empty(m + x, 1, m + z) && !c.cables.contains(BlockPos.asLong(m + x, -1, m + z))) {
                    c.set(m + x, 0, m + z, light);
                }
            }
        }
        // Eingang
        c.clear(m - 3, 1, m + r - 2, m + 3, 5, m + r - 2);
        portal(new Box(m - 5, 0, m + 5, m + r - 1, 0, h), 5);
    }
}
