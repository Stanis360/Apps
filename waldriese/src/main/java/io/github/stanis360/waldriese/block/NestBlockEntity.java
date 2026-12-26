package io.github.stanis360.waldriese.block;

import io.github.stanis360.waldriese.GiantConfig;
import io.github.stanis360.waldriese.Upgrade;
import io.github.stanis360.waldriese.WaldContent;
import io.github.stanis360.waldriese.Waldriese;
import io.github.stanis360.waldriese.item.UpgradeItem;
import io.github.stanis360.waldriese.logic.GiantMath;
import io.github.stanis360.waldriese.menu.NestMenu;
import io.github.stanis360.waldriese.net.TreePacket;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Das Nest kennt den Wald, die Herde und die Vorräte und verteilt die Arbeit. */
public final class NestBlockEntity extends BlockEntity {
    public static final int OUTPUT = 16;

    /** Was dem Nest gerade fehlt, das Wichtigste zuerst. */
    public enum Status { NO_GIANT, NO_SOIL, PAUSED, FULL, NO_SEEDS, OUT_OF_SEEDS, NO_SPACE, FINE }

    private static final int EXPLORE_EVERY = 40;
    private static final int LOOK_EVERY = 20;
    private static final int EXPORT_EVERY = 10;
    private static final int IGNORE_TICKS = 1200;
    private static final int MAX_PUSHES = 8;
    private static final int SHOW_TICKS = 160;
    private static final int RATE_PARTS = 6;
    private static final int RATE_TICKS = 200;
    private static final String[] NAMES = {"Borki", "Moosbart", "Knarz", "Wurzel", "Eichbert", "Rindolf", "Tannwin", "Laubert", "Astrid", "Buchlinde", "Fichtelia",
            "Kastania", "Birka", "Erlwin", "Zweiglinde", "Harzgard"};

