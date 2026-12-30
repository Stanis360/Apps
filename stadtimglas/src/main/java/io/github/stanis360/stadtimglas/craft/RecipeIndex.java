package io.github.stanis360.stadtimglas.craft;

import com.mojang.logging.LogUtils;
import io.github.stanis360.stadtimglas.ModContent;
import io.github.stanis360.stadtimglas.logic.CityMath;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/** Nachschlagewerk: Welche Rezepte ergeben diesen Gegenstand? Wird je Rezeptbuch einmal aufgebaut. */
public final class RecipeIndex {
    public record Source(RecipeHolder<?> holder, List<Ingredient> grid, int width, int height, ItemStack result) {
        public boolean smelting() {
            return holder.value() instanceof AbstractCookingRecipe;
        }

        public boolean crafting() {
            return holder.value() instanceof CraftingRecipe;
        }

        /** Nur die Stadt kann das, siehe {@link CityRecipe}. */
        public boolean cityOnly() {
            return holder.value() instanceof CityRecipe;
        }

        public int tier() {
            return holder.value() instanceof CityRecipe recipe ? recipe.tier() : 1;
        }

        public int work() {
            return holder.value() instanceof CityRecipe recipe ? recipe.work() : smelting() ? CityMath.SMELT_WORK : CityMath.CRAFT_WORK;
        }
    }

    private static RecipeIndex server;
    private static RecipeIndex client;

    private final RecipeManager manager;
    private final int size;
    private final Map<Item, List<Source>> byResult = new HashMap<>();

    private RecipeIndex(Level level) {
        long start = System.nanoTime();
        manager = level.getRecipeManager();
        size = manager.getRecipes().size();
        for (RecipeHolder<CraftingRecipe> holder : manager.getAllRecipesFor(RecipeType.CRAFTING)) {
            CraftingRecipe recipe = holder.value();
            List<Ingredient> ingredients = ingredients(recipe);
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
            List<Ingredient> ingredients = ingredients(holder.value());
            if (!ingredients.isEmpty()) {
                add(level, holder, ingredients.subList(0, 1), 1, 1);
            }
        });
        for (RecipeHolder<CityRecipe> holder : manager.getAllRecipesFor(ModContent.CITY_RECIPE.get())) {
            List<Ingredient> grid = new ArrayList<>();
            for (SizedIngredient sized : holder.value().ingredients()) {
                grid.addAll(Collections.nCopies(sized.count(), sized.ingredient()));
            }
            add(level, holder, grid, grid.size(), 1);
        }
        // Blöcke wieder zu Barren zu zerlegen ist der letzte Ausweg, nicht der erste.
        Set<Source> unpacking = Collections.newSetFromMap(new IdentityHashMap<>());
        byResult.values().forEach(sources -> sources.stream().filter(this::unpacks).forEach(unpacking::add));
        // Das Rezept der Mod, aus der ein Gegenstand kommt, ist fast immer das naheliegende.
        byResult.forEach((item, sources) -> sources.sort(Comparator
                .comparing((Source source) -> !isAtHome(source, item))
                .thenComparing(source -> unpacking.contains(source))
                .thenComparing(source -> source.holder().id())));
        LogUtils.getLogger().info("Rezeptbuch der Stadt: {} Gegenstände in {} ms", byResult.size(), (System.nanoTime() - start) / 1_000_000);
    }

    /** Ob das Rezept nur etwas auspackt, das aus genau diesem Gegenstand gepackt wurde. */
    private boolean unpacks(Source source) {
        List<Ingredient> used = source.grid().stream().filter(ingredient -> !ingredient.isEmpty()).toList();
        if (!source.crafting() || used.size() != 1 || source.result().getCount() < 4) {
            return false;
        }
        for (ItemStack packed : used.getFirst().getItems()) {
            for (Source back : of(packed.getItem())) {
                if (back.crafting() && back.grid().stream().allMatch(ingredient -> ingredient.isEmpty() || ingredient.test(source.result()))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isAtHome(Source source, Item item) {
        return source.holder().id().getNamespace().equals(BuiltInRegistries.ITEM.getKey(item).getNamespace());
    }

    private static List<Ingredient> ingredients(Recipe<?> recipe) {
        try {
            return recipe.getIngredients();
        } catch (RuntimeException e) {
            // Ein fehlerhaftes Rezept einer fremden Mod überspringen wir lieber, als dass die Stadt stehen bleibt.
            return List.of();
        }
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

    /** Alles, was nur eine Stadt herstellen kann, nach Stufe geordnet. */
    public List<Source> cityOnly() {
        return byResult.values().stream().flatMap(List::stream).filter(Source::cityOnly)
                .sorted(Comparator.comparingInt(Source::tier).thenComparing(source -> source.holder().id())).toList();
    }

    public Iterable<Item> results() {
        return byResult.keySet();
    }
}
