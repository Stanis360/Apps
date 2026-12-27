package io.github.stanis360.sternweber.ae;

import appeng.api.config.Actionable;
import appeng.api.networking.IGrid;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import io.github.stanis360.sternweber.magic.Net;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/** Eine Momentaufnahme des ME-Lagers als Kiste. Der letzte Platz ist immer leer und nimmt alles an. */
final class AeItems implements Net.Items {
    /** Mehr zählt niemand, und die Summe über alle Sorten bleibt im Bereich einer ganzen Zahl. */
    private static final long MOST = 200_000;

    private final IGrid grid;
    private final List<AEItemKey> keys = new ArrayList<>();
    private final List<Long> counts = new ArrayList<>();

    AeItems(IGrid grid) {
        this.grid = grid;
        for (Object2LongMap.Entry<AEKey> entry : grid.getStorageService().getCachedInventory()) {
            if (entry.getKey() instanceof AEItemKey key && entry.getLongValue() > 0) {
                keys.add(key);
                counts.add(entry.getLongValue());
            }
        }
    }

    @Override
    public int put(ItemStack stack, boolean simulate) {
        return stack.isEmpty() ? 0 : stack.getCount() - (int) grid.getStorageService().getInventory().insert(AEItemKey.of(stack), stack.getCount(),
                simulate ? Actionable.SIMULATE : Actionable.MODULATE, IActionSource.empty());
    }

    @Override
    public int getSlots() {
        return keys.size() + 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return slot >= keys.size() ? ItemStack.EMPTY : keys.get(slot).toStack((int) Math.min(MOST, counts.get(slot)));
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return stack.copyWithCount(put(stack, simulate));
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (slot >= keys.size() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        AEItemKey key = keys.get(slot);
        long taken = grid.getStorageService().getInventory().extract(key, Math.min(amount, key.getMaxStackSize()),
                simulate ? Actionable.SIMULATE : Actionable.MODULATE, IActionSource.empty());
        return taken == 0 ? ItemStack.EMPTY : key.toStack((int) taken);
    }

    @Override
    public int getSlotLimit(int slot) {
        return Integer.MAX_VALUE;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return true;
    }
}
