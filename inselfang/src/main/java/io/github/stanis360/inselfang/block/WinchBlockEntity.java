package io.github.stanis360.inselfang.block;

import io.github.stanis360.inselfang.FangConfig;
import io.github.stanis360.inselfang.Inselfang;
import io.github.stanis360.inselfang.ModContent;
import io.github.stanis360.inselfang.data.IslandYields;
import io.github.stanis360.inselfang.data.Logbook;
import io.github.stanis360.inselfang.entity.ChainRide;
import io.github.stanis360.inselfang.island.Island;
import io.github.stanis360.inselfang.island.IslandKind;
import io.github.stanis360.inselfang.island.IslandTemplate;
import io.github.stanis360.inselfang.item.UpgradeItem;
import io.github.stanis360.inselfang.item.UpgradeType;
import io.github.stanis360.inselfang.logic.FangMath;
import io.github.stanis360.inselfang.logic.Rarity;
import io.github.stanis360.inselfang.menu.WinchMenu;
import io.github.stanis360.inselfang.net.StorePayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Clearable;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Herz der Mod: hält Ausschau, zieht Inseln heran, baut sie auf und sammelt ihren Ertrag. */
public final class WinchBlockEntity extends BlockEntity implements MenuProvider {
    public static final int LURE_SLOT = UpgradeType.values().length;
    public static final int SLOTS = LURE_SLOT + 1;
    public static final int MIN_DISTANCE = 8;
    public static final int MAX_DISTANCE = 96;
    public static final int MAX_OFFSET = 64;
    public static final int DEFAULT_DISTANCE = 30;
    /** Weiter weg reißt die Verbindung, wenn man die Winde umstellt. */
    private static final int MAX_REACH = 192;
    private static final int SYNC_INTERVAL = 10;
    private static final int PUSH_STACKS = 64;
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    /** So viel darf am Liegeplatz schon belegt sein, etwa durch eine Brücke. */
    private static final double MAX_OCCUPIED = 0.08;
    private static final double SITE_RADIUS = 7;
    private static final int LURE_FACTOR = 12;
    private static final int LANDED_EVENT = 1;
    private static final String TAG_ANIMAL = "inselfang_tier";
    private static final String TAG_GUARD = "inselfang_wache";

    public enum Phase { READY, HAULING, BUILDING, REMOVING }

    public enum Auto { OFF, MERGE, SALVAGE, BOTH }

    public enum Result {
        OK, BUSY, GONE, TOO_HEAVY, NO_SPACE, UNLOADED;

        public Component message() {
            return Component.translatable("message.inselfang." + name().toLowerCase(Locale.ROOT));
        }
    }

    private Phase phase = Phase.READY;
    private long energy;
    private boolean powered;
    private boolean autoOutput = true;
    private Auto auto = Auto.BOTH;
    private boolean showBerth;
    private int distance = DEFAULT_DISTANCE;
    private int side;
    private int height;
    private Result lastProblem = Result.OK;

    private final List<Candidate> candidates = new ArrayList<>();
    private int nextCandidate = 1;
    private int refill;
    @Nullable
    private Haul haul;
    @Nullable
    private Docked docked;
    /** Fortschritt beim Bauen oder Abbauen. */
    private int workIndex;
    /** Größe, bis zu der gerade gebaut wird. */
    private int buildSize;
    /** Bis zu dieser Größe war beim letzten Versuch kein Platz. */
    private int blockedSize;
    private final Map<Item, Long> salvaged = new HashMap<>();

    private Fluid fluid = Fluids.EMPTY;
    private long fluidAmount;

    private long lastTick = -1;
    private int lastHash;
    private int comparator;

    /** Nur auf der Spielerseite. */
    private double shownProgress;
    private double lastShownProgress;
    private double speed;
    private double drumAngle;
    private double lastDrumAngle;
    private long builtTime = Long.MIN_VALUE / 2;
    @Nullable
    private Haul landing;
    private double yieldRate;
    private int otherKinds;

