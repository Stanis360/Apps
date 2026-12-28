package io.github.stanis360.luftschloss.plan;

import java.util.List;
import java.util.Locale;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Zusammengestellte Farben und Materialien. Nur Baublöcke, nichts Wertvolles. */
public enum Style {
    MODERN(Blocks.BLACK_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.WHITE_CONCRETE, Mats.DEEPSLATE_TILE, Mats.BLACKSTONE, Mats.BLACKSTONE, Blocks.LIGHT_GRAY_CONCRETE,
            Blocks.DARK_OAK_DOOR, Blocks.DARK_OAK_TRAPDOOR, Blocks.POLISHED_BLACKSTONE_WALL, Blocks.SEA_LANTERN, Blocks.GRAY_STAINED_GLASS_PANE, Blocks.AZALEA_LEAVES, RoofKind.FLAT,
            List.of(Blocks.WHITE_TULIP, Blocks.OXEYE_DAISY), Blocks.BIRCH_LOG, Blocks.GRAY_CARPET),
    MONO(Blocks.WHITE_CONCRETE, Blocks.BLACK_CONCRETE, Blocks.GRAY_CONCRETE, Mats.BLACKSTONE, Mats.QUARTZ, Mats.QUARTZ, Blocks.WHITE_CONCRETE,
            Blocks.BIRCH_DOOR, Blocks.BIRCH_TRAPDOOR, Blocks.DIORITE_WALL, Blocks.SEA_LANTERN, Blocks.LIGHT_GRAY_STAINED_GLASS_PANE, Blocks.AZALEA_LEAVES, RoofKind.FLAT,
            List.of(Blocks.WHITE_TULIP, Blocks.AZURE_BLUET), Blocks.BIRCH_LOG, Blocks.BLACK_CARPET),
    CONCRETE(Blocks.GRAY_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.GRAY_CONCRETE, Mats.ANDESITE, Mats.DEEPSLATE_TILE, Mats.ANDESITE, Blocks.POLISHED_ANDESITE,
            Blocks.SPRUCE_DOOR, Blocks.SPRUCE_TRAPDOOR, Blocks.ANDESITE_WALL, Blocks.SEA_LANTERN, Blocks.GRAY_STAINED_GLASS_PANE, Blocks.AZALEA_LEAVES, RoofKind.FLAT,
            List.of(Blocks.WHITE_TULIP, Blocks.AZURE_BLUET), Blocks.BIRCH_LOG, Blocks.LIGHT_GRAY_CARPET),
    /** Wände in der Akzentfarbe, ohne Akzentfarbe jede Fassade anders. */
    COLORFUL(Blocks.WHITE_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.WHITE_CONCRETE, Mats.ANDESITE, Mats.QUARTZ, Mats.QUARTZ, Blocks.LIGHT_GRAY_CONCRETE,
            Blocks.BIRCH_DOOR, Blocks.BIRCH_TRAPDOOR, Blocks.DIORITE_WALL, Blocks.SEA_LANTERN, Blocks.GLASS_PANE, Blocks.FLOWERING_AZALEA_LEAVES, RoofKind.FLAT,
            List.of(Blocks.POPPY, Blocks.CORNFLOWER, Blocks.DANDELION, Blocks.ALLIUM), Blocks.CHERRY_LOG, Blocks.WHITE_CARPET),
    TIMBER(Blocks.DARK_OAK_LOG, Blocks.CALCITE, Blocks.CALCITE, Mats.COBBLE, Mats.BRICK, Mats.DARK_OAK, Blocks.OAK_PLANKS, Blocks.DARK_OAK_DOOR,
            Blocks.DARK_OAK_TRAPDOOR, Blocks.DARK_OAK_FENCE, Blocks.LANTERN, Blocks.GLASS_PANE, Blocks.OAK_LEAVES, RoofKind.GABLE,
            List.of(Blocks.POPPY, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER), Blocks.OAK_LOG, Blocks.RED_CARPET),
    NORDIC(Blocks.STRIPPED_SPRUCE_LOG, Blocks.SPRUCE_PLANKS, Blocks.COBBLESTONE, Mats.COBBLE, Mats.DEEPSLATE_TILE, Mats.DARK_OAK, Blocks.SPRUCE_PLANKS,
            Blocks.SPRUCE_DOOR, Blocks.SPRUCE_TRAPDOOR, Blocks.SPRUCE_FENCE, Blocks.LANTERN, Blocks.GLASS_PANE, Blocks.SPRUCE_LEAVES, RoofKind.STEEP,
            List.of(Blocks.CORNFLOWER, Blocks.AZURE_BLUET), Blocks.SPRUCE_LOG, Blocks.LIGHT_GRAY_CARPET),
    MEDIEVAL(Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Mats.COBBLE, Mats.SPRUCE, Mats.STONE_BRICK, Blocks.SPRUCE_PLANKS,
            Blocks.SPRUCE_DOOR, Blocks.SPRUCE_TRAPDOOR, Blocks.SPRUCE_FENCE, Blocks.LANTERN, Blocks.GLASS_PANE, Blocks.OAK_LEAVES, RoofKind.HIP,
            List.of(Blocks.POPPY, Blocks.DANDELION), Blocks.OAK_LOG, Blocks.RED_CARPET),
    ASIAN(Blocks.STRIPPED_MANGROVE_LOG, Blocks.WHITE_CONCRETE, Blocks.WHITE_CONCRETE, Mats.STONE_BRICK, Mats.DEEPSLATE_TILE, Mats.DARK_OAK, Blocks.BAMBOO_PLANKS,
            Blocks.CHERRY_DOOR, Blocks.DARK_OAK_TRAPDOOR, Blocks.MANGROVE_FENCE, Blocks.LANTERN, Blocks.WHITE_STAINED_GLASS_PANE, Blocks.CHERRY_LEAVES, RoofKind.HIP,
            List.of(Blocks.PINK_TULIP, Blocks.ALLIUM), Blocks.CHERRY_LOG, Blocks.WHITE_CARPET),
    CHERRY(Blocks.STRIPPED_CHERRY_LOG, Blocks.CALCITE, Blocks.CALCITE, Mats.STONE_BRICK, Mats.CHERRY, Mats.BIRCH, Blocks.CHERRY_PLANKS,
            Blocks.CHERRY_DOOR, Blocks.CHERRY_TRAPDOOR, Blocks.CHERRY_FENCE, Blocks.LANTERN, Blocks.GLASS_PANE, Blocks.CHERRY_LEAVES, RoofKind.GABLE,
            List.of(Blocks.PINK_TULIP, Blocks.OXEYE_DAISY, Blocks.PEONY), Blocks.CHERRY_LOG, Blocks.PINK_CARPET),
    DESERT(Blocks.CUT_SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE, Mats.SANDSTONE, Mats.RED_SANDSTONE, Mats.SANDSTONE, Blocks.ACACIA_PLANKS,
            Blocks.ACACIA_DOOR, Blocks.ACACIA_TRAPDOOR, Blocks.ACACIA_FENCE, Blocks.LANTERN, Blocks.ORANGE_STAINED_GLASS_PANE, Blocks.ACACIA_LEAVES, RoofKind.BATTLEMENT,
            List.of(Blocks.ORANGE_TULIP, Blocks.DANDELION), Blocks.ACACIA_LOG, Blocks.ORANGE_CARPET),
    BRICK(Blocks.POLISHED_DEEPSLATE, Blocks.BRICKS, Blocks.BRICKS, Mats.DEEPSLATE_BRICK, Mats.DEEPSLATE_TILE, Mats.BLACKSTONE, Blocks.SPRUCE_PLANKS,
            Blocks.DARK_OAK_DOOR, Blocks.DARK_OAK_TRAPDOOR, Blocks.DARK_OAK_FENCE, Blocks.LANTERN, Blocks.GLASS_PANE, Blocks.OAK_LEAVES, RoofKind.GABLE,
            List.of(Blocks.RED_TULIP, Blocks.OXEYE_DAISY), Blocks.OAK_LOG, Blocks.BROWN_CARPET),
    MARBLE(Blocks.QUARTZ_PILLAR, Blocks.SMOOTH_QUARTZ, Blocks.QUARTZ_BRICKS, Mats.DIORITE, Mats.DARK_PRISMARINE, Mats.QUARTZ, Blocks.POLISHED_DIORITE,
            Blocks.BIRCH_DOOR, Blocks.BIRCH_TRAPDOOR, Blocks.BIRCH_FENCE, Blocks.LANTERN, Blocks.GLASS_PANE, Blocks.FLOWERING_AZALEA_LEAVES, RoofKind.HIP,
            List.of(Blocks.WHITE_TULIP, Blocks.LILY_OF_THE_VALLEY, Blocks.BLUE_ORCHID), Blocks.BIRCH_LOG, Blocks.CYAN_CARPET),
    COPPER(Blocks.STRIPPED_DARK_OAK_LOG, Blocks.TUFF_BRICKS, Blocks.POLISHED_TUFF, Mats.DEEPSLATE_BRICK, Mats.COPPER, Mats.DARK_OAK, Blocks.DARK_OAK_PLANKS,
            Blocks.DARK_OAK_DOOR, Blocks.DARK_OAK_TRAPDOOR, Blocks.DARK_OAK_FENCE, Blocks.LANTERN, Blocks.ORANGE_STAINED_GLASS_PANE, Blocks.OAK_LEAVES, RoofKind.HIP,
            List.of(Blocks.ORANGE_TULIP, Blocks.OXEYE_DAISY), Blocks.DARK_OAK_LOG, Blocks.GREEN_CARPET),
    DARK(Blocks.POLISHED_BASALT, Blocks.DEEPSLATE_BRICKS, Blocks.POLISHED_BLACKSTONE_BRICKS, Mats.BLACKSTONE, Mats.CRIMSON, Mats.BLACKSTONE, Blocks.DARK_OAK_PLANKS,
            Blocks.CRIMSON_DOOR, Blocks.CRIMSON_TRAPDOOR, Blocks.CRIMSON_FENCE, Blocks.SOUL_LANTERN, Blocks.RED_STAINED_GLASS_PANE, Blocks.DARK_OAK_LEAVES, RoofKind.STEEP,
            List.of(Blocks.RED_TULIP, Blocks.POPPY), Blocks.DARK_OAK_LOG, Blocks.RED_CARPET),
    MAGIC(Blocks.PURPUR_PILLAR, Blocks.CALCITE, Blocks.END_STONE_BRICKS, Mats.END_BRICK, Mats.WARPED, Mats.PURPUR, Blocks.WARPED_PLANKS,
            Blocks.WARPED_DOOR, Blocks.WARPED_TRAPDOOR, Blocks.WARPED_FENCE, Blocks.SOUL_LANTERN, Blocks.MAGENTA_STAINED_GLASS_PANE, Blocks.FLOWERING_AZALEA_LEAVES, RoofKind.STEEP,
            List.of(Blocks.ALLIUM, Blocks.BLUE_ORCHID), Blocks.CHERRY_LOG, Blocks.PURPLE_CARPET),
    /** Weiße Platten, graue Rahmen, hellblaue Lichtstreifen. Die Blöcke dazu holt {@code Palette} aus {@link Clean}. */
    CLEANROOM(Clean.FRAME.fallback, Clean.PLATE.fallback, Clean.PLATE.fallback, Mats.ANDESITE, Mats.ANDESITE, Mats.ANDESITE, Clean.TILE.fallback,
            Blocks.IRON_DOOR, Blocks.BIRCH_TRAPDOOR, Blocks.DIORITE_WALL, Blocks.SEA_LANTERN, Blocks.LIGHT_BLUE_STAINED_GLASS_PANE, Blocks.AZALEA_LEAVES, RoofKind.FLAT,
            List.of(Blocks.WHITE_TULIP, Blocks.BLUE_ORCHID), Blocks.BIRCH_LOG, Blocks.LIGHT_BLUE_CARPET);

