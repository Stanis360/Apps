package io.github.stanis360.sternweber.magic;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

/** Die Kiste, in die violette Sterne einlagern. Auch ein ME-Interface oder Fass geht, solange es geladen ist. */
public final class Storage {
    private Storage() {}

    @Nullable
    public static IItemHandler at(ServerLevel level, BlockPos pos) {
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
        handler = handler != null ? handler : level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        return handler != null ? handler : Net.Access.block.apply(level, pos);
    }

    /** Bevorzugt die angeklickte Seite, etwa die Oberseite eines Ofens für Zutaten. */
    @Nullable
    public static IItemHandler at(ServerLevel level, BlockPos pos, Direction side) {
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        return handler != null ? handler : at(level, pos);
    }

    /** Das Lager für Zauber. Bei ME-Blöcken ist das ganze Netz gemeint und nicht nur die Fächer eines Laufwerks oder Interfaces. */
    @Nullable
    public static IItemHandler at(MinecraftServer server, @Nullable GlobalPos pos) {
        ServerLevel level = pos == null ? null : server.getLevel(pos.dimension());
        if (level == null || !level.isLoaded(pos.pos())) {
            return null;
        }
        Net.Items net = Net.Access.block.apply(level, pos.pos());
        return net != null ? net : at(level, pos.pos());
    }

    /** @return was nicht mehr hineinpasst */
    public static ItemStack put(@Nullable IItemHandler handler, ItemStack stack) {
        return handler == null ? stack : insert(handler, stack, false);
    }

    /** @return der Rest */
    public static ItemStack insert(IItemHandler handler, ItemStack stack, boolean simulate) {
        return handler instanceof Net.Items net ? stack.copyWithCount(net.put(stack, simulate)) : ItemHandlerHelper.insertItemStacked(handler, stack, simulate);
    }

    /** Nimmt einen passenden Gegenstand heraus, leer wenn es keinen gibt. */
    public static ItemStack takeOne(@Nullable IItemHandler handler, Predicate<ItemStack> wanted) {
        if (handler != null) {
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                if (wanted.test(handler.getStackInSlot(slot))) {
                    ItemStack taken = handler.extractItem(slot, 1, false);
                    if (!taken.isEmpty()) {
                        return taken;
                    }
                }
            }
        }
        return ItemStack.EMPTY;
    }
}
