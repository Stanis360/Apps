package io.github.stanis360.atomwerk;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Was Leitungen von außen dürfen: nur das erste Fach, entweder hinein oder heraus. */
record Access(ItemStackHandler slots, boolean input) implements IItemHandler {
    @Override
    public int getSlots() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return slots.getStackInSlot(0);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return input ? slots.insertItem(0, stack, simulate) : stack;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return input ? ItemStack.EMPTY : slots.extractItem(0, amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return input && slots.isItemValid(0, stack);
    }
}