    private final Store store = new Store(this::setChanged);
    @SuppressWarnings("unchecked")
    private final BlockCapabilityCache<IItemHandler, Direction>[] neighbours = new BlockCapabilityCache[Direction.values().length];

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == LURE_SLOT ? !(stack.getItem() instanceof UpgradeItem)
                    : stack.getItem() instanceof UpgradeItem upgrade && upgrade.type.ordinal() == slot;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == LURE_SLOT ? 64 : UpgradeType.values()[slot].max;
        }

        @Override
        protected void onContentsChanged(int slot) {
            blockedSize = 0;
            setChanged();
        }
    };

    /** Oben kommt nur Lockstoff hinein, und nur Nachschub für die gewählte Sorte. So landet kein fremder Kram darin. */
    private final IItemHandler lureInput = new IItemHandler() {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(LURE_SLOT);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return isItemValid(slot, stack) ? items.insertItem(LURE_SLOT, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return !items.getStackInSlot(LURE_SLOT).isEmpty() && ItemStack.isSameItemSameComponents(items.getStackInSlot(LURE_SLOT), stack);
        }
    };

    private final IItemHandler storeOutput = new IItemHandler() {
        @Override
        public int getSlots() {
            return Store.MAX_TYPES;
        }

        @Nullable
        private Store.Entry entry(int slot) {
            return slot >= 0 && slot < store.entries().size() ? store.entries().get(slot) : null;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            Store.Entry entry = entry(slot);
            return entry == null || entry.count() == 0 ? ItemStack.EMPTY : entry.item.copyWithCount((int) Math.min(Integer.MAX_VALUE, entry.count()));
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            Store.Entry entry = entry(slot);
            return entry == null ? ItemStack.EMPTY : store.take(entry, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return (int) Math.min(Integer.MAX_VALUE, FangMath.storeLimit(tier()));
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    };

    private final IEnergyStorage energyInput = new IEnergyStorage() {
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

    private final IFluidHandler fluidOutput = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return fluidAmount <= 0 ? FluidStack.EMPTY : new FluidStack(fluid, (int) Math.min(Integer.MAX_VALUE, fluidAmount));
        }

        @Override
        public int getTankCapacity(int tank) {
            return (int) Math.min(Integer.MAX_VALUE, FangMath.tankCapacity(tier()));
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return false;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return 0;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return resource.is(fluid) ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int max, FluidAction action) {
            int taken = (int) Math.min(max, fluidAmount);
            if (taken <= 0) {
                return FluidStack.EMPTY;
            }
            FluidStack out = new FluidStack(fluid, taken);
            if (action.execute()) {
                fluidAmount -= taken;
                setChanged();
            }
            return out;
        }
    };

    public WinchBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.WINCH_ENTITY.get(), pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null) {
            WinchIndex.add(level, this);
        }
    }

    @Override
    public void setRemoved() {
        if (level != null) {
            WinchIndex.remove(level, this);
        }
        super.setRemoved();
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (level != null) {
            WinchIndex.add(level, this);
        }
    }

    // ---------------------------------------------------------------- Ablauf

    /** Zeitbeschleuniger anderer Mods rufen das mehrmals pro Tick auf. Tempo soll aber nur aus Motoren kommen. */
    public void serverTick() {
        if (level != null && level.getGameTime() != lastTick) {
            lastTick = level.getGameTime();
            step();
        }
    }

    /** Ein Arbeitsschritt. Direkt nur für Tests. */
    public void step() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        long time = server.getGameTime() + worldPosition.hashCode() % 20;
        lookOut(server);
        switch (phase) {
            case READY -> {
                if (time % 20 == 0) {
                    autopilot(server);
                }
            }
            case HAULING -> pull(server);
            case BUILDING -> build(server);
            case REMOVING -> remove(server);
        }
        if (docked != null && docked.builtSize > 0 && phase != Phase.REMOVING) {
            if (time % 20 == 0) {
                harvest(server);
                discover(server);
            }
            if (time % 100 == 0 && phase == Phase.READY) {
                growIfPossible(server);
            }
        }
        if (autoOutput && time % 5 == 0) {
            pushStore(server);
        }
        if (server.getGameTime() % SYNC_INTERVAL == 0) {
            syncIfNeeded(server);
        }
    }

    /** Lässt neue Inseln am Himmel auftauchen und alte weiterziehen. */
    private void lookOut(ServerLevel server) {
        long now = server.getGameTime();
        boolean changed = candidates.removeIf(c -> c.expired(now));
        int wanted = FangMath.candidates(upgrades(UpgradeType.LENS));
        if (candidates.isEmpty()) {
            for (int i = 0; i < wanted; i++) {
                candidates.add(newCandidate(server, now));
            }
            changed = true;
        } else if (candidates.size() < wanted && ++refill >= FangMath.refillTicks(upgrades(UpgradeType.LENS))) {
            refill = 0;
            candidates.add(newCandidate(server, now));
            changed = true;
        }
        if (changed) {
            setChanged();
            sync();
        }
    }

    private Candidate newCandidate(ServerLevel server, long now) {
        RandomSource random = server.random;
        IslandKind kind = pickKind(random);
        int lenses = upgrades(UpgradeType.LENS);
        double[] chances = FangMath.rarityChances(lenses, Logbook.of(server.getServer()).percent());
        double roll = random.nextDouble();
        int rarity = Rarity.values().length - 1;
        while (rarity > 0 && (roll -= chances[rarity]) >= 0) {
            rarity--;
        }
        Island island = new Island(kind, FangMath.pickSize(tier(), random.nextDouble()), Rarity.byId(rarity), random.nextLong());
        // Einen Winkel suchen, an dem noch nichts treibt.
        float angle = 0;
        for (int attempt = 0; attempt < 12; attempt++) {
            angle = random.nextFloat() * 130 - 65;
            float tried = angle;
            if (candidates.stream().noneMatch(c -> Math.abs(c.angle() - tried) < 18)) {
                break;
            }
        }
        float drift = (18 + random.nextFloat() * 14) * (random.nextBoolean() ? 1 : -1);
        float far = 62 + island.radius() * 1.6f + random.nextFloat() * 22;
        return new Candidate(nextCandidate++, island, angle, drift, far, 6 + random.nextFloat() * 26, now, FangMath.DRIFT_TICKS * 3 / 4 + random.nextInt(FangMath.DRIFT_TICKS / 2));
    }

    private IslandKind pickKind(RandomSource random) {
        ItemStack lure = items.getStackInSlot(LURE_SLOT);
        double[] weights = new double[IslandKind.values().length];
        double total = 0;
        boolean lured = false;
        for (IslandKind kind : IslandKind.values()) {
            if (kind.tier > tier()) {
                continue;
            }
            boolean likes = !lure.isEmpty() && IslandYields.INSTANCE.of(kind).gives(lure.getItem());
            lured |= likes;
            // Neue Arten sind etwas häufiger, damit sich ein Windenausbau gleich lohnt.
            weights[kind.ordinal()] = (kind.tier == tier() ? 2 : 1) * (likes ? LURE_FACTOR : 1);
            total += weights[kind.ordinal()];
        }
        if (lured) {
            items.extractItem(LURE_SLOT, 1, false);
        }
        double roll = random.nextDouble() * total;
        for (IslandKind kind : IslandKind.values()) {
            roll -= weights[kind.ordinal()];
            if (roll < 0 && weights[kind.ordinal()] > 0) {
                return kind;
            }
        }
        return IslandKind.MEADOW;
    }

    private void autopilot(ServerLevel server) {
        if (upgrades(UpgradeType.AUTOPILOT) == 0 || auto == Auto.OFF) {
            return;
        }
        if (docked != null && !docked.claimed && docked.builtSize > 0) {
            claim(server, null);
        }
        long now = server.getGameTime();
        Comparator<Candidate> worth = Comparator.comparingDouble(c -> c.island().mass() * c.island().rarity().yield / Math.pow(1.7, c.island().size()));
        List<Candidate> ripe = candidates.stream().filter(c -> now - c.born() > 40 && c.born() + c.life() - now > 60).toList();
        Candidate best = null;
        if (docked != null && auto != Auto.SALVAGE) {
            best = ripe.stream().filter(c -> c.island().kind() == docked.kind).max(worth).orElse(null);
        }
        boolean salvage = false;
        if (best == null && auto != Auto.MERGE) {
            // Ist schon etwas angedockt, warten die passenden Inseln auf den nächsten Zug.
            best = ripe.stream().filter(c -> auto == Auto.SALVAGE || docked == null || c.island().kind() != docked.kind).max(worth).orElse(null);
            salvage = true;
        }
        if (best != null) {
            hook(best.id(), salvage);
        }
    }

    // ---------------------------------------------------------------- Fangen

    /** Was mit einer gefangenen Insel passiert, wenn der Spieler nichts anderes wünscht. */
    public Haul.Goal goalFor(Island island, boolean salvage) {
        if (salvage) {
            return Haul.Goal.SALVAGE;
        }
        return docked == null ? Haul.Goal.DOCK : docked.kind == island.kind() ? Haul.Goal.MERGE : Haul.Goal.SALVAGE;
    }

    public Result hook(int candidateId, boolean salvage) {
        if (!(level instanceof ServerLevel server)) {
            return Result.GONE;
        }
        if (phase != Phase.READY) {
            return Result.BUSY;
        }
        Candidate candidate = candidates.stream().filter(c -> c.id() == candidateId).findFirst().orElse(null);
        if (candidate == null) {
            return Result.GONE;
        }
        if (candidate.island().size() > tier()) {
            return Result.TOO_HEAVY;
        }
        Haul.Goal goal = goalFor(candidate.island(), salvage);
        BlockPos target = goal == Haul.Goal.MERGE && docked != null ? docked.center : berth();
        if (goal == Haul.Goal.DOCK) {
            Result space = checkSpace(server, IslandTemplate.of(candidate.island(), candidate.island().heartSlot(), facing().getOpposite()), target);
            if (space != Result.OK) {
                lastProblem = space;
                return space;
            }
        }
        lastProblem = Result.OK;
        candidates.remove(candidate);
        haul = new Haul(candidate.island(), goal, candidate.position(worldPosition, facing(), server.getGameTime()), target);
        phase = Phase.HAULING;
        sound(server, worldPosition, SoundEvents.CROSSBOW_SHOOT, 1, 0.6f);
        sound(server, worldPosition, SoundEvents.CHAIN_PLACE, 1, 0.6f);
        setChanged();
        sync();
        return Result.OK;
    }

    private static Result checkSpace(ServerLevel server, IslandTemplate template, BlockPos center) {
        if (server.isOutsideBuildHeight(center.getY() + template.minY - 1) || server.isOutsideBuildHeight(center.getY() + template.maxY + 1)) {
            return Result.NO_SPACE;
        }
        int occupied = 0;
        for (IslandTemplate.Cell cell : template.buildOrder()) {
            BlockPos pos = center.offset(cell.pos());
            if (!server.isLoaded(pos)) {
                return Result.UNLOADED;
            }
            occupied += server.getBlockState(pos).isAir() ? 0 : 1;
        }
        return occupied > template.blocks.size() * MAX_OCCUPIED ? Result.NO_SPACE : Result.OK;
    }

    private void pull(ServerLevel server) {
        if (haul == null) {
            phase = Phase.READY;
            return;
        }
        haul.age++;
        if (haul.shooting()) {
            return;
        }
        if (haul.age == FangMath.SHOOT_TICKS) {
            sound(server, worldPosition, SoundEvents.TRIDENT_HIT_GROUND, 1, 0.7f);
            sync();
        }
        int motors = upgrades(UpgradeType.MOTOR);
        long cost = Math.round(FangMath.pullEnergy(haul.island.size(), motors) * FangConfig.ENERGY.get());
        powered = energy >= cost;
        if (powered) {
            energy -= cost;
        }
        speed = FangMath.pullSpeed(haul.island.size(), tier(), motors, powered) * FangConfig.SPEED.get();
        haul.progress += speed;
        setChanged();
        if (haul.age % 24 == 0) {
            sound(server, worldPosition, SoundEvents.CHAIN_STEP, 0.7f, 0.7f);
        }
        if (haul.progress >= 1) {
            arrive(server);
        }
    }

    private void arrive(ServerLevel server) {
        Haul arrived = Objects.requireNonNull(haul);
        Logbook.of(server.getServer()).caught(server.getServer(), arrived.island.kind());
        award(server, "first_catch");
        if (arrived.goal == Haul.Goal.DOCK && docked == null) {
            docked = new Docked(arrived.island.kind(), arrived.island.seed(), arrived.island.heartSlot(),
                    arrived.target, facing().getOpposite(), arrived.island.rarity(), arrived.island.mass());
            startBuild(arrived.island.size());
        } else {
            haul = null;
            phase = Phase.READY;
            Vec3 where = Vec3.atCenterOf(arrived.target);
            server.sendParticles(ParticleTypes.CLOUD, where.x, where.y, where.z, 120, arrived.island.radius() * 0.5, 2, arrived.island.radius() * 0.5, 0.05);
            level.blockEvent(worldPosition, getBlockState().getBlock(), LANDED_EVENT, 0);
            if (arrived.goal == Haul.Goal.MERGE && docked != null && docked.kind == arrived.island.kind()) {
                merge(server, arrived.island);
            } else {
                salvage(server, arrived.island);
            }
        }
        sync();
    }

    private void merge(ServerLevel server, Island island) {
        Docked home = Objects.requireNonNull(docked);
        int before = home.level();
        home.mass += island.mass() * (1 + upgrades(UpgradeType.HOOKS));
        if (island.rarity().ordinal() > home.rarity.ordinal()) {
            home.rarity = island.rarity();
        }
        if (home.level() > before) {
            sound(server, home.center, SoundEvents.PLAYER_LEVELUP, 2, 0.6f);
        }
        if (home.level() >= 3) {
            award(server, "merged");
        }
        if (home.level() >= 8) {
            award(server, "continent");
        }
        sound(server, home.center, SoundEvents.MACE_SMASH_GROUND_HEAVY, 3, 0.6f);
        growIfPossible(server);
        setChanged();
    }

    /**
     * Zerlegt eine Insel sofort, ohne sie aufzubauen: Baumaterial, halbe Schätze und Splitter.
     * Erze und wertvolle Blöcke gibt es nur auf angedockten Inseln, sonst wäre der Steuermann das beste Bergwerk.
     */
    private void salvage(ServerLevel server, Island island) {
        IslandTemplate template = IslandTemplate.of(island, 0, Direction.NORTH);
        long times = 1 + upgrades(UpgradeType.HOOKS);
        store(ModContent.SHARD.toStack(), FangMath.shards(island.size(), island.rarity().ordinal()) * times);
        template.materials().forEach((item, count) -> {
            ItemStack stack = new ItemStack(item);
            if (!stack.is(Tags.Items.ORES) && !stack.is(Tags.Items.STORAGE_BLOCKS)) {
                store(stack, count);
            }
        });
        long scrapped = 0;
        for (int i = 0; i < (template.chests.size() + 1) / 2; i++) {
            for (ItemStack stack : lootTable(server, island.kind(), template.chests.get(i).big())) {
                // Verzauberte und beschädigte Einzelstücke würden mit der Zeit jeden Platz im Lager belegen.
                if (stack.getComponentsPatch().isEmpty()) {
                    store(stack, stack.getCount());
                } else {
                    scrapped++;
                }
            }
        }
        store(ModContent.SHARD.toStack(), scrapped);
        sound(server, worldPosition, SoundEvents.DEEPSLATE_BREAK, 2, 0.6f);
        setChanged();
    }

    private List<ItemStack> lootTable(ServerLevel server, IslandKind kind, boolean big) {
        LootTable table = server.getServer().reloadableRegistries().getLootTable(lootKey(kind, big));
        return table.getRandomItems(new LootParams.Builder(server).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition))
                .create(LootContextParamSets.CHEST));
    }

    public static ResourceKey<LootTable> lootKey(IslandKind kind, boolean big) {
        return ResourceKey.create(Registries.LOOT_TABLE, Inselfang.id("chests/" + kind.id() + (big ? "_big" : "")));
    }

    private void store(ItemStack stack, long amount) {
        if (!stack.isEmpty() && amount > 0) {
            store.add(stack, amount, FangMath.storeLimit(tier()));
        }
    }

    // ---------------------------------------------------------------- Aufbauen, Wachsen, Abbauen

    private void startBuild(int size) {
        buildSize = size;
        workIndex = 0;
        phase = Phase.BUILDING;
        setChanged();
    }

    private void growIfPossible(ServerLevel server) {
        if (docked == null || phase != Phase.READY || docked.builtSize == 0) {
            return;
        }
        int size = FangMath.size(docked.mass, tier());
        if (size <= docked.builtSize || blockedSize == size && server.getGameTime() % 1200 >= 100) {
            return;
        }
        IslandTemplate next = docked.template(size);
        IslandTemplate now = docked.template(docked.builtSize);
        int fresh = 0;
        int foreign = 0;
        for (IslandTemplate.Cell cell : next.buildOrder()) {
            BlockPos pos = docked.center.offset(cell.pos());
            if (!server.isLoaded(pos)) {
                return;
            }
            if (!now.blocks.containsKey(cell.pos().asLong())) {
                fresh++;
                foreign += server.isOutsideBuildHeight(pos) || !server.getBlockState(pos).isAir() ? 1 : 0;
            }
        }
        if (foreign > fresh * 0.25) {
            blockedSize = size;
            lastProblem = Result.NO_SPACE;
            return;
        }
        lastProblem = Result.OK;
        startBuild(size);
        sync();
    }

    private void build(ServerLevel server) {
        if (docked == null) {
            phase = Phase.READY;
            return;
        }
        IslandTemplate template = docked.template(buildSize);
        IslandTemplate old = docked.builtSize == 0 ? null : docked.template(docked.builtSize);
        List<IslandTemplate.Cell> order = template.buildOrder();
        // Beim Wachsen darf man zusehen, eine ankommende Insel steht dagegen sofort.
        int budget = old == null ? FangConfig.BLOCKS_PER_TICK.get() * 2 : Math.max(20, Math.min(FangConfig.BLOCKS_PER_TICK.get(), order.size() / 60));
        for (int i = 0; i < budget && workIndex < order.size(); i++) {
            IslandTemplate.Cell cell = order.get(workIndex);
            BlockPos pos = docked.center.offset(cell.pos());
            if (!server.isLoaded(pos)) {
                return;
            }
            workIndex++;
            BlockState there = server.getBlockState(pos);
            BlockState before = old == null ? null : old.blocks.get(cell.pos().asLong());
            // Nur Luft und unveränderte eigene Blöcke anfassen. Gebautes und Geerntetes bleibt, wie es ist.
            boolean mine = before != null && there.is(before.getBlock()) && !there.hasBlockEntity();
            if (before != null ? mine && before != cell.state() && !cell.state().is(before.getBlock()) : there.isAir()) {
                server.setBlock(pos, cell.state(), QUIET);
                if (old != null && i % 24 == 0) {
                    server.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2, 0.4, 0.4, 0.4, 0.02);
                }
            } else if (before == null) {
                budget += 1;
            }
        }
        if (old != null && server.getGameTime() % 6 == 0) {
            sound(server, docked.center, SoundEvents.ROOTED_DIRT_PLACE, 2, 0.6f);
        }
        if (workIndex >= order.size()) {
            finishBuild(server, template, old);
        }
        setChanged();
    }

    private void finishBuild(ServerLevel server, IslandTemplate template, @Nullable IslandTemplate old) {
        Docked home = Objects.requireNonNull(docked);
        if (old != null) {
            // Was es in der größeren Fassung nicht mehr gibt, etwa hängende Zapfen am alten Rand.
            old.blocks.long2ObjectEntrySet().forEach(e -> {
                BlockPos pos = home.center.offset(BlockPos.of(e.getLongKey()));
                if (!template.blocks.containsKey(e.getLongKey()) && server.getBlockState(pos).is(e.getValue().getBlock()) && !server.getBlockState(pos).hasBlockEntity()) {
                    server.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIET);
                }
            });
        }
        for (IslandTemplate.Chest chest : template.chests) {
            BlockPos pos = home.center.offset(chest.pos());
            boolean fresh = old == null || old.chests.stream().noneMatch(c -> c.pos().equals(chest.pos()));
            if (fresh && server.getBlockEntity(pos) instanceof BarrelBlockEntity barrel) {
                barrel.setLootTable(lootKey(home.kind, chest.big()), server.random.nextLong());
            }
        }
        int spawned = old == null ? 0 : old.spawns.size();
        for (int i = spawned; i < template.spawns.size(); i++) {
            spawn(server, home, template.spawns.get(i));
        }
        // Das Herz kann beim Wachsen an eine neue Stelle rücken.
        BlockPos heart = home.center.offset(template.heart);
        if (home.claimed && server.getBlockState(heart).is(ModContent.HEART.get())) {
            server.setBlock(heart, server.getBlockState(heart).setValue(HeartBlock.CLAIMED, true), QUIET);
        }
        home.builtSize = buildSize;
        haul = null;
        phase = Phase.READY;
        level.blockEvent(worldPosition, getBlockState().getBlock(), LANDED_EVENT, 1);
        sound(server, home.center, SoundEvents.GENERIC_EXPLODE.value(), 1.5f, 0.5f);
        sound(server, worldPosition, SoundEvents.CHAIN_BREAK, 1.5f, 0.6f);
        sync();
    }

    private static void spawn(ServerLevel server, Docked home, IslandTemplate.Spawn spawn) {
        if (spawn.guard() && (!FangConfig.GUARDS.get() || server.getDifficulty() == Difficulty.PEACEFUL)) {
            return;
        }
        BlockPos pos = home.center.offset(spawn.pos());
        Entity entity = spawn.type().create(server);
        if (entity == null) {
            return;
        }
        entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, server.random.nextFloat() * 360, 0);
        if (entity instanceof Mob mob) {
            mob.finalizeSpawn(server, server.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
            mob.setPersistenceRequired();
            if (mob instanceof AgeableMob ageable && !spawn.guard()) {
                ageable.setAge(0);
            }
        }
        entity.addTag(spawn.guard() ? TAG_GUARD : TAG_ANIMAL);
        server.addFreshEntity(entity);
    }

    /** Löst eine angedockte Insel auf. Selbst gebaute Blöcke bleiben stehen. */
    public Result release() {
        if (docked == null || phase != Phase.READY || !(level instanceof ServerLevel server)) {
            return Result.BUSY;
        }
        IslandTemplate template = docked.template(docked.builtSize);
        AABB area = new AABB(Vec3.atLowerCornerOf(docked.center.offset(-34, template.minY - 2, -34)), Vec3.atLowerCornerOf(docked.center.offset(35, template.maxY + 6, 35)));
        Vec3 home = arrivalAtWinch();
        for (Entity entity : server.getEntities((Entity) null, area, e -> e.getTags().contains(TAG_ANIMAL) || e.getTags().contains(TAG_GUARD))) {
            if (entity.getTags().contains(TAG_GUARD)) {
                entity.discard();
            } else {
                // Die Tiere ziehen auf die eigene Insel um.
                entity.teleportTo(home.x, home.y, home.z);
            }
        }
        for (ServerPlayer player : server.getEntitiesOfClass(ServerPlayer.class, area)) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400));
        }
        workIndex = 0;
        salvaged.clear();
        phase = Phase.REMOVING;
        setChanged();
        sync();
        return Result.OK;
    }

    private void remove(ServerLevel server) {
        if (docked == null) {
            phase = Phase.READY;
            return;
        }
        List<IslandTemplate.Cell> order = docked.template(docked.builtSize).buildOrder();
        int budget = Math.max(20, Math.min(FangConfig.BLOCKS_PER_TICK.get(), order.size() / 50));
        for (int i = 0; i < budget && workIndex < order.size(); i++) {
            IslandTemplate.Cell cell = order.get(order.size() - 1 - workIndex);
            BlockPos pos = docked.center.offset(cell.pos());
            if (!server.isLoaded(pos)) {
                return;
            }
            workIndex++;
            BlockState there = server.getBlockState(pos);
            if (!there.is(cell.state().getBlock())) {
                continue;
            }
            BlockEntity entity = server.getBlockEntity(pos);
            if (entity instanceof Container container) {
                if (entity instanceof BarrelBlockEntity barrel) {
                    barrel.unpackLootTable(null);
                }
                for (int slot = 0; slot < container.getContainerSize(); slot++) {
                    store(container.getItem(slot), container.getItem(slot).getCount());
                }
                Clearable.tryClear(entity);
            }
            Item item = IslandTemplate.material(cell.state());
            if (item != Items.AIR) {
                salvaged.merge(item, 1L, Long::sum);
            }
            server.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIET);
            if (i % 10 == 0) {
                server.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1, 0.3, 0.3, 0.3, 0.02);
            }
        }
        if (server.getGameTime() % 5 == 0) {
            sound(server, docked.center, SoundEvents.DEEPSLATE_BREAK, 2, 0.6f);
        }
        if (workIndex >= order.size()) {
            salvaged.forEach((item, count) -> store(new ItemStack(item), count));
            salvaged.clear();
            store(ModContent.SHARD.toStack(), docked.mass * (1 + docked.rarity.ordinal()));
            docked = null;
            fluidAmount = 0;
            phase = Phase.READY;
            sync();
        }
        setChanged();
    }

    // ---------------------------------------------------------------- Ertrag und Entdeckungen

    private void harvest(ServerLevel server) {
        Docked home = Objects.requireNonNull(docked);
        if (!home.claimed) {
            yieldRate = 0;
            return;
        }
        Set<IslandKind> kinds = EnumSet.noneOf(IslandKind.class);
        for (WinchBlockEntity other : WinchIndex.all(server)) {
            if (other.docked != null && other.docked.claimed && other.docked.builtSize > 0 && other.worldPosition.closerThan(worldPosition, 128)) {
                kinds.add(other.docked.kind);
            }
        }
        kinds.remove(home.kind);
        otherKinds = kinds.size();
        if (otherKinds >= 4) {
            award(server, "archipelago");
        }
        IslandYields.Yields yields = IslandYields.INSTANCE.of(home.kind);
        double research = Logbook.of(server.getServer()).complete(home.kind) ? 1.25 : 1;
        yieldRate = FangMath.yieldPerMinute(home.mass, home.rarity.yield, upgrades(UpgradeType.HARVEST), otherKinds, research) * FangConfig.YIELD.get();
        double total = yields.totalWeight(home.level());
        for (IslandYields.Yield yield : yields.items()) {
            if (yield.level() <= home.level() && total > 0) {
                // Bruchteile werden ausgelost, im Mittel stimmt die Menge genau.
                double amount = yieldRate / 60 * yield.weight() / total;
                store(new ItemStack(yield.item()), (long) (amount + server.random.nextDouble()));
            }
        }
        if (yields.fluid() != Fluids.EMPTY) {
            if (fluid != yields.fluid()) {
                fluid = yields.fluid();
                fluidAmount = 0;
            }
            fluidAmount = Math.min(FangMath.tankCapacity(tier()), fluidAmount + FangMath.fluidPerSecond(home.mass, upgrades(UpgradeType.HARVEST)));
            pushFluid(server);
        }
        setChanged();
    }

    private void discover(ServerLevel server) {
        Docked home = Objects.requireNonNull(docked);
        IslandTemplate template = home.template(home.builtSize);
        for (ServerPlayer player : server.players()) {
            if (player.isSpectator()) {
                continue;
            }
            for (IslandTemplate.Site site : template.sites) {
                if (site.landmark() != IslandTemplate.Site.NO_LANDMARK && player.position().closerThan(Vec3.atCenterOf(home.center.offset(site.pos())).add(0, 2, 0), SITE_RADIUS)) {
                    Logbook book = Logbook.of(server.getServer());
                    if (book.discover(server.getServer(), home.kind, site.landmark())) {
                        int reward = 4 * home.kind.tier * (home.kind.landmarks.get(site.landmark()).big() ? 2 : 1);
                        player.getInventory().placeItemBackInInventory(ModContent.SHARD.toStack(reward));
                        player.giveExperiencePoints(10 * reward);
                        player.displayClientMessage(Component.translatable("message.inselfang.discovered", home.kind.landmarkName(site.landmark()),
                                book.found(), Logbook.TOTAL), false);
                        sound(server, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.6f, 1.2f);
                        if (book.found() == Logbook.TOTAL) {
                            award(server, "explorer");
                        }
                    }
                }
            }
        }
    }

    /** Wer das Herz berührt, macht die Insel zu einem Teil seines Archipels. */
    public boolean claim(ServerLevel server, @Nullable Player player) {
        if (docked == null || docked.claimed || docked.builtSize == 0) {
            return false;
        }
        docked.claimed = true;
        BlockPos heart = Objects.requireNonNull(heartPos());
        BlockState state = server.getBlockState(heart);
        if (state.is(ModContent.HEART.get())) {
            server.setBlock(heart, state.setValue(HeartBlock.CLAIMED, true), Block.UPDATE_ALL);
        }
        long reward = FangMath.shards(docked.builtSize, docked.rarity.ordinal()) * 2;
        if (player == null) {
            store(ModContent.SHARD.toStack(), reward);
        } else {
            for (long left = reward; left > 0; left -= 64) {
                player.getInventory().placeItemBackInInventory(ModContent.SHARD.toStack((int) Math.min(64, left)));
            }
            player.giveExperiencePoints((int) Math.min(5000, 20 * reward));
            player.displayClientMessage(Component.translatable("message.inselfang.claimed", docked.kind.title()), false);
        }
        server.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, heart.getX() + 0.5, heart.getY() + 0.7, heart.getZ() + 0.5, 90, 0.4, 0.6, 0.4, 0.4);
        server.sendParticles(ParticleTypes.END_ROD, heart.getX() + 0.5, heart.getY() + 4, heart.getZ() + 0.5, 60, 0.1, 3, 0.1, 0.03);
        sound(server, heart, SoundEvents.BEACON_ACTIVATE, 2, 1.2f);
        sound(server, heart, SoundEvents.AMETHYST_BLOCK_CHIME, 2, 0.8f);
        award(server, "claimed");
        if (docked.kind.tier >= 4) {
            award(server, docked.kind.id());
        }
        setChanged();
        sync();
        return true;
    }

    private void award(ServerLevel server, String name) {
        var advancement = server.getServer().getAdvancements().get(Inselfang.id(name));
        if (advancement == null) {
            return;
        }
        for (ServerPlayer player : server.players()) {
            if (player.blockPosition().closerThan(worldPosition, 160)) {
                player.getAdvancements().award(advancement, "done");
            }
        }
    }

    // ---------------------------------------------------------------- Ausgabe

    private void pushStore(ServerLevel server) {
        for (Direction direction : Direction.values()) {
            if (direction == Direction.UP) {
                continue;
            }
            int index = direction.ordinal();
            if (neighbours[index] == null) {
                neighbours[index] = BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, server, worldPosition.relative(direction), direction.getOpposite());
            }
            IItemHandler target = neighbours[index].getCapability();
            if (target == null || server.getBlockEntity(worldPosition.relative(direction)) instanceof WinchBlockEntity) {
                continue;
            }
            int budget = PUSH_STACKS;
            for (Store.Entry entry : List.copyOf(store.entries())) {
                while (budget > 0 && entry.count() > 0) {
                    ItemStack offered = store.take(entry, Long.MAX_VALUE, true);
                    int moved = offered.getCount() - ItemHandlerHelper.insertItemStacked(target, offered, false).getCount();
                    if (moved <= 0) {
                        break;
                    }
                    store.take(entry, moved, false);
                    budget--;
                }
            }
        }
    }

    private void pushFluid(ServerLevel server) {
        if (!autoOutput || fluidAmount <= 0) {
            return;
        }
        for (Direction direction : Direction.values()) {
            IFluidHandler target = direction == Direction.UP ? null
                    : server.getCapability(Capabilities.FluidHandler.BLOCK, worldPosition.relative(direction), direction.getOpposite());
            if (target != null && fluidAmount > 0) {
                fluidAmount -= target.fill(new FluidStack(fluid, (int) Math.min(Integer.MAX_VALUE, fluidAmount)), IFluidHandler.FluidAction.EXECUTE);
            }
        }
    }

    private static void sound(ServerLevel server, BlockPos pos, SoundEvent sound, float volume, float pitch) {
        server.playSound(null, pos, sound, SoundSource.BLOCKS, volume, pitch);
    }

    // ---------------------------------------------------------------- Seilfahrt

    /** Steht hier jemand, der zur Insel will? */
    public boolean rideOut(Player player) {
        BlockPos anchor = anchorPos();
        if (docked == null || anchor == null || docked.builtSize == 0 || phase == Phase.REMOVING || level == null) {
            return false;
        }
        Vec3 exit = Vec3.atBottomCenterOf(anchor.relative(docked.front.getOpposite()));
        return ChainRide.start(level, player, chainStart(), chainEnd(anchor), exit);
    }

    public boolean rideHome(Player player) {
        BlockPos anchor = anchorPos();
        return anchor != null && level != null && ChainRide.start(level, player, chainEnd(anchor), chainStart(), arrivalAtWinch());
    }

    private Vec3 arrivalAtWinch() {
        BlockPos behind = worldPosition.relative(facing().getOpposite());
        boolean free = level != null && level.getBlockState(behind).getCollisionShape(level, behind).isEmpty()
                && level.getBlockState(behind.above()).getCollisionShape(level, behind.above()).isEmpty()
                && !level.getBlockState(behind.below()).getCollisionShape(level, behind.below()).isEmpty();
        return free ? Vec3.atBottomCenterOf(behind) : Vec3.atBottomCenterOf(worldPosition).add(0, 1.6, 0);
    }

    public Vec3 chainStart() {
        Direction facing = facing();
        return Vec3.atBottomCenterOf(worldPosition).add(facing.getStepX() * 0.35, 1.22, facing.getStepZ() * 0.35);
    }

    public static Vec3 chainEnd(BlockPos anchor) {
        return Vec3.atBottomCenterOf(anchor).add(0, 0.72, 0);
    }

    // ---------------------------------------------------------------- Spielerseite

    public void clientTick() {
        if (level == null) {
            return;
        }
        lastShownProgress = shownProgress;
        lastDrumAngle = drumAngle;
        if (haul != null) {
            haul.age++;
            if (haul.shooting()) {
                drumAngle -= 38;
            } else {
                shownProgress = Math.min(1, shownProgress + speed + (haul.progress - shownProgress) * 0.05);
                haul.progress = Math.min(1, haul.progress + speed);
                drumAngle += Math.min(30, 4 + speed * 2500);
            }
        }
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id != LANDED_EVENT) {
            return super.triggerEvent(id, param);
        }
        if (level != null && level.isClientSide) {
            builtTime = level.getGameTime();
        }
        return true;
    }

    public double shownProgress(float partialTick) {
        return lastShownProgress + (shownProgress - lastShownProgress) * partialTick;
    }

    public double drumAngle(float partialTick) {
        return lastDrumAngle + (drumAngle - lastDrumAngle) * partialTick;
    }

    /** Die gezeichnete Insel bleibt noch kurz stehen, bis die echten Blöcke zu sehen sind. */
    @Nullable
    public Haul shownHaul() {
        if (haul != null) {
            return haul;
        }
        return landing != null && level != null && level.getGameTime() - builtTime < 12 ? landing : null;
    }

    // ---------------------------------------------------------------- Werte

    public Direction facing() {
        return getBlockState().hasProperty(WinchBlock.FACING) ? getBlockState().getValue(WinchBlock.FACING) : Direction.NORTH;
    }

    /** Mitte des Liegeplatzes auf Höhe des Bodens unter der Winde. */
    public BlockPos berth() {
        Direction facing = facing();
        return worldPosition.relative(facing, distance).relative(facing.getClockWise(), side).above(height - 1);
    }

    @Nullable
    public BlockPos heartPos() {
        return docked == null || docked.builtSize == 0 ? null : docked.center.offset(docked.template(docked.builtSize).heart);
    }

    @Nullable
    public BlockPos anchorPos() {
        return docked == null || docked.builtSize == 0 ? null : docked.center.offset(docked.template(docked.builtSize).anchor);
    }

    public int tier() {
        return items.getStackInSlot(UpgradeType.DRUM.ordinal()).getItem() instanceof UpgradeItem drum ? drum.tier : 1;
    }

    public int upgrades(UpgradeType type) {
        return Math.min(type.max, items.getStackInSlot(type.ordinal()).getCount());
    }

    public Phase phase() {
        return phase;
    }

    public Result lastProblem() {
        return lastProblem;
    }

    public List<Candidate> candidates() {
        return candidates;
    }

    @Nullable
    public Haul haul() {
        return haul;
    }

    @Nullable
    public Docked docked() {
        return docked;
    }

    public long energy() {
        return energy;
    }

    public long energyCapacity() {
        return FangMath.energyCapacity(tier());
    }

    public void setEnergy(long value) {
        energy = Math.clamp(value, 0, energyCapacity());
        setChanged();
    }

    public boolean powered() {
        return powered;
    }

    public double speed() {
        return speed;
    }

    public double yieldRate() {
        return yieldRate;
    }

    public int otherKinds() {
        return otherKinds;
    }

    public Fluid fluid() {
        return fluid;
    }

    public long fluidAmount() {
        return fluidAmount;
    }

    public boolean autoOutput() {
        return autoOutput;
    }

    public void toggleAutoOutput() {
        autoOutput = !autoOutput;
        setChanged();
    }

    public Auto auto() {
        return auto;
    }

    public void nextAuto() {
        auto = Auto.values()[(auto.ordinal() + 1) % Auto.values().length];
        setChanged();
    }

    public boolean showBerth() {
        return showBerth;
    }

    public void toggleBerth() {
        showBerth = !showBerth;
        setChanged();
        sync();
    }

    public int distance() {
        return distance;
    }

    public int side() {
        return side;
    }

    public int height() {
        return height;
    }

    public void moveBerth(int newDistance, int newSide, int newHeight) {
        distance = Math.clamp(newDistance, MIN_DISTANCE, MAX_DISTANCE);
        side = Math.clamp(newSide, -MAX_OFFSET, MAX_OFFSET);
        height = Math.clamp(newHeight, -MAX_OFFSET, MAX_OFFSET);
        lastProblem = Result.OK;
        setChanged();
        sync();
    }

    public ItemStackHandler items() {
        return items;
    }

    public Store store() {
        return store;
    }

    public IItemHandler automationItems(@Nullable Direction direction) {
        return direction == Direction.UP ? lureInput : storeOutput;
    }

    public IEnergyStorage energyInput() {
        return energyInput;
    }

    public IFluidHandler fluidOutput() {
        return fluidOutput;
    }

    int signal() {
        return switch (phase) {
            case READY -> docked == null ? 0 : 1;
            case HAULING -> haul == null ? 0 : 2 + (int) (haul.progress * 13);
            default -> 15;
        };
    }

    /** Ersetzt den Himmel durch eine bestimmte Insel. Für Tests und den Befehl. */
    public int offer(Island island, float angle, float far, float high) {
        Candidate candidate = new Candidate(nextCandidate++, island, angle, 10, far, high, level == null ? 0 : level.getGameTime() - 100, FangMath.DRIFT_TICKS);
        candidates.addFirst(candidate);
        sync();
        return candidate.id();
    }

    /** Bringt die Insel am Haken sofort ans Ziel. */
    public void finishHaul() {
        if (haul != null) {
            haul.age = Math.max(haul.age, FangMath.SHOOT_TICKS);
            haul.progress = 1;
        }
    }

    boolean isEmpty() {
        for (int i = 0; i < SLOTS; i++) {
            if (!items.getStackInSlot(i).isEmpty()) {
                return false;
            }
        }
        return energy == 0 && docked == null && store.isEmpty();
    }

    // ---------------------------------------------------------------- Bedienung von Hand

    private boolean isBetterDrum(ItemStack stack) {
        return stack.getItem() instanceof UpgradeItem upgrade && upgrade.type == UpgradeType.DRUM && upgrade.tier > tier();
    }

    /** Passt der Gegenstand per Rechtsklick direkt hinein? Sonst öffnet sich das Menü. */
    public boolean accepts(ItemStack stack) {
        return isBetterDrum(stack) || stack.getItem() instanceof UpgradeItem
                && ItemHandlerHelper.insertItem(items, stack, true).getCount() < stack.getCount();
    }

    public ItemStack insertByHand(ItemStack stack) {
        if (isBetterDrum(stack)) {
            ItemStack old = items.getStackInSlot(UpgradeType.DRUM.ordinal());
            items.setStackInSlot(UpgradeType.DRUM.ordinal(), stack.copyWithCount(1));
            if (!old.isEmpty() && level != null) {
                Block.popResource(level, worldPosition.above(), old);
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }
        return ItemHandlerHelper.insertItem(items, stack, false);
    }

    // ---------------------------------------------------------------- Menü, Speichern, Abgleich

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        sync();
        return new WinchMenu(id, inventory, this);
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(worldPosition);
    }

    private void syncIfNeeded(ServerLevel server) {
        boolean watched = false;
        for (ServerPlayer player : server.players()) {
            if (player.containerMenu instanceof WinchMenu menu && menu.winch == this) {
                watched = true;
                if (menu.sentStoreVersion != store.version()) {
                    menu.sentStoreVersion = store.version();
                    PacketDistributor.sendToPlayer(player, StorePayload.of(menu.containerId, store));
                }
            }
        }
        int look = Objects.hash(phase, haul == null ? 0 : (int) (haul.progress * 20), (float) speed, docked == null ? 0 : docked.mass, docked == null || docked.claimed, tier());
        int hash = watched ? Objects.hash(look, energy, yieldRate, otherKinds, fluidAmount, auto, autoOutput, lastProblem, powered) : look;
        if (hash != lastHash) {
            lastHash = hash;
            sync();
        }
        int signal = signal();
        if (signal != comparator) {
            comparator = signal;
            server.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    private void sync() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void saveBasics(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("phase", phase.ordinal());
        tag.putLong("energy", energy);
        tag.putBoolean("auto_output", autoOutput);
        tag.putInt("auto", auto.ordinal());
        tag.putBoolean("show_berth", showBerth);
        tag.putInt("distance", distance);
        tag.putInt("side", side);
        tag.putInt("height", height);
        tag.put("items", items.serializeNBT(registries));
        ListTag sky = new ListTag();
        candidates.forEach(c -> sky.add(c.save()));
        tag.put("sky", sky);
        if (haul != null) {
            tag.put("haul", haul.save());
        }
        if (docked != null) {
            tag.put("docked", docked.save());
        }
        tag.putString("fluid", BuiltInRegistries.FLUID.getKey(fluid).toString());
        tag.putLong("fluid_amount", fluidAmount);
        tag.putLong("home", worldPosition.asLong());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveBasics(tag, registries);
        tag.putInt("next", nextCandidate);
        tag.putInt("work", workIndex);
        tag.putInt("build_size", buildSize);
        tag.put("store", store.save(registries));
        if (level != null) {
            tag.putString("dimension", level.dimension().location().toString());
        }
        ListTag rest = new ListTag();
        salvaged.forEach((item, count) -> {
            CompoundTag entry = new CompoundTag();
            entry.put("item", new ItemStack(item).save(registries));
            entry.putLong("count", count);
            rest.add(entry);
        });
        tag.put("salvaged", rest);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        phase = Phase.values()[Math.clamp(tag.getInt("phase"), 0, Phase.values().length - 1)];
        energy = tag.getLong("energy");
        autoOutput = !tag.contains("auto_output") || tag.getBoolean("auto_output");
        auto = tag.contains("auto") ? Auto.values()[Math.clamp(tag.getInt("auto"), 0, Auto.values().length - 1)] : Auto.BOTH;
        showBerth = tag.getBoolean("show_berth");
        if (tag.contains("distance")) {
            distance = Math.clamp(tag.getInt("distance"), MIN_DISTANCE, MAX_DISTANCE);
            side = Math.clamp(tag.getInt("side"), -MAX_OFFSET, MAX_OFFSET);
            height = Math.clamp(tag.getInt("height"), -MAX_OFFSET, MAX_OFFSET);
        }
        if (tag.contains("items")) {
            items.deserializeNBT(registries, tag.getCompound("items"));
        }
        candidates.clear();
        tag.getList("sky", Tag.TAG_COMPOUND).forEach(t -> candidates.add(Candidate.load((CompoundTag) t)));
        Haul before = haul;
        haul = tag.contains("haul") ? Haul.load(tag.getCompound("haul")) : null;
        if (haul == null && before != null) {
            landing = before;
            builtTime = level == null ? builtTime : level.getGameTime();
        } else if (haul != null && (before == null || before.island.seed() != haul.island.seed())) {
            shownProgress = haul.progress;
            lastShownProgress = shownProgress;
        }
        docked = tag.contains("docked") ? Docked.load(tag.getCompound("docked")) : null;
        fluid = BuiltInRegistries.FLUID.get(ResourceLocation.parse(
                tag.contains("fluid") ? tag.getString("fluid") : "minecraft:empty"));
        fluidAmount = tag.getLong("fluid_amount");
        if (tag.contains("store")) {
            nextCandidate = Math.max(1, tag.getInt("next"));
            workIndex = tag.getInt("work");
            buildSize = tag.getInt("build_size");
            store.load(tag.getList("store", Tag.TAG_COMPOUND), registries);
            salvaged.clear();
            tag.getList("salvaged", Tag.TAG_COMPOUND).forEach(t -> ItemStack.parse(registries, ((CompoundTag) t).getCompound("item"))
                    .ifPresent(s -> salvaged.put(s.getItem(), ((CompoundTag) t).getLong("count"))));
        }
        if (tag.contains("speed")) {
            speed = tag.getDouble("speed");
            powered = tag.getBoolean("powered");
            yieldRate = tag.getDouble("yield_rate");
            otherKinds = tag.getInt("other_kinds");
            lastProblem = Result.values()[Math.clamp(tag.getInt("problem"), 0, Result.values().length - 1)];
        }
        if (tag.contains("home") && tag.getLong("home") != worldPosition.asLong()) {
            movedFrom = tag.getString("dimension");
        }
    }

    /** Gesetzt, wenn die Winde aus einem Gegenstand kommt und woanders steht als vorher. */
    @Nullable
    private String movedFrom;

    /** Nach dem Umstellen bleibt die Insel verbunden, solange sie in Reichweite liegt. Eine Insel am Haken treibt davon. */
    void afterPlacement() {
        if (movedFrom == null || level == null) {
            return;
        }
        candidates.clear();
        boolean lost = docked != null && (!level.dimension().location().toString().equals(movedFrom) || !docked.center.closerThan(worldPosition, MAX_REACH));
        if (lost) {
            docked = null;
        }
        if (phase == Phase.HAULING || docked == null) {
            haul = null;
            phase = Phase.READY;
        }
        movedFrom = null;
        setChanged();
        sync();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveBasics(tag, registries);
        tag.putDouble("speed", speed);
        tag.putBoolean("powered", powered);
        tag.putDouble("yield_rate", yieldRate);
        tag.putInt("other_kinds", otherKinds);
        tag.putInt("problem", lastProblem.ordinal());
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
