package io.github.stanis360.leviathan.body;

import io.github.stanis360.leviathan.body.Part.Move;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Formt die Körper aus Würfeln. Läuft ohne Minecraft, damit Server und Spieler genau dasselbe bekommen. */
final class BodyBuilder {
    private static final int SEGMENT_LENGTH = 6;

    private final Species species;
    private final Random random;
    private final int length;
    private final double radius;
    /** Rumpf, wird am Ende in Abschnitte zerteilt. */
    private final Map<Integer, Mat> trunk = new LinkedHashMap<>();
    private final List<Part> parts = new ArrayList<>();
    private final List<int[]> nodes = new ArrayList<>();
    private int segments;
    private double headZ;
    private double tailZ;
    private float collarY;
    private float collarZ;

    BodyBuilder(Species species) {
        this.species = species;
        random = new Random(77L * species.ordinal() + 5);
        length = species.length;
        radius = species.radius;
        headZ = length / 2.0;
        tailZ = -length / 2.0;
    }

    Body build() {
        switch (species.form) {
            case FISH -> fish();
            case WHALE -> whale();
            case RAY -> ray();
            case TURTLE -> turtle();
            case SERPENT -> serpent();
            case JELLY -> jelly();
            case NAUTILUS -> nautilus();
            case ANGLER -> angler();
        }
        return finish();
    }

    // ---------------------------------------------------------------- Werkzeug

    private static int r(double v) {
        return (int) Math.round(v);
    }

    private void put(Map<Integer, Mat> to, double x, double y, double z, Mat mat) {
        to.put(Part.pack(r(x), r(y), r(z)), mat);
    }

    private void put(double x, double y, double z, Mat mat) {
        put(trunk, x, y, z, mat);
    }

    private boolean solid(int x, int y, int z) {
        return trunk.containsKey(Part.pack(x, y, z));
    }

    /** Legt die Wirbelsäule an. Danach gehören die ersten Teile zum Rumpf. */
    private void spine() {
        segments = Math.max(3, r((headZ - tailZ) / SEGMENT_LENGTH));
        for (int i = 0; i < segments; i++) {
            double z = headZ - (i + 0.5) * (headZ - tailZ) / segments;
            parts.add(new Part(-1, 0, 0, z, Move.SPINE, (headZ - z) / (headZ - tailZ), 1, 0));
        }
    }

    private int segmentAt(double z) {
        return Math.clamp((int) ((headZ - z) / (headZ - tailZ) * segments), 0, segments - 1);
    }

    private Part part(int parent, double x, double y, double z, Move move, double side, double amount, double phase) {
        Part part = new Part(parent, x, y, z, move, side, amount, phase);
        parts.add(part);
        return part;
    }

    private Part fin(double x, double y, double z, Move move, double side, double amount, double phase) {
        return part(segmentAt(z), x, y, z, move, side, amount, phase);
    }

    /** Ein Querschnitt des Rumpfs als Ellipse, Farben von oben nach unten: dunkel, Haut, Bauch. */
    private void slice(int z, double cy, double rx, double ry, double belly, double dark, double sparkle) {
        for (int x = -r(rx) - 1; x <= r(rx) + 1; x++) {
            for (int b = -r(ry) - 1; b <= r(ry) + 1; b++) {
                double q = Math.hypot(x / (rx + 0.35), b / (ry + 0.35));
                if (q > 1) {
                    continue;
                }
                double h = b / Math.max(1, ry);
                // Unregelmäßiger Übergang zwischen den Farben, damit es nicht wie angestrichen aussieht.
                double wobble = Math.sin(z * 0.9 + x * 0.7) * 0.07;
                Mat mat = h < belly + wobble ? Mat.BELLY : h > dark + wobble ? Mat.DARK : Mat.SKIN;
                if (mat == Mat.SKIN && h < 0.3 && random.nextDouble() < sparkle && q > 0.8) {
                    mat = Mat.GLOW;
                }
                put(x, cy + b, z, mat);
            }
        }
    }

    /** Auge auf der äußersten Haut, bei großen Tieren mehrere Würfel groß. */
    private void eyes(int z, int y, int size) {
        for (int side = -1; side <= 1; side += 2) {
            for (int dz = 0; dz < size; dz++) {
                for (int dy = 0; dy < size; dy++) {
                    int x = outermost(y + dy, z + dz);
                    if (x < 0) {
                        continue;
                    }
                    boolean pupil = size == 1 ? false : size == 2 ? dz == 1 && dy == 0 : dz >= 1 && dz <= size - 2 + (size == 3 ? 0 : 1) && dy >= 1 && dy <= size - 2;
                    put(side * x, y + dy, z + dz, pupil ? Mat.PUPIL : Mat.EYE);
                    if (size >= 3) {
                        put(side * (x + 1), y + dy, z + dz, pupil ? Mat.PUPIL : Mat.EYE);
                    }
                }
            }
            if (size >= 3) {
                for (int dz = -1; dz <= size; dz++) {
                    int x = outermost(y + size, z + dz);
                    if (x >= 0) {
                        put(side * (x + 1), y + size, z + dz, Mat.DARK);
                    }
                }
            }
        }
    }

    private int outermost(int y, int z) {
        for (int x = 40; x >= 0; x--) {
            if (solid(x, y, z)) {
                return x;
            }
        }
        return -1;
    }

