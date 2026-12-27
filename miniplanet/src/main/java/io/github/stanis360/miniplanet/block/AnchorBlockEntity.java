package io.github.stanis360.miniplanet.block;

import io.github.stanis360.miniplanet.ModContent;
import io.github.stanis360.miniplanet.PlanetConfig;
import io.github.stanis360.miniplanet.data.Filler;
import io.github.stanis360.miniplanet.data.OreDrops;
import io.github.stanis360.miniplanet.data.PlanetOres;
import io.github.stanis360.miniplanet.item.CapsuleItem;
import io.github.stanis360.miniplanet.item.PlanetData;
import io.github.stanis360.miniplanet.item.UpgradeItem;
import io.github.stanis360.miniplanet.item.UpgradeType;
import io.github.stanis360.miniplanet.logic.OrbitMath;
import io.github.stanis360.miniplanet.logic.PlanetMath;
import io.github.stanis360.miniplanet.logic.PlanetShape;
import io.github.stanis360.miniplanet.menu.AnchorMenu;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.VisibleForTesting;

/** Herz der Mod: hält Futter, Energie und Einstellungen und lässt den Planeten darüber Block für Block wachsen. */
public final class AnchorBlockEntity extends BlockEntity implements MenuProvider, StoreOwner {
    public static final int FEED_SLOTS = 3;
    public static final int FUEL_SLOT = 3;
    public static final int FIRST_UPGRADE_SLOT = 4;
    /** Für Supernova-Zünder und leere Planetenkapseln. */
    public static final int SPECIAL_SLOT = FIRST_UPGRADE_SLOT + UpgradeType.values().length;
    public static final int SLOTS = SPECIAL_SLOT + 1;
    /** Ablauf der Supernova: erst stürzt der Planet zusammen, dann blitzt es, dann leuchtet es nach. */
    public static final int NOVA_COLLAPSE = 140;
    public static final int NOVA_AFTERGLOW = 60;
    public static final int PREVIEW_SIZE = 8;
    public static final int FE_PER_BURN_TICK = 10;

    private static final int SYNC_INTERVAL = 10;
    private static final long LOOT_CAPACITY = 5_000_000;
    /** So viele Positionen werden höchstens pro Tick auf Lücken geprüft. */
    private static final int SCAN_LIMIT = 256;
    private static final int CHECKS_PER_TICK = 32;
    private static final int PLACE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    public enum Status { GROWING, COMPLETE, NO_MASS, NO_ENERGY, BLOCKED, NOVA }

