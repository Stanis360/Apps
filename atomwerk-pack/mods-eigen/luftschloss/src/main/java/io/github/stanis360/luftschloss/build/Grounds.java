package io.github.stanis360.luftschloss.build;

import io.github.stanis360.luftschloss.plan.Sketch;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Alles rund um das Haus: Garten, Teich, Wege und die schwebende Insel darunter. */
final class Grounds {
    private Grounds() {}

    static void lay(Canvas c, Palette p, RandomSource random, int[][] g) {
        int w = g.length;
        int d = g[0].length;
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                int type = g[x][z];
                if (type == Sketch.GARDEN) {
                    c.set(x, -1, z, Blocks.GRASS_BLOCK);
                } else if (type == Sketch.PATH) {
                    c.set(x, -1, z, path(p, random));
                    c.soft(x, 0, z, Canvas.AIR);
                    c.soft(x, 1, z, Canvas.AIR);
                } else if (type == Sketch.POND) {
                    c.set(x, -2, z, random.nextInt(7) == 0 ? Blocks.SEA_LANTERN : Blocks.SAND);
                    c.set(x, -1, z, Blocks.WATER);
                    boolean shore = shore(g, x, z);
                    if (shore && random.nextInt(4) == 0) {
                        c.soft(x, 0, z, Blocks.LILY_PAD.defaultBlockState());
                    } else {
                        c.soft(x, 0, z, Canvas.AIR);
                    }
                }
            }
        }
        // Teichufer dicht machen, damit nichts ausläuft
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                if (g[x][z] != Sketch.POND) {
                    continue;
                }
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    c.soft(x + side.getStepX(), -1, z + side.getStepZ(), Blocks.GRASS_BLOCK.defaultBlockState());
                }
            }
        }
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                if (g[x][z] != Sketch.GARDEN || !c.empty(x, 0, z)) {
                    continue;
                }
                int open = 0;
                int paths = 0;
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    int n = at(g, x + side.getStepX(), z + side.getStepZ());
                    open += n == 0 ? 1 : 0;
                    paths += n == Sketch.PATH ? 1 : 0;
                }
                if (open > 0) {
                    if (p.modern) {
                        c.set(x, 0, z, Canvas.leaves(p.style.leaves));
                    } else {
                        c.set(x, 0, z, p.fence);
                    }
                    if (paths > 0) {
                        c.set(x, 0, z, p.fence);
                        c.set(x, 1, z, p.modern ? Blocks.SEA_LANTERN : p.lantern);
                    }
                    continue;
                }
                int roll = random.nextInt(100);
                if (roll < 3 && space(c, g, x, z)) {
                    tree(c, p, x, z, random);
                } else if (roll < 14) {
                    c.set(x, 0, z, p.flower(random));
                } else if (roll < 30) {
                    c.set(x, 0, z, Blocks.SHORT_GRASS);
                } else if (roll < 34) {
                    c.set(x, 0, z, Canvas.leaves(p.style.leaves));
                }
                if (c.get(x, 0, z).getBlock() instanceof net.minecraft.world.level.block.DoublePlantBlock) {
                    Block tall = c.get(x, 0, z).getBlock();
                    c.set(x, 0, z, Canvas.AIR);
                    c.tallPlant(x, 0, z, tall);
                }
            }
        }
    }

    static void gate(Canvas c, Palette p, int x, int z) {
        if (!p.modern) {
            c.set(x, 0, z, BuiltIn.gate(p.fence).setValue(FenceGateBlock.FACING, Direction.SOUTH));
        }
    }

    static Block path(Palette p, RandomSource random) {
        return p.modern ? p.plinth.full() : random.nextInt(3) == 0 ? Blocks.COBBLESTONE : Blocks.GRAVEL;
    }

    private static int at(int[][] g, int x, int z) {
        return x < 0 || z < 0 || x >= g.length || z >= g[0].length ? 0 : g[x][z];
    }

    private static boolean shore(int[][] g, int x, int z) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (at(g, x + side.getStepX(), z + side.getStepZ()) != Sketch.POND) {
                return true;
            }
        }
        return false;
    }

    private static boolean space(Canvas c, int[][] g, int x, int z) {
        for (int a = -3; a <= 3; a++) {
            for (int b = -3; b <= 3; b++) {
                int type = at(g, x + a, z + b);
                if (type != 0 && type < Sketch.GARDEN || !c.empty(x + a, 4, z + b)) {
                    return false;
                }
            }
        }
        return true;
    }

    static void tree(Canvas c, Palette p, int x, int z, RandomSource random) {
        int height = 4 + random.nextInt(2);
        if (p.style.trunk == Blocks.CHERRY_LOG) {
            c.cherry(x, -1, z, height, random);
        } else if (p.style.trunk == Blocks.SPRUCE_LOG) {
            c.pine(x, -1, z, height + 3, random);
        } else {
            c.tree(x, -1, z, height, p.style.trunk, p.style.trunk == Blocks.BIRCH_LOG ? Blocks.BIRCH_LEAVES : p.style.leaves, random);
        }
    }

    /** Schwebende Insel unter allem, was am Boden steht. */
    static void island(Canvas c, Palette p, RandomSource random, int margin) {
        Map<Long, Integer> mask = new HashMap<>();
        int x0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int z0 = Integer.MAX_VALUE;
        int z1 = Integer.MIN_VALUE;
        for (long key : c.blocks.keySet().toLongArray()) {
            int y = BlockPos.getY(key);
            if (y > 0 || c.blocks.get(key).isAir()) {
                continue;
            }
            int x = BlockPos.getX(key);
            int z = BlockPos.getZ(key);
            x0 = Math.min(x0, x);
            x1 = Math.max(x1, x);
            z0 = Math.min(z0, z);
            z1 = Math.max(z1, z);
            for (int a = -margin; a <= margin; a++) {
                for (int b = -margin; b <= margin; b++) {
                    double wobble = margin + 0.3 + 0.8 * Math.sin((x + a) * 0.55) * Math.cos((z + b) * 0.6);
                    if (a * a + b * b <= wobble * wobble) {
                        mask.put(BlockPos.asLong(x + a, 0, z + b), 0);
                    }
                }
            }
        }
        if (mask.isEmpty()) {
            return;
        }
        x0 -= margin + 1;
        z0 -= margin + 1;
        x1 += margin + 1;
        z1 += margin + 1;
        int[][] dist = new int[x1 - x0 + 1][z1 - z0 + 1];
        for (int pass = 1; pass <= 14; pass++) {
            for (int x = x0 + 1; x < x1; x++) {
                for (int z = z0 + 1; z < z1; z++) {
                    int i = x - x0;
                    int j = z - z0;
                    if (dist[i][j] == pass - 1 && mask.containsKey(BlockPos.asLong(x, 0, z)) && dist[i - 1][j] >= pass - 1 && dist[i + 1][j] >= pass - 1
                            && dist[i][j - 1] >= pass - 1 && dist[i][j + 1] >= pass - 1) {
                        dist[i][j] = pass;
                    }
                }
            }
        }
        double shift = random.nextDouble() * 50;
        Block stone = p.modern || p.plinth.full() == Blocks.COBBLESTONE ? Blocks.STONE : p.plinth.full();
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int near = dist[x - x0][z - z0];
                if (near == 0) {
                    continue;
                }
                double noise = Math.sin(x * 0.45 + shift) * Math.cos(z * 0.5 - shift) * 1.6 + Math.sin(x * 0.9 - z * 0.7 + shift) * 0.9;
                int depth = (int) Math.max(1, Math.pow(near, 0.95) * 1.15 + noise + (near > 3 ? 1.5 : 0));
                c.soft(x, -1, z, Blocks.GRASS_BLOCK.defaultBlockState());
                for (int y = 2; y <= depth + 1; y++) {
                    BlockState fill = y <= 3 ? Blocks.DIRT.defaultBlockState()
                            : random.nextInt(6) == 0 ? Blocks.ANDESITE.defaultBlockState() : random.nextInt(9) == 0 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : stone.defaultBlockState();
                    c.soft(x, -y, z, fill);
                }
                if (depth > 5 && random.nextInt(30) == 0) {
                    c.soft(x, -depth - 2, z, Canvas.hanging(p.style.lantern == Blocks.SEA_LANTERN ? Blocks.LANTERN : p.style.lantern));
                }
                if (c.empty(x, 0, z) && c.get(x, -1, z).is(Blocks.GRASS_BLOCK)) {
                    int roll = random.nextInt(100);
                    if (roll < 14) {
                        c.set(x, 0, z, Blocks.SHORT_GRASS);
                    } else if (roll < 19 && !(p.flowers.getFirst() instanceof net.minecraft.world.level.block.DoublePlantBlock)) {
                        c.set(x, 0, z, p.flowers.getFirst());
                    }
                }
            }
        }
    }

    /** Zauntore stehen nicht im Stil, weil nur der Garten sie braucht. */
    private static final class BuiltIn {
        static BlockState gate(Block fence) {
            var key = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(fence);
            Block gate = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(key.withPath(path -> path + "_gate"));
            return gate instanceof FenceGateBlock ? gate.defaultBlockState() : Blocks.OAK_FENCE_GATE.defaultBlockState();
        }
    }
}
