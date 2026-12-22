package io.github.stanis360.miniplanet.block;

import io.github.stanis360.miniplanet.ModContent;
import io.github.stanis360.miniplanet.PlanetConfig;
import io.github.stanis360.miniplanet.data.Filler;
import io.github.stanis360.miniplanet.data.PlanetOres;
import io.github.stanis360.miniplanet.item.UpgradeItem;
import io.github.stanis360.miniplanet.item.UpgradeType;
import io.github.stanis360.miniplanet.logic.PlanetMath;
import io.github.stanis360.miniplanet.logic.PlanetShape;
import io.github.stanis360.miniplanet.menu.AnchorMenu;
import java.util.BitSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/** Herz der Mod: hält Futter, Energie und Einstellungen und lässt den Planeten darüber Block für Block wachsen. */
public final class AnchorBlockEntity extends BlockEntity implements MenuProvider {
    public static final int FEED_SLOTS = 3;
    public static final int FUEL_SLOT = 3;
    public static final int FIRST_UPGRADE_SLOT = 4;
    public static final int SLOTS = FIRST_UPGRADE_SLOT + UpgradeType.values().length;
    public static final int PREVIEW_SIZE = 8;
    public static final int FE_PER_BURN_TICK = 10;

    private static final int SYNC_INTERVAL = 10;
    /** So viele Positionen werden höchstens pro Tick auf Lücken geprüft. */
    private static final int SCAN_LIMIT = 256;
    private static final int PLACE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    public enum Status { GROWING, COMPLETE, NO_MASS, NO_ENERGY, BLOCKED }

    /** Vorschau-Eintrag fürs Menü, Chance in Zehntelprozent. */
    public record Preview(Block block, int permille) {}

