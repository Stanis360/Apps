package io.github.stanis360.inselfang.island;

import static io.github.stanis360.inselfang.island.Canvas.AIR;
import static io.github.stanis360.inselfang.island.Canvas.hanging;
import static io.github.stanis360.inselfang.island.Canvas.leaves;
import static io.github.stanis360.inselfang.island.Canvas.log;
import static io.github.stanis360.inselfang.island.Canvas.slab;
import static io.github.stanis360.inselfang.island.Canvas.stairs;
import static io.github.stanis360.inselfang.island.Canvas.stairsDown;

import io.github.stanis360.inselfang.ModContent;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BigDripleafBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;

/** Fundorte der Inseln ab Windenstufe 3, dazu die Pflanzen, die sie mitbenutzen. */
final class MoreLandmarks {
    private static final List<Block> CORAL_BLOCKS = List.of(Blocks.TUBE_CORAL_BLOCK, Blocks.BRAIN_CORAL_BLOCK, Blocks.BUBBLE_CORAL_BLOCK, Blocks.FIRE_CORAL_BLOCK, Blocks.HORN_CORAL_BLOCK);
    private static final List<Block> CORALS = List.of(Blocks.TUBE_CORAL, Blocks.BRAIN_CORAL_FAN, Blocks.BUBBLE_CORAL, Blocks.FIRE_CORAL_FAN, Blocks.HORN_CORAL);

    private MoreLandmarks() {}

    // ---------------------------------------------------------------- Pflanzen

    static void coral(Canvas c, int x, int y, int z, RandomSource r) {
        int kind = r.nextInt(CORALS.size());
        int height = r.nextInt(3);
        for (int i = 1; i <= height; i++) {
            c.set(x, y + i, z, CORAL_BLOCKS.get(kind));
        }
        if (c.get(x, y + height + 1, z).is(Blocks.WATER)) {
            c.set(x, y + height + 1, z, CORALS.get(kind));
        }
    }

    static void azalea(Canvas c, int x, int y, int z, RandomSource r) {
        int height = 3 + r.nextInt(2);
        c.fill(x, y + 1, z, x, y + height, z, Blocks.OAK_LOG);
        c.set(x, y, z, Blocks.ROOTED_DIRT);
        c.blob(x, y + height + 1, z, 2.5, 1.5, leaves(Blocks.FLOWERING_AZALEA_LEAVES), r);
        c.blob(x, y + height, z, 2.7, 1.3, leaves(Blocks.AZALEA_LEAVES), r);
    }

    static void spike(Canvas c, int x, int y, int z, int height) {
        for (int i = 0; i < height; i++) {
            int left = height - 1 - i;
            c.set(x, y + i, z, Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(BlockStateProperties.VERTICAL_DIRECTION, Direction.UP)
                    .setValue(BlockStateProperties.DRIPSTONE_THICKNESS, left == 0 ? DripstoneThickness.TIP : left == 1 ? DripstoneThickness.FRUSTUM
                            : i == 0 ? DripstoneThickness.BASE : DripstoneThickness.MIDDLE));
        }
    }

    static void fungus(Canvas c, int x, int y, int z, int height, boolean warped, RandomSource r) {
        c.fill(x, y + 1, z, x, y + height, z, warped ? Blocks.WARPED_STEM : Blocks.CRIMSON_STEM);
        BlockState wart = (warped ? Blocks.WARPED_WART_BLOCK : Blocks.NETHER_WART_BLOCK).defaultBlockState();
        for (int layer = 0; layer < 4; layer++) {
            int w = layer == 3 ? 1 : 2;
            int py = y + height - 2 + layer;
            for (int dx = -w; dx <= w; dx++) {
                for (int dz = -w; dz <= w; dz++) {
                    boolean edge = Math.max(Math.abs(dx), Math.abs(dz)) == w;
                    if (layer >= 2 || edge && r.nextInt(4) > (layer == 0 ? 1 : 0)) {
                        c.soft(x + dx, py, z + dz, r.nextInt(14) == 0 ? Blocks.SHROOMLIGHT.defaultBlockState() : wart);
                    }
                }
            }
        }
    }

    static void chorus(Canvas c, int x, int y, int z, RandomSource r) {
        int height = 3 + r.nextInt(4);
        for (int i = 1; i <= height; i++) {
            c.soft(x, y + i, z, Blocks.CHORUS_PLANT.defaultBlockState());
        }
        // Zweige gibt es nur an der Spitze, sonst bricht die Pflanze bei der nächsten Berührung zusammen.
        int sides = r.nextInt(16);
        if (sides == 0) {
            c.soft(x, y + height + 1, z, Blocks.CHORUS_FLOWER.defaultBlockState().setValue(BlockStateProperties.AGE_5, 5));
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if ((sides >> side.get2DDataValue() & 1) == 1) {
                int at = height;
                int bx = x + side.getStepX();
                int bz = z + side.getStepZ();
                c.soft(bx, y + at, bz, Blocks.CHORUS_PLANT.defaultBlockState());
                int up = 1 + r.nextInt(3);
                for (int i = 1; i <= up; i++) {
                    c.soft(bx, y + at + i, bz, Blocks.CHORUS_PLANT.defaultBlockState());
                }
                c.soft(bx, y + at + up + 1, bz, Blocks.CHORUS_FLOWER.defaultBlockState().setValue(BlockStateProperties.AGE_5, 5));
            }
        }
        // Verbindungen der Pflanzenteile
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int i = 1; i <= height + 4; i++) {
                    BlockState state = c.get(x + dx, y + i, z + dz);
                    if (state.is(Blocks.CHORUS_PLANT)) {
                        for (Direction side : Direction.values()) {
                            BlockState other = c.get(x + dx + side.getStepX(), y + i + side.getStepY(), z + dz + side.getStepZ());
                            boolean link = other.is(Blocks.CHORUS_PLANT) || other.is(Blocks.CHORUS_FLOWER) || side == Direction.DOWN && other.is(Blocks.END_STONE);
                            state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), link);
                        }
                        c.set(x + dx, y + i, z + dz, state);
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- Ozean

