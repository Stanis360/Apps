package io.github.stanis360.atomwerk.machine;

import io.github.stanis360.atomwerk.Content;
import io.github.stanis360.atomwerk.compat.Ae2Stock;
import io.github.stanis360.atomwerk.hall.Overview;
import io.github.stanis360.atomwerk.hall.Remote;
import io.github.stanis360.atomwerk.ring.RingNode;
import io.github.stanis360.atomwerk.ring.Taker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Gemeinsames von Fänger und Fügekammer: Ausgabe nach unten und Anhalten bei einem Vorrat. */
public abstract class Output extends RingNode implements Panel, Taker, Ticks, Remote {
    public static final int[] LIMITS = {0, 64, 256, 1024, 4096, 16_384, 65_536, 262_144, 1_048_576};
    private static final boolean AE2 = ModList.get().isLoaded("ae2");
    protected final ItemStackHandler slots;
    private int limit;
    private long stored = -1;
    protected Status status = Status.NO_CHOICE;
    private int age;
    private boolean off;

    protected Output(BlockEntityType<?> type, BlockPos pos, BlockState state, int count) {
        super(type, pos, state);
        slots = new ItemStackHandler(count) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return slot == 1 && stack.is(Content.BESCHLEUNIGER.get());
            }

            @Override
            public int getSlotLimit(int slot) {
                return slot == 1 ? Content.MAX_SPEED : 64;
            }

            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
            }
        };
    }

    /** Was gerade hergestellt wird, leer ohne Auswahl. */
    public abstract ItemStack product();

    protected abstract Status work();

    @Override
    public ItemStackHandler slots() {
        return slots;
    }

    @Override
    public Status status() {
        return status;
    }

    @Override
    public boolean off() {
        return off;
    }

    @Override
    public void off(boolean off) {
        this.off = off;
        setChanged();
    }

    @Override
    public ItemStack making() {
        return product();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        Overview.add(this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        Overview.remove(this);
    }

    public int limit() {
        return LIMITS[limit];
    }

    /** Vorrat im Behälter darunter, -1 ohne Behälter. */
    public long stored() {
        return stored;
    }

    public boolean limited() {
        return off || limit > 0 && stored >= limit();
    }

    protected boolean fits() {
        ItemStack product = product();
        ItemStack there = slots.getStackInSlot(0);
        return there.isEmpty() || ItemStack.isSameItemSameComponents(there, product) && there.getCount() + product.getCount() <= there.getMaxStackSize();
    }

    protected void put(ItemStack stack) {
        ItemStack there = slots.getStackInSlot(0);
        slots.setStackInSlot(0, there.isEmpty() ? stack.copy() : there.copyWithCount(there.getCount() + stack.getCount()));
    }

    @Override
    public void tick() {
        if (age++ % 20 == 0) {
            stored = count();
        }
        Status before = status;
        status = off ? Status.OFF : limited() ? Status.LIMIT : work();
        if (age % 4 == 0 && !slots.getStackInSlot(0).isEmpty()) {
            push();
        }
        if (before != status) {
            sync();
        }
    }

    private void push() {
        var below = level.getCapability(Capabilities.ItemHandler.BLOCK, worldPosition.below(), Direction.UP);
        if (below != null) {
            ItemStack stack = slots.getStackInSlot(0);
            ItemStack rest = ItemHandlerHelper.insertItemStacked(below, stack.copy(), false);
            if (rest.getCount() != stack.getCount()) {
                if (stored >= 0) {
                    stored += stack.getCount() - rest.getCount();
                }
                slots.setStackInSlot(0, rest);
            }
        }
    }

    private long count() {
        ItemStack product = product();
        if (product.isEmpty()) {
            return -1;
        }
        BlockPos below = worldPosition.below();
        if (AE2) {
            long n = Ae2Stock.count(level, below, Direction.UP, product.getItem());
            if (n >= 0) {
                return n;
            }
        }
        var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, below, Direction.UP);
        if (handler == null) {
            return -1;
        }
        long sum = 0;
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack stack = handler.getStackInSlot(i);
            if (stack.is(product.getItem())) {
                sum += stack.getCount();
            }
        }
        return sum;
    }

    /** Knöpfe 0 und 1 ändern die Grenze, ab 1000 wählen sie aus. */
    @Override
    public void press(int button) {
        if (button == 0 || button == 1) {
            limit = Math.clamp(limit + (button == 0 ? -1 : 1), 0, LIMITS.length - 1);
        } else if (button >= 1000) {
            choose(button - 1000);
            stored = count();
        }
        setChanged();
        sync();
    }

    protected abstract void choose(int index);

    public void limit(int index) {
        limit = index;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        keep(tag, registries);
    }

    private void keep(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("slots", slots.serializeNBT(registries));
        tag.putByte("limit", (byte) limit);
        tag.putBoolean("off", off);
        own(tag);
    }

    protected abstract void own(CompoundTag tag);

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        slots.deserializeNBT(registries, tag.getCompound("slots"));
        limit = Math.clamp(tag.getByte("limit"), 0, LIMITS.length - 1);
        off = tag.getBoolean("off");
        if (tag.contains("status")) {
            status = Status.ALL[tag.getByte("status")];
            stored = tag.getLong("stored");
        }
    }

    @Override
    protected void view(CompoundTag tag, HolderLookup.Provider registries) {
        keep(tag, registries);
        tag.putByte("status", (byte) status.ordinal());
        tag.putLong("stored", stored);
    }
}
