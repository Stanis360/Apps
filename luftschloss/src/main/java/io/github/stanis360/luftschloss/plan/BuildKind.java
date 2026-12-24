package io.github.stanis360.luftschloss.plan;

import static io.github.stanis360.luftschloss.plan.Option.BALCONY;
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
    HOUSE(Items.OAK_DOOR, 7, 31, 13, 7, 31, 11, 1, 5, 2, true, FURNITURE, GARDEN, ISLAND, TOWER, CHIMNEY, BALCONY),
    VILLA(Items.QUARTZ_PILLAR, 15, 41, 23, 13, 41, 19, 2, 5, 2, true, FURNITURE, GARDEN, ISLAND, TOWER, CHIMNEY, BALCONY),
    TOWER_HOUSE(Items.STONE_BRICKS, 9, 21, 9, 9, 21, 9, 2, 14, 6, true, FURNITURE, ISLAND),
    CASTLE(Items.CHISELED_STONE_BRICKS, 31, 63, 43, 31, 63, 43, 2, 5, 3, true, FURNITURE, ISLAND),
    HALL(Items.IRON_BLOCK, 11, 63, 21, 11, 63, 31, 2, 6, 2, true, ISLAND),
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
    SKETCH(Items.WRITABLE_BOOK, 1, 48, 48, 1, 48, 48, 1, 8, 1, true, FURNITURE, ISLAND, CHIMNEY);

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
        return this == WINDMILL || this == LIGHTHOUSE || this == FOUNTAIN || this == TREE || this == PAGODA;
    }

    public String key() {
        return "luftschloss.kind." + name().toLowerCase(Locale.ROOT);
    }
}
