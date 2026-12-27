package io.github.stanis360.weltenbaum.block;

import io.github.stanis360.weltenbaum.ModContent;
import io.github.stanis360.weltenbaum.TreeConfig;
import io.github.stanis360.weltenbaum.data.FruitLoot;
import io.github.stanis360.weltenbaum.data.Power;
import io.github.stanis360.weltenbaum.item.ScionItem;
import io.github.stanis360.weltenbaum.item.UpgradeItem;
import io.github.stanis360.weltenbaum.item.UpgradeType;
import io.github.stanis360.weltenbaum.logic.Sort;
import io.github.stanis360.weltenbaum.logic.TreeMath;
import io.github.stanis360.weltenbaum.logic.TreeShape;
import io.github.stanis360.weltenbaum.logic.TreeShape.Cell;
import io.github.stanis360.weltenbaum.menu.HeartMenu;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;
import org.jetbrains.annotations.Nullable;

/**
 * Herz der Mod: hält Vorräte, Äste und Upgrades und lässt den Baum Block für Block nach dem Bauplan aus
 * {@link TreeShape} wachsen.
 */
public final class HeartBlockEntity extends BlockEntity implements MenuProvider {
    public static final int FEED_SLOTS = 3;
    public static final int WATER_SLOT = 3;
    public static final int FIRST_UPGRADE_SLOT = 4;
    public static final int SLOTS = FIRST_UPGRADE_SLOT + UpgradeType.HEART_COUNT;

