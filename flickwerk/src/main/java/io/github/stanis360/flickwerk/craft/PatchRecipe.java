package io.github.stanis360.flickwerk.craft;

import io.github.stanis360.flickwerk.Content;
import io.github.stanis360.flickwerk.FlickConfig;
import io.github.stanis360.flickwerk.Mending;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Ein beschädigtes Teil und sein Material, egal wo im Feld. Verzauberungen, Name und alles andere bleiben. */
public final class PatchRecipe extends CustomRecipe {
    /** Wo das Teil liegt, wie viel Material nötig ist und wie viel Schaden danach bleibt. */
    public record Plan(int tool, int needed, int damage) {}

    public PatchRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Nullable
    public static Plan plan(CraftingInput input) {
        double share = FlickConfig.PER_MATERIAL.get();
        if (share <= 0) {
            return null;
        }
        int tool = -1;
        int materials = 0;
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.isDamageableItem()) {
                if (tool >= 0 || stack.getCount() != 1 || !Mending.canRepair(stack)) {
                    return null;
                }
                tool = slot;
            } else {
                materials++;
            }
        }
        if (tool < 0 || materials == 0) {
            return null;
        }
        ItemStack broken = input.getItem(tool);
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (slot != tool && !stack.isEmpty() && !PatchMaterial.fits(broken, stack)) {
                return null;
            }
        }
        int perPiece = Math.max(1, (int) Math.ceil(broken.getMaxDamage() * share));
        int needed = Math.min(materials, (broken.getDamageValue() + perPiece - 1) / perPiece);
        return new Plan(tool, needed, Math.max(0, broken.getDamageValue() - needed * perPiece));
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return plan(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        Plan plan = plan(input);
        if (plan == null) {
            return ItemStack.EMPTY;
        }
        ItemStack patched = input.getItem(plan.tool).copy();
        patched.setDamageValue(plan.damage);
        return patched;
    }

    /** Material, das zu viel im Feld liegt, bleibt liegen. */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> rest = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        Plan plan = plan(input);
        if (plan == null) {
            return rest;
        }
        int used = 0;
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (slot == plan.tool || stack.isEmpty()) {
                continue;
            }
            if (used < plan.needed) {
                used++;
                rest.set(slot, stack.getCraftingRemainingItem());
            } else {
                rest.set(slot, stack.copyWithCount(1));
            }
        }
        return rest;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Content.PATCH.get();
    }
}
