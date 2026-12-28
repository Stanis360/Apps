package io.github.stanis360.luftschloss.plan;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Fertige Vorlagen zum direkten Hinstellen. Bei Fabriken wählt die Einerstelle der letzten Zahl die Bauform und die Zehnerstelle die Fassade. */
public enum Template {
    // BASE
    MEGA_BLOCK(Group.BASE, Items.NETHERITE_BLOCK, BuildKind.MEGA_BLOCK, Style.MODERN, DyeColor.CYAN, 63, 63, 3, 10, Option.CELLAR),
    MEGA_DOME(Group.BASE, Items.HEART_OF_THE_SEA, BuildKind.MEGA_DOME, Style.MODERN, DyeColor.LIGHT_BLUE, 77, 77, 2, 10),
    MEGA_TERRACE(Group.BASE, Items.END_CRYSTAL, BuildKind.MEGA_TERRACE, Style.MONO, DyeColor.LIME, 65, 65, 4, 10, Option.CELLAR),
    MEGA_FORTRESS(Group.BASE, Items.BLACK_CONCRETE, BuildKind.MEGA_BLOCK, Style.MONO, DyeColor.RED, 75, 75, 3, 21, Option.CELLAR),
    MEGA_REACTOR(Group.BASE, Items.HEAVY_CORE, BuildKind.MEGA_DOME, Style.CONCRETE, DyeColor.ORANGE, 85, 85, 3, 1),
    MEGA_GLASS(Group.BASE, Items.GLASS, BuildKind.MEGA_BLOCK, Style.MODERN, DyeColor.LIGHT_BLUE, 57, 57, 4, 30),
    MEGA_RAINBOW(Group.BASE, Items.MAGENTA_CONCRETE, BuildKind.MEGA_TERRACE, Style.COLORFUL, null, 57, 57, 5, 11),

    // POWER
    POWER_HALL(Group.POWER, Items.REDSTONE, BuildKind.HALL, Style.MODERN, DyeColor.YELLOW, 21, 31, 2, 0),
    POWER_PLANT(Group.POWER, Items.BLAST_FURNACE, BuildKind.FACTORY, Style.CONCRETE, DyeColor.YELLOW, 31, 37, 3, 0),
    POWER_PLANT_BLACK(Group.POWER, Items.COAL_BLOCK, BuildKind.FACTORY, Style.MONO, DyeColor.YELLOW, 29, 35, 3, 14),
    REACTOR_DOME(Group.POWER, Items.BEACON, BuildKind.REACTOR, Style.MODERN, DyeColor.YELLOW, 27, 37, 2, 10, Option.CELLAR),
    REACTOR_GLASS(Group.POWER, Items.LIGHT_BLUE_STAINED_GLASS, BuildKind.REACTOR, Style.MODERN, DyeColor.CYAN, 25, 35, 2, 31),
    REACTOR_FLAT(Group.POWER, Items.CRYING_OBSIDIAN, BuildKind.REACTOR, Style.CONCRETE, DyeColor.LIME, 31, 41, 4, 22, Option.CELLAR),
    REACTOR_BIG(Group.POWER, Items.NETHER_STAR, BuildKind.REACTOR, Style.MONO, DyeColor.ORANGE, 41, 51, 3, 10, Option.CELLAR),
    COOLING_TOWER(Group.POWER, Items.CAULDRON, BuildKind.COOLING_TOWER, Style.CONCRETE, DyeColor.RED, 23, 23, 6, 0),
    COOLING_TOWER_WHITE(Group.POWER, Items.SNOW_BLOCK, BuildKind.COOLING_TOWER, Style.MODERN, DyeColor.LIGHT_BLUE, 29, 29, 7, 5),
    GENERATOR_HOUSE(Group.POWER, Items.REDSTONE_BLOCK, BuildKind.FACTORY, Style.MODERN, DyeColor.YELLOW, 19, 21, 1, 56),
    BATTERY_HALL(Group.POWER, Items.COPPER_BLOCK, BuildKind.WAREHOUSE, Style.MONO, DyeColor.YELLOW, 21, 27, 2, 40),
    TRANSFORMER(Group.POWER, Items.LIGHTNING_ROD, BuildKind.REFINERY, Style.CONCRETE, DyeColor.YELLOW, 23, 19, 2, 0),
    STORM_TOWER(Group.POWER, Items.TRIDENT, BuildKind.CONTROL_TOWER, Style.MONO, DyeColor.LIGHT_BLUE, 17, 17, 8, 1),
    VOLCANO_FORGE(Group.POWER, Items.MAGMA_BLOCK, BuildKind.FACTORY, Style.MONO, DyeColor.ORANGE, 33, 33, 4, 5, Option.CELLAR),
    SOUND_HALL(Group.POWER, Items.NOTE_BLOCK, BuildKind.HANGAR, Style.MODERN, DyeColor.PURPLE, 23, 29, 2, 0),

