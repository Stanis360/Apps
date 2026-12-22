package io.github.stanis360.sternweber.magic;

import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.logic.StarColor;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jetbrains.annotations.Nullable;

/** Was ein Ring aus einem Gegenstand macht. */
public final class Weaving {
    private static final int ENCHANT_EFFORT = 8;

    /**
     * @param count so viele Gegenstände werden für einmal Verwandeln verbraucht
     * @param effort so viele Arbeitsschritte kostet das
     */
    public record Result(int count, ItemStack stack, int effort) {}

    private Weaving() {}

    @Nullable
    public static Result find(ServerLevel level, ItemStack input, StarColor color, int spellLevel) {
        if (input.isEmpty()) {
            return null;
        }
        var recipe = level.getRecipeManager().getRecipeFor(ModContent.WEAVING.get(), new WeavingRecipe.Input(input, color, spellLevel), level);
        if (recipe.isPresent()) {
            return new Result(recipe.get().value().count(), recipe.get().value().result().copy(), recipe.get().value().effort());
        }
        return switch (color) {
            case RED -> level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(input), level)
                    .map(smelting -> smelting.value().assemble(new SingleRecipeInput(input), level.registryAccess()))
                    .filter(stack -> !stack.isEmpty()).map(stack -> new Result(1, stack, 1)).orElse(null);
            case WHITE -> input.isEnchantable() ? new Result(1, enchant(level, input, spellLevel), ENCHANT_EFFORT) : null;
            default -> null;
        };
    }

    private static ItemStack enchant(ServerLevel level, ItemStack input, int spellLevel) {
        var pool = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .get(spellLevel >= 6 ? EnchantmentTags.ON_RANDOM_LOOT : EnchantmentTags.IN_ENCHANTING_TABLE);
        int cost = Math.min(60, 5 + spellLevel * 5);
        return EnchantmentHelper.enchantItem(level.random, input.copyWithCount(1), cost,
                pool.stream().flatMap(set -> set.stream()));
    }
}
