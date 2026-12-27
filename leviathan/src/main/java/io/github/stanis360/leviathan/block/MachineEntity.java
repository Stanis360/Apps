package io.github.stanis360.leviathan.block;

import io.github.stanis360.leviathan.Leviathan;
import io.github.stanis360.leviathan.entity.LeviathanEntity;
import io.github.stanis360.leviathan.item.UpgradeItem;
import io.github.stanis360.leviathan.item.UpgradeType;
import io.github.stanis360.leviathan.menu.MachineMenu;
import io.github.stanis360.leviathan.net.StorePayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Gemeinsames aller Maschinen: Plätze, Lager, Strom, Auswurf in Nachbarn und Abgleich mit dem Spieler. */
public abstract class MachineEntity extends BlockEntity implements MenuProvider {
    private static final int PUSH_STACKS = 64;
    private static final int SYNC_INTERVAL = 10;

    protected long energy;
    protected boolean autoOutput = true;
    private boolean pushedSomething;
    private int lastHash;
    private int lastSignal;
    protected final Store store = new Store(this::setChanged);
    protected final ItemStackHandler items;
    @SuppressWarnings("unchecked")
    private final BlockCapabilityCache<IItemHandler, Direction>[] neighbours = new BlockCapabilityCache[Direction.values().length];