    static void reef(Canvas c, int x, int y, int z, RandomSource r) {
        for (int i = 0; i < 26; i++) {
            int dx = r.nextInt(7) - 3;
            int dz = r.nextInt(7) - 3;
            if (Math.abs(dx) + Math.abs(dz) > 1 && c.get(x + dx, y + 1, z + dz).is(Blocks.WATER)) {
                coral(c, x + dx, y, z + dz, r);
            }
        }
        c.set(x, y, z, Blocks.SEA_LANTERN);
        // Bogen aus Korallenblöcken
        for (int i = 0; i <= 8; i++) {
            double a = Math.PI * i / 8;
            int ax = x + (int) Math.round(Math.cos(a) * 3);
            int ay = y + 1 + (int) Math.round(Math.sin(a) * 3);
            c.set(ax, Math.min(ay, -1), z, CORAL_BLOCKS.get(i / 2 % CORAL_BLOCKS.size()));
        }
        c.treasure(x, y + 1, z);
    }

    static void sunkenRuin(Canvas c, int x, int y, int z, RandomSource r) {
        c.fill(x - 3, y, z - 3, x + 3, y, z + 3, Blocks.PRISMARINE_BRICKS);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean wall = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                if (wall && !(dx == 0 && dz == -3)) {
                    int height = 1 + r.nextInt(3) + (Math.abs(dx) == 3 && Math.abs(dz) == 3 ? 1 : 0);
                    for (int i = 1; i <= height; i++) {
                        c.set(x + dx, y + i, z + dz, r.nextInt(3) == 0 ? Blocks.DARK_PRISMARINE : Blocks.PRISMARINE_BRICKS);
                    }
                }
            }
        }
        c.set(x, y, z, Blocks.SEA_LANTERN);
        c.set(x - 2, y + 1, z + 2, Blocks.WET_SPONGE);
        c.set(x + 2, y + 1, z + 2, Blocks.WET_SPONGE);
        c.set(x - 2, y + 2, z + 2, Blocks.WET_SPONGE);
        c.treasure(x, y + 1, z + 2);
    }

    static void shipwreck(Canvas c, int x, int y, int z, RandomSource r) {
        // Rumpf längs in z-Richtung
        int[] width = {0, 1, 2, 2, 2, 2, 2, 2, 1};
        for (int i = 0; i < width.length; i++) {
            int pz = z - 4 + i;
            int w = width[i];
            c.fill(x - w, y + 1, pz, x + w, y + 1, pz, Blocks.DARK_OAK_PLANKS);
            for (int h = 2; h <= 4; h++) {
                int o = Math.min(w + (h > 2 ? 1 : 0), 3);
                if (r.nextInt(7) > 0 || h == 2) {
                    c.set(x - o, y + h, pz, h == 4 ? Blocks.SPRUCE_PLANKS : Blocks.DARK_OAK_PLANKS);
                }
                if (r.nextInt(7) > 0 || h == 2) {
                    c.set(x + o, y + h, pz, h == 4 ? Blocks.SPRUCE_PLANKS : Blocks.DARK_OAK_PLANKS);
                }
            }
            if (i > 4) {
                c.fill(x - w, y + 4, pz, x + w, y + 4, pz, Blocks.SPRUCE_PLANKS);
            }
        }
        c.fill(x - 2, y + 2, z + 4, x + 2, y + 6, z + 4, Blocks.SPRUCE_PLANKS);
        c.fill(x - 1, y + 5, z + 4, x + 1, y + 5, z + 4, Blocks.BROWN_STAINED_GLASS_PANE);
        c.set(x, y + 3, z - 5, log(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Z));
        c.set(x, y + 4, z - 6, log(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Z));
        // Mast mit zerrissenem Segel, er ragt aus dem Wasser
        c.fill(x, y + 1, z, x, y + 15, z, Blocks.STRIPPED_SPRUCE_LOG);
        for (int h : new int[] {9, 14}) {
            c.fill(x - 3, y + h, z, x + 3, y + h, z, log(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X));
        }
        for (int h = 10; h <= 13; h++) {
            for (int dx = -3; dx <= 3; dx++) {
                if (dx != 0 && r.nextInt(5) > 0) {
                    c.set(x + dx, y + h, z, Blocks.WHITE_WOOL);
                }
            }
        }
        c.set(x, y + 16, z, Blocks.LANTERN);
        c.treasure(x, y + 2, z + 3);
        c.chest(x + 1, y + 2, z - 2);
        c.chest(x - 1, y + 5, z + 3);
    }

    // ---------------------------------------------------------------- Kristallhöhle

    static void geode(Canvas c, int x, int y, int z, RandomSource r) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -1; dy <= 6; dy++) {
                for (int dz = -3; dz <= 4; dz++) {
                    double d = Math.sqrt(dx * dx + (dy - 2) * (dy - 2) + dz * dz) + r.nextFloat() * 0.25;
                    boolean open = dz < -0.4 && dy > 0 && Math.abs(dx) < 3;
                    if (d < 4.2) {
                        c.set(x + dx, y + dy, z + dz, d < 2.3 || open ? dy <= 0 ? Blocks.AMETHYST_BLOCK.defaultBlockState() : AIR
                                : (d < 3.05 ? Blocks.AMETHYST_BLOCK : d < 3.6 ? Blocks.CALCITE : Blocks.SMOOTH_BASALT).defaultBlockState());
                    }
                }
            }
        }
        for (int[] p : new int[][] {{-1, 0}, {1, 0}, {-1, -2}, {1, -1}, {0, -2}}) {
            if (c.get(x + p[0], y, z + p[1]).is(Blocks.AMETHYST_BLOCK)) {
                c.soft(x + p[0], y + 1, z + p[1], (r.nextBoolean() ? Blocks.AMETHYST_CLUSTER : Blocks.LARGE_AMETHYST_BUD).defaultBlockState());
            }
        }
        c.set(x, y, z + 1, Blocks.AMETHYST_BLOCK);
        c.treasure(x, y + 1, z + 1);
        c.soft(x, y + 4, z + 1, Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN));
    }

    static void dripstone(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 3, y, z - 3, x + 3, z + 3, Blocks.DRIPSTONE_BLOCK);
        int[][] pillars = {{-3, 0}, {3, 1}, {-2, 3}, {2, -2}};
        for (int[] p : pillars) {
            int height = 5 + r.nextInt(2);
            c.fill(x + p[0], y + 1, z + p[1], x + p[0], y + height, z + p[1], Blocks.DRIPSTONE_BLOCK);
        }
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (dx * dx + dz * dz < 17) {
                    c.set(x + dx, y + 6, z + dz, Blocks.DRIPSTONE_BLOCK);
                    if (dx * dx + dz * dz < 9) {
                        c.set(x + dx, y + 7, z + dz, Blocks.MOSS_BLOCK);
                    }
                    if (r.nextInt(4) == 0 && c.empty(x + dx, y + 5, z + dz)) {
                        c.set(x + dx, y + 5, z + dz, Blocks.POINTED_DRIPSTONE.defaultBlockState()
                                .setValue(BlockStateProperties.VERTICAL_DIRECTION, Direction.DOWN));
                    }
                }
            }
        }
        spike(c, x - 1, y + 1, z - 1, 3);
        spike(c, x + 2, y + 1, z + 2, 2);
        c.set(x, y + 6, z, Blocks.OCHRE_FROGLIGHT);
        c.treasure(x, y + 1, z + 1);
    }

    static void glowGarden(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 4, y - 3, z - 4, x + 4, z + 4, Blocks.STONE);
        c.fill(x - 4, y - 2, z - 4, x + 4, y - 1, z + 4, Blocks.CLAY);
        c.fill(x - 4, y, z - 4, x + 4, y, z + 4, Blocks.MOSS_BLOCK);
        c.disc(x, y, z - 1, 3.2, Blocks.WATER.defaultBlockState());
        c.disc(x, y - 1, z - 1, 2.3, Blocks.WATER.defaultBlockState());
        // Moosbogen mit Leuchtbeeren
        for (int i = 0; i <= 14; i++) {
            double a = Math.PI * i / 14;
            int ax = x + (int) Math.round(Math.cos(a) * 5);
            int ay = y + (int) Math.round(Math.sin(a) * 8);
            for (int dz = 0; dz <= 2; dz++) {
                c.set(ax, ay, z + 1 + dz, Blocks.MOSS_BLOCK);
                c.set(ax, ay + 1, z + 1 + dz, r.nextInt(3) == 0 ? Blocks.MOSS_BLOCK : Blocks.STONE);
                int length = ay - y > 5 ? 1 + r.nextInt(4) : 0;
                for (int k = 1; k <= length; k++) {
                    c.soft(ax, ay - k, z + 1 + dz, (k == length ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT).defaultBlockState()
                            .setValue(BlockStateProperties.BERRIES, r.nextInt(3) > 0));
                }
            }
            if (r.nextInt(3) == 0 && ay > y + 4) {
                c.soft(ax, ay + 2, z + 2, Blocks.FLOWERING_AZALEA.defaultBlockState());
            }
        }
        for (int[] p : new int[][] {{-2, 0}, {2, -2}, {1, 1}}) {
            c.set(x + p[0], y - 1, z + p[1], Blocks.CLAY);
            c.set(x + p[0], y, z + p[1], Blocks.BIG_DRIPLEAF_STEM);
            c.set(x + p[0], y + 1, z + p[1], Blocks.BIG_DRIPLEAF.defaultBlockState().setValue(BigDripleafBlock.FACING, Direction.NORTH));
        }
        c.set(x, y - 2, z - 1, Blocks.SEA_LANTERN);
        c.treasure(x, y + 1, z + 3);
        c.chest(x - 3, y + 1, z + 3);
        c.soft(x + 3, y + 1, z + 3, Blocks.AZALEA.defaultBlockState());
    }

    // ---------------------------------------------------------------- Dorf

    static void bed(Canvas c, int x, int y, int z, Block bed) {
        BlockState foot = bed.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        c.set(x, y, z, foot);
        c.set(x, y, z + 1, foot.setValue(BlockStateProperties.BED_PART, BedPart.HEAD));
    }

    static void cottage(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 3, y, z - 2, x + 3, z + 3, Blocks.COBBLESTONE);
        c.clear(x - 4, y + 1, z - 3, x + 4, y + 8, z + 4);
        c.fill(x - 2, y, z - 1, x + 2, y, z + 2, Blocks.OAK_PLANKS);
        c.walls(x - 3, y + 1, z - 2, x + 3, y + 1, z + 3, Blocks.COBBLESTONE);
        c.walls(x - 3, y + 2, z - 2, x + 3, y + 3, z + 3, r.nextBoolean() ? Blocks.OAK_PLANKS : Blocks.WHITE_TERRACOTTA);
        c.posts(x - 3, y + 1, z - 2, x + 3, y + 3, z + 3, Blocks.OAK_LOG);
        boolean spruce = r.nextBoolean();
        Landmarks.gable(c, x - 4, x + 4, y + 4, z - 3, z + 4, spruce ? Blocks.SPRUCE_STAIRS : Blocks.BRICK_STAIRS,
                spruce ? Blocks.SPRUCE_SLAB : Blocks.BRICK_SLAB, Blocks.OAK_PLANKS);
        c.door(x, y + 1, z - 2, Blocks.OAK_DOOR, Direction.SOUTH);
        for (int side : new int[] {-1, 1}) {
            c.set(x + side * 2, y + 2, z - 2, Blocks.GLASS_PANE);
            c.fill(x + side * 3, y + 2, z, x + side * 3, y + 2, z + 1, Blocks.GLASS_PANE);
        }
        c.set(x + 1, y + 1, z - 3, Blocks.OAK_FENCE);
        c.set(x + 1, y + 2, z - 3, Blocks.LANTERN);
        bed(c, x - 2, y + 1, z + 1, r.nextBoolean() ? Blocks.RED_BED : Blocks.BLUE_BED);
        c.set(x + 2, y + 1, z - 1, List.of(Blocks.LECTERN, Blocks.CARTOGRAPHY_TABLE, Blocks.FLETCHING_TABLE, Blocks.LOOM, Blocks.STONECUTTER).get(r.nextInt(5)));
        c.treasure(x + 2, y + 1, z + 2);
        c.set(x, y + 3, z + 1, hanging(Blocks.LANTERN));
        c.fill(x - 3, y + 4, z + 1, x + 3, y + 4, z + 1, log(Blocks.OAK_LOG, Direction.Axis.X));
    }

    static void market(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 3, y, z - 3, x + 3, z + 3, Blocks.COBBLESTONE);
        for (int i = 0; i < 14; i++) {
            c.set(x - 3 + r.nextInt(7), y, z - 3 + r.nextInt(7), r.nextBoolean() ? Blocks.STONE_BRICKS : Blocks.MOSSY_COBBLESTONE);
        }
        Block[] cloth = {Blocks.RED_WOOL, Blocks.BLUE_WOOL};
        for (int k = 0; k < 2; k++) {
            int sx = k == 0 ? x - 3 : x + 1;
            c.posts(sx, y + 1, z + 1, sx + 2, y + 3, z + 3, Blocks.OAK_FENCE);
            for (int dx = 0; dx <= 2; dx++) {
                c.fill(sx + dx, y + 4, z + 1, sx + dx, y + 4, z + 3, dx == 1 ? Blocks.WHITE_WOOL : cloth[k]);
                c.set(sx + dx, y + 1, z + 1, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
            }
        }
        c.set(x - 3, y + 2, z + 1, Blocks.OAK_FENCE);
        c.set(x - 2, y + 1, z + 1, Blocks.PUMPKIN);
        c.set(x + 2, y + 1, z + 1, Blocks.MELON);
        c.set(x - 3, y + 1, z + 1, Blocks.OAK_FENCE);
        c.set(x - 1, y + 1, z + 1, Blocks.OAK_FENCE);
        c.set(x + 1, y + 1, z + 1, Blocks.OAK_FENCE);
        c.set(x + 3, y + 1, z + 1, Blocks.OAK_FENCE);
        c.treasure(x - 2, y + 1, z + 3);
        c.chest(x + 2, y + 1, z + 3);
        // Dorfglocke
        c.set(x, y + 1, z - 2, Blocks.STONE_BRICKS);
        c.set(x, y + 2, z - 2, Blocks.BELL);
        c.set(x - 3, y + 1, z - 3, Blocks.OAK_FENCE);
        c.set(x - 3, y + 2, z - 3, Blocks.LANTERN);
        c.set(x + 3, y + 1, z - 3, Blocks.OAK_FENCE);
        c.set(x + 3, y + 2, z - 3, Blocks.LANTERN);
    }

    static void church(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 3, y, z - 4, x + 3, z + 4, Blocks.STONE_BRICKS);
        c.clear(x - 4, y + 1, z - 5, x + 4, y + 20, z + 5);
        c.walls(x - 3, y + 1, z - 1, x + 3, y + 5, z + 4, Blocks.STONE_BRICKS);
        c.posts(x - 3, y + 1, z - 1, x + 3, y + 5, z + 4, Blocks.POLISHED_ANDESITE);
        Landmarks.gable(c, x - 4, x + 4, y + 6, z - 1, z + 5, Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB, Blocks.STONE_BRICKS);
        // Turm vorne
        c.fill(x - 2, y + 1, z - 4, x + 2, y + 13, z - 1, Blocks.STONE_BRICKS);
        c.clear(x - 1, y + 1, z - 3, x + 1, y + 13, z - 2);
        c.clear(x, y + 1, z - 1, x, y + 3, z - 1);
        c.fill(x - 1, y + 10, z - 3, x + 1, y + 10, z - 2, Blocks.SPRUCE_PLANKS);
        for (int dx = -1; dx <= 1; dx++) {
            c.clear(x + dx, y + 11, z - 4, x + dx, y + 12, z - 4);
            c.clear(x + dx, y + 11, z - 1, x + dx, y + 12, z - 1);
        }
        c.clear(x - 2, y + 11, z - 3, x + 2, y + 12, z - 2);
        for (int i = 0; i < 3; i++) {
            int w = 3 - i;
            c.fill(x - w, y + 14 + i, z - 5 + i, x + w, y + 14 + i, z - i, Blocks.DEEPSLATE_TILES);
        }
        c.fill(x, y + 17, z - 3, x, y + 18, z - 2, Blocks.DEEPSLATE_TILES);
        c.set(x, y + 19, z - 2, Blocks.LIGHTNING_ROD);
        c.set(x, y + 11, z - 2, Blocks.BELL);
        c.door(x, y + 1, z - 4, Blocks.DARK_OAK_DOOR, Direction.SOUTH);
        c.fill(x, y + 5, z - 4, x, y + 7, z - 4, Blocks.YELLOW_STAINED_GLASS_PANE);
        for (int side : new int[] {-3, 3}) {
            for (int dz : new int[] {1, 3}) {
                c.set(x + side, y + 2, z + dz, Blocks.BLUE_STAINED_GLASS_PANE);
                c.set(x + side, y + 3, z + dz, Blocks.RED_STAINED_GLASS_PANE);
                c.set(x + side, y + 4, z + dz, Blocks.YELLOW_STAINED_GLASS_PANE);
            }
        }
        c.fill(x, y + 1, z - 3, x, y + 1, z + 2, Blocks.RED_CARPET);
        for (int dz : new int[] {0, 2}) {
            c.set(x - 2, y + 1, z + dz, stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH));
            c.set(x + 2, y + 1, z + dz, stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH));
        }
        for (int i = 1; i <= 10; i++) {
            c.set(x + 1, y + i, z - 2, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
        }
        c.treasure(x, y + 1, z + 3);
        c.chest(x - 1, y + 11, z - 3);
        c.set(x - 1, y + 1, z + 3, Blocks.BREWING_STAND);
        c.set(x + 1, y + 1, z + 3, Blocks.WHITE_CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 4).setValue(BlockStateProperties.LIT, true));
        c.fill(x, y + 4, z + 2, x, y + 7, z + 2, Blocks.CHAIN);
        c.set(x, y + 4, z + 2, hanging(Blocks.LANTERN));
    }

    // ---------------------------------------------------------------- Nether

    static void ruinedPortal(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 3, y, z - 2, x + 3, z + 3, Blocks.NETHERRACK);
        c.fill(x - 3, y, z - 1, x + 3, y, z + 2, Blocks.POLISHED_BLACKSTONE_BRICKS);
        for (int i = 0; i < 9; i++) {
            c.set(x - 3 + r.nextInt(7), y, z - 1 + r.nextInt(4), r.nextInt(3) == 0 ? Blocks.MAGMA_BLOCK : Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS);
        }
        for (int i = 1; i <= 6; i++) {
            c.set(x - 2, y + i, z, i == 4 ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN);
            if (i < 5) {
                c.set(x + 2, y + i, z, i == 2 ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN);
            }
        }
        c.fill(x - 2, y + 1, z, x + 2, y + 1, z, Blocks.OBSIDIAN);
        c.fill(x - 2, y + 6, z, x, y + 6, z, Blocks.OBSIDIAN);
        c.set(x + 1, y + 1, z, Blocks.CRYING_OBSIDIAN);
        c.set(x - 3, y + 1, z + 1, Blocks.GOLD_BLOCK);
        c.set(x + 3, y + 1, z + 2, Blocks.POLISHED_BLACKSTONE_BRICKS);
        c.set(x + 3, y + 2, z + 2, Blocks.GOLD_BLOCK);
        c.treasure(x, y + 1, z + 2);
        c.set(x, y, z + 3, Blocks.SHROOMLIGHT);
    }

    static void lavaSpring(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 3, y - 1, z - 3, x + 3, z + 3, Blocks.BLACKSTONE);
        c.fill(x - 3, y, z - 3, x + 3, y, z + 3, Blocks.POLISHED_BLACKSTONE);
        c.disc(x, y, z, 2.3, Blocks.LAVA.defaultBlockState());
        c.fill(x, y, z, x, y + 1, z, Blocks.CHISELED_POLISHED_BLACKSTONE);
        c.treasure(x, y + 2, z);
        c.fill(x, y, z - 3, x, y, z - 1, Blocks.POLISHED_BLACKSTONE_BRICKS);
        c.set(x, y + 1, z - 1, stairs(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.SOUTH));
        for (int[] p : new int[][] {{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) {
            int h = 3 + r.nextInt(4);
            c.fill(x + p[0], y, z + p[1], x + p[0], y + h, z + p[1], Blocks.BASALT);
            c.set(x + p[0], y + h + 1, z + p[1], Blocks.MAGMA_BLOCK);
        }
    }

    static void fortress(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 4, y, z - 4, x + 4, z + 4, Blocks.NETHER_BRICKS);
        c.clear(x - 4, y + 1, z - 4, x + 4, y + 14, z + 4);
        c.walls(x - 4, y + 1, z - 4, x + 4, y + 5, z + 4, Blocks.NETHER_BRICKS);
        for (int i = -3; i <= 3; i++) {
            if (i % 2 != 0) {
                c.fill(x - 4, y + 2, z + i, x - 4, y + 4, z + i, Blocks.NETHER_BRICK_FENCE);
                c.fill(x + 4, y + 2, z + i, x + 4, y + 4, z + i, Blocks.NETHER_BRICK_FENCE);
                c.fill(x + i, y + 2, z + 4, x + i, y + 4, z + 4, Blocks.NETHER_BRICK_FENCE);
            }
        }
        c.fill(x - 4, y + 6, z - 4, x + 4, y + 6, z + 4, Blocks.NETHER_BRICKS);
        c.fill(x - 1, y + 1, z - 4, x + 1, y + 3, z - 4, AIR);
        c.set(x - 1, y + 4, z - 4, stairsDown(Blocks.NETHER_BRICK_STAIRS, Direction.WEST));
        c.set(x + 1, y + 4, z - 4, stairsDown(Blocks.NETHER_BRICK_STAIRS, Direction.EAST));
        c.walls(x - 4, y + 7, z - 4, x + 4, y + 7, z + 4, Blocks.NETHER_BRICK_WALL);
        for (int sx : new int[] {-4, 4}) {
            for (int sz : new int[] {-4, 4}) {
                c.fill(x + sx, y + 1, z + sz, x + sx, y + 9, z + sz, Blocks.RED_NETHER_BRICKS);
                c.set(x + sx, y + 10, z + sz, Blocks.SHROOMLIGHT);
            }
        }
        // Turm auf dem Dach
        c.walls(x - 2, y + 7, z, x + 2, y + 11, z + 4, Blocks.NETHER_BRICKS);
        c.clear(x, y + 7, z, x, y + 8, z);
        c.fill(x - 2, y + 12, z, x + 2, y + 12, z + 4, Blocks.NETHER_BRICKS);
        c.walls(x - 2, y + 13, z, x + 2, y + 13, z + 4, Blocks.NETHER_BRICK_FENCE);
        for (int i = 1; i <= 6; i++) {
            c.set(x + 3, y + i, z + 3, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
            c.set(x + 3, y + i, z + 4, Blocks.NETHER_BRICKS);
        }
        // Warzenbeet
        for (int dx = -3; dx <= -2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                c.set(x + dx, y, z + dz, Blocks.SOUL_SAND);
                c.set(x + dx, y + 1, z + dz, Blocks.NETHER_WART.defaultBlockState().setValue(BlockStateProperties.AGE_3, 3));
            }
        }
        c.set(x, y + 5, z, hanging(Blocks.LANTERN));
        c.treasure(x, y + 7, z + 2);
        c.chest(x, y + 1, z + 3);
        c.chest(x + 3, y + 1, z - 3);
    }

    // ---------------------------------------------------------------- Mesa

    static void mineshaft(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 3, y, z - 3, x + 3, z + 3, Blocks.TERRACOTTA);
        // Hügel mit Stollen
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -2; dz <= 3; dz++) {
                int h = (int) Math.round(5.4 - Math.hypot(dx, dz - 1) * 0.9 + r.nextFloat());
                for (int i = 1; i <= h; i++) {
                    c.set(x + dx, y + i, z + dz, (i % 3 == 0 ? Blocks.ORANGE_TERRACOTTA : i % 3 == 1 ? Blocks.TERRACOTTA : Blocks.RED_TERRACOTTA));
                }
            }
        }
        c.clear(x - 1, y + 1, z - 3, x + 1, y + 3, z + 1);
        for (int dz : new int[] {-2, 1}) {
            c.fill(x - 1, y + 1, z + dz, x - 1, y + 2, z + dz, Blocks.DARK_OAK_FENCE);
            c.fill(x + 1, y + 1, z + dz, x + 1, y + 2, z + dz, Blocks.DARK_OAK_FENCE);
            c.fill(x - 1, y + 3, z + dz, x + 1, y + 3, z + dz, Blocks.DARK_OAK_PLANKS);
        }
        for (int dz = -3; dz <= 0; dz++) {
            c.set(x, y + 1, z + dz, Blocks.RAIL);
        }
        c.set(x, y + 2, z + 1, AIR);
        c.set(x, y + 2, z - 1, AIR);
        c.set(x + 1, y + 1, z - 1, Blocks.LANTERN);
        c.set(x - 1, y + 1, z, Blocks.RAW_GOLD_BLOCK);
        c.treasure(x, y + 1, z + 1);
        c.set(x + 2, y + 2, z, Blocks.GOLD_ORE);
        c.set(x + 2, y + 1, z + 1, Blocks.GOLD_ORE);
    }

    static void goldSpire(Canvas c, int x, int y, int z, RandomSource r) {
        Block[] bands = {Blocks.TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.RED_TERRACOTTA, Blocks.WHITE_TERRACOTTA, Blocks.BROWN_TERRACOTTA};
        for (int i = 0; i <= 13; i++) {
            double w = 2.9 - i * 0.17 + (i % 4 == 0 ? 0.5 : 0);
            c.disc(x, y + i, z, Math.max(0.6, w), bands[i % bands.length].defaultBlockState());
        }
        for (int i = 0; i < 14; i++) {
            int h = 2 + r.nextInt(8);
            Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            int d = h > 6 ? 1 : 2;
            if (!c.empty(x + side.getStepX() * d, y + h, z + side.getStepZ() * d)) {
                c.set(x + side.getStepX() * d, y + h, z + side.getStepZ() * d, r.nextInt(4) == 0 ? Blocks.RAW_GOLD_BLOCK : Blocks.GOLD_ORE);
            }
        }
        c.clear(x, y + 1, z - 3, x, y + 2, z);
        c.treasure(x, y + 1, z);
        c.set(x, y + 3, z - 1, Blocks.OCHRE_FROGLIGHT);
    }

    static void rockArch(Canvas c, int x, int y, int z, RandomSource r) {
        Block[] bands = {Blocks.TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.TERRACOTTA, Blocks.WHITE_TERRACOTTA, Blocks.RED_TERRACOTTA, Blocks.YELLOW_TERRACOTTA};
        for (int dx = -5; dx <= 5; dx++) {
            for (int dy = 0; dy <= 12; dy++) {
                for (int dz = -1; dz <= 2; dz++) {
                    double outer = Math.hypot(dx / 5.4, dy / 12.4);
                    double inner = Math.hypot(dx / 3.0, dy / 8.2);
                    if (outer < 1 && inner > 1 && (dz > -1 && dz < 2 || outer < 0.88)) {
                        c.set(x + dx, y + dy, z + dz, bands[dy % bands.length]);
                    }
                }
            }
        }
        // Lager unter dem Bogen
        c.set(x, y + 1, z - 1, Blocks.CAMPFIRE);
        c.set(x - 1, y + 1, z + 1, log(Blocks.STRIPPED_ACACIA_LOG, Direction.Axis.X));
        c.fill(x - 2, y + 1, z + 3, x + 2, y + 1, z + 3, Blocks.ORANGE_WOOL);
        c.fill(x - 2, y + 2, z + 2, x + 2, y + 2, z + 2, Blocks.WHITE_WOOL);
        c.treasure(x + 1, y + 1, z + 1);
        c.chest(x, y + 1, z + 2);
        c.treasure(x, y + 13, z);
        c.set(x, y + 12, z, bands[0]);
        c.set(x, y + 7, z, hanging(Blocks.LANTERN));
        for (int i = 1; i <= 12; i++) {
            c.set(x + 6, y + i, z, Blocks.TERRACOTTA);
            c.set(x + 6, y + i, z - 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        }
        c.fill(x + 1, y + 12, z, x + 5, y + 12, z, Blocks.ORANGE_TERRACOTTA);
    }

    // ---------------------------------------------------------------- Ende

    static void obsidianTower(Canvas c, int x, int y, int z, RandomSource r) {
        for (int i = -1; i <= 13; i++) {
            c.disc(x, y + i, z, 2.3, Blocks.OBSIDIAN.defaultBlockState());
            if (i > 0 && i < 13) {
                c.disc(x, y + i, z, 1, AIR);
            }
        }
        c.clear(x, y + 1, z - 2, x, y + 2, z - 1);
        for (int i = 1; i <= 13; i++) {
            c.set(x, y + i, z + 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        }
        c.walls(x - 1, y + 14, z - 1, x + 1, y + 14, z + 1, Blocks.IRON_BARS);
        c.set(x, y + 14, z + 1, AIR);
        c.set(x, y + 13, z, Blocks.OBSIDIAN);
        c.treasure(x, y + 14, z);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            c.set(x + side.getStepX() * 3, y + 9, z + side.getStepZ() * 3, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, side));
        }
    }

    static void chorusGrove(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 3, y, z - 3, x + 3, z + 3, Blocks.END_STONE);
        c.fill(x - 1, y, z - 1, x + 1, y, z + 1, Blocks.PURPUR_BLOCK);
        for (int[] p : new int[][] {{-3, -2}, {3, -1}, {-2, 3}, {3, 3}}) {
            chorus(c, x + p[0], y, z + p[1], r);
        }
        c.posts(x - 1, y + 1, z - 1, x + 1, y + 1, z + 1, Blocks.PURPUR_PILLAR);
        c.set(x - 1, y + 2, z - 1, Blocks.END_ROD);
        c.set(x + 1, y + 2, z - 1, Blocks.END_ROD);
        c.set(x - 1, y + 2, z + 1, Blocks.END_ROD);
        c.set(x + 1, y + 2, z + 1, Blocks.END_ROD);
        c.treasure(x, y + 1, z);
    }

    static void endShip(Canvas c, int x, int y, int z, RandomSource r) {
        int b = y + 6;
        // Pfeiler, auf dem das Schiff ruht
        c.foundation(x - 1, y, z - 1, x + 1, z + 1, Blocks.END_STONE_BRICKS);
        c.fill(x - 1, y + 1, z - 1, x + 1, b - 1, z + 1, Blocks.END_STONE_BRICKS);
        c.posts(x - 1, y + 1, z - 1, x + 1, b - 1, z + 1, Blocks.PURPUR_PILLAR);
        for (int i = 1; i <= 6; i++) {
            c.set(x, y + i, z - 2, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        }
        int[] width = {0, 1, 2, 2, 2, 2, 2, 2, 2, 1};
        for (int i = 0; i < width.length; i++) {
            int pz = z - 5 + i;
            int w = width[i];
            c.fill(x - Math.max(0, w - 1), b, pz, x + Math.max(0, w - 1), b, pz, Blocks.PURPUR_BLOCK);
            c.set(x - w, b + 1, pz, Blocks.PURPUR_BLOCK);
            c.set(x + w, b + 1, pz, Blocks.PURPUR_BLOCK);
            c.set(x - w, b + 2, pz, slab(Blocks.PURPUR_SLAB, false));
            c.set(x + w, b + 2, pz, slab(Blocks.PURPUR_SLAB, false));
            if (i > 6) {
                c.fill(x - w, b + 3, pz, x + w, b + 3, pz, Blocks.PURPUR_BLOCK);
                c.set(x - w, b + 2, pz, Blocks.MAGENTA_STAINED_GLASS);
                c.set(x + w, b + 2, pz, Blocks.MAGENTA_STAINED_GLASS);
            }
        }
        c.set(x, b, z - 2, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        c.set(x, b, z - 1, Blocks.PURPUR_BLOCK);
        c.set(x, b + 2, z - 5, slab(Blocks.PURPUR_SLAB, false));
        c.fill(x, b + 2, z - 6, x, b + 3, z - 6, Blocks.PURPUR_PILLAR);
        c.set(x, b + 4, z - 6, Blocks.DRAGON_HEAD);
        c.fill(x, b + 1, z, x, b + 9, z, Blocks.PURPUR_PILLAR);
        c.fill(x - 3, b + 8, z, x + 3, b + 8, z, log(Blocks.PURPUR_PILLAR, Direction.Axis.X));
        for (int dx = -3; dx <= 3; dx++) {
            for (int h = 4; h <= 7; h++) {
                if (dx != 0) {
                    c.set(x + dx, b + h, z, (h + dx & 3) == 0 ? Blocks.MAGENTA_WOOL : Blocks.PURPLE_WOOL);
                }
            }
        }
        c.set(x, b + 10, z, Blocks.END_ROD);
        c.fill(x - 1, b + 1, z + 4, x + 1, b + 2, z + 4, Blocks.PURPUR_BLOCK);
        c.treasure(x, b + 1, z + 3);
        c.chest(x + 1, b + 1, z + 3);
        c.set(x - 1, b + 4, z + 3, Blocks.END_ROD);
        c.set(x + 1, b + 4, z + 3, Blocks.END_ROD);
    }

    // ---------------------------------------------------------------- Tiefe

    static void sculkAltar(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 3, y, z - 3, x + 3, z + 3, Blocks.DEEPSLATE_TILES);
        for (int i = 0; i < 18; i++) {
            c.set(x - 3 + r.nextInt(7), y, z - 3 + r.nextInt(7), Blocks.SCULK);
        }
        c.disc(x, y + 1, z + 1, 1.5, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        c.set(x, y + 1, z + 1, Blocks.CHISELED_DEEPSLATE);
        c.treasure(x, y + 2, z + 1);
        for (int[] p : new int[][] {{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) {
            c.fill(x + p[0], y + 1, z + p[1], x + p[0], y + 4, z + p[1], Blocks.DEEPSLATE_BRICK_WALL);
            c.set(x + p[0], y + 5, z + p[1], Blocks.SOUL_LANTERN);
        }
        c.set(x - 2, y + 1, z - 1, Blocks.SCULK_SENSOR);
        c.set(x + 2, y + 1, z, Blocks.SCULK_CATALYST);
        c.set(x + 1, y + 1, z - 2, Blocks.SCULK_SHRIEKER);
    }

    static void echoHall(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 3, y, z - 3, x + 3, z + 3, Blocks.DEEPSLATE_BRICKS);
        c.clear(x - 3, y + 1, z - 3, x + 3, y + 7, z + 3);
        for (int dx : new int[] {-3, 3}) {
            for (int dz : new int[] {-3, 0, 3}) {
                c.fill(x + dx, y + 1, z + dz, x + dx, y + 4, z + dz, Blocks.POLISHED_BASALT);
            }
        }
        c.fill(x - 3, y + 5, z - 3, x + 3, y + 5, z + 3, Blocks.DEEPSLATE_TILES);
        c.clear(x - 1, y + 5, z - 1, x + 1, y + 5, z + 1);
        c.walls(x - 3, y + 6, z - 3, x + 3, y + 6, z + 3, Blocks.DEEPSLATE_TILE_WALL);
        c.fill(x - 2, y + 1, z + 3, x + 2, y + 4, z + 3, Blocks.DEEPSLATE_BRICKS);
        c.fill(x - 1, y, z - 3, x + 1, y, z + 2, Blocks.GRAY_WOOL);
        c.fill(x - 1, y + 2, z + 3, x + 1, y + 3, z + 3, Blocks.BLUE_STAINED_GLASS);
        c.set(x - 2, y + 4, z - 1, hanging(Blocks.SOUL_LANTERN));
        c.set(x + 2, y + 4, z - 1, hanging(Blocks.SOUL_LANTERN));
        c.treasure(x, y + 1, z + 2);
        c.set(x - 2, y + 1, z + 2, Blocks.SCULK);
        c.set(x - 2, y + 2, z + 2, Blocks.SCULK_SENSOR);
        c.set(x + 2, y + 1, z + 2, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 4).setValue(BlockStateProperties.LIT, true));
    }

    static void ancientGate(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 5, y, z - 3, x + 5, z + 3, Blocks.DEEPSLATE_TILES);
        c.fill(x - 5, y + 1, z, x + 5, y + 9, z + 2, Blocks.DEEPSLATE_BRICKS);
        c.fill(x - 4, y + 1, z, x + 4, y + 8, z, Blocks.POLISHED_DEEPSLATE);
        c.fill(x - 3, y + 1, z, x + 3, y + 7, z + 2, Blocks.CHISELED_DEEPSLATE);
        c.clear(x - 2, y + 1, z, x + 2, y + 6, z + 1);
        c.fill(x - 2, y + 1, z + 2, x + 2, y + 6, z + 2, Blocks.SCULK);
        for (int[] p : new int[][] {{0, 3}, {-1, 5}, {1, 2}, {-1, 1}, {2, 5}}) {
            c.set(x + p[0], y + p[1], z + 2, Blocks.SCULK_CATALYST);
        }
        c.fill(x - 5, y + 10, z, x + 5, y + 10, z + 2, slab(Blocks.DEEPSLATE_TILE_SLAB, false));
        for (int side : new int[] {-1, 1}) {
            c.fill(x + side * 5, y + 1, z - 1, x + side * 5, y + 12, z - 1, Blocks.POLISHED_BASALT);
            c.set(x + side * 5, y + 13, z - 1, Blocks.SOUL_CAMPFIRE);
            c.fill(x + side * 4, y + 9, z - 1, x + side * 4, y + 9, z - 1, Blocks.DEEPSLATE_TILE_WALL);
            c.fill(x + side * 4, y + 6, z - 1, x + side * 4, y + 8, z - 1, Blocks.CHAIN);
            c.set(x + side * 4, y + 5, z - 1, hanging(Blocks.SOUL_LANTERN));
            for (int i = 0; i < 6; i++) {
                c.set(x + side * (3 + r.nextInt(3)), y + 1 + r.nextInt(8), z, r.nextBoolean() ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.SCULK);
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            c.set(x + dx, y + 1, z - 2, stairs(Blocks.DEEPSLATE_TILE_STAIRS, Direction.SOUTH));
            c.set(x + dx, y + 1, z - 1, Blocks.DEEPSLATE_TILES);
        }
        c.treasure(x, y + 2, z - 1);
        c.chest(x - 2, y + 1, z + 1);
        c.chest(x + 2, y + 1, z + 1);
    }

    // ---------------------------------------------------------------- Himmel

    static void crystalSpire(Canvas c, int x, int y, int z, RandomSource r) {
        BlockState crystal = ModContent.SKY_CRYSTAL.get().defaultBlockState();
        int[][] spikes = {{0, 1, 13}, {-2, 0, 7}, {2, 2, 9}, {2, -1, 4}, {-1, 3, 5}};
        for (int[] s : spikes) {
            for (int i = 0; i <= s[2]; i++) {
                c.disc(x + s[0], y + i, z + s[1], (1 - i / (double) (s[2] + 1)) * (s[2] > 10 ? 1.9 : 1.3), crystal);
            }
        }
        c.clear(x, y + 1, z - 1, x, y + 2, z);
        c.treasure(x, y + 1, z);
    }

    static void cloudTemple(Canvas c, int x, int y, int z, RandomSource r) {
        BlockState cloud = ModContent.CLOUD.get().defaultBlockState();
        c.disc(x, y + 1, z, 3.5, cloud);
        c.disc(x, y + 1, z, 2.6, Blocks.SMOOTH_QUARTZ.defaultBlockState());
        c.fill(x - 1, y + 1, z - 4, x + 1, y + 1, z - 4, stairs(Blocks.QUARTZ_STAIRS, Direction.SOUTH));
        for (int[] p : new int[][] {{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
            c.fill(x + p[0], y + 2, z + p[1], x + p[0], y + 5, z + p[1], Blocks.QUARTZ_PILLAR);
        }
        c.fill(x - 3, y + 6, z - 3, x + 3, y + 6, z + 3, slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        c.fill(x - 2, y + 6, z - 2, x + 2, y + 6, z + 2, Blocks.CHISELED_QUARTZ_BLOCK);
        c.disc(x, y + 7, z, 1.5, Blocks.GOLD_BLOCK.defaultBlockState());
        c.set(x, y + 8, z, ModContent.SKY_CRYSTAL.get());
        c.set(x, y + 5, z, hanging(Blocks.LANTERN));
        c.treasure(x, y + 2, z + 1);
        c.blob(x - 4, y + 1, z + 3, 1.6, 1.1, cloud, r);
        c.blob(x + 4, y + 2, z + 1, 1.4, 1, cloud, r);
    }

    static void observatory(Canvas c, int x, int y, int z, RandomSource r) {
        c.foundation(x - 3, y, z - 3, x + 3, z + 3, Blocks.QUARTZ_BRICKS);
        for (int i = 0; i <= 5; i++) {
            c.disc(x, y + i, z, 4.4, Blocks.QUARTZ_BRICKS.defaultBlockState());
            if (i > 0) {
                c.disc(x, y + i, z, 3.3, AIR);
            }
        }
        c.disc(x, y, z, 3.3, Blocks.BLUE_TERRACOTTA.defaultBlockState());
        c.ring(x, y, z, 2.3, Blocks.GOLD_BLOCK.defaultBlockState());
        c.ring(x, y + 5, z, 4.9, Blocks.WAXED_CUT_COPPER.defaultBlockState());
        // Kuppel mit Spalt
        for (int dx = -5; dx <= 5; dx++) {
            for (int dy = 0; dy <= 5; dy++) {
                for (int dz = -5; dz <= 5; dz++) {
                    double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (d <= 4.6 && d > 3.6 && !(dx == 0 && dz < 1)) {
                        c.set(x + dx, y + 6 + dy, z + dz, Math.abs(dx) == 1 && dz < 1 ? Blocks.GOLD_BLOCK : Blocks.WAXED_OXIDIZED_CUT_COPPER);
                    }
                }
            }
        }
        c.clear(x - 1, y + 1, z - 5, x + 1, y + 2, z - 3);
        c.set(x, y + 3, z - 4, Blocks.GOLD_BLOCK);
        c.door(x, y + 1, z - 4, Blocks.WARPED_DOOR, Direction.SOUTH);
        c.fill(x - 1, y + 1, z - 4, x - 1, y + 2, z - 4, Blocks.QUARTZ_PILLAR);
        c.fill(x + 1, y + 1, z - 4, x + 1, y + 2, z - 4, Blocks.QUARTZ_PILLAR);
        // Fernrohr
        c.fill(x, y + 1, z + 1, x, y + 4, z + 1, Blocks.POLISHED_DEEPSLATE);
        for (int i = 0; i <= 5; i++) {
            c.set(x, y + 5 + i, z + 1 - i, i == 5 ? Blocks.LIGHT_BLUE_STAINED_GLASS : i % 2 == 0 ? Blocks.WAXED_COPPER_BLOCK : Blocks.GOLD_BLOCK);
            if (i < 5) {
                c.set(x, y + 6 + i, z + 1 - i, Blocks.WAXED_COPPER_BLOCK);
            }
        }
        c.set(x - 4, y + 3, z, Blocks.LIGHT_BLUE_STAINED_GLASS_PANE);
        c.set(x + 4, y + 3, z, Blocks.LIGHT_BLUE_STAINED_GLASS_PANE);
        c.fill(x - 2, y + 1, z + 2, x - 2, y + 2, z + 2, Blocks.BOOKSHELF);
        c.fill(x + 2, y + 1, z + 2, x + 2, y + 2, z + 2, Blocks.BOOKSHELF);
        c.set(x - 3, y + 1, z, Blocks.CARTOGRAPHY_TABLE);
        c.set(x + 3, y + 1, z, Blocks.ENCHANTING_TABLE);
        c.set(x - 2, y + 1, z - 2, ModContent.SKY_CRYSTAL.get());
        c.set(x + 2, y + 1, z - 2, ModContent.SKY_CRYSTAL.get());
        c.treasure(x, y + 1, z);
        c.chest(x - 1, y + 1, z + 3);
        c.chest(x + 1, y + 1, z + 3);
    }
}
