package io.github.stanis360.atomwerk.recipe;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.Level;

/** Gemeinsames der drei Rezeptarten. Sie laufen nur in den eigenen Maschinen, nie an der Werkbank. */
public interface AtomRecipe extends Recipe<RecipeInput> {
    ItemStack result();

    @Override
    default boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    default ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return result().copy();
    }

    @Override
    default boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    default ItemStack getResultItem(HolderLookup.Provider registries) {
        return result();
    }

    @Override
    default boolean isSpecial() {
        return true;
    }
}
