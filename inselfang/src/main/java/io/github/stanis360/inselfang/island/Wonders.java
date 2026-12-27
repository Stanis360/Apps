package io.github.stanis360.inselfang.island;

import io.github.stanis360.inselfang.ModContent;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Die Wahrzeichen der größten Inseln. Jede Art hat genau eines, und es überragt alles andere. */
final class Wonders {
    private Wonders() {}

    static void build(IslandKind kind, Canvas c, int x, int y, int z, RandomSource random) {
        switch (kind) {
            case MEADOW -> {
                tree(c, x, y, z, 11, 1.6, 4.2, Blocks.OAK_WOOD.defaultBlockState(), Canvas.leaves(Blocks.OAK_LEAVES), Blocks.LANTERN, random);
                c.set(x + 2, y + 1, z - 3, Canvas.log(Blocks.OAK_LOG, Direction.Axis.X));
                c.set(x + 3, y + 1, z - 3, Canvas.log(Blocks.OAK_LOG, Direction.Axis.X));
            }
            case DESERT -> skeleton(c, x, y, z);
            case SNOW -> peak(c, x, y, z, random);
            case JUNGLE -> {
                tree(c, x, y, z, 17, 1.8, 4.4, Blocks.JUNGLE_WOOD.defaultBlockState(), Canvas.leaves(Blocks.JUNGLE_LEAVES), Blocks.LANTERN, random);
                for (int i = 3; i < 13; i++) {
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        if (random.nextInt(4) > 0) {
                            c.soft(x + side.getStepX() * 2, y + i, z + side.getStepZ() * 2, Canvas.vine(side.getOpposite()));
                        }
                    }
                }
            }
            case MUSHROOM -> giantMushroom(c, x, y, z, random);
            case CHERRY -> tree(c, x, y, z, 8, 1.5, 4.6, Blocks.CHERRY_WOOD.defaultBlockState(), Canvas.leaves(Blocks.CHERRY_LEAVES), Blocks.LANTERN, random);
            case OCEAN -> lighthouse(c, x, y, z, random);
            case CAVE -> crystals(c, x, y, z, Blocks.AMETHYST_BLOCK.defaultBlockState(), Blocks.CALCITE.defaultBlockState(), random);
            case VILLAGE -> balloon(c, x, y, z);
            case NETHER -> volcano(c, x, y, z, random);
            case MESA -> butte(c, x, y, z, random);
            case END -> ring(c, x, y, z, random);
            case DEEP -> tree(c, x, y, z, 10, 1.6, 3.8, Blocks.SMOOTH_BASALT.defaultBlockState(), Blocks.SCULK.defaultBlockState(), Blocks.SOUL_LANTERN, random);
            case SKY -> {
                crystals(c, x, y, z, ModContent.SKY_CRYSTAL.get().defaultBlockState(), ModContent.CLOUD.get().defaultBlockState(), random);
                cloudRing(c, x, y + 10, z, 6.6);
            }
        }
        // Vorn, zur Insel hin, liegt der Schatz frei zugänglich.
        int tz = z - (kind == IslandKind.OCEAN ? 3 : 4);
        int ty = kind == IslandKind.OCEAN ? 0 : y + 1;
        int tx = kind == IslandKind.OCEAN ? x + 2 : x;
        c.clear(tx - 1, ty, tz - 1, tx + 1, ty + 2, tz);
        c.treasure(tx, ty, tz);
    }

    /** Ein uralter Baum: Wurzeln, dicker Stamm, ausladende Äste, Laternen unter der Krone. */
    private static void tree(Canvas c, int x, int y, int z, int height, double girth, double crown, BlockState wood, BlockState leaf, Block lantern, RandomSource random) {
        for (int i = -2; i <= height; i++) {
            c.disc(x, y + i, z, i < 2 ? girth + 0.6 : i > height * 0.7 ? 1.1 : girth, wood);
        }
        for (int i = 0; i < 7; i++) {
            double a = i * Math.PI * 2 / 7 + random.nextDouble() * 0.5;
            for (double d = 2; d < 4.6; d += 0.5) {
                int rx = x + Mth.floor(Math.sin(a) * d + 0.5);
                int rz = z + Mth.floor(Math.cos(a) * d + 0.5);
                c.set(rx, y, rz, wood);
                if (d < 3.4) {
                    c.set(rx, y + 1, rz, wood);
                }
            }
        }
        int branches = 7;
        for (int i = 0; i < branches; i++) {
            double a = i * 2.4 + random.nextDouble() * 0.6;
            int from = y + (int) (height * (0.55 + 0.4 * i / branches));
            double length = crown + 1.2 - i * 0.25;
            int bx = x;
            int by = from;
            int bz = z;
            for (double d = 1; d <= length; d += 0.5) {
                bx = x + Mth.floor(Math.sin(a) * d + 0.5);
                by = from + (int) (d * 0.45);
                bz = z + Mth.floor(Math.cos(a) * d + 0.5);
                c.set(bx, by, bz, wood);
            }
            c.blob(bx, by + 1, bz, crown * 0.72, 2.2, leaf, random);
            if (i % 2 == 0 && by > y + 6) {
                c.set(bx, by - 1, bz, Blocks.CHAIN);
                c.set(bx, by - 2, bz, Blocks.CHAIN);
                c.set(bx, by - 3, bz, Canvas.hanging(lantern));
            }
        }
        c.blob(x, y + height + 1, z, crown, 3, leaf, random);
    }

    /** Das Gerippe eines Riesen, halb im Sand. */
    private static void skeleton(Canvas c, int x, int y, int z) {
        for (int i = -5; i <= 5; i++) {
            int spine = y + 6 - i * i / 9;
            c.set(x + i, spine, z + 1, Canvas.log(Blocks.BONE_BLOCK, Direction.Axis.X));
            if (i % 2 == 0) {
                continue;
            }
            c.set(x + i, spine + 1, z + 1, Blocks.BONE_BLOCK);
            double width = 4.3 - Math.abs(i) * 0.35;
            for (int side = -1; side <= 1; side += 2) {
                for (int s = 1; s <= 24; s++) {
                    double a = s / 24.0 * Math.PI * 0.62;
                    int rz = (int) Math.round(z + 1 + side * Math.sin(a) * width);
                    int ry = (int) Math.round(y + 0.5 + (spine - y) * Math.max(0, Math.cos(a) * 0.75 + 0.25));
                    c.set(x + i, ry, rz, Blocks.BONE_BLOCK);
                }
            }
        }
        // Schädel mit leeren Augen, der Schwanz verschwindet im Sand.
        c.fill(x + 6, y + 1, z - 1, x + 9, y + 4, z + 3, Blocks.BONE_BLOCK);
        c.fill(x + 6, y + 5, z, x + 8, y + 5, z + 2, Blocks.BONE_BLOCK);
        c.clear(x + 7, y + 1, z, x + 9, y + 1, z + 2);
        c.clear(x + 8, y + 3, z - 1, x + 8, y + 3, z - 1);
        c.clear(x + 8, y + 3, z + 3, x + 8, y + 3, z + 3);
        for (int i = 6; i <= 9; i++) {
            c.set(x - i, y + Math.max(1, 9 - i), z + 1 + (i - 5) / 2, Blocks.BONE_BLOCK);
            c.set(x - i, y + Math.max(0, 8 - i), z + 1 + (i - 5) / 2, Blocks.BONE_BLOCK);
        }
        c.foundation(x + 6, y, z - 1, x + 9, z + 3, Blocks.SANDSTONE);
    }

    private static double rough(RandomSource random, double amount) {
        return (random.nextDouble() - 0.5) * amount;
    }

    /** Ein Berggipfel mit Schneekappe und Eiszungen. */
    private static void peak(Canvas c, int x, int y, int z, RandomSource random) {
        int height = 15;
        for (int i = -1; i <= height; i++) {
            double r = 5.6 * Math.pow(1 - i / (height + 1.0), 0.85) + 0.4;
            int bend = i / 6;
            for (int dx = -7; dx <= 7; dx++) {
                for (int dz = -7; dz <= 7; dz++) {
                    double a = Math.atan2(dz, dx);
                    double edge = r * (1 + 0.16 * Math.sin(a * 3 + 1) + 0.1 * Math.sin(a * 7 + i * 0.4));
                    double d = Math.hypot(dx, dz);
                    if (d > edge) {
                        continue;
                    }
                    boolean ridge = Math.sin(a * 7 + i * 0.4) > 0.75 && i > 3;
                    BlockState state = i > height * 0.55 + rough(random, 3) ? Blocks.SNOW_BLOCK.defaultBlockState()
                            : ridge ? Blocks.PACKED_ICE.defaultBlockState()
                            : (random.nextInt(4) == 0 ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState();
                    c.set(x + dx + bend, y + i, z + dz, state);
                }
            }
        }
        for (int dx = -7; dx <= 9; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                for (int i = height + 1; i > 1; i--) {
                    BlockState below = c.get(x + dx, y + i - 1, z + dz);
                    if (!below.isAir()) {
                        if (below.is(Blocks.STONE) || below.is(Blocks.ANDESITE) || below.is(Blocks.SNOW_BLOCK)) {
                            c.soft(x + dx, y + i, z + dz, Blocks.SNOW.defaultBlockState().setValue(BlockStateProperties.LAYERS, 1 + random.nextInt(3)));
                        }
                        break;
                    }
                }
            }
        }
    }

    private static void giantMushroom(Canvas c, int x, int y, int z, RandomSource random) {
        int height = 12;
        BlockState stem = Blocks.MUSHROOM_STEM.defaultBlockState();
        for (int i = -1; i <= height; i++) {
            c.disc(x, y + i, z, i < 2 ? 2.3 : i > height - 2 ? 2 : 1.5, stem);
        }
        c.ring(x, y + height - 3, z, 2.6, stem);
        // Der Schirm: innen leuchtende Lamellen, außen ein brauner Hut mit hängendem Rand.
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > 7.6) {
                    continue;
                }
                int top = y + height + 4 - (int) Math.round(d * d * 0.085);
                c.set(x + dx, top, z + dz, Blocks.BROWN_MUSHROOM_BLOCK);
                c.set(x + dx, top - 1, z + dz, d > 6.6 ? Blocks.BROWN_MUSHROOM_BLOCK : (dx + dz & 3) == 0 && d > 2.5 ? Blocks.SHROOMLIGHT : Blocks.MUSHROOM_STEM);
            }
        }
        for (int i = 0; i < 3; i++) {
            double a = i * 2.1 + 0.9 + random.nextDouble();
            c.mushroom(x + (int) Math.round(Math.sin(a) * 4), y, z + (int) Math.round(Math.cos(a) * 4), 2 + random.nextInt(2), 1, true);
        }
    }

    private static void lighthouse(Canvas c, int x, int floor, int z, RandomSource random) {
        for (int i = floor - 1; i <= -1; i++) {
            double r = 4.4 + (floor + 1 - i) * -0.05;
            for (int dx = -5; dx <= 5; dx++) {
                for (int dz = -5; dz <= 5; dz++) {
                    if (Math.hypot(dx, dz) <= r + rough(random, i == -1 ? 0 : 1.6)) {
                        c.set(x + dx, i, z + dz, random.nextInt(3) == 0 ? Blocks.MOSSY_COBBLESTONE : random.nextBoolean() ? Blocks.STONE : Blocks.ANDESITE);
                    }
                }
            }
        }
        int height = 13;
        for (int i = 0; i < height; i++) {
            c.disc(x, i, z, i < 5 ? 2.3 : 1.9, (i / 3 % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.RED_CONCRETE).defaultBlockState());
        }
        c.disc(x, height, z, 2.9, Blocks.STONE_BRICKS.defaultBlockState());
        c.ring(x, height + 1, z, 2.9, Blocks.IRON_BARS.defaultBlockState());
        c.fill(x - 1, height + 1, z - 1, x + 1, height + 3, z + 1, Blocks.GLASS);
        c.set(x, height + 3, z, Blocks.SEA_LANTERN);
        c.disc(x, height + 4, z, 2.3, Blocks.RED_CONCRETE.defaultBlockState());
        c.disc(x, height + 5, z, 1.2, Blocks.RED_CONCRETE.defaultBlockState());
        c.set(x, height + 6, z, Blocks.RED_CONCRETE);
        c.set(x, height + 7, z, Blocks.LIGHTNING_ROD);
        for (int i = 4; i < height; i += 4) {
            c.set(x, i, z - (i < 5 ? 2 : 1), Blocks.LIGHT_BLUE_STAINED_GLASS);
        }
        // Innen führt eine Leiter hinauf zum Umgang.
        c.clear(x, 0, z - 1, x, 1, z - 1);
        c.door(x, 0, z - 2, Blocks.SPRUCE_DOOR, Direction.SOUTH);
        c.fill(x, 0, z, x, height + 2, z, Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        c.clear(x, height + 1, z - 1, x, height + 2, z - 1);
    }

    /** Schräge Kristalle, die aus einem Punkt wachsen. */
    private static void crystals(Canvas c, int x, int y, int z, BlockState crystal, BlockState base, RandomSource random) {
        c.disc(x, y, z, 4.6, base);
        c.disc(x, y + 1, z, 3, base);
        spike(c, x, y, z, 0.08, 1, 0.05, 16, 2.1, crystal);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + 0.35 + rough(random, 0.4);
            double lean = 0.45 + random.nextDouble() * 0.5;
            spike(c, x + Math.sin(a) * 1.2, y, z + Math.cos(a) * 1.2, Math.sin(a) * lean, 1, Math.cos(a) * lean, 6 + random.nextInt(5), 1.35, crystal);
        }
    }

    private static void spike(Canvas c, double x, double y, double z, double dx, double dy, double dz, double length, double girth, BlockState state) {
        double norm = Math.sqrt(dx * dx + dy * dy + dz * dz);
        for (double t = 0; t <= length; t += 0.5) {
            double r = girth * Math.min(1, (length - t) / length * 1.7);
            double px = x + dx / norm * t;
            double py = y + dy / norm * t;
            double pz = z + dz / norm * t;
            int reach = (int) Math.ceil(r);
            for (int ox = -reach; ox <= reach; ox++) {
                for (int oy = -reach; oy <= reach; oy++) {
                    for (int oz = -reach; oz <= reach; oz++) {
                        if (ox * ox + oy * oy + oz * oz <= r * r + 0.1) {
                            c.set((int) Math.round(px + ox), (int) Math.round(py + oy), (int) Math.round(pz + oz), state);
                        }
                    }
                }
            }
        }
    }

    private static void cloudRing(Canvas c, int x, int y, int z, double radius) {
        for (int i = 0; i < 120; i++) {
            double a = i * Math.PI / 60;
            if (Math.sin(a * 2 + 0.6) > 0.8) {
                continue;
            }
            double thick = 0.9 + 0.5 * Math.sin(a * 5);
            int px = (int) Math.round(x + Math.sin(a) * radius);
            int pz = (int) Math.round(z + Math.cos(a) * radius);
            int py = (int) Math.round(y + Math.sin(a) * 2);
            c.soft(px, py, pz, ModContent.CLOUD.get().defaultBlockState());
            if (thick > 0.9) {
                c.soft(px, py + 1, pz, ModContent.CLOUD.get().defaultBlockState());
                c.soft((int) Math.round(x + Math.sin(a) * (radius + 1)), py, (int) Math.round(z + Math.cos(a) * (radius + 1)), ModContent.CLOUD.get().defaultBlockState());
            }
        }
    }

    /** Ein Heißluftballon, der am Boden vertäut ist. */
    private static void balloon(Canvas c, int x, int y, int z) {
        double cy = y + 14.5;
        for (int dy = -7; dy <= 5; dy++) {
            double r = dy >= 0 ? Math.sqrt(Math.max(0, 30 - dy * dy)) : 5.4 * Math.pow(1 + dy / 8.0, 0.62);
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -6; dz <= 6; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > r || d < r - 1.6 && dy < 4) {
                        continue;
                    }
                    int stripe = Math.floorMod((int) Math.floor((Math.atan2(dz, dx) + 0.2) / Math.PI * 6), 3);
                    c.set(x + dx, (int) cy + dy, z + dz, dy == -1 ? Blocks.YELLOW_WOOL : stripe == 0 ? Blocks.RED_WOOL : stripe == 1 ? Blocks.WHITE_WOOL : Blocks.ORANGE_WOOL);
                }
            }
        }
        int basket = y + 3;
        c.fill(x - 1, basket, z - 1, x + 1, basket, z + 1, Blocks.SPRUCE_PLANKS);
        c.walls(x - 1, basket + 1, z - 1, x + 1, basket + 1, z + 1, Blocks.SPRUCE_TRAPDOOR);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                c.fill(x + sx, basket + 1, z + sz, x + sx, (int) cy - 7, z + sz, Blocks.SPRUCE_FENCE);
                c.fill(x + sx * 3, y + 1, z + sz * 3, x + sx * 3, y + 1, z + sz * 3, Blocks.SPRUCE_FENCE);
                c.set(x + sx * 2, y + 2, z + sz * 2, Blocks.CHAIN);
                c.set(x + sx * 2, y + 1, z + sz * 2, Blocks.CHAIN);
                c.set(x + sx * 2, y + 3, z + sz * 2, Canvas.slab(Blocks.SPRUCE_SLAB, true));
            }
        }
        c.set(x, basket + 1, z, Blocks.CAMPFIRE);
        c.fill(x + 3, y + 1, z, x + 3, basket, z, Blocks.SPRUCE_LOG);
        c.fill(x + 2, y + 1, z, x + 2, basket, z, Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        c.clear(x + 1, basket + 1, z, x + 1, basket + 1, z);
    }

    /** Ein kleiner Vulkan, die Lava steht sicher im Krater. */
    private static void volcano(Canvas c, int x, int y, int z, RandomSource random) {
        int height = 14;
        for (int i = -1; i <= height; i++) {
            double r = 6.6 - i * 0.29 - (i > 8 ? 0.2 : 0);
            for (int dx = -7; dx <= 7; dx++) {
                for (int dz = -7; dz <= 7; dz++) {
                    double a = Math.atan2(dz, dx);
                    double d = Math.hypot(dx, dz);
                    double edge = i >= height - 1 ? r : r + 0.7 * Math.sin(a * 4 + 0.7) + rough(random, 0.7);
                    if (d > edge) {
                        continue;
                    }
                    if (i >= height - 1 && d < 1.5) {
                        c.set(x + dx, y + i, z + dz, i == height ? Canvas.AIR : Blocks.LAVA.defaultBlockState());
                        continue;
                    }
                    // Glühende Adern laufen von oben herab.
                    boolean vein = Math.sin(a * 4 + 0.7 + i * 0.25) > 0.86 && i > 1;
                    c.set(x + dx, y + i, z + dz, vein ? random.nextInt(4) == 0 ? Blocks.SHROOMLIGHT : Blocks.MAGMA_BLOCK
                            : random.nextInt(3) == 0 ? Blocks.BASALT : random.nextInt(3) == 0 ? Blocks.SMOOTH_BASALT : Blocks.BLACKSTONE);
                }
            }
        }
    }

    /** Ein Tafelberg mit Terrassen und Überhang. */
    private static void butte(Canvas c, int x, int y, int z, RandomSource random) {
        int height = 15;
        for (int i = -1; i <= height; i++) {
            double r = i < 3 ? 5.8 - i * 0.4 : i < 11 ? 4.1 : 4.7;
            for (int dx = -7; dx <= 7; dx++) {
                for (int dz = -7; dz <= 7; dz++) {
                    double a = Math.atan2(dz, dx);
                    if (Math.hypot(dx, dz) <= r + 0.55 * Math.sin(a * 5 + 0.4) + 0.35 * Math.sin(a * 9)) {
                        c.set(x + dx, y + i, z + dz, i == height ? Blocks.RED_SAND.defaultBlockState() : IslandBuilder.band(y + i));
                    }
                }
            }
        }
        c.fill(x + 1, y + height + 1, z + 1, x + 1, y + height + 3, z + 1, Blocks.CACTUS);
        c.soft(x - 2, y + height + 1, z, Blocks.DEAD_BUSH.defaultBlockState());
        c.soft(x, y + height + 1, z - 2, Blocks.DEAD_BUSH.defaultBlockState());
    }

    /** Ein zerbrochenes Tor, größer als alles, was im Ende sonst steht. */
    private static void ring(Canvas c, int x, int y, int z, RandomSource random) {
        c.foundation(x - 5, y, z - 1, x + 5, z + 1, Blocks.END_STONE_BRICKS);
        int cy = y + 8;
        for (int dx = -9; dx <= 9; dx++) {
            for (int dy = -8; dy <= 9; dy++) {
                double d = Math.hypot(dx, dy);
                double a = Math.atan2(dx, dy);
                boolean gap = a > 0.5 && a < 1.05;
                if (d > 6.2 && d <= 8.3 && !gap) {
                    boolean rune = d < 7.2 && Math.floorMod((int) Math.floor(a * 4), 3) == 0;
                    c.set(x + dx, cy + dy, z, rune ? Blocks.CRYING_OBSIDIAN : Blocks.PURPUR_BLOCK);
                    if (d > 7) {
                        c.set(x + dx, cy + dy, z - 1, random.nextInt(3) == 0 ? Blocks.PURPUR_PILLAR : Blocks.END_STONE_BRICKS);
                        c.set(x + dx, cy + dy, z + 1, Blocks.END_STONE_BRICKS);
                    }
                } else if (d <= 6.2 && Math.sin(d * 1.6 + a * 2) > -0.25) {
                    c.set(x + dx, cy + dy, z, d < 2.6 ? Blocks.MAGENTA_STAINED_GLASS : Blocks.PURPLE_STAINED_GLASS);
                }
            }
        }
        // Die Bruchstücke schweben noch dort, wo sie herausgebrochen sind.
        c.fill(x + 7, cy + 7, z, x + 8, cy + 8, z, Blocks.PURPUR_BLOCK);
        c.set(x + 9, cy + 5, z - 1, Blocks.END_STONE_BRICKS);
        c.set(x + 6, cy + 10, z + 1, Blocks.PURPUR_BLOCK);
        c.clear(x - 1, y + 1, z, x + 1, y + 3, z);
    }
}
