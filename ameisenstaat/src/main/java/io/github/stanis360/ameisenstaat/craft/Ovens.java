package io.github.stanis360.ameisenstaat.craft;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Merkt sich, was aus welchem Stück im Ofen wird. Kennt alle Rezepte von Ofen, Schmelzofen und Räucherofen. */
public final class Ovens {
    /** Ergebnis für ein Stück und wie viele Ofenzeiten zu 10 Sekunden es braucht. */
    public record Melt(ItemStack result, double effort) {}

    private static final int LIMIT = 4096;
    private static final Map<Item, Optional<Melt>> KNOWN = new HashMap<>();
    @Nullable
    private static RecipeManager source;

    private Ovens() {}

    @Nullable
    public static Melt of(Level level, ItemStack stack) {
        // Nach /reload gibt es einen neuen RecipeManager, dann gilt nichts mehr von vorher.
        if (source != level.getRecipeManager() || KNOWN.size() > LIMIT) {
            KNOWN.clear();
            source = level.getRecipeManager();
        }
        if (!stack.isComponentsPatchEmpty()) {
            return find(level, stack).orElse(null);
        }
        Optional<Melt> known = KNOWN.get(stack.getItem());
        if (known == null) {
            known = find(level, stack);
            KNOWN.put(stack.getItem(), known);
        }
        return known.orElse(null);
    }

    private static Optional<Melt> find(Level level, ItemStack stack) {
        SingleRecipeInput input = new SingleRecipeInput(stack.copyWithCount(1));
        return find(level, input, RecipeType.SMELTING, 200)
                .or(() -> find(level, input, RecipeType.BLASTING, 100))
                .or(() -> find(level, input, RecipeType.SMOKING, 100));
    }

    private static <T extends AbstractCookingRecipe> Optional<Melt> find(Level level, SingleRecipeInput input, RecipeType<T> type, double usual) {
        Optional<RecipeHolder<T>> recipe = level.getRecipeManager().getRecipeFor(type, input, level);
        return recipe.map(holder -> new Melt(holder.value().assemble(input, level.registryAccess()), Math.clamp(holder.value().getCookingTime() / usual, 0.05, 20)))
                .filter(melt -> !melt.result.isEmpty());
    }
}
