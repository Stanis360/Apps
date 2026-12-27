package io.github.stanis360.leviathan.data;

import io.github.stanis360.leviathan.Leviathan;
import io.github.stanis360.leviathan.logic.Taste;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/** Köder und Futter. Was dazugehört, steht in den Gegenstands-Tags {@code leviathan:bait/plant}, {@code meat} und {@code stone}. */
public final class Bait {
    private static final TagKey<Item> PLANT = tag(Taste.PLANT);
    private static final TagKey<Item> MEAT = tag(Taste.MEAT);
    private static final TagKey<Item> STONE = tag(Taste.STONE);

    private Bait() {}

    public static TagKey<Item> tag(Taste taste) {
        return TagKey.create(Registries.ITEM, Leviathan.id("bait/" + taste.id()));
    }

    @Nullable
    public static Taste taste(ItemStack stack) {
        return stack.isEmpty() ? null : stack.is(MEAT) ? Taste.MEAT : stack.is(PLANT) ? Taste.PLANT : stack.is(STONE) ? Taste.STONE : null;
    }

    /** Nährwert eines Stücks. */
    public static int value(ItemStack stack) {
        FoodProperties food = stack.get(DataComponents.FOOD);
        if (food != null) {
            return Math.max(1, food.nutrition());
        }
        return stack.is(Items.HAY_BLOCK) ? 18 : taste(stack) == Taste.MEAT ? 2 : 1;
    }
}
