package io.github.stanis360.bunkerwerk.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Bleibt beim Herstellen auf der Werkbank liegen. */
public final class BauplanItem extends Item {
    public BauplanItem(Properties p) {
        super(p);
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack s) {
        return true;
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack s) {
        return s.copyWithCount(1);
    }
}