    /** Verstärkung durch Monde. Läuft von selbst ab, wenn die Orbitstation verschwindet. */
    public record OrbitBonus(double laserSpeed, double energyCost, double richness) {
        public static final OrbitBonus NONE = new OrbitBonus(1, 1, 0);
    }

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
    private final OwnedCells grown = new OwnedCells();
    private int checkCursor;
    /** Womit der Planet wirklich gewachsen ist. Die Regler allein machen einen fertigen Planeten weder heiß noch dicht. */
    private double grownHeat = PlanetMath.FREE_SETTING;
    private double grownPressure = PlanetMath.FREE_SETTING;
    private List<Preview> preview = List.of();
    private int syncedCells;
    private long syncedLoot;
    private boolean dirtyForClient = true;
    private int nova;
    private int vitality;
    /** Mit einem Mischkristall freigeschaltet, danach lässt sich der Mischplanet im Menü an- und ausschalten. */
    private boolean mixedUnlocked;
    private boolean mixed;
    /** Anteil der Blöcke, die gemischt gewachsen sind. Umschalten allein ändert einen fertigen Planeten nicht. */
    private double grownMixed;
    private boolean novaActive;
    /**
     * Ticks bis zum Blitz, danach negativ. Zählt nur, wenn der Anker läuft: Verlässt der Spieler die Gegend, geht es
     * später einfach weiter, statt dass die Beute verfällt.
     */
    private int novaTicks;
    private long syncedAt;
    /** Spielzeit, ab der die nächste Supernova zünden darf. Wachstum, Laser und Kapsel laufen in der Pause weiter. */
    private long novaReadyAt;
    private OrbitBonus bonus = OrbitBonus.NONE;
    private long bonusUntil;
    private double shellCover;
    /** Pro Planet arbeitet nur eine Orbitstation und eine Schale, sonst ließe sich alles beliebig vervielfachen. */
    @Nullable
    private BlockPos orbitOwner;
    @Nullable
    private BlockPos shellOwner;
    private long shellUntil;
    private final BulkStore loot = new BulkStore(LOOT_CAPACITY, this::setChanged);

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot < FEED_SLOTS) {
                return feedMass(stack) > 0;
            }
            if (slot == FUEL_SLOT) {
                return stack.getBurnTime(null) > 0;
            }
            if (slot == SPECIAL_SLOT) {
                return stack.is(ModContent.NOVA_IGNITER) || stack.is(ModContent.CAPSULE) && !CapsuleItem.isFull(stack);
            }
            return stack.getItem() instanceof UpgradeItem upgrade
                    && upgrade.type.ordinal() == slot - FIRST_UPGRADE_SLOT;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot < FIRST_UPGRADE_SLOT || slot == SPECIAL_SLOT ? 64 : UpgradeType.values()[slot - FIRST_UPGRADE_SLOT].max;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (slot >= FIRST_UPGRADE_SLOT && slot != SPECIAL_SLOT) {
                refreshPreview();
            }
        }
    };

    /** Futter, Brennstoff und Zünder hinein, Supernova-Beute und leere Eimer heraus. */
    private final IItemHandler automation = new IItemHandler() {
        private static final int INPUTS = FIRST_UPGRADE_SLOT + 1;

        private int map(int slot) {
            return slot == INPUTS - 1 ? SPECIAL_SLOT : slot;
        }

        @Override
        public int getSlots() {
            return INPUTS + loot.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot < INPUTS ? items.getStackInSlot(map(slot)) : loot.getStackInSlot(slot - INPUTS);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot < INPUTS ? items.insertItem(map(slot), stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot >= INPUTS) {
                return loot.extractItem(slot - INPUTS, amount, simulate);
            }
            boolean leftover = slot == FUEL_SLOT && !items.isItemValid(slot, items.getStackInSlot(slot));
            return leftover ? items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot < INPUTS ? items.getSlotLimit(map(slot)) : loot.getSlotLimit(slot - INPUTS);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot < INPUTS && items.isItemValid(map(slot), stack);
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
        loot.tick(server, worldPosition);
        consumeFuel();
        consumeFeed();
        checkCells(server, CHECKS_PER_TICK);
        if (novaActive) {
            tickNova(server);
        } else {
            grow(server);
            if (server.getGameTime() % 20 == 0) {
                useSpecialItem(server);
            }
        }
        if (server.getGameTime() % SYNC_INTERVAL == 0) {
            if (preview.isEmpty()) {
                refreshPreview();
            }
            syncIfNeeded();
        }
    }

    private void consumeFuel() {
        // Mit Zünder wird weiter verfeuert, sonst reichte Kohle nie für die Supernova.
        int enough = items.getStackInSlot(SPECIAL_SLOT).is(ModContent.NOVA_IGNITER)
                ? Math.max(energyCapacity() / 4, energyCost(OrbitMath.NOVA_ENERGY)) : energyCapacity() / 4;
        if (energy >= enough) {
            return;
        }
        ItemStack fuel = items.getStackInSlot(FUEL_SLOT);
        long gain = fuel.isEmpty() ? 0 : (long) fuel.getBurnTime(null) * FE_PER_BURN_TICK;
        if (gain <= 0) {
            return;
        }
        // Sehr heißer Brennstoff wird auch angenommen, wenn ein Teil verpufft, sonst bliebe er ewig liegen.
        energy = (int) Math.min(energyCapacity(), energy + gain);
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
        double rate = PlanetMath.blocksPerTick(coreTier(), upgrades(UpgradeType.GROWTH))
                * OrbitMath.novaFactor(nova) * PlanetConfig.GROWTH_SPEED.get();
        // Gespartes Wachstum ist gedeckelt, sonst explodiert ein lange pausierter Planet auf einen Schlag.
        growthProgress = Math.min(growthProgress + rate, Math.max(1, rate * 2));
        int scansLeft = SCAN_LIMIT;
        while (growthProgress >= 1) {
            double massCost = PlanetMath.massPerBlock(upgrades(UpgradeType.DENSITY));
            int energyCost = energyCost(mixed ? PlanetMath.mixedEnergyPerBlock(coreTier(), heat, pressure)
                    : PlanetMath.energyPerBlock(coreTier(), heat, pressure));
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
        Block block = pickBlock(server, index);
        server.setBlock(pos, block.defaultBlockState(), PLACE_FLAGS);
        double weight = 1.0 / Math.min(grownCells() + 1, Math.max(1, cellCount() / 2));
        grownHeat += (heat - grownHeat) * weight;
        grownPressure += (pressure - grownPressure) * weight;
        grownMixed += ((mixed ? 1 : 0) - grownMixed) * weight;
        grown.set(index, block);
        server.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2, 0.4, 0.4, 0.4, 0.01);
    }

    /** Setzt den ganzen Planeten auf einmal. Nur für Tests gedacht. */
    @VisibleForTesting
    public void growFully(ServerLevel server) {
        for (int i = 0; i < cellCount(); i++) {
            placeCell(server, i);
        }
    }

    @VisibleForTesting
    public void setPower(int newNova, int newVitality) {
        nova = newNova;
        vitality = newVitality;
    }

    private Block pickBlock(ServerLevel server, int index) {
        if (index == 0) {
            return ModContent.PLANET_CORE.get();
        }
        PlanetShape.Cell cell = PlanetShape.cell(index);
        PlanetOres.Resolved ore = mixed ? PlanetOres.INSTANCE.rollMixed(coreTier(), maxOreChance(), server.random)
                : PlanetOres.INSTANCE.roll(coreTier(), maxOreChance(), heat, pressure, server.random);
        if (ore != null) {
            return pressure >= 60 || cell.distance() < radius() / 2.0 ? ore.deep() : ore.block();
        }
        return mixed ? Filler.pickMixed(cell, radius(), server.random) : Filler.pick(cell, radius(), heat, pressure, server.random);
    }

    // ---------------------------------------------------------------- Supernova und Kapsel

    /** Vergisst Zellen, die abgebaut oder vom Spieler überbaut wurden. Läuft reihum, damit es kaum Zeit kostet. */
    private void checkCells(ServerLevel server, int amount) {
        for (int i = 0; i < amount; i++) {
            checkCursor = grown.previous(checkCursor - 1);
            if (checkCursor < 0) {
                checkCursor = grown.length();
                return;
            }
            BlockPos pos = cellPos(checkCursor);
            if (server.isLoaded(pos) && !grown.matches(checkCursor, server.getBlockState(pos))) {
                grown.clear(checkCursor);
            }
        }
    }

    private void checkAllCells(ServerLevel server) {
        checkCursor = grown.length();
        checkCells(server, checkCursor + 1);
    }

    private boolean isGrownEnough() {
        return grownCells() >= cellCount() * OrbitMath.GROWN_ENOUGH;
    }

    private boolean fits(ItemStack special) {
        boolean biggest = coreTier() >= PlanetMath.MAX_TIER;
        if (special.is(ModContent.NOVA_IGNITER)) {
            return biggest;
        }
        return biggest && nova > 0 || !PlanetConfig.CAPSULE_NEEDS_NOVA.get();
    }

    /** Zündet oder verkapselt von selbst, sobald alles passt. So geht auch das vollautomatisch. */
    private void useSpecialItem(ServerLevel server) {
        ItemStack special = items.getStackInSlot(SPECIAL_SLOT);
        if (special.isEmpty() || !fits(special) || loot.isFull() || !isGrownEnough()) {
            return;
        }
        if (special.is(ModContent.NOVA_IGNITER) && novaRestTicks() > 0) {
            return;
        }
        checkAllCells(server);
        if (!isGrownEnough()) {
            return;
        }
        if (special.is(ModContent.NOVA_IGNITER)) {
            int cost = energyCost(OrbitMath.NOVA_ENERGY);
            if (heat >= OrbitMath.NOVA_MIN_SETTING && pressure >= OrbitMath.NOVA_MIN_SETTING && energy >= cost) {
                energy -= cost;
                items.extractItem(SPECIAL_SLOT, 1, false);
                novaActive = true;
                novaTicks = NOVA_COLLAPSE;
                setStatus(Status.NOVA);
                server.playSound(null, center(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.BLOCKS, 8, 0.6f);
                setChanged();
            }
        } else {
            ItemStack capsule = ModContent.CAPSULE.toStack();
            capsule.set(ModContent.PLANET_DATA, new PlanetData((int) Math.round(grownHeat), (int) Math.round(grownPressure),
                    upgrades(UpgradeType.RICHNESS), nova, coreTier(), isGrownMixed()));
            items.extractItem(SPECIAL_SLOT, 1, false);
            loot.add(capsule, 1);
            removeCells(server, 0);
            server.playSound(null, center(), SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 6, 1.4f);
            setChanged();
        }
    }

    private void tickNova(ServerLevel server) {
        int left = novaTicks--;
        setChanged();
        BlockPos center = center();
        if (left > 0) {
            removeCells(server, (int) (cellCount() * Math.min(1.0, left / (double) NOVA_COLLAPSE)));
            server.sendParticles(ParticleTypes.REVERSE_PORTAL, center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5,
                    40, 3, 3, 3, 0.4);
        } else if (left == 0) {
            removeCells(server, 0);
            giveNovaLoot(server);
            nova = Math.min(OrbitMath.MAX_NOVA, nova + 1);
            novaReadyAt = server.getGameTime() + PlanetConfig.NOVA_REST.get() * 1200L;
            server.playSound(null, center, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 12, 0.5f);
            server.playSound(null, center, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 4, 1.2f);
            server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5,
                    12, 4, 4, 4, 0);
            server.sendParticles(ParticleTypes.END_ROD, center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5,
                    600, 1, 1, 1, 0.6);
            refreshPreview();
            setChanged();
        } else if (left < -NOVA_AFTERGLOW) {
            novaActive = false;
            cursor = 0;
            setStatus(Status.NO_MASS);
            setChanged();
        }
    }

    /** Entfernt alle selbst gewachsenen Zellen ab {@code from}, von außen nach innen. */
    private void removeCells(ServerLevel server, int from) {
        for (int i = grown.previous(grown.length() - 1); i >= from && i >= 0; i = grown.previous(i - 1)) {
            BlockPos pos = cellPos(i);
            if (!server.isLoaded(pos)) {
                continue;
            }
            if (grown.matches(i, server.getBlockState(pos))) {
                server.setBlock(pos, Blocks.AIR.defaultBlockState(), PLACE_FLAGS);
            }
            grown.clear(i);
        }
    }

    private void giveNovaLoot(ServerLevel server) {
        loot.add(ModContent.STAR_REMNANT.toStack(OrbitMath.novaRemnants(nova)), 1);
        // Weniger, dafür größere Würfe: Zehntausende einzelne Beutewürfe in einem Tick würden ruckeln.
        int rolls = 1000;
        long each = Math.round(OrbitMath.novaLoot(nova) * PlanetConfig.NOVA_LOOT.get() / rolls);
        for (int i = 0; i < rolls; i++) {
            PlanetOres.Resolved ore = PlanetOres.INSTANCE.rollAny(PlanetMath.MAX_TIER, server.random);
            if (ore != null) {
                OreDrops.of(ore.block().defaultBlockState(), server, center(), ItemStack.EMPTY).forEach(drop -> loot.add(drop, each));
            }
        }
    }

    /** Weltenbaum-Früchte und Ähnliches machen den Kern dauerhaft reicher. */
    public boolean feedFruit() {
        if (vitality >= OrbitMath.MAX_VITALITY) {
            return false;
        }
        vitality++;
        refreshPreview();
        setChanged();
        return true;
    }

    /** Schaltet den Mischplaneten dauerhaft frei und gleich ein. {@code false}, wenn er es schon war. */
    public boolean unlockMixed() {
        if (mixedUnlocked) {
            return false;
        }
        mixedUnlocked = true;
        setMixed(true);
        return true;
    }

    // ---------------------------------------------------------------- Ernte durch Laser

    /** Sucht einen zufälligen Block aus der äußeren Hälfte, den der Planet selbst gebildet hat. */
    @Nullable
    public BlockPos findHarvestTarget(ServerLevel server) {
        int first = PlanetShape.firstHarvestable(radius());
        int span = cellCount() - first;
        for (int attempt = 0; attempt < 24; attempt++) {
            int index = first + server.random.nextInt(span);
            if (!grown.contains(index)) {
                continue;
            }
            BlockPos pos = cellPos(index);
            if (!server.isLoaded(pos)) {
                continue;
            }
            BlockState state = server.getBlockState(pos);
            if (!grown.matches(index, state)) {
                grown.clear(index);
            } else if (state.getDestroySpeed(server, pos) >= 0) {
                return pos;
            }
        }
        return null;
    }

    public boolean useEnergy(int amount) {
        int cost = energyCost(amount);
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

    public boolean takeMass(double amount) {
        if (mass < amount) {
            return false;
        }
        mass -= amount;
        setChanged();
        return true;
    }

    private int energyCost(int amount) {
        return (int) Math.min(Integer.MAX_VALUE, amount * PlanetConfig.ENERGY_COST.get() * bonus().energyCost());
    }

    // ---------------------------------------------------------------- Monde und Schale

    @Nullable
    public static AnchorBlockEntity findNearest(ServerLevel server, BlockPos from, int range) {
        AnchorBlockEntity nearest = null;
        double best = range * range + 0.5;
        for (int x = from.getX() - range >> 4; x <= from.getX() + range >> 4; x++) {
            for (int z = from.getZ() - range >> 4; z <= from.getZ() + range >> 4; z++) {
                LevelChunk chunk = server.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof AnchorBlockEntity anchor && anchor.getBlockPos().distSqr(from) < best) {
                        best = anchor.getBlockPos().distSqr(from);
                        nearest = anchor;
                    }
                }
            }
        }
        return nearest;
    }

    public boolean isOrbitFree(BlockPos station, long time) {
        return orbitOwner == null || orbitOwner.equals(station) || time > bonusUntil;
    }

    public boolean isShellFree(BlockPos controller, long time) {
        return shellOwner == null || shellOwner.equals(controller) || time > shellUntil;
    }

    public void setBonus(BlockPos station, OrbitBonus newBonus, long until) {
        orbitOwner = station;
        boolean changed = !bonus().equals(newBonus);
        bonus = newBonus;
        bonusUntil = until;
        if (changed) {
            refreshPreview();
        }
    }

    private OrbitBonus bonus() {
        return level != null && level.getGameTime() <= bonusUntil ? bonus : OrbitBonus.NONE;
    }

    public void setShellCover(BlockPos controller, double cover, long until) {
        shellOwner = controller;
        shellCover = cover;
        shellUntil = until;
    }

    /** Eine geschlossene Schale versperrt den Lasern den Weg, der Eismond kühlt sie und macht sie schneller. */
    public double laserFactor() {
        double open = level != null && level.getGameTime() <= shellUntil ? 1 - shellCover : 1;
        return open * bonus().laserSpeed();
    }

    private double maxOreChance() {
        return Math.min(0.95, PlanetMath.maxOreChance(coreTier(), upgrades(UpgradeType.RICHNESS) + bonus().richness())
                * OrbitMath.vitalityFactor(vitality) * PlanetConfig.ORE_CHANCE.get());
    }

    public int nova() {
        return nova;
    }

    public int vitality() {
        return vitality;
    }

    public long lootCount() {
        return level != null && level.isClientSide ? syncedLoot : loot.total();
    }

    /** Ticks bis zum Blitz, negativ während des Nachleuchtens. Nur sinnvoll, wenn {@link #isNova()}. */
    public float ticksToFlash(float partialTick) {
        return level == null ? 0 : novaTicks - (level.getGameTime() - syncedAt) - partialTick;
    }

    public boolean isNova() {
        return novaActive;
    }

    /** Ticks, bis der Kern abgekühlt ist und die nächste Supernova zünden darf. */
    public long novaRestTicks() {
        return level == null ? 0 : Math.max(0, novaReadyAt - level.getGameTime());
    }

    /** Ein Zünder liegt bereit, aber der Kern ist noch zu heiß. */
    public boolean isIgniterWaiting() {
        return !novaActive && novaRestTicks() > 0 && items.getStackInSlot(SPECIAL_SLOT).is(ModContent.NOVA_IGNITER);
    }

    // ---------------------------------------------------------------- Werte

    public void setSettings(int newHeat, int newPressure) {
        heat = Math.clamp(newHeat, 0, PlanetMath.MAX_SETTING);
        pressure = Math.clamp(newPressure, 0, PlanetMath.MAX_SETTING);
        refreshPreview();
        setChanged();
        syncIfNeeded();
    }

    public void setMixed(boolean newMixed) {
        mixed = newMixed && mixedUnlocked;
        refreshPreview();
        setChanged();
        syncIfNeeded();
    }

    /** Gezielt reichen die häufigsten Erze, beim Mischplaneten blättert das Menü durch alle. */
    private void refreshPreview() {
        if (level == null || level.isClientSide) {
            return;
        }
        List<PlanetOres.Share> shares = mixed ? PlanetOres.INSTANCE.mixedShares(coreTier(), maxOreChance())
                : PlanetOres.INSTANCE.shares(coreTier(), maxOreChance(), heat, pressure);
        preview = shares.stream()
                .limit(mixed ? Integer.MAX_VALUE : PREVIEW_SIZE)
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
        return level != null && level.isClientSide ? syncedCells : grown.count(cellCount());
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

    /** Hitze, mit der die Blöcke des Planeten im Schnitt gewachsen sind. */
    public double grownHeat() {
        return grownHeat;
    }

    public double grownPressure() {
        return grownPressure;
    }

    public boolean isMixedUnlocked() {
        return mixedUnlocked;
    }

    public boolean isMixed() {
        return mixed;
    }

    /** Ob der Planet, der gerade am Himmel hängt, überwiegend gemischt gewachsen ist. */
    public boolean isGrownMixed() {
        return grownMixed > 0.5;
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

    /** Nach Änderungen im Menü, die am Inventar vorbeigehen. */
    public void contentsChanged() {
        setChanged();
        refreshPreview();
    }

    /** Beim Abbauen verschwindet der Planet mit, sonst bliebe er herrenlos am Himmel hängen. */
    public void dropContents() {
        if (level instanceof ServerLevel server) {
            if (novaActive && novaTicks >= 0) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), ModContent.NOVA_IGNITER.toStack());
            }
            novaActive = false;
            removeCells(server, 0);
        }
        for (int i = 0; i < SLOTS; i++) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), items.getStackInSlot(i));
        }
    }

    private int lastSyncHash;

    private void syncIfNeeded() {
        if (level == null || level.isClientSide) {
            return;
        }
        int hash = java.util.Objects.hash((int) mass, energy, heat, pressure, grownCells(), nova, vitality, novaActive ? novaTicks : 0, (int) grownHeat, (int) grownPressure, loot.total(), mixed, mixedUnlocked, isGrownMixed(), novaReadyAt);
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
        tag.putInt("nova", nova);
        tag.putInt("vitality", vitality);
        tag.putBoolean("mixed_unlocked", mixedUnlocked);
        tag.putBoolean("mixed", mixed);
        tag.putDouble("grown_mixed", grownMixed);
        tag.putBoolean("nova_active", novaActive);
        tag.putInt("nova_ticks", novaTicks);
        tag.putLong("nova_ready_at", novaReadyAt);
        tag.putDouble("grown_heat", grownHeat);
        tag.putDouble("grown_pressure", grownPressure);
        tag.put("items", items.serializeNBT(registries));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveShared(tag, registries);
        tag.putInt("cursor", cursor);
        tag.putDouble("growth", growthProgress);
        grown.save(tag);
        tag.put("loot", loot.save(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        heat = tag.getInt("heat");
        pressure = tag.getInt("pressure");
        mass = tag.getDouble("mass");
        energy = tag.getInt("energy");
        status = Status.values()[Math.clamp(tag.getInt("status"), 0, Status.values().length - 1)];
        loadItems(tag.getCompound("items"), registries);
        nova = tag.getInt("nova");
        vitality = tag.getInt("vitality");
        mixedUnlocked = tag.getBoolean("mixed_unlocked");
        mixed = tag.getBoolean("mixed");
        grownMixed = tag.getDouble("grown_mixed");
        novaActive = tag.getBoolean("nova_active");
        novaTicks = tag.getInt("nova_ticks");
        novaReadyAt = tag.getLong("nova_ready_at");
        syncedAt = level == null ? 0 : level.getGameTime();
        grownHeat = tag.contains("grown_heat") ? tag.getDouble("grown_heat") : heat;
        grownPressure = tag.contains("grown_pressure") ? tag.getDouble("grown_pressure") : pressure;
        cursor = tag.getInt("cursor");
        growthProgress = tag.getDouble("growth");
        grown.load(tag);
        if (tag.contains("preview")) {
            syncedCells = tag.getInt("cells");
            syncedLoot = tag.getLong("loot_total");
            int[] pairs = tag.getIntArray("preview");
            preview = IntStream.range(0, pairs.length / 2)
                    .mapToObj(i -> new Preview(BuiltInRegistries.BLOCK.byId(pairs[2 * i]), pairs[2 * i + 1])).toList();
        } else {
            loot.load(tag, "loot", registries);
        }
    }

    /** Version 0.1.0 hatte einen Platz weniger. Die gespeicherte Größe würde den neuen Platz sonst wieder entfernen. */
    private void loadItems(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag resized = tag.copy();
        resized.putInt("Size", SLOTS);
        items.deserializeNBT(registries, resized);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        CompoundTag kept = new CompoundTag();
        if (nova > 0) {
            kept.putInt("nova", nova);
        }
        // Sonst ließe sich die Pause mit Abbauen und Neusetzen umgehen.
        if (novaRestTicks() > 0) {
            kept.putLong("nova_ready_at", novaReadyAt);
        }
        if (vitality > 0) {
            kept.putInt("vitality", vitality);
        }
        if (mixedUnlocked) {
            kept.putBoolean("mixed_unlocked", true);
            kept.putBoolean("mixed", mixed);
        }
        if (level != null && loot.total() > 0) {
            kept.put("loot", loot.save(level.registryAccess()));
        }
        if (!kept.isEmpty()) {
            components.set(ModContent.MACHINE_DATA, CustomData.of(kept));
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        CustomData kept = components.get(ModContent.MACHINE_DATA);
        if (kept != null) {
            CompoundTag tag = kept.copyTag();
            nova = tag.getInt("nova");
            novaReadyAt = tag.getLong("nova_ready_at");
            vitality = tag.getInt("vitality");
            mixedUnlocked = tag.getBoolean("mixed_unlocked");
            mixed = tag.getBoolean("mixed");
            if (level != null) {
                loot.load(tag, "loot", level.registryAccess());
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveShared(tag, registries);
        tag.putInt("cells", grownCells());
        tag.putLong("loot_total", loot.total());
        // Kurz gehalten, weil der Mischplanet jedes Erz auflistet und das mehrmals pro Sekunde zum Client geht.
        tag.putIntArray("preview", preview.stream().flatMapToInt(p -> IntStream.of(BuiltInRegistries.BLOCK.getId(p.block()), p.permille())).toArray());
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
