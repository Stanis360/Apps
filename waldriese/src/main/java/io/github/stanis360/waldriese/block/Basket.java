package io.github.stanis360.waldriese.block;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Der Korb auf dem Rücken eines Riesen. */
final class Basket {
    private static final class Pile {
        final ItemStack item;
        int count;

        Pile(ItemStack item, int count) {
            this.item = item;
            this.count = count;
        }
    }

    private final List<Pile> piles = new ArrayList<>();
    private int total;

    int total() {
        return total;
    }

    void add(ItemStack stack, int count) {
        if (stack.isEmpty() || count <= 0) {
            return;
        }
        total += count;
        for (Pile pile : piles) {
            if (ItemStack.isSameItemSameComponents(pile.item, stack)) {
                pile.count += count;
                return;
            }
        }
        piles.add(new Pile(stack.copyWithCount(1), count));
    }

    /** Reicht bis zu {@code stacks} Stapel weiter. {@code target} gibt zurück, was nicht gepasst hat. */
    boolean empty(int stacks, UnaryOperator<ItemStack> target) {
        boolean moved = false;
        for (Iterator<Pile> it = piles.iterator(); it.hasNext() && stacks > 0;) {
            Pile pile = it.next();
            while (pile.count > 0 && stacks-- > 0) {
                int offered = Math.min(pile.count, pile.item.getMaxStackSize());
                int taken = offered - target.apply(pile.item.copyWithCount(offered)).getCount();
                pile.count -= taken;
                total -= taken;
                moved |= taken > 0;
                if (taken < offered) {
                    break;
                }
            }
            if (pile.count <= 0) {
                it.remove();
            }
        }
        return moved;
    }

    /** Der Stamm, von dem am meisten im Korb liegt. */
    Block log() {
        Pile best = null;
        for (Pile pile : piles) {
            if (pile.item.is(ItemTags.LOGS) && (best == null || pile.count > best.count)) {
                best = pile;
            }
        }
        return best != null && best.item.getItem() instanceof BlockItem item ? item.getBlock() : null;
    }

    ListTag save(HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Pile pile : piles) {
            CompoundTag tag = new CompoundTag();
            tag.put("Item", pile.item.save(registries));
            tag.putInt("Count", pile.count);
            list.add(tag);
        }
        return list;
    }

    void load(ListTag list, HolderLookup.Provider registries) {
        piles.clear();
        total = 0;
        for (Tag entry : list) {
            CompoundTag tag = (CompoundTag) entry;
            ItemStack.parse(registries, tag.getCompound("Item")).ifPresent(item -> add(item, tag.getInt("Count")));
        }
    }
}