    protected MachineEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots) {
        super(type, pos, state);
        items = new ItemStackHandler(slots) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return fits(slot, stack);
            }

            @Override
            public int getSlotLimit(int slot) {
                return slotLimit(slot);
            }

            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
                slotChanged(slot);
            }
        };
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null) {
            MachineIndex.add(level, this);
        }
    }

    @Override
    public void setRemoved() {
        if (level != null) {
            MachineIndex.remove(level, this);
        }
        super.setRemoved();
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (level != null) {
            MachineIndex.add(level, this);
        }
    }

    /** Welcher Gegenstand in welchen Platz passt. */
    public abstract boolean fits(int slot, ItemStack stack);

    public int slotLimit(int slot) {
        return 64;
    }

    protected void slotChanged(int slot) {}

    /** Upgrade-Platz oder -1. */
    protected int upgradeSlot(UpgradeType type) {
        return -1;
    }

    protected abstract void tick(ServerLevel server, long time);

    public abstract long energyCapacity();

    public abstract long storeLimit();

    /** Ändert sich dieser Wert, bekommen alle Spieler in der Nähe neue Daten. */
    protected abstract int look();

    /** Wie {@link #look()}, aber nur, solange jemand das Menü offen hat. */
    protected int details() {
        return 0;
    }

    public int signal() {
        return 0;
    }

    // ---------------------------------------------------------------- Ablauf

    public final void serverTick() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        // Maschinen arbeiten versetzt, damit nicht alle im selben Tick rechnen.
        long time = server.getGameTime() + Math.floorMod(worldPosition.hashCode(), 20);
        tick(server, time);
        if (autoOutput && time % (pushedSomething ? 2 : 10) == 0) {
            pushStore(server);
        }
        if (server.getGameTime() % SYNC_INTERVAL == 0) {
            syncIfNeeded(server);
        }
    }

    /** Nur auf der Spielerseite: der Leviathan, der hier hängt. */
    @Nullable
    private LeviathanEntity shownBody;

    public void clientTick() {}

    /** Sucht den Leviathan dieser Maschine unter den sichtbaren Wesen. */
    protected void findBody() {
        if (level != null && (shownBody == null || shownBody.isRemoved() || shownBody.mode() == LeviathanEntity.Mode.LEAVING) && level.getGameTime() % 4 == 0) {
            shownBody = level.getEntitiesOfClass(LeviathanEntity.class, new AABB(worldPosition).inflate(70),
                    e -> e.home().equals(worldPosition) && e.mode() != LeviathanEntity.Mode.LEAVING).stream().findFirst().orElse(null);
        }
    }

    @Nullable
    public LeviathanEntity shownBody() {
        return shownBody == null || shownBody.isRemoved() || shownBody.mode() == LeviathanEntity.Mode.LEAVING ? null : shownBody;
    }

    private void pushStore(ServerLevel server) {
        pushedSomething = false;
        if (store.isEmpty()) {
            return;
        }
        for (Direction direction : Direction.values()) {
            BlockPos target = worldPosition.relative(direction);
            if (!server.isLoaded(target) || server.getBlockEntity(target) instanceof MachineEntity) {
                continue;
            }
            BlockCapabilityCache<IItemHandler, Direction> cache = neighbours[direction.ordinal()];
            if (cache == null) {
                cache = BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, server, target, direction.getOpposite());
                neighbours[direction.ordinal()] = cache;
            }
            IItemHandler handler = cache.getCapability();
            if (handler == null) {
                continue;
            }
            int budget = PUSH_STACKS;
            for (Store.Entry entry : store.entries()) {
                while (budget > 0 && entry.count() > 0) {
                    ItemStack offered = store.take(entry, Long.MAX_VALUE, true);
                    int before = offered.getCount();
                    int moved = before - ItemHandlerHelper.insertItemStacked(handler, offered, false).getCount();
                    budget--;
                    if (moved <= 0) {
                        break;
                    }
                    store.take(entry, moved, false);
                    pushedSomething = true;
                }
            }
        }
    }

    public void store(ItemStack stack, long amount) {
        if (!stack.isEmpty() && amount > 0) {
            store.add(stack, amount, storeLimit());
        }
    }

    // ---------------------------------------------------------------- Schnittstellen für Rohre und Kabel

    /** Darf der Gegenstand von außen in diesen Platz? */
    protected boolean acceptsFromPipe(int slot, ItemStack stack) {
        return fits(slot, stack);
    }

    private final IItemHandler pipe = new IItemHandler() {
        private int own() {
            return items.getSlots();
        }

        @Nullable
        private Store.Entry entry(int slot) {
            int index = slot - own();
            return index >= 0 && index < store.entries().size() ? store.entries().get(index) : null;
        }

        @Override
        public int getSlots() {
            return own() + Store.MAX_TYPES;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            if (slot < own()) {
                return items.getStackInSlot(slot);
            }
            Store.Entry entry = entry(slot);
            return entry == null || entry.count() == 0 ? ItemStack.EMPTY : entry.item.copyWithCount((int) Math.min(Integer.MAX_VALUE, entry.count()));
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot < own() && acceptsFromPipe(slot, stack) ? items.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            Store.Entry entry = entry(slot);
            return entry == null ? ItemStack.EMPTY : store.take(entry, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot < own() ? items.getSlotLimit(slot) : (int) Math.min(Integer.MAX_VALUE, storeLimit());
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot < own() && acceptsFromPipe(slot, stack);
        }
    };

    private final IEnergyStorage cable = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            int taken = (int) Math.clamp(energyCapacity() - energy, 0, Math.max(0, amount));
            if (!simulate && taken > 0) {
                energy += taken;
                setChanged();
            }
            return taken;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, energy);
        }

        @Override
        public int getMaxEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, energyCapacity());
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    };

    public IItemHandler pipe() {
        return pipe;
    }

    public IEnergyStorage cable() {
        return cable;
    }

    // ---------------------------------------------------------------- Werte

    public ItemStackHandler items() {
        return items;
    }

    public Store store() {
        return store;
    }

    public long energy() {
        return energy;
    }

    public void setEnergy(long value) {
        energy = Math.clamp(value, 0, energyCapacity());
        setChanged();
    }

    /** Bezahlt, falls genug da ist. */
    protected boolean pay(long cost) {
        if (energy < cost) {
            return false;
        }
        energy -= cost;
        if (cost > 0) {
            setChanged();
        }
        return true;
    }

    public boolean autoOutput() {
        return autoOutput;
    }

    public void toggleAutoOutput() {
        autoOutput = !autoOutput;
        setChanged();
        sync();
    }

    public Direction facing() {
        BlockState state = getBlockState();
        return state.hasProperty(HorizontalDirectionalBlock.FACING) ? state.getValue(HorizontalDirectionalBlock.FACING) : Direction.NORTH;
    }

    public int upgrades(UpgradeType type) {
        int slot = upgradeSlot(type);
        return slot < 0 ? 0 : Math.min(type.max, items.getStackInSlot(slot).getCount());
    }

    /** Fortschritt für alle Spieler in der Nähe. */
    protected void award(ServerLevel server, String name) {
        var advancement = server.getServer().getAdvancements().get(Leviathan.id(name));
        if (advancement != null) {
            for (ServerPlayer player : server.players()) {
                if (player.blockPosition().closerThan(worldPosition, 160)) {
                    player.getAdvancements().award(advancement, "done");
                }
            }
        }
    }

    protected void sound(ServerLevel server, BlockPos pos, SoundEvent sound, float volume, float pitch) {
        server.playSound(null, pos, sound, SoundSource.BLOCKS, volume, pitch);
    }

    public boolean isEmpty() {
        for (int i = 0; i < items.getSlots(); i++) {
            if (!items.getStackInSlot(i).isEmpty()) {
                return false;
            }
        }
        return energy == 0 && store.isEmpty();
    }

    /** Upgrades gehen direkt aus der Hand hinein. Gibt den Rest zurück, oder {@code null}, wenn nichts passte. */
    @Nullable
    public ItemStack insertUpgrade(ItemStack stack) {
        if (!(stack.getItem() instanceof UpgradeItem upgrade)) {
            return null;
        }
        int slot = upgradeSlot(upgrade.type);
        if (slot < 0) {
            return null;
        }
        ItemStack old = items.getStackInSlot(slot);
        if (old.getItem() instanceof UpgradeItem before && upgrade.tier > before.tier) {
            items.setStackInSlot(slot, stack.copyWithCount(1));
            if (level != null && !level.isClientSide) {
                Block.popResource(level, worldPosition.above(), old);
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }
        ItemStack rest = items.insertItem(slot, stack, false);
        return rest.getCount() == stack.getCount() ? null : rest;
    }

    // ---------------------------------------------------------------- Menü, Speichern, Abgleich

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(worldPosition);
    }

    private void syncIfNeeded(ServerLevel server) {
        boolean watched = false;
        for (ServerPlayer player : server.players()) {
            if (player.containerMenu instanceof MachineMenu<?> menu && menu.machine == this) {
                watched = true;
                if (menu.sentStoreVersion != store.version()) {
                    menu.sentStoreVersion = store.version();
                    PacketDistributor.sendToPlayer(player, StorePayload.of(menu.containerId, store));
                }
            }
        }
        int hash = look() * 31 + (watched ? details() * 31 + Long.hashCode(energy) + (autoOutput ? 1 : 0) : 0);
        if (hash != lastHash) {
            lastHash = hash;
            sync();
        }
        int signal = signal();
        if (signal != lastSignal) {
            lastSignal = signal;
            server.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    public void sync() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Geht an den Spieler und auf die Platte. */
    protected void write(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("energy", energy);
        tag.putBoolean("auto_output", autoOutput);
        tag.put("items", items.serializeNBT(registries));
    }

    protected void read(CompoundTag tag, HolderLookup.Provider registries) {
        energy = tag.getLong("energy");
        autoOutput = !tag.contains("auto_output") || tag.getBoolean("auto_output");
        if (tag.contains("items")) {
            CompoundTag saved = tag.getCompound("items");
            // Die Zahl der Plätze bestimmt die Mod, nicht der alte Spielstand.
            saved.putInt("Size", items.getSlots());
            items.deserializeNBT(registries, saved);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        write(tag, registries);
        tag.put("store", store.save(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        read(tag, registries);
        if (tag.contains("store")) {
            store.load(tag.getList("store", Tag.TAG_COMPOUND), registries);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        write(tag, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
