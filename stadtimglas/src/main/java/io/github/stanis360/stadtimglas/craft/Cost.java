package io.github.stanis360.stadtimglas.craft;

import io.github.stanis360.stadtimglas.logic.BuildingType;
import io.github.stanis360.stadtimglas.logic.CityMath;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/** Baumaterial. Bei Tags zählt alles Passende, das Beispiel dient zum Anzeigen und Zurückgeben. */
public record Cost(@Nullable TagKey<Item> tag, Item example, int count) {
    private static Cost of(Item item, int count) {
        return new Cost(null, item, count);
    }

    private static Cost of(String tag, Item example, int count) {
        return new Cost(TagKey.create(Registries.ITEM, ResourceLocation.parse(tag)), example, count);
    }

    public boolean matches(ItemStack stack) {
        return tag == null ? stack.is(example) : stack.is(tag);
    }

    public static List<Cost> building(BuildingType type, int tier) {
        int n = CityMath.buildCostFactor(tier);
        return switch (type) {
            case HOME -> List.of(of("minecraft:planks", Items.OAK_PLANKS, 12 * n), of("c:cobblestones", Items.COBBLESTONE, 8 * n));
            case WORKSHOP -> List.of(of("minecraft:planks", Items.OAK_PLANKS, 8 * n), of("c:ingots/iron", Items.IRON_INGOT, 2 * n), of(Items.CRAFTING_TABLE, n));
            case SMELTER -> List.of(of("c:cobblestones", Items.COBBLESTONE, 16 * n), of("c:ingots/copper", Items.COPPER_INGOT, 2 * n), of(Items.FURNACE, n));
            case FARM -> List.of(of("minecraft:dirt", Items.DIRT, 6 * n), of("minecraft:planks", Items.OAK_PLANKS, 4 * n), of("c:seeds", Items.WHEAT_SEEDS, 2 * n));
            case PARK -> List.of(of("minecraft:dirt", Items.DIRT, 4 * n), of("minecraft:saplings", Items.OAK_SAPLING, 2 * n));
            case MARKET -> List.of(of("minecraft:planks", Items.OAK_PLANKS, 12 * n), of("c:ingots/gold", Items.GOLD_INGOT, 2 * n), of("c:chests/wooden", Items.CHEST, n));
            case POWER -> List.of(of("c:ingots/iron", Items.IRON_INGOT, 6 * n), of("c:ingots/copper", Items.COPPER_INGOT, 6 * n), of("c:dusts/redstone", Items.REDSTONE, 8 * n));
        };
    }

    /** Material für den Ausbau auf diese Stufe. */
    public static List<Cost> upgrade(int tier) {
        return switch (tier) {
            case 2 -> List.of(of("c:glass_blocks", Items.GLASS, 32), of("minecraft:planks", Items.OAK_PLANKS, 64), of("c:ingots/iron", Items.IRON_INGOT, 16));
            case 3 -> List.of(of("c:glass_blocks", Items.GLASS, 128), of("c:storage_blocks/iron", Items.IRON_BLOCK, 8),
                    of("c:storage_blocks/gold", Items.GOLD_BLOCK, 4), of("c:gems/diamond", Items.DIAMOND, 8));
            case 4 -> List.of(of("c:glass_blocks", Items.GLASS, 256), of("c:storage_blocks/iron", Items.IRON_BLOCK, 32),
                    of("c:storage_blocks/diamond", Items.DIAMOND_BLOCK, 8), of("c:storage_blocks/emerald", Items.EMERALD_BLOCK, 4));
            case 5 -> List.of(of("c:glass_blocks", Items.GLASS, 1024), of("c:storage_blocks/diamond", Items.DIAMOND_BLOCK, 32),
                    of("c:ingots/netherite", Items.NETHERITE_INGOT, 8), of("c:nether_stars", Items.NETHER_STAR, 1));
            default -> List.of();
        };
    }

    /** So viel hat der Spieler im Lager der Stadt und in der eigenen Tasche. */
    public int available(Stock stock, @Nullable Inventory inventory) {
        int sum = stock.count(this::matches);
        if (inventory != null) {
            for (ItemStack stack : inventory.items) {
                sum += matches(stack) ? stack.getCount() : 0;
            }
        }
        return sum;
    }

    /** Wie viel davon in einem ME-Lager liegt. */
    public long available(Map<Item, Long> goods) {
        if (goods.isEmpty()) {
            return 0;
        }
        long sum = 0;
        for (Item item : items()) {
            sum += goods.getOrDefault(item, 0L);
        }
        return sum;
    }

    public List<Item> items() {
        if (tag == null) {
            return List.of(example);
        }
        List<Item> items = new ArrayList<>();
        BuiltInRegistries.ITEM.getTagOrEmpty(tag).forEach(holder -> items.add(holder.value()));
        return items;
    }

    public static boolean affordable(List<Cost> costs, Stock stock, @Nullable Inventory inventory) {
        return costs.stream().allMatch(cost -> cost.available(stock, inventory) >= cost.count);
    }

    /** Nimmt alles oder nichts, zuerst aus dem Lager. */
    public static boolean pay(List<Cost> costs, Stock stock, @Nullable Inventory inventory) {
        if (!affordable(costs, stock, inventory)) {
            return false;
        }
        for (Cost cost : costs) {
            int left = cost.count - stock.take(cost::matches, cost.count);
            if (left > 0 && inventory != null) {
                for (ItemStack stack : inventory.items) {
                    if (left > 0 && cost.matches(stack)) {
                        int taken = Math.min(left, stack.getCount());
                        stack.shrink(taken);
                        left -= taken;
                    }
                }
                inventory.setChanged();
            }
        }
        return true;
    }
}
