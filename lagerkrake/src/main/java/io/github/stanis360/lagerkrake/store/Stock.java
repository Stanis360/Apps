package io.github.stanis360.lagerkrake.store;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.item.ItemStack;

/** Wie viel von jeder Sorte da ist. */
public final class Stock {
    public final Map<ItemKey, Long> counts;

    public Stock() {
        this(new HashMap<>());
    }

    private Stock(Map<ItemKey, Long> counts) {
        this.counts = counts;
    }

    public Stock copy() {
        return new Stock(new HashMap<>(counts));
    }

    public long get(ItemStack stack) {
        return counts.getOrDefault(ItemKey.peek(stack), 0L);
    }

    public void add(ItemStack stack, long amount) {
        ItemKey look = ItemKey.peek(stack);
        Long old = counts.get(look);
        if (old == null) {
            counts.put(ItemKey.of(stack), amount);
        } else {
            counts.put(look, old + amount);
        }
    }
}
