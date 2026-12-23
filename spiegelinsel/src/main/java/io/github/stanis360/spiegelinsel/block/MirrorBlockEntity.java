package io.github.stanis360.spiegelinsel.block;

import io.github.stanis360.spiegelinsel.MirrorConfig;
import io.github.stanis360.spiegelinsel.ModContent;
import io.github.stanis360.spiegelinsel.item.UpgradeItem;
import io.github.stanis360.spiegelinsel.item.UpgradeType;
import io.github.stanis360.spiegelinsel.logic.MirrorMath;
import io.github.stanis360.spiegelinsel.menu.MirrorMenu;
import io.github.stanis360.spiegelinsel.net.StoreListPayload;
import io.github.stanis360.spiegelinsel.reverse.Kind;
import io.github.stanis360.spiegelinsel.reverse.Reversal;
import io.github.stanis360.spiegelinsel.reverse.ReverseIndex;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Herz der Mod: sieht sich die Insel an und macht mit jeder Maschine darauf das Gegenteil. */
public final class MirrorBlockEntity extends BlockEntity implements MenuProvider {
    public static final int HAND_SLOT = UpgradeType.values().length;
    public static final int SLOTS = HAND_SLOT + 1;
    public static final int INPUT_SLOTS = 27;
    public static final int MAX_SHIFT = 24;
    /** Noch nicht vermessen. */
    public static final int NO_PLANE = Integer.MIN_VALUE;

    /** Abstand der Spiegelfläche zum tiefsten Block der Insel. */
    private static final int GAP = 3;
    private static final int SCAN_PAUSE = 40;
    private static final int SYNC_INTERVAL = 10;
    private static final int PUSH_INTERVAL = 5;
    private static final int PUSH_STACKS = 64;
    private static final int SHARDS_PER_CLICK = 16;
    private static final int CATCH_DEPTH = 40;
    private static final int CATCH_MARGIN = 6;
    private static final float CATCH_FALL = 3;

    public enum Status { SCANNING, NO_MACHINE, NEED_SHIMMER, FULL, NO_POWER, WORKING, IDLE }

    private double shimmer;
    private long energy;
    private int returnSetting = MirrorMath.MAX_RETURN_SETTING;
    private boolean autoOutput = true;
    private int shift;
    private double deepGlassProgress;
    /** Bruchteile von Zutaten, die auf das nächste ganze Stück warten. */
    private final Map<Item, Double> leftovers = new HashMap<>();
    private final double[] work = new double[Kind.COUNT];
    private final boolean[] enabled = new boolean[Kind.COUNT];
    /** Was gerade mit dem Gegenstand vor dem Spiegel geschieht. */
    @Nullable
    private Kind action;

    private IslandScan scan;
    private int scanPause;
    private int plane = NO_PLANE;
    private List<List<BlockPos>> machines = emptyMachines();

