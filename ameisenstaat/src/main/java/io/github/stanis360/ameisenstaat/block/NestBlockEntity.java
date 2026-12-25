package io.github.stanis360.ameisenstaat.block;

import io.github.stanis360.ameisenstaat.Ameisenstaat;
import io.github.stanis360.ameisenstaat.AntConfig;
import io.github.stanis360.ameisenstaat.ModContent;
import io.github.stanis360.ameisenstaat.compat.Ae2Compat;
import io.github.stanis360.ameisenstaat.craft.Blueprint;
import io.github.stanis360.ameisenstaat.craft.Job;
import io.github.stanis360.ameisenstaat.item.QueenItem;
import io.github.stanis360.ameisenstaat.logic.AntMath;
import io.github.stanis360.ameisenstaat.logic.Chamber;
import io.github.stanis360.ameisenstaat.logic.Queen;
import io.github.stanis360.ameisenstaat.logic.Species;
import io.github.stanis360.ameisenstaat.menu.NestMenu;
import io.github.stanis360.ameisenstaat.net.NestAction;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.RangedWrapper;
import org.jetbrains.annotations.Nullable;

/** Der ganze Staat: Volk, Königin, Zellen, Lager und die angeschlossenen Kisten. Die Glasblöcke selbst wissen nichts. */
public final class NestBlockEntity extends BlockEntity implements MenuProvider {
    public static final int INPUTS = 9;
    public static final int OUTPUTS = 18;
    public static final int QUEEN = INPUTS + OUTPUTS;
    public static final int MATE = QUEEN + 1;
    public static final int FOOD = MATE + 1;
    public static final int SLOTS = FOOD + 1;
    /** So viele Kisten darf ein Staat erreichen. */
    private static final int MAX_DEPOTS = 96;
    private static final int LURE_TICKS = 160;
    private static final int MAX_JOBS = 64;
    private static final double JELLY_LIMIT = 1000;
    private static final double PLACEMENT = 1.25;

    private final Map<Integer, Cell> cells = new LinkedHashMap<>();
    private Set<Integer> linked = new LinkedHashSet<>();
    private final Map<BlockPos, Depot> depots = new LinkedHashMap<>();
    private final Map<Integer, Blueprint> blueprints = new HashMap<>();
    @Nullable
    private Object blueprintSource;
    private final List<Job> jobs = new ArrayList<>();
    private final Set<Item> madeHere = new LinkedHashSet<>();
    private int level = 1;
    private int ants;
    private double growth;
    private double food;
    private double jelly;
    @Nullable
    private Species lured;
    private int lureTicks;
    private int flightSeconds;
    private long totalMade;
    private long totalCarried;
    private long totalHarvested;
    private long lastHarvest;
    private CompoundTag lastSync = new CompoundTag();
    /** Laufende Ameisen und fertige Bilder, gehört allein der Anzeige. */
    @Nullable
    public Object view;
    /** Zählt auf dem Client bei jeder Änderung am Bau hoch. */
    private int shapeVersion;

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == QUEEN || slot == MATE ? stack.is(ModContent.QUEEN) : slot != FOOD || ModContent.food(stack) > 0;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final Store input = new Store.Handler(new RangedWrapper(items, 0, INPUTS));
    private final Store output = new Store.Handler(new RangedWrapper(items, INPUTS, INPUTS + OUTPUTS));

    /** Rohre legen in den Eingang und holen aus der Ausgabe. */
    private final IItemHandler automation = new IItemHandler() {
        @Override
        public int getSlots() {
            return INPUTS + OUTPUTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot < INPUTS ? items.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot >= INPUTS && slot < QUEEN ? items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot < INPUTS;
        }
    };

