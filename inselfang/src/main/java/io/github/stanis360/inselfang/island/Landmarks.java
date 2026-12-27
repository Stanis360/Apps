package io.github.stanis360.inselfang.island;

import static io.github.stanis360.inselfang.island.Canvas.AIR;
import static io.github.stanis360.inselfang.island.Canvas.hanging;
import static io.github.stanis360.inselfang.island.Canvas.leaves;
import static io.github.stanis360.inselfang.island.Canvas.log;
import static io.github.stanis360.inselfang.island.Canvas.slab;
import static io.github.stanis360.inselfang.island.Canvas.stairs;
import static io.github.stanis360.inselfang.island.Canvas.stairsDown;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Fundorte der Inseln bis Windenstufe 2. */
final class Landmarks {
    private Landmarks() {}

    /** Satteldach, First in Richtung z. */
    static void gable(Canvas c, int x0, int x1, int y, int z0, int z1, Block stair, Block slab, Block fill) {
        int layers = (x1 - x0 + 1) / 2;
        for (int i = 0; i < layers; i++) {
            for (int z = z0; z <= z1; z++) {
                c.set(x0 + i, y + i, z, stairs(stair, Direction.EAST));
                c.set(x1 - i, y + i, z, stairs(stair, Direction.WEST));
                if ((z == z0 + 1 || z == z1 - 1) && x0 + i + 1 <= x1 - i - 1) {
                    c.fill(x0 + i + 1, y + i, z, x1 - i - 1, y + i, z, fill);
                }
            }
        }
        if ((x1 - x0) % 2 == 0) {
            c.fill(x0 + layers, y + layers, z0, x0 + layers, y + layers, z1, slab(slab, false));
        }
    }

    static BlockState trapdoor(Block block, Direction facing) {
        return block.defaultBlockState().setValue(TrapDoorBlock.FACING, facing).setValue(TrapDoorBlock.OPEN, true);
    }

    static BlockState lit(Block block) {
        return block.defaultBlockState().setValue(BlockStateProperties.LIT, true);
    }

    // ---------------------------------------------------------------- Wiese

