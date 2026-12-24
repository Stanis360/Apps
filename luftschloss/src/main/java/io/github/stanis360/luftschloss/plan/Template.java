package io.github.stanis360.luftschloss.plan;

import java.util.Locale;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Fertige Vorlagen zum direkten Hinstellen. */
public enum Template {
    MODERN_HOUSE(Items.WHITE_CONCRETE, BuildKind.HOUSE, Style.MODERN, null, 15, 13, 2, 2, Option.FURNITURE, Option.BALCONY),
    MODERN_VILLA(Items.QUARTZ_BLOCK, BuildKind.VILLA, Style.MODERN, null, 23, 19, 3, 4, Option.FURNITURE, Option.GARDEN),
    BLACK_HOUSE(Items.BLACK_CONCRETE, BuildKind.HOUSE, Style.MONO, null, 17, 13, 2, 3, Option.FURNITURE),
    SKYSCRAPER(Items.GRAY_CONCRETE, BuildKind.TOWER_HOUSE, Style.MODERN, null, 13, 13, 10, 1, Option.FURNITURE),
    POWER_HALL(Items.REDSTONE, BuildKind.HALL, Style.MODERN, DyeColor.YELLOW, 21, 31, 2, 0),
    STORAGE_HALL(Items.CHEST, BuildKind.HALL, Style.MONO, DyeColor.CYAN, 21, 25, 2, 0),
    ORE_HALL(Items.RAW_IRON, BuildKind.HALL, Style.CONCRETE, DyeColor.ORANGE, 25, 35, 3, 0),
    MACHINE_HALL(Items.PISTON, BuildKind.HALL, Style.MODERN, DyeColor.LIME, 21, 31, 2, 0),
    MOB_HALL(Items.ZOMBIE_HEAD, BuildKind.HALL, Style.MONO, DyeColor.RED, 17, 21, 2, 0),
    COLOR_HALL(Items.PINK_CONCRETE, BuildKind.HALL, Style.COLORFUL, null, 21, 31, 2, 0),
    MAGIC_TOWER(Items.AMETHYST_SHARD, BuildKind.TOWER_HOUSE, Style.MAGIC, DyeColor.PURPLE, 13, 13, 7, 0, Option.FURNITURE),
    FARM(Items.WHEAT, BuildKind.GREENHOUSE, Style.MODERN, DyeColor.GREEN, 15, 25, 2, 0),
    CASTLE(Items.STONE_BRICKS, BuildKind.CASTLE, Style.MEDIEVAL, null, 43, 43, 3, 0, Option.FURNITURE),
    MODERN_VILLAGE(Items.BELL, BuildKind.VILLAGE, Style.MODERN, null, 57, 57, 2, 5, Option.FURNITURE),
    TIMBER_HOUSE(Items.DARK_OAK_LOG, BuildKind.HOUSE, Style.TIMBER, null, 15, 13, 2, 1, Option.FURNITURE, Option.CHIMNEY, Option.GARDEN),
    PAGODA(Items.CHERRY_LEAVES, BuildKind.PAGODA, Style.ASIAN, null, 17, 17, 5, 0, Option.FURNITURE),
    LIGHTHOUSE(Items.LANTERN, BuildKind.LIGHTHOUSE, Style.MODERN, null, 11, 11, 8, 0, Option.FURNITURE, Option.ISLAND),
    BUILD_ISLAND(Items.GRASS_BLOCK, BuildKind.ISLAND_ONLY, Style.MODERN, null, 41, 41, 1, 0);

    public final Item icon;
    public final Plan plan;

    Template(Item icon, BuildKind kind, Style style, DyeColor accent, int width, int depth, int floors, int seed, Option... options) {
        this.icon = icon;
        int bits = 0;
        for (Option option : options) {
            bits |= option.bit();
        }
        plan = new Plan(kind, style, accent == null ? Plan.NO_ACCENT : accent.getId(), width, depth, floors, RoofKind.AUTO, seed, bits, Sketch.EMPTY);
    }

    public String key() {
        return "luftschloss.template." + name().toLowerCase(Locale.ROOT);
    }
}
