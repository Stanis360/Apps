package io.github.stanis360.zeitriss.client;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import io.github.stanis360.zeitriss.ModContent;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Die Landschaft hinter einem Riss, Block für Block ausgedacht. Der Riss steht bei z = 0, die Welt liegt dahinter in
 * Richtung minus z. Sie besteht nur aus Bildern und gehört zu keiner Dimension.
 */
final class PastScene {
    static final int WIDTH = 40;
    static final int LENGTH = 62;

    /** Farben von Himmel, Dunst und Licht einer Epoche. */
    record Mood(int horizon, int zenith, int below, int light, int lamp, float fogStart, float fogEnd, int stars, float sunX, float sunY, float sunSize, int sun) {}

    private static final Map<String, Mood> MOODS = Map.of(
            "green", new Mood(0xCFE6F2, 0x4F93E0, 0x9DBB8A, 0xFFF6E4, 0xFFD9A0, 14, 78, 0, -0.45f, 0.6f, 0.085f, 0xFFF9D8),
            "ice", new Mood(0xD6ECF8, 0x6FA3D8, 0xB9D6E8, 0xE8F4FF, 0xBFE8FF, 10, 66, 0, 0.5f, 0.44f, 0.06f, 0xFFFFFF),
            "ember", new Mood(0x9A2F12, 0x2A0806, 0xC4481A, 0xC98A74, 0xFFB060, 6, 62, 0, 0, 0, 0, 0),
            "sea", new Mood(0x1C8C9C, 0x5FD6DC, 0x06303F, 0x9FE6E4, 0xD6FFF4, 2, 54, 0, 0.1f, 0.95f, 0.17f, 0xCFFFF8),
            "crystal", new Mood(0x5A2A86, 0x150826, 0x2A1145, 0xCDB4EE, 0xE6B4FF, 12, 82, 260, 0.42f, 0.5f, 0.11f, 0xE9D6FF),
            "origin", new Mood(0x6A3A14, 0x0A0510, 0x1C0C08, 0xDCC09A, 0xFFDC8C, 16, 96, 420, 0, 0, 0, 0));

    final Mood mood;
    final Map<Long, BlockState> blocks = new Long2ObjectLinkedOpenHashMap<>();
    private final Random random;
    private final long seed;

    PastScene(String name) {
        String known = MOODS.containsKey(name) ? name : "green";
        mood = MOODS.get(known);
        seed = known.hashCode() * 31L;
        random = new Random(seed);
        switch (known) {
            case "ice" -> ice();
            case "ember" -> ember();
            case "sea" -> sea();
            case "crystal" -> crystal();
            case "origin" -> origin();
            default -> green();
        }
    }

    // ---------------------------------------------------------------- Werkzeug

    /** {@code away} zählt vom Riss weg. */
    private static long key(int x, int y, int away) {
        return BlockPos.asLong(x, y, -away);
    }

    private void set(int x, int y, int away, BlockState state) {
        if (Math.abs(x) <= WIDTH && away >= 1 && away <= LENGTH) {
            blocks.put(key(x, y, away), state);
        }
    }

    private void set(int x, int y, int away, Block block) {
        set(x, y, away, block.defaultBlockState());
    }

    private void add(int x, int y, int away, BlockState state) {
        if (free(x, y, away)) {
            set(x, y, away, state);
        }
    }

    private boolean free(int x, int y, int away) {
        return !blocks.containsKey(key(x, y, away));
    }

    private static double hash(long seed, int x, int z) {
        long h = seed ^ x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return ((h ^ h >>> 31) >>> 11) / (double) (1L << 53);
    }

    /** Weiches Rauschen zwischen 0 und 1. */
    private double noise(double x, double z, int salt) {
        int ix = Mth.floor(x);
        int iz = Mth.floor(z);
        double fx = Mth.smoothstep(x - ix);
        double fz = Mth.smoothstep(z - iz);
        long s = seed + salt * 7919L;
        return Mth.lerp2(fx, fz, hash(s, ix, iz), hash(s, ix + 1, iz), hash(s, ix, iz + 1), hash(s, ix + 1, iz + 1));
    }

    private double hills(double x, double z, int salt) {
        return noise(x / 11, z / 11, salt) * 0.6 + noise(x / 5, z / 5, salt + 1) * 0.28 + noise(x / 2.3, z / 2.3, salt + 2) * 0.12;
    }

    private static double ramp(double from, double to, double value) {
        return Mth.smoothstep(Math.clamp((value - from) / (to - from), 0, 1));
    }

