package io.github.stanis360.weltenbaum.block;

import io.github.stanis360.weltenbaum.ModContent;
import io.github.stanis360.weltenbaum.TreeConfig;
import io.github.stanis360.weltenbaum.data.FruitLoot;
import io.github.stanis360.weltenbaum.item.FruitItem;
import io.github.stanis360.weltenbaum.item.UpgradeItem;
import io.github.stanis360.weltenbaum.item.UpgradeType;
import io.github.stanis360.weltenbaum.logic.TreeMath;
import io.github.stanis360.weltenbaum.menu.BasketMenu;
import io.github.stanis360.weltenbaum.net.FruitFlightPayload;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.EmptyFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Erntekorb: seine Glühwürmchen holen reife Früchte. Dünger und Wasser reicht er an den Baum weiter. */
public final class BasketBlockEntity extends BlockEntity implements MenuProvider {
    public static final int OUTPUT_SLOTS = 27;
    public static final int SLOTS = OUTPUT_SLOTS + 2;

    private static final int SEARCH_INTERVAL = 60;
    private static final int PICKS_PER_TICK = 8;
    private static final int PUSH_INTERVAL = 4;

    @Nullable
    private HeartBlockEntity tree;
    @Nullable
    private BlockCapabilityCache<IItemHandler, Direction> below;
    private double credit;
    private int next;
    /** Was nicht mehr hineinpasste. Solange hier etwas liegt, wird nicht weiter geerntet. */
    private final Deque<ItemStack> overflow = new ArrayDeque<>();

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot >= OUTPUT_SLOTS && stack.getItem() instanceof UpgradeItem upgrade
                    && upgrade.type.ordinal() == UpgradeType.HEART_COUNT + slot - OUTPUT_SLOTS;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot < OUTPUT_SLOTS ? 64 : UpgradeType.values()[UpgradeType.HEART_COUNT + slot - OUTPUT_SLOTS].max;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final IItemHandler automation = new IItemHandler() {
        @Override
        public int getSlots() {
            return OUTPUT_SLOTS + 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot < OUTPUT_SLOTS ? items.getStackInSlot(slot) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            HeartBlockEntity heart = tree;
            if (slot != OUTPUT_SLOTS || heart == null || heart.isRemoved() || HeartBlockEntity.nutrientValue(stack) == 0) {
                return stack;
            }
            ItemStack rest = stack;
            for (int i = 0; i < HeartBlockEntity.FEED_SLOTS && !rest.isEmpty(); i++) {
                rest = heart.items().insertItem(i, rest, simulate);
            }
            return rest;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot < OUTPUT_SLOTS ? items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == OUTPUT_SLOTS && HeartBlockEntity.nutrientValue(stack) > 0;
        }
    };

    private final IFluidHandler waterInput = new IFluidHandler() {
        private IFluidHandler target() {
            return tree == null || tree.isRemoved() ? EmptyFluidHandler.INSTANCE : tree.waterInput();
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return target().getFluidInTank(tank);
        }

        @Override
        public int getTankCapacity(int tank) {
            return target().getTankCapacity(tank);
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return target().isFluidValid(tank, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return target().fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    };

    public BasketBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.BASKET_ENTITY.get(), pos, state);
    }

