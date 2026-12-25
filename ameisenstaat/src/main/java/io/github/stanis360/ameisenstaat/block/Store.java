package io.github.stanis360.ameisenstaat.block;

import java.util.function.Predicate;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Etwas, woraus Ameisen nehmen und wohinein sie legen können: ein Teil des Lagers, eine Kiste oder ein ME-Netz. */
public interface Store {
    /** Zeigt nacheinander alles, was herausgenommen werden kann, bis {@code visitor} falsch sagt. Die Stapel nie verändern. */
    void visit(Predicate<ItemStack> visitor);

    /** Nimmt höchstens so viel von genau dieser Sorte und sagt, wie viel es war. */
    int extract(ItemStack like, int amount, boolean simulate);

    /** Gibt zurück, was nicht hineinpasst. */
    ItemStack insert(ItemStack stack, boolean simulate);

    record Handler(IItemHandler items) implements Store {
        @Override
        public void visit(Predicate<ItemStack> visitor) {
            for (int i = 0; i < items.getSlots(); i++) {
                ItemStack stack = items.getStackInSlot(i);
                if (!stack.isEmpty() && !visitor.test(stack)) {
                    return;
                }
            }
        }

        @Override
        public int extract(ItemStack like, int amount, boolean simulate) {
            int taken = 0;
            for (int i = 0; i < items.getSlots() && taken < amount; i++) {
                if (ItemStack.isSameItemSameComponents(items.getStackInSlot(i), like)) {
                    int before;
                    // Große Fächer geben nur einen Stapel auf einmal heraus.
                    do {
                        before = taken;
                        taken += items.extractItem(i, amount - taken, simulate).getCount();
                    } while (!simulate && taken > before && taken < amount && ItemStack.isSameItemSameComponents(items.getStackInSlot(i), like));
                }
            }
            return taken;
        }

        @Override
        public ItemStack insert(ItemStack stack, boolean simulate) {
            return ItemHandlerHelper.insertItemStacked(items, stack, simulate);
        }
    }
}
