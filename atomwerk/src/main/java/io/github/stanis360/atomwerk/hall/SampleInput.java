package io.github.stanis360.atomwerk.hall;

import java.util.function.Predicate;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** Nimmt von jeder fehlenden Probe genau eine und verbraucht sie sofort. */
record SampleInput(Predicate<Cell> misses, Predicate<Cell> accept) implements IItemHandler {
    @Override
    public int getSlots() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (!isItemValid(slot, stack) || !simulate && !accept.test(((SampleItem) stack.getItem()).cell)) {
            return stack;
        }
        return stack.copyWithCount(stack.getCount() - 1);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return ItemStack.EMPTY;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 1;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return stack.getItem() instanceof SampleItem sample && misses.test(sample.cell);
    }
}