    public final Block frame;
    public final Block wall;
    /** Wand im Erdgeschoss. */
    public final Block base;
    public final Mat plinth;
    public final Mat roof;
    public final Mat trim;
    public final Block floor;
    public final Block door;
    public final Block trapdoor;
    public final Block fence;
    public final Block lantern;
    public final Block pane;
    public final Block leaves;
    public final RoofKind roofKind;
    public final List<Block> flowers;
    public final Block trunk;
    public final Block carpet;

    Style(Block frame, Block wall, Block base, Mat plinth, Mat roof, Mat trim, Block floor, Block door, Block trapdoor, Block fence, Block lantern,
          Block pane, Block leaves, RoofKind roofKind, List<Block> flowers, Block trunk, Block carpet) {
        this.frame = frame;
        this.wall = wall;
        this.base = base;
        this.plinth = plinth;
        this.roof = roof;
        this.trim = trim;
        this.floor = floor;
        this.door = door;
        this.trapdoor = trapdoor;
        this.fence = fence;
        this.lantern = lantern;
        this.pane = pane;
        this.leaves = leaves;
        this.roofKind = roofKind;
        this.flowers = flowers;
        this.trunk = trunk;
        this.carpet = carpet;
    }

    /** Große Fenster ohne Läden und Sprossen. */
    public boolean modern() {
        return ordinal() <= COLORFUL.ordinal() || this == CLEANROOM;
    }

