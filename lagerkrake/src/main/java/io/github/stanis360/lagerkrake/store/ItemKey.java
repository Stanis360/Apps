package io.github.stanis360.lagerkrake.store;

import net.minecraft.world.item.ItemStack;

/** Eine Sorte Gegenstand samt Eigenschaften, ohne Anzahl. */
public final class ItemKey {
    public final ItemStack stack;
    private final int hash;

    private ItemKey(ItemStack stack, boolean copy) {
        this.stack = copy ? stack.copyWithCount(1) : stack;
        this.hash = ItemStack.hashItemAndComponents(stack);
    }

    public static ItemKey of(ItemStack stack) {
        return new ItemKey(stack, true);
    }

    /** Nur zum Nachschlagen, der Stapel wird nicht kopiert. */
    static ItemKey peek(ItemStack stack) {
        return new ItemKey(stack, false);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ItemKey key && key.hash == hash && ItemStack.isSameItemSameComponents(stack, key.stack);
    }

    @Override
    public int hashCode() {
        return hash;
    }
}
