package io.github.stanis360.wurmloch.data;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** Ofenrezepte als Nachschlagetabelle. Rohre fragen sehr oft, ob etwas hineinpasst, da wäre jede Suche durch alle Rezepte zu teuer. */
public final class Smelting {
    private static final Map<RecipeManager, Map<Item, ItemStack>> TABLES = new WeakHashMap<>();

    private Smelting() {}

    public static synchronized ItemStack result(Level level, ItemStack stack) {
        return TABLES.computeIfAbsent(level.getRecipeManager(), manager -> {
            Map<Item, ItemStack> table = new HashMap<>();
            for (var holder : manager.getAllRecipesFor(RecipeType.SMELTING)) {
                ItemStack result = holder.value().getResultItem(level.registryAccess());
                for (ItemStack input : holder.value().getIngredients().getFirst().getItems()) {
                    if (!result.isEmpty()) {
                        table.putIfAbsent(input.getItem(), result);
                    }
                }
            }
            return table;
        }).getOrDefault(stack.getItem(), ItemStack.EMPTY);
    }

    /** Nach /reload und beim Verbinden gelten neue Rezepte. */
    public static synchronized void clear() {
        TABLES.clear();
    }
}