    private int heat = PlanetMath.FREE_SETTING;
    private int pressure = PlanetMath.FREE_SETTING;
    private double mass;
    private int energy;
    private double growthProgress;
    private int cursor;
    private Status status = Status.NO_MASS;
    /** Welche Zellen der Planet selbst gesetzt hat. Laser rühren nur diese an, nie gebaute Blöcke des Spielers. */
    private BitSet grown = new BitSet();
    private List<Preview> preview = List.of();
    private int syncedCells;
    private boolean dirtyForClient = true;

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot < FEED_SLOTS) {
                return feedMass(stack) > 0;
            }
            if (slot == FUEL_SLOT) {
                return stack.getBurnTime(null) > 0;
            }
            return stack.getItem() instanceof UpgradeItem upgrade
                    && upgrade.type.ordinal() == slot - FIRST_UPGRADE_SLOT;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot < FIRST_UPGRADE_SLOT ? 64 : UpgradeType.values()[slot - FIRST_UPGRADE_SLOT].max;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (slot >= FIRST_UPGRADE_SLOT) {
                refreshPreview();
            }
        }
    };

    private final IItemHandler automation = new IItemHandler() {
        @Override
        public int getSlots() {
            return FIRST_UPGRADE_SLOT;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return items.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            // Nur leere Eimer und Ähnliches dürfen wieder heraus.
            boolean leftover = slot == FUEL_SLOT && !items.isItemValid(slot, items.getStackInSlot(slot));
            return leftover ? items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return items.isItemValid(slot, stack);
        }
    };

    private final IEnergyStorage energyInput = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            int accepted = Math.max(0, Math.min(amount, energyCapacity() - energy));
            if (!simulate && accepted > 0) {
                energy += accepted;
                setChanged();
            }
            return accepted;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return energy;
        }

        @Override
        public int getMaxEnergyStored() {
            return energyCapacity();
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

    public AnchorBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.ANCHOR_ENTITY.get(), pos, state);
    }

    public static int feedMass(ItemStack stack) {
        for (ModContent.FeedTag feed : ModContent.FEED) {
            if (stack.is(feed.tag())) {
                return feed.mass();
            }
        }
        return 0;
    }

    // ---------------------------------------------------------------- Wachstum

    public void serverTick() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        consumeFuel();
        consumeFeed();
        grow(server);
        if (server.getGameTime() % SYNC_INTERVAL == 0) {
            if (preview.isEmpty()) {
                refreshPreview();
            }
            syncIfNeeded();
        }
    }

    private void consumeFuel() {
        if (energy >= energyCapacity() / 4) {
            return;
        }
        ItemStack fuel = items.getStackInSlot(FUEL_SLOT);
        int gain = fuel.isEmpty() ? 0 : fuel.getBurnTime(null) * FE_PER_BURN_TICK;
        if (gain <= 0) {
            return;
        }
        // Sehr heißer Brennstoff wird auch angenommen, wenn ein Teil verpufft, sonst bliebe er ewig liegen.
        energy = (int) Math.min(energyCapacity(), (long) energy + gain);
        ItemStack remainder = fuel.getCraftingRemainingItem();
        if (fuel.getCount() == 1) {
            items.setStackInSlot(FUEL_SLOT, remainder);
        } else {
            items.setStackInSlot(FUEL_SLOT, fuel.copyWithCount(fuel.getCount() - 1));
            if (!remainder.isEmpty() && level != null) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), remainder);
            }
        }
    }

    private void consumeFeed() {
        for (int slot = 0; slot < FEED_SLOTS; slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            int perItem = feedMass(stack);
            if (perItem > 0) {
                int count = Math.min(stack.getCount(), (int) ((massCapacity() - mass) / perItem));
                if (count > 0) {
                    items.extractItem(slot, count, false);
                    mass += (double) count * perItem;
                }
            }
        }
    }

    private void grow(ServerLevel server) {
        double rate = PlanetMath.blocksPerTick(coreTier(), upgrades(UpgradeType.GROWTH)) * PlanetConfig.GROWTH_SPEED.get();
        // Gespartes Wachstum ist gedeckelt, sonst explodiert ein lange pausierter Planet auf einen Schlag.
        growthProgress = Math.min(growthProgress + rate, Math.max(1, rate * 2));
        int scansLeft = SCAN_LIMIT;
        while (growthProgress >= 1) {
            double massCost = PlanetMath.massPerBlock(upgrades(UpgradeType.DENSITY));
            int energyCost = scaledEnergy(PlanetMath.energyPerBlock(coreTier(), heat, pressure));
            if (mass < massCost) {
                setStatus(Status.NO_MASS);
                return;
            }
            if (energy < energyCost) {
                setStatus(Status.NO_ENERGY);
                return;
            }
            int before = scansLeft;
            int index = -1;
            int total = cellCount();
            while (scansLeft > 0 && before - scansLeft < total) {
                scansLeft--;
                if (cursor >= total) {
                    cursor = 0;
                }
                BlockPos pos = cellPos(cursor);
                if (server.isInWorldBounds(pos) && server.isLoaded(pos) && server.getBlockState(pos).isAir()
                        && server.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty()) {
                    index = cursor;
                    break;
                }
                cursor++;
            }
            if (index < 0) {
                if (before == SCAN_LIMIT) {
                    setStatus(grownCells() >= total * 0.9 ? Status.COMPLETE : Status.BLOCKED);
                }
                return;
            }
            placeCell(server, index);
            mass -= massCost;
            energy -= energyCost;
            growthProgress -= 1;
            cursor++;
            setStatus(Status.GROWING);
            setChanged();
        }
    }

    private void placeCell(ServerLevel server, int index) {
        BlockPos pos = cellPos(index);
        server.setBlock(pos, pickBlock(server, index).defaultBlockState(), PLACE_FLAGS);
        grown.set(index);
        server.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2, 0.4, 0.4, 0.4, 0.01);
    }

    private Block pickBlock(ServerLevel server, int index) {
        if (index == 0) {
            return ModContent.PLANET_CORE.get();
        }
        PlanetShape.Cell cell = PlanetShape.cell(index);
        PlanetOres.Resolved ore = PlanetOres.INSTANCE.roll(coreTier(), upgrades(UpgradeType.RICHNESS), heat, pressure,
                PlanetConfig.ORE_CHANCE.get(), server.random);
        if (ore != null) {
            return pressure >= 60 || cell.distance() < radius() / 2.0 ? ore.deep() : ore.block();
        }
        return Filler.pick(cell, radius(), heat, pressure, server.random);
    }

    // ---------------------------------------------------------------- Ernte durch Laser

    /** Sucht einen zufälligen Block aus der äußeren Hälfte, den der Planet selbst gebildet hat. */
    @Nullable
    public BlockPos findHarvestTarget(ServerLevel server) {
        int first = PlanetShape.firstHarvestable(radius());
        int span = cellCount() - first;
        for (int attempt = 0; attempt < 24; attempt++) {
            int index = first + server.random.nextInt(span);
            if (!grown.get(index)) {
                continue;
            }
            BlockPos pos = cellPos(index);
            if (!server.isLoaded(pos)) {
                continue;
            }
            BlockState state = server.getBlockState(pos);
            if (state.isAir()) {
                grown.clear(index);
            } else if (!state.hasBlockEntity() && state.getDestroySpeed(server, pos) >= 0) {
                return pos;
            }
        }
        return null;
    }

    public boolean useEnergy(int amount) {
        int cost = scaledEnergy(amount);
        if (energy < cost) {
            return false;
        }
        energy -= cost;
        setChanged();
        return true;
    }

    public void addMass(double amount) {
        mass = Math.min(massCapacity(), mass + amount);
        setChanged();
    }

    private static int scaledEnergy(int amount) {
        return (int) Math.min(Integer.MAX_VALUE, amount * PlanetConfig.ENERGY_COST.get());
    }

    // ---------------------------------------------------------------- Werte

    public void setSettings(int newHeat, int newPressure) {
        heat = Math.clamp(newHeat, 0, PlanetMath.MAX_SETTING);
        pressure = Math.clamp(newPressure, 0, PlanetMath.MAX_SETTING);
        refreshPreview();
        setChanged();
        syncIfNeeded();
    }

    private void refreshPreview() {
        if (level == null || level.isClientSide) {
            return;
        }
        preview = PlanetOres.INSTANCE.preview(coreTier(), upgrades(UpgradeType.RICHNESS), heat, pressure,
                        PlanetConfig.ORE_CHANCE.get(), PREVIEW_SIZE).stream()
                .map(s -> new Preview(s.block(), (int) Math.round(s.chance() * 1000)))
                .toList();
        dirtyForClient = true;
    }

    private void setStatus(Status newStatus) {
        if (status != newStatus) {
            status = newStatus;
            dirtyForClient = true;
        }
    }

    public int coreTier() {
        return items.getStackInSlot(FIRST_UPGRADE_SLOT).getItem() instanceof UpgradeItem core ? core.tier : 1;
    }

    public int upgrades(UpgradeType type) {
        return Math.min(type.max, items.getStackInSlot(FIRST_UPGRADE_SLOT + type.ordinal()).getCount());
    }

    public int radius() {
        return PlanetMath.radius(coreTier());
    }

    public int cellCount() {
        return PlanetShape.count(radius());
    }

    public int grownCells() {
        return level != null && level.isClientSide ? syncedCells : grown.get(0, cellCount()).cardinality();
    }

    public BlockPos center() {
        return worldPosition.above(PlanetConfig.PLANET_HEIGHT.get());
    }

    private BlockPos cellPos(int index) {
        PlanetShape.Cell cell = PlanetShape.cell(index);
        return center().offset(cell.x(), cell.y(), cell.z());
    }

    public int heat() {
        return heat;
    }

    public int pressure() {
        return pressure;
    }

    public int mass() {
        return (int) mass;
    }

    public int massCapacity() {
        return PlanetMath.massCapacity(coreTier());
    }

    public int energy() {
        return energy;
    }

    public int energyCapacity() {
        return PlanetMath.energyCapacity(coreTier());
    }

    public Status status() {
        return status;
    }

    public List<Preview> preview() {
        return preview;
    }

    public ItemStackHandler items() {
        return items;
    }

    public IItemHandler automationItems() {
        return automation;
    }

    public IEnergyStorage energyInput() {
        return energyInput;
    }

    // ---------------------------------------------------------------- Menü, Speichern, Abgleich

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        dirtyForClient = true;
        syncIfNeeded();
        return new AnchorMenu(id, inventory, this);
    }

    public void dropContents() {
        for (int i = 0; i < SLOTS; i++) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), items.getStackInSlot(i));
        }
    }

    private int lastSyncHash;

    private void syncIfNeeded() {
        if (level == null || level.isClientSide) {
            return;
        }
        int hash = java.util.Objects.hash((int) mass, energy, heat, pressure, grownCells());
        if (dirtyForClient || hash != lastSyncHash) {
            dirtyForClient = false;
            lastSyncHash = hash;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void saveShared(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("heat", heat);
        tag.putInt("pressure", pressure);
        tag.putDouble("mass", mass);
        tag.putInt("energy", energy);
        tag.putInt("status", status.ordinal());
        tag.put("items", items.serializeNBT(registries));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveShared(tag, registries);
        tag.putInt("cursor", cursor);
        tag.putDouble("growth", growthProgress);
        tag.putLongArray("grown", grown.toLongArray());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        heat = tag.getInt("heat");
        pressure = tag.getInt("pressure");
        mass = tag.getDouble("mass");
        energy = tag.getInt("energy");
        status = Status.values()[Math.clamp(tag.getInt("status"), 0, Status.values().length - 1)];
        items.deserializeNBT(registries, tag.getCompound("items"));
        cursor = tag.getInt("cursor");
        growthProgress = tag.getDouble("growth");
        grown = BitSet.valueOf(tag.getLongArray("grown"));
        if (tag.contains("preview")) {
            syncedCells = tag.getInt("cells");
            preview = tag.getList("preview", Tag.TAG_COMPOUND).stream().map(CompoundTag.class::cast)
                    .map(p -> new Preview(BuiltInRegistries.BLOCK.get(ResourceLocation.parse(p.getString("id"))), p.getInt("n")))
                    .toList();
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveShared(tag, registries);
        tag.putInt("cells", grownCells());
        ListTag list = new ListTag();
        for (Preview p : preview) {
            CompoundTag entry = new CompoundTag();
            entry.putString("id", BuiltInRegistries.BLOCK.getKey(p.block()).toString());
            entry.putInt("n", p.permille());
            list.add(entry);
        }
        tag.put("preview", list);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
