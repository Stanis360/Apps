package io.github.stanis360.wetterwerkstatt.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Schickt seine Daten an alle Spieler in der Nähe, sobald sich etwas Sichtbares ändert. */
abstract class SyncedBlockEntity extends BlockEntity {
    protected long lastTick = -1;
    private boolean unsent;

    protected SyncedBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Zeitbeschleuniger zählen nicht, sonst gäbe es beliebig viel Wetter. */
    protected final boolean firstThisTick() {
        if (level == null || level.isClientSide || level.getGameTime() == lastTick) {
            return false;
        }
        lastTick = level.getGameTime();
        return true;
    }

    protected final void changed() {
        setChanged();
        unsent = true;
    }

    protected final void syncIfNeeded() {
        if (unsent && level != null) {
            unsent = false;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    final void drop(IItemHandler... stores) {
        for (IItemHandler items : stores) {
            for (int slot = 0; slot < items.getSlots(); slot++) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), items.getStackInSlot(slot));
            }
        }
    }

    /** Was beim Abbauen herausfällt. */
    abstract void dropContents();

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Plätze, die bei jeder Änderung speichern und abgleichen. */
    class Store extends ItemStackHandler {
        Store(int size) {
            super(size);
        }

        @Override
        protected void onContentsChanged(int slot) {
            changed();
        }

        /** Nach einem Update kann die Zahl der Plätze anders sein. Dann bleibt die neue Größe. */
        void load(HolderLookup.Provider registries, CompoundTag tag) {
            int size = getSlots();
            tag.putInt("Size", size);
            deserializeNBT(registries, tag);
        }
    }
}