    public void serverTick() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (tree == null || tree.isRemoved() || (server.getGameTime() + worldPosition.asLong()) % SEARCH_INTERVAL == 0) {
            tree = server.getGameTime() % 10 == 0 || tree != null
                    ? TreeIndex.nearest(server, worldPosition, TreeConfig.BASKET_RANGE.get()) : null;
        }
        if (server.getGameTime() % PUSH_INTERVAL == 0) {
            pushDown(server);
        }
        while (!overflow.isEmpty()) {
            ItemStack rest = store(overflow.peek());
            if (!rest.isEmpty()) {
                overflow.pop();
                overflow.push(rest);
                return;
            }
            overflow.pop();
        }
        if (tree == null) {
            return;
        }
        double perTick = 1 / TreeMath.ticksPerPick(upgrade(UpgradeType.FIREFLIES));
        credit = Math.min(credit + perTick, Math.max(1, perTick * 2));
        for (int i = 0; i < PICKS_PER_TICK && credit >= 1 && overflow.isEmpty(); i++) {
            HeartBlockEntity.Pick pick = tree.pickRipe(next);
            if (pick == null) {
                return;
            }
            next++;
            credit--;
            for (ItemStack stack : pick.stacks()) {
                boolean open = upgrade(UpgradeType.PRESS) > 0 && stack.getItem() instanceof FruitItem;
                List<ItemStack> loot = open ? FruitLoot.INSTANCE.open(((FruitItem) stack.getItem()).sort, stack.getCount(), server.random) : List.of(stack);
                for (ItemStack drop : loot) {
                    ItemStack rest = store(drop);
                    if (!rest.isEmpty()) {
                        overflow.add(rest);
                    }
                }
            }
            if (i == 0) {
                PacketDistributor.sendToPlayersTrackingChunk(server, new ChunkPos(worldPosition),
                        new FruitFlightPayload(pick.pos(), worldPosition, pick.sort().ordinal()));
            }
            setChanged();
        }
    }

    /** Steht der Korb auf einer Kiste, einem Trichter oder einer ME-Schnittstelle, räumt er alles dort hinein. */
    private void pushDown(ServerLevel server) {
        if (below == null) {
            below = BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, server, worldPosition.below(), Direction.UP);
        }
        IItemHandler target = below.getCapability();
        for (int slot = 0; target != null && slot < OUTPUT_SLOTS; slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                ItemStack rest = ItemHandlerHelper.insertItemStacked(target, stack.copy(), false);
                if (rest.getCount() != stack.getCount()) {
                    items.setStackInSlot(slot, rest);
                }
            }
        }
    }

    /** Legt direkt in die Ausgabeplätze, die für Spieler und Rohre zum Einlegen gesperrt sind. */
    private ItemStack store(ItemStack stack) {
        ItemStack rest = stack.copy();
        for (int pass = 0; pass < 2 && !rest.isEmpty(); pass++) {
            for (int slot = 0; slot < OUTPUT_SLOTS && !rest.isEmpty(); slot++) {
                ItemStack there = items.getStackInSlot(slot);
                if (pass == 0 ? !there.isEmpty() && ItemStack.isSameItemSameComponents(there, rest) : there.isEmpty()) {
                    int moved = Math.min(rest.getCount(), rest.getMaxStackSize() - there.getCount());
                    if (moved > 0) {
                        items.setStackInSlot(slot, rest.copyWithCount(there.getCount() + moved));
                        rest.shrink(moved);
                    }
                }
            }
        }
        return rest;
    }

    public int upgrade(UpgradeType type) {
        return Math.min(type.max, items.getStackInSlot(OUTPUT_SLOTS + type.ordinal() - UpgradeType.HEART_COUNT).getCount());
    }

    public boolean hasTree() {
        return tree != null && !tree.isRemoved();
    }

    public boolean isFull() {
        return !overflow.isEmpty();
    }

    public ItemStackHandler items() {
        return items;
    }

    public IItemHandler automationItems() {
        return automation;
    }

    public IFluidHandler waterInput() {
        return waterInput;
    }

    void dropContents() {
        if (level != null) {
            for (int i = 0; i < SLOTS; i++) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), items.getStackInSlot(i));
            }
            overflow.forEach(stack -> Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack));
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new BasketMenu(id, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("items", items.serializeNBT(registries));
        ListTag rest = new ListTag();
        overflow.forEach(stack -> rest.add(stack.save(registries)));
        tag.put("overflow", rest);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("items"));
        overflow.clear();
        for (Tag entry : tag.getList("overflow", Tag.TAG_COMPOUND)) {
            ItemStack.parse(registries, entry).ifPresent(overflow::add);
        }
    }
}
