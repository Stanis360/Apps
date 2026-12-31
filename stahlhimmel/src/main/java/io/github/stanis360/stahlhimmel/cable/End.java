package io.github.stanis360.stahlhimmel.cable;

import io.github.stanis360.stahlhimmel.Config;
import io.github.stanis360.stahlhimmel.cable.EndConfig;
import io.github.stanis360.stahlhimmel.cable.EndConfig.Mode;
import io.github.stanis360.stahlhimmel.cable.CableBlockEntity;
import it.unimi.dsi.fastutil.objects.Object2LongOpenCustomHashMap;
import io.github.stanis360.stahlhimmel.block.Machine;
import io.github.stanis360.stahlhimmel.block.MachineEnergy;
import io.github.stanis360.stahlhimmel.block.Worker;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackLinkedSet;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

/** Ein Rohrende an einem Gerät. Hier wird wirklich bewegt: direkt von Gerät zu Gerät, im Rohr selbst liegt nie etwas. */
public final class End {
    public enum Status { OFF, MOVING, FULL, WAITING }

    public static final int ITEMS = 0;
    public static final int FLUIDS = 1;
    public static final int ENERGY = 2;

    /** Höchstens so viele Fächer sieht ein Ende auf einmal durch, der Rest kommt beim nächsten Mal. */
    private static final int SCAN = 512;
    private static final int SLEEP = 30;
    private static final int REFUSED = 20;
    private static final int WINDOW = 40;

    public final CableBlockEntity pipe;
    public final int lane;
    public final Direction dir;
    public final EndConfig config = new EndConfig();
    /** Was sich nirgends ablegen ließ, obwohl das Ziel es angenommen hatte. Fast immer leer. */
    public final List<ItemStack> stuck = new ArrayList<>();

    @Nullable
    private BlockCapabilityCache<IItemHandler, Direction> itemCache;
    @Nullable
    private BlockCapabilityCache<IFluidHandler, Direction> fluidCache;
    @Nullable
    private BlockCapabilityCache<IEnergyStorage, Direction> energyCache;

    /** Bis wann es sich nicht lohnt, es noch einmal zu versuchen. An der Quelle: niemand will es. Am Ziel: kein Platz dafür. */
    private final Object2LongOpenCustomHashMap<ItemStack> refused = new Object2LongOpenCustomHashMap<>(ItemStackLinkedSet.TYPE_AND_TAG);
    /** Stufe der ganzen Leitung beim letzten Durchgang. */
    private int tier = 1;
    private int cursor;
    private int turn;
    private long next;
    private long last;
    private int pause;

    private final long[] window = new long[3];
    private final long[] before = new long[3];
    private long windowStart;
    private long fullAt = Long.MIN_VALUE / 2;

    public End(CableBlockEntity pipe, int lane, Direction dir) {
        this.pipe = pipe;
        this.lane = lane;
        this.dir = dir;
    }

    public BlockPos target() {
        return pipe.getBlockPos().relative(dir);
    }

    public Node node() {
        return new Node(pipe.getLevel().dimension(), pipe.getBlockPos(), lane);
    }

    private ServerLevel level() {
        return (ServerLevel) pipe.getLevel();
    }

    private <T> BlockCapabilityCache<T, Direction> cache(BlockCapability<T, Direction> capability) {
        return BlockCapabilityCache.create(capability, level(), target(), dir.getOpposite(), () -> !pipe.isRemoved(), pipe::refreshLater);
    }

    @Nullable
    IItemHandler items() {
        if (itemCache == null) {
            itemCache = cache(Capabilities.ItemHandler.BLOCK);
        }
        return itemCache.getCapability();
    }

    @Nullable
    IFluidHandler fluids() {
        if (fluidCache == null) {
            fluidCache = cache(Capabilities.FluidHandler.BLOCK);
        }
        return fluidCache.getCapability();
    }

    @Nullable
    IEnergyStorage energy() {
        if (energyCache == null) {
            energyCache = cache(Capabilities.EnergyStorage.BLOCK);
        }
        return energyCache.getCapability();
    }

    boolean powered() {
        return switch (config.redstone) {
            case IGNORE -> true;
            case WITH -> level().hasNeighborSignal(pipe.getBlockPos());
            case WITHOUT -> !level().hasNeighborSignal(pipe.getBlockPos());
        };
    }

    /** Am Gerät hat sich etwas getan. Nie schneller als im eingestellten Takt. */
    public void wake() {
        if (config.mode != Mode.TAKE) {
            refused.clear();
            return;
        }
        pause = 0;
        next = Math.min(next, last + interval());
    }

