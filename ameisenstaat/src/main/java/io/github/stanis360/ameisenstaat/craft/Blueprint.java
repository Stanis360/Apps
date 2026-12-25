package io.github.stanis360.ameisenstaat.craft;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Ein ausgelegtes Werkbankrezept. Für jedes Feld darf auch eine andere passende Zutat kommen, etwa anderes Holz. */
public record Blueprint(ItemStack[] pattern, RecipeHolder<CraftingRecipe> recipe, List<Ingredient> fields) {
    @Nullable
    public static Blueprint of(Level level, ItemStack[] pattern) {
        CraftingInput input = input(pattern);
        if (input.isEmpty()) {
            return null;
        }
        Optional<RecipeHolder<CraftingRecipe>> found = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        if (found.isEmpty()) {
            return null;
        }
        List<Ingredient> open = new ArrayList<>(found.get().value().getIngredients());
        open.removeIf(Ingredient::isEmpty);
        List<Ingredient> fields = new ArrayList<>();
        for (ItemStack stack : pattern) {
            Ingredient match = Ingredient.EMPTY;
            if (!stack.isEmpty()) {
                // Besondere Rezepte nennen keine Zutaten, da muss es genau das ausgelegte Stück sein.
                match = open.stream().filter(ingredient -> ingredient.test(stack)).findFirst().orElse(Ingredient.of(stack.getItem()));
                open.remove(match);
            }
            fields.add(match);
        }
        return new Blueprint(pattern.clone(), found.get(), fields);
    }

    private static CraftingInput input(ItemStack[] grid) {
        List<ItemStack> stacks = new ArrayList<>();
        for (ItemStack stack : grid) {
            stacks.add(stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
        }
        return CraftingInput.of(3, 3, stacks);
    }

    /** Was aus diesen Zutaten wird, leer wenn das Rezept damit nicht geht. */
    public ItemStack assemble(Level level, ItemStack[] grid) {
        CraftingInput input = input(grid);
        return recipe.value().matches(input, level) ? recipe.value().assemble(input, level.registryAccess()) : ItemStack.EMPTY;
    }

    /** Leere Eimer und Ähnliches. */
    public NonNullList<ItemStack> remains(ItemStack[] grid) {
        return recipe.value().getRemainingItems(input(grid));
    }
}
