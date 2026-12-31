package io.github.stanis360.stahlhimmel.data;

import io.github.stanis360.stahlhimmel.compat.Ae2Stock;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

/** Was im Inventar und in den Lagern neben einem Block liegt. Eine ME-Schnittstelle zählt mit ihrem ganzen Netz. */
public final class Stock {
    private static final boolean AE2 = ModList.get().isLoaded("ae2");
    private final Map<Item, Long> counts = new HashMap<>();
    private boolean connected;

    private Stock() {}

    public static Stock around(Level level, BlockPos pos, Player player) {
        Stock stock = new Stock();
        player.getInventory().items.forEach(s -> stock.add(s.getItem(), s.getCount()));
        for (Direction side : Direction.values()) {
            BlockPos there = pos.relative(side);
            if (AE2 && Ae2Stock.read(level, there, side.getOpposite(), stock)) {
                stock.connected = true;
                continue;
            }
            IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, there, side.getOpposite());
            if (items != null) {
                stock.connected = true;
                for (int slot = 0; slot < items.getSlots(); slot++) {
                    ItemStack stack = items.getStackInSlot(slot);
                    stock.add(stack.getItem(), stack.getCount());
                }
            }
        }
        return stock;
    }

    public void add(Item item, long count) {
        if (count > 0) {
            counts.merge(item, count, Long::sum);
        }
    }

    public long count(Item item) {
        return counts.getOrDefault(item, 0L);
    }

    public long count(Ingredient ingredient) {
        return Stream.of(ingredient.getItems()).map(ItemStack::getItem).distinct().mapToLong(this::count).sum();
    }

    public boolean connected() {
        return connected;
    }

    /** Nimmt Items aus dem Inventar, dann aus den Lagern daneben. Vorher mit {@link #around} prüfen, ob genug da ist. */
    public static void take(Level level, BlockPos pos, Player player, Item item, int count) {
        for (ItemStack stack : player.getInventory().items) {
            if (count > 0 && stack.is(item)) {
                int used = Math.min(count, stack.getCount());
                stack.shrink(used);
                count -= used;
            }
        }
        for (Direction side : Direction.values()) {
            BlockPos there = pos.relative(side);
            if (count > 0 && AE2) {
                count -= Ae2Stock.take(level, there, side.getOpposite(), item, count);
            }
            IItemHandler items = count <= 0 ? null : level.getCapability(Capabilities.ItemHandler.BLOCK, there, side.getOpposite());
            for (int slot = 0; items != null && slot < items.getSlots() && count > 0; slot++) {
                if (items.getStackInSlot(slot).is(item)) {
                    count -= items.extractItem(slot, count, false).getCount();
                }
            }
        }
    }
}