    private int topAt(int x, int z) {
        for (int y = 60; y >= -60; y--) {
            if (solid(x, y, z)) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }

    private interface Region {
        /** 0 = nichts, 1 = Mitte des Rückens. */
        double at(int x, int z);
    }

    /** Legt Gestein und Erze auf den Rücken. */
    private void load(Region region, double density, int maxHeight) {
        Map<Long, Integer> tops = new HashMap<>();
        for (int z = r(tailZ) - 2; z <= r(headZ) + 2; z++) {
            for (int x = -40; x <= 40; x++) {
                if (region.at(x, z) > 0) {
                    int top = topAt(x, z);
                    if (top != Integer.MIN_VALUE) {
                        tops.put((long) x << 32 | z & 0xFFFFFFFFL, top);
                    }
                }
            }
        }
        List<Long> order = new ArrayList<>(tops.keySet());
        Collections.sort(order);
        boolean large = radius > 7;
        for (long key : order) {
            int x = (int) (key >> 32);
            int z = (int) key;
            int top = tops.get(key);
            double middle = region.at(x, z);
            double hills = Math.sin(x * 0.8 + z * 0.35) + Math.sin(z * 0.55 - x * 0.3);
            int height = middle < 0.2 ? (random.nextDouble() < 0.5 ? 1 : 0) : 1 + (hills > 0.5 ? 1 : 0) + (large && middle > 0.6 && hills > 1.1 ? 1 : 0);
            height = Math.min(height, maxHeight);
            for (int k = 1; k <= height; k++) {
                put(x, top + k, z, k == height && random.nextDouble() < 0.45 ? Mat.OVERGROWTH : random.nextDouble() < 0.4 ? Mat.CRUST_ALT : Mat.CRUST);
            }
            if (height == 0) {
                continue;
            }
            double roll = random.nextDouble();
            if (roll < density) {
                // Erz sitzt manchmal auf, manchmal halb im Gestein.
                nodes.add(new int[] {x, top + height + (random.nextDouble() < 0.6 ? 1 : 0), z});
            } else if (large && roll < density + 0.035 && middle > 0.25) {
                int tall = 2 + random.nextInt(2 + r(radius / 4));
                for (int k = 1; k <= tall; k++) {
                    put(x, top + height + k, z, Mat.CRYSTAL);
                }
            } else if (roll < density + 0.05) {
                put(x, top + height + 1, z, Mat.GLOW);
            }
        }
    }

    private void tree(int x, int z, int trunkHeight, int crown) {
        int y = topAt(x, z);
        if (y == Integer.MIN_VALUE) {
            return;
        }
        for (int k = 1; k <= trunkHeight; k++) {
            put(x, y + k, z, Mat.LOG);
        }
        for (int a = -crown; a <= crown; a++) {
            for (int b = -crown; b <= crown; b++) {
                for (int c = -1; c <= crown; c++) {
                    if (a * a + b * b + c * c * 1.6 < crown * crown + 0.8 && random.nextDouble() < 0.93) {
                        int p = Part.pack(x + a, y + trunkHeight + c, z + b);
                        trunk.putIfAbsent(p, Mat.LEAVES);
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- Formen

    private void fish() {
        spine();
        for (int z = r(tailZ); z <= r(headZ); z++) {
            double u = (headZ - z) / length;
            double p = Math.sqrt(Math.min(1, (u + 0.02) / 0.28)) * Math.pow(1 - Math.max(0, (u - 0.32) / 0.68), 0.8);
            slice(z, 0, radius * 0.62 * p + 0.4, radius * p + 0.5, -0.4, 0.5, 0.07);
        }
        eyes(r(headZ - length * 0.17), 1, 2);
        // Maul
        put(0, -1, headZ + 1, Mat.BELLY);
        put(0, 0, headZ + 1, Mat.SKIN);
        tailFan(tailZ, radius * 1.15, Mat.DARK);
        for (int side = -1; side <= 1; side += 2) {
            Part fin = fin(side * radius * 0.55, -radius * 0.25, headZ - length * 0.36, Move.PADDLE, side, 0.35, 0);
            for (int i = 0; i < r(radius); i++) {
                for (int a = 0; a <= r(radius * 0.7) - i / 2; a++) {
                    put(fin.voxels, side * (radius * 0.6 + i), -radius * 0.25 - i * 0.35, headZ - length * 0.36 - a - i * 0.6, a == 0 ? Mat.SKIN : Mat.DARK);
                }
            }
        }
        load((x, z) -> {
            double u = (headZ - z) / length;
            return u < 0.24 || u > 0.78 ? 0 : 1 - Math.abs(x) / (radius * 0.5);
        }, 0.62, 2);
        collarZ = (float) (headZ - length * 0.25);
        collarY = (float) (-radius * 0.5);
    }

    /** Senkrechte Schwanzflosse, in der Mitte eingekerbt. */
    private void tailFan(double z, double size, Mat mat) {
        Part tail = fin(0, 0, z, Move.FAN, 1, 0.35, 0);
        for (int y = -r(size); y <= r(size); y++) {
            double k = Math.abs(y) / size;
            int from = r(1 + k * size * 0.55);
            int to = r(size * 0.55 + k * size * 0.75);
            for (int a = -1; a <= to; a++) {
                if (a >= from - r(size * 0.5) || a < 1) {
                    put(tail.voxels, 0, y, z - a, a >= to - 1 ? Mat.GLOW : k > 0.6 ? Mat.DARK : mat == Mat.DARK && a < 2 ? Mat.SKIN : mat);
                }
            }
        }
    }

    private void whale() {
        spine();
        for (int z = r(tailZ); z <= r(headZ); z++) {
            double u = (headZ - z) / length;
            double p = Math.sqrt(Math.min(1, (u + 0.03) / 0.18)) * Math.pow(1 - Math.max(0, (u - 0.36) / 0.64), 0.9);
            slice(z, -u * u * radius * 0.1, radius * p + 0.6, radius * 0.8 * p + 0.6, -0.3, 0.55, 0.045);
        }
        // Maullinie: ein dunkler Strich zwischen Haut und Bauch
        for (int z = r(headZ - length * 0.15); z <= r(headZ) + 1; z++) {
            int y = r(-radius * 0.26);
            int x = outermost(y, z);
            for (int side = -1; side <= 1 && x >= 0; side += 2) {
                put(side * x, y, z, Mat.PUPIL);
            }
        }
        int nose = r(headZ);
        for (int x = -r(radius * 0.45); x <= r(radius * 0.45); x++) {
            if (solid(x, r(-radius * 0.26), nose)) {
                put(x, -radius * 0.26, nose, Mat.PUPIL);
            }
        }
        eyes(r(headZ - length * 0.2), r(-radius * 0.12), radius > 7 ? 3 : 2);
        // Kehlfurchen
        for (int z = r(headZ - length * 0.42); z <= r(headZ) - 1; z++) {
            for (int x = -r(radius); x <= r(radius); x++) {
                if (Math.floorMod(x, 3) != 0) {
                    continue;
                }
                for (int y = -r(radius) - 2; y < 0; y++) {
                    if (solid(x, y, z)) {
                        if (trunk.get(Part.pack(x, y, z)) == Mat.BELLY) {
                            put(x, y, z, Mat.SKIN);
                        }
                        break;
                    }
                }
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            double fz = headZ - length * 0.33;
            Part fin = fin(side * radius * 0.85, -radius * 0.35, fz, Move.PADDLE, side, 0.3, 0.4);
            int reach = r(radius * 1.35);
            for (int i = -1; i < reach; i++) {
                int chord = Math.max(2, r(radius * 0.8 * (1 - i / (radius * 1.7))));
                for (int a = 0; a < chord; a++) {
                    put(fin.voxels, side * (radius * 0.85 + i), -radius * 0.35 - i * 0.3, fz - a - i * 0.5,
                            a == 0 ? Mat.DARK : i > reach - 3 ? Mat.GLOW : Mat.SKIN);
                    put(fin.voxels, side * (radius * 0.85 + i), -radius * 0.35 - i * 0.3 - 1, fz - a - i * 0.5, Mat.BELLY);
                }
            }
        }
        // Fluke
        Part fluke = fin(0, 0, tailZ + 1, Move.NOD, 1, 0.3, 0);
        int reach = r(radius * 1.25);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < reach; i++) {
                int chord = Math.max(2, r(reach * 0.55 * (1 - (double) i / reach) + 1));
                for (int a = 0; a < chord; a++) {
                    put(fluke.voxels, side * i, -radius * 0.1 + i * 0.12, tailZ - a - i * 0.5 + 1, a == chord - 1 || i > reach - 3 ? Mat.GLOW : a == 0 ? Mat.DARK : Mat.SKIN);
                }
            }
        }
        load((x, z) -> {
            double u = (headZ - z) / length;
            double wide = radius * 0.72 * (1 - 0.65 * Math.max(0, u - 0.42) / 0.5);
            return u < 0.16 || u > 0.8 ? 0 : 1 - Math.abs(x) / wide;
        }, 0.36, 3);
        if (species.ground == Species.Ground.GARDEN) {
            for (int i = 0; i < 6; i++) {
                tree(random.nextInt(r(radius)) - r(radius / 2), r(headZ - length * (0.24 + i * 0.09)), 3 + random.nextInt(3), 2 + random.nextInt(2));
            }
        }
        collarZ = (float) (headZ - length * 0.27);
        collarY = (float) (-radius * 0.5);
    }

    private void ray() {
        double disc = 0.56;
        spine();
        for (int z = r(tailZ); z <= r(headZ); z++) {
            double u = (headZ - z) / length;
            if (u < disc) {
                double p = Math.sin(Math.PI * Math.min(1, (u / disc) * 0.86 + 0.14));
                slice(z, 0, radius * (0.45 + 0.6 * p), radius * 0.42 * (0.35 + 0.65 * p) + 0.3, -0.2, 0.75, 0.05);
            } else {
                double p = 1 - (u - disc) / (1 - disc);
                slice(z, 0, 1.6 * p * p + 0.1, 1.1 * p + 0.1, -2, 0.2, 0);
                if (r(z) % 4 == 0) {
                    put(0, r(1.1 * p) + 1, z, Mat.GLOW);
                }
            }
        }
        eyes(r(headZ - length * 0.1), 0, radius > 7 ? 2 : 1);
        double span = radius * 2.9;
        for (int side = -1; side <= 1; side += 2) {
            // Kopflappen
            for (int k = 0; k < r(radius * 0.7); k++) {
                put(side * (radius * 0.45), -0.2, headZ + k, k > radius * 0.7 - 2 ? Mat.GLOW : Mat.DARK);
                put(side * (radius * 0.45 + 1), 0, headZ + k - 1, Mat.SKIN);
            }
            int inner = segmentAt(headZ - length * disc * 0.45);
            Part first = part(inner, side * radius * 0.9, 0, 0, Move.FLAP, side, 0.24, 0);
            int firstIndex = parts.size() - 1;
            double split = radius * 1.75;
            Part second = part(firstIndex, side * split, 0, 0, Move.FLAP, side, 0.34, 0.9);
            for (int i = r(radius * 0.75); i <= r(span); i++) {
                double k = (i - radius * 0.75) / (span - radius * 0.75);
                double front = headZ - length * disc * (0.12 + 0.62 * k * k);
                double chord = length * disc * 0.8 * Math.pow(1 - k, 0.85) + 1;
                Part target = i < split ? first : second;
                for (int a = 0; a < chord; a++) {
                    boolean edge = a == 0 || a >= chord - 1;
                    boolean spot = !edge && Math.floorMod(i * 7 + a * 5, 23) == 0;
                    put(target.voxels, side * i, 0, front - a, spot || k > 0.93 ? Mat.GLOW : edge || k > 0.7 ? Mat.DARK : Mat.SKIN);
                    if (k < 0.85) {
                        put(target.voxels, side * i, -1, front - a, Mat.BELLY);
                    }
                }
            }
        }
        load((x, z) -> {
            double u = (headZ - z) / length;
            return u < 0.13 || u > disc - 0.06 ? 0 : 1 - Math.abs(x) / (radius * 0.95);
        }, 0.5, 2);
        collarZ = (float) (headZ - length * 0.1);
        collarY = (float) (-radius * 0.3);
    }

    private void turtle() {
        double rx = radius;
        double rz = radius * 1.18;
        headZ = rz + radius * 0.75;
        tailZ = -rz - 2;
        segments = 1;
        parts.add(new Part(-1, 0, 0, 0, Move.STILL, 0, 0, 0));
        for (int x = -r(rx) - 1; x <= r(rx) + 1; x++) {
            for (int z = -r(rz) - 1; z <= r(rz) + 1; z++) {
                double q = Math.hypot(x / (rx + 0.3), z / (rz + 0.3));
                if (q > 1) {
                    continue;
                }
                int dome = r(radius * 0.62 * Math.sqrt(Math.max(0, 1 - q * q)));
                int plate = r(radius * 0.24 * Math.sqrt(Math.max(0, 1 - q * q)));
                for (int y = -plate - 1; y <= dome; y++) {
                    boolean rim = q > 0.86;
                    // Sechseckige Schilde durch dunkle Fugen
                    boolean seam = Math.floorMod(x + (Math.floorDiv(z, 5) & 1) * 3, 6) == 0 || Math.floorMod(z, 5) == 0;
                    put(x, y, z, y < 0 ? Mat.BELLY : y == 0 && rim ? Mat.DARK : seam ? Mat.DARK : Mat.SKIN);
                    if (rim && y == 0 && Math.floorMod(x * 3 + z * 5, 11) == 0) {
                        put(x, y, z, Mat.GLOW);
                    }
                }
            }
        }
        // Kopf und Hals
        double hr = radius * 0.34;
        Part head = part(0, 0, -hr * 0.2, rz * 0.9, Move.NOD, 1, 0.09, 1.2);
        for (int z = r(rz * 0.75); z <= r(rz + hr * 2.6); z++) {
            double k = (z - rz) / (hr * 2.6);
            double p = z < rz + hr * 0.7 ? 0.68 : 0.72 + 0.4 * Math.sin(Math.PI * Math.min(1, (k - 0.25) / 0.85 + 0.12));
            for (int x = -r(hr) - 1; x <= r(hr) + 1; x++) {
                for (int y = -r(hr) - 1; y <= r(hr) + 1; y++) {
                    if (Math.hypot(x, y) <= hr * p + 0.35) {
                        put(head.voxels, x, y, z, y < -hr * 0.3 ? Mat.BELLY : y > hr * 0.6 * p ? Mat.DARK : Mat.SKIN);
                    }
                }
            }
        }
        int ez = r(rz + hr * 1.7);
        int size = radius > 9 ? 2 : 1;
        for (int side = -1; side <= 1; side += 2) {
            for (int dz = 0; dz < size + 1; dz++) {
                for (int dy = 0; dy < size; dy++) {
                    int x = 20;
                    while (x > 0 && !head.voxels.containsKey(Part.pack(x, dy, ez + dz))) {
                        x--;
                    }
                    put(head.voxels, side * x, dy, ez + dz, dz == size ? Mat.PUPIL : Mat.EYE);
                }
            }
        }
        // Flossen
        for (int side = -1; side <= 1; side += 2) {
            for (int pair = 0; pair < 2; pair++) {
                double fz = pair == 0 ? rz * 0.6 : -rz * 0.66;
                double long_ = radius * (pair == 0 ? 1.25 : 0.65);
                Part fin = part(0, side * rx * 0.8, -1, fz, Move.PADDLE, side, pair == 0 ? 0.5 : 0.28, pair * 1.7);
                for (int i = -1; i < r(long_); i++) {
                    double k = i / long_;
                    int chord = Math.max(2, r(radius * (pair == 0 ? 0.52 : 0.42) * (1 - k * 0.65)));
                    for (int a = 0; a < chord; a++) {
                        double x = side * (rx * 0.8 + i);
                        double z = fz - i * (pair == 0 ? 0.45 : 0.7) - a + chord / 2.0;
                        put(fin.voxels, x, -1, z, k > 0.88 ? Mat.GLOW : a == 0 ? Mat.DARK : Mat.SKIN);
                        put(fin.voxels, x, -2, z, Mat.BELLY);
                    }
                }
            }
        }
        for (int k = 0; k < r(radius * 0.45); k++) {
            put(0, -1, -rz - k, Mat.SKIN);
        }
        load((x, z) -> 0.86 - Math.hypot(x / rx, z / rz), 0.42, 3);
        if (species.ground == Species.Ground.GARDEN) {
            for (int i = 0; i < 11; i++) {
                double a = i * 2.4;
                double d = radius * (0.2 + 0.055 * i);
                tree(r(Math.cos(a) * d), r(Math.sin(a) * d), 3 + random.nextInt(4), 2 + random.nextInt(3));
            }
        }
        collarZ = (float) (rz + hr * 0.4);
        collarY = (float) (-hr * 0.7);
    }

    private void serpent() {
        spine();
        double headLength = radius * 3.4;
        for (int z = r(tailZ); z <= r(headZ - headLength * 0.8); z++) {
            double u = (headZ - z) / length;
            double p = Math.pow(1 - Math.max(0, (u - 0.3) / 0.72), 0.75) * (0.82 + 0.18 * Math.min(1, Math.max(0, u - 0.05) / 0.15));
            slice(z, 0, radius * p, radius * p, -0.35, 0.5, 0.03);
            if (Math.floorMod(z, 6) == 0) {
                // leuchtende Seitenlinie
                int x = outermost(0, z);
                put(x, 0, z, Mat.GLOW);
                put(-x, 0, z, Mat.GLOW);
            }
        }
        // Kopf: breiter Schädel, davor eine deutlich schmalere Schnauze, dazu Hörner und ein beweglicher Unterkiefer
        double from = headZ - headLength;
        int lip = r(-radius * 0.2);
        int brow = r(from + headLength * 0.46);
        for (int z = r(from); z <= r(headZ); z++) {
            double k = (z - from) / headLength;
            double end = Math.sqrt(Math.max(0, 1 - Math.pow(Math.max(0, (k - 0.82) / 0.2), 2)));
            double wide = z <= brow ? radius * (0.95 + 0.25 * Math.sin(Math.PI * Math.min(1, k / 0.5))) : radius * (0.84 - 0.42 * (k - 0.46)) * (0.55 + 0.45 * end);
            double high = z <= brow ? radius * (0.95 + 0.15 * k) : radius * (0.66 - 0.4 * (k - 0.46)) * (0.5 + 0.5 * end);
            for (int x = -r(wide); x <= r(wide); x++) {
                for (int y = lip; y <= r(high); y++) {
                    if (Math.hypot(x / (wide + 0.4), Math.max(0, y) / (high + 0.4)) <= 1) {
                        boolean inside = y == lip && Math.abs(x) < r(wide);
                        put(x, y, z, inside ? Mat.PUPIL : y >= r(high) - 1 && Math.abs(x) < wide * 0.6 ? Mat.DARK : Mat.SKIN);
                    }
                }
            }
        }
        // Nüstern
        for (int side = -1; side <= 1; side += 2) {
            int nz = r(headZ - radius * 0.35);
            int ny = topAt(r(radius * 0.32), nz);
            put(side * radius * 0.32, ny + 1, nz, Mat.DARK);
            put(side * radius * 0.32, ny, nz + 1, Mat.GLOW);
        }
        eyes(brow - (radius > 4.5 ? 2 : 1), r(radius * 0.22), radius > 4.5 ? 3 : 2);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < r(radius * 1.9); i++) {
                put(side * (radius * 0.7 + i * 0.22), radius * 0.9 + i * 0.42, from + radius * 0.8 - i * 0.85, i > radius * 1.3 ? Mat.GLOW : Mat.TOOTH);
                put(side * (radius * 0.7 + i * 0.22), radius * 0.9 + i * 0.42, from + radius * 0.8 - i * 0.85 - 1, i > radius * 1.3 ? Mat.GLOW : Mat.TOOTH);
            }
            for (int i = 1; i < r(headLength * 0.5); i += 2) {
                int x = outermost(lip, r(headZ - i));
                put(side * x, lip - 1, headZ - i, Mat.TOOTH);
                if (i == 1 && radius > 4.5) {
                    put(side * x, lip - 2, headZ - i, Mat.TOOTH);
                }
            }
            // Bartfäden
            Part beard = fin(side * radius * 0.5, 0, headZ - 1, Move.SWAY, side, 0.2, side);
            for (int i = 0; i < r(radius * 2.4); i++) {
                put(beard.voxels, side * (radius * 0.6 + i * 0.55), -i * 0.25, headZ - 1 - i * 0.7, i > radius * 1.5 ? Mat.GLOW : Mat.DARK);
            }
            // Brustflossen
            double fz = headZ - length * 0.24;
            Part fin = fin(side * radius * 0.8, 0, fz, Move.PADDLE, side, 0.35, 0.5);
            int reach = r(radius * 2.1);
            for (int i = 0; i < reach; i++) {
                for (int a = 0; a < Math.max(2, radius * 1.5 * (1 - (double) i / reach)); a++) {
                    put(fin.voxels, side * (radius * 0.8 + i), i * 0.2, fz - a - i * 0.6, a == 0 ? Mat.TOOTH : i > reach - 3 ? Mat.GLOW : Mat.DARK);
                }
            }
        }
        Part jaw = fin(0, lip - 1, from + headLength * 0.2, Move.NOD, 1, 0.07, 0.3);
        for (int z = r(from + headLength * 0.12); z <= r(headZ - 1); z++) {
            double k = (z - from) / headLength;
            double wide = radius * (k < 0.46 ? 0.8 : 0.72 - 0.5 * (k - 0.46));
            for (int x = -r(wide); x <= r(wide); x++) {
                boolean edge = Math.abs(x) == r(wide);
                put(jaw.voxels, x, lip - 2, z, edge ? Mat.SKIN : Mat.PUPIL);
                if (!edge || k < 0.6) {
                    put(jaw.voxels, x, lip - 3, z, Mat.BELLY);
                }
            }
        }
        // Schwanzquaste
        Part tail = fin(0, 0, tailZ + 1, Move.FAN, 1, 0.4, 0);
        int size = r(radius * 1.7);
        for (int y = -size; y <= size; y++) {
            for (int a = 0; a < size * 1.5 - Math.abs(y) * 1.1 + 1; a++) {
                put(tail.voxels, 0, y, tailZ - a - Math.abs(y) * 0.6 + 1, a > size * 1.5 - Math.abs(y) * 1.1 - 2 ? Mat.GLOW : Mat.DARK);
            }
        }
        load((x, z) -> {
            double u = (headZ - z) / length;
            return u < headLength / length + 0.02 || u > 0.86 ? 0 : 1 - Math.abs(x) / (radius * 0.95 * (1 - 0.6 * Math.max(0, u - 0.4)));
        }, 0.44, 2);
        // Rückenstacheln
        for (int z = r(tailZ + length * 0.14); z < from; z += 5) {
            int top = topAt(0, z);
            int tall = r(radius * 0.7) + 1;
            for (int k = 1; k <= tall; k++) {
                int depth = Math.max(1, (tall - k) / 2 + 1);
                for (int a = 0; a < depth; a++) {
                    int zz = z - a - k / 2;
                    int yy = top + k;
                    if (nodes.stream().noneMatch(n -> n[0] == 0 && n[1] == yy && n[2] == zz)) {
                        put(0, yy, zz, k == tall ? Mat.GLOW : Mat.TOOTH);
                    }
                }
            }
        }
        collarZ = (float) (from - 1);
        collarY = (float) (-radius * 0.7);
    }

    private void jelly() {
        segments = 1;
        headZ = radius + 1;
        tailZ = -radius - 1;
        parts.add(new Part(-1, 0, 0, 0, Move.PULSE, 0, 1, 0));
        for (int y = -2; y <= r(radius * 0.85); y++) {
            double k = Math.max(0, y) / (radius * 0.85);
            double ring = radius * Math.sqrt(Math.max(0, 1 - k * k)) + (y < 0 ? 0.6 : 0.3);
            for (int x = -r(ring); x <= r(ring); x++) {
                for (int z = -r(ring); z <= r(ring); z++) {
                    double q = Math.hypot(x, z);
                    if (q > ring) {
                        continue;
                    }
                    double angle = Math.atan2(z, x);
                    boolean outer = q > ring - 1.6 || y > radius * 0.85 - 2;
                    if (outer) {
                        boolean stripe = Math.cos(angle * 8) > 0.72;
                        put(x, y, z, y == -2 ? (Math.floorMod(r(angle * radius), 2) == 0 ? Mat.GLOW : Mat.DARK) : stripe ? Mat.DARK : Mat.SKIN);
                    } else if (y == 0) {
                        put(x, y, z, q < ring * 0.45 ? Mat.GLOW : Mat.BELLY);
                    }
                }
            }
        }
        int count = radius > 9 ? 12 : 8;
        for (int i = 0; i < count; i++) {
            double a = i * 2 * Math.PI / count + 0.2;
            tentacle(Math.cos(a) * radius * 0.86, Math.sin(a) * radius * 0.86, -2, radius * (1.5 + 0.35 * (i % 3)), 1, i % 2 == 0 ? Mat.SKIN : Mat.DARK, i);
        }
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + 0.6;
            tentacle(Math.cos(a) * radius * 0.28, Math.sin(a) * radius * 0.28, -1, radius * 1.1, radius > 9 ? 3 : 2, Mat.BELLY, i * 1.7);
        }
        // Zwei Augen, damit man weiß, wen man vor sich hat.
        for (int side = -1; side <= 1; side += 2) {
            int size = radius > 9 ? 2 : 1;
            for (int dx = 0; dx < size; dx++) {
                for (int dy = 0; dy < size + 1; dy++) {
                    int x = side * (r(radius * 0.36) + dx);
                    int z = r(radius) + 2;
                    while (z > 0 && !solid(x, 1 + dy, z)) {
                        z--;
                    }
                    put(x, 1 + dy, z, Mat.EYE);
                }
            }
        }
        load((x, z) -> 0.8 - Math.hypot(x, z) / radius, 0.46, 2);
        collarZ = (float) (radius * 0.9);
        collarY = -1;
    }

    private void tentacle(double x, double z, double y, double long_, int thick, Mat mat, double phase) {
        int parent = 0;
        int pieces = 4;
        int piece = Math.max(2, r(long_ / pieces));
        for (int k = 0; k < pieces; k++) {
            Part part = part(parent, x, y - k * piece, z, Move.SWAY, 1, 0.14, phase + k * 0.8);
            parent = parts.size() - 1;
            for (int i = 0; i <= piece; i++) {
                int wide = Math.max(1, thick - (k == pieces - 1 ? 1 : 0));
                for (int a = 0; a < wide; a++) {
                    // Die dicken Arme sind Bänder, abwechselnd gedreht.
                    boolean turn = (i + k) % 4 < 2;
                    put(part.voxels, x + (turn ? a : 0), y - k * piece - i, z + (turn ? 0 : a), k == pieces - 1 && i > piece - 2 ? Mat.GLOW : mat);
                }
            }
        }
    }

    private void nautilus() {
        segments = 1;
        parts.add(new Part(-1, 0, 0, 0, Move.STILL, 0, 0, 0));
        // Spirale von innen nach außen, die Öffnung zeigt nach vorn unten.
        double turns = 2.15 * 2 * Math.PI;
        double end = -0.5;
        for (double a = 0; a <= turns; a += 0.02) {
            double k = a / turns;
            double path = radius * 0.62 * Math.pow(k, 1.35);
            double tube = radius * (0.08 + 0.4 * Math.pow(k, 1.2));
            double angle = end + (turns - a);
            double cy = Math.sin(angle) * path;
            double cz = Math.cos(angle) * path;
            boolean stripe = Math.floorMod(r(a * 5.2), 4) == 0;
            for (int x = -r(tube); x <= r(tube); x++) {
                for (int y = -r(tube) - 1; y <= r(tube) + 1; y++) {
                    for (int z = -r(tube) - 1; z <= r(tube) + 1; z++) {
                        double q = Math.sqrt(x * x * 1.25 + y * y + z * z);
                        if (q <= tube + 0.2 && q > tube - 1.5) {
                            put(x, cy + y, cz + z, stripe ? Mat.SHELL_ALT : Mat.SHELL);
                        }
                    }
                }
            }
        }
        double tube = radius * 0.48;
        double hy = Math.sin(end) * radius * 0.62;
        double hz = Math.cos(end) * radius * 0.62;
        // Vorn ist das Gehäuse offen, dort schaut der Kopf heraus.
        trunk.keySet().removeIf(p -> Part.z(p) > hz + tube * 0.2 && Part.y(p) < hy + tube * 0.85);
        Part head = part(0, 0, hy, hz, Move.NOD, 1, 0.06, 0);
        for (int x = -r(tube); x <= r(tube); x++) {
            for (int y = -r(tube) - 1; y <= r(tube); y++) {
                for (int z = 0; z <= r(tube * 1.35); z++) {
                    double q = Math.sqrt(x * x * 1.35 + y * y + z * z * 0.62);
                    if (q <= tube * 0.92) {
                        put(head.voxels, x, hy + y, hz + z, y > tube * 0.45 ? Mat.DARK : y < -tube * 0.4 ? Mat.BELLY : Mat.SKIN);
                    }
                }
            }
        }
        int headIndex = parts.size() - 1;
        int size = radius > 14 ? 3 : 2;
        for (int side = -1; side <= 1; side += 2) {
            for (int dz = 0; dz < size; dz++) {
                for (int dy = 0; dy < size; dy++) {
                    int y = r(hy) + dy;
                    int z = r(hz + tube * 0.42) + dz;
                    int x = 30;
                    while (x > 0 && !head.voxels.containsKey(Part.pack(x, y, z))) {
                        x--;
                    }
                    boolean pupil = size == 3 ? dz == 1 && dy == 1 : dz == 1 && dy == 0;
                    put(head.voxels, side * x, y, z, pupil ? Mat.PUPIL : Mat.EYE);
                    put(head.voxels, side * (x + 1), y, z, pupil ? Mat.PUPIL : Mat.EYE);
                }
            }
        }
        for (int i = 0; i < 9; i++) {
            double a = i * 2 * Math.PI / 9;
            double sx = Math.cos(a) * tube * 0.5;
            double sy = hy - tube * 0.15 + Math.sin(a) * tube * 0.4;
            double sz = hz + tube * 0.95;
            int parent = headIndex;
            int piece = Math.max(2, r(radius * 0.26));
            for (int k = 0; k < 3; k++) {
                double droop = k * 0.35;
                Part arm = part(parent, sx, sy, sz, Move.SWAY, 1, 0.13, i * 0.9 + k * 0.7);
                parent = parts.size() - 1;
                for (int s = 0; s <= piece; s++) {
                    put(arm.voxels, sx, sy - s * droop, sz + s * (1 - droop * 0.5), k == 2 && s >= piece - 1 ? Mat.GLOW : i % 2 == 0 ? Mat.SKIN : Mat.DARK);
                    if (k == 0) {
                        put(arm.voxels, sx, sy - s * droop - 1, sz + s, Mat.BELLY);
                    }
                }
                sy -= piece * droop;
                sz += piece * (1 - droop * 0.5);
            }
        }
        headZ = hz + tube * 1.4;
        tailZ = -radius * 0.95;
        load((x, z) -> 1 - Math.abs(x) / (tube * 0.95) - Math.max(0, Math.abs(z + radius * 0.05) / (radius * 0.82) - 0.35), 0.45, 3);
        collarZ = (float) (hz + tube * 0.5);
        collarY = (float) (hy - tube * 0.6);
    }

    private void angler() {
        spine();
        for (int z = r(tailZ); z <= r(headZ); z++) {
            double u = (headZ - z) / length;
            double p = Math.sqrt(Math.min(1, (u + 0.05) / 0.22)) * Math.pow(1 - Math.max(0, (u - 0.34) / 0.66), 0.95);
            slice(z, 0, radius * 0.8 * p + 0.5, radius * 0.92 * p + 0.6, -0.45, 0.5, 0.05);
        }
        // Maul aufschneiden: dunkler Rachen, darunter ein eigener Unterkiefer
        double mouth = length * 0.24;
        double floor = -radius * 0.2;
        Part jaw = fin(0, floor - 1, headZ - mouth, Move.NOD, 1, 0.1, 0);
        for (int packed : List.copyOf(trunk.keySet())) {
            int x = Part.x(packed);
            int y = Part.y(packed);
            int z = Part.z(packed);
            if (z > headZ - mouth && y < floor) {
                Mat mat = trunk.remove(packed);
                if (y < floor - 2) {
                    jaw.voxels.put(Part.pack(x, y - 1, z + 1), mat == Mat.SKIN ? Mat.SKIN : Mat.BELLY);
                }
            } else if (z <= headZ - mouth && z > headZ - mouth - 1.5 && y < floor && y > -radius * 0.75) {
                trunk.put(packed, Mat.PUPIL);
            }
        }
        for (int i = 0; i < r(mouth); i++) {
            for (int side = -1; side <= 1; side += 2) {
                int z = r(headZ - i);
                int up = outermost(r(floor), z);
                if (i % 2 == 0 && up >= 0) {
                    int tall = i % 4 == 0 ? 3 : 2;
                    for (int k = 1; k <= tall; k++) {
                        put(jaw.voxels, side * up, floor - 4 + k, z + 1, Mat.TOOTH);
                    }
                } else if (up >= 0) {
                    put(side * up, floor - 1, z, Mat.TOOTH);
                    put(side * up, floor - 2, z, Mat.TOOTH);
                }
            }
        }
        eyes(r(headZ - length * 0.2), r(radius * 0.25), 3);
        // Laterne an der Stirn
        double stalkZ = headZ - length * 0.16;
        int base = topAt(0, r(stalkZ));
        Part stalk = fin(0, base, stalkZ, Move.NOD, 1, 0.12, 0.8);
        double tipY = 0;
        double tipZ = 0;
        int steps = r(radius * 5);
        for (int i = 0; i <= steps; i++) {
            double k = (double) i / steps;
            tipY = base + Math.sin(k * Math.PI * 0.72) * radius * 0.85;
            tipZ = stalkZ + k * k * radius * 1.35 + k * radius * 0.2;
            put(stalk.voxels, 0, tipY, tipZ, Mat.DARK);
            put(stalk.voxels, 0, tipY - 1, tipZ, Mat.DARK);
        }
        int bulb = Math.max(1, r(radius * 0.16));
        for (int x = -bulb; x <= bulb; x++) {
            for (int y = -bulb; y <= bulb; y++) {
                for (int z = -bulb; z <= bulb; z++) {
                    if (x * x + y * y + z * z <= bulb * bulb + 1) {
                        put(stalk.voxels, x, tipY - bulb - 1 + y, tipZ + z, Mat.GLOW);
                    }
                }
            }
        }
        tailFan(tailZ, radius * 0.95, Mat.DARK);
        for (int side = -1; side <= 1; side += 2) {
            double fz = headZ - length * 0.46;
            Part fin = fin(side * radius * 0.65, -radius * 0.2, fz, Move.PADDLE, side, 0.45, 0);
            int reach = r(radius * 0.95);
            for (int i = 0; i < reach; i++) {
                for (int a = 0; a <= r(radius * 0.6 * (1 - 0.5 * i / reach)); a++) {
                    put(fin.voxels, side * (radius * 0.65 + i), -radius * 0.2 - i * 0.2, fz - a - i * 0.4, i > reach - 2 ? Mat.GLOW : a % 2 == 0 ? Mat.DARK : Mat.SKIN);
                }
            }
        }
        load((x, z) -> {
            double u = (headZ - z) / length;
            return u < 0.26 || u > 0.8 ? 0 : 1 - Math.abs(x) / (radius * 0.62 * (1 - 0.6 * Math.max(0, u - 0.4)));
        }, 0.5, 3);
        collarZ = (float) (headZ - length * 0.33);
        collarY = (float) (-radius * 0.6);
    }

    // ---------------------------------------------------------------- Zusammensetzen

    private Body finish() {
        trunk.forEach((packed, mat) -> parts.get(segments == 1 ? 0 : segmentAt(Part.z(packed))).voxels.put(packed, mat));
        Collections.shuffle(nodes, random);
        int order = 0;
        for (int[] n : nodes) {
            Part part = parts.get(segments == 1 ? 0 : segmentAt(n[2]));
            part.voxels.remove(Part.pack(n[0], n[1], n[2]));
            part.nodes.add(new Part.Node(n[0], n[1], n[2], order++));
        }
        float half = 0;
        float top = -99;
        float bottom = 99;
        for (int packed : trunk.keySet()) {
            half = Math.max(half, Math.abs(Part.x(packed)) + 0.5f);
            Mat mat = trunk.get(packed);
            if (mat != Mat.LEAVES && mat != Mat.LOG && mat != Mat.CRYSTAL && mat != Mat.GLOW && mat != Mat.TOOTH) {
                top = Math.max(top, Part.y(packed) + 0.5f);
            }
            bottom = Math.min(bottom, Part.y(packed) - 0.5f);
        }
        float span = half;
        float front = -99;
        float back = 99;
        float low = bottom;
        for (Part part : parts) {
            for (int packed : part.voxels.keySet()) {
                span = Math.max(span, Math.abs(Part.x(packed)) + 0.5f);
                front = Math.max(front, Part.z(packed) + 0.5f);
                back = Math.min(back, Part.z(packed) - 0.5f);
                low = Math.min(low, Part.y(packed) - 0.5f);
            }
        }
        double seatZ = switch (species.form) {
            case FISH -> headZ - length * 0.19;
            case WHALE -> headZ - length * 0.12;
            case RAY -> headZ - length * 0.09;
            case ANGLER -> headZ - length * 0.22;
            case SERPENT -> headZ - radius * 2.9;
            case TURTLE -> radius * 0.98;
            case JELLY, NAUTILUS -> 0;
        };
        // Ein Spieler ist gut einen halben Block breit, so weit muss alles unter ihm liegen.
        int around = (int) Math.ceil(0.35 / species.scale);
        int seatY = 0;
        for (int packed : trunk.keySet()) {
            if (Math.abs(Part.x(packed)) <= around && Math.abs(Part.z(packed) - seatZ) <= around) {
                seatY = Math.max(seatY, Part.y(packed));
            }
        }
        for (int[] n : nodes) {
            if (Math.abs(n[0]) <= around && Math.abs(n[2] - seatZ) <= around) {
                seatY = Math.max(seatY, n[1]);
            }
        }
        return new Body(species.form, List.copyOf(parts), boxes(), nodes.size(), half, span, top, bottom, low, front, back, collarY, collarZ,
                seatY + 0.5f, (float) seatZ);
    }

    private List<Body.Box> boxes() {
        List<Body.Box> boxes = new ArrayList<>();
        double from = 99;
        double to = -99;
        for (int packed : trunk.keySet()) {
            from = Math.min(from, Part.z(packed) - 0.5);
            to = Math.max(to, Part.z(packed) + 0.5);
        }
        double step = (to - from) / Body.BOXES;
        for (int i = 0; i < Body.BOXES; i++) {
            double z0 = from + i * step;
            double z1 = z0 + step;
            float x = 0.5f;
            float y0 = 99;
            List<Integer> tops = new ArrayList<>();
            for (int z = (int) Math.ceil(z0); z <= Math.floor(z1); z++) {
                for (int cx = -40; cx <= 40; cx++) {
                    int top = topAt(cx, z);
                    if (top == Integer.MIN_VALUE) {
                        continue;
                    }
                    Mat mat = trunk.get(Part.pack(cx, top, z));
                    if (mat == Mat.LEAVES || mat == Mat.LOG || mat == Mat.CRYSTAL) {
                        continue;
                    }
                    if (Math.abs(cx) <= radius * 0.5) {
                        tops.add(top);
                    }
                    x = Math.max(x, Math.abs(cx) + 0.5f);
                }
            }
            for (int packed : trunk.keySet()) {
                if (Part.z(packed) >= z0 && Part.z(packed) <= z1) {
                    y0 = Math.min(y0, Part.y(packed) - 0.5f);
                }
            }
            Collections.sort(tops);
            float y1 = tops.isEmpty() ? 1 : tops.get(tops.size() / 2) + 0.5f;
            if (y0 > y1) {
                y0 = y1 - 1;
            }
            boxes.add(new Body.Box(-x * 0.92f, y0, (float) z0, x * 0.92f, y1, (float) z1));
        }
        return boxes;
    }
}