    // ORE
    ORE_HALL(Group.ORE, Items.RAW_IRON, BuildKind.HALL, Style.CONCRETE, DyeColor.ORANGE, 25, 35, 3, 0),
    SMELTER(Group.ORE, Items.FURNACE, BuildKind.FACTORY, Style.MONO, DyeColor.ORANGE, 29, 35, 3, 20),
    SMELTER_WHITE(Group.ORE, Items.IRON_INGOT, BuildKind.FACTORY, Style.MODERN, DyeColor.ORANGE, 27, 31, 2, 13),
    STEELWORKS(Group.ORE, Items.IRON_BLOCK, BuildKind.FACTORY, Style.CONCRETE, DyeColor.RED, 39, 45, 4, 25, Option.CELLAR),
    DRILL_STATION(Group.ORE, Items.IRON_PICKAXE, BuildKind.REFINERY, Style.MONO, DyeColor.ORANGE, 25, 21, 4, 1, Option.CELLAR),
    ORE_MILL(Group.ORE, Items.GRINDSTONE, BuildKind.FACTORY, Style.CONCRETE, DyeColor.BROWN, 23, 29, 2, 42),
    CRUSHER(Group.ORE, Items.GRAVEL, BuildKind.WAREHOUSE, Style.CONCRETE, DyeColor.ORANGE, 23, 31, 3, 21),
    GEM_WORKS(Group.ORE, Items.DIAMOND, BuildKind.FACTORY, Style.MODERN, DyeColor.CYAN, 25, 27, 2, 33),
    GOLD_WORKS(Group.ORE, Items.GOLD_INGOT, BuildKind.FACTORY, Style.MONO, DyeColor.YELLOW, 25, 31, 2, 44),
    PLANET_LAB(Group.ORE, Items.ENDER_PEARL, BuildKind.REACTOR, Style.MODERN, DyeColor.PURPLE, 33, 43, 3, 31),
    RIFT_STATION(Group.ORE, Items.CLOCK, BuildKind.REACTOR, Style.MONO, DyeColor.MAGENTA, 25, 33, 2, 0),
    INGOT_STORE(Group.ORE, Items.COPPER_INGOT, BuildKind.WAREHOUSE, Style.MODERN, DyeColor.ORANGE, 21, 25, 2, 13),
    BRICK_WORKS(Group.ORE, Items.BRICKS, BuildKind.FACTORY, Style.BRICK, null, 27, 33, 2, 10),

