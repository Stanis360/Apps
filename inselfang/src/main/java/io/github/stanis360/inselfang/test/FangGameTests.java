package io.github.stanis360.inselfang.test;

import com.mojang.logging.LogUtils;
import io.github.stanis360.inselfang.Inselfang;
import io.github.stanis360.inselfang.ModContent;
import io.github.stanis360.inselfang.block.Haul;
import io.github.stanis360.inselfang.block.HeartBlock;
import io.github.stanis360.inselfang.block.Store;
import io.github.stanis360.inselfang.block.WinchBlock;
import io.github.stanis360.inselfang.block.WinchBlockEntity;
import io.github.stanis360.inselfang.data.IslandYields;
import io.github.stanis360.inselfang.island.Island;
import io.github.stanis360.inselfang.island.IslandKind;
import io.github.stanis360.inselfang.island.IslandTemplate;
import io.github.stanis360.inselfang.item.UpgradeType;
import io.github.stanis360.inselfang.logic.FangMath;
import io.github.stanis360.inselfang.logic.Rarity;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Inselfang.ID)
@PrefixGameTestTemplate(false)
public final class FangGameTests {
    private FangGameTests() {}

    /** Jeder Test bekommt seinen eigenen Himmel, weit weg von den anderen. */
    private static WinchBlockEntity place(GameTestHelper helper, int field, int tier) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = new BlockPos(2000 + field * 400, 120, 2000);
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                level.setChunkForced((pos.getX() >> 4) + x, (pos.getZ() >> 4) + z, true);
                level.getChunk((pos.getX() >> 4) + x, (pos.getZ() >> 4) + z);
            }
        }
        level.setBlockAndUpdate(pos, ModContent.WINCH.get().defaultBlockState().setValue(WinchBlock.FACING, Direction.NORTH));
        WinchBlockEntity winch = (WinchBlockEntity) Objects.requireNonNull(level.getBlockEntity(pos));
        if (tier > 1) {
            winch.items().setStackInSlot(UpgradeType.DRUM.ordinal(), ModContent.DRUMS.get(tier - 2).toStack());
        }
        winch.toggleAutoOutput();
        return winch;
    }

    private static void fetch(GameTestHelper helper, WinchBlockEntity winch, Island island, boolean salvage) {
        WinchBlockEntity.Result result = winch.hook(winch.offer(island, 0, 80, 10), salvage);
        helper.assertTrue(result == WinchBlockEntity.Result.OK, "Fang abgelehnt: " + result);
        winch.finishHaul();
    }

    private static boolean ready(WinchBlockEntity winch) {
        return winch.phase() == WinchBlockEntity.Phase.READY;
    }

    private static Island island(IslandKind kind, int size) {
        return new Island(kind, size, Rarity.COMMON, 4711 + kind.ordinal());
    }

    private static long count(WinchBlockEntity winch, Item item) {
        Store.Entry entry = winch.store().find(new ItemStack(item));
        return entry == null ? 0 : entry.count();
    }

    @GameTest(template = "empty", timeoutTicks = 1800)
    public static void caughtIslandDocksAndYields(GameTestHelper helper) {
        WinchBlockEntity winch = place(helper, 0, 1);
        ServerLevel level = helper.getLevel();
        fetch(helper, winch, island(IslandKind.MEADOW, 1), false);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(ready(winch) && winch.docked() != null, "Insel ist noch nicht da"))
                .thenExecute(() -> {
                    IslandTemplate template = winch.docked().template(1);
                    BlockPos center = winch.docked().center;
                    template.blocks.long2ObjectEntrySet().forEach(e -> {
                        BlockState there = level.getBlockState(center.offset(BlockPos.of(e.getLongKey())));
                        helper.assertTrue(there.is(e.getValue().getBlock()), "Fehlt: " + e.getValue() + ", da steht " + there);
                    });
                    helper.assertTrue(level.getBlockState(winch.anchorPos()).is(ModContent.ANCHOR.get()), "Kein Anker");
                    helper.assertTrue(winch.yieldRate() == 0, "Ertrag ohne Herz");
                    helper.assertTrue(winch.claim(level, null), "Herz lässt sich nicht berühren");
                    helper.assertTrue(level.getBlockState(winch.heartPos()).getValue(HeartBlock.CLAIMED), "Herz sieht nicht berührt aus");
                    helper.assertFalse(winch.claim(level, null), "Herz lässt sich zweimal berühren");
                })
                .thenExecute(() -> {
                    // Zeitbeschleuniger: hundert Aufrufe in einem Tick zählen höchstens einmal.
                    winch.serverTick();
                    long before = winch.store().entries().stream().mapToLong(Store.Entry::count).sum();
                    for (int i = 0; i < 100; i++) {
                        winch.serverTick();
                    }
                    helper.assertTrue(before == winch.store().entries().stream().mapToLong(Store.Entry::count).sum(), "Zeitbeschleuniger wirkt");
                })
                .thenWaitUntil(() -> helper.assertTrue(winch.yieldRate() > 0 && winch.store().entries().size() > 2, "Kein Ertrag: " + winch.yieldRate()))
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void mergingGrowsAroundPlayerBuilds(GameTestHelper helper) {
        WinchBlockEntity winch = place(helper, 1, 6);
        ServerLevel level = helper.getLevel();
        fetch(helper, winch, island(IslandKind.SNOW, 1), false);
        BlockPos[] built = new BlockPos[2];
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(ready(winch) && winch.docked() != null, "Insel ist noch nicht da"))
                .thenExecute(() -> {
                    winch.claim(level, null);
                    IslandTemplate small = winch.docked().template(1);
                    IslandTemplate large = winch.docked().template(5);
                    // Einmal im neuen Land, einmal anstelle eines Blocks der alten Insel.
                    long fresh = large.blocks.keySet().longStream().filter(k -> !small.blocks.containsKey(k)).findFirst().orElseThrow();
                    built[0] = winch.docked().center.offset(BlockPos.of(fresh));
                    built[1] = winch.docked().center.offset(0, small.minY + 1, 0);
                    for (BlockPos pos : built) {
                        level.setBlockAndUpdate(pos, Blocks.GOLD_BLOCK.defaultBlockState());
                    }
                    fetch(helper, winch, new Island(IslandKind.SNOW, 5, Rarity.EPIC, 99), false);
                    helper.assertTrue(winch.haul().goal == Haul.Goal.MERGE, "Gleiche Art muss verschmelzen");
                })
                .thenWaitUntil(() -> helper.assertTrue(ready(winch) && winch.docked().builtSize == 5, "Insel wächst nicht"))
                .thenExecute(() -> {
                    helper.assertTrue(winch.docked().mass == 82 && winch.docked().rarity == Rarity.EPIC, "Masse " + winch.docked().mass);
                    for (BlockPos pos : built) {
                        helper.assertTrue(level.getBlockState(pos).is(Blocks.GOLD_BLOCK), "Gebautes überschrieben");
                    }
                    helper.assertTrue(level.getBlockState(winch.heartPos()).getValue(HeartBlock.CLAIMED), "Herz nach dem Wachsen verloren");
                    IslandTemplate template = winch.docked().template(5);
                    int[] wrong = {0};
                    template.blocks.long2ObjectEntrySet().forEach(e -> {
                        BlockState there = level.getBlockState(winch.docked().center.offset(BlockPos.of(e.getLongKey())));
                        wrong[0] += there.is(e.getValue().getBlock()) ? 0 : 1;
                    });
                    helper.assertTrue(wrong[0] < template.blocks.size() * 0.01, wrong[0] + " von " + template.blocks.size() + " Blöcken falsch");
                    helper.assertTrue(winch.release() == WinchBlockEntity.Result.OK, "Lässt sich nicht zerlegen");
                })
                .thenWaitUntil(() -> helper.assertTrue(winch.docked() == null && ready(winch), "Wird nicht zerlegt"))
                .thenExecute(() -> {
                    helper.assertTrue(level.getBlockState(built[0]).is(Blocks.GOLD_BLOCK), "Gebautes beim Zerlegen verloren");
                    BlockPos middle = winch.berth();
                    int left = 0;
                    for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-24, -30, -24), middle.offset(24, 40, 24))) {
                        left += level.getBlockState(pos).isAir() ? 0 : 1;
                    }
                    helper.assertTrue(left <= 3, "Reste: " + left);
                    helper.assertTrue(count(winch, ModContent.SHARD.get()) >= 82, "Zu wenig Splitter");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void salvageFillsTheStoreAndTheChestBelow(GameTestHelper helper) {
        WinchBlockEntity winch = place(helper, 2, 1);
        ServerLevel level = helper.getLevel();
        winch.items().setStackInSlot(UpgradeType.HOOKS.ordinal(), ModContent.HOOKS.toStack(2));
        helper.assertTrue(winch.hook(winch.offer(island(IslandKind.DESERT, 2), 0, 80, 10), true) == WinchBlockEntity.Result.TOO_HEAVY, "Zu große Insel gefangen");
        fetch(helper, winch, island(IslandKind.DESERT, 1), true);
        helper.assertTrue(winch.hook(winch.offer(island(IslandKind.DESERT, 1), 0, 80, 10), true) == WinchBlockEntity.Result.BUSY, "Zwei Inseln am Haken");
        long sand = IslandTemplate.of(island(IslandKind.DESERT, 1), 0, Direction.NORTH).materials().getOrDefault(Items.SAND, 0L);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(ready(winch), "Noch nicht zerlegt"))
                .thenExecute(() -> {
                    helper.assertTrue(winch.docked() == null, "Zerlegte Insel angedockt");
                    helper.assertTrue(sand > 0 && count(winch, Items.SAND) >= sand, "Sand: " + count(winch, Items.SAND) + " statt " + sand);
                    helper.assertTrue(count(winch, ModContent.SHARD.get()) >= 6, "Splitter fehlen");
                    level.setBlockAndUpdate(winch.getBlockPos().below(), Blocks.CHEST.defaultBlockState());
                    winch.toggleAutoOutput();
                })
                .thenIdle(20)
                .thenExecute(() -> {
                    ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(winch.getBlockPos().below());
                    helper.assertTrue(chest != null && !chest.isEmpty(), "Truhe bleibt leer");
                    IItemHandler side = level.getCapability(Capabilities.ItemHandler.BLOCK, winch.getBlockPos(), Direction.EAST);
                    helper.assertTrue(side.insertItem(0, new ItemStack(Items.DIRT), false).getCount() == 1, "Rohr stopft Dreck in die Winde");
                })
                .thenSucceed();
    }

    /** Fünfzig zerlegte Inseln jeder Art: Das Lager verstopft nicht und es entsteht kein zweites Bergwerk. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void endlessSalvagingStaysTidy(GameTestHelper helper) {
        WinchBlockEntity winch = place(helper, 11, 6);
        winch.items().setStackInSlot(UpgradeType.HOOKS.ordinal(), ModContent.HOOKS.toStack(8));
        int catches = 0;
        for (IslandKind kind : IslandKind.values()) {
            for (int i = 0; i < 50; i++, catches++) {
                fetch(helper, winch, new Island(kind, 5, Rarity.COMMON, 100 + i % 3), true);
                for (int tick = 0; tick < 5 && !ready(winch); tick++) {
                    winch.step();
                }
                helper.assertTrue(ready(winch), "Noch nicht zerlegt");
            }
        }
        StringBuilder rare = new StringBuilder();
        for (Store.Entry entry : winch.store().entries()) {
            helper.assertFalse(entry.item.is(Tags.Items.ORES) && !entry.item.is(Items.ANCIENT_DEBRIS), "Erz beim Zerlegen: " + entry.item);
            if (entry.item.is(Tags.Items.GEMS) || entry.item.is(Tags.Items.INGOTS) || entry.item.is(Tags.Items.RAW_MATERIALS) || entry.item.is(Tags.Items.STORAGE_BLOCKS)) {
                rare.append(' ').append(entry.item.getHoverName().getString()).append(' ').append(entry.count());
            }
        }
        LogUtils.getLogger().info("Bergung: {} Inseln, {} Sorten, Wertvolles:{}", catches, winch.store().entries().size(), rare);
        helper.assertTrue(winch.store().entries().size() < Store.MAX_TYPES, "Lager verstopft");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void oceanFillsTanksAndStaysTight(GameTestHelper helper) {
        WinchBlockEntity winch = place(helper, 3, 3);
        ServerLevel level = helper.getLevel();
        fetch(helper, winch, island(IslandKind.OCEAN, 3), false);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(ready(winch) && winch.docked() != null, "Insel ist noch nicht da"))
                .thenExecute(() -> {
                    winch.claim(level, null);
                    // Einmal am Wasser rühren, dann zeigt sich jedes Leck.
                    winch.docked().template(3).blocks.long2ObjectEntrySet().forEach(e -> {
                        BlockPos pos = winch.docked().center.offset(BlockPos.of(e.getLongKey()));
                        if (e.getValue().getBlock() instanceof LiquidBlock) {
                            level.scheduleTick(pos, level.getFluidState(pos).getType(), 1);
                        }
                    });
                })
                .thenIdle(150)
                .thenExecute(() -> {
                    BlockPos middle = winch.docked().center;
                    IslandTemplate template = winch.docked().template(3);
                    for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-14, -20, -14), middle.offset(14, 10, 14))) {
                        boolean planned = template.blocks.containsKey(pos.subtract(middle).asLong());
                        helper.assertTrue(planned || level.getFluidState(pos).isEmpty(), "Wasser läuft aus bei " + pos.subtract(middle));
                    }
                    IFluidHandler tank = level.getCapability(Capabilities.FluidHandler.BLOCK, winch.getBlockPos(), Direction.EAST);
                    helper.assertTrue(tank.drain(1000, IFluidHandler.FluidAction.EXECUTE).getAmount() == 1000, "Kein Wasser");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void autopilotFeedsTheIsland(GameTestHelper helper) {
        WinchBlockEntity winch = place(helper, 4, 2);
        winch.items().setStackInSlot(UpgradeType.AUTOPILOT.ordinal(), ModContent.AUTOPILOT.toStack());
        fetch(helper, winch, island(IslandKind.JUNGLE, 1), false);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(winch.docked() != null && winch.docked().claimed, "Steuermann berührt das Herz nicht"))
                .thenExecute(() -> winch.offer(new Island(IslandKind.JUNGLE, 2, Rarity.LEGENDARY, 5), 0, 80, 10))
                .thenWaitUntil(() -> {
                    winch.finishHaul();
                    helper.assertTrue(winch.docked().mass >= 4, "Steuermann fängt nicht");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void fullBerthIsRefused(GameTestHelper helper) {
        WinchBlockEntity winch = place(helper, 5, 1);
        for (BlockPos pos : BlockPos.betweenClosed(winch.berth().offset(-3, -3, -3), winch.berth().offset(3, 3, 3))) {
            helper.getLevel().setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        int id = winch.offer(island(IslandKind.MEADOW, 1), 0, 80, 10);
        helper.assertTrue(winch.hook(id, false) == WinchBlockEntity.Result.NO_SPACE, "Insel landet in fremden Blöcken");
        winch.moveBerth(60, 0, 0);
        helper.assertTrue(winch.hook(id, false) == WinchBlockEntity.Result.OK, "Freier Liegeplatz abgelehnt");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void saveAndLoadKeepsEverything(GameTestHelper helper) {
        WinchBlockEntity winch = place(helper, 6, 4);
        ServerLevel level = helper.getLevel();
        winch.setEnergy(5000);
        winch.hook(winch.offer(island(IslandKind.NETHER, 4), 0, 80, 10), true);
        var tag = winch.saveWithFullMetadata(level.registryAccess());
        WinchBlockEntity copy = (WinchBlockEntity) Objects.requireNonNull(net.minecraft.world.level.block.entity.BlockEntity.loadStatic(winch.getBlockPos(), winch.getBlockState(), tag, level.registryAccess()));
        helper.assertTrue(copy.tier() == 4 && copy.energy() == 5000 && copy.haul() != null && copy.haul().island.equals(winch.haul().island)
                && copy.candidates().equals(winch.candidates()), "Beim Speichern geht etwas verloren");
        helper.succeed();
    }

    /** Baut jede Art in jeder Größe mit mehreren Startwerten, ohne sie in die Welt zu setzen. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void everyBlueprintIsComplete(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        for (IslandKind kind : IslandKind.values()) {
            Set<Integer> found = new HashSet<>();
            for (int size = 1; size <= FangMath.MAX_SIZE; size++) {
                for (int seed = 0; seed < 6; seed++) {
                    Island island = new Island(kind, size, Rarity.COMMON, seed * 7919L);
                    IslandTemplate t = IslandTemplate.of(island, island.heartSlot(), Direction.NORTH);
                    String name = kind.id() + " " + size + "/" + seed + ": ";
                    t.sites.stream().filter(s -> s.landmark() != IslandTemplate.Site.NO_LANDMARK).forEach(s -> found.add(s.landmark()));
                    BlockState heart = t.blocks.get(t.heart.asLong());
                    if (heart == null || !heart.is(ModContent.HEART.get())) {
                        problems.add(name + "Herz fehlt");
                    }
                    BlockState anchor = t.blocks.get(t.anchor.asLong());
                    if (anchor == null || !anchor.is(ModContent.ANCHOR.get()) || t.blocks.containsKey(t.anchor.above().asLong())) {
                        problems.add(name + "Anker fehlt oder ist verbaut");
                    }
                    if (t.chests.isEmpty() || t.chests.stream().anyMatch(c -> !t.blocks.getOrDefault(c.pos().asLong(), Blocks.AIR.defaultBlockState()).is(Blocks.BARREL))) {
                        problems.add(name + "Fässer stimmen nicht");
                    }
                    long hearts = t.blocks.values().stream().filter(s -> s.is(ModContent.HEART.get())).count();
                    if (hearts != 1) {
                        problems.add(name + hearts + " Herzen");
                    }
                    if (openLiquid(t)) {
                        problems.add(name + "Flüssigkeit am Rand");
                    }
                    if (!walkable(t)) {
                        problems.add(name + "kein Weg vom Anker zum Herzen an Platz " + island.heartSlot() + " " + t.sites.get(island.heartSlot()).landmark());
                    }
                }
            }
            if (found.size() != 3) {
                problems.add(kind.id() + " zeigt nur Fundorte " + found);
            }
        }
        problems.forEach(p -> LogUtils.getLogger().error("Bauplan {}", p));
        helper.assertTrue(problems.isEmpty(), problems.size() + " Probleme");
        helper.succeed();
    }

    private static boolean openLiquid(IslandTemplate t) {
        return t.blocks.long2ObjectEntrySet().stream().filter(e -> e.getValue().getBlock() instanceof LiquidBlock).anyMatch(e -> {
            BlockPos pos = BlockPos.of(e.getLongKey());
            for (Direction direction : Direction.values()) {
                if (direction != Direction.UP && !t.blocks.containsKey(pos.relative(direction).asLong())) {
                    return true;
                }
            }
            return false;
        });
    }

    private static boolean passable(IslandTemplate t, BlockPos pos) {
        BlockState state = t.blocks.get(pos.asLong());
        return state == null || climbable(t, pos) || state.getBlock() instanceof DoorBlock || state.getBlock() instanceof TrapDoorBlock
                || state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).max(Direction.Axis.Y) < 0.6;
    }

    private static boolean climbable(IslandTemplate t, BlockPos pos) {
        BlockState state = t.blocks.get(pos.asLong());
        return state != null && (state.is(Blocks.LADDER) || state.is(Blocks.SCAFFOLDING) || !state.getFluidState().isEmpty());
    }

    /** Zu Fuß vom Anker in Reichweite des Herzens: Stufen, Leitern, Schwimmen und kleine Sprünge nach unten. */
    private static boolean walkable(IslandTemplate t) {
        List<BlockPos> open = new ArrayList<>(List.of(t.anchor.above()));
        Set<BlockPos> seen = new HashSet<>(open);
        for (int i = 0; i < open.size(); i++) {
            BlockPos pos = open.get(i);
            if (pos.closerThan(t.heart, 3)) {
                return true;
            }
            List<BlockPos> next = new ArrayList<>();
            boolean holds = !passable(t, pos.below()) || climbable(t, pos) || climbable(t, pos.below());
            if (!holds) {
                next.add(pos.below());
            } else {
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    next.add(pos.relative(side));
                    if (passable(t, pos.above(2))) {
                        next.add(pos.relative(side).above());
                    }
                }
                if (climbable(t, pos)) {
                    next.add(pos.above());
                }
                next.add(pos.below());
            }
            for (BlockPos to : next) {
                if (to.getY() >= t.minY && passable(t, to) && passable(t, to.above()) && seen.add(to)) {
                    open.add(to);
                }
            }
        }
        return false;
    }

    /** Nichts darf abfallen, sobald jemand daneben einen Block ändert. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void everythingHasSupport(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = place(helper, 8, 1).berth();
        Set<String> problems = new TreeSet<>();
        for (IslandKind kind : IslandKind.values()) {
            for (int seed = 0; seed < 4; seed++) {
                IslandTemplate t = IslandTemplate.of(new Island(kind, 6 - seed % 2, Rarity.COMMON, seed * 7919L), 0, Direction.NORTH);
                t.buildOrder().forEach(c -> level.setBlock(center.offset(c.pos()), c.state(), Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS));
                for (IslandTemplate.Cell cell : t.buildOrder()) {
                    BlockPos pos = center.offset(cell.pos());
                    boolean falls = cell.state().getBlock() instanceof FallingBlock && FallingBlock.isFree(level.getBlockState(pos.below()));
                    if (falls || !cell.state().canSurvive(level, pos)) {
                        problems.add(kind.id() + ": " + BuiltInRegistries.BLOCK.getKey(cell.state().getBlock()).getPath() + " auf "
                                + BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos.below()).getBlock()).getPath());
                    }
                }
                t.buildOrder().forEach(c -> level.setBlock(center.offset(c.pos()), Blocks.AIR.defaultBlockState(), Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS));
            }
        }
        problems.forEach(p -> LogUtils.getLogger().error("Bauplan {}", p));
        helper.assertTrue(problems.isEmpty(), problems.size() + " Probleme");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void dataFilesAreComplete(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (IslandKind kind : IslandKind.values()) {
            IslandYields.Yields yields = IslandYields.INSTANCE.of(kind);
            helper.assertTrue(yields.items().size() >= 7 && yields.totalWeight(1) > 0, kind.id() + " liefert zu wenig: " + yields.items().size());
            LogUtils.getLogger().info("Inhalt {}: {}", kind.id(), yields.items().stream().map(y -> BuiltInRegistries.ITEM.getKey(y.item()).getPath()).toList());
            for (String suffix : new String[] {"", "_big"}) {
                ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE, Inselfang.id("chests/" + kind.id() + suffix));
                helper.assertTrue(level.getServer().reloadableRegistries().getLootTable(key) != LootTable.EMPTY, "Beute fehlt: " + key.location());
            }
        }
        BuiltInRegistries.ITEM.stream().filter(i -> BuiltInRegistries.ITEM.getKey(i).getNamespace().equals(Inselfang.ID)).forEach(item -> {
            boolean crafted = level.getServer().getRecipeManager().getRecipes().stream().anyMatch(r -> r.value().getResultItem(level.registryAccess()).is(item));
            helper.assertTrue(crafted || item == ModContent.SHARD.get() || item instanceof BlockItem, "Kein Rezept für " + item);
        });
        for (String name : List.of("root", "first_catch", "claimed", "merged", "continent", "archipelago", "explorer", "nether", "mesa", "end", "deep", "sky")) {
            helper.assertTrue(level.getServer().getAdvancements().get(Inselfang.id(name)) != null, "Fortschritt fehlt: " + name);
        }
        helper.succeed();
    }

    /** Beim Umstellen bleibt eine Insel in Reichweite verbunden. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void movingTheWinchKeepsTheIsland(GameTestHelper helper) {
        WinchBlockEntity winch = place(helper, 7, 1);
        Level level = helper.getLevel();
        fetch(helper, winch, island(IslandKind.CHERRY, 1), false);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(ready(winch) && winch.docked() != null, "Insel ist noch nicht da"))
                .thenExecute(() -> {
                    List<ItemStack> drops = Block.getDrops(winch.getBlockState(), helper.getLevel(), winch.getBlockPos(), winch);
                    helper.assertTrue(drops.size() == 1 && drops.getFirst().is(ModContent.WINCH.asItem()), "Drops: " + drops);
                    level.removeBlock(winch.getBlockPos(), false);
                    BlockPos next = winch.getBlockPos().offset(5, 0, 3);
                    level.setBlockAndUpdate(next, winch.getBlockState());
                    BlockItem.updateCustomBlockEntityTag(level, null, next, drops.getFirst());
                    level.getBlockState(next).getBlock().setPlacedBy(level, next, level.getBlockState(next), null, drops.getFirst());
                    WinchBlockEntity moved = (WinchBlockEntity) level.getBlockEntity(next);
                    helper.assertTrue(moved.docked() != null && moved.docked().center.equals(winch.docked().center), "Insel beim Umstellen verloren");
                })
                .thenSucceed();
    }
}