    static void well(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 2, y, z - 2, x + 2, z + 2, Blocks.COBBLESTONE);
        c.walls(x - 1, y + 1, z - 1, x + 1, y + 1, z + 1, Blocks.STONE_BRICKS);
        for (int i = 0; i < 6; i++) {
            c.set(x - 1 + r.nextInt(3), y + 1, z - 1 + 2 * r.nextInt(2), Blocks.MOSSY_STONE_BRICKS);
        }
        // Statt Wasser liegt unten im Brunnen etwas.
        c.treasure(x, y, z);
        c.set(x, y + 1, z, AIR);
        c.posts(x - 1, y + 2, z - 1, x + 1, y + 3, z + 1, Blocks.OAK_FENCE);
        c.fill(x - 1, y + 4, z - 1, x + 1, y + 4, z + 1, slab(Blocks.SPRUCE_SLAB, true));
        for (int i = -2; i <= 2; i++) {
            c.set(x + i, y + 4, z - 2, stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
            c.set(x + i, y + 4, z + 2, stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH));
        }
        for (int i = -1; i <= 1; i++) {
            c.set(x - 2, y + 4, z + i, stairs(Blocks.SPRUCE_STAIRS, Direction.EAST));
            c.set(x + 2, y + 4, z + i, stairs(Blocks.SPRUCE_STAIRS, Direction.WEST));
        }
        c.set(x, y + 5, z, slab(Blocks.SPRUCE_SLAB, false));
        c.set(x, y + 3, z, hanging(Blocks.LANTERN));
    }

    static void hayfield(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 3, y - 1, z - 3, x + 3, z + 3, Blocks.DIRT);
        c.walls(x - 3, y + 1, z - 3, x + 3, y + 1, z + 3, Blocks.OAK_FENCE);
        c.set(x, y + 1, z - 3, AIR);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                c.set(x + dx, y, z + dz, Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7));
                Block crop = dx < 0 ? Blocks.WHEAT : dx > 0 ? Blocks.CARROTS : null;
                if (crop != null) {
                    c.set(x + dx, y + 1, z + dz, crop.defaultBlockState().setValue(BlockStateProperties.AGE_7, dz % 2 == 0 ? 7 : 5));
                }
            }
        }
        c.fill(x, y, z - 2, x, y, z + 1, Blocks.WATER);
        c.set(x, y, z + 2, Blocks.DIRT);
        c.treasure(x, y + 1, z + 2);
        c.set(x + 2, y + 1, z + 2, Blocks.HAY_BLOCK);
        c.set(x - 2, y + 1, z + 2, Blocks.HAY_BLOCK);
        c.fill(x - 2, y + 2, z + 2, x - 2, y + 2, z + 2, Blocks.HAY_BLOCK);
        // Vogelscheuche
        c.fill(x + 2, y + 2, z + 2, x + 2, y + 3, z + 2, Blocks.OAK_FENCE);
        c.set(x + 1, y + 3, z + 2, Blocks.OAK_FENCE);
        c.set(x + 3, y + 3, z + 2, Blocks.OAK_FENCE);
        c.set(x + 2, y + 4, z + 2, Blocks.CARVED_PUMPKIN);
    }

    static void windmill(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 3, y, z - 3, x + 3, z + 3, Blocks.COBBLESTONE);
        c.clear(x - 4, y + 1, z - 5, x + 4, y + 16, z + 4);
        for (int i = 1; i <= 10; i++) {
            int w = i < 4 ? 3 : 2;
            c.walls(x - w, y + i, z - w, x + w, y + i, z + w, i < 4 ? Blocks.STONE_BRICKS : Blocks.WHITE_TERRACOTTA);
            c.posts(x - w, y + i, z - w, x + w, y + i, z + w, i < 4 ? Blocks.COBBLESTONE : Blocks.STRIPPED_SPRUCE_LOG);
        }
        c.fill(x - 2, y + 4, z - 2, x + 2, y + 4, z + 2, Blocks.SPRUCE_PLANKS);
        gable(c, x - 3, x + 3, y + 11, z - 3, z + 3, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, Blocks.DARK_OAK_PLANKS);
        c.door(x, y + 1, z - 3, Blocks.SPRUCE_DOOR, Direction.SOUTH);
        c.set(x - 2, y + 2, z - 3, Blocks.GLASS_PANE);
        c.set(x + 2, y + 2, z - 3, Blocks.GLASS_PANE);
        c.set(x - 2, y + 6, z, Blocks.GLASS_PANE);
        c.set(x + 2, y + 6, z, Blocks.GLASS_PANE);
        // Flügel
        c.set(x, y + 9, z - 3, log(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Z));
        c.set(x, y + 9, z - 4, Blocks.DARK_OAK_PLANKS);
        for (int i = 1; i <= 5; i++) {
            c.set(x + i, y + 9 + i, z - 4, Blocks.SPRUCE_FENCE);
            c.set(x - i, y + 9 - i, z - 4, Blocks.SPRUCE_FENCE);
            c.set(x + i, y + 9 - i, z - 4, Blocks.SPRUCE_FENCE);
            c.set(x - i, y + 9 + i, z - 4, Blocks.SPRUCE_FENCE);
            if (i > 1) {
                c.set(x + i - 1, y + 9 + i, z - 4, Blocks.WHITE_WOOL);
                c.set(x - i + 1, y + 9 - i, z - 4, Blocks.WHITE_WOOL);
                c.set(x + i, y + 10 - i, z - 4, Blocks.WHITE_WOOL);
                c.set(x - i, y + 8 + i, z - 4, Blocks.WHITE_WOOL);
            }
        }
        // Leiter an der hinteren Wand, durch eine Luke nach oben
        for (int i = 1; i <= 4; i++) {
            c.set(x + 1, y + i, z + 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
            c.set(x + 1, y + i, z + 2, i < 4 ? Blocks.COBBLESTONE : Blocks.WHITE_TERRACOTTA);
        }
        c.fill(x - 2, y + 1, z + 1, x - 1, y + 1, z + 2, Blocks.HAY_BLOCK);
        c.set(x + 1, y + 1, z - 2, Blocks.GRINDSTONE.defaultBlockState());
        c.set(x, y + 3, z, hanging(Blocks.LANTERN));
        c.treasure(x - 1, y + 5, z + 1);
        c.chest(x - 2, y + 2, z + 2);
        c.set(x, y + 10, z, hanging(Blocks.LANTERN));
        c.set(x, y + 11, z, Blocks.DARK_OAK_PLANKS);
    }

    // ---------------------------------------------------------------- Wüste

    static void oasis(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 3, y - 2, z - 3, x + 3, z + 3, Blocks.SANDSTONE);
        c.fill(x - 3, y - 1, z - 3, x + 3, y - 1, z + 3, Blocks.SANDSTONE);
        c.disc(x, y, z, 3.4, Blocks.GRASS_BLOCK.defaultBlockState());
        c.disc(x, y, z, 2.3, Blocks.WATER.defaultBlockState());
        c.set(x, y, z, Blocks.GRASS_BLOCK);
        c.treasure(x, y + 1, z);
        c.set(x + 1, y + 1, z - 1, Blocks.LILY_PAD);
        c.set(x - 1, y + 1, z + 1, Blocks.LILY_PAD);
        c.palm(x - 3, y, z + 1, 5, r);
        c.palm(x + 2, y, z + 3, 6, r);
        for (int[] p : new int[][] {{3, 0}, {-2, -2}, {0, 3}}) {
            c.set(x + p[0], y, z + p[1], Blocks.GRASS_BLOCK);
            for (int i = 1; i <= 2 + r.nextInt(2); i++) {
                c.soft(x + p[0], y + i, z + p[1], Blocks.SUGAR_CANE.defaultBlockState());
            }
        }
        c.soft(x + 2, y + 1, z - 2, Blocks.FERN.defaultBlockState());
    }

    static void tomb(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 3, y, z - 3, x + 3, z + 3, Blocks.SANDSTONE);
        for (int i = 0; i < 3; i++) {
            c.fill(x - 3 + i, y + 1 + i, z - 3 + i, x + 3 - i, y + 1 + i, z + 3 - i, i == 1 ? Blocks.SMOOTH_SANDSTONE : Blocks.SANDSTONE);
        }
        c.set(x, y + 4, z, Blocks.CHISELED_SANDSTONE);
        c.clear(x - 1, y + 1, z - 1, x + 1, y + 2, z + 1);
        c.clear(x, y + 1, z - 3, x, y + 2, z - 2);
        c.set(x - 1, y + 1, z - 3, Blocks.CHISELED_SANDSTONE);
        c.set(x + 1, y + 1, z - 3, Blocks.CHISELED_SANDSTONE);
        c.set(x - 1, y + 2, z - 3, Blocks.SOUL_LANTERN);
        c.set(x + 1, y + 2, z - 3, Blocks.SOUL_LANTERN);
        c.set(x, y, z, Blocks.BLUE_TERRACOTTA);
        c.treasure(x, y + 1, z + 1);
        c.set(x - 1, y + 1, z, Blocks.DECORATED_POT);
        c.set(x + 1, y + 1, z + 1, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
    }

    static void pyramid(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 5, y, z - 5, x + 5, z + 5, Blocks.SANDSTONE);
        for (int i = 0; i < 6; i++) {
            int w = 5 - i;
            c.fill(x - w, y + 1 + i, z - w, x + w, y + 1 + i, z + w, i % 2 == 0 ? Blocks.SANDSTONE : Blocks.CUT_SANDSTONE);
        }
        c.set(x, y + 6, z, Blocks.GOLD_BLOCK);
        // Kammer
        c.clear(x - 2, y + 1, z - 2, x + 2, y + 3, z + 2);
        c.fill(x - 2, y, z - 2, x + 2, y, z + 2, Blocks.SMOOTH_SANDSTONE);
        for (int i = -2; i <= 2; i++) {
            c.set(x + i, y, z, Blocks.ORANGE_TERRACOTTA);
            c.set(x, y, z + i, Blocks.ORANGE_TERRACOTTA);
        }
        c.set(x, y, z, Blocks.BLUE_TERRACOTTA);
        c.posts(x - 2, y + 1, z - 2, x + 2, y + 3, z + 2, Blocks.CHISELED_SANDSTONE);
        // Eingang
        c.clear(x, y + 1, z - 5, x, y + 2, z - 3);
        c.fill(x - 1, y + 1, z - 5, x - 1, y + 3, z - 4, Blocks.CUT_SANDSTONE);
        c.fill(x + 1, y + 1, z - 5, x + 1, y + 3, z - 4, Blocks.CUT_SANDSTONE);
        c.fill(x, y + 3, z - 5, x, y + 3, z - 4, Blocks.ORANGE_TERRACOTTA);
        for (int side : new int[] {-4, 4}) {
            c.fill(x + side, y + 1, z - 5, x + side, y + 4, z - 5, Blocks.CUT_SANDSTONE);
            c.set(x + side, y + 5, z - 5, Blocks.LANTERN);
        }
        c.set(x, y + 3, z, hanging(Blocks.LANTERN));
        c.treasure(x, y + 1, z + 2);
        c.chest(x - 2, y + 1, z);
        c.set(x + 2, y + 1, z, Blocks.DECORATED_POT);
        c.set(x + 1, y + 1, z + 2, Blocks.DECORATED_POT);
    }

    // ---------------------------------------------------------------- Schnee

    static void igloo(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 3, y, z - 3, x + 3, z + 3, Blocks.SNOW_BLOCK);
        for (int dy = 1; dy <= 4; dy++) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz + (dy - 0.6) * (dy - 0.6));
                    if (d < 3.6) {
                        c.set(x + dx, y + dy, z + dz, d > 2.6 ? (r.nextInt(6) == 0 ? Blocks.PACKED_ICE : Blocks.SNOW_BLOCK).defaultBlockState() : AIR);
                    }
                }
            }
        }
        c.clear(x, y + 1, z - 4, x, y + 2, z - 2);
        c.fill(x - 1, y + 1, z - 4, x - 1, y + 2, z - 3, Blocks.SNOW_BLOCK);
        c.fill(x + 1, y + 1, z - 4, x + 1, y + 2, z - 3, Blocks.SNOW_BLOCK);
        c.fill(x - 1, y + 3, z - 4, x + 1, y + 3, z - 3, Blocks.SNOW_BLOCK);
        c.set(x, y, z, Blocks.PACKED_ICE);
        c.fill(x - 1, y + 1, z - 1, x + 1, y + 1, z + 1, Blocks.LIGHT_GRAY_CARPET);
        c.set(x + 1, y + 1, z + 1, Blocks.FURNACE);
        c.set(x - 1, y + 1, z + 1, Blocks.LANTERN);
        c.treasure(x, y + 1, z + 2);
    }

    static void iceSpikes(Canvas c, int x, int y, int z, RandomSource r) {
        int[][] spikes = {{0, 1, 12}, {-2, -1, 7}, {2, -1, 5}, {-2, 3, 5}, {3, 2, 8}};
        for (int[] s : spikes) {
            for (int i = 0; i <= s[2]; i++) {
                double width = (1 - i / (double) s[2]) * (s[2] > 9 ? 2 : 1.3);
                c.disc(x + s[0], y + i, z + s[1], width, (i > s[2] / 2 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE).defaultBlockState());
            }
        }
        // Höhle im großen Zapfen
        c.clear(x, y + 1, z - 1, x, y + 2, z);
        c.treasure(x, y + 1, z + 1);
        c.set(x, y + 2, z + 1, AIR);
        c.set(x, y + 3, z + 1, Blocks.SEA_LANTERN);
    }

    static void lodge(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 4, y, z - 3, x + 4, z + 4, Blocks.COBBLESTONE);
        c.clear(x - 5, y + 1, z - 5, x + 5, y + 10, z + 5);
        c.fill(x - 3, y, z - 2, x + 3, y, z + 3, Blocks.SPRUCE_PLANKS);
        for (int i = 1; i <= 4; i++) {
            c.fill(x - 4, y + i, z - 3, x + 4, y + i, z - 3, log(Blocks.SPRUCE_LOG, Direction.Axis.X));
            c.fill(x - 4, y + i, z + 4, x + 4, y + i, z + 4, log(Blocks.SPRUCE_LOG, Direction.Axis.X));
            c.fill(x - 4, y + i, z - 2, x - 4, y + i, z + 3, log(Blocks.SPRUCE_LOG, Direction.Axis.Z));
            c.fill(x + 4, y + i, z - 2, x + 4, y + i, z + 3, log(Blocks.SPRUCE_LOG, Direction.Axis.Z));
        }
        gable(c, x - 5, x + 5, y + 5, z - 4, z + 5, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, Blocks.STRIPPED_SPRUCE_LOG);
        for (int i = 0; i < 5; i++) {
            for (int dz = -4; dz <= 5; dz++) {
                c.soft(x - 5 + i, y + 6 + i, z + dz, Blocks.SNOW.defaultBlockState());
                c.soft(x + 5 - i, y + 6 + i, z + dz, Blocks.SNOW.defaultBlockState());
            }
        }
        c.door(x, y + 1, z - 3, Blocks.SPRUCE_DOOR, Direction.SOUTH);
        for (int side : new int[] {-1, 1}) {
            c.set(x + side * 2, y + 2, z - 3, Blocks.GLASS_PANE);
            c.set(x + side * 3, y + 2, z - 3, Blocks.GLASS_PANE);
            c.fill(x + side * 4, y + 2, z, x + side * 4, y + 2, z + 1, Blocks.GLASS_PANE);
            c.set(x + side, y + 3, z - 4, hanging(Blocks.LANTERN));
            c.set(x + side, y + 4, z - 4, slab(Blocks.SPRUCE_SLAB, false));
        }
        // Kamin
        c.fill(x - 1, y, z + 4, x + 1, y + 9, z + 4, Blocks.COBBLESTONE);
        c.set(x, y + 1, z + 4, Blocks.CAMPFIRE);
        c.set(x, y + 2, z + 4, AIR);
        c.set(x, y + 10, z + 4, Blocks.CAMPFIRE);
        c.fill(x - 1, y + 1, z, x + 1, y + 1, z + 2, Blocks.RED_CARPET);
        c.set(x - 3, y + 1, z + 3, Blocks.BOOKSHELF);
        c.set(x - 3, y + 2, z + 3, Blocks.BOOKSHELF);
        c.set(x - 3, y + 1, z - 2, Blocks.CRAFTING_TABLE);
        c.set(x + 3, y + 1, z - 2, Blocks.CARTOGRAPHY_TABLE);
        c.treasure(x + 3, y + 1, z + 3);
        c.chest(x - 3, y + 1, z + 2);
        c.set(x, y + 4, z, hanging(Blocks.LANTERN));
        c.set(x, y + 5, z, log(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X));
        c.fill(x - 4, y + 5, z, x + 4, y + 5, z, log(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X));
    }

    // ---------------------------------------------------------------- Dschungel

    private static Block mossy(RandomSource r) {
        return r.nextInt(5) < 2 ? Blocks.COBBLESTONE : Blocks.MOSSY_COBBLESTONE;
    }

    static void jungleShrine(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 3, y, z - 3, x + 3, z + 3, Blocks.MOSSY_COBBLESTONE);
        c.fill(x - 2, y + 1, z - 2, x + 2, y + 1, z + 3, Blocks.STONE_BRICKS);
        c.fill(x - 1, y + 2, z - 1, x + 1, y + 2, z + 2, Blocks.MOSSY_STONE_BRICKS);
        c.fill(x - 1, y + 1, z - 3, x + 1, y + 1, z - 3, stairs(Blocks.STONE_BRICK_STAIRS, Direction.SOUTH));
        c.fill(x - 1, y + 2, z - 2, x + 1, y + 2, z - 2, stairs(Blocks.MOSSY_STONE_BRICK_STAIRS, Direction.SOUTH));
        for (int dy = 3; dy <= 5; dy++) {
            c.posts(x - 1, y + dy, z - 1, x + 1, y + dy, z + 2, dy == 5 ? Blocks.CHISELED_STONE_BRICKS : Blocks.MOSSY_STONE_BRICKS);
        }
        c.fill(x - 2, y + 6, z - 2, x + 2, y + 6, z + 3, slab(Blocks.MOSSY_COBBLESTONE_SLAB, false));
        c.fill(x - 1, y + 6, z - 1, x + 1, y + 6, z + 2, Blocks.MOSSY_COBBLESTONE);
        c.set(x, y + 7, z, Blocks.OCHRE_FROGLIGHT);
        c.treasure(x, y + 3, z + 1);
        for (int i = 0; i < 9; i++) {
            c.soft(x - 2, y + 5 - i % 4, z - 1 + i % 4, Canvas.vine(Direction.EAST));
            c.soft(x + 2, y + 5 - i % 3, z - 1 + i % 4, Canvas.vine(Direction.WEST));
        }
    }

    static void jungleRuins(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 3, y, z - 3, x + 3, z + 3, Blocks.MOSSY_COBBLESTONE);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean wall = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                int height = !wall || dx == 0 && dz == -3 ? 0 : 1 + r.nextInt(3) + (Math.abs(dx) == 3 && Math.abs(dz) == 3 ? 2 : 0);
                for (int i = 1; i <= height; i++) {
                    c.set(x + dx, y + i, z + dz, mossy(r));
                }
                if (!wall && r.nextInt(3) == 0) {
                    c.set(x + dx, y + 1, z + dz, Blocks.MOSS_CARPET);
                }
            }
        }
        c.set(x, y, z, Blocks.VERDANT_FROGLIGHT);
        c.set(x, y + 1, z, AIR);
        c.treasure(x, y + 1, z + 2);
        c.set(x - 1, y + 1, z + 2, Blocks.CHISELED_STONE_BRICKS);
        c.set(x + 1, y + 1, z + 2, Blocks.CHISELED_STONE_BRICKS);
        c.set(x - 2, y + 1, z + 1, Blocks.DECORATED_POT);
        c.blob(x + 3, y + 5, z + 3, 2, 1.3, leaves(Blocks.JUNGLE_LEAVES), r);
    }

    static void treehouse(Canvas c, int x, int y, int z, RandomSource r) {
        // Dicker Stamm
        c.fill(x, y - 2, z, x + 1, y + 14, z + 1, Blocks.JUNGLE_LOG);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            c.fill(x + side.getStepX() * 2, y, z + side.getStepZ() * 2, x + side.getStepX() * 2, y + 1 + r.nextInt(2), z + side.getStepZ() * 2, Blocks.JUNGLE_WOOD);
        }
        BlockState leaf = leaves(Blocks.JUNGLE_LEAVES);
        c.blob(x, y + 15, z, 4.6, 2.2, leaf, r);
        c.blob(x - 3, y + 12, z + 3, 2.6, 1.6, leaf, r);
        c.blob(x + 4, y + 13, z - 2, 2.6, 1.6, leaf, r);
        // Plattform mit Hütte
        int p = y + 6;
        c.fill(x - 3, p, z - 3, x + 4, p, z + 4, Blocks.JUNGLE_PLANKS);
        c.fill(x, p, z, x + 1, p, z + 1, Blocks.JUNGLE_LOG);
        c.walls(x - 3, p + 1, z - 3, x + 4, p + 1, z + 4, Blocks.BAMBOO_FENCE);
        c.posts(x - 3, p + 1, z - 3, x + 4, p + 4, z + 4, Blocks.STRIPPED_JUNGLE_LOG);
        c.walls(x - 3, p + 1, z + 2, x + 4, p + 3, z + 4, Blocks.BAMBOO_PLANKS);
        c.clear(x - 2, p + 1, z + 3, x + 3, p + 3, z + 3);
        c.clear(x - 1, p + 1, z + 2, x - 1, p + 2, z + 2);
        c.clear(x + 2, p + 1, z + 2, x + 2, p + 2, z + 2);
        c.fill(x - 4, p + 4, z - 4, x + 5, p + 4, z + 5, slab(Blocks.BAMBOO_MOSAIC_SLAB, true));
        c.fill(x - 3, p + 5, z - 3, x + 4, p + 5, z + 4, slab(Blocks.BAMBOO_MOSAIC_SLAB, false));
        c.fill(x, p, z, x + 1, y + 14, z + 1, Blocks.JUNGLE_LOG);
        // Leiter vorne am Stamm
        for (int i = y + 1; i <= p; i++) {
            c.set(x, i, z - 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        }
        c.treasure(x + 3, p + 1, z + 3);
        c.chest(x - 2, p + 1, z + 3);
        c.set(x + 1, p + 3, z + 3, hanging(Blocks.LANTERN));
        c.set(x - 2, p + 3, z - 2, hanging(Blocks.LANTERN));
        c.set(x + 3, p + 3, z - 2, hanging(Blocks.LANTERN));
        c.set(x - 2, y + 1, z - 2, Blocks.MELON);
    }

    // ---------------------------------------------------------------- Pilze

    static void mushroomHouse(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 2, y, z - 2, x + 2, z + 2, Blocks.DARK_OAK_PLANKS);
        for (int i = 1; i <= 4; i++) {
            c.disc(x, y + i, z, 2.4, Blocks.MUSHROOM_STEM.defaultBlockState());
            c.disc(x, y + i, z, 1.5, AIR);
        }
        double[] cap = {4.2, 4.2, 3.6, 2.4};
        for (int i = 0; i < cap.length; i++) {
            c.disc(x, y + 4 + i, z, cap[i], Blocks.RED_MUSHROOM_BLOCK.defaultBlockState());
            if (i == 0) {
                c.disc(x, y + 4, z, 3.2, Blocks.MUSHROOM_STEM.defaultBlockState());
            }
        }
        for (int[] dot : new int[][] {{-3, 5, -2}, {3, 5, -2}, {0, 6, -3}, {-2, 6, 2}, {3, 5, 2}, {1, 7, 1}, {-1, 7, -1}}) {
            c.set(x + dot[0], y + dot[1], z + dot[2], Blocks.WHITE_WOOL);
        }
        c.disc(x, y + 4, z, 1.5, AIR);
        c.door(x, y + 1, z - 2, Blocks.DARK_OAK_DOOR, Direction.SOUTH);
        c.set(x - 2, y + 2, z, Blocks.ORANGE_STAINED_GLASS_PANE);
        c.set(x + 2, y + 2, z, Blocks.ORANGE_STAINED_GLASS_PANE);
        c.set(x, y + 4, z, hanging(Blocks.LANTERN));
        c.set(x - 1, y + 1, z + 1, Blocks.FLOWER_POT);
        c.treasure(x, y + 1, z + 1);
    }

    static void fairyRing(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 3, y, z - 3, x + 3, z + 3, Blocks.DIRT);
        c.fill(x - 3, y, z - 3, x + 3, y, z + 3, Blocks.MYCELIUM);
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            int px = x + (int) Math.round(Math.cos(a) * 3);
            int pz = z + (int) Math.round(Math.sin(a) * 3);
            if (i % 3 == 0) {
                int h = 2 + i / 3 % 2;
                c.fill(px, y + 1, pz, px, y + h, pz, Blocks.MUSHROOM_STEM);
                c.set(px, y + h + 1, pz, i % 2 == 0 ? Blocks.RED_MUSHROOM_BLOCK : Blocks.BROWN_MUSHROOM_BLOCK);
            } else {
                c.soft(px, y + 1, pz, (i % 2 == 0 ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM).defaultBlockState());
            }
        }
        c.disc(x, y, z, 1.5, Blocks.MOSS_BLOCK.defaultBlockState());
        c.set(x, y, z, Blocks.PEARLESCENT_FROGLIGHT);
        c.treasure(x, y + 1, z);
    }

    static void mushroomTower(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 2, y, z - 2, x + 2, z + 2, Blocks.MUSHROOM_STEM);
        for (int i = 1; i <= 17; i++) {
            c.disc(x, y + i, z, 1.5, Blocks.MUSHROOM_STEM.defaultBlockState());
            c.set(x, y + i, z, AIR);
        }
        int[][] caps = {{5, 4, 0}, {10, 3, 1}};
        for (int[] cap : caps) {
            BlockState state = (cap[2] == 0 ? Blocks.BROWN_MUSHROOM_BLOCK : Blocks.RED_MUSHROOM_BLOCK).defaultBlockState();
            c.ring(x, y + cap[0], z, cap[1] + 0.4, state);
            c.ring(x, y + cap[0], z, cap[1] - 0.6, state);
            c.ring(x, y + cap[0], z, cap[1] - 1.5, state);
        }
        double[] top = {4.4, 4.4, 4, 3.2, 1.8};
        for (int i = 0; i < top.length; i++) {
            c.disc(x, y + 15 + i, z, top[i], Blocks.RED_MUSHROOM_BLOCK.defaultBlockState());
            if (i < 3) {
                c.disc(x, y + 15 + i, z, top[i] - 1.1, i == 0 ? Blocks.MUSHROOM_STEM.defaultBlockState() : AIR);
            }
        }
        for (int[] dot : new int[][] {{-4, 16, 0}, {4, 16, 1}, {0, 16, -4}, {1, 16, 4}, {-2, 18, -2}, {2, 18, 2}, {0, 19, 0}}) {
            c.set(x + dot[0], y + dot[1], z + dot[2], Blocks.WHITE_WOOL);
        }
        // Leiter im Stiel
        for (int i = 1; i <= 15; i++) {
            c.set(x, y + i, z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        }
        c.clear(x, y + 1, z - 1, x, y + 2, z - 1);
        c.treasure(x + 2, y + 16, z + 1);
        c.chest(x - 2, y + 16, z + 1);
        c.set(x, y + 17, z + 2, hanging(Blocks.LANTERN));
        c.set(x + 2, y + 6, z, Blocks.LANTERN);
        c.set(x - 2, y + 11, z, Blocks.LANTERN);
    }

    // ---------------------------------------------------------------- Kirschblüten

    static void torii(Canvas c, int x, int y, int z, RandomSource r) {
        for (int dz = -3; dz <= 2; dz++) {
            c.set(x, y, z + dz, Blocks.STONE_BRICKS);
            c.set(x + (dz & 1), y, z + dz, Blocks.POLISHED_ANDESITE);
        }
        for (int side : new int[] {-2, 2}) {
            c.fill(x + side, y, z - 1, x + side, y + 5, z - 1, Blocks.STRIPPED_MANGROVE_LOG);
            c.set(x + side, y + 1, z - 1, Blocks.POLISHED_BLACKSTONE);
        }
        c.fill(x - 3, y + 4, z - 1, x + 3, y + 4, z - 1, log(Blocks.STRIPPED_MANGROVE_LOG, Direction.Axis.X));
        c.fill(x - 3, y + 6, z - 1, x + 3, y + 6, z - 1, log(Blocks.STRIPPED_MANGROVE_LOG, Direction.Axis.X));
        c.set(x, y + 5, z - 1, Blocks.STRIPPED_MANGROVE_LOG);
        c.fill(x - 3, y + 7, z - 1, x + 3, y + 7, z - 1, slab(Blocks.POLISHED_BLACKSTONE_SLAB, false));
        c.set(x - 4, y + 6, z - 1, stairsDown(Blocks.POLISHED_BLACKSTONE_STAIRS, Direction.EAST));
        c.set(x + 4, y + 6, z - 1, stairsDown(Blocks.POLISHED_BLACKSTONE_STAIRS, Direction.WEST));
        c.set(x - 4, y + 7, z - 1, slab(Blocks.POLISHED_BLACKSTONE_SLAB, false));
        c.set(x + 4, y + 7, z - 1, slab(Blocks.POLISHED_BLACKSTONE_SLAB, false));
        c.set(x - 1, y + 3, z - 1, hanging(Blocks.LANTERN));
        c.set(x + 1, y + 3, z - 1, hanging(Blocks.LANTERN));
        // Kleiner Schrein dahinter
        c.foundation(x - 1, y, z + 1, x + 1, z + 3, Blocks.POLISHED_ANDESITE);
        c.treasure(x, y + 1, z + 2);
        c.fill(x - 1, y + 1, z + 3, x + 1, y + 2, z + 3, Blocks.CHERRY_PLANKS);
        c.set(x - 1, y + 1, z + 2, Blocks.CHERRY_FENCE);
        c.set(x + 1, y + 1, z + 2, Blocks.CHERRY_FENCE);
        c.set(x - 1, y + 2, z + 2, Blocks.CHERRY_FENCE);
        c.set(x + 1, y + 2, z + 2, Blocks.CHERRY_FENCE);
        c.fill(x - 2, y + 3, z + 1, x + 2, y + 3, z + 3, slab(Blocks.DARK_PRISMARINE_SLAB, false));
        c.fill(x - 1, y + 3, z + 2, x + 1, y + 3, z + 3, Blocks.DARK_PRISMARINE);
    }

    static void koiPond(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 3, y - 2, z - 3, x + 3, z + 3, Blocks.STONE);
        c.fill(x - 3, y - 1, z - 3, x + 3, y, z + 3, Blocks.GRASS_BLOCK);
        c.fill(x - 3, y - 1, z - 3, x + 3, y - 1, z + 3, Blocks.CLAY);
        c.disc(x, y, z, 3, Blocks.WATER.defaultBlockState());
        c.set(x + 2, y - 1, z + 1, Blocks.SEA_LANTERN);
        c.set(x - 2, y - 1, z - 1, Blocks.SEA_LANTERN);
        c.set(x + 2, y + 1, z - 1, Blocks.LILY_PAD);
        c.set(x + 2, y + 1, z + 1, Blocks.LILY_PAD);
        c.set(x - 2, y + 1, z + 1, Blocks.LILY_PAD);
        // Brücke
        c.set(x, y + 1, z - 3, stairs(Blocks.CHERRY_STAIRS, Direction.SOUTH));
        c.fill(x, y + 1, z - 2, x, y + 1, z + 2, slab(Blocks.CHERRY_SLAB, true));
        c.set(x, y + 1, z + 3, stairs(Blocks.CHERRY_STAIRS, Direction.NORTH));
        c.set(x, y, z, Blocks.STONE_BRICKS);
        c.set(x, y + 1, z, Blocks.CHERRY_PLANKS);
        c.treasure(x, y + 2, z);
        c.set(x - 3, y + 1, z + 3, Blocks.STONE_BRICK_WALL);
        c.set(x - 3, y + 2, z + 3, Blocks.LANTERN);
        c.set(x + 3, y + 1, z - 3, Blocks.STONE_BRICK_WALL);
        c.set(x + 3, y + 2, z - 3, Blocks.LANTERN);
    }

    static void pagoda(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 4, y, z - 4, x + 4, z + 4, Blocks.POLISHED_ANDESITE);
        c.clear(x - 5, y + 1, z - 5, x + 5, y + 20, z + 5);
        int base = y;
        for (int floor = 0; floor < 3; floor++) {
            int w = 3 - floor / 2;
            c.fill(x - w, base, z - w, x + w, base, z + w, Blocks.CHERRY_PLANKS);
            c.walls(x - w, base + 1, z - w, x + w, base + 3, z + w, Blocks.WHITE_TERRACOTTA);
            c.posts(x - w, base + 1, z - w, x + w, base + 3, z + w, Blocks.STRIPPED_MANGROVE_LOG);
            for (int side : new int[] {-1, 1}) {
                c.fill(x - 1, base + 2, z + side * w, x + 1, base + 2, z + side * w, Blocks.CHERRY_FENCE);
                c.fill(x + side * w, base + 2, z - 1, x + side * w, base + 2, z + 1, Blocks.CHERRY_FENCE);
            }
            // Geschwungenes Dach
            int o = w + 2;
            int top = base + 4;
            c.fill(x - w, top, z - w, x + w, top, z + w, Blocks.DARK_PRISMARINE);
            for (int i = -o + 1; i <= o - 1; i++) {
                c.set(x + i, top, z - w - 1, stairs(Blocks.DARK_PRISMARINE_STAIRS, Direction.SOUTH));
                c.set(x + i, top, z + w + 1, stairs(Blocks.DARK_PRISMARINE_STAIRS, Direction.NORTH));
                c.set(x - w - 1, top, z + i, stairs(Blocks.DARK_PRISMARINE_STAIRS, Direction.EAST));
                c.set(x + w + 1, top, z + i, stairs(Blocks.DARK_PRISMARINE_STAIRS, Direction.WEST));
            }
            for (int sx : new int[] {-1, 1}) {
                for (int sz : new int[] {-1, 1}) {
                    c.set(x + sx * o, top, z + sz * o, slab(Blocks.DARK_PRISMARINE_SLAB, true));
                    c.set(x + sx * (w + 1), top, z + sz * (w + 1), slab(Blocks.DARK_PRISMARINE_SLAB, true));
                    c.set(x + sx * o, top - 1, z + sz * o, hanging(Blocks.LANTERN));
                }
            }
            c.set(x, base + 3, z, hanging(Blocks.LANTERN));
            base = top + (floor < 2 ? 0 : 1);
        }
        c.set(x, base, z, Blocks.DARK_PRISMARINE);
        c.fill(x, base + 1, z, x, base + 2, z, Blocks.LIGHTNING_ROD.defaultBlockState());
        c.door(x, y + 1, z - 3, Blocks.CHERRY_DOOR, Direction.SOUTH);
        c.set(x - 1, y + 2, z - 3, Blocks.WHITE_TERRACOTTA);
        c.set(x + 1, y + 2, z - 3, Blocks.WHITE_TERRACOTTA);
        for (int i = y + 1; i <= y + 8; i++) {
            c.set(x, i, z + 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
            c.set(x, i, z + 2, Blocks.WHITE_TERRACOTTA);
        }
        c.treasure(x - 1, y + 9, z);
        c.chest(x + 2, y + 1, z + 2);
        c.fill(x - 1, y + 1, z - 1, x + 1, y + 1, z, Blocks.PINK_CARPET);
    }
}