    public NestBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.NEST_ENTITY.get(), pos, state);
        linked.add(Cell.key(0, 0));
    }

    // ---------------------------------------------------------------- Auskunft

    public ItemStackHandler items() {
        return items;
    }

    public IItemHandler automation() {
        return automation;
    }

    Store input() {
        return input;
    }

    Store output() {
        return output;
    }

    public Collection<Cell> cells() {
        return cells.values();
    }

    @Nullable
    public Cell cell(int key) {
        return cells.get(key);
    }

    public Collection<Depot> depots() {
        return depots.values();
    }

    /** Alle Zellen, für die gerade Glas da ist. */
    public Set<Integer> linked() {
        return linked;
    }

    public List<Job> jobs() {
        return jobs;
    }

    public int level() {
        return level;
    }

    public int ants() {
        return ants;
    }

    public double food() {
        return food;
    }

    public double jelly() {
        return jelly;
    }

    public int flightSeconds() {
        return flightSeconds;
    }

    public boolean luring() {
        return lured != null;
    }

    public long totalMade() {
        return totalMade;
    }

    public long totalCarried() {
        return totalCarried;
    }

    public long totalHarvested() {
        return totalHarvested;
    }

    public int shapeVersion() {
        return shapeVersion;
    }

    @Nullable
    public Queen queen() {
        ItemStack stack = items.getStackInSlot(QUEEN);
        return stack.isEmpty() ? null : QueenItem.of(stack);
    }

    @Nullable
    public Queen mate() {
        ItemStack stack = items.getStackInSlot(MATE);
        return stack.isEmpty() ? null : QueenItem.of(stack);
    }

    public Direction facing() {
        return getBlockState().getValue(GlassShape.FACING);
    }

    public BlockPos posOf(int key) {
        return worldPosition.relative(GlassShape.right(facing()), Cell.keyX(key)).above(Cell.keyY(key));
    }

    public int keyOf(BlockPos pos) {
        Direction right = GlassShape.right(facing());
        BlockPos d = pos.subtract(worldPosition);
        return Cell.key(d.getX() * right.getStepX() + d.getZ() * right.getStepZ(), d.getY());
    }

    public int top() {
        return linked.stream().mapToInt(Cell::keyY).max().orElse(0);
    }

    public int bottom() {
        return linked.stream().mapToInt(Cell::keyY).min().orElse(0);
    }

    public int left() {
        return linked.stream().mapToInt(Cell::keyX).min().orElse(0);
    }

    public int right() {
        return linked.stream().mapToInt(Cell::keyX).max().orElse(0);
    }

    public boolean hungry() {
        return food <= 0 && AntConfig.HUNGER.get() > 0;
    }

    public int maxAnts() {
        Queen queen = queen();
        int brood = 0;
        for (Cell cell : cells.values()) {
            if (cell.chamber == Chamber.BROOD && cell.open() && linked.contains(cell.key())) {
                brood += AntMath.brood(cell.level);
            }
        }
        return AntMath.maxAnts(brood, queen == null ? 0 : queen.fertility());
    }

    public int capacity(Cell cell) {
        Queen queen = queen();
        return AntMath.capacity(cell.level, queen == null ? 0 : queen.strength());
    }

    /** Ob dieser Platz der Kammer liegt, etwa Glut ganz unten. */
    public boolean wellPlaced(Chamber chamber, int x, int y) {
        int top = top();
        int bottom = bottom();
        return switch (chamber) {
            case HARVEST, GATHER -> y == top && top > bottom;
            case SMELT -> y == bottom && top > bottom;
            case FUNGUS, BROOD -> Math.abs(x) + Math.abs(y) == 1;
            case CRAFT -> beside(x, y, Chamber.SMELT);
            case SORT -> beside(x, y, Chamber.HARVEST) || beside(x, y, Chamber.GATHER);
            case QUEEN, TUNNEL -> false;
        };
    }

    private boolean beside(int x, int y, Chamber chamber) {
        for (int[] step : STEPS) {
            Cell other = cells.get(Cell.key(x + step[0], y + step[1]));
            if (other != null && other.chamber == chamber && other.open()) {
                return true;
            }
        }
        return false;
    }

    private static final int[][] STEPS = {{0, 1}, {0, -1}, {-1, 0}, {1, 0}};

    /** Wie viel schneller eine Ameise in dieser Zelle arbeitet als ohne jeden Bonus. */
    public double power(Cell cell) {
        Queen queen = queen();
        return queen == null ? 0 : queen.power(cell.chamber) * (wellPlaced(cell.chamber, cell.x, cell.y) ? PLACEMENT : 1)
                * (hungry() ? AntMath.HUNGER : 1) * AntConfig.WORK.get();
    }

    /** Ob man von der Königin aus durch Gänge hierher kommt. */
    public Set<Integer> reachable() {
        Set<Integer> seen = new HashSet<>();
        ArrayDeque<Integer> next = new ArrayDeque<>();
        int start = Cell.key(0, 0);
        seen.add(start);
        next.add(start);
        while (!next.isEmpty()) {
            int at = next.poll();
            for (int[] step : STEPS) {
                int key = Cell.key(Cell.keyX(at) + step[0], Cell.keyY(at) + step[1]);
                Cell cell = cells.get(key);
                if (cell != null && cell.open() && linked.contains(key) && seen.add(key)) {
                    next.add(key);
                }
            }
        }
        return seen;
    }

    public boolean canDig(int key) {
        if (key == Cell.key(0, 0) || cells.containsKey(key) || !linked.contains(key)) {
            return false;
        }
        for (int[] step : STEPS) {
            int other = Cell.key(Cell.keyX(key) + step[0], Cell.keyY(key) + step[1]);
            // Auch an einem geplanten Gang darf man schon weiterplanen, gegraben wird der Reihe nach.
            if (other == Cell.key(0, 0) || cells.containsKey(other) && linked.contains(other)) {
                return true;
            }
        }
        return false;
    }

    public boolean isUntouched() {
        if (queen() != null || ants > 0 || !cells.isEmpty() || level > 1) {
            return false;
        }
        for (int i = 0; i < SLOTS; i++) {
            if (!items.getStackInSlot(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    int signal() {
        int used = 0;
        for (int i = INPUTS; i < QUEEN; i++) {
            used += items.getStackInSlot(i).isEmpty() ? 0 : 1;
        }
        return used == 0 ? 0 : 1 + used * 14 / OUTPUTS;
    }

    // ---------------------------------------------------------------- Ablauf

    public void clientTick() {
        if (level() > 0 && getLevel() != null && getLevel().getGameTime() % 20 == 0) {
            linked.forEach(key -> Nests.link(this, posOf(key)));
        }
    }

    public void serverTick() {
        if (!(getLevel() instanceof ServerLevel world)) {
            return;
        }
        if (lured != null && --lureTicks <= 0) {
            queenArrives(world);
        }
        if ((world.getGameTime() + (worldPosition.hashCode() & 15)) % AntMath.STEP == 0) {
            step(world);
        }
    }

    /** Einmal pro Sekunde. */
    public void step(ServerLevel world) {
        scanWall(world);
        scanDepots(world);
        Queen queen = queen();
        Labour labour = new Labour(this, world);
        if (queen != null && ants > 0) {
            labour.eat();
            eatFromSlot();
            food = Math.max(0, food - AntMath.hunger(ants, queen.thrift()) * AntConfig.HUNGER.get());
            grow(queen);
            fly(world, queen);
        }
        Set<Integer> reachable = reachable();
        assign(reachable, queen != null);
        if (queen != null) {
            dig(world, queen, labour, reachable);
            for (Cell cell : cells.values()) {
                if (cell.open() && cell.chamber.works()) {
                    double power = power(cell);
                    if (cell.chamber == Chamber.FUNGUS || cell.chamber == Chamber.BROOD) {
                        tend(cell, power);
                    } else {
                        labour.work(cell, power);
                    }
                }
            }
            labour.finishJobs();
        }
        setChanged();
        sync();
    }

    /** Pilze geben Futter, die Brut gibt Gelee. */
    private void tend(Cell cell, double power) {
        double gain = cell.ants * AntMath.rate(cell.chamber) * power;
        if (cell.ants == 0) {
            cell.state = cell.priority == 0 ? Cell.State.PAUSED : Cell.State.NO_ANTS;
        } else if (cell.chamber == Chamber.FUNGUS) {
            cell.state = food >= AntMath.foodLimit(ants) ? Cell.State.FULL : Cell.State.WORKING;
            // Pilze wachsen auch, wenn alle hungern, sonst käme ein Volk da nie wieder heraus.
            addFood(hungry() ? gain / AntMath.HUNGER : gain);
        } else {
            cell.state = jelly >= JELLY_LIMIT ? Cell.State.FULL : hungry() ? Cell.State.NOTHING_TO_DO : Cell.State.WORKING;
            if (!hungry()) {
                jelly = Math.min(JELLY_LIMIT, jelly + gain * AntConfig.JELLY.get());
            }
        }
    }

    private void eatFromSlot() {
        ItemStack stack = items.getStackInSlot(FOOD);
        double value = stack.isEmpty() ? 0 : ModContent.food(stack);
        double room = AntMath.foodLimit(ants) - food;
        if (value > 0 && room >= Math.min(value, 20)) {
            int count = (int) Math.clamp(room / value, 1, stack.getCount());
            ItemStack remain = stack.getCraftingRemainingItem();
            items.extractItem(FOOD, count, false);
            addFood(count * value);
            if (!remain.isEmpty() && getLevel() instanceof ServerLevel world) {
                new Labour(this, world).deliverOrDrop(remain.copyWithCount(count));
            }
        }
    }

    void addFood(double amount) {
        food = Math.min(AntMath.foodLimit(ants), food + amount);
    }

    private void grow(Queen queen) {
        int max = maxAnts();
        // Für Nachwuchs geht nie das letzte Futter drauf, sonst hungert am Ende das ganze Volk.
        double spare = food - AntMath.foodLimit(ants) * AntMath.RESERVE;
        if (ants >= max || spare <= 0) {
            growth = 0;
            return;
        }
        growth += AntMath.births(ants, queen.fertility()) * AntConfig.GROWTH.get();
        int born = (int) Math.min(Math.min(growth, max - ants), spare / AntMath.BIRTH_FOOD);
        if (born > 0) {
            growth -= born;
            ants += born;
            food -= born * AntMath.BIRTH_FOOD;
            if (ants >= 100) {
                award("hundred_ants");
            }
            if (ants >= 1000) {
                award("thousand_ants");
            }
        }
        growth = Math.min(growth, 5);
    }

    private void assign(Set<Integer> reachable, boolean hasQueen) {
        List<Cell> working = cells.values().stream().filter(c -> c.chamber.works() && c.open()).toList();
        int[] capacity = new int[working.size()];
        int[] weight = new int[working.size()];
        for (int i = 0; i < capacity.length; i++) {
            Cell cell = working.get(i);
            capacity[i] = capacity(cell);
            weight[i] = hasQueen && reachable.contains(cell.key()) ? cell.priority : 0;
        }
        int[] share = AntMath.share(ants, capacity, weight);
        for (int i = 0; i < share.length; i++) {
            working.get(i).ants = share[i];
        }
    }

    private void dig(ServerLevel world, Queen queen, Labour labour, Set<Integer> reachable) {
        double power = Math.min(ants, AntMath.MAX_DIGGERS) * AntMath.tempo(queen.speed()) * AntConfig.DIGGING.get() * (hungry() ? AntMath.HUNGER : 1);
        for (Cell cell : cells.values()) {
            if (cell.open() || !linked.contains(cell.key())) {
                continue;
            }
            boolean start = false;
            for (int[] step : STEPS) {
                start |= reachable.contains(Cell.key(cell.x + step[0], cell.y + step[1]));
            }
            if (!start) {
                continue;
            }
            cell.dug = Math.min(1, cell.dug + power / AntMath.digWork(cell.chamber));
            if (cell.open()) {
                boolean tunnel = cell.chamber == Chamber.TUNNEL;
                labour.deliverOrDrop(new ItemStack(Items.DIRT, tunnel ? 1 : 4));
                if (!tunnel && world.random.nextInt(3) == 0) {
                    labour.deliverOrDrop(new ItemStack(world.random.nextBoolean() ? Items.CLAY_BALL : Items.FLINT, 2));
                }
                world.playSound(null, posOf(cell.key()), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 0.7f, 1.1f);
                award("first_chamber");
            }
            return;
        }
    }

    private void queenArrives(ServerLevel world) {
        ItemStack stack = QueenItem.stack(Queen.wild(lured, world.random));
        lured = null;
        int slot = items.getStackInSlot(QUEEN).isEmpty() ? QUEEN : MATE;
        if (!items.getStackInSlot(slot).isEmpty()) {
            Containers.dropItemStack(world, worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5, stack);
        } else {
            items.setStackInSlot(slot, stack);
        }
        if (ants == 0) {
            ants = AntMath.START_ANTS;
            food = Math.max(food, AntMath.START_FOOD);
        }
        world.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 1.4f);
        award("first_queen");
        sync();
    }

    private void fly(ServerLevel world, Queen queen) {
        if (flightSeconds <= 0) {
            return;
        }
        Queen mate = mate();
        if (mate == null) {
            flightSeconds = 0;
            return;
        }
        if (--flightSeconds > 0) {
            return;
        }
        Queen daughter = queen.daughter(mate, world.random);
        items.setStackInSlot(MATE, QueenItem.stack(daughter));
        world.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.6f, 1.6f);
        award("daughter");
        if (daughter.empress()) {
            award("empress");
        }
    }

    // ---------------------------------------------------------------- Umgebung

    /** Sucht das zusammenhängende Glas. Reicht die Stufe nicht für alles, haben gegrabene Zellen Vorrang. */
    void scanWall(Level world) {
        int limit = AntMath.cells(level);
        Direction facing = facing();
        Set<Integer> found = new LinkedHashSet<>();
        Set<Integer> seen = new HashSet<>();
        PriorityQueue<Integer> next = new PriorityQueue<>(Comparator.<Integer>comparingInt(k -> cells.containsKey(k) ? 0 : 1)
                .thenComparingInt(k -> Math.abs(Cell.keyX(k)) + Math.abs(Cell.keyY(k))).thenComparingInt(k -> k));
        int start = Cell.key(0, 0);
        next.add(start);
        seen.add(start);
        while (!next.isEmpty() && found.size() < limit) {
            int key = next.poll();
            found.add(key);
            for (int[] step : STEPS) {
                int x = Cell.keyX(key) + step[0];
                int y = Cell.keyY(key) + step[1];
                int other = Cell.key(x, y);
                if (Math.abs(x) > 64 || Math.abs(y) > 64 || !seen.add(other)) {
                    continue;
                }
                BlockPos pos = posOf(other);
                if (world.isLoaded(pos) && world.getBlockState(pos).getBlock() instanceof AntGlassBlock && GlassShape.joins(world, pos, facing)
                        && Nests.free(this, pos)) {
                    next.add(other);
                }
            }
        }
        if (!found.equals(linked)) {
            Set<Integer> before = linked;
            linked = found;
            before.stream().filter(key -> !found.contains(key)).forEach(key -> {
                Nests.unlink(this, posOf(key));
                world.invalidateCapabilities(posOf(key));
            });
        }
        for (int key : linked) {
            BlockPos pos = posOf(key);
            if (Nests.at(world, pos) != this) {
                Nests.link(this, pos);
                world.invalidateCapabilities(pos);
            }
        }
    }

    /** Alle Kisten, die das Glas berühren, und von dort aus Kiste an Kiste weiter. */
    private void scanDepots(ServerLevel world) {
        depots.values().forEach(d -> d.store = null);
        ArrayDeque<BlockPos> chain = new ArrayDeque<>();
        int[] count = {0};
        for (int key : linked) {
            BlockPos wall = posOf(key);
            for (Direction side : Direction.values()) {
                connect(world, wall.relative(side), side.getOpposite(), chain, count);
            }
        }
        while (!chain.isEmpty()) {
            BlockPos chest = chain.poll();
            for (Direction side : Direction.values()) {
                BlockPos pos = chest.relative(side);
                if (world.isLoaded(pos) && world.getBlockState(pos).is(ModContent.CHESTS)) {
                    connect(world, pos, side.getOpposite(), chain, count);
                }
            }
        }
        // Was es nicht mehr gibt, soll das Menü nicht füllen. Eingestelltes bleibt eine Minute, falls die Kiste nur kurz weg ist.
        depots.values().removeIf(d -> {
            d.missing = d.store == null && world.isLoaded(d.pos) ? d.missing + 1 : 0;
            return d.missing > (d.filtered() ? 60 : 0);
        });
    }

    private void connect(ServerLevel world, BlockPos at, Direction side, ArrayDeque<BlockPos> chain, int[] count) {
        if (count[0] >= MAX_DEPOTS || !world.isLoaded(at)) {
            return;
        }
        BlockState state = world.getBlockState(at);
        if (state.isAir() || GlassShape.isWall(state) || state.is(ModContent.NO_CHEST)) {
            return;
        }
        BlockPos pos = at;
        if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            // Beide Hälften einer Doppelkiste zeigen denselben Inhalt, sie zählt nur einmal.
            BlockPos other = at.relative(ChestBlock.getConnectedDirection(state));
            pos = other.compareTo(at) < 0 ? other : at;
        }
        Depot depot = depots.get(pos);
        if (depot != null && depot.store != null) {
            return;
        }
        Store store = ModList.get().isLoaded("ae2") ? Ae2Compat.store(world, pos, side) : null;
        if (store == null) {
            IItemHandler handler = world.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
            if (handler == null || handler.getSlots() == 0) {
                return;
            }
            store = new Store.Handler(handler);
        }
        boolean chest = state.is(ModContent.CHESTS);
        if (depot == null) {
            // Maschinen sollen nicht ungefragt leergeräumt werden.
            depot = new Depot(pos, chest ? Depot.Mode.BOTH : Depot.Mode.OFF);
            depots.put(depot.pos, depot);
        }
        depot.store = store;
        count[0]++;
        if (chest) {
            chain.add(at);
            if (!pos.equals(at)) {
                chain.add(pos);
            }
        }
    }

    // ---------------------------------------------------------------- Zählen

    void made(ItemStack stack, int amount) {
        totalMade += amount;
        if (madeHere.size() < 256) {
            madeHere.add(stack.getItem());
        }
    }

    boolean madeHere(ItemStack stack) {
        return madeHere.contains(stack.getItem());
    }

    void carried(int amount) {
        totalCarried += amount;
    }

    void harvested() {
        totalHarvested++;
        award("first_harvest");
    }

    long lastHarvest() {
        return lastHarvest;
    }

    void lastHarvest(long time) {
        lastHarvest = time;
    }

    void award(String name) {
        if (!(getLevel() instanceof ServerLevel world)) {
            return;
        }
        AdvancementHolder advancement = world.getServer().getAdvancements().get(Ameisenstaat.id(name));
        if (advancement == null) {
            return;
        }
        for (ServerPlayer player : world.players()) {
            if (player.blockPosition().closerThan(worldPosition, 48) && !player.getAdvancements().getOrStartProgress(advancement).isDone()) {
                player.getAdvancements().award(advancement, "done");
            }
        }
    }

    @Nullable
    Blueprint blueprint(Cell cell) {
        Object source = getLevel() == null ? null : getLevel().getRecipeManager();
        if (source != blueprintSource) {
            blueprints.clear();
            blueprintSource = source;
        }
        if (!blueprints.containsKey(cell.key()) && getLevel() != null) {
            Blueprint plan = Blueprint.of(getLevel(), cell.list);
            blueprints.put(cell.key(), plan);
            cell.result = plan == null ? ItemStack.EMPTY : plan.assemble(getLevel(), cell.list);
        }
        return blueprints.get(cell.key());
    }

    // ---------------------------------------------------------------- Aufträge aus dem ME-Netz

    public boolean hasJob(boolean smelting) {
        return jobs.stream().anyMatch(job -> job.smelting == smelting);
    }

    /** Ob eine Kammer mit Ameisen da ist, die so etwas kann. */
    public boolean canTakeJob(boolean smelting) {
        return jobs.size() < MAX_JOBS && cells.values().stream()
                .anyMatch(c -> c.chamber == (smelting ? Chamber.SMELT : Chamber.CRAFT) && c.open() && c.ants > 0);
    }

    public boolean takeJob(Job job) {
        if (!canTakeJob(job.smelting)) {
            return false;
        }
        jobs.add(job);
        setChanged();
        return true;
    }

    // ---------------------------------------------------------------- Bedienung

    /** Rechtsklick mit etwas in der Hand auf Nest oder Glas. */
    public boolean useByHand(ItemStack stack, Player player) {
        if (stack.is(ModContent.QUEEN)) {
            int slot = items.getStackInSlot(QUEEN).isEmpty() ? QUEEN : MATE;
            if (!items.getStackInSlot(slot).isEmpty()) {
                return false;
            }
            if (!isClient()) {
                items.setStackInSlot(slot, stack.split(1));
                if (ants == 0) {
                    ants = AntMath.START_ANTS;
                    food = Math.max(food, AntMath.START_FOOD);
                }
                sync();
            }
            return true;
        }
        boolean roomForQueen = lured == null && (items.getStackInSlot(QUEEN).isEmpty() || items.getStackInSlot(MATE).isEmpty() && flightSeconds == 0);
        if (roomForQueen) {
            for (Species species : Species.values()) {
                if (stack.is(ModContent.LURES.get(species))) {
                    if (!isClient()) {
                        lured = species;
                        lureTicks = LURE_TICKS;
                        stack.consume(1, player);
                        player.displayClientMessage(Component.translatable("message.ameisenstaat.lured"), true);
                        getLevel().playSound(null, worldPosition, SoundEvents.HONEY_BLOCK_PLACE, SoundSource.BLOCKS, 1, 1);
                        sync();
                    }
                    return true;
                }
            }
        }
        double value = queen() == null ? 0 : ModContent.food(stack);
        double room = AntMath.foodLimit(ants) - food;
        if (value > 0 && room >= value) {
            if (!isClient()) {
                int count = (int) Math.min(stack.getCount(), room / value);
                ItemStack remain = stack.getCraftingRemainingItem();
                addFood(count * value);
                stack.consume(count, player);
                if (!remain.isEmpty() && !player.getAbilities().instabuild) {
                    player.getInventory().placeItemBackInInventory(remain.copyWithCount(count));
                }
                getLevel().playSound(null, worldPosition, SoundEvents.GENERIC_EAT, SoundSource.BLOCKS, 0.5f, 1.5f);
                sync();
            }
            return true;
        }
        return false;
    }

    private boolean isClient() {
        return getLevel() == null || getLevel().isClientSide;
    }

    public void open(Player player, BlockPos clicked) {
        if (getLevel() instanceof ServerLevel world) {
            scanWall(world);
            scanDepots(world);
            sync();
            player.openMenu(this, buffer -> {
                buffer.writeBlockPos(worldPosition);
                buffer.writeVarInt(keyOf(clicked));
            });
        }
    }

    @Override
    public Component getDisplayName() {
        ItemStack queen = items.getStackInSlot(QUEEN);
        return queen.isEmpty() || !queen.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)
                ? getBlockState().getBlock().getName() : queen.getHoverName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new NestMenu(id, inventory, this, Cell.key(0, 0));
    }

    /** Woher Material für den Bau kommen darf: Taschen des Spielers, Lager und angeschlossene Kisten. */
    private boolean pay(@Nullable Player player, List<Prices.Price> prices, int jellyPrice) {
        if (player != null && player.getAbilities().instabuild) {
            return true;
        }
        if (jelly < jellyPrice) {
            return false;
        }
        List<Store> stores = new ArrayList<>();
        if (player != null) {
            stores.add(new Store.Handler(new net.neoforged.neoforge.items.wrapper.PlayerMainInvWrapper(player.getInventory())));
        }
        stores.add(output);
        stores.add(input);
        depots.values().stream().filter(d -> d.store != null && d.mode != Depot.Mode.OFF).forEach(d -> stores.add(d.store));
        for (boolean simulate : new boolean[] {true, false}) {
            for (Prices.Price price : prices) {
                int[] open = {price.count()};
                for (Store store : stores) {
                    store.visit(stack -> {
                        if (price.what().test(stack)) {
                            int part = Math.min(open[0], stack.getCount());
                            open[0] -= simulate ? part : store.extract(stack.copy(), part, false);
                        }
                        return open[0] > 0;
                    });
                }
                if (simulate && open[0] > 0) {
                    return false;
                }
            }
        }
        jelly -= jellyPrice;
        return true;
    }

    /** Für die Tests und das Menü: eine Zelle in Auftrag geben. */
    public boolean dig(@Nullable Player player, int key, Chamber chamber) {
        if (chamber == Chamber.QUEEN || !canDig(key) || !pay(player, Prices.dig(chamber), 0)) {
            return false;
        }
        cells.put(key, new Cell(Cell.keyX(key), Cell.keyY(key), chamber));
        return true;
    }

    public boolean upgrade(@Nullable Player player, int key) {
        if (key == Cell.key(0, 0)) {
            if (level >= AntMath.MAX_LEVEL || !pay(player, Prices.nest(level + 1), AntMath.jelly(level + 1, true))) {
                return false;
            }
            level++;
            if (level == AntMath.MAX_LEVEL) {
                award("full_nest");
            }
            return true;
        }
        Cell cell = cells.get(key);
        // Eine Kammer kann nie weiter sein als das Nest selbst.
        if (cell == null || !cell.open() || !cell.chamber.works() || cell.level >= level
                || !pay(player, Prices.chamber(cell.level + 1), AntMath.jelly(cell.level + 1, false))) {
            return false;
        }
        cell.level++;
        return true;
    }

    public boolean startFlight() {
        Queen queen = queen();
        Queen mate = mate();
        if (queen == null || mate == null || flightSeconds > 0 || ants < AntMath.FLIGHT_ANTS) {
            return false;
        }
        int price = flightJelly();
        if (jelly < price) {
            return false;
        }
        jelly -= price;
        flightSeconds = AntMath.FLIGHT_SECONDS;
        return true;
    }

    public int flightJelly() {
        Queen queen = queen();
        Queen mate = mate();
        return queen == null || mate == null ? 0 : AntMath.flightJelly((queen.sum() + mate.sum()) / 2);
    }

    public void act(Player player, NestAction action) {
        int key = (int) action.target();
        Cell cell = cells.get(key);
        ItemStack one = action.stack().isEmpty() ? ItemStack.EMPTY : action.stack().copyWithCount(1);
        Depot depot = depots.get(BlockPos.of(action.target()));
        boolean slotOk = action.value() >= 0 && action.value() < Cell.LIST;
        boolean ok = true;
        switch (action.op()) {
            case DIG -> ok = dig(player, key, Chamber.byIndex(action.value()));
            case FILL_IN -> {
                cells.remove(key);
                blueprints.remove(key);
            }
            case UPGRADE -> ok = upgrade(player, key);
            case FLIGHT -> ok = startFlight();
            case SWAP_QUEENS -> {
                if (flightSeconds == 0) {
                    ItemStack queen = items.getStackInSlot(QUEEN);
                    items.setStackInSlot(QUEEN, items.getStackInSlot(MATE));
                    items.setStackInSlot(MATE, queen);
                }
            }
            case DEPOT_MODE -> {
                if (depot != null) {
                    depot.mode = Depot.Mode.values()[Math.floorMod(action.value(), Depot.Mode.values().length)];
                }
            }
            case DEPOT_FILTER -> {
                if (depot != null && slotOk) {
                    depot.filter[action.value()] = one;
                }
            }
            case DEPOT_LEARN -> {
                if (depot != null) {
                    learn(depot);
                }
            }
            default -> {
                if (cell != null) {
                    change(cell, action, one, slotOk);
                }
            }
        }
        if (action.op() == NestAction.Op.DIG || action.op() == NestAction.Op.UPGRADE || action.op() == NestAction.Op.FLIGHT) {
            player.playNotifySound(ok ? SoundEvents.ROOTED_DIRT_PLACE : SoundEvents.VILLAGER_NO, SoundSource.BLOCKS, 0.6f, 1.2f);
        }
        setChanged();
        sync();
    }

    private void change(Cell cell, NestAction action, ItemStack one, boolean slotOk) {
        switch (action.op()) {
            case PRIORITY -> cell.priority = action.value() <= 0 ? 0 : action.value() == 1 ? 1 : 3;
            case SMELT_MODE -> cell.mode = action.value() == 0 ? Cell.SmeltMode.ORES : Cell.SmeltMode.ALL;
            case KEEP -> cell.keep = Math.clamp(action.value(), 0, 1_000_000);
            case LIST -> {
                if (slotOk) {
                    cell.list[action.value()] = one;
                }
            }
            case CLEAR_LIST -> java.util.Arrays.fill(cell.list, ItemStack.EMPTY);
            default -> { }
        }
        if (cell.chamber == Chamber.CRAFT) {
            blueprints.remove(cell.key());
            cell.result = ItemStack.EMPTY;
            blueprint(cell);
        }
    }

    /** Übernimmt, was gerade in der Kiste liegt, als Liste. War schon eine da, wird sie geleert. */
    private static void learn(Depot depot) {
        boolean clear = depot.filtered();
        java.util.Arrays.fill(depot.filter, ItemStack.EMPTY);
        if (clear || depot.store == null) {
            return;
        }
        Set<Item> seen = new LinkedHashSet<>();
        depot.store.visit(stack -> {
            seen.add(stack.getItem());
            return seen.size() < Cell.LIST;
        });
        int slot = 0;
        for (Item item : seen) {
            depot.filter[slot++] = new ItemStack(item);
        }
    }

    /** Nur für Tests und Bilder. */
    public void cheat(int newLevel, int newAnts, double newFood, double newJelly) {
        level = newLevel;
        ants = newAnts;
        food = newFood;
        jelly = newJelly;
    }

    /** Nur für Tests und Bilder: alles Geplante ist sofort fertig. */
    public void finishDigging(int cellLevel) {
        cells.values().forEach(cell -> {
            cell.dug = 1;
            cell.level = cell.chamber.works() ? cellLevel : 1;
        });
    }

    // ---------------------------------------------------------------- Speichern und Senden

    @Override
    public void setRemoved() {
        if (getLevel() != null) {
            linked.forEach(key -> Nests.unlink(this, posOf(key)));
        }
        super.setRemoved();
    }

    private void sync() {
        if (getLevel() instanceof ServerLevel world) {
            CompoundTag tag = getUpdateTag(world.registryAccess());
            if (!tag.equals(lastSync)) {
                lastSync = tag;
                world.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    private void saveBasics(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("level", level);
        tag.putInt("ants", ants);
        tag.putInt("flight", flightSeconds);
        if (lured != null) {
            tag.putString("lured", lured.getSerializedName());
        }
        tag.putLong("made", totalMade);
        tag.putLong("carried", totalCarried);
        tag.putLong("harvested", totalHarvested);
        ListTag list = new ListTag();
        cells.values().forEach(cell -> list.add(cell.save(registries)));
        tag.put("cells", list);
        ListTag chests = new ListTag();
        depots.values().forEach(depot -> chests.add(depot.save(registries)));
        tag.put("depots", chests);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveBasics(tag, registries);
        tag.putDouble("food", food);
        tag.putDouble("jelly", jelly);
        tag.putInt("lure_ticks", lureTicks);
        tag.put("items", items.serializeNBT(registries));
        ListTag work = new ListTag();
        jobs.forEach(job -> work.add(job.save(registries)));
        tag.put("jobs", work);
        ListTag known = new ListTag();
        madeHere.forEach(item -> known.add(StringTag.valueOf(BuiltInRegistries.ITEM.getKey(item).toString())));
        tag.put("made_here", known);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        level = Math.clamp(tag.getInt("level"), 1, AntMath.MAX_LEVEL);
        ants = tag.getInt("ants");
        flightSeconds = tag.getInt("flight");
        lured = null;
        for (Species species : Species.values()) {
            if (species.getSerializedName().equals(tag.getString("lured"))) {
                lured = species;
            }
        }
        totalMade = tag.getLong("made");
        totalCarried = tag.getLong("carried");
        totalHarvested = tag.getLong("harvested");
        cells.clear();
        for (Tag entry : tag.getList("cells", Tag.TAG_COMPOUND)) {
            Cell cell = Cell.load((CompoundTag) entry, registries);
            cells.put(cell.key(), cell);
        }
        depots.clear();
        for (Tag entry : tag.getList("depots", Tag.TAG_COMPOUND)) {
            Depot depot = Depot.load((CompoundTag) entry, registries);
            depots.put(depot.pos, depot);
        }
        blueprints.clear();
        food = tag.getDouble("food");
        jelly = tag.getDouble("jelly");
        lureTicks = tag.getInt("lure_ticks");
        if (tag.contains("items")) {
            items.deserializeNBT(registries, tag.getCompound("items"));
        }
        jobs.clear();
        for (Tag entry : tag.getList("jobs", Tag.TAG_COMPOUND)) {
            jobs.add(Job.load((CompoundTag) entry, registries));
        }
        madeHere.clear();
        for (Tag entry : tag.getList("made_here", Tag.TAG_STRING)) {
            BuiltInRegistries.ITEM.getOptional(ResourceLocation.tryParse(entry.getAsString())).ifPresent(madeHere::add);
        }
        if (tag.contains("wall")) {
            loadSync(tag, registries);
        }
    }

    /** Was nur die Anzeige braucht: welches Glas dazugehört und wer gerade Königin ist. */
    private void loadSync(CompoundTag tag, HolderLookup.Provider registries) {
        Set<Integer> wall = new LinkedHashSet<>();
        for (int key : tag.getIntArray("wall")) {
            wall.add(key);
        }
        if (getLevel() != null) {
            linked.stream().filter(key -> !wall.contains(key)).forEach(key -> Nests.unlink(this, posOf(key)));
            wall.forEach(key -> Nests.link(this, posOf(key)));
        }
        linked = wall;
        items.setStackInSlot(QUEEN, ItemStack.parseOptional(registries, tag.getCompound("queen")));
        items.setStackInSlot(MATE, ItemStack.parseOptional(registries, tag.getCompound("mate")));
        shapeVersion++;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveBasics(tag, registries);
        // Auf ein Zehntel genau reicht zum Ansehen und spart Pakete.
        tag.putDouble("food", Math.ceil(food));
        tag.putDouble("jelly", Math.floor(jelly * 10) / 10);
        tag.putIntArray("wall", linked.stream().mapToInt(Integer::intValue).toArray());
        tag.put("queen", items.getStackInSlot(QUEEN).saveOptional(registries));
        tag.put("mate", items.getStackInSlot(MATE).saveOptional(registries));
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
