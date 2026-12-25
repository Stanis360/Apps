package io.github.stanis360.ameisenstaat.block;

import io.github.stanis360.ameisenstaat.logic.Chamber;
import java.util.List;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.Tags;

/** Was Graben und Ausbauen an Material kostet. Gelee kommt aus {@code AntMath}. */
public final class Prices {
    public record Price(Ingredient what, int count) {
        /** Ein Stück zum Anzeigen. */
        public ItemStack icon() {
            ItemStack[] items = what.getItems();
            return items.length == 0 ? new ItemStack(Items.BARRIER) : items[0];
        }
    }

    private Prices() {}

    private static Price price(TagKey<Item> tag, int count) {
        return new Price(Ingredient.of(tag), count);
    }

    private static Price price(Item item, int count) {
        return new Price(Ingredient.of(item), count);
    }

    public static List<Price> dig(Chamber chamber) {
        return switch (chamber) {
            case BROOD -> List.of(price(Items.SUGAR, 2));
            case FUNGUS -> List.of(price(ItemTags.LEAVES, 4));
            case SMELT -> List.of(price(Tags.Items.COBBLESTONES, 16));
            case SORT -> List.of(price(Tags.Items.CHESTS_WOODEN, 1));
            case CRAFT -> List.of(price(Items.CRAFTING_TABLE, 1));
            case HARVEST -> List.of(price(Tags.Items.SEEDS, 4));
            case GATHER -> List.of(price(Tags.Items.STRINGS, 2));
            case QUEEN, TUNNEL -> List.of();
        };
    }

    public static List<Price> chamber(int targetLevel) {
        return switch (targetLevel) {
            case 2 -> List.of(price(Tags.Items.INGOTS_IRON, 4));
            case 3 -> List.of(price(Tags.Items.INGOTS_GOLD, 8), price(Tags.Items.DUSTS_REDSTONE, 8));
            case 4 -> List.of(price(Tags.Items.GEMS_DIAMOND, 8), price(Tags.Items.GEMS_EMERALD, 2));
            default -> List.of(price(Tags.Items.INGOTS_NETHERITE, 2), price(Tags.Items.STORAGE_BLOCKS_DIAMOND, 2));
        };
    }

    public static List<Price> nest(int targetLevel) {
        return switch (targetLevel) {
            case 2 -> List.of(price(Tags.Items.INGOTS_COPPER, 16), price(Tags.Items.INGOTS_IRON, 8));
            case 3 -> List.of(price(Tags.Items.INGOTS_GOLD, 16), price(Tags.Items.STORAGE_BLOCKS_REDSTONE, 4));
            case 4 -> List.of(price(Tags.Items.GEMS_DIAMOND, 24), price(Tags.Items.STORAGE_BLOCKS_EMERALD, 1));
            default -> List.of(price(Tags.Items.STORAGE_BLOCKS_NETHERITE, 1), price(Tags.Items.NETHER_STARS, 1));
        };
    }
}
