package io.github.stanis360.zeitriss.item;

import io.github.stanis360.zeitriss.ModContent;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Bespielte Spulen derselben Epoche zusammen in die Werkbank ergeben eine Spule mit allen Lagen. */
public final class SpoolStacking extends CustomRecipe {
    public SpoolStacking(CraftingBookCategory category) {
        super(category);
    }

    @Nullable
    private static LoopData stacked(CraftingInput input) {
        LoopData sum = null;
        int spools = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            LoopData loop = stack.get(ModContent.LOOP.get());
            if (loop == null || sum != null && !sum.canStack(loop)) {
                return null;
            }
            sum = sum == null ? loop : sum.stack(loop);
            spools++;
        }
        return spools < 2 ? null : sum;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return stacked(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        LoopData loop = stacked(input);
        if (loop == null) {
            return ItemStack.EMPTY;
        }
        ItemStack result = ModContent.SPOOL.toStack();
        result.set(ModContent.LOOP.get(), loop);
        return result;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModContent.SPOOL_STACKING.get();
    }
}