    private Block pick(Block... options) {
        return options[random.nextInt(options.length)];
    }

    private static BlockState leaves(Block block) {
        return block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    private static BlockState log(Block block, Direction.Axis axis) {
        return block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    private void tree(int x, int y, int z, int height, Block trunk, Block crown) {
        for (int i = height - 3; i <= height + 1; i++) {
            int r = i >= height ? 1 : 2;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) != r || Math.abs(dz) != r || i < height && random.nextInt(3) > 0) {
                        add(x + dx, y + i, z + dz, leaves(crown));
                    }
                }
            }
        }
        for (int i = 0; i < height; i++) {
            set(x, y + i, z, trunk);
        }
    }

    /** Großer Baum mit runder Krone. */
    private void bigTree(int x, int y, int z, int height, double radius, Block trunk, Block crown) {
        int r = Mth.ceil(radius);
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dy * dy * 1.8 + dz * dz <= radius * radius * (0.75 + 0.35 * random.nextDouble())) {
                        add(x + dx, y + height + dy, z + dz, leaves(crown));
                    }
                }
            }
        }
        for (int i = -1; i < height + 1; i++) {
            set(x, y + i, z, trunk);
            if (height > 8) {
                set(x + 1, y + i, z, trunk);
                set(x, y + i, z + 1, trunk);
                set(x + 1, y + i, z + 1, trunk);
            }
        }
    }

    private void spruce(int x, int y, int z, int height, boolean snowy) {
        for (int i = 2; i <= height; i++) {
            int r = i == height ? 0 : Math.max(1, Math.min(3, (height - i) / 2 + (i % 2)));
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dz * dz <= r * r + 0.5) {
                        add(x + dx, y + i, z + dz, leaves(Blocks.SPRUCE_LEAVES));
                        if (snowy && (Math.abs(dx) == r || Math.abs(dz) == r || i == height)) {
                            add(x + dx, y + i + 1, z + dz, Blocks.SNOW.defaultBlockState());
                        }
                    }
                }
            }
        }
        for (int i = 0; i < height; i++) {
            set(x, y + i, z, Blocks.SPRUCE_LOG);
        }
    }

    /** Dicke Linie aus Blöcken, die zur Spitze hin dünner wird. */
    private void spike(double x, double y, double z, double dx, double dy, double dz, double length, double thick, Block... kinds) {
        double norm = Math.sqrt(dx * dx + dy * dy + dz * dz);
        for (double t = 0; t < length; t += 0.4) {
            double r = thick * (1 - t / length);
            double cx = x + dx / norm * t;
            double cy = y + dy / norm * t;
            double cz = z + dz / norm * t;
            int n = Mth.ceil(r);
            for (int a = -n; a <= n; a++) {
                for (int b = -n; b <= n; b++) {
                    for (int c = -n; c <= n; c++) {
                        if (a * a + b * b + c * c <= r * r + 0.3) {
                            set(Mth.floor(cx + a), Mth.floor(cy + b), Mth.floor(cz + c), pick(kinds));
                        }
                    }
                }
            }
        }
    }

    private void blob(int x, int y, int z, double radius, double flat, Block... kinds) {
        int r = Mth.ceil(radius);
        for (int a = -r; a <= r; a++) {
            for (int b = -r; b <= r; b++) {
                for (int c = -r; c <= r; c++) {
                    if (a * a + b * b * flat + c * c <= radius * radius * (0.8 + 0.3 * random.nextDouble())) {
                        set(x + a, y + b, z + c, pick(kinds));
                    }
                }
            }
        }
    }

    private void vein(int x, int y, int z, Block ore) {
        for (int i = 0; i < 6; i++) {
            int a = x + random.nextInt(3) - 1;
            int b = y + random.nextInt(3) - 1;
            int c = z + random.nextInt(2);
            if (!free(a, b, c)) {
                set(a, b, c, ore);
            }
        }
    }

    private interface Ground {
        Block at(int x, int y, int z, int top, double steep);
    }

    private interface Height {
        double at(int x, int z);
    }

    /** Baut den Boden als Hülle, tiefer liegende Blöcke sieht ohnehin niemand. */
    private int[][] terrain(Height height, Ground ground) {
        int[][] tops = new int[WIDTH * 2 + 1][LENGTH + 1];
        for (int x = -WIDTH; x <= WIDTH; x++) {
            for (int z = 0; z <= LENGTH; z++) {
                tops[x + WIDTH][z] = (int) Math.floor(height.at(x, z));
            }
        }
        for (int x = -WIDTH; x <= WIDTH; x++) {
            for (int z = 1; z <= LENGTH; z++) {
                int top = tops[x + WIDTH][z];
                int lowest = top;
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    int nx = Math.clamp(x + side.getStepX() + WIDTH, 0, WIDTH * 2);
                    int nz = Math.clamp(z + side.getStepZ(), 0, LENGTH);
                    lowest = Math.min(lowest, tops[nx][nz]);
                }
                double steep = top - lowest;
                for (int y = z == 1 ? -8 : lowest - 2; y <= top; y++) {
                    set(x, y, z, ground.at(x, y, z, top, steep));
                }
            }
        }
        return tops;
    }

    private static int top(int[][] tops, int x, int z) {
        return tops[Math.clamp(x + WIDTH, 0, WIDTH * 2)][Math.clamp(z, 0, LENGTH)];
    }

    // ---------------------------------------------------------------- Grünzeit

    private void green() {
        int[][] tops = terrain((x, z) -> {
            double river = Math.abs(x - 5 * Math.sin(z * 0.13));
            double valley = 4 * hills(x, z, 1) - 0.5 + 0.34 * Math.pow(Math.max(0, Math.abs(x) - 9), 1.15);
            double back = ramp(28, 38, z) * (4 + 9 * noise(x / 9.0, z / 14.0, 9)) + ramp(42, 60, z) * 11 * noise(x / 13.0, z / 10.0, 12);
            double bed = z < 34 ? ramp(1.6, 5, river) : ramp(1.2, 3, river) * 0.85 + 0.15;
            return -2 + (2 + valley + back) * bed;
        }, (x, y, z, top, steep) -> {
            if (y == top && steep < 3) {
                return top > 18 ? Blocks.SNOW_BLOCK : top <= -1 ? Blocks.SAND : Blocks.GRASS_BLOCK;
            }
            return y > top - 3 && steep < 3 ? Blocks.DIRT : random.nextInt(5) == 0 ? pick(Blocks.ANDESITE, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE) : Blocks.STONE;
        });
        for (int x = -WIDTH; x <= WIDTH; x++) {
            for (int z = 1; z <= LENGTH; z++) {
                int top = top(tops, x, z);
                for (int y = top + 1; y <= -1; y++) {
                    set(x, y, z, Blocks.WATER);
                }
                if (top < 0 || !blocks.getOrDefault(key(x, top, z), Blocks.AIR.defaultBlockState()).is(Blocks.GRASS_BLOCK)) {
                    continue;
                }
                double roll = random.nextDouble();
                if (roll < 0.22) {
                    set(x, top + 1, z, Blocks.SHORT_GRASS);
                } else if (roll < 0.27) {
                    set(x, top + 1, z, pick(Blocks.POPPY, Blocks.DANDELION, Blocks.CORNFLOWER, Blocks.OXEYE_DAISY, Blocks.AZURE_BLUET, Blocks.ALLIUM));
                } else if (roll < 0.285) {
                    set(x, top + 1, z, Blocks.TALL_GRASS.defaultBlockState());
                    set(x, top + 2, z, Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
                }
            }
        }
        // Wasserfall aus der Felswand
        int fall = (int) Math.round(5 * Math.sin(34 * 0.13));
        for (int x = fall - 1; x <= fall + 1; x++) {
            for (int z = 30; z <= 46; z++) {
                int top = top(tops, x, z);
                if (z >= 34 && top > 4) {
                    set(x, top, z, Blocks.WATER);
                }
            }
            for (int y = -1; y <= top(tops, x, 36); y++) {
                set(x, y, 33, Blocks.WATER);
            }
        }
        for (int i = 0; i < 46; i++) {
            int x = random.nextInt(WIDTH * 2 - 6) - WIDTH + 3;
            int z = 7 + random.nextInt(LENGTH - 10);
            int top = top(tops, x, z);
            if (top < 0 || top > 22 || Math.abs(x) < 4 && z < 26 || !blocks.getOrDefault(key(x, top, z), Blocks.AIR.defaultBlockState()).is(Blocks.GRASS_BLOCK)) {
                continue;
            }
            if (random.nextInt(4) == 0) {
                tree(x, top + 1, z, 6 + random.nextInt(2), Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES);
            } else {
                tree(x, top + 1, z, 5 + random.nextInt(2), Blocks.OAK_LOG, Blocks.OAK_LEAVES);
            }
        }
        bigTree(-11, top(tops, -11, 17) + 1, 17, 10, 5.4, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
        bigTree(15, top(tops, 15, 24) + 1, 24, 9, 4.6, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES);
        List<Block> ores = List.of(Blocks.COAL_ORE, Blocks.IRON_ORE, Blocks.COPPER_ORE, Blocks.COAL_ORE, Blocks.IRON_ORE, Blocks.GOLD_ORE);
        for (int i = 0; i < 80; i++) {
            int x = random.nextInt(WIDTH * 2) - WIDTH;
            int z = 24 + random.nextInt(26);
            vein(x, top(tops, x, z) - random.nextInt(8), z, ores.get(random.nextInt(ores.size())));
        }
    }

    // ---------------------------------------------------------------- Eiszeit

    private void ice() {
        int[][] tops = terrain((x, z) -> {
            double lake = Math.hypot((x - 2) / 1.5, z - 15) / 10;
            double land = 3.5 * hills(x, z, 1) + 0.42 * Math.pow(Math.max(0, Math.abs(x) - 11), 1.2)
                    + ramp(28, 46, z) * (3 + 15 * Math.pow(noise(x / 10.0, z / 13.0, 5), 1.4));
            return lake < 1 ? -1 : -1 + land * ramp(1, 1.5, lake) + 1 * ramp(1, 1.2, lake);
        }, (x, y, z, top, steep) -> {
            if (Math.hypot((x - 2) / 1.5, z - 15) < 10 && y == top) {
                return random.nextInt(6) == 0 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE;
            }
            return y == top || y > top - 2 && steep < 4 ? Blocks.SNOW_BLOCK : random.nextInt(4) == 0 ? pick(Blocks.PACKED_ICE, Blocks.DEEPSLATE, Blocks.TUFF) : Blocks.STONE;
        });
        // Eistürme am Horizont
        for (int i = 0; i < 26; i++) {
            int x = random.nextInt(WIDTH * 2) - WIDTH;
            int z = 24 + random.nextInt(32);
            if (Math.abs(x) < 7 && z < 34) {
                continue;
            }
            spike(x, top(tops, x, z), z, random.nextGaussian() * 0.12, 1, random.nextGaussian() * 0.12, 6 + random.nextInt(11), 1.3 + random.nextDouble() * 1.4,
                    Blocks.PACKED_ICE, Blocks.PACKED_ICE, Blocks.PACKED_ICE, Blocks.BLUE_ICE);
        }
        for (int i = 0; i < 38; i++) {
            int x = random.nextInt(WIDTH * 2 - 6) - WIDTH + 3;
            int z = 8 + random.nextInt(40);
            if (Math.hypot((x - 2) / 1.5, z - 15) > 11.5 && top(tops, x, z) < 16) {
                spruce(x, top(tops, x, z) + 1, z, 7 + random.nextInt(5), true);
            }
        }
        mammoth(-9, 0, 19);
        List<Block> ores = List.of(Blocks.LAPIS_ORE, Blocks.DIAMOND_ORE, Blocks.IRON_ORE, Blocks.COAL_ORE);
        for (int i = 0; i < 70; i++) {
            int x = random.nextInt(WIDTH * 2) - WIDTH;
            int z = 26 + random.nextInt(24);
            vein(x, top(tops, x, z) - 1 - random.nextInt(8), z, ores.get(random.nextInt(ores.size())));
        }
    }

    /** Gerippe eines Mammuts, halb im Eis. */
    private void mammoth(int x, int y, int z) {
        for (int i = 0; i <= 11; i++) {
            int spine = y + 7 + (i > 2 && i < 9 ? 1 : 0);
            set(x + i, spine, z, log(Blocks.BONE_BLOCK, Direction.Axis.X));
            if (i % 2 == 0 && i > 1 && i < 11) {
                for (int side = -1; side <= 1; side += 2) {
                    for (int k = 0; k < 6; k++) {
                        int out = k < 1 ? 1 : k < 4 ? 3 : 2;
                        set(x + i, spine - k, z + side * out, log(Blocks.BONE_BLOCK, k < 1 ? Direction.Axis.Z : Direction.Axis.Y));
                        if (k == 0) {
                            set(x + i, spine, z + side * 2, log(Blocks.BONE_BLOCK, Direction.Axis.Z));
                        }
                    }
                }
            }
        }
        for (int leg : new int[] {1, 10}) {
            for (int side = -2; side <= 2; side += 4) {
                for (int k = 0; k < 6; k++) {
                    set(x + leg, y + k, z + side, Blocks.BONE_BLOCK);
                }
            }
        }
        for (int a = 12; a <= 15; a++) {
            for (int b = 5; b <= 9; b++) {
                for (int c = -2; c <= 2; c++) {
                    if ((a < 15 || b < 9) && !(a == 15 && b == 7 && Math.abs(c) == 1)) {
                        set(x + a, y + b, z + c, Blocks.BONE_BLOCK);
                    }
                }
            }
        }
        int[][] tusk = {{16, 5}, {17, 4}, {18, 3}, {19, 3}, {20, 4}, {21, 5}, {21, 6}};
        for (int[] p : tusk) {
            set(x + p[0], y + p[1], z - 2, log(Blocks.BONE_BLOCK, Direction.Axis.X));
            set(x + p[0], y + p[1], z + 2, log(Blocks.BONE_BLOCK, Direction.Axis.X));
        }
    }

    // ---------------------------------------------------------------- Glutzeit

    private void ember() {
        int[][] tops = terrain((x, z) -> {
            double river = Math.abs(x + 6 * Math.sin(z * 0.11 + 1));
            double land = 1 + 5 * hills(x, z, 1) + 0.5 * Math.pow(Math.max(0, Math.abs(x) - 12), 1.15) + ramp(34, 54, z) * 16 * noise(x / 8.0, z / 12.0, 6);
            return -3 + (3 + land) * ramp(3 + z * 0.08, 7 + z * 0.08, river);
        }, (x, y, z, top, steep) -> top <= 0 ? pick(Blocks.MAGMA_BLOCK, Blocks.BLACKSTONE, Blocks.BASALT)
                : noise(x / 7.0, z / 7.0, 20) > 0.55 ? y == top && steep < 3 ? Blocks.CRIMSON_NYLIUM : Blocks.NETHERRACK
                : random.nextInt(12) == 0 ? Blocks.MAGMA_BLOCK : pick(Blocks.BLACKSTONE, Blocks.NETHERRACK, Blocks.BLACKSTONE));
        for (int x = -WIDTH; x <= WIDTH; x++) {
            for (int z = 1; z <= LENGTH; z++) {
                for (int y = Math.max(-2, top(tops, x, z) + 1); y <= -1; y++) {
                    set(x, y, z, Blocks.LAVA);
                }
                // Decke mit Zapfen
                double hang = 24 + 5 * hills(x, z, 30) - 9 * Math.pow(noise(x / 4.0, z / 4.0, 31), 5) * 2;
                for (int y = (int) hang; y < hang + 3; y++) {
                    set(x, y, z, random.nextInt(9) == 0 ? Blocks.BLACKSTONE : Blocks.NETHERRACK);
                }
                int top = top(tops, x, z);
                if (top > 0 && blocks.getOrDefault(key(x, top, z), Blocks.AIR.defaultBlockState()).is(Blocks.CRIMSON_NYLIUM) && random.nextInt(6) == 0) {
                    set(x, top + 1, z, pick(Blocks.CRIMSON_ROOTS, Blocks.CRIMSON_FUNGUS, Blocks.CRIMSON_ROOTS));
                }
            }
        }
        for (int i = 0; i < 12; i++) {
            int x = random.nextInt(WIDTH * 2 - 10) - WIDTH + 5;
            int z = 12 + random.nextInt(40);
            blob(x, 23, z, 2 + random.nextDouble(), 1, Blocks.GLOWSTONE);
        }
        for (int i = 0; i < 18; i++) {
            int x = random.nextInt(WIDTH * 2 - 8) - WIDTH + 4;
            int z = 8 + random.nextInt(44);
            int top = top(tops, x, z);
            if (top > 1 && blocks.getOrDefault(key(x, top, z), Blocks.AIR.defaultBlockState()).is(Blocks.CRIMSON_NYLIUM)) {
                int h = 6 + random.nextInt(5);
                bigTree(x, top + 1, z, h, 3.2, Blocks.CRIMSON_STEM, Blocks.OAK_LEAVES);
            }
        }
        blocks.replaceAll((p, s) -> s.is(Blocks.OAK_LEAVES) ? (hash(seed, (int) (p >> 20), p.intValue()) < 0.06 ? Blocks.SHROOMLIGHT : Blocks.NETHER_WART_BLOCK).defaultBlockState() : s);
        // Lavafälle und Basaltsäulen
        for (int[] at : new int[][] {{-15, 26}, {13, 36}, {-4, 52}}) {
            for (int y = -1; y < 26; y++) {
                set(at[0], y, at[1], Blocks.LAVA);
                set(at[0] + 1, y, at[1], Blocks.LAVA);
            }
        }
        for (int i = 0; i < 30; i++) {
            int x = random.nextInt(WIDTH * 2) - WIDTH;
            int z = 10 + random.nextInt(44);
            int h = 3 + random.nextInt(9);
            int top = top(tops, x, z);
            if (Math.abs(x) > 5) {
                for (int y = Math.max(-1, top); y < Math.max(-1, top) + h; y++) {
                    set(x, y, z, Blocks.BASALT);
                    if (y < top + h / 2) {
                        set(x + 1, y, z, Blocks.BASALT);
                    }
                }
            }
        }
        for (int i = 0; i < 70; i++) {
            int x = random.nextInt(WIDTH * 2) - WIDTH;
            int z = 6 + random.nextInt(44);
            vein(x, top(tops, x, z) - random.nextInt(4), z, pick(Blocks.NETHER_QUARTZ_ORE, Blocks.NETHER_GOLD_ORE, Blocks.NETHER_QUARTZ_ORE, Blocks.GILDED_BLACKSTONE));
        }
    }

    // ---------------------------------------------------------------- Urmeer

    private void sea() {
        int[][] tops = terrain((x, z) -> 4 * hills(x, z, 1) - 1 + 0.4 * Math.pow(Math.max(0, Math.abs(x) - 12), 1.15)
                + ramp(30, 52, z) * 16 * noise(x / 8.0, z / 12.0, 6), (x, y, z, top, steep) -> {
                    double patch = noise(x / 6.0, z / 6.0, 20);
                    return steep > 2 ? pick(Blocks.STONE, Blocks.PRISMARINE, Blocks.TUFF) : patch > 0.68 ? Blocks.PRISMARINE : patch < 0.3 ? Blocks.GRAVEL : Blocks.SAND;
                });
        Block[] corals = {Blocks.TUBE_CORAL_BLOCK, Blocks.BRAIN_CORAL_BLOCK, Blocks.BUBBLE_CORAL_BLOCK, Blocks.FIRE_CORAL_BLOCK, Blocks.HORN_CORAL_BLOCK};
        Block[] plants = {Blocks.TUBE_CORAL, Blocks.BRAIN_CORAL, Blocks.BUBBLE_CORAL, Blocks.FIRE_CORAL, Blocks.HORN_CORAL, Blocks.TUBE_CORAL_FAN, Blocks.FIRE_CORAL_FAN, Blocks.BUBBLE_CORAL_FAN};
        for (int i = 0; i < 34; i++) {
            int x = random.nextInt(WIDTH * 2 - 6) - WIDTH + 3;
            int z = 6 + random.nextInt(40);
            int top = top(tops, x, z);
            Block kind = pick(corals);
            if (Math.abs(x) < 5 && z < 20) {
                continue;
            }
            switch (random.nextInt(3)) {
                case 0 -> blob(x, top + 1, z, 1.6 + random.nextDouble() * 1.4, 1.2, kind);
                case 1 -> {
                    for (int k = 0; k < 5; k++) {
                        spike(x, top, z, random.nextGaussian() * 0.7, 1, random.nextGaussian() * 0.7, 4 + random.nextInt(4), 0.5, kind);
                    }
                }
                default -> {
                    int h = 3 + random.nextInt(4);
                    for (int y = 0; y < h; y++) {
                        set(x, top + y, z, kind);
                    }
                    blob(x, top + h, z, 2.6, 6, kind);
                }
            }
        }
        for (int x = -WIDTH; x <= WIDTH; x++) {
            for (int z = 3; z <= 48; z++) {
                int top = top(tops, x, z);
                if (!free(x, top + 1, z)) {
                    continue;
                }
                double roll = random.nextDouble();
                if (roll < 0.10) {
                    set(x, top + 1, z, Blocks.SEAGRASS);
                } else if (roll < 0.14) {
                    set(x, top + 1, z, pick(plants));
                } else if (roll < 0.16 && noise(x / 5.0, z / 5.0, 40) > 0.45) {
                    int h = 6 + random.nextInt(14);
                    for (int y = 1; y < h; y++) {
                        set(x, top + y, z, Blocks.KELP_PLANT);
                    }
                    set(x, top + h, z, Blocks.KELP);
                }
            }
        }
        // Versunkener Tempel mit drei Bögen
        for (int arch = 0; arch < 3; arch++) {
            int z = 20 + arch * 7;
            int base = -1;
            for (int side = -1; side <= 1; side += 2) {
                for (int y = base; y < 11 - arch; y++) {
                    for (int d = 0; d < 2; d++) {
                        set(side * (6 + d), y, z, y % 4 == 3 ? Blocks.DARK_PRISMARINE : Blocks.PRISMARINE_BRICKS);
                        set(side * (6 + d), y, z + 1, Blocks.PRISMARINE_BRICKS);
                    }
                }
                set(side * 6, 11 - arch, z, Blocks.SEA_LANTERN);
            }
            for (int x = -7; x <= 7; x++) {
                int y = 11 - arch + (int) Math.round(3 * Math.cos(x / 7.0 * Math.PI / 2));
                if (arch != 1 || x < 1 || x > 4) {
                    set(x, y, z, Blocks.DARK_PRISMARINE);
                    set(x, y, z + 1, Blocks.PRISMARINE_BRICKS);
                    set(x, y + 1, z, Blocks.PRISMARINE_BRICKS);
                }
            }
        }
        for (int i = 0; i < 9; i++) {
            int x = random.nextInt(50) - 25;
            int z = 14 + random.nextInt(30);
            set(x, top(tops, x, z) + 1, z, Blocks.SEA_LANTERN);
        }
        for (int i = 0; i < 24; i++) {
            int x = random.nextInt(WIDTH * 2) - WIDTH;
            int z = 24 + random.nextInt(24);
            vein(x, top(tops, x, z) - random.nextInt(4), z, pick(Blocks.DIAMOND_ORE, Blocks.EMERALD_ORE, Blocks.AMETHYST_BLOCK));
        }
    }

    // ---------------------------------------------------------------- Kristallzeit

    private void crystal() {
        int[][] tops = terrain((x, z) -> 4 * hills(x, z, 1) - 1 + 0.45 * Math.pow(Math.max(0, Math.abs(x) - 11), 1.15)
                + ramp(34, 56, z) * 12 * noise(x / 8.0, z / 12.0, 6), (x, y, z, top, steep) -> {
                    double patch = noise(x / 6.0, z / 6.0, 20);
                    return patch > 0.66 ? pick(Blocks.AMETHYST_BLOCK, Blocks.CALCITE) : patch < 0.28 ? Blocks.CALCITE : Blocks.END_STONE;
                });
        Block glow = ModContent.RIFT_CRYSTAL.get();
        for (int i = 0; i < 30; i++) {
            int x = random.nextInt(WIDTH * 2 - 4) - WIDTH + 2;
            int z = 9 + random.nextInt(46);
            if (Math.abs(x) < 6 && z < 26) {
                continue;
            }
            int shards = 2 + random.nextInt(3);
            double size = 0.7 + random.nextDouble() + z * 0.018;
            for (int k = 0; k < shards; k++) {
                spike(x, top(tops, x, z) - 1, z, random.nextGaussian() * 0.4, 1, random.nextGaussian() * 0.4, (7 + random.nextInt(9)) * size * (k == 0 ? 1.15 : 0.7), size,
                        random.nextInt(3) == 0 ? new Block[] {glow} : new Block[] {Blocks.AMETHYST_BLOCK});
            }
        }
        // Schwebende Inseln mit hängenden Kristallen
        for (int[] at : new int[][] {{-16, 19, 30, 6}, {14, 23, 38, 7}, {-3, 29, 50, 8}, {28, 17, 26, 4}, {-30, 26, 46, 6}}) {
            blob(at[0], at[1], at[2], at[3], 6, Blocks.END_STONE, Blocks.END_STONE, Blocks.CALCITE);
            for (int k = 0; k < 4; k++) {
                spike(at[0] + random.nextInt(5) - 2, at[1], at[2] + random.nextInt(5) - 2, random.nextGaussian() * 0.2, -1, random.nextGaussian() * 0.2, 6 + random.nextInt(5), 0.9, Blocks.AMETHYST_BLOCK, glow);
            }
            spike(at[0], at[1], at[2], 0.1, 1, 0, 7, 1.2, Blocks.AMETHYST_BLOCK);
        }
        for (int x = -WIDTH; x <= WIDTH; x++) {
            for (int z = 3; z <= 48; z++) {
                int top = top(tops, x, z);
                BlockState ground = blocks.getOrDefault(key(x, top, z), Blocks.AIR.defaultBlockState());
                if (free(x, top + 1, z) && (ground.is(Blocks.AMETHYST_BLOCK) && random.nextInt(3) == 0 || random.nextInt(60) == 0)) {
                    set(x, top + 1, z, pick(Blocks.AMETHYST_CLUSTER, Blocks.LARGE_AMETHYST_BUD));
                }
            }
        }
        for (int i = 0; i < 40; i++) {
            int x = random.nextInt(WIDTH * 2) - WIDTH;
            int z = 8 + random.nextInt(44);
            vein(x, top(tops, x, z) - random.nextInt(3), z, pick(Blocks.DIAMOND_ORE, Blocks.EMERALD_ORE));
        }
    }

    // ---------------------------------------------------------------- Anbeginn

    private void origin() {
        // Zerbrochener Weg zum Licht
        for (int x = -WIDTH; x <= WIDTH; x++) {
            for (int z = 1; z <= LENGTH; z++) {
                double cell = noise(x / 4.2, z / 4.2, 3);
                double land = Math.abs(x) - (9 + z * 0.35) + 10 * noise(x / 7.0, z / 7.0, 4);
                if (cell < 0.36 && z > 4 || land > 5) {
                    continue;
                }
                int top = (int) (-1 + 5 * noise(x / 4.2 + 50, z / 4.2, 5) * ramp(3, 14, z) - ramp(40, 60, z) * 7);
                int thick = 2 + (int) (4 * noise(x / 3.0, z / 3.0, 6));
                for (int y = top - thick; y <= top; y++) {
                    set(x, y, z, y == top - thick && random.nextInt(3) == 0 ? Blocks.MAGMA_BLOCK
                            : pick(Blocks.BLACKSTONE, Blocks.DEEPSLATE, Blocks.OBSIDIAN, Blocks.BLACKSTONE, random.nextInt(4) == 0 ? Blocks.GILDED_BLACKSTONE : Blocks.DEEPSLATE));
                }
            }
        }
        // Die erste Glut: eine Kugel aus Licht mit Kruste
        int cy = 15;
        int cz = 46;
        int r = 10;
        for (int a = -r; a <= r; a++) {
            for (int b = -r; b <= r; b++) {
                for (int c = -r; c <= r; c++) {
                    double q = Math.sqrt(a * a + b * b + c * c);
                    if (q <= r && q > r - 2.2) {
                        double crust = noise(a / 3.0 + c * 0.21 + 40, b / 3.0 + c * 0.17, 8);
                        if (crust > 0.62) {
                            if (q > r - 1) {
                                set(a, cy + b, cz + c, pick(Blocks.BLACKSTONE, Blocks.GILDED_BLACKSTONE, Blocks.OBSIDIAN));
                            }
                        } else {
                            set(a, cy + b, cz + c, crust < 0.3 ? Blocks.OCHRE_FROGLIGHT : crust < 0.48 ? Blocks.SHROOMLIGHT : Blocks.GLOWSTONE);
                        }
                    }
                }
            }
        }
        // Drei Trümmerringe
        for (int ring = 0; ring < 3; ring++) {
            double radius = 15 + ring * 5.5;
            double tilt = 0.35 + ring * 0.28;
            for (int i = 0; i < 46 + ring * 20; i++) {
                double angle = random.nextDouble() * Math.PI * 2;
                double px = Math.cos(angle) * radius;
                double pz = Math.sin(angle) * radius;
                int x = (int) Math.round(px * Math.cos(tilt * 0.6));
                int y = (int) Math.round(cy + px * Math.sin(tilt * 0.6) * (ring == 1 ? -1 : 1) + pz * 0.25);
                int z = (int) Math.round(cz + pz * 0.75);
                Block kind = pick(Blocks.OBSIDIAN, Blocks.BLACKSTONE, Blocks.RAW_GOLD_BLOCK, Blocks.CRYING_OBSIDIAN, Blocks.DEEPSLATE, Blocks.ANCIENT_DEBRIS);
                if (random.nextInt(5) == 0) {
                    blob(x, y, z, 1.4 + random.nextDouble(), 1, kind);
                } else {
                    set(x, y, z, kind);
                }
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 4; i++) {
                int x = side * (9 + i * 4 + random.nextInt(3));
                int z = 12 + i * 9;
                int h = 9 + random.nextInt(8);
                spike(x, -3, z, -side * 0.18, 1, 0.1, h, 1.8, Blocks.OBSIDIAN, Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN);
            }
        }
    }
}
