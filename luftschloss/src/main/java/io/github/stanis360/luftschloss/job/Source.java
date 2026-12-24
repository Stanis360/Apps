package io.github.stanis360.luftschloss.job;

import io.github.stanis360.luftschloss.compat.MeSource;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.wrapper.PlayerMainInvWrapper;
import org.jetbrains.annotations.Nullable;

/** Woher das Material kommt und wohin es beim Rückgängigmachen zurückgeht. */
public interface Source {
    boolean take(Item item);

    /** Liefert, was nicht hineingepasst hat. */
    ItemStack give(ItemStack stack);

    long count(Item item);

    /** Zuerst das verbundene Lager, dann das Inventar. */
    static List<Source> of(ServerPlayer player, @Nullable GlobalPos link) {
        List<Source> sources = new ArrayList<>();
        if (link != null) {
            ServerLevel level = player.server.getLevel(link.dimension());
            Source linked = level != null && level.isLoaded(link.pos()) ? at(level, link) : null;
            if (linked != null) {
                sources.add(linked);
            }
        }
        sources.add(new Items(new PlayerMainInvWrapper(player.getInventory())));
        return sources;
    }

    @Nullable
    static Source at(ServerLevel level, GlobalPos link) {
        if (ModList.get().isLoaded("ae2")) {
            Source network = MeSource.find(level, link.pos());
            if (network != null) {
                return network;
            }
        }
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, link.pos(), null);
        for (Direction side : Direction.values()) {
            items = items != null ? items : level.getCapability(Capabilities.ItemHandler.BLOCK, link.pos(), side);
        }
        return items == null ? null : new Items(items);
    }

    record Items(IItemHandler items) implements Source {
        /** Umbenannte, verzauberte oder gefüllte Gegenstände werden nie verbaut. */
        private static boolean plain(ItemStack stack, Item item) {
            return stack.is(item) && stack.isComponentsPatchEmpty();
        }

        @Override
        public boolean take(Item item) {
            for (int i = 0; i < items.getSlots(); i++) {
                if (plain(items.getStackInSlot(i), item) && !items.extractItem(i, 1, false).isEmpty()) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public ItemStack give(ItemStack stack) {
            return ItemHandlerHelper.insertItemStacked(items, stack, false);
        }

        @Override
        public long count(Item item) {
            long sum = 0;
            for (int i = 0; i < items.getSlots(); i++) {
                ItemStack stack = items.getStackInSlot(i);
                sum += plain(stack, item) ? stack.getCount() : 0;
            }
            return sum;
        }
    }
}