    /** Einstellungen oder Leitung haben sich geändert: alles neu versuchen. */
    public void reset() {
        refused.clear();
        pause = 0;
        // Nicht alle Enden im selben Tick, das verteilt die Arbeit großer Anlagen.
        next = Lines.of(level()).time() + Math.floorMod(target().hashCode() * 31 + lane, interval());
    }

    private int interval() {
        return tier >= 4 ? 5 : 10;
    }

    void tick(Line line, long time) {
        if (time < next) {
            return;
        }
        last = time;
        tier = line.tier();
        if (config.mode != Mode.TAKE || !powered()) {
            next = time + 20;
            return;
        }
        boolean moved = switch (lane) {
            case ITEMS -> moveItems(line, time);
            case FLUIDS -> moveFluids(line, time);
            default -> moveEnergy(line, time);
        };
        pause = moved ? 0 : Math.min(SLEEP, Math.max(interval(), pause * 2));
        next = time + (moved ? interval() : pause);
    }

    // ------------------------------------------------------------------ Gegenstände

    private boolean moveItems(Line line, long time) {
        IItemHandler source = items();
        if (!stuck.isEmpty() && !unstick(line, source, time)) {
            return false;
        }
        if (source == null) {
            return false;
        }
        List<List<End>> groups = line.receivers(this, ITEMS);
        int slots = source.getSlots();
        if (groups.isEmpty() || slots <= 0) {
            return false;
        }
        int budget = Math.max(1, Config.itemsPerSecond(tier) * interval() / 20);
        int start = budget;
        if (cursor >= slots) {
            cursor = 0;
        }
        for (int scanned = 0; budget > 0 && scanned < Math.min(slots, SCAN); scanned++) {
            while (budget > 0 && stuck.isEmpty()) {
                int moved = moveSlot(source, cursor, budget, groups, line, time);
                budget -= moved;
                if (moved == 0) {
                    break;
                }
            }
            if (budget > 0) {
                cursor = (cursor + 1) % slots;
            }
        }
        return budget < start;
    }

    private int moveSlot(IItemHandler source, int slot, int budget, List<List<End>> groups, Line line, long time) {
        ItemStack there = source.getStackInSlot(slot);
        if (there.isEmpty() || refused.getLong(there) > time || !config.filter.test(there)) {
            return 0;
        }
        int allowed = Math.min(budget, there.getCount());
        if (config.keep > 0) {
            allowed = Math.min(allowed, count(source, there, config.keep + allowed) - config.keep);
        }
        ItemStack offer = allowed <= 0 ? ItemStack.EMPTY : source.extractItem(slot, allowed, true);
        if (offer.isEmpty()) {
            return 0;
        }
        ItemStack kind = offer.copyWithCount(1);
        int total = offer.getCount();
        int left = distribute(groups, total, (end, amount) -> {
            IItemHandler to = end.refused.getLong(kind) > time ? null : end.items();
            if (to == null) {
                return 0;
            }
            int room = end.room(to, kind, amount);
            int fits = room <= 0 ? 0 : room - ItemHandlerHelper.insertItemStacked(to, kind.copyWithCount(room), true).getCount();
            if (fits < amount) {
                end.fullAt = time;
            }
            if (fits <= 0) {
                end.refuse(kind, time);
                return 0;
            }
            ItemStack taken = source.extractItem(slot, fits, false);
            if (taken.isEmpty()) {
                return 0;
            }
            ItemStack rest = ItemHandlerHelper.insertItemStacked(to, taken.copy(), false);
            int went = taken.getCount() - rest.getCount();
            if (!rest.isEmpty()) {
                // Das Ziel hat sich beim Probieren geirrt. Zurück damit, notfalls merken.
                rest = ItemHandlerHelper.insertItemStacked(source, rest, false);
                if (!rest.isEmpty()) {
                    stuck.add(rest);
                    pipe.setChanged();
                }
            }
            end.count(ITEMS, went, time);
            return went;
        }, end -> end.config.filter.test(kind));
        if (left > 0) {
            left = passOn(source, slot, kind, left, groups, line, time);
        }
        if (left == total) {
            refuse(kind, time);
        }
        count(ITEMS, total - left, time);
        return total - left;
    }