    // STORAGE
    STORAGE_HALL(Group.STORAGE, Items.CHEST, BuildKind.HALL, Style.MONO, DyeColor.CYAN, 21, 25, 2, 0),
    ME_CENTER(Group.STORAGE, Items.ENDER_CHEST, BuildKind.DATACENTER, Style.MONO, DyeColor.CYAN, 27, 27, 2, 40, Option.CELLAR),
    ME_CENTER_WHITE(Group.STORAGE, Items.QUARTZ_BLOCK, BuildKind.DATACENTER, Style.MODERN, DyeColor.LIGHT_BLUE, 25, 25, 3, 11),
    ME_TOWER(Group.STORAGE, Items.AMETHYST_SHARD, BuildKind.DATACENTER, Style.MODERN, DyeColor.PURPLE, 21, 21, 5, 12),
    ME_FORTRESS(Group.STORAGE, Items.OBSIDIAN, BuildKind.DATACENTER, Style.MONO, DyeColor.LIME, 33, 33, 2, 42, Option.CELLAR),
    SERVER_FARM(Group.STORAGE, Items.COMPARATOR, BuildKind.DATACENTER, Style.CONCRETE, DyeColor.BLUE, 31, 41, 2, 20),
    WAREHOUSE(Group.STORAGE, Items.BARREL, BuildKind.WAREHOUSE, Style.MODERN, DyeColor.BLUE, 35, 41, 3, 10),
    HIGH_RACK(Group.STORAGE, Items.SCAFFOLDING, BuildKind.WAREHOUSE, Style.CONCRETE, DyeColor.CYAN, 31, 45, 3, 22),
    LOGISTICS(Group.STORAGE, Items.MINECART, BuildKind.WAREHOUSE, Style.MONO, DyeColor.ORANGE, 45, 33, 2, 1),
    SILO_ROW(Group.STORAGE, Items.HOPPER, BuildKind.SILO, Style.MODERN, DyeColor.CYAN, 35, 11, 4, 0),
    SILO_FIELD(Group.STORAGE, Items.WHEAT, BuildKind.SILO, Style.CONCRETE, DyeColor.GREEN, 33, 33, 4, 0),
    TANK_FARM(Group.STORAGE, Items.SLIME_BALL, BuildKind.SILO, Style.MODERN, DyeColor.LIME, 29, 29, 3, 1),
    FLUID_STORE(Group.STORAGE, Items.WATER_BUCKET, BuildKind.SILO, Style.MONO, DyeColor.BLUE, 33, 22, 3, 3),
    DRUM_STORE(Group.STORAGE, Items.LAVA_BUCKET, BuildKind.SILO, Style.CONCRETE, DyeColor.RED, 28, 28, 3, 2),

    // MACHINES
    MACHINE_HALL(Group.MACHINES, Items.PISTON, BuildKind.HALL, Style.MODERN, DyeColor.LIME, 21, 31, 2, 0),
    FACTORY_WHITE(Group.MACHINES, Items.WHITE_CONCRETE, BuildKind.FACTORY, Style.MODERN, DyeColor.LIME, 29, 35, 2, 10),
    FACTORY_BLACK(Group.MACHINES, Items.BLACK_CONCRETE, BuildKind.FACTORY, Style.MONO, DyeColor.LIME, 29, 35, 2, 10),
    FACTORY_GRAY(Group.MACHINES, Items.GRAY_CONCRETE, BuildKind.FACTORY, Style.CONCRETE, DyeColor.CYAN, 29, 35, 2, 0),
    FACTORY_GLASS(Group.MACHINES, Items.GLASS, BuildKind.FACTORY, Style.MODERN, DyeColor.BLUE, 27, 33, 2, 36),
    FACTORY_TWIN(Group.MACHINES, Items.STICKY_PISTON, BuildKind.FACTORY, Style.MODERN, DyeColor.RED, 37, 31, 2, 13),
    FACTORY_OFFICE(Group.MACHINES, Items.IRON_DOOR, BuildKind.FACTORY, Style.MONO, DyeColor.CYAN, 33, 31, 2, 11),
    FACTORY_BIG(Group.MACHINES, Items.DISPENSER, BuildKind.FACTORY, Style.CONCRETE, DyeColor.LIME, 51, 55, 4, 16, Option.CELLAR),
    WORKSHOP(Group.MACHINES, Items.SMITHING_TABLE, BuildKind.FACTORY, Style.MODERN, DyeColor.ORANGE, 19, 21, 1, 21),
    WORKSHOP_BLACK(Group.MACHINES, Items.ANVIL, BuildKind.FACTORY, Style.MONO, DyeColor.MAGENTA, 19, 23, 1, 44),
    ASSEMBLY(Group.MACHINES, Items.CRAFTER, BuildKind.WAREHOUSE, Style.MODERN, DyeColor.LIME, 27, 39, 3, 31),
    AUTOCRAFT(Group.MACHINES, Items.CRAFTING_TABLE, BuildKind.DATACENTER, Style.CONCRETE, DyeColor.LIME, 29, 29, 2, 11, Option.CELLAR),
    HANGAR(Group.MACHINES, Items.ELYTRA, BuildKind.HANGAR, Style.MODERN, DyeColor.BLUE, 29, 39, 3, 0),
    HANGAR_BLACK(Group.MACHINES, Items.PHANTOM_MEMBRANE, BuildKind.HANGAR, Style.MONO, DyeColor.RED, 33, 45, 4, 2),
    COLOR_HALL(Group.MACHINES, Items.PINK_CONCRETE, BuildKind.HALL, Style.COLORFUL, null, 21, 31, 2, 0),
    COLOR_FACTORY(Group.MACHINES, Items.MAGENTA_CONCRETE, BuildKind.FACTORY, Style.COLORFUL, null, 29, 35, 2, 10),
    COLOR_RED(Group.MACHINES, Items.RED_CONCRETE, BuildKind.FACTORY, Style.COLORFUL, DyeColor.RED, 25, 31, 2, 4),
    COLOR_BLUE(Group.MACHINES, Items.BLUE_CONCRETE, BuildKind.FACTORY, Style.COLORFUL, DyeColor.BLUE, 25, 31, 2, 20),
    COLOR_YELLOW(Group.MACHINES, Items.YELLOW_CONCRETE, BuildKind.FACTORY, Style.COLORFUL, DyeColor.YELLOW, 25, 31, 2, 5),