    public String key() {
        return "luftschloss.style." + name().toLowerCase(Locale.ROOT);
    }

    private static final class Mats {
        static final Mat COBBLE = new Mat(Blocks.COBBLESTONE, Blocks.COBBLESTONE_STAIRS, Blocks.COBBLESTONE_SLAB);
        static final Mat BRICK = new Mat(Blocks.BRICKS, Blocks.BRICK_STAIRS, Blocks.BRICK_SLAB);
        static final Mat DARK_OAK = new Mat(Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB);
        static final Mat SPRUCE = new Mat(Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB);
        static final Mat BIRCH = new Mat(Blocks.BIRCH_PLANKS, Blocks.BIRCH_STAIRS, Blocks.BIRCH_SLAB);
        static final Mat CHERRY = new Mat(Blocks.CHERRY_PLANKS, Blocks.CHERRY_STAIRS, Blocks.CHERRY_SLAB);
        static final Mat CRIMSON = new Mat(Blocks.CRIMSON_PLANKS, Blocks.CRIMSON_STAIRS, Blocks.CRIMSON_SLAB);
        static final Mat WARPED = new Mat(Blocks.WARPED_PLANKS, Blocks.WARPED_STAIRS, Blocks.WARPED_SLAB);
        static final Mat STONE_BRICK = new Mat(Blocks.STONE_BRICKS, Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB);
        static final Mat DEEPSLATE_TILE = new Mat(Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB);
        static final Mat DEEPSLATE_BRICK = new Mat(Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICK_STAIRS, Blocks.DEEPSLATE_BRICK_SLAB);
        static final Mat BLACKSTONE = new Mat(Blocks.POLISHED_BLACKSTONE, Blocks.POLISHED_BLACKSTONE_STAIRS, Blocks.POLISHED_BLACKSTONE_SLAB);
        static final Mat ANDESITE = new Mat(Blocks.POLISHED_ANDESITE, Blocks.POLISHED_ANDESITE_STAIRS, Blocks.POLISHED_ANDESITE_SLAB);
        static final Mat DIORITE = new Mat(Blocks.POLISHED_DIORITE, Blocks.POLISHED_DIORITE_STAIRS, Blocks.POLISHED_DIORITE_SLAB);
        static final Mat QUARTZ = new Mat(Blocks.SMOOTH_QUARTZ, Blocks.SMOOTH_QUARTZ_STAIRS, Blocks.SMOOTH_QUARTZ_SLAB);
        static final Mat SANDSTONE = new Mat(Blocks.SMOOTH_SANDSTONE, Blocks.SMOOTH_SANDSTONE_STAIRS, Blocks.SMOOTH_SANDSTONE_SLAB);
        static final Mat RED_SANDSTONE = new Mat(Blocks.SMOOTH_RED_SANDSTONE, Blocks.SMOOTH_RED_SANDSTONE_STAIRS, Blocks.SMOOTH_RED_SANDSTONE_SLAB);
        static final Mat DARK_PRISMARINE = new Mat(Blocks.DARK_PRISMARINE, Blocks.DARK_PRISMARINE_STAIRS, Blocks.DARK_PRISMARINE_SLAB);
        static final Mat COPPER = new Mat(Blocks.WAXED_OXIDIZED_CUT_COPPER, Blocks.WAXED_OXIDIZED_CUT_COPPER_STAIRS, Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB);
        static final Mat END_BRICK = new Mat(Blocks.END_STONE_BRICKS, Blocks.END_STONE_BRICK_STAIRS, Blocks.END_STONE_BRICK_SLAB);
        static final Mat PURPUR = new Mat(Blocks.PURPUR_BLOCK, Blocks.PURPUR_STAIRS, Blocks.PURPUR_SLAB);
    }
}
