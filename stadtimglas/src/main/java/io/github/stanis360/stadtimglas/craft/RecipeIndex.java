package io.github.stanis360.stadtimglas.craft;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

/** Nachschlagewerk: Welche Rezepte ergeben diesen Gegenstand? Wird je Rezeptbuch einmal aufgebaut. */
public final class RecipeIndex {
    public record Source(RecipeHolder<?> holder, List<Ingredient> grid, int width, int height, ItemStack result) {
        public boolean smelting() {
            return holder.value() instanceof AbstractCookingRecipe;
        }
    }

    private static RecipeIndex server;
    private static RecipeIndex client;

    private final RecipeManager manager;
    private final int size;
    private final Map<Item, List<Source>> byResult = new HashMap<>();

    private RecipeIndex(Level level) {
        manager = level.getRecipeManager();
        size = manager.getRecipes().size();
        for (RecipeHolder<CraftingRecipe> holder : manager.getAllRecipesFor(RecipeType.CRAFTING)) {
            CraftingRecipe recipe = holder.value();
            NonNullList<Ingredient> ingredients = recipe.getIngredients();
            if (recipe.isSpecial() || ingredients.isEmpty() || ingredients.size() > 9 || ingredients.stream().allMatch(Ingredient::isEmpty)) {
                continue;
            }
            if (recipe instanceof ShapedRecipe shaped && shaped.getWidth() * shaped.getHeight() == ingredients.size()) {
                add(level, holder, ingredients, shaped.getWidth(), shaped.getHeight());
            } else {
                int width = Math.min(3, ingredients.size());
                int height = (ingredients.size() + width - 1) / width;
                List<Ingredient> grid = new ArrayList<>(ingredients);
                while (grid.size() < width * height) {
                    grid.add(Ingredient.EMPTY);
                }
                add(level, holder, grid, width, height);
            }
        }
        manager.getAllRecipesFor(RecipeType.SMELTING).forEach(holder -> {
            if (!holder.value().getIngredients().isEmpty()) {
                add(level, holder, holder.value().getIngredients().subList(0, 1), 1, 1);
            }
        });
    }

    private void add(Level level, RecipeHolder<?> holder, List<Ingredient> grid, int width, int height) {
        ItemStack result;
        try {
            result = holder.value().getResultItem(level.registryAccess());
        } catch (RuntimeException e) {
            // Einzelne Rezepte fremder Mods kennen ihr Ergebnis erst beim Bauen. Die lassen wir aus.
            return;
        }
        if (result != null && !result.isEmpty()) {
            byResult.computeIfAbsent(result.getItem(), i -> new ArrayList<>())
                    .add(new Source(holder, List.copyOf(grid), width, height, result));
        }
    }

    /** Der Spieler bekommt neue Rezepte in dasselbe Rezeptbuch geschickt, darum zählt auch die Anzahl. */
    public static RecipeIndex get(Level level) {
        RecipeIndex index = level.isClientSide ? client : server;
        if (index == null || index.manager != level.getRecipeManager() || index.size != level.getRecipeManager().getRecipes().size()) {
            index = new RecipeIndex(level);
            if (level.isClientSide) {
                client = index;
            } else {
                server = index;
            }
        }
        return index;
    }

    public List<Source> of(Item result) {
        return byResult.getOrDefault(result, List.of());
    }

    public Iterable<Item> results() {
        return byResult.keySet();
    }
}