    private final Kind[] routes = new Kind[INPUT_SLOTS];
    private boolean routesDirty = true;
    private int activeKinds;
    private final long[] lastActive = new long[Kind.COUNT];
    private Status status = Status.SCANNING;
    private double workRate;
    private double energyRate;
    private double shimmerRate;
    private double workDone;
    private double energyUsed;
    private double shimmerMade;
    private int waiting;
    private boolean pushing;
    private int lastSyncHash;
    private int comparator;
    private final Map<UUID, Vec3> footing = new HashMap<>();
    private final MirrorStore store = new MirrorStore(this::setChanged);
    @SuppressWarnings("unchecked")
    private final BlockCapabilityCache<IItemHandler, Direction>[] neighbours = new BlockCapabilityCache[Direction.values().length];

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == HAND_SLOT || stack.getItem() instanceof UpgradeItem upgrade && upgrade.type.ordinal() == slot;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == HAND_SLOT ? 64 : UpgradeType.values()[slot].max;
        }

        @Override
        protected void onContentsChanged(int slot) {
            if (slot == HAND_SLOT && action != null && reversal(getStackInSlot(slot), action) == null) {
                action = null;
            }
            setChanged();
        }
    };

    private final ItemStackHandler input = new ItemStackHandler(INPUT_SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return route(stack) != null;
        }

        @Override
        protected void onContentsChanged(int slot) {
            routesDirty = true;
            setChanged();
        }
    };

    /**
     * Oben geht alles hinein, was sich umkehren lässt. Der Eingang ist vom Ausgabelager getrennt, sonst würde
     * ein ME-Speicherbus Gegenstände aus dem Netz hier einlagern wollen, und sie wären zerlegt.
     */
    private final IItemHandler intake = new IItemHandler() {
        @Override
        public int getSlots() {
            return INPUT_SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            // Während die eigene Ausgabe hinausgeht, darf sie nicht im Kreis zurückkommen.
            return pushing ? stack : input.insertItem(slot, stack, simulate);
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
            return input.isItemValid(slot, stack);
        }
    };

    /** Alle anderen Seiten geben nur Fertiges heraus. */
    private final IItemHandler output = new IItemHandler() {
        @Override
        public int getSlots() {
            return MirrorStore.SLOTS;
        }

        @Nullable
        private MirrorStore.Entry entry(int slot) {
            return slot >= 0 && slot < store.entries().size() ? store.entries().get(slot) : null;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            MirrorStore.Entry entry = entry(slot);
            return entry == null || entry.count() == 0 ? ItemStack.EMPTY : entry.item.copyWithCount((int) Math.min(Integer.MAX_VALUE, entry.count()));
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            MirrorStore.Entry entry = entry(slot);
            return entry == null ? ItemStack.EMPTY : store.take(entry, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return (int) Math.min(Integer.MAX_VALUE, MirrorMath.storeLimit(tier()));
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
            // Bei großen Speichern anteilig, damit andere Mods nicht glauben, es sei schon voll.
            long capacity = energyCapacity();
            long stored = Math.min(energy, capacity);
            return capacity <= Integer.MAX_VALUE ? (int) stored : (int) ((double) stored / capacity * Integer.MAX_VALUE);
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

    public MirrorBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.MIRROR_ENTITY.get(), pos, state);
        Arrays.fill(enabled, true);
        // Sonst würden aus Versehen Vorräte zu Tieren.
        enabled[Kind.BIRTH.ordinal()] = false;
        Arrays.fill(lastActive, Long.MIN_VALUE / 2);
    }

    private static List<List<BlockPos>> emptyMachines() {
        List<List<BlockPos>> lists = new ArrayList<>();
        for (int i = 0; i < Kind.COUNT; i++) {
            lists.add(List.of());
        }
        return lists;
    }

    // ---------------------------------------------------------------- Ablauf

    public void serverTick() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        long time = server.getGameTime();
        lookAround(server);
        status = plane == NO_PLANE ? Status.SCANNING : machines.stream().allMatch(List::isEmpty) ? Status.NO_MACHINE : Status.IDLE;
        if (plane != NO_PLANE) {
            reverseAll(time);
            condense(time);
            catchFalling(server, time);
        }
        if (autoOutput && time % PUSH_INTERVAL == 0) {
            pushing = true;
            try {
                push(server);
            } finally {
                pushing = false;
            }
        }
        if (time % SYNC_INTERVAL == 0) {
            measure(time);
            syncIfNeeded(server);
        }
    }

    private void lookAround(ServerLevel server) {
        if (scanPause > 0) {
            scanPause--;
            return;
        }
        if (scan == null) {
            scan = new IslandScan(worldPosition, tier());
        }
        if (scan.advance(server)) {
            if (!machines.equals(scan.machines())) {
                machines = scan.machines();
                routesDirty = true;
            }
            plane = scan.lowest() - GAP + shift;
            scan = null;
            scanPause = SCAN_PAUSE;
        }
    }

    private void reverseAll(long time) {
        if (routesDirty) {
            updateRoutes();
        }
        for (Kind kind : Kind.values()) {
            int count = machineCount(kind);
            boolean wanted = action == kind || enabled[kind.ordinal()] && Arrays.asList(routes).contains(kind);
            if (count == 0 || kind == Kind.CONDENSE || !wanted) {
                work[kind.ordinal()] = Math.min(work[kind.ordinal()], 1);
                continue;
            }
            double rate = MirrorMath.workPerTick(tier(), count, upgrades(UpgradeType.TEMPO), upgrades(UpgradeType.TWIN)) * MirrorConfig.SPEED.get();
            if (kind == Kind.COPY) {
                rate *= MirrorMath.COPY_SPEED;
            }
            double price = energyPrice();
            boolean powered = energy >= price;
            if (!powered) {
                rate *= MirrorMath.UNPOWERED_SPEED;
                raise(Status.NO_POWER);
            }
            work[kind.ordinal()] = Math.min(work[kind.ordinal()] + rate, Math.max(1, rate * 2));
            int budget = (int) Math.min(Integer.MAX_VALUE, work[kind.ordinal()]);
            if (powered && price > 0) {
                budget = (int) Math.min(budget, energy / price);
            }
            // Auch ohne genug Fortschritt nachsehen, ob überhaupt etwas zu tun ist.
            int done = 0;
            boolean busy = false;
            if (action == kind) {
                int n = apply(items, HAND_SLOT, kind, budget);
                busy = n >= 0;
                done += Math.max(0, n);
            }
            if (enabled[kind.ordinal()]) {
                for (int slot = 0; slot < INPUT_SLOTS; slot++) {
                    if (routes[slot] == kind && (done < budget || !busy)) {
                        int n = apply(input, slot, kind, budget - done);
                        busy |= n >= 0;
                        done += Math.max(0, n);
                    }
                }
            }
            if (busy) {
                lastActive[kind.ordinal()] = time;
                raise(powered ? Status.WORKING : Status.NO_POWER);
            }
            if (done > 0) {
                work[kind.ordinal()] -= done;
                workDone += done;
                if (powered) {
                    spend((long) Math.ceil(done * price));
                }
                setChanged();
            }
        }
    }

    /** Meldet die auffälligste Lage: Fehler vor Arbeit, Arbeit vor Warten. */
    private void raise(Status next) {
        if (next.ordinal() < status.ordinal()) {
            status = next;
        }
    }

    /** Kehrt höchstens so oft um wie erlaubt. Minus eins heißt, dass gerade nichts geht. */
    private int apply(ItemStackHandler from, int slot, Kind kind, int budget) {
        ItemStack stack = from.getStackInSlot(slot);
        Reversal reversal = reversal(stack, kind);
        if (reversal == null || stack.getCount() < reversal.consumed()) {
            return -1;
        }
        if (shimmer < reversal.cost()) {
            raise(Status.NEED_SHIMMER);
            return -1;
        }
        boolean returnsFirst = kind == Kind.UNENCHANT || kind == Kind.UNFORGE || kind == Kind.REPAIR;
        boolean backInPlace = returnsFirst && stack.getCount() == 1;
        List<ItemStack> kept = backInPlace ? reversal.kept().subList(1, reversal.kept().size()) : reversal.kept();
        List<ItemStack> outputs = new ArrayList<>(kept);
        reversal.parts().forEach(part -> outputs.add(part.item()));
        if (!store.hasRoom(outputs, MirrorMath.storeLimit(tier()))) {
            raise(Status.FULL);
            return -1;
        }
        int times = budget;
        if (reversal.consumed() > 0) {
            times = Math.min(times, stack.getCount() / reversal.consumed());
        }
        if (reversal.cost() > 0) {
            times = (int) Math.min(times, shimmer / reversal.cost());
        }
        if (times <= 0) {
            return 0;
        }
        for (ItemStack item : kept) {
            deliver(item, (long) times * item.getCount());
        }
        double yield = returnShare();
        for (Reversal.Part part : reversal.parts()) {
            double amount = times * part.amount() * yield + leftovers.getOrDefault(part.item().getItem(), 0.0);
            // Winzige Rechenfehler sollen kein ganzes Stück kosten.
            long whole = (long) (amount + 1e-6);
            leftovers.put(part.item().getItem(), Math.max(0, amount - whole));
            deliver(part.item(), whole);
        }
        shimmer -= times * reversal.cost();
        gain(times * (Math.max(0, reversal.shimmer()) * MirrorMath.gleamFactor(upgrades(UpgradeType.GLEAM))
                + MirrorMath.shimmerForLoss(reversal.units(), yield, upgrades(UpgradeType.GLEAM))));
        ItemStack rest = backInPlace ? reversal.kept().getFirst().copy() : stack.copyWithCount(stack.getCount() - times * reversal.consumed());
        if (from == items) {
            if (returnsFirst || rest.isEmpty()) {
                action = null;
            }
            if (reversal.consumed() > 0) {
                items.setStackInSlot(slot, rest);
            }
        } else {
            input.setStackInSlot(slot, rest);
            // Das entzauberte Schwert wird gleich weiter zerlegt oder ist fertig.
            updateRoute(slot);
        }
        return times;
    }

    private void deliver(ItemStack item, long amount) {
        if (amount > 0) {
            long discarded = store.add(item, amount, Long.MAX_VALUE);
            gain(discarded * MirrorMath.DISCARD_SHIMMER);
        }
    }

    private void gain(double amount) {
        double made = amount * MirrorConfig.SHIMMER.get();
        if (made <= 0) {
            return;
        }
        shimmer = Math.max(shimmer, Math.min(shimmerCapacity(), shimmer + made));
        shimmerMade += made;
        if (tier() >= MirrorMath.DEEP_GLASS_TIER) {
            deepGlassProgress += made;
            long glass = (long) (deepGlassProgress / MirrorMath.SHIMMER_PER_DEEP_GLASS);
            if (glass > 0) {
                deepGlassProgress -= glass * MirrorMath.SHIMMER_PER_DEEP_GLASS;
                store.addReserved(ModContent.DEEP_GLASS.toStack(), glass, MirrorMath.storeLimit(tier()));
            }
        }
        setChanged();
    }

    private void spend(long amount) {
        energy = Math.max(0, energy - amount);
        energyUsed += amount;
        setChanged();
    }

    private void condense(long time) {
        int rods = machineCount(Kind.CONDENSE);
        if (rods == 0 || !enabled[Kind.CONDENSE.ordinal()] || shimmer >= shimmerCapacity() && tier() < MirrorMath.DEEP_GLASS_TIER) {
            return;
        }
        // Die Hälfte des Speichers bleibt für die anderen Maschinen übrig.
        long available = energy - energyCapacity() / 2;
        long used = Math.min(available, MirrorMath.condensePerTick(tier(), rods, upgrades(UpgradeType.TEMPO), upgrades(UpgradeType.TWIN)));
        if (used <= 0) {
            return;
        }
        spend(used);
        gain(used / MirrorMath.ENERGY_PER_SHIMMER);
        lastActive[Kind.CONDENSE.ordinal()] = time;
        raise(Status.WORKING);
    }

    private void push(ServerLevel server) {
        for (Direction side : Direction.values()) {
            if (side == Direction.UP) {
                continue;
            }
            int index = side.ordinal();
            if (neighbours[index] == null) {
                neighbours[index] = BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, server, worldPosition.relative(side), side.getOpposite());
            }
            IItemHandler target = neighbours[index].getCapability();
            if (target == null || server.getBlockEntity(worldPosition.relative(side)) instanceof MirrorBlockEntity) {
                continue;
            }
            int budget = PUSH_STACKS;
            for (MirrorStore.Entry entry : List.copyOf(store.entries())) {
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

    // ---------------------------------------------------------------- Wege

    @Nullable
    public Reversal reversal(ItemStack stack, Kind kind) {
        return level == null ? null : ReverseIndex.of(level).find(stack, kind);
    }

    /** Welche Maschine übernimmt den Gegenstand aus dem Rohr? */
    @Nullable
    public Kind route(ItemStack stack) {
        for (Kind kind : Kind.ROUTES) {
            if (enabled[kind.ordinal()] && machineCount(kind) > 0 && reversal(stack, kind) != null) {
                return kind;
            }
        }
        return null;
    }

    private void updateRoutes() {
        routesDirty = false;
        for (int slot = 0; slot < INPUT_SLOTS; slot++) {
            updateRoute(slot);
        }
    }

    private void updateRoute(int slot) {
        ItemStack stack = input.getStackInSlot(slot);
        routes[slot] = stack.isEmpty() ? null : route(stack);
        // Fertig, oder die Maschine dazu ist weg.
        if (!stack.isEmpty() && routes[slot] == null && store.hasRoom(List.of(stack), MirrorMath.storeLimit(tier()))) {
            deliver(stack, stack.getCount());
            input.setStackInSlot(slot, ItemStack.EMPTY);
        }
    }

    // ---------------------------------------------------------------- Der Spiegel fängt auf

    private void catchFalling(ServerLevel server, long time) {
        int radius = MirrorMath.radius(tier());
        if (MirrorConfig.CATCH_PLAYERS.get()) {
            for (ServerPlayer player : server.players()) {
                if (!IslandScan.inside(worldPosition, radius + CATCH_MARGIN, player.getBlockX(), player.getBlockZ())) {
                    continue;
                }
                if (player.onGround() && player.getY() > plane) {
                    footing.put(player.getUUID(), player.position());
                } else if (player.getY() < plane && player.getY() > plane - CATCH_DEPTH && player.fallDistance > CATCH_FALL
                        && !player.isShiftKeyDown() && !player.isFallFlying() && !player.getAbilities().flying && !player.isSpectator() && !player.isPassenger()) {
                    throwBack(server, player);
                }
            }
        }
        if (MirrorConfig.CATCH_ITEMS.get() && time % 2 == 0) {
            Vec3 center = Vec3.atCenterOf(worldPosition);
            AABB below = new AABB(center.x - radius, plane - 8, center.z - radius, center.x + radius, plane, center.z + radius);
            for (ItemEntity item : server.getEntitiesOfClass(ItemEntity.class, below,
                    e -> e.isAlive() && IslandScan.inside(worldPosition, radius, e.getBlockX(), e.getBlockZ()))) {
                ItemStack stack = item.getItem();
                if (store.hasRoom(List.of(stack), MirrorMath.storeLimit(tier()))) {
                    server.sendParticles(ParticleTypes.END_ROD, item.getX(), plane, item.getZ(), 6, 0.2, 0, 0.2, 0.04);
                    deliver(stack, stack.getCount());
                    item.discard();
                }
            }
        }
    }

    private void throwBack(ServerLevel server, ServerPlayer player) {
        Vec3 target = footing.get(player.getUUID());
        if (target == null || !isStandable(server, BlockPos.containing(target.x, target.y + 0.01, target.z))) {
            target = safeSpot(server, worldPosition);
        }
        if (target == null) {
            return;
        }
        server.sendParticles(ParticleTypes.END_ROD, player.getX(), plane, player.getZ(), 60, 0.6, 0.1, 0.6, 0.15);
        player.teleportTo(target.x, target.y, target.z);
        player.resetFallDistance();
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        server.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1, 0.8f);
        player.displayClientMessage(Component.translatable("message.spiegelinsel.caught"), true);
    }

    private static boolean isStandable(Level level, BlockPos feet) {
        return !level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty()
                && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
                && level.getFluidState(feet).isEmpty() && level.getFluidState(feet.below()).isEmpty();
    }

    /** Nächster Platz über dem Kern, auf dem man stehen kann. */
    @Nullable
    public static Vec3 safeSpot(Level level, BlockPos core) {
        for (int up = 0; up <= IslandScan.ABOVE; up++) {
            for (BlockPos pos : BlockPos.spiralAround(core.above(up), 3, Direction.NORTH, Direction.EAST)) {
                if (isStandable(level, pos)) {
                    return Vec3.atBottomCenterOf(pos);
                }
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- Bedienung

    private boolean isBetterFrame(ItemStack stack) {
        return stack.getItem() instanceof UpgradeItem upgrade && upgrade.type == UpgradeType.FRAME && upgrade.tier > tier();
    }

    /** Passt der Gegenstand per Rechtsklick direkt hinein? Sonst öffnet sich das Menü. */
    public boolean accepts(ItemStack stack) {
        if (stack.is(ModContent.SHARD)) {
            return shimmer + MirrorMath.SHARD_VALUE <= shimmerCapacity();
        }
        return isBetterFrame(stack) || stack.getItem() instanceof UpgradeItem && insertUpgrade(stack, true).getCount() < stack.getCount();
    }

    private ItemStack insertUpgrade(ItemStack stack, boolean simulate) {
        return stack.getItem() instanceof UpgradeItem upgrade ? items.insertItem(upgrade.type.ordinal(), stack, simulate) : stack;
    }

    public ItemStack insertByHand(ItemStack stack) {
        if (stack.is(ModContent.SHARD)) {
            int used = (int) Math.min(stack.getCount(), (shimmerCapacity() - shimmer) / MirrorMath.SHARD_VALUE);
            shimmer += (double) used * MirrorMath.SHARD_VALUE;
            setChanged();
            return stack.copyWithCount(stack.getCount() - used);
        }
        if (isBetterFrame(stack)) {
            // Ein besserer Rahmen tauscht den alten direkt aus.
            ItemStack old = items.getStackInSlot(UpgradeType.FRAME.ordinal());
            items.setStackInSlot(UpgradeType.FRAME.ordinal(), stack.copyWithCount(1));
            if (!old.isEmpty() && level != null) {
                Block.popResource(level, worldPosition.above(), old);
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }
        return insertUpgrade(stack, false);
    }

    /** Legt etwas zum Umkehren in den Eingang, wie es auch ein Rohr täte. */
    public ItemStack insertToReverse(ItemStack stack) {
        return ItemHandlerHelper.insertItemStacked(input, stack, false);
    }

    public void takeShards(Player player) {
        int count = (int) Math.min(SHARDS_PER_CLICK, shimmer / MirrorMath.SHARD_VALUE);
        if (count > 0) {
            shimmer -= (double) count * MirrorMath.SHARD_VALUE;
            player.getInventory().placeItemBackInInventory(ModContent.SHARD.toStack(count));
            setChanged();
        }
    }

    public void toggle(Kind kind) {
        enabled[kind.ordinal()] ^= true;
        routesDirty = true;
        setChanged();
    }

    /** Startet eine Umkehrung für den Gegenstand vor dem Spiegel oder hält sie an. */
    public void act(Kind kind) {
        action = action == kind || machineCount(kind) == 0 || reversal(hand(), kind) == null ? null : kind;
        setChanged();
    }

    public void setReturnSetting(int value) {
        returnSetting = Math.clamp(value, 0, MirrorMath.MAX_RETURN_SETTING);
        setChanged();
    }

    public void toggleAutoOutput() {
        autoOutput = !autoOutput;
        setChanged();
    }

    public void shiftPlane(int by) {
        int next = Math.clamp(shift + by, -MAX_SHIFT, MAX_SHIFT);
        if (plane != NO_PLANE) {
            plane += next - shift;
        }
        shift = next;
        setChanged();
    }

    // ---------------------------------------------------------------- Werte

    public int tier() {
        return items.getStackInSlot(UpgradeType.FRAME.ordinal()).getItem() instanceof UpgradeItem frame ? frame.tier : 1;
    }

    public int upgrades(UpgradeType type) {
        return Math.min(type.max, items.getStackInSlot(type.ordinal()).getCount());
    }

    public int machineCount(Kind kind) {
        return Math.min(machines.get(kind.ordinal()).size(), MirrorMath.machineLimit(tier()));
    }

    public List<BlockPos> machinePositions(Kind kind) {
        return machines.get(kind.ordinal());
    }

    public boolean enabled(Kind kind) {
        return enabled[kind.ordinal()];
    }

    public boolean active(Kind kind) {
        return (activeKinds & 1 << kind.ordinal()) != 0;
    }

    @Nullable
    public Kind action() {
        return action;
    }

    public ItemStack hand() {
        return items.getStackInSlot(HAND_SLOT);
    }

    /** Höhe der Spiegelfläche. Ein Block auf Höhe y erscheint darunter gleich weit weg. */
    public int plane() {
        return plane;
    }

    public int shift() {
        return shift;
    }

    public double shimmer() {
        return shimmer;
    }

    public double shimmerCapacity() {
        return MirrorMath.shimmerCapacity(tier());
    }

    /** Setzt den Schimmer direkt, gedacht für Tests. */
    public void setShimmer(double value) {
        shimmer = Math.clamp(value, 0, shimmerCapacity());
        setChanged();
    }

    public long energy() {
        return energy;
    }

    public long energyCapacity() {
        return MirrorMath.energyCapacity(tier());
    }

    /** Setzt den Strom direkt, gedacht für Tests. */
    public void setEnergy(long value) {
        energy = Math.clamp(value, 0, energyCapacity());
        setChanged();
    }

    private double energyPrice() {
        return MirrorMath.energyPerWork(upgrades(UpgradeType.SAVING)) * MirrorConfig.ENERGY.get();
    }

    public int returnSetting() {
        return returnSetting;
    }

    public double returnShare() {
        return MirrorMath.yield(tier(), upgrades(UpgradeType.POLISH), returnSetting);
    }

    public boolean autoOutput() {
        return autoOutput;
    }

    public Status status() {
        return status;
    }

    public double workRate() {
        return workRate;
    }

    public double energyRate() {
        return energyRate;
    }

    public double shimmerRate() {
        return shimmerRate;
    }

    /** So viele Stücke warten noch im Eingang. */
    public int waiting() {
        return waiting;
    }

    public ItemStackHandler items() {
        return items;
    }

    public MirrorStore store() {
        return store;
    }

    public IItemHandler automationItems(@Nullable Direction side) {
        return side == Direction.UP ? intake : output;
    }

    public IEnergyStorage energyInput() {
        return energyInput;
    }

    int fillSignal() {
        return (int) Math.min(15, 15 * shimmer / shimmerCapacity());
    }

    boolean isEmpty() {
        for (int i = 0; i < SLOTS; i++) {
            if (!items.getStackInSlot(i).isEmpty()) {
                return false;
            }
        }
        for (int i = 0; i < INPUT_SLOTS; i++) {
            if (!input.getStackInSlot(i).isEmpty()) {
                return false;
            }
        }
        return shimmer == 0 && energy == 0 && store.isEmpty();
    }

    // ---------------------------------------------------------------- Menü, Speichern, Abgleich

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        sync();
        return new MirrorMenu(id, inventory, this);
    }

    /** Das Menü auf der Spielerseite muss wissen, zu welchem Kern es gehört. */
    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(worldPosition);
    }

    private void measure(long time) {
        workRate = smooth(workRate, workDone);
        energyRate = smooth(energyRate, energyUsed);
        shimmerRate = smooth(shimmerRate, shimmerMade);
        workDone = 0;
        energyUsed = 0;
        shimmerMade = 0;
        waiting = 0;
        for (int i = 0; i < INPUT_SLOTS; i++) {
            waiting += input.getStackInSlot(i).getCount();
        }
        activeKinds = 0;
        for (int i = 0; i < Kind.COUNT; i++) {
            if (time - lastActive[i] < SYNC_INTERVAL * 2) {
                activeKinds |= 1 << i;
            }
        }
    }

    /** Durchschnitt pro Tick über die letzten Sekunden. */
    private static double smooth(double old, double sum) {
        double next = old + (sum / SYNC_INTERVAL - old) * 0.2;
        return next < 1e-4 ? 0 : next;
    }

    private void syncIfNeeded(ServerLevel server) {
        boolean watched = false;
        for (ServerPlayer player : server.players()) {
            if (player.containerMenu instanceof MirrorMenu menu && menu.mirror == this) {
                watched = true;
                if (menu.sentStoreVersion != store.version()) {
                    menu.sentStoreVersion = store.version();
                    PacketDistributor.sendToPlayer(player, StoreListPayload.of(menu.containerId, store));
                }
            }
        }
        int look = Objects.hash(plane, activeKinds, tier(), machines, upgrades(UpgradeType.TWIN));
        int hash = watched
                ? Objects.hash(look, shimmer, energy, returnSetting, autoOutput, shift, status, action, waiting, Arrays.hashCode(enabled),
                        (int) (workRate * 1000), (int) energyRate, (int) (shimmerRate * 1000))
                : look;
        if (hash != lastSyncHash) {
            lastSyncHash = hash;
            sync();
        }
        int signal = fillSignal();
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
        tag.putDouble("shimmer", shimmer);
        tag.putLong("energy", energy);
        tag.putInt("return_setting", returnSetting);
        tag.putBoolean("auto_output", autoOutput);
        tag.putInt("shift", shift);
        int off = 0;
        for (int i = 0; i < Kind.COUNT; i++) {
            off |= enabled[i] ? 0 : 1 << i;
        }
        tag.putInt("disabled", off);
        tag.putInt("action", action == null ? -1 : action.ordinal());
        tag.put("items", items.serializeNBT(registries));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveBasics(tag, registries);
        tag.putDouble("deep_glass", deepGlassProgress);
        tag.put("input", input.serializeNBT(registries));
        tag.put("store", store.save(registries));
        CompoundTag parts = new CompoundTag();
        leftovers.forEach((item, amount) -> {
            if (amount > 0) {
                parts.putDouble(BuiltInRegistries.ITEM.getKey(item).toString(), amount);
            }
        });
        tag.put("leftovers", parts);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        shimmer = tag.getDouble("shimmer");
        energy = tag.getLong("energy");
        returnSetting = tag.contains("return_setting") ? Math.clamp(tag.getInt("return_setting"), 0, MirrorMath.MAX_RETURN_SETTING) : MirrorMath.MAX_RETURN_SETTING;
        autoOutput = !tag.contains("auto_output") || tag.getBoolean("auto_output");
        shift = Math.clamp(tag.getInt("shift"), -MAX_SHIFT, MAX_SHIFT);
        int off = tag.contains("disabled") ? tag.getInt("disabled") : 1 << Kind.BIRTH.ordinal();
        for (int i = 0; i < Kind.COUNT; i++) {
            enabled[i] = (off & 1 << i) == 0;
        }
        items.deserializeNBT(registries, tag.getCompound("items"));
        int saved = tag.contains("action") ? tag.getInt("action") : -1;
        action = saved >= 0 && saved < Kind.COUNT ? Kind.values()[saved] : null;
        if (tag.contains("store")) {
            deepGlassProgress = tag.getDouble("deep_glass");
            input.deserializeNBT(registries, tag.getCompound("input"));
            store.load(tag.getList("store", Tag.TAG_COMPOUND), registries);
            leftovers.clear();
            CompoundTag parts = tag.getCompound("leftovers");
            for (String key : parts.getAllKeys()) {
                BuiltInRegistries.ITEM.getOptional(ResourceLocation.tryParse(key)).ifPresent(item -> leftovers.put(item, parts.getDouble(key)));
            }
            routesDirty = true;
        }
        if (tag.contains("status")) {
            status = Status.values()[Math.clamp(tag.getInt("status"), 0, Status.values().length - 1)];
            plane = tag.getInt("plane");
            activeKinds = tag.getInt("active");
            workRate = tag.getDouble("work_rate");
            energyRate = tag.getDouble("energy_rate");
            shimmerRate = tag.getDouble("shimmer_rate");
            waiting = tag.getInt("waiting");
            List<List<BlockPos>> lists = new ArrayList<>();
            for (Kind kind : Kind.values()) {
                lists.add(Arrays.stream(tag.getLongArray("machines_" + kind.key())).mapToObj(BlockPos::of).toList());
            }
            machines = lists;
        }
    }

    /** Das Ausgabelager bleibt hier weg, es geht nur an offene Menüs. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveBasics(tag, registries);
        tag.putInt("status", status.ordinal());
        tag.putInt("plane", plane);
        tag.putInt("active", activeKinds);
        tag.putDouble("work_rate", workRate);
        tag.putDouble("energy_rate", energyRate);
        tag.putDouble("shimmer_rate", shimmerRate);
        tag.putInt("waiting", waiting);
        for (Kind kind : Kind.values()) {
            tag.putLongArray("machines_" + kind.key(), machines.get(kind.ordinal()).stream().mapToLong(BlockPos::asLong).toArray());
        }
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