    private static final int RIPEN_INTERVAL = 10;
    private static final int SYNC_INTERVAL = 10;
    private static final int SURROUNDINGS_INTERVAL = 100;
    private static final int SHAKE_COOLDOWN = 100;
    /** So viele Zellen werden pro Tick höchstens geprüft. */
    private static final int FAST_SCAN = 600;
    private static final int SLOW_SCAN = 40;
    private static final int PLACE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final ResourceLocation STORM_KETTLE = ResourceLocation.fromNamespaceAndPath("sturmzucht", "kettle");
    private static final Map<Long, TreeShape> SHAPES = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, TreeShape> eldest) {
            return size() > 12;
        }
    };

    public enum Status { GROWING, COMPLETE, RESHAPING, THIRSTY, HUNGRY }

    private long seed;
    private double water;
    private double nutrients;
    private final Sort[] sorts = new Sort[TreeMath.MAX_SITES];
    private final int[] quality = new int[TreeMath.MAX_SITES];
    /** Schon eingesetzte Reiser auf dem Weg zur nächsten Güte. */
    private final int[] invested = new int[TreeMath.MAX_SITES];
    private final float[][] ripeness = new float[TreeMath.MAX_SITES][TreeMath.fruitsPerCrown(TreeMath.MAX_STAGE)];
    private double crownRipeness;
    private Power power = Power.HEART;
    /** Vom Spieler weggeschlagene Stellen, die frei bleiben sollen. */
    private final IntSet cut = new IntOpenHashSet();

    /** Größe, nach deren Bauplan die Blöcke gerade in der Welt stehen. */
    private int builtStage = 1;
    /** Nach welchem Stand von {@link TreeShape} der Baum dasteht. */
    private int shapeVersion = TreeShape.VERSION;
    /** Der Umbau nach einem Update der Mod kostet weder Wasser noch Kompost. */
    private boolean freeGrowth;
    private int pruneCursor;
    @Nullable
    private TreeShape lastShape;
    /** Nur während des Umbaus nach einem Update gefüllt. */
    @Nullable
    private TreeShape outdatedShape;
    /** Bis hierher ist der Bauplan beim ersten Durchgang abgearbeitet. */
    private int built;
    private int scanCursor;
    private int fastScanLeft;
    private double growCredit;

    private Status status = Status.GROWING;
    private boolean waterNearby;
    private int rain;
    private long lastShake = -SHAKE_COOLDOWN;
    private boolean savedToItem;

    /** Nur auf dem Client: was das Menü anzeigt. */
    private int syncedStage = 1;
    private int syncedGrowth;
    private int syncedCuts;
    private final int[] syncedRipe = new int[TreeMath.MAX_SITES];

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot < FEED_SLOTS) {
                return nutrientValue(stack) > 0;
            }
            if (slot == WATER_SLOT) {
                return FluidUtil.getFluidContained(stack).filter(f -> f.is(Fluids.WATER)).isPresent();
            }
            return stack.getItem() instanceof UpgradeItem upgrade && upgrade.type.ordinal() == slot - FIRST_UPGRADE_SLOT;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot < FIRST_UPGRADE_SLOT ? 64 : UpgradeType.values()[slot - FIRST_UPGRADE_SLOT].max;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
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
            // Nur leere Eimer dürfen wieder heraus.
            boolean leftover = slot == WATER_SLOT && !items.isItemValid(slot, items.getStackInSlot(slot));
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

    private final IFluidHandler waterInput = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return new FluidStack(Fluids.WATER, (int) water);
        }

        @Override
        public int getTankCapacity(int tank) {
            return waterCapacity();
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return stack.is(Fluids.WATER);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            int accepted = resource.is(Fluids.WATER) ? Math.min(resource.getAmount(), Math.max(0, (int) (waterCapacity() - water))) : 0;
            if (action.execute() && accepted > 0) {
                water += accepted;
                setChanged();
            }
            return accepted;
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

    public HeartBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.HEART_ENTITY.get(), pos, state);
        Arrays.fill(sorts, Sort.WILD);
        Arrays.fill(quality, 1);
    }

    public static int nutrientValue(ItemStack stack) {
        for (ModContent.FertilizerTag tag : ModContent.FERTILIZERS) {
            if (stack.is(tag.tag())) {
                return tag.value();
            }
        }
        Compostable compost = stack.getItemHolder().getData(NeoForgeDataMaps.COMPOSTABLES);
        return compost == null ? 0 : Math.max(1, Math.round(compost.chance() * 100));
    }

    // ---------------------------------------------------------------- Leben im Spiel

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) {
            ensureSeed();
            TreeIndex.add(server, this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel server) {
            TreeIndex.remove(server, this);
        }
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (level instanceof ServerLevel server) {
            TreeIndex.add(server, this);
        }
    }

    /** Nachts schweben Glühwürmchen in den Farben der Äste durch die Krone, auch von weitem sichtbar. */
    public void clientTick() {
        if (level == null || !getBlockState().getValue(HeartBlock.GROWN) || !TreeLeavesBlock.isDusk(level)) {
            return;
        }
        // Im Schnitt eines alle fünf Ticks je Größe, der größte Baum bekommt also gut eines je Tick.
        for (int i = (stage() + level.random.nextInt(5)) / 5; i > 0; i--) {
            spawnFirefly();
        }
    }

    private void spawnFirefly() {
        double angle = level.random.nextDouble() * Math.PI * 2;
        double distance = Math.sqrt(level.random.nextDouble()) * (TreeShape.spread(stage()) + 3);
        double x = worldPosition.getX() + 0.5 + Math.cos(angle) * distance;
        double y = worldPosition.getY() + 1 + level.random.nextDouble() * TreeShape.height(stage());
        double z = worldPosition.getZ() + 0.5 + Math.sin(angle) * distance;
        BlockPos pos = BlockPos.containing(x, y, z);
        if (level.isLoaded(pos) && level.getBlockState(pos).isAir()) {
            int color = sorts[level.random.nextInt(sites())].color;
            level.addAlwaysVisibleParticle(TreeLeavesBlock.glimmer(color), true, x, y, z, stage() * 1.2, 0, 0);
        }
    }

    public void serverTick() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        long time = server.getGameTime() + worldPosition.asLong() % 97;
        if (time % SURROUNDINGS_INTERVAL == 0 || time % 20 == 0 && server.isRaining() != rain > 0) {
            checkSurroundings(server);
        }
        drink();
        eat();
        if (isReshaping()) {
            prune(server);
        } else {
            grow(server);
        }
        if (time % RIPEN_INTERVAL == 0) {
            ripen(server);
        }
        if (time % SYNC_INTERVAL == 0) {
            syncToViewers(server);
        }
        if (time % 40 == 0) {
            setChanged();
        }
    }

    /** Wasser in der Nähe, Regen und ein Sturm aus der Mod Sturmzucht gießen den Baum kostenlos. */
    private void checkSurroundings(ServerLevel server) {
        waterNearby = false;
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-4, -1, -4), worldPosition.offset(4, 0, 4))) {
            if (server.isLoaded(pos) && server.getFluidState(pos).is(FluidTags.WATER)) {
                waterNearby = true;
                break;
            }
        }
        rain = server.isRaining() && server.getBiome(worldPosition).value().getPrecipitationAt(worldPosition) == Biome.Precipitation.RAIN ? 1 : 0;
        int chunkX = worldPosition.getX() >> 4;
        int chunkZ = worldPosition.getZ() >> 4;
        for (int x = chunkX - 2; x <= chunkX + 2; x++) {
            for (int z = chunkZ - 2; z <= chunkZ + 2; z++) {
                LevelChunk chunk = server.getChunkSource().getChunkNow(x, z);
                if (chunk != null && chunk.getBlockEntities().values().stream()
                        .anyMatch(e -> STORM_KETTLE.equals(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(e.getType())))) {
                    rain = 2;
                }
            }
        }
    }

    private void drink() {
        int free = (waterNearby ? 3 * stage() : 0) + rain * 5 * stage();
        water = Math.min(waterCapacity(), water + free);
        ItemStack container = items.getStackInSlot(WATER_SLOT);
        if (container.isEmpty() || waterCapacity() - water < 1000) {
            return;
        }
        FluidUtil.getFluidHandler(container.copyWithCount(1)).ifPresent(handler -> {
            FluidStack drained = handler.drain(1000, IFluidHandler.FluidAction.EXECUTE);
            if (!drained.is(Fluids.WATER)) {
                return;
            }
            water += drained.getAmount();
            ItemStack rest = handler.getContainer();
            if (container.getCount() == 1) {
                items.setStackInSlot(WATER_SLOT, rest);
            } else {
                items.setStackInSlot(WATER_SLOT, container.copyWithCount(container.getCount() - 1));
                if (!rest.isEmpty() && level != null) {
                    Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), rest);
                }
            }
        });
    }

    private void eat() {
        for (int slot = 0; slot < FEED_SLOTS; slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            int value = stack.isEmpty() ? 0 : nutrientValue(stack);
            if (value > 0) {
                // Starker Dünger darf überlaufen, sonst bliebe er bei kleinen Bäumen ewig liegen.
                int fits = (int) ((nutrientCapacity() - nutrients) / value);
                int count = Math.min(stack.getCount(), Math.max(fits, nutrients < nutrientCapacity() * 0.5 ? 1 : 0));
                if (count > 0) {
                    items.extractItem(slot, count, false);
                    nutrients = Math.min(nutrientCapacity(), nutrients + (double) count * value);
                }
            }
        }
    }

    boolean feed(ItemStack stack) {
        if (nutrients >= nutrientCapacity()) {
            return false;
        }
        nutrients = Math.min(nutrientCapacity(), nutrients + nutrientValue(stack));
        if (level != null) {
            level.playSound(null, worldPosition, SoundEvents.BONE_MEAL_USE, SoundSource.BLOCKS, 1, 1);
        }
        return true;
    }

    // ---------------------------------------------------------------- Wachstum

    /** {@link #onLoad} kommt erst im nächsten Tick, der Bauplan kann schon vorher gebraucht werden. */
    private void ensureSeed() {
        if (seed == 0 && level instanceof ServerLevel server) {
            seed = server.random.nextInt(Integer.MAX_VALUE - 1) + 1;
            setChanged();
        }
    }

    /** Der Baum steht noch in einer anderen Größe oder nach einem älteren Bauplan da. */
    private boolean isReshaping() {
        return builtStage != stage() || shapeVersion != TreeShape.VERSION;
    }

    private TreeShape shape(int stage) {
        ensureSeed();
        // Der eigene Bauplan bleibt am Baum hängen. Der gemeinsame Speicher allein wäre bei vielen Bäumen ständig zu klein.
        int version = stage == builtStage ? shapeVersion : TreeShape.VERSION;
        if (version != TreeShape.VERSION) {
            if (outdatedShape == null) {
                outdatedShape = TreeShape.build(stage, seed, version);
            }
            return outdatedShape;
        }
        return currentShape(stage);
    }

    private TreeShape currentShape(int stage) {
        TreeShape mine = lastShape;
        if (mine != null && mine.stage == stage && mine.seed == seed) {
            return mine;
        }
        TreeShape found;
        synchronized (SHAPES) {
            found = SHAPES.computeIfAbsent(seed * 8 + stage, k -> TreeShape.build(stage, seed));
        }
        if (stage == builtStage) {
            lastShape = found;
        }
        return found;
    }

    private BlockPos posOf(Cell cell) {
        return worldPosition.offset(cell.x(), cell.y(), cell.z());
    }

    @Nullable
    Cell cellAt(BlockPos pos) {
        int x = pos.getX() - worldPosition.getX();
        int y = pos.getY() - worldPosition.getY();
        int z = pos.getZ() - worldPosition.getZ();
        return Math.abs(x) > 64 || Math.abs(z) > 64 ? null : shape(builtStage).at(x, y, z);
    }

    int siteAt(BlockPos pos) {
        Cell cell = cellAt(pos);
        return cell == null ? -1 : cell.site();
    }

    private BlockState stateFor(Cell cell) {
        return switch (cell.role()) {
            case WOOD -> natural(ModContent.WOOD.get());
            case INNER -> natural(ModContent.HEARTWOOD.get());
            case GLOW -> natural(ModContent.GLOW_WOOD.get());
            case PLANK -> natural(ModContent.PLANKS.get());
            case LANTERN -> natural(ModContent.LANTERN.get());
            case STEP_LOW -> ModContent.STEP.get().defaultBlockState();
            case STEP_HIGH -> ModContent.STEP.get().defaultBlockState().setValue(TreeStepBlock.HALF, Half.TOP);
            case LEAF -> natural(ModContent.LEAVES.get(sorts[cell.site()]).get());
            case DRAPE -> ModContent.DRAPES.get(sorts[cell.site()]).get().defaultBlockState();
            case DRAPE_TIP -> ModContent.DRAPES.get(sorts[cell.site()]).get().defaultBlockState().setValue(DrapeBlock.TIP, true);
            case CORD -> ModContent.CORD.get().defaultBlockState();
            case FRUIT -> ModContent.FRUITS.get(sorts[cell.site()]).get().defaultBlockState();
            case CROWN_BUD -> ModContent.CROWN_BUD.get().defaultBlockState();
        };
    }

    private static BlockState natural(Block block) {
        return block.defaultBlockState().setValue(TreePart.NATURAL, true);
    }

    private static boolean matches(BlockState current, BlockState wanted) {
        return current == wanted || current.is(wanted.getBlock())
                && (wanted.getBlock() instanceof FruitBlock || wanted.getBlock() instanceof CrownBudBlock);
    }

    private static boolean isSolid(Cell cell) {
        return switch (cell.role()) {
            case DRAPE, DRAPE_TIP, CORD, FRUIT -> false;
            default -> true;
        };
    }

    /** Beim Größenwechsel verschwindet erst, was im neuen Bauplan fehlt, von oben nach unten. */
    private void prune(ServerLevel server) {
        status = Status.RESHAPING;
        TreeShape old = shape(builtStage);
        TreeShape next = currentShape(stage());
        int size = old.cells.size();
        int changes = Math.max(4, size / 60);
        for (int scans = 0; scans < FAST_SCAN * 2 && changes > 0 && pruneCursor < size; scans++, pruneCursor++) {
            Cell cell = old.cells.get(size - 1 - pruneCursor);
            BlockPos pos = posOf(cell);
            if (!server.isInWorldBounds(pos)) {
                continue;
            }
            if (!server.isLoaded(pos)) {
                return;
            }
            Cell kept = next.at(cell.x(), cell.y(), cell.z());
            if (kept != null && kept.role() == cell.role() && cell.role() != TreeShape.Role.FRUIT) {
                continue;
            }
            if (TreePart.grown(server.getBlockState(pos))) {
                server.setBlock(pos, Blocks.AIR.defaultBlockState(), PLACE_FLAGS);
                changes--;
            }
        }
        if (pruneCursor >= size) {
            if (builtStage == stage()) {
                finishUpdate(old, next);
            } else {
                startBuilding(stage());
            }
        }
    }

    /** Gleiche Größe, neuer Bauplan: Früchte und herausgeschnittene Fenster bleiben erhalten. */
    private void finishUpdate(TreeShape old, TreeShape next) {
        IntSet windows = new IntOpenHashSet();
        for (Cell cell : next.cells) {
            boolean widened = old.at(cell.x(), cell.y(), cell.z()) == null && Arrays.stream(Direction.values())
                    .anyMatch(d -> isCut(old, cell.x() + d.getStepX(), cell.y() + d.getStepY(), cell.z() + d.getStepZ()));
            if (widened || cut.contains(cell.key())) {
                windows.add(cell.key());
            }
        }
        cut.clear();
        cut.addAll(windows);
        shapeVersion = TreeShape.VERSION;
        outdatedShape = null;
        freeGrowth = true;
        pruneCursor = 0;
        built = 0;
        scanCursor = 0;
        setChanged();
    }

    private boolean isCut(TreeShape shape, int x, int y, int z) {
        Cell cell = shape.at(x, y, z);
        return cell != null && cut.contains(cell.key());
    }

    private void startBuilding(int stage) {
        builtStage = stage;
        shapeVersion = TreeShape.VERSION;
        outdatedShape = null;
        freeGrowth = false;
        syncToAll();
        pruneCursor = 0;
        built = 0;
        scanCursor = 0;
        cut.clear();
        for (float[] crown : ripeness) {
            Arrays.fill(crown, 0);
        }
        setChanged();
    }

    private void grow(ServerLevel server) {
        TreeShape shape = shape(builtStage);
        int size = shape.cells.size();
        if (built < size) {
            double rate = TreeMath.blocksPerTick(builtStage, upgrades(UpgradeType.FERTILIZER)) * TreeConfig.GROWTH_SPEED.get();
            if (freeGrowth) {
                rate = Math.max(rate, size / 600.0);
            }
            growCredit = Math.min(growCredit + rate, Math.max(1, rate * 2));
            status = Status.GROWING;
            for (int scans = 0; scans < FAST_SCAN && built < size; scans++) {
                Result result = visit(server, shape.cells.get(built), growCredit >= 1);
                if (result == Result.WAIT) {
                    break;
                }
                built++;
                if (result == Result.PLACED) {
                    growCredit--;
                    growEffect(server, shape.cells.get(built - 1));
                }
            }
            if (built > 0 && !getBlockState().getValue(HeartBlock.GROWN)) {
                server.setBlock(worldPosition, getBlockState().setValue(HeartBlock.GROWN, true), Block.UPDATE_CLIENTS);
            }
            return;
        }
        freeGrowth = false;
        if (status == Status.GROWING || status == Status.RESHAPING) {
            status = Status.COMPLETE;
        }
        // Fertige Bäume heilen Lücken langsam nach. Nach dem Veredeln läuft derselbe Durchgang schnell.
        int scans = fastScanLeft > 0 ? FAST_SCAN : SLOW_SCAN;
        fastScanLeft = Math.max(0, fastScanLeft - scans);
        int placed = 0;
        for (int i = 0; i < scans && placed < 60; i++) {
            if (scanCursor >= size) {
                scanCursor = 0;
            }
            if (visit(server, shape.cells.get(scanCursor++), true) == Result.PLACED) {
                placed++;
            }
        }
    }

    /** {@code RECOLORED} ersetzt einen eigenen Block, das kostet weder Zeit noch Vorräte. */
    private enum Result { SKIPPED, PLACED, RECOLORED, WAIT }

    private Result visit(ServerLevel server, Cell cell, boolean mayPlace) {
        BlockPos pos = posOf(cell);
        if (!server.isInWorldBounds(pos) || cut.contains(cell.key())) {
            return Result.SKIPPED;
        }
        if (!server.isLoaded(pos)) {
            return Result.WAIT;
        }
        BlockState current = server.getBlockState(pos);
        BlockState wanted = stateFor(cell);
        if (matches(current, wanted)) {
            return Result.SKIPPED;
        }
        boolean own = TreePart.grown(current);
        if (!own && !current.isAir() && !(current.canBeReplaced() && current.getFluidState().isEmpty())) {
            return Result.SKIPPED;
        }
        if (own) {
            place(server, cell, pos, wanted);
            return Result.RECOLORED;
        }
        if (!mayPlace) {
            return Result.WAIT;
        }
        double upkeep = freeGrowth ? 0 : TreeConfig.UPKEEP.get() * TreeMath.upkeepFactor(upgrades(UpgradeType.ROOTS));
        double waterCost = TreeMath.WATER_PER_BLOCK * upkeep;
        double foodCost = TreeMath.nutrientsPerBlock(builtStage) * upkeep;
        if (water < waterCost) {
            status = Status.THIRSTY;
            return Result.WAIT;
        }
        if (nutrients < foodCost) {
            status = Status.HUNGRY;
            return Result.WAIT;
        }
        if (isSolid(cell) && !server.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty()) {
            return Result.SKIPPED;
        }
        place(server, cell, pos, wanted);
        water -= waterCost;
        nutrients -= foodCost;
        return Result.PLACED;
    }

    /** Früchte kommen in der Reife zurück, die der Baum sich gemerkt hat. */
    private void place(ServerLevel server, Cell cell, BlockPos pos, BlockState wanted) {
        server.setBlock(pos, wanted, PLACE_FLAGS);
        if (cell.role() == TreeShape.Role.FRUIT) {
            setAge(server, cell, ripeness[cell.site()][shape(builtStage).fruits.get(cell.site()).indexOf(cell)]);
        } else if (cell.role() == TreeShape.Role.CROWN_BUD) {
            setAge(server, cell, crownRipeness);
        }
    }

    private void growEffect(ServerLevel server, Cell cell) {
        BlockPos pos = posOf(cell);
        if (cell.role() == TreeShape.Role.LEAF) {
            if (server.random.nextInt(3) == 0) {
                server.sendParticles(TreeLeavesBlock.petal(sorts[cell.site()]), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2, 0.6, 0.6, 0.6, 0);
            }
        } else if (server.random.nextInt(6) == 0) {
            server.playSound(null, pos, SoundEvents.CHERRY_WOOD_PLACE, SoundSource.BLOCKS, 0.35f, 0.7f + server.random.nextFloat() * 0.4f);
        }
    }

    // ---------------------------------------------------------------- Früchte

    private void ripen(ServerLevel server) {
        if (isReshaping()) {
            return;
        }
        TreeShape shape = shape(builtStage);
        int fertilizer = upgrades(UpgradeType.FERTILIZER);
        double upkeep = TreeConfig.UPKEEP.get() * TreeMath.upkeepFactor(upgrades(UpgradeType.ROOTS));
        boolean thirsty = false;
        boolean hungry = false;
        for (int site = 0; site < sites(); site++) {
            Sort sort = sorts[site];
            List<Cell> fruits = shape.fruits.get(site);
            boolean[] growing = new boolean[fruits.size()];
            int count = 0;
            for (int i = 0; i < fruits.size(); i++) {
                BlockPos pos = posOf(fruits.get(i));
                growing[i] = ripeness[site][i] < 1 && server.isLoaded(pos) && server.getBlockState(pos).is(ModContent.FRUITS.get(sort).get());
                count += growing[i] ? 1 : 0;
            }
            if (count == 0) {
                continue;
            }
            double full = TreeMath.ripenPerTick(sort, fertilizer, true) * TreeConfig.RIPEN_SPEED.get() * RIPEN_INTERVAL;
            double waterCost = count * full * TreeMath.WATER_PER_FRUIT * upkeep;
            double foodCost = count * full * sort.need * upkeep;
            boolean dry = water < waterCost;
            boolean empty = nutrients < foodCost;
            thirsty |= dry;
            hungry |= empty;
            if (!dry && !empty) {
                water -= waterCost;
                nutrients -= foodCost;
            }
            float step = (float) (dry || empty ? full * 0.25 : full);
            for (int i = 0; i < growing.length; i++) {
                if (growing[i]) {
                    // Leicht versetzt, damit nicht der ganze Baum auf einen Schlag reif ist.
                    ripeness[site][i] = Math.min(1, ripeness[site][i] + step * (0.7f + server.random.nextFloat() * 0.6f));
                    setAge(server, fruits.get(i), ripeness[site][i]);
                }
            }
        }
        if (built >= shape.cells.size()) {
            status = thirsty ? Status.THIRSTY : hungry ? Status.HUNGRY : Status.COMPLETE;
        }
        if (shape.crownBud != null && crownRipeness < 1) {
            BlockPos pos = posOf(shape.crownBud);
            if (server.isLoaded(pos) && server.getBlockState(pos).is(ModContent.CROWN_BUD.get())) {
                crownRipeness = Math.min(1, crownRipeness + TreeMath.crownFruitPerTick(builtStage, fertilizer)
                        * TreeConfig.RIPEN_SPEED.get() * RIPEN_INTERVAL);
                setAge(server, shape.crownBud, crownRipeness);
            }
        }
    }

    private void setAge(ServerLevel server, Cell cell, double value) {
        BlockPos pos = posOf(cell);
        BlockState state = server.getBlockState(pos);
        int age = value >= 1 ? 3 : (int) (value * 3);
        if (state.hasProperty(FruitBlock.AGE) && state.getValue(FruitBlock.AGE) != age) {
            server.setBlock(pos, state.setValue(FruitBlock.AGE, age), PLACE_FLAGS);
        }
    }

    /** Erntet eine Frucht, falls sie reif ist. Selten fällt dabei ein Pfropfreis ab. */
    private List<ItemStack> harvest(ServerLevel server, int site, int index) {
        if (ripeness[site][index] < 1) {
            return List.of();
        }
        ripeness[site][index] = 0;
        setChanged();
        Cell cell = shape(builtStage).fruits.get(site).get(index);
        setAge(server, cell, 0);
        Sort sort = sorts[site];
        double amount = TreeMath.fruitsPerHarvest(quality[site], upgrades(UpgradeType.SWEETNESS)) * TreeConfig.FRUIT_YIELD.get();
        int count = (int) amount + (server.random.nextDouble() < amount - (int) amount ? 1 : 0);
        List<ItemStack> out = new ArrayList<>();
        FruitLoot.addStacks(out, ModContent.FRUIT_ITEMS.get(sort).toStack(), count);
        double chance = TreeMath.SCION_CHANCE * TreeConfig.SCION_CHANCE.get();
        List<Sort> crossings = crossings(site);
        if (!crossings.isEmpty() && server.random.nextDouble() < chance) {
            out.add(ScionItem.of(crossings.get(server.random.nextInt(crossings.size())), 1));
        }
        if (sort != Sort.WILD && server.random.nextDouble() < chance / 2) {
            out.add(ScionItem.of(sort, 1));
        }
        BlockPos pos = posOf(cell);
        server.sendParticles(TreeLeavesBlock.petal(sort), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0);
        return out;
    }

    List<ItemStack> harvestAt(BlockPos pos) {
        Cell cell = cellAt(pos);
        if (cell == null || cell.role() != TreeShape.Role.FRUIT || !(level instanceof ServerLevel server)) {
            return List.of();
        }
        server.playSound(null, pos, SoundEvents.CAVE_VINES_PICK_BERRIES, SoundSource.BLOCKS, 1, 0.8f + server.random.nextFloat() * 0.4f);
        return harvest(server, cell.site(), shape(builtStage).fruits.get(cell.site()).indexOf(cell));
    }

    ItemStack harvestCrownFruit() {
        TreeShape shape = shape(builtStage);
        if (crownRipeness < 1 || shape.crownBud == null || !(level instanceof ServerLevel server)) {
            return ItemStack.EMPTY;
        }
        crownRipeness = 0;
        setAge(server, shape.crownBud, 0);
        server.playSound(null, posOf(shape.crownBud), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.5f, 1.2f);
        setChanged();
        return ModContent.CROWN_FRUITS.get(power).toStack();
    }

    /** Eine Ernte für den Korb. */
    record Pick(BlockPos pos, Sort sort, List<ItemStack> stacks) {}

    @Nullable
    Pick pickRipe(int start) {
        if (!(level instanceof ServerLevel server) || isReshaping()) {
            return null;
        }
        int perCrown = TreeMath.fruitsPerCrown(builtStage);
        int total = sites() * perCrown;
        for (int n = 0; n < total; n++) {
            // Quer durch alle Kronen, damit bei knappem Tempo jede Sorte drankommt.
            int k = Math.floorMod(start + n, total);
            int site = k % sites();
            int index = k / sites();
            if (index < shape(builtStage).fruits.get(site).size() && ripeness[site][index] >= 1) {
                BlockPos pos = posOf(shape(builtStage).fruits.get(site).get(index));
                if (server.isLoaded(pos)) {
                    return new Pick(pos, sorts[site], harvest(server, site, index));
                }
            }
        }
        return null;
    }

    /** Am Stamm rütteln: Alles Reife fällt herunter und landet beim Spieler, nicht in der Leere. */
    void shake(ServerPlayer player) {
        ServerLevel server = player.serverLevel();
        if (server.getGameTime() - lastShake < SHAKE_COOLDOWN || isReshaping()) {
            return;
        }
        lastShake = server.getGameTime();
        Map<Item, Integer> totals = new LinkedHashMap<>();
        TreeShape shape = shape(builtStage);
        int fruits = 0;
        for (int site = 0; site < sites(); site++) {
            for (int i = 0; i < shape.fruits.get(site).size(); i++) {
                if (ripeness[site][i] >= 1) {
                    fruits++;
                    harvest(server, site, i).forEach(stack -> totals.merge(stack.getItem(), stack.getCount(), Integer::sum));
                }
            }
            TreeShape.Center c = shape.centers.get(site);
            server.sendParticles(player, TreeLeavesBlock.petal(sorts[site]), true, worldPosition.getX() + c.x(), worldPosition.getY() + c.y() - c.height() * 0.6,
                    worldPosition.getZ() + c.z(), 40, c.radius() * 0.6, c.height() * 0.3, c.radius() * 0.6, 0);
        }
        List<ItemStack> stacks = new ArrayList<>();
        totals.forEach((item, count) -> FruitLoot.addStacks(stacks, new ItemStack(item), count));
        stacks.forEach(stack -> ItemHandlerHelper.giveItemToPlayer(player, stack));
        server.playSound(null, player.blockPosition(), SoundEvents.CHERRY_LEAVES_BREAK, SoundSource.BLOCKS, 2, 0.6f);
        server.playSound(null, player.blockPosition(), SoundEvents.AZALEA_LEAVES_FALL, SoundSource.BLOCKS, 2, 0.8f);
        player.displayClientMessage(fruits == 0 ? Component.translatable("message.weltenbaum.shake.none")
                : Component.translatable("message.weltenbaum.shake", fruits), true);
    }

    // ---------------------------------------------------------------- Veredeln

    /** Welche neuen Sorten dieser Ast mit seinen Nachbarn hervorbringen kann. */
    public List<Sort> crossings(int site) {
        List<Sort> out = new ArrayList<>();
        for (int other = 0; other < sites(); other++) {
            Sort sort = TreeMath.areNeighbors(site, other, sites()) ? Sort.cross(sorts[site], sorts[other]) : null;
            if (sort != null && sort.minStage <= stage() && !out.contains(sort)) {
                out.add(sort);
            }
        }
        return out;
    }

    /** Setzt Pfropfreiser auf einen Ast. Eine fremde Sorte ersetzt die alte, dieselbe Sorte steigert die Güte. */
    public void graft(Player player, ItemStack stack, int site, int max) {
        if (!(stack.getItem() instanceof ScionItem scion) || site < 0 || site >= sites()) {
            return;
        }
        Sort sort = scion.sort;
        if (sort.minStage > stage()) {
            player.displayClientMessage(Component.translatable("message.weltenbaum.graft.stage", sort.minStage), true);
            return;
        }
        int used = 0;
        int count = Math.min(max, stack.getCount());
        if (sorts[site] != sort) {
            returnScions(player, site);
            sorts[site] = sort;
            quality[site] = 1;
            invested[site] = 0;
            Arrays.fill(ripeness[site], 0);
            // Der schnelle Durchgang färbt die Krone um. Ein wachsender Baum fängt dafür unten neu an.
            fastScanLeft = shape(builtStage).cells.size();
            if (built < fastScanLeft) {
                built = Math.min(built, firstCellOf(site));
            }
            used++;
        }
        while (used < count && quality[site] < TreeMath.MAX_QUALITY) {
            used++;
            if (++invested[site] >= TreeMath.scionsForNextQuality(quality[site])) {
                invested[site] = 0;
                quality[site]++;
            }
        }
        if (used == 0) {
            player.displayClientMessage(Component.translatable("message.weltenbaum.graft.max"), true);
            return;
        }
        stack.consume(used, player);
        setChanged();
        syncToAll();
        player.displayClientMessage(Component.translatable("message.weltenbaum.graft", ScionItem.sortName(sort), quality[site], TreeMath.MAX_QUALITY), true);
        if (level instanceof ServerLevel server) {
            server.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 0.8f + quality[site] * 0.1f);
            List<TreeShape.Center> centers = shape(builtStage).centers;
            if (site >= centers.size()) {
                return; // Der Baum wächst gerade um, diesen Ast gibt es noch nicht.
            }
            TreeShape.Center c = centers.get(site);
            server.sendParticles(TreeLeavesBlock.petal(sort), worldPosition.getX() + c.x(), worldPosition.getY() + c.y(), worldPosition.getZ() + c.z(),
                    60, c.radius() * 0.7, c.height() * 0.6, c.radius() * 0.7, 0);
        }
    }

    private int firstCellOf(int site) {
        List<Cell> cells = shape(builtStage).cells;
        for (int i = 0; i < cells.size(); i++) {
            if (cells.get(i).site() == site) {
                return i;
            }
        }
        return cells.size();
    }

    private void returnScions(Player player, int site) {
        if (sorts[site] == Sort.WILD) {
            return;
        }
        int total = 1 + invested[site];
        for (int q = 1; q < quality[site]; q++) {
            total += TreeMath.scionsForNextQuality(q);
        }
        ItemHandlerHelper.giveItemToPlayer(player, ScionItem.of(sorts[site], total));
    }

    // ---------------------------------------------------------------- Eingriffe

    void cut(BlockPos pos) {
        Cell cell = cellAt(pos);
        if (cell != null) {
            cut.add(cell.key());
            setChanged();
        }
    }

    public void healCuts() {
        cut.clear();
        fastScanLeft = shape(builtStage).cells.size();
        setChanged();
    }

    public void setPower(Power newPower) {
        power = newPower;
        setChanged();
    }

    /** Für den Befehl {@code /weltenbaum fertig}: Vorräte füllen und alles sofort wachsen lassen. */
    public void finishNow(ServerLevel server) {
        while (isReshaping()) {
            int before = pruneCursor;
            prune(server);
            if (isReshaping() && pruneCursor == before) {
                return;
            }
        }
        for (Cell cell : shape(builtStage).cells) {
            nutrients = nutrientCapacity();
            water = waterCapacity();
            visit(server, cell, true);
        }
        built = shape(builtStage).cells.size();
        for (float[] crown : ripeness) {
            Arrays.fill(crown, 0.995f);
        }
        crownRipeness = 0.9999;
        server.setBlock(worldPosition, getBlockState().setValue(HeartBlock.GROWN, true), Block.UPDATE_CLIENTS);
        setChanged();
    }

    boolean isWorthKeeping() {
        savedToItem = true;
        for (int i = 0; i < SLOTS; i++) {
            if (!items.getStackInSlot(i).isEmpty()) {
                return true;
            }
        }
        for (Sort sort : sorts) {
            if (sort != Sort.WILD) {
                return true;
            }
        }
        return false;
    }

    /** Ohne Herz verschwindet der gewachsene Baum. Gebautes bleibt stehen. */
    void witherAway() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        TreeIndex.remove(server, this);
        for (int stage : new int[] {builtStage, stage()}) {
            for (Cell cell : shape(stage).cells) {
                BlockPos pos = posOf(cell);
                if (server.isLoaded(pos) && TreePart.grown(server.getBlockState(pos))) {
                    server.setBlock(pos, Blocks.AIR.defaultBlockState(), PLACE_FLAGS);
                }
            }
        }
        for (int i = 0; i < SLOTS && !savedToItem; i++) {
            Containers.dropItemStack(server, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), items.getStackInSlot(i));
        }
    }

    // ---------------------------------------------------------------- Werte

    public int stage() {
        if (level != null && level.isClientSide) {
            return syncedStage;
        }
        return items.getStackInSlot(FIRST_UPGRADE_SLOT).getItem() instanceof UpgradeItem ring && ring.type == UpgradeType.RING ? ring.stage : 1;
    }

    public int upgrades(UpgradeType type) {
        return Math.min(type.max, items.getStackInSlot(FIRST_UPGRADE_SLOT + type.ordinal()).getCount());
    }

    public int sites() {
        return TreeMath.sites(stage());
    }

    public Sort sort(int site) {
        return sorts[site];
    }

    public int quality(int site) {
        return quality[site];
    }

    public int invested(int site) {
        return invested[site];
    }

    public int ripeFruits(int site) {
        if (level != null && level.isClientSide) {
            return syncedRipe[site];
        }
        int count = 0;
        for (float value : ripeness[site]) {
            count += value >= 1 ? 1 : 0;
        }
        return count;
    }

    public double crownRipeness() {
        return crownRipeness;
    }

    public Power power() {
        return power;
    }

    public Status status() {
        return status;
    }

    public int water() {
        return (int) water;
    }

    public int waterCapacity() {
        return TreeMath.waterCapacity(stage());
    }

    public int nutrients() {
        return (int) nutrients;
    }

    public int nutrientCapacity() {
        return TreeMath.nutrientCapacity(stage());
    }

    /** Fortschritt zur aktuellen Größe in Promille. */
    public int growth() {
        if (level != null && level.isClientSide) {
            return syncedGrowth;
        }
        return isReshaping() ? 0 : (int) (built * 1000L / shape(builtStage).cells.size());
    }

    public int cuts() {
        return level != null && level.isClientSide ? syncedCuts : cut.size();
    }

    /** Waagerechter Abstand, aus dem sich das Menü noch bedienen lässt. */
    public boolean isUsableFrom(Player player) {
        return !isRemoved() && Math.hypot(player.getX() - worldPosition.getX(), player.getZ() - worldPosition.getZ()) < 48
                && player.getY() - worldPosition.getY() < 128 && player.getY() - worldPosition.getY() > -48;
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

    // ---------------------------------------------------------------- Menü, Speichern, Abgleich

    @Override
    public Component getDisplayName() {
        return Component.translatable("gui.weltenbaum.title");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.send(getUpdatePacket());
        }
        return new HeartMenu(id, inventory, this);
    }

    /** Größe und Sorten für alle in der Nähe, damit die Glühwürmchen die richtigen Farben haben. */
    private void syncToAll() {
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void syncToViewers(ServerLevel server) {
        for (ServerPlayer player : server.players()) {
            if (player.containerMenu instanceof HeartMenu menu && menu.heart == this) {
                player.connection.send(getUpdatePacket());
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveCommon(tag);
        tag.put("items", items.serializeNBT(registries));
        tag.putLong("seed", seed);
        tag.putLong("home", worldPosition.asLong());
        tag.putInt("built_stage", builtStage);
        tag.putInt("shape_version", shapeVersion);
        tag.putBoolean("free_growth", freeGrowth);
        tag.putInt("built", built);
        tag.putInt("prune", pruneCursor);
        tag.putIntArray("cut", cut.toIntArray());
        int perCrown = ripeness[0].length;
        int[] ripe = new int[TreeMath.MAX_SITES * perCrown];
        for (int i = 0; i < ripe.length; i++) {
            ripe[i] = Float.floatToIntBits(ripeness[i / perCrown][i % perCrown]);
        }
        tag.putIntArray("ripeness", ripe);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        loadCommon(tag);
        if (tag.contains("synced_stage")) {
            syncedStage = tag.getInt("synced_stage");
            syncedGrowth = tag.getInt("synced_growth");
            syncedCuts = tag.getInt("synced_cuts");
            int[] ripe = tag.getIntArray("synced_ripe");
            System.arraycopy(ripe, 0, syncedRipe, 0, Math.min(ripe.length, syncedRipe.length));
            return;
        }
        if (tag.contains("items")) {
            items.deserializeNBT(registries, tag.getCompound("items"));
        }
        seed = tag.getLong("seed");
        builtStage = Math.clamp(tag.getInt("built_stage"), 1, TreeMath.MAX_STAGE);
        built = tag.getInt("built");
        // Bis 0.2.0 stand keine Nummer dabei, das ergibt die alte 0.
        shapeVersion = Math.clamp(tag.getInt("shape_version"), 0, TreeShape.VERSION);
        freeGrowth = tag.getBoolean("free_growth");
        outdatedShape = null;
        pruneCursor = tag.getInt("prune");
        cut.clear();
        for (int key : tag.getIntArray("cut")) {
            cut.add(key);
        }
        int perCrown = ripeness[0].length;
        int[] ripe = tag.getIntArray("ripeness");
        for (int i = 0; i < Math.min(ripe.length, TreeMath.MAX_SITES * perCrown); i++) {
            ripeness[i / perCrown][i % perCrown] = Float.intBitsToFloat(ripe[i]);
        }
        if (tag.contains("home") && tag.getLong("home") != worldPosition.asLong()) {
            // Umgepflanzt: Der Baum steht hier noch nicht und wächst neu hoch.
            startBuilding(stage());
        }
    }

    private void saveCommon(CompoundTag tag) {
        tag.putDouble("water", water);
        tag.putDouble("nutrients", nutrients);
        tag.putDouble("crown_ripeness", crownRipeness);
        tag.putString("power", power.id());
        tag.putInt("status", status.ordinal());
        tag.putString("sorts", String.join(",", Arrays.stream(sorts).map(Sort::id).toList()));
        tag.putIntArray("quality", quality.clone());
        tag.putIntArray("invested", invested.clone());
    }

    private void loadCommon(CompoundTag tag) {
        water = tag.getDouble("water");
        nutrients = tag.getDouble("nutrients");
        crownRipeness = tag.getDouble("crown_ripeness");
        for (Power candidate : Power.values()) {
            if (candidate.id().equals(tag.getString("power"))) {
                power = candidate;
            }
        }
        status = Status.values()[Math.clamp(tag.getInt("status"), 0, Status.values().length - 1)];
        String[] names = tag.getString("sorts").split(",");
        int[] savedQuality = tag.getIntArray("quality");
        int[] savedInvested = tag.getIntArray("invested");
        for (int i = 0; i < TreeMath.MAX_SITES; i++) {
            sorts[i] = Sort.WILD;
            for (Sort sort : Sort.values()) {
                if (i < names.length && sort.id().equals(names[i])) {
                    sorts[i] = sort;
                }
            }
            quality[i] = i < savedQuality.length ? Math.clamp(savedQuality[i], 1, TreeMath.MAX_QUALITY) : 1;
            invested[i] = i < savedInvested.length ? savedInvested[i] : 0;
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveCommon(tag);
        tag.putInt("synced_stage", stage());
        tag.putInt("synced_growth", growth());
        tag.putInt("synced_cuts", cut.size());
        int[] ripe = new int[TreeMath.MAX_SITES];
        for (int i = 0; i < ripe.length; i++) {
            ripe[i] = ripeFruits(i);
        }
        tag.putIntArray("synced_ripe", ripe);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
