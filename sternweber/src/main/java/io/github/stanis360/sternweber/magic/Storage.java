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
        return handler != null ? handler : level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
    }

    /** Bevorzugt die angeklickte Seite, etwa die Oberseite eines Ofens für Zutaten. */
    @Nullable
    public static IItemHandler at(ServerLevel level, BlockPos pos, Direction side) {
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        return handler != null ? handler : at(level, pos);
    }

    @Nullable
    public static IItemHandler at(MinecraftServer server, @Nullable GlobalPos pos) {
        ServerLevel level = pos == null ? null : server.getLevel(pos.dimension());
        return level != null && level.isLoaded(pos.pos()) ? at(level, pos.pos()) : null;
    }

    /** @return was nicht mehr hineinpasst */
    public static ItemStack put(@Nullable IItemHandler handler, ItemStack stack) {
        return handler == null ? stack : ItemHandlerHelper.insertItemStacked(handler, stack, false);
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