    private final SeedHandler seeds = new SeedHandler(this::changed);
    private final ItemStackHandler output = new ItemStackHandler(OUTPUT) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final ItemStackHandler upgrades = new ItemStackHandler(Upgrade.values().length) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem() instanceof UpgradeItem item && item.upgrade.ordinal() == slot;
        }

        @Override
        public int getSlotLimit(int slot) {
            return GiantMath.MAX_UPGRADE;
        }

        @Override
        protected void onContentsChanged(int slot) {
            changed();
        }
    };
    private final IItemHandler pipes = new Pipes();

    private final Forest forest = new Forest();
    private final List<Giant> herd = new ArrayList<>();
    private final Map<BlockPos, Item> planted = new HashMap<>();
    private final Map<BlockPos, Long> ignored = new HashMap<>();
    private final List<BlockPos> trees = new ArrayList<>();
    private final List<BlockPos> ripe = new ArrayList<>();
    private final List<BlockPos> free = new ArrayList<>();
    private final List<BlockPos> growing = new ArrayList<>();
    private List<BlockPos> resting = List.of();
    @SuppressWarnings("unchecked")
    private final BlockCapabilityCache<IItemHandler, Direction>[] neighbours = new BlockCapabilityCache[6];

    private boolean leaves;
    private boolean thick;
    private boolean paused;
    private boolean full;
    private boolean dirty = true;
    /** Abstand der Bäume und wo das Muster anfängt. */
    private int grid = 4;
    private int gridX = 2;
    private int gridZ = 2;
    private int spots;
    private boolean outOfSeeds;
    private double songs;
    private final int[] rate = new int[RATE_PARTS];
    private int ticks;
    private int showTicks;
    @Nullable
    private UUID showTo;

    public NestBlockEntity(BlockPos pos, BlockState state) {
        super(WaldContent.NEST_ENTITY.get(), pos, state);
    }

    // ---------------------------------------------------------------- Zugriff

    public SeedHandler seeds() {
        return seeds;
    }

    public ItemStackHandler output() {
        return output;
    }

    public ItemStackHandler upgrades() {
        return upgrades;
    }

    public IItemHandler pipes() {
        return pipes;
    }

    public List<Giant> herd() {
        return herd;
    }

    Forest forest() {
        return forest;
    }

    int level(Upgrade upgrade) {
        return Math.min(GiantMath.MAX_UPGRADE, upgrades.getStackInSlot(upgrade.ordinal()).getCount());
    }

    boolean paused() {
        return paused;
    }

    boolean isFull() {
        return full;
    }

    void setFull(boolean full) {
        this.full = full;
    }

    private void changed() {
        dirty = true;
        setChanged();
    }

    private int eldest() {
        return herd.stream().mapToInt(Giant::stage).max().orElse(0);
    }

    private int soilLimit() {
        return GiantMath.soil(eldest(), level(Upgrade.WIDE));
    }

    // ---------------------------------------------------------------- Takt

    void serverTick() {
        if (!(level instanceof ServerLevel world)) {
            return;
        }
        if (ticks % EXPLORE_EVERY == 0 || dirty) {
            dirty = false;
            forest.explore(world, worldPosition, soilLimit());
            findRestingPlaces();
            layGrid();
            look(world);
        } else if (ticks % LOOK_EVERY == 0) {
            look(world);
        }
        if (ticks % EXPORT_EVERY == 0) {
            for (int i = 0; i < OUTPUT; i++) {
                ItemStack stack = output.getStackInSlot(i);
                if (!stack.isEmpty()) {
                    output.setStackInSlot(i, export(stack.copy()));
                }
            }
        }
        if (ticks % RATE_TICKS == 0) {
            rate[ticks / RATE_TICKS % RATE_PARTS] = 0;
        }
        for (int i = 0; i < herd.size(); i++) {
            herd.get(i).tick(this, world, i);
        }
        sing(world);
        if (showTicks > 0) {
            showSoil(world);
        }
        if (++ticks % LOOK_EVERY == 0) {
            world.blockEntityChanged(worldPosition);
        }
    }

    /** Jeder Riese bekommt seinen Platz am Nest, je größer, desto mehr Abstand. */
    private void findRestingPlaces() {
        List<BlockPos> near = forest.tiles().stream().sorted(Comparator.comparingDouble(tile -> tile.distSqr(worldPosition))).toList();
        resting = new ArrayList<>();
        for (Giant giant : herd) {
            double room = GiantMath.scale(giant.stage());
            BlockPos place = near.isEmpty() ? worldPosition : near.getFirst();
            for (BlockPos tile : near) {
                boolean fits = tile.distSqr(worldPosition) >= Mth.square(room + 0.8);
                for (int i = 0; fits && i < resting.size(); i++) {
                    fits = tile.distSqr(resting.get(i)) >= Mth.square(room + GiantMath.scale(herd.get(i).stage()));
                }
                if (fits) {
                    place = tile;
                    break;
                }
            }
            resting.add(place);
        }
    }

    /** Das Lied der Riesen lässt alles auf dem Waldboden schneller wachsen. */
    private void sing(ServerLevel world) {
        if (paused || growing.isEmpty()) {
            songs = 0;
            return;
        }
        for (Giant giant : herd) {
            songs += GiantMath.song(giant.stage(), level(Upgrade.RAIN)) * GiantConfig.SONG.get();
        }
        int pushes = Math.min(MAX_PUSHES, (int) songs);
        songs = Math.min(1, songs - pushes);
        for (int i = 0; i < pushes; i++) {
            BlockPos pos = growing.get(world.random.nextInt(growing.size()));
            if (world.isLoaded(pos)) {
                Plants.push(world, pos);
                world.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2, 0.3, 0.3, 0.3, 0);
            }
        }
    }

    // ---------------------------------------------------------------- Wald ansehen

    /** Legt das Baummuster so, dass möglichst viele Bäume auf den Boden passen. */
    private void layGrid() {
        boolean wide = false;
        for (int i = 0; i < SeedHandler.SLOTS; i++) {
            wide |= growsThick(Plants.kind(seeds.remembered(i)));
        }
        int size = wide ? 6 : 4;
        if (size != grid) {
            grid = size;
            gridX = 2;
            gridZ = 2;
        }
        spots = countSpots(gridX, gridZ, wide);
        for (int x = 0; x < grid; x++) {
            for (int z = 0; z < grid; z++) {
                int count = countSpots(x, z, wide);
                if (count > spots) {
                    spots = count;
                    gridX = x;
                    gridZ = z;
                }
            }
        }
    }

    private int countSpots(int offsetX, int offsetZ, boolean wide) {
        int count = 0;
        for (BlockPos tile : forest.tiles()) {
            int x = tile.getX();
            int z = tile.getZ();
            if (Math.floorMod(x - worldPosition.getX() - offsetX, grid) == 0 && Math.floorMod(z - worldPosition.getZ() - offsetZ, grid) == 0
                    && (!wide || forest.has(x + 1, z) && forest.has(x, z + 1) && forest.has(x + 1, z + 1))) {
                count++;
            }
        }
        return count;
    }

    private boolean growsThick(@Nullable Plants.Kind kind) {
        return kind == Plants.Kind.THICK || kind == Plants.Kind.TREE_OR_THICK && thick;
    }

    private void look(ServerLevel world) {
        trees.clear();
        ripe.clear();
        free.clear();
        growing.clear();
        outOfSeeds = false;
        long now = world.getGameTime();
        ignored.values().removeIf(until -> until < now);
        for (BlockPos tile : forest.tiles()) {
            BlockPos pos = tile.above();
            if (!world.isLoaded(pos)) {
                continue;
            }
            BlockState state = world.getBlockState(pos);
            if (state.is(WaldContent.TRUNK)) {
                if (!ignored.containsKey(tile)) {
                    trees.add(tile);
                }
            } else if (Plants.isRipe(world, pos, state)) {
                ripe.add(tile);
            } else if (Plants.isPlant(state)) {
                growing.add(pos);
            } else if (plan(world, tile) != null) {
                free.add(tile);
            }
        }
    }

    private record Plan(int slot, List<BlockPos> tiles) {}

    /** Was auf dieses Feld gehört, wenn es frei ist. */
    @Nullable
    private Plan plan(ServerLevel world, BlockPos tile) {
        if (!isFree(world, tile)) {
            return null;
        }
        List<Integer> treeSlots = new ArrayList<>();
        List<Integer> cropSlots = new ArrayList<>();
        for (int i = 0; i < SeedHandler.SLOTS; i++) {
            Plants.Kind kind = Plants.kind(seeds.remembered(i));
            if (kind != null) {
                (kind.tree() ? treeSlots : cropSlots).add(i);
            }
        }
        int dx = tile.getX() - worldPosition.getX();
        int dz = tile.getZ() - worldPosition.getZ();
        if (!treeSlots.isEmpty()) {
            int inX = Math.floorMod(dx - gridX, grid);
            int inZ = Math.floorMod(dz - gridZ, grid);
            int side = grid == 6 ? 2 : 1;
            if (inX < side && inZ < side) {
                int cell = Math.floorDiv(dx - gridX, grid) * 31 + Math.floorDiv(dz - gridZ, grid) * 17;
                return planTree(world, treeSlots, cell, tile.offset(-inX, 0, -inZ), inX == 0 && inZ == 0);
            }
        }
        if (cropSlots.isEmpty()) {
            return null;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (Plants.isStem(world.getBlockState(tile.above().relative(side)))) {
                return null;
            }
        }
        // Jede Sorte bekommt ihre eigene Reihe.
        for (int i = 0; i < cropSlots.size(); i++) {
            int slot = cropSlots.get(Math.floorMod(dx + i, cropSlots.size()));
            if (Plants.kind(seeds.remembered(slot)) == Plants.Kind.SPACED && ((dx + dz) & 1) != 0) {
                return null;
            }
            if (seeds.getStackInSlot(slot).isEmpty()) {
                outOfSeeds = true;
            } else if (Plants.planted(seeds.getStackInSlot(slot).getItem()).canSurvive(world, tile.above())) {
                return new Plan(slot, List.of(tile));
            }
        }
        return null;
    }

    @Nullable
    private Plan planTree(ServerLevel world, List<Integer> slots, int cell, BlockPos corner, boolean first) {
        for (int i = 0; i < slots.size(); i++) {
            int slot = slots.get(Math.floorMod(cell + i, slots.size()));
            ItemStack seed = seeds.getStackInSlot(slot);
            boolean four = growsThick(Plants.kind(seeds.remembered(slot)));
            List<BlockPos> tiles = new ArrayList<>();
            for (int k = 0; k < (four ? 4 : 1); k++) {
                BlockPos at = forest.at(corner.getX() + (k & 1), corner.getZ() + (k >> 1));
                if (at != null && at.getY() == corner.getY() && isFree(world, at)) {
                    tiles.add(at);
                }
            }
            if (four ? tiles.size() < 4 : !first || tiles.isEmpty()) {
                continue;
            }
            if (seed.getCount() < tiles.size()) {
                outOfSeeds = true;
            } else if (Plants.planted(seed.getItem()).canSurvive(world, corner.above())) {
                return new Plan(slot, tiles);
            }
        }
        return null;
    }

    private static boolean isFree(ServerLevel world, BlockPos tile) {
        BlockState state = world.getBlockState(tile.above());
        return state.isAir() || state.canBeReplaced() && state.getFluidState().isEmpty();
    }

    // ---------------------------------------------------------------- Arbeit

    BlockPos restingPlace(int index) {
        return index < resting.size() ? resting.get(index) : worldPosition;
    }

    /** Sucht dem Riesen die nächste Arbeit. */
    boolean claim(ServerLevel world, Giant giant) {
        while (true) {
            BlockPos best = null;
            List<BlockPos> from = null;
            double bestDistance = Double.MAX_VALUE;
            for (List<BlockPos> jobs : List.of(trees, ripe, free)) {
                for (BlockPos tile : jobs) {
                    double distance = tile.distToCenterSqr(giant.pos.x, giant.pos.y - 0.5, giant.pos.z);
                    if (distance < bestDistance && !isTaken(giant, tile, jobs == trees)) {
                        best = tile;
                        from = jobs;
                        bestDistance = distance;
                    }
                }
            }
            if (best == null) {
                return false;
            }
            from.remove(best);
            // Vielleicht hat den Platz inzwischen schon jemand bepflanzt.
            if (from != free || plan(world, best) != null) {
                return giant.assign(this, from == trees ? Giant.Task.TREE : from == ripe ? Giant.Task.REAP : Giant.Task.SOW, best);
            }
        }
    }

    private boolean isTaken(Giant giant, BlockPos tile, boolean tree) {
        for (Giant other : herd) {
            BlockPos claimed = other == giant ? null : other.claimed();
            if (claimed != null) {
                int near = tree ? 1 : other.task() == Giant.Task.TREE ? 0 : GiantMath.sweep(other.stage());
                if (Math.abs(claimed.getX() - tile.getX()) <= near && Math.abs(claimed.getZ() - tile.getZ()) <= near) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Steht hier wirklich ein Baum und nicht die Ecke eines Holzhauses? */
    boolean isTree(ServerLevel world, BlockPos tile) {
        BlockPos base = tile.above();
        if (!world.getBlockState(base).is(WaldContent.TRUNK)) {
            return false;
        }
        if (planted.containsKey(tile) || Tree.find(world, base).grown) {
            return true;
        }
        ignored.put(tile, world.getGameTime() + IGNORE_TICKS);
        return false;
    }

    void fell(ServerLevel world, Giant giant, BlockPos tile, int remaining) {
        BlockPos base = tile.above();
        if (!world.getBlockState(base).is(WaldContent.TRUNK)) {
            return;
        }
        Tree tree = Tree.find(world, base);
        Map<Item, Integer> owed = new HashMap<>();
        for (BlockPos log : tree.logs.keySet()) {
            Item seed = planted.remove(log.below());
            if (seed != null) {
                owed.merge(seed, 1, Integer::sum);
            }
        }
        if (giant.entity() != null) {
            PacketDistributor.sendToPlayersTrackingEntity(giant.entity(), TreePacket.of(giant.entity().getId(), base, remaining, tree.shell()));
        }
        BlockState leaf = tree.leaves.values().stream().findFirst().orElse(world.getBlockState(base));
        List<ItemStack> drops = tree.fell(world, base, leaves);
        // Einen Setzling je gepflanztem Baum findet er immer wieder, sonst stünde der Wald irgendwann still.
        for (ItemStack drop : drops) {
            owed.computeIfPresent(drop.getItem(), (item, count) -> count > drop.getCount() ? count - drop.getCount() : null);
        }
        owed.forEach((item, count) -> giant.basket.add(new ItemStack(item), count));
        pack(world, giant, drops);
        giant.grow(this, world, (int) Math.ceil(tree.logs.size() * GiantConfig.GROWTH.get()));
        Vec3 at = base.getCenter();
        world.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, WaldContent.SOIL.get().defaultBlockState()), at.x, at.y - 0.3, at.z, 24, 0.4, 0.1, 0.4, 0.1);
        world.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, leaf), at.x, at.y + 3.5, at.z, 40, 1.4, 1.2, 1.4, 0.05);
        world.playSound(null, base, SoundEvents.MANGROVE_ROOTS_BREAK, SoundSource.NEUTRAL, 0.8f, 0.6f);
        world.playSound(null, base, SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.NEUTRAL, 0.6f, 0.7f);
        award(world, "first_tree");
    }

    /** Erntet und sät um das Feld herum, je nach Größe auch gleich die Nachbarfelder. */
    void tend(ServerLevel world, Giant giant, BlockPos center) {
        int reach = GiantMath.sweep(giant.stage());
        boolean worked = false;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                BlockPos tile = forest.at(center.getX() + x, center.getZ() + z);
                if (tile != null) {
                    worked |= reap(world, giant, tile);
                }
            }
        }
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                BlockPos tile = forest.at(center.getX() + x, center.getZ() + z);
                if (tile != null) {
                    worked |= sow(world, tile);
                }
            }
        }
        if (worked) {
            world.playSound(null, center, SoundEvents.CROP_PLANTED, SoundSource.NEUTRAL, 0.7f, 0.8f);
        }
    }

    private boolean reap(ServerLevel world, Giant giant, BlockPos tile) {
        BlockPos pos = tile.above();
        BlockState state = world.getBlockState(pos);
        if (state.is(WaldContent.TRUNK) || !Plants.isRipe(world, pos, state)) {
            return false;
        }
        ItemStack seed = state.getBlock().getCloneItemStack(world, pos, state);
        List<ItemStack> drops = Plants.reap(world, pos, state);
        int count = drops.stream().mapToInt(ItemStack::getCount).sum();
        if (world.getBlockState(pos).isAir() && isWanted(seed)) {
            // Gleich wieder einpflanzen, was in der Ernte steckt.
            for (ItemStack drop : drops) {
                if (drop.is(seed.getItem())) {
                    drop.shrink(1);
                    world.setBlock(pos, Plants.planted(seed.getItem()), Block.UPDATE_ALL);
                    break;
                }
            }
        }
        pack(world, giant, drops);
        giant.grow(this, world, (int) Math.ceil(count * GiantConfig.GROWTH.get()));
        world.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 6, 0.3, 0.2, 0.3, 0.05);
        return true;
    }

    private boolean isWanted(ItemStack seed) {
        for (int i = 0; i < SeedHandler.SLOTS; i++) {
            if (ItemStack.isSameItem(seeds.remembered(i), seed) && Plants.kind(seed) == Plants.Kind.CROP) {
                return true;
            }
        }
        return false;
    }

    private boolean sow(ServerLevel world, BlockPos tile) {
        Plan plan = plan(world, tile);
        if (plan == null) {
            return false;
        }
        Item seed = seeds.getStackInSlot(plan.slot).getItem();
        for (BlockPos at : plan.tiles) {
            world.setBlock(at.above(), Plants.planted(seed), Block.UPDATE_ALL);
            if (Plants.kind(new ItemStack(seed)).tree()) {
                planted.put(at.immutable(), seed);
            }
        }
        seeds.extractItem(plan.slot, plan.tiles.size(), false);
        // Das löst sonst jedes Mal eine neue Suche aus.
        dirty = false;
        return true;
    }

    private void pack(ServerLevel world, Giant giant, List<ItemStack> drops) {
        double factor = GiantMath.yield(level(Upgrade.BASKET)) * GiantConfig.YIELD.get();
        for (ItemStack drop : drops) {
            Plants.Kind kind = Plants.kind(drop);
            double count = drop.getCount() * (kind != null && kind.tree() ? 1 : factor);
            giant.basket.add(drop, (int) count + (world.random.nextDouble() < count - (int) count ? 1 : 0));
        }
    }

    /** Nimmt Ernte an: zuerst die Saatfächer, dann Kisten nebenan, dann das eigene Lager. */
    ItemStack deliver(ItemStack stack) {
        boolean wasDirty = dirty;
        ItemStack rest = ItemHandlerHelper.insertItem(seeds, stack, false);
        dirty = wasDirty;
        int before = rest.getCount();
        rest = ItemHandlerHelper.insertItemStacked(output, export(rest), false);
        rate[ticks / RATE_TICKS % RATE_PARTS] += before - rest.getCount();
        return rest;
    }

    private ItemStack export(ItemStack stack) {
        for (Direction side : Direction.values()) {
            if (stack.isEmpty()) {
                break;
            }
            if (neighbours[side.ordinal()] == null) {
                neighbours[side.ordinal()] = BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, (ServerLevel) level, worldPosition.relative(side), side.getOpposite());
            }
            IItemHandler items = neighbours[side.ordinal()].getCapability();
            if (items != null && !(level.getBlockEntity(worldPosition.relative(side)) instanceof NestBlockEntity)) {
                stack = ItemHandlerHelper.insertItemStacked(items, stack, false);
            }
        }
        return stack;
    }

    // ---------------------------------------------------------------- Herde

    public boolean addGiant(@Nullable Player player) {
        if (herd.size() >= GiantMath.herdRoom(eldest())) {
            if (player != null) {
                player.displayClientMessage(herd.size() >= GiantMath.HERD ? Component.translatable("message.waldriese.herd_full")
                        : Component.translatable("message.waldriese.herd_room", GiantMath.stageForRoom(herd.size()) + 1), true);
            }
            return false;
        }
        List<String> names = new ArrayList<>(List.of(NAMES));
        herd.forEach(giant -> names.remove(giant.name));
        Giant giant = new Giant(names.get(level.random.nextInt(names.size())), herd.size() % 3, worldPosition.above().getBottomCenter());
        herd.add(giant);
        changed();
        if (level instanceof ServerLevel world) {
            world.playSound(null, worldPosition, SoundEvents.MOSS_PLACE, SoundSource.BLOCKS, 1, 0.8f);
            world.sendParticles(ParticleTypes.HAPPY_VILLAGER, worldPosition.getX() + 0.5, worldPosition.getY() + 1.3, worldPosition.getZ() + 0.5, 20, 0.4, 0.5, 0.4, 0);
            award(world, "first_giant");
            if (herd.size() >= 2) {
                award(world, "herd");
            }
        }
        if (player != null) {
            player.displayClientMessage(Component.translatable("message.waldriese.born", giant.name), true);
        }
        return true;
    }

    public void rename(Giant giant, String name) {
        giant.name = name;
        setChanged();
    }

    public void setLook(Giant giant, int look) {
        giant.look = look;
        setChanged();
    }

    /** Knochenmehl macht ihn auch ohne Arbeit größer. */
    public void feed(Giant giant, int amount) {
        if (level instanceof ServerLevel world) {
            giant.grow(this, world, amount);
            setChanged();
        }
    }

    void celebrate(ServerLevel world, Giant giant) {
        dirty = true;
        float size = GiantMath.scale(giant.stage()) * 2;
        world.sendParticles(ParticleTypes.HAPPY_VILLAGER, giant.pos.x, giant.pos.y + size / 2, giant.pos.z, 60, size / 3, size / 3, size / 3, 0);
        world.playSound(null, BlockPos.containing(giant.pos), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.7f, 0.6f);
        for (int stage = 1; stage <= giant.stage(); stage++) {
            award(world, "stage_" + (stage + 1));
        }
        for (ServerPlayer player : world.players()) {
            if (player.blockPosition().closerThan(worldPosition, 64)) {
                player.displayClientMessage(Component.translatable("message.waldriese.grown", giant.name, Component.translatable("stage.waldriese." + (giant.stage() + 1))), true);
            }
        }
    }

    private void award(ServerLevel world, String name) {
        AdvancementHolder advancement = world.getServer().getAdvancements().get(Waldriese.id(name));
        if (advancement == null) {
            return;
        }
        for (ServerPlayer player : world.players()) {
            if (player.blockPosition().closerThan(worldPosition, 64) && !player.getAdvancements().getOrStartProgress(advancement).isDone()) {
                player.getAdvancements().award(advancement, "done");
            }
        }
    }

    // ---------------------------------------------------------------- Fenster

    public void open(Player player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new NestMenu(id, inventory, this), getBlockState().getBlock().getName()));
    }

    public void toggleLeaves() {
        leaves = !leaves;
        changed();
    }

    public void toggleThick() {
        thick = !thick;
        changed();
    }

    public void togglePaused() {
        paused = !paused;
        changed();
    }

    public void show(Player player) {
        showTicks = SHOW_TICKS;
        showTo = player.getUUID();
    }

    /** Lässt den Rand des Waldbodens und die Plätze für Bäume kurz aufleuchten. */
    private void showSoil(ServerLevel world) {
        showTicks--;
        if (showTicks % 12 != 0 || !(world.getPlayerByUUID(showTo) instanceof ServerPlayer player)) {
            return;
        }
        for (BlockPos tile : forest.tiles()) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (!forest.has(tile.getX() + side.getStepX(), tile.getZ() + side.getStepZ())) {
                    world.sendParticles(player, ParticleTypes.WAX_ON, true, tile.getX() + 0.5 + side.getStepX() * 0.45, tile.getY() + 1.15, tile.getZ() + 0.5 + side.getStepZ() * 0.45, 1, 0.1, 0, 0.1, 0);
                }
            }
            if (Math.floorMod(tile.getX() - worldPosition.getX() - gridX, grid) == 0 && Math.floorMod(tile.getZ() - worldPosition.getZ() - gridZ, grid) == 0) {
                double shift = grid == 6 ? 1 : 0.5;
                world.sendParticles(player, ParticleTypes.HAPPY_VILLAGER, true, tile.getX() + shift, tile.getY() + 1.3, tile.getZ() + shift, 3, 0.15, 0.2, 0.15, 0);
            }
        }
    }

    public Status status() {
        boolean known = false;
        boolean trees = false;
        for (int i = 0; i < SeedHandler.SLOTS; i++) {
            Plants.Kind kind = Plants.kind(seeds.remembered(i));
            known |= kind != null;
            trees |= kind != null && kind.tree();
        }
        if (herd.isEmpty()) {
            return Status.NO_GIANT;
        }
        if (forest.tiles().isEmpty()) {
            return Status.NO_SOIL;
        }
        if (paused) {
            return Status.PAUSED;
        }
        if (full) {
            return Status.FULL;
        }
        if (!known) {
            return Status.NO_SEEDS;
        }
        if (trees && spots == 0) {
            return Status.NO_SPACE;
        }
        return outOfSeeds && growing.isEmpty() && this.trees.isEmpty() && ripe.isEmpty() ? Status.OUT_OF_SEEDS : Status.FINE;
    }

    /** Alles, was das Fenster anzeigt. */
    public CompoundTag describe() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (Giant giant : herd) {
            CompoundTag one = new CompoundTag();
            one.putString("Name", giant.name);
            one.putInt("Growth", giant.growth);
            one.putInt("Cargo", giant.basket.total());
            one.putInt("Entity", giant.entity() == null ? -1 : giant.entity().getId());
            list.add(one);
        }
        tag.put("Herd", list);
        ListTag remembered = new ListTag();
        for (int i = 0; i < SeedHandler.SLOTS; i++) {
            remembered.add(seeds.remembered(i).saveOptional(level.registryAccess()));
        }
        tag.put("Seeds", remembered);
        tag.putInt("Soil", forest.tiles().size());
        tag.putInt("SoilMax", soilLimit());
        tag.putBoolean("More", forest.more);
        tag.putInt("Status", status().ordinal());
        int sum = 0;
        for (int part : rate) {
            sum += part;
        }
        tag.putInt("Rate", sum);
        tag.putInt("Spots", spots);
        tag.putBoolean("Leaves", leaves);
        tag.putBoolean("Thick", thick);
        tag.putBoolean("Paused", paused);
        return tag;
    }

    // ---------------------------------------------------------------- Speichern

    boolean isUntouched() {
        for (IItemHandler items : List.of(seeds, output, upgrades)) {
            for (int i = 0; i < items.getSlots(); i++) {
                if (!items.getStackInSlot(i).isEmpty()) {
                    return false;
                }
            }
        }
        return herd.isEmpty();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        herd.forEach(Giant::dismiss);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("SeedSlots", seeds.serializeNBT(registries));
        tag.put("Output", output.serializeNBT(registries));
        tag.put("Upgrades", upgrades.serializeNBT(registries));
        ListTag list = new ListTag();
        herd.forEach(giant -> list.add(giant.save(worldPosition, registries)));
        tag.put("Herd", list);
        ListTag saplings = new ListTag();
        planted.forEach((pos, seed) -> {
            CompoundTag one = new CompoundTag();
            BlockPos offset = pos.subtract(worldPosition);
            one.putInt("X", offset.getX());
            one.putInt("Y", offset.getY());
            one.putInt("Z", offset.getZ());
            one.putString("Seed", BuiltInRegistries.ITEM.getKey(seed).toString());
            saplings.add(one);
        });
        tag.put("Planted", saplings);
        tag.putBoolean("Leaves", leaves);
        tag.putBoolean("Thick", thick);
        tag.putBoolean("Paused", paused);
        tag.putInt("Grid", grid);
        tag.putInt("GridX", gridX);
        tag.putInt("GridZ", gridZ);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        seeds.deserializeNBT(registries, tag.getCompound("SeedSlots"));
        output.deserializeNBT(registries, tag.getCompound("Output"));
        upgrades.deserializeNBT(registries, tag.getCompound("Upgrades"));
        herd.forEach(Giant::dismiss);
        herd.clear();
        for (Tag entry : tag.getList("Herd", Tag.TAG_COMPOUND)) {
            herd.add(Giant.load((CompoundTag) entry, worldPosition, registries));
        }
        planted.clear();
        for (Tag entry : tag.getList("Planted", Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) entry;
            ResourceLocation id = ResourceLocation.tryParse(one.getString("Seed"));
            if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
                planted.put(worldPosition.offset(one.getInt("X"), one.getInt("Y"), one.getInt("Z")), BuiltInRegistries.ITEM.get(id));
            }
        }
        leaves = tag.getBoolean("Leaves");
        thick = tag.getBoolean("Thick");
        paused = tag.getBoolean("Paused");
        if (tag.contains("Grid")) {
            grid = Mth.clamp(tag.getInt("Grid"), 4, 6);
            gridX = tag.getInt("GridX");
            gridZ = tag.getInt("GridZ");
        }
        dirty = true;
    }

    /** Für Rohre und Trichter: Saat hinein, Ernte heraus. */
    private final class Pipes implements IItemHandler {
        @Override
        public int getSlots() {
            return SeedHandler.SLOTS + OUTPUT;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot < SeedHandler.SLOTS ? seeds.getStackInSlot(slot) : output.getStackInSlot(slot - SeedHandler.SLOTS);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot < SeedHandler.SLOTS ? seeds.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot < SeedHandler.SLOTS ? ItemStack.EMPTY : output.extractItem(slot - SeedHandler.SLOTS, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot < SeedHandler.SLOTS && seeds.isItemValid(slot, stack);
        }
    }
}
