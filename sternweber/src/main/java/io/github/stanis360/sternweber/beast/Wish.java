package io.github.stanis360.sternweber.beast;

import net.minecraft.world.item.ItemStack;

/**
 * Was ein Tier besorgen soll.
 *
 * @param count gewünschte Menge, für den Fuchs ohne Bedeutung
 * @param hold  der Schwan hält diese Wirkung auf seinem Besitzer
 */
public record Wish(ItemStack stack, int count, boolean hold) {
    public static final int MAX = 1_000_000;

    boolean matches(ItemStack other) {
        return ItemStack.isSameItemSameComponents(stack, other);
    }
}