    // CHEMISTRY
    LAB_WHITE(Group.CHEMISTRY, Items.BREWING_STAND, BuildKind.LAB, Style.MODERN, DyeColor.LIGHT_BLUE, 23, 17, 3, 30, Option.CELLAR),
    LAB_BLACK(Group.CHEMISTRY, Items.GLASS_BOTTLE, BuildKind.LAB, Style.MONO, DyeColor.LIME, 25, 19, 3, 0),
    LAB_TERRACE(Group.CHEMISTRY, Items.FLOWERING_AZALEA, BuildKind.LAB, Style.CONCRETE, DyeColor.GREEN, 27, 25, 4, 1),
    LAB_TOWER(Group.CHEMISTRY, Items.EXPERIENCE_BOTTLE, BuildKind.LAB, Style.MODERN, DyeColor.MAGENTA, 27, 21, 7, 32),
    LAB_COLOR(Group.CHEMISTRY, Items.MAGENTA_DYE, BuildKind.LAB, Style.COLORFUL, null, 23, 17, 4, 40),
    REFINERY(Group.CHEMISTRY, Items.BLAZE_POWDER, BuildKind.REFINERY, Style.MODERN, DyeColor.ORANGE, 31, 23, 4, 0),
    REFINERY_BLACK(Group.CHEMISTRY, Items.COAL, BuildKind.REFINERY, Style.MONO, DyeColor.RED, 35, 25, 5, 1),
    CHEMISTRY(Group.CHEMISTRY, Items.SLIME_BLOCK, BuildKind.FACTORY, Style.MODERN, DyeColor.LIME, 33, 33, 2, 42),
    GAS_WORKS(Group.CHEMISTRY, Items.WIND_CHARGE, BuildKind.FACTORY, Style.CONCRETE, DyeColor.LIGHT_BLUE, 33, 35, 3, 2),
    ENRICHMENT(Group.CHEMISTRY, Items.GLOWSTONE_DUST, BuildKind.DATACENTER, Style.CONCRETE, DyeColor.YELLOW, 25, 31, 3, 50),
    CONTROL_TOWER(Group.CHEMISTRY, Items.SPYGLASS, BuildKind.CONTROL_TOWER, Style.MODERN, DyeColor.RED, 17, 17, 7, 0),
    CONTROL_TOWER_BIG(Group.CHEMISTRY, Items.RECOVERY_COMPASS, BuildKind.CONTROL_TOWER, Style.CONCRETE, DyeColor.CYAN, 25, 25, 9, 1),

