package io.github.stanis360.stahlhimmel.data;

import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.ModContent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.stream.Stream;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;

/** Die Rezepte jeder Maschine, einmal zusammengesucht und gemerkt, bis neue geladen werden. */
public final class Recipes {
    /** Rezepte einer Maschine und alles, was in ihre Fächer darf. */
    private record Known(List<RecipeHolder<ProcessRecipe>> list, Set<Item> items, Set<Item> tools) {}

    private static final Map<RecipeManager, Map<Kind, Known>> CACHE = new WeakHashMap<>();

    private Recipes() {}

    public static synchronized void clear() {
        CACHE.clear();
    }

    private static synchronized Known known(Level level, Kind kind) {
        return CACHE.computeIfAbsent(level.getRecipeManager(), m -> new EnumMap<>(Kind.class)).computeIfAbsent(kind, k -> collect(level, k));
    }

    public static List<RecipeHolder<ProcessRecipe>> of(Level level, Kind kind) {
        return known(level, kind).list;
    }

    public static boolean uses(Level level, Kind kind, ItemStack stack) {
        return known(level, kind).items.contains(stack.getItem());
    }

    public static boolean isTool(Level level, Kind kind, ItemStack stack) {
        return known(level, kind).tools.contains(stack.getItem());
    }

    public static boolean uses(Level level, Kind kind, FluidStack fluid) {
        return of(level, kind).stream().anyMatch(r -> r.value().fluids().stream().anyMatch(f -> f.ingredient().test(fluid)));
    }

    private static Known collect(Level level, Kind kind) {
        List<RecipeHolder<ProcessRecipe>> list = new ArrayList<>();
        for (RecipeHolder<ProcessRecipe> recipe : level.getRecipeManager().getAllRecipesFor(ModContent.PROCESS.get())) {
            if (kind.handles(recipe.value().machine())) {
                list.add(recipe);
            }
        }
        if (kind.handles(Kind.FURNACE)) {
            for (var recipe : level.getRecipeManager().getAllRecipesFor(RecipeType.SMELTING)) {
                ItemStack result = recipe.value().getResultItem(level.registryAccess());
                Ingredient in = recipe.value().getIngredients().getFirst();
                if (result.isEmpty() || in.isEmpty() || raw(in)) {
                    continue;
                }
                list.add(new RecipeHolder<>(recipe.id(), new ProcessRecipe(Kind.FURNACE, Ingredient.EMPTY, List.of(new SizedIngredient(in, 1)), List.of(), List.of(result), List.of(),
                        Math.max(20, recipe.value().getCookingTime() * 4 / 5), 1)));
            }
        }
        // Feste Reihenfolge, damit Auswahlknöpfe auf Server und Client gleich liegen.
        list.sort(Comparator.<RecipeHolder<ProcessRecipe>>comparingInt(r -> r.value().tier()).thenComparing(r -> r.id().toString()));
        Set<Item> items = new HashSet<>();
        Set<Item> tools = new HashSet<>();
        for (var recipe : list) {
            recipe.value().items().forEach(i -> Stream.of(i.ingredient().getItems()).forEach(s -> items.add(s.getItem())));
            Stream.of(recipe.value().tool().getItems()).forEach(s -> tools.add(s.getItem()));
        }
        return new Known(List.copyOf(list), items, tools);
    }

    /** Roherz direkt schmelzen geht in diesem Pack nicht, es muss wenigstens durch den Brecher. */
    private static boolean raw(Ingredient in) {
        ItemStack[] stacks = in.getItems();
        return stacks.length > 0 && Stream.of(stacks).allMatch(s -> s.is(Tags.Items.RAW_MATERIALS) || s.is(Tags.Items.ORES));
    }
}
