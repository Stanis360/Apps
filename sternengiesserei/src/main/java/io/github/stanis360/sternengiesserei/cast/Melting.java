package io.github.stanis360.sternengiesserei.cast;

import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.FoundryConfig;
import io.github.stanis360.sternengiesserei.logic.FoundryMath;
import io.github.stanis360.sternengiesserei.logic.Metal;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

/** Was beim Schmelzen aus einem Gegenstand wird. */
public final class Melting {
    /** {@code amount} gilt ohne Mehrausbeute. Bei Erzen und Rohmetall legt der Tiegel je nach Stufe etwas drauf. */
    public record Melt(Fluid fluid, int amount, int level, boolean ore) {
        /** Wie viele Barren-Portionen Arbeit das ist. */
        public double work() {
            return Math.max(0.1, amount / (double) FoundryMath.INGOT);
        }

        public int output(int level, boolean starlight) {
            if (!ore) {
                return amount;
            }
            double factor = FoundryConfig.SPEC.isLoaded() ? FoundryConfig.YIELD.get() : 1;
            double extra = (FoundryMath.yield(level, starlight) - FoundryMath.INGOT) * factor;
            return (int) (amount * (FoundryMath.INGOT + extra) / FoundryMath.INGOT);
        }
    }

    @Nullable
    private static volatile Map<Item, Melt> metals;

    private Melting() {}

    public static void clear() {
        metals = null;
    }

    @Nullable
    public static Melt of(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        for (RecipeHolder<MeltRecipe> holder : level.getRecipeManager().getAllRecipesFor(Content.MELTING.get())) {
            MeltRecipe recipe = holder.value();
            if (recipe.ingredient().test(stack)) {
                return new Melt(recipe.result().getFluid(), recipe.result().getAmount(), recipe.level(), recipe.ore());
            }
        }
        // Benanntes und Verzaubertes wandert nie aus Versehen in den Tiegel.
        return stack.has(DataComponents.CUSTOM_NAME) || stack.isEnchanted() ? null : metals().get(stack.getItem());
    }

    /** Alles, was über die Tags für Metalle schmilzt. */
    public static Map<Item, Melt> metals() {
        Map<Item, Melt> map = metals;
        if (map == null) {
            map = new IdentityHashMap<>();
            for (Metal metal : Metal.values()) {
                if (metal != Metal.STARLIGHT) {
                    collect(map, metal);
                }
            }
            metals = map;
        }
        return map;
    }

    private static void collect(Map<Item, Melt> map, Metal metal) {
        String name = metal.id();
        if (metal == Metal.NETHERITE_SCRAP) {
            put(map, metal, "ores", name, 90, true);
            map.put(Items.NETHERITE_SCRAP, new Melt(Content.molten(metal), 90, metal.level, false));
            return;
        }
        put(map, metal, "ingots", name, 90, false);
        put(map, metal, "nuggets", name, 10, false);
        put(map, metal, "storage_blocks", name, 810, false);
        put(map, metal, "plates", name, 90, false);
        put(map, metal, "gears", name, 360, false);
        put(map, metal, "rods", name, 90, false);
        put(map, metal, "dusts", name, 90, false);
        put(map, metal, "raw_materials", name, 90, true);
        put(map, metal, "storage_blocks", "raw_" + name, 810, true);
        // Ein Erzblock zählt doppelt, weil er von Hand mit Glück auch mehr gibt.
        put(map, metal, "ores", name, 180, true);
    }

    private static void put(Map<Item, Melt> map, Metal metal, String folder, String name, int amount, boolean ore) {
        for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(Casts.tag(folder, name))) {
            map.putIfAbsent(holder.value(), new Melt(Content.molten(metal), amount, metal.level, ore));
        }
    }
}