    // LIFE
    MOB_HALL(Group.LIFE, Items.ZOMBIE_HEAD, BuildKind.HALL, Style.MONO, DyeColor.RED, 17, 21, 2, 0),
    MOB_FACTORY(Group.LIFE, Items.ROTTEN_FLESH, BuildKind.FACTORY, Style.MONO, DyeColor.RED, 25, 29, 3, 21, Option.CELLAR),
    BLACK_HOLE(Group.LIFE, Items.ENDER_EYE, BuildKind.REACTOR, Style.MONO, DyeColor.PURPLE, 31, 41, 2, 10, Option.CELLAR),
    BIO_LAB(Group.LIFE, Items.MOSS_BLOCK, BuildKind.LAB, Style.MODERN, DyeColor.GREEN, 23, 21, 3, 31),
    FARM(Group.LIFE, Items.WHEAT_SEEDS, BuildKind.GREENHOUSE, Style.MODERN, DyeColor.GREEN, 15, 25, 2, 0),
    FARM_BIG(Group.LIFE, Items.MELON, BuildKind.GREENHOUSE, Style.MONO, DyeColor.LIME, 25, 41, 3, 0),
    FARM_HALL(Group.LIFE, Items.HAY_BLOCK, BuildKind.HANGAR, Style.MODERN, DyeColor.GREEN, 25, 35, 2, 3),
    TREE_HALL(Group.LIFE, Items.OAK_SAPLING, BuildKind.REACTOR, Style.MODERN, DyeColor.GREEN, 35, 45, 5, 31),
    FISH_HALL(Group.LIFE, Items.FISHING_ROD, BuildKind.HANGAR, Style.CONCRETE, DyeColor.CYAN, 31, 41, 3, 1),
    MAGIC_FACTORY(Group.LIFE, Items.ENCHANTING_TABLE, BuildKind.FACTORY, Style.MONO, DyeColor.PURPLE, 25, 29, 2, 53),
    MAGIC_TOWER(Group.LIFE, Items.AMETHYST_CLUSTER, BuildKind.TOWER_HOUSE, Style.MAGIC, DyeColor.PURPLE, 13, 13, 7, 0, Option.FURNITURE),

    // OTHER
    MODERN_HOUSE(Group.OTHER, Items.OAK_DOOR, BuildKind.HOUSE, Style.MODERN, null, 15, 13, 2, 2, Option.FURNITURE, Option.BALCONY),
    BLACK_HOUSE(Group.OTHER, Items.DARK_OAK_DOOR, BuildKind.HOUSE, Style.MONO, null, 17, 13, 2, 3, Option.FURNITURE),
    MODERN_VILLA(Group.OTHER, Items.QUARTZ_PILLAR, BuildKind.VILLA, Style.MODERN, null, 23, 19, 3, 4, Option.FURNITURE, Option.GARDEN),
    SKYSCRAPER(Group.OTHER, Items.STONE_BRICKS, BuildKind.TOWER_HOUSE, Style.MODERN, null, 13, 13, 10, 1, Option.FURNITURE),
    TIMBER_HOUSE(Group.OTHER, Items.DARK_OAK_LOG, BuildKind.HOUSE, Style.TIMBER, null, 15, 13, 2, 1, Option.FURNITURE, Option.CHIMNEY, Option.GARDEN),
    CASTLE(Group.OTHER, Items.CHISELED_STONE_BRICKS, BuildKind.CASTLE, Style.MEDIEVAL, null, 43, 43, 3, 0, Option.FURNITURE),
    MODERN_VILLAGE(Group.OTHER, Items.BELL, BuildKind.VILLAGE, Style.MODERN, null, 57, 57, 2, 5, Option.FURNITURE),
    PAGODA(Group.OTHER, Items.CHERRY_LEAVES, BuildKind.PAGODA, Style.ASIAN, null, 17, 17, 5, 0, Option.FURNITURE),
    LIGHTHOUSE(Group.OTHER, Items.LANTERN, BuildKind.LIGHTHOUSE, Style.MODERN, null, 11, 11, 8, 0, Option.FURNITURE, Option.ISLAND),
    BUILD_ISLAND(Group.OTHER, Items.GRASS_BLOCK, BuildKind.ISLAND_ONLY, Style.MODERN, null, 41, 41, 1, 0),