    /**
     * Von Maschine zu Maschine: Was die nächste nicht verarbeitet, wandert an ihr vorbei gleich in ihre Ausgabe. So bleibt fertiges Redstone nicht vor der
     * Zentrifuge liegen. Das gilt nur, wenn hier niemand sonst etwas damit anfangen kann und diese Leitung dort nicht auch wieder abholt, sonst liefe es im Kreis.
     */
    private int passOn(IItemHandler source, int slot, ItemStack kind, int amount, List<List<End>> groups, Line line, long time) {
        if (!(machine() instanceof Machine)) {
            return amount;
        }
        List<End> ways = new ArrayList<>();
        for (List<End> group : groups) {
            for (End end : group) {
                if (end.machine() instanceof Worker worker && end.config.filter.test(kind)) {
                    if (worker.uses(kind)) {
                        return amount;
                    }
                    if (worker.passes(kind) && line.ends().stream().noneMatch(e -> e.config.mode == Mode.TAKE && e.machine() == worker)) {
                        ways.add(end);
                    }
                }
            }
        }
        for (End end : ways) {
            Worker worker = (Worker) end.machine();
            int fits = amount - worker.pass(kind.copyWithCount(amount), true).getCount();
            ItemStack taken = fits <= 0 ? ItemStack.EMPTY : source.extractItem(slot, fits, false);
            if (!taken.isEmpty()) {
                worker.pass(taken, false);
                end.count(ITEMS, taken.getCount(), time);
                amount -= taken.getCount();
            }
            if (amount <= 0) {
                break;
            }
        }
        return amount;
    }

    @Nullable
    private Machine machine() {
        return level().isLoaded(target()) ? Machine.at(level(), target()) : null;
    }

    private void refuse(ItemStack kind, long time) {
        if (refused.size() > 256) {
            refused.clear();
        }
        refused.put(kind, time + REFUSED);
    }

    /** Wie viel noch hinein darf, wenn das Rohr nur einen Vorrat halten soll. */
    private int room(IItemHandler to, ItemStack kind, int amount) {
        return config.keep <= 0 ? amount : Math.min(amount, config.keep - count(to, kind, config.keep));
    }

    private static int count(IItemHandler handler, ItemStack kind, int enough) {
        int n = 0;
        for (int i = 0; i < handler.getSlots() && n < enough; i++) {
            ItemStack stack = handler.getStackInSlot(i);
            if (ItemStack.isSameItemSameComponents(stack, kind)) {
                n += stack.getCount();
            }
        }
        return n;
    }

    private boolean unstick(Line line, @Nullable IItemHandler source, long time) {
        List<ItemStack> rest = new ArrayList<>();
        for (ItemStack stack : stuck) {
            if (source != null) {
                stack = ItemHandlerHelper.insertItemStacked(source, stack, false);
            }
            for (List<End> group : line.receivers(this, ITEMS)) {
                for (End end : group) {
                    IItemHandler to = end.items();
                    if (!stack.isEmpty() && to != null && end.config.filter.test(stack)) {
                        stack = ItemHandlerHelper.insertItemStacked(to, stack, false);
                    }
                }
            }
            if (!stack.isEmpty()) {
                rest.add(stack);
            }
        }
        stuck.clear();
        stuck.addAll(rest);
        pipe.setChanged();
        return rest.isEmpty();
    }

    // ------------------------------------------------------------------ Flüssigkeiten und Strom

    private boolean moveFluids(Line line, long time) {
        IFluidHandler source = fluids();
        List<List<End>> groups = source == null ? List.of() : line.receivers(this, FLUIDS);
        if (groups.isEmpty()) {
            return false;
        }
        int budget = (int) Math.min(Integer.MAX_VALUE, (long) Config.fluidPerTick(tier) * interval());
        int start = budget;
        for (int tank = 0; tank < source.getTanks() && budget > 0; tank++) {
            FluidStack there = source.getFluidInTank(tank);
            if (there.isEmpty() || !config.filter.test(there)) {
                continue;
            }
            FluidStack kind = there.copyWithAmount(1);
            long spare = (long) there.getAmount() - (long) config.keep * 1000;
            int allowed = (int) Math.min(budget, spare);
            FluidStack offer = allowed <= 0 ? FluidStack.EMPTY : source.drain(kind.copyWithAmount(allowed), FluidAction.SIMULATE);
            if (offer.isEmpty()) {
                continue;
            }
            int total = offer.getAmount();
            int left = distribute(groups, total, (end, amount) -> {
                IFluidHandler to = end.fluids();
                if (to == null) {
                    return 0;
                }
                int room = end.room(to, kind, amount);
                int fits = room <= 0 ? 0 : to.fill(kind.copyWithAmount(room), FluidAction.SIMULATE);
                if (fits < amount) {
                    end.fullAt = time;
                }
                if (fits <= 0) {
                    return 0;
                }
                FluidStack taken = source.drain(kind.copyWithAmount(fits), FluidAction.EXECUTE);
                if (taken.isEmpty()) {
                    return 0;
                }
                int went = to.fill(taken.copy(), FluidAction.EXECUTE);
                if (went < taken.getAmount()) {
                    source.fill(taken.copyWithAmount(taken.getAmount() - went), FluidAction.EXECUTE);
                }
                end.count(FLUIDS, went, time);
                return went;
            }, end -> end.config.filter.test(kind));
            budget -= total - left;
        }
        count(FLUIDS, start - budget, time);
        return budget < start;
    }

