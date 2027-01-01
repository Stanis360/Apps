package io.github.stanis360.atomwerk.recipe;

import io.github.stanis360.atomwerk.Content;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Nachschlagen in den Rezepten. Die Listen sind auf Server und Client gleich sortiert, deshalb reicht im Menü eine Nummer. */
public final class Book {
    private Book() {}

    @Nullable
    public static RecipeHolder<SplitRecipe> split(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        for (RecipeHolder<SplitRecipe> recipe : level.getRecipeManager().getAllRecipesFor(Content.SPLIT.get())) {
            if (recipe.value().input().test(stack)) {
                return recipe;
            }
        }
        return null;
    }

    public static List<CatchRecipe> catching(Level level) {
        return level.getRecipeManager().getAllRecipesFor(Content.CATCH.get()).stream().map(RecipeHolder::value).filter(r -> r.amount() > 0)
                .sorted(Comparator.comparing(CatchRecipe::element)).toList();
    }

    public static List<CatchRecipe> hand(Level level) {
        return level.getRecipeManager().getAllRecipesFor(Content.CATCH.get()).stream().map(RecipeHolder::value).filter(r -> r.hand() > 0)
                .sorted(Comparator.comparing(CatchRecipe::element)).toList();
    }

    public static List<RecipeHolder<FuseRecipe>> fusing(Level level, boolean core) {
        return level.getRecipeManager().getAllRecipesFor(Content.FUSE.get()).stream().filter(r -> r.value().core() == core).sorted(Comparator.<RecipeHolder<FuseRecipe>>comparingInt(r -> r.value().order()).thenComparing(r -> r.id().toString())).toList();
    }
}
