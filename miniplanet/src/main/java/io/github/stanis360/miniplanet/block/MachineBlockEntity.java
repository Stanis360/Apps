package io.github.stanis360.miniplanet.block;

import io.github.stanis360.miniplanet.ModContent;
import io.github.stanis360.miniplanet.menu.MachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/** Grundgerüst für Maschinen rund um den Planeten: Plätze, großes Beutelager, Suche nach dem Anker, Abgleich mit dem Client. */
public abstract class MachineBlockEntity extends BlockEntity implements MenuProvider, StoreOwner {
    public static final int ANCHOR_RANGE = 16;
    private static final int SYNC_INTERVAL = 10;
    private static final int SEARCH_INTERVAL = 40;

    protected final ItemStackHandler items;
    protected final BulkStore store;
    private final IItemHandler automation;
    @Nullable
    private BlockPos anchorPos;
    private int lastSyncHash;
    private long lastTick = -1;
    private long syncedStore;

    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots, long capacity) {
        super(type, pos, state);
        store = new BulkStore(capacity, this::setChanged);
        items = new ItemStackHandler(slots) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return accepts(slot, stack);
            }

            @Override
            public int getSlotLimit(int slot) {
                return limit(slot);
            }

            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
            }
        };
        automation = new Automation();
    }

    protected abstract boolean accepts(int slot, ItemStack stack);

    protected abstract int limit(int slot);

    /** Läuft einmal pro Tick auf dem Server. */
    protected abstract void work(ServerLevel server, long time);

    /** Ein Zahlenwert über alles, was der Client sieht. Ändert er sich, wird abgeglichen. */
    protected abstract int clientHash();

    protected abstract void writeState(CompoundTag tag);

    protected abstract void readState(CompoundTag tag);

    /** Was außer der Beute beim Abbauen erhalten bleibt. */
    protected void writeKept(CompoundTag tag) {}

    protected void readKept(CompoundTag tag) {}

    /** Wert eines Reglers im Menü, 0 bis 100. */
    public void setSlider(int value) {}

    public final void serverTick() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        long time = server.getGameTime();
        // Strom und Erz entstehen hier fast umsonst. Zeitbeschleuniger dürfen sie deshalb nicht vervielfachen.
        if (time == lastTick) {
            return;
        }
        lastTick = time;
        store.tick(server, worldPosition);
        work(server, time);
        if (time % SYNC_INTERVAL == 0) {
            int hash = java.util.Objects.hash(clientHash(), store.total());
            if (hash != lastSyncHash) {
                lastSyncHash = hash;
                server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    @Nullable
    protected final AnchorBlockEntity anchor(ServerLevel server) {
        if (anchorPos != null && server.isLoaded(anchorPos)
                && server.getBlockEntity(anchorPos) instanceof AnchorBlockEntity anchor) {
            return anchor;
        }
        anchorPos = null;
        if ((server.getGameTime() + (worldPosition.asLong() & 63)) % SEARCH_INTERVAL != 0) {
            return null;
        }
        AnchorBlockEntity nearest = AnchorBlockEntity.findNearest(server, worldPosition, ANCHOR_RANGE);
        anchorPos = nearest == null ? null : nearest.getBlockPos();
        return nearest;
    }

    /** Auf dem Client bekannt, sobald die Maschine einen Anker gefunden hat. */
    @Nullable
    public final BlockPos anchorPos() {
        return anchorPos;
    }

    public final ItemStackHandler items() {
        return items;
    }

    public final IItemHandler automationItems() {
        return automation;
    }

    public final long storedCount() {
        return level != null && level.isClientSide ? syncedStore : store.total();
    }

    public final void dropContents() {
        for (int i = 0; i < items.getSlots(); i++) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), items.getStackInSlot(i));
        }
    }

    @Override
    public final Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public final AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineMenu(id, inventory, this);
    }

    @Override
    protected final void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        writeState(tag);
        tag.put("items", items.serializeNBT(registries));
        tag.put("loot", store.save(registries));
    }

    @Override
    protected final void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        readState(tag);
        CompoundTag stored = tag.getCompound("items").copy();
        stored.putInt("Size", items.getSlots());
        items.deserializeNBT(registries, stored);
        if (tag.contains("loot_total")) {
            syncedStore = tag.getLong("loot_total");
            anchorPos = tag.contains("anchor") ? BlockPos.of(tag.getLong("anchor")) : null;
        } else {
            store.load(tag, "loot", registries);
        }
    }

    @Override
    public final CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        writeState(tag);
        tag.put("items", items.serializeNBT(registries));
        tag.putLong("loot_total", store.total());
        if (anchorPos != null) {
            tag.putLong("anchor", anchorPos.asLong());
        }
        return tag;
    }

    @Override
    public final Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected final void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        CompoundTag kept = new CompoundTag();
        writeKept(kept);
        if (level != null && store.total() > 0) {
            kept.put("loot", store.save(level.registryAccess()));
        }
        if (!kept.isEmpty()) {
            components.set(ModContent.MACHINE_DATA, CustomData.of(kept));
        }
    }

    @Override
    protected final void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        CustomData kept = components.get(ModContent.MACHINE_DATA);
        if (kept != null && level != null) {
            readKept(kept.copyTag());
            store.load(kept.copyTag(), "loot", level.registryAccess());
        }
    }

    /** Rohre dürfen alle Plätze füllen, aber nur aus dem Beutelager entnehmen. */
    private final class Automation implements IItemHandler {
        @Override
        public int getSlots() {
            return items.getSlots() + store.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot < items.getSlots() ? items.getStackInSlot(slot) : store.getStackInSlot(slot - items.getSlots());
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot < items.getSlots() ? items.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot < items.getSlots() ? ItemStack.EMPTY : store.extractItem(slot - items.getSlots(), amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot < items.getSlots() ? items.getSlotLimit(slot) : store.getSlotLimit(slot - items.getSlots());
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot < items.getSlots() && items.isItemValid(slot, stack);
        }
    }
}