    private int room(IFluidHandler to, FluidStack kind, int amount) {
        if (config.keep <= 0) {
            return amount;
        }
        long there = 0;
        for (int i = 0; i < to.getTanks(); i++) {
            FluidStack fluid = to.getFluidInTank(i);
            if (FluidStack.isSameFluidSameComponents(fluid, kind)) {
                there += fluid.getAmount();
            }
        }
        return (int) Math.clamp((long) config.keep * 1000 - there, 0, amount);
    }

    private boolean moveEnergy(Line line, long time) {
        IEnergyStorage source = energy();
        List<List<End>> groups = source == null ? List.of() : line.receivers(this, ENERGY);
        if (groups.isEmpty()) {
            return false;
        }
        int budget = (int) Math.min(Integer.MAX_VALUE, (long) Config.energyPerTick(tier) * interval());
        int total = source.extractEnergy(budget, true);
        if (total <= 0) {
            return false;
        }
        int left = distribute(groups, total, (end, amount) -> {
            IEnergyStorage to = end.energy();
            if (to instanceof MachineEnergy machine && !machine.carries(tier)) {
                return 0;
            }
            int fits = to == null ? 0 : to.receiveEnergy(amount, true);
            if (fits < amount) {
                end.fullAt = time;
            }
            if (fits <= 0) {
                return 0;
            }
            int taken = source.extractEnergy(fits, false);
            int went = taken <= 0 ? 0 : to.receiveEnergy(taken, false);
            if (went < taken) {
                source.receiveEnergy(taken - went, false);
            }
            end.count(ENERGY, went, time);
            return went;
        }, end -> true);
        count(ENERGY, total - left, time);
        return left < total;
    }

    // ------------------------------------------------------------------ Verteilen

    private interface Put {
        int put(End end, int amount);
    }

    /** Gruppen haben absteigenden Vorrang. Gibt zurück, was niemand wollte. */
    private int distribute(List<List<End>> groups, int amount, Put put, java.util.function.Predicate<End> wants) {
        for (List<End> all : groups) {
            if (amount <= 0) {
                break;
            }
            List<End> group = all;
            for (End end : all) {
                if (!wants.test(end)) {
                    group = all.stream().filter(wants).toList();
                    break;
                }
            }
            if (group.isEmpty()) {
                continue;
            }
            List<End> targets = group;
            Split.Sink sink = (i, n) -> put.put(targets.get(i), n);
            int chunk = 1 << 2 * Math.min(tier - 1, 3);
            switch (config.order) {
                case NEAREST -> amount = Split.inOrder(amount, targets.size(), sink);
                case RANDOM -> amount = Split.evenly(amount, targets.size(), level().random.nextInt(targets.size()), chunk, sink);
                case TURNS -> {
                    int before = amount;
                    amount = Split.evenly(amount, targets.size(), turn, chunk, sink);
                    turn = Split.next(turn, before - amount, targets.size(), chunk);
                }
            }
        }
        return amount;
    }

    // ------------------------------------------------------------------ Anzeige

    private void count(int kind, long amount, long time) {
        roll(time);
        window[kind] += amount;
    }

    private void roll(long time) {
        long passed = time - windowStart;
        if (passed >= WINDOW || passed < 0) {
            boolean gap = passed >= WINDOW * 2 || passed < 0;
            for (int i = 0; i < 3; i++) {
                before[i] = gap ? 0 : window[i];
                window[i] = 0;
            }
            windowStart = time;
        }
    }

    /** Gegenstände und Millibucket pro Sekunde, FE pro Tick. */
    public long rate(int kind, long time) {
        roll(time);
        long most = Math.max(before[kind], windowStart + WINDOW / 2 <= time ? window[kind] * WINDOW / Math.max(1, time - windowStart) : 0);
        return kind == ENERGY ? most / WINDOW : most * 20 / WINDOW;
    }

    public Status status(long time) {
        if (config.mode == Mode.OFF || !powered()) {
            return Status.OFF;
        }
        for (int kind = 0; kind < 3; kind++) {
            if (rate(kind, time) > 0) {
                return Status.MOVING;
            }
        }
        return config.mode == Mode.PUT && time - fullAt < 60 ? Status.FULL : Status.WAITING;
    }
}
