package io.github.stanis360.luftschloss.plan;

import static io.github.stanis360.luftschloss.plan.Option.BALCONY;
import static io.github.stanis360.luftschloss.plan.Option.CELLAR;
import static io.github.stanis360.luftschloss.plan.Option.CHIMNEY;
import static io.github.stanis360.luftschloss.plan.Option.FURNITURE;
import static io.github.stanis360.luftschloss.plan.Option.GARDEN;
import static io.github.stanis360.luftschloss.plan.Option.ISLAND;
import static io.github.stanis360.luftschloss.plan.Option.TOWER;

import java.util.Locale;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Was gebaut werden kann, mit erlaubten Maßen (kleinster, größter, üblicher Wert) und passenden Extras. */
public enum BuildKind {
    // Fabriken und Anlagen, innen immer frei für Maschinen
    FACTORY(Items.BLAST_FURNACE, 17, 63, 25, 19, 63, 31, 1, 5, 2, true, ISLAND, CELLAR),
    HALL(Items.IRON_BLOCK, 11, 63, 21, 11, 63, 31, 2, 6, 2, true, ISLAND, CELLAR),
    WAREHOUSE(Items.BARREL, 13, 63, 27, 13, 63, 33, 1, 5, 2, true, ISLAND, CELLAR),
    LAB(Items.BREWING_STAND, 17, 41, 21, 13, 41, 17, 1, 8, 3, false, ISLAND, CELLAR),
    DATACENTER(Items.ENDER_CHEST, 21, 51, 25, 21, 51, 25, 1, 5, 2, false, ISLAND, CELLAR),
    REACTOR(Items.BEACON, 17, 47, 25, 25, 55, 35, 1, 5, 2, false, ISLAND, CELLAR),
    COOLING_TOWER(Items.CAULDRON, 15, 39, 21, 15, 39, 21, 3, 9, 5, false, ISLAND, CELLAR),
    SILO(Items.HOPPER, 11, 47, 23, 11, 47, 12, 1, 6, 3, false, ISLAND),
    REFINERY(Items.LAVA_BUCKET, 19, 47, 27, 17, 39, 19, 1, 6, 3, false, ISLAND, CELLAR),
    HANGAR(Items.ELYTRA, 17, 47, 25, 17, 63, 31, 1, 5, 2, false, ISLAND, CELLAR),
    CONTROL_TOWER(Items.SPYGLASS, 13, 25, 17, 13, 25, 17, 3, 12, 6, false, ISLAND),
    // Riesige Basen mit Platz für ME-System und Hauptmaschinen
    MEGA_BLOCK(Items.NETHERITE_BLOCK, 51, 95, 63, 51, 95, 63, 1, 5, 3, false, ISLAND, CELLAR),
    MEGA_DOME(Items.HEART_OF_THE_SEA, 65, 95, 75, 65, 95, 75, 1, 4, 2, false, ISLAND, CELLAR),
    MEGA_TERRACE(Items.END_CRYSTAL, 45, 95, 65, 45, 95, 65, 2, 6, 4, false, ISLAND, CELLAR),
    // Häuser und Schönes
    HOUSE(Items.OAK_DOOR, 7, 31, 13, 7, 31, 11, 1, 5, 2, true, FURNITURE, GARDEN, ISLAND, TOWER, CHIMNEY, BALCONY, CELLAR),
    VILLA(Items.QUARTZ_PILLAR, 15, 41, 23, 13, 41, 19, 2, 5, 2, true, FURNITURE, GARDEN, ISLAND, TOWER, CHIMNEY, BALCONY, CELLAR),
    TOWER_HOUSE(Items.STONE_BRICKS, 9, 21, 9, 9, 21, 9, 2, 14, 6, true, FURNITURE, ISLAND),
    CASTLE(Items.CHISELED_STONE_BRICKS, 31, 63, 43, 31, 63, 43, 2, 5, 3, true, FURNITURE, ISLAND),
    GREENHOUSE(Items.GLASS, 9, 31, 13, 9, 47, 21, 1, 3, 1, false, ISLAND),
    WINDMILL(Items.WHEAT, 9, 17, 11, 9, 17, 11, 3, 6, 4, false, FURNITURE, ISLAND),
    LIGHTHOUSE(Items.LANTERN, 9, 17, 11, 9, 17, 11, 4, 14, 8, false, FURNITURE, ISLAND),
    TEMPLE(Items.QUARTZ_BLOCK, 13, 41, 17, 15, 55, 27, 1, 3, 2, false, ISLAND),
    PAGODA(Items.CHERRY_SAPLING, 11, 25, 15, 11, 25, 15, 3, 7, 5, false, FURNITURE, ISLAND),
    PAVILION(Items.OAK_FENCE, 7, 21, 9, 7, 21, 9, 1, 2, 1, true, ISLAND),
    FOUNTAIN(Items.WATER_BUCKET, 7, 25, 11, 7, 25, 11, 1, 3, 1, false, ISLAND),
    BRIDGE(Items.STONE_BRICK_STAIRS, 5, 11, 5, 9, 63, 25, 1, 1, 1, false),
    TREE(Items.OAK_SAPLING, 9, 31, 17, 9, 31, 17, 2, 8, 4, false, ISLAND),
    ISLAND_ONLY(Items.GRASS_BLOCK, 9, 63, 25, 9, 63, 25, 1, 1, 1, false, GARDEN),
    VILLAGE(Items.BELL, 41, 63, 57, 41, 63, 57, 1, 3, 2, true, FURNITURE, GARDEN, ISLAND),
    /** Der selbst gezeichnete Grundriss. Maße und Stockwerke stehen in der Zeichnung. */
    SKETCH(Items.WRITABLE_BOOK, 1, 48, 48, 1, 48, 48, 1, 8, 1, true, FURNITURE, ISLAND, CHIMNEY, CELLAR),
    // Reinraum-Fabriken mit markierten Stellplätzen und Kabelkanal, aus Cleanroom
    CLEAN_STARTER(Items.CRAFTING_TABLE, 13, 25, 13, 11, 25, 11, 1, 4, 1, false, ISLAND),
    CLEAN_ORE(Items.RAW_IRON, 15, 47, 23, 13, 41, 13, 1, 4, 2, false, ISLAND),
    CLEAN_SMELTER(Items.BLAST_FURNACE, 21, 47, 27, 19, 47, 25, 1, 5, 2, false, ISLAND),
    CLEAN_CHEMISTRY(Items.BREWING_STAND, 29, 47, 29, 21, 45, 23, 1, 4, 1, false, ISLAND),
    CLEAN_ELECTRONICS(Items.COMPARATOR, 19, 51, 27, 15, 45, 19, 1, 4, 1, false, ISLAND),
    CLEAN_LAB(Items.SPYGLASS, 21, 37, 23, 19, 33, 19, 1, 3, 1, false, ISLAND),
    CLEAN_BIO(Items.OAK_SAPLING, 17, 31, 19, 19, 55, 29, 1, 4, 1, false, ISLAND),
    CLEAN_POWER(Items.REDSTONE_BLOCK, 27, 51, 33, 23, 51, 27, 1, 4, 1, false, ISLAND),
    CLEAN_DATACENTER(Items.ENDER_CHEST, 25, 55, 31, 27, 55, 33, 1, 3, 1, false, ISLAND),
    CLEAN_CRAFTING(Items.CRAFTER, 25, 55, 37, 23, 55, 31, 1, 4, 1, false, ISLAND),
    CLEAN_STORAGE(Items.BARREL, 21, 55, 29, 19, 55, 33, 1, 4, 2, false, ISLAND),
    CLEAN_DRILL(Items.IRON_PICKAXE, 21, 33, 23, 27, 45, 33, 1, 4, 2, false),
    CLEAN_HOME(Items.WHITE_BED, 15, 25, 17, 13, 21, 13, 1, 2, 1, false, FURNITURE, ISLAND),
    CLEAN_COMPLEX(Items.NETHER_STAR, 95, 111, 95, 95, 111, 95, 1, 3, 1, false),
    CLEAN_WORLD(Items.BEACON, 41, 63, 45, 41, 63, 45, 1, 4, 1, false, ISLAND);