    // CLEAN
    CLEAN_STARTER(Items.CRAFTING_TABLE, BuildKind.CLEAN_STARTER, 13, 11, 1),
    CLEAN_STARTER_BIG(Items.FURNACE, BuildKind.CLEAN_STARTER, 19, 17, 1),
    CLEAN_ORE(Items.RAW_IRON, BuildKind.CLEAN_ORE, 23, 13, 2),
    CLEAN_ORE_BIG(Items.RAW_GOLD, BuildKind.CLEAN_ORE, 31, 25, 2),
    CLEAN_SMELTER(Items.BLAST_FURNACE, BuildKind.CLEAN_SMELTER, 27, 25, 2),
    CLEAN_CHEMISTRY(Items.BREWING_STAND, BuildKind.CLEAN_CHEMISTRY, 29, 23, 1),
    CLEAN_ELECTRONICS(Items.COMPARATOR, BuildKind.CLEAN_ELECTRONICS, 27, 19, 1),
    CLEAN_LAB(Items.SPYGLASS, BuildKind.CLEAN_LAB, 23, 19, 1),
    CLEAN_BIO(Items.OAK_SAPLING, BuildKind.CLEAN_BIO, 19, 29, 1),
    CLEAN_POWER(Items.REDSTONE_BLOCK, BuildKind.CLEAN_POWER, 33, 27, 1),
    CLEAN_DATACENTER(Items.ENDER_CHEST, BuildKind.CLEAN_DATACENTER, 31, 33, 1),
    CLEAN_DATACENTER_BIG(Items.ENDER_EYE, BuildKind.CLEAN_DATACENTER, 43, 45, 2),
    CLEAN_CRAFTING(Items.CRAFTER, BuildKind.CLEAN_CRAFTING, 37, 31, 1),
    CLEAN_STORAGE(Items.BARREL, BuildKind.CLEAN_STORAGE, 29, 33, 2),
    CLEAN_DRILL(Items.IRON_PICKAXE, BuildKind.CLEAN_DRILL, 23, 33, 2),
    CLEAN_HOME(Items.WHITE_BED, BuildKind.CLEAN_HOME, 17, 13, 1, Option.FURNITURE),
    CLEAN_COMPLEX(Items.NETHER_STAR, BuildKind.CLEAN_COMPLEX, 95, 95, 1),
    CLEAN_WORLD(Items.BEACON, BuildKind.CLEAN_WORLD, 45, 45, 1);

    /** Eine Seite in der Vorlagenliste. */
    public enum Group {
        BASE(Items.NETHERITE_BLOCK), POWER(Items.REDSTONE), ORE(Items.RAW_IRON), STORAGE(Items.CHEST), MACHINES(Items.PISTON), CHEMISTRY(Items.BREWING_STAND),
        LIFE(Items.ZOMBIE_HEAD), OTHER(Items.OAK_DOOR), CLEAN(Items.LIGHT_BLUE_STAINED_GLASS);

        /** Reihenfolge in der Anzeige. Die Reinraum-Fabriken stehen vorne, im Code aber hinten. */
        public static final List<Group> SHOWN = Stream.concat(Stream.of(CLEAN), Arrays.stream(values()).filter(group -> group != CLEAN)).toList();

        public final Item icon;

        Group(Item icon) {
            this.icon = icon;
        }

        public List<Template> templates() {
            return Arrays.stream(Template.values()).filter(t -> t.group == this).toList();
        }

        public String key() {
            return "luftschloss.group." + name().toLowerCase(Locale.ROOT);
        }
    }

    public final Group group;
    public final Item icon;
    public final Plan plan;

    Template(Group group, Item icon, BuildKind kind, Style style, DyeColor accent, int width, int depth, int floors, int seed, Option... options) {
        this.group = group;
        this.icon = icon;
        int bits = 0;
        for (Option option : options) {
            bits |= option.bit();
        }
        plan = new Plan(kind, style, accent == null ? Plan.NO_ACCENT : accent.getId(), width, depth, floors, RoofKind.AUTO, seed, bits, Sketch.EMPTY, Finish.AUTO);
    }

    /** Reinraum-Fabrik ohne Akzentfarbe, die Streifen leuchten hellblau. */
    Template(Item icon, BuildKind kind, int width, int depth, int floors, Option... options) {
        this(Group.CLEAN, icon, kind, Style.CLEANROOM, null, width, depth, floors, 0, options);
    }

    public String key() {
        return "luftschloss.template." + name().toLowerCase(Locale.ROOT);
    }
}