    public final Item icon;
    public final int minWidth;
    public final int maxWidth;
    public final int width;
    public final int minDepth;
    public final int maxDepth;
    public final int depth;
    public final int minFloors;
    public final int maxFloors;
    public final int floors;
    public final boolean roofChoice;
    private final int options;

    BuildKind(Item icon, int minWidth, int maxWidth, int width, int minDepth, int maxDepth, int depth, int minFloors, int maxFloors, int floors,
              boolean roofChoice, Option... options) {
        this.icon = icon;
        this.minWidth = minWidth;
        this.maxWidth = maxWidth;
        this.width = width;
        this.minDepth = minDepth;
        this.maxDepth = maxDepth;
        this.depth = depth;
        this.minFloors = minFloors;
        this.maxFloors = maxFloors;
        this.floors = floors;
        this.roofChoice = roofChoice;
        int bits = 0;
        for (Option option : options) {
            bits |= option.bit();
        }
        this.options = bits;
    }

    public boolean allows(Option option) {
        return (options & option.bit()) != 0;
    }

    public int options() {
        return options;
    }

    /** Runde Bauten haben nur einen Durchmesser. */
    public boolean round() {
        return this == WINDMILL || this == LIGHTHOUSE || this == FOUNTAIN || this == TREE || this == PAGODA || this == COOLING_TOWER || this == CONTROL_TOWER || this == MEGA_DOME || this == CLEAN_WORLD;
    }

    /** Fabriken, Anlagen und große Basen aus {@code Industry}. */
    public boolean industrial() {
        return ordinal() <= MEGA_TERRACE.ordinal() && this != HALL || clean();
    }

    /** Reinraum-Fabriken aus {@code Cleanroom}. */
    public boolean clean() {
        return ordinal() >= CLEAN_STARTER.ordinal();
    }

    /** Höhe eines Stockwerks, wenn das Gebäude betretbare Ebenen übereinander hat, sonst 0. */
    public int storey() {
        return switch (this) {
            case LAB, REFINERY, CONTROL_TOWER -> 5;
            case DATACENTER -> 6;
            case MEGA_BLOCK -> 8;
            case MEGA_DOME, MEGA_TERRACE -> 7;
            default -> 0;
        };
    }

    /** Wie viele Stockwerke ungefähr so viele Blöcke hoch sind. */
    public int floorsFor(int blocks) {
        return switch (this) {
            case FACTORY, HANGAR, SILO -> Math.round((blocks - 6) / 3f);
            case WAREHOUSE -> Math.round((blocks - 7) / 3f);
            case REACTOR -> Math.round((blocks - 5 - width / 2f) / 2);
            case COOLING_TOWER -> Math.round(blocks / 6f);
            case CLEAN_STARTER, CLEAN_ORE, CLEAN_ELECTRONICS, CLEAN_STORAGE -> Math.round((blocks - 5) / 2f);
            default -> Math.round(blocks / (float) (storey() > 0 ? storey() : 4));
        };
    }

    public String key() {
        return "luftschloss.kind." + name().toLowerCase(Locale.ROOT);
    }
}
