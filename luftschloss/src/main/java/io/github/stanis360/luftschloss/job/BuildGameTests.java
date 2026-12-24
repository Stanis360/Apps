package io.github.stanis360.luftschloss.job;

import com.mojang.logging.LogUtils;
import io.github.stanis360.luftschloss.Luftschloss;
import io.github.stanis360.luftschloss.build.Model;
import io.github.stanis360.luftschloss.plan.BuildKind;
import io.github.stanis360.luftschloss.plan.Carving;
import io.github.stanis360.luftschloss.plan.Finish;
import io.github.stanis360.luftschloss.plan.Lamp;
import io.github.stanis360.luftschloss.plan.Option;
import io.github.stanis360.luftschloss.plan.Plan;
import io.github.stanis360.luftschloss.plan.RoofKind;
import io.github.stanis360.luftschloss.plan.Sketch;
import io.github.stanis360.luftschloss.plan.Style;
import io.github.stanis360.luftschloss.plan.Template;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Luftschloss.ID)
@PrefixGameTestTemplate(false)
public final class BuildGameTests {
    private static final Plan HOUSE = Template.MODERN_HOUSE.plan.withFinish(Finish.CLASSIC);

    private BuildGameTests() {}

    // ---------------------------------------------------------------- Gebäude

    private static List<Plan> samples() {
        List<Plan> plans = new ArrayList<>();
        RandomSource random = RandomSource.create(7);
        for (Template template : Template.values()) {
            plans.add(template.plan);
        }
        for (BuildKind kind : BuildKind.values()) {
            if (kind == BuildKind.SKETCH) {
                continue;
            }
            for (Style style : Style.values()) {
                if (kind.maxWidth > 63 && style.ordinal() % 4 != 0) {
                    continue; // Riesige Bauten nur mit einem Teil der Stile, sonst dauert der Test ewig
                }
                Plan base = Plan.standard(kind, style, random.nextInt(1000));
                plans.add(base);
                plans.add(base.withSize(kind.minWidth, kind.minDepth, kind.minFloors).withOptions(random.nextInt(128)));
                RoofKind roof = RoofKind.values()[random.nextInt(RoofKind.values().length)];
                plans.add(base.withSize(kind.minWidth + random.nextInt(kind.maxWidth - kind.minWidth + 1), kind.minDepth + random.nextInt(kind.maxDepth - kind.minDepth + 1),
                        kind.minFloors + random.nextInt(kind.maxFloors - kind.minFloors + 1)).withRoof(roof).withAccent(random.nextInt(17) - 1)
                        .withOptions(random.nextInt(128)).withSeed(random.nextInt(1000)));
            }
            plans.add(Plan.standard(kind, Style.MODERN, 1).withSize(kind.maxWidth, kind.maxDepth, kind.maxFloors).withOptions(127));
        }
        for (int i = 0; i < 40; i++) {
            byte[] cells = new byte[Sketch.SIZE * Sketch.SIZE];
            for (int r = 0; r < 1 + random.nextInt(7); r++) {
                int x0 = random.nextInt(40);
                int z0 = random.nextInt(40);
                int type = random.nextInt(4) == 0 ? Sketch.GARDEN + random.nextInt(3) : 1 + random.nextInt(5);
                for (int x = x0; x < Math.min(48, x0 + 1 + random.nextInt(20)); x++) {
                    for (int z = z0; z < Math.min(48, z0 + 1 + random.nextInt(20)); z++) {
                        cells[z * Sketch.SIZE + x] = (byte) (type | (type < 9 && random.nextInt(60) == 0 ? Sketch.DOOR : 0));
                    }
                }
            }
            plans.add(Plan.standard(BuildKind.SKETCH, Style.values()[i % Style.values().length], i).withSketch(Sketch.of(cells)).withOptions(127));
        }
        return plans;
    }

    /** Jede Kombination ergibt ein Gebäude, in dem nichts in der Luft hängt und jeder Block bezahlt werden kann. */
    @GameTest(template = "empty", timeoutTicks = 4000)
    public static void everyPlanIsSound(GameTestHelper helper) {
        Set<String> problems = new TreeSet<>();
        Set<String> free = new TreeSet<>();
        long slowest = 0;
        int biggest = 0;
        for (Plan plan : samples()) {
            long start = System.nanoTime();
            Model model;
            try {
                model = Model.of(plan);
            } catch (RuntimeException e) {
                LogUtils.getLogger().error("Plan {}", plan, e);
                problems.add(plan.kind() + " stürzt ab: " + e);
                continue;
            }
            slowest = Math.max(slowest, (System.nanoTime() - start) / 1_000_000);
            biggest = Math.max(biggest, model.solid);
            if (model.solid < 20 && plan.kind() != BuildKind.SKETCH) {
                problems.add(plan.kind() + " ist leer");
            }
            for (Model.Cell cell : model.buildOrder()) {
                BlockState state = cell.state();
                String bad = unsupported(model, cell);
                if (bad != null) {
                    problems.add(plan.kind() + ": " + bad);
                }
                if (!state.isAir() && !(state.getBlock() instanceof LiquidBlock) && Model.material(state) == Items.AIR
                        && !(state.getBlock() instanceof DoorBlock) && !(state.getBlock() instanceof BedBlock) && !state.hasProperty(DoorBlock.HALF)) {
                    free.add(state.getBlock().toString());
                }
            }
        }
        LogUtils.getLogger().info("Luftschloss: größtes Gebäude {} Blöcke, längste Berechnung {} ms", biggest, slowest);
        problems.forEach(p -> LogUtils.getLogger().error("Luftschloss-Problem: {}", p));
        helper.assertTrue(free.isEmpty(), "Kostenlose Blöcke: " + free);
        helper.assertTrue(problems.isEmpty(), problems.size() + " Probleme, zuerst: " + (problems.isEmpty() ? "" : problems.iterator().next()));
        helper.succeed();
    }

    private static BlockState at(Model model, BlockPos pos) {
        return model.blocks.getOrDefault(pos.asLong(), Blocks.AIR.defaultBlockState());
    }

    private static String unsupported(Model model, Model.Cell cell) {
        BlockState state = cell.state();
        BlockPos pos = cell.pos();
        if (state.getBlock() instanceof LanternBlock) {
            boolean hanging = state.getValue(LanternBlock.HANGING);
            return at(model, hanging ? pos.above() : pos.below()).isAir() ? hanging ? "Laterne hängt frei" : "Laterne schwebt" : null;
        }
        if (state.getBlock() instanceof DoorBlock) {
            boolean lower = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
            BlockState other = at(model, lower ? pos.above() : pos.below());
            return !other.is(state.getBlock()) ? "halbe Tür" : lower && at(model, pos.below()).isAir() ? "Tür ohne Schwelle" : null;
        }
        if (state.getBlock() instanceof LadderBlock) {
            BlockState wall = at(model, pos.relative(state.getValue(LadderBlock.FACING).getOpposite()));
            return wall.isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, state.getValue(LadderBlock.FACING)) ? null : "Leiter ohne Wand, sondern " + wall.getBlock();
        }
        return null;
    }

    /** Von der Haustür aus kommt man in jedes Stockwerk. */
    @GameTest(template = "empty", timeoutTicks = 4000)
    public static void everyFloorIsReachable(GameTestHelper helper) {
        Set<String> problems = new TreeSet<>();
        for (BuildKind kind : List.of(BuildKind.HOUSE, BuildKind.VILLA, BuildKind.TOWER_HOUSE, BuildKind.WINDMILL, BuildKind.LIGHTHOUSE, BuildKind.PAGODA)) {
            for (Style style : List.of(Style.MODERN, Style.TIMBER, Style.DESERT, Style.NORDIC)) {
                for (int seed = 0; seed < 12; seed++) {
                    int w = kind.minWidth + (seed * 5) % Math.min(20, kind.maxWidth - kind.minWidth + 1);
                    Plan plan = Plan.standard(kind, style, seed).withSize(w, Math.max(kind.minDepth, w - 2), kind.minFloors + seed % Math.min(5, kind.maxFloors - kind.minFloors + 1))
                            .withOptions(seed % 3 == 0 ? 1 | Option.TOWER.bit() : seed % 3 == 1 ? 1 | Option.BALCONY.bit() : 1);
                    Model model = Model.of(plan);
                    int fh = kind == BuildKind.PAGODA ? 5 : 4;
                    int top = highest(model);
                    int wanted = (plan.floors() - 1) * fh + 1;
                    if (top < wanted) {
                        problems.add(kind + " " + style + " Würfel " + seed + " " + plan.width() + "x" + plan.depth() + "x" + plan.floors() + ": nur bis Höhe " + top + " statt " + wanted);
                    }
                }
            }
        }
        problems.forEach(p -> LogUtils.getLogger().error("Luftschloss-Problem: {}", p));
        helper.assertTrue(problems.isEmpty(), problems.size() + " Gebäude mit unerreichbarem Stockwerk, zuerst: " + (problems.isEmpty() ? "" : problems.iterator().next()));
        helper.succeed();
    }

    /** Alle Ebenen und Keller der Fabriken und Basen sind zu Fuß erreichbar, und nirgends ist es dunkel genug für Monster. */
    @GameTest(template = "empty", timeoutTicks = 4000)
    public static void factoriesAreReachableAndLit(GameTestHelper helper) {
        Set<String> problems = new TreeSet<>();
        List<Plan> plans = new ArrayList<>();
        for (Template template : Template.values()) {
            if (template.plan.kind().industrial() || template.plan.kind() == BuildKind.HALL) {
                plans.add(template.plan);
            }
        }
        RandomSource random = RandomSource.create(3);
        for (BuildKind kind : BuildKind.values()) {
            if (!kind.industrial()) {
                continue;
            }
            int runs = kind.maxWidth > 63 ? 6 : 24;
            for (int i = 0; i < runs; i++) {
                RoofKind roof = RoofKind.values()[i % RoofKind.values().length];
                plans.add(Plan.standard(kind, Style.values()[i % 5], i * 7).withRoof(roof).withOptions(i % 2 == 0 ? Option.CELLAR.bit() : 0)
                        .withSize(kind.minWidth + random.nextInt(kind.maxWidth - kind.minWidth + 1), kind.minDepth + random.nextInt(kind.maxDepth - kind.minDepth + 1),
                                kind.minFloors + random.nextInt(kind.maxFloors - kind.minFloors + 1)));
            }
        }
        for (Plan plan : plans) {
            Model model = Model.of(plan);
            String name = plan.kind() + " Form " + plan.seed() % 10 + " " + plan.width() + "x" + plan.depth() + "x" + plan.floors() + " Dach " + plan.roof() + ": ";
            Set<BlockPos> ways = walk(model);
            int top = ways.stream().mapToInt(BlockPos::getY).max().orElse(0);
            int low = ways.stream().mapToInt(BlockPos::getY).min().orElse(0);
            int wanted = (plan.floors() - 1) * plan.kind().storey() + 1;
            if (top < wanted) {
                problems.add(name + "nur bis Höhe " + top + " statt " + wanted);
            }
            if (plan.has(Option.CELLAR) && low != -5) {
                problems.add(name + "Keller nicht erreichbar, nur " + low);
            }
            List<BlockPos> dark = dark(model);
            if (!dark.isEmpty()) {
                problems.add(name + dark.size() + " dunkle Stellen, zuerst " + dark.getFirst().toShortString());
            }
        }
        problems.forEach(p -> LogUtils.getLogger().error("Luftschloss-Problem: {}", p));
        helper.assertTrue(problems.isEmpty(), problems.size() + " von " + plans.size() + " Fabriken fehlerhaft, zuerst: " + (problems.isEmpty() ? "" : problems.iterator().next()));
        helper.succeed();
    }

    /** Felder im Gebäude und auf dem Dach, auf denen nachts Monster entstehen könnten. */
    private static List<BlockPos> dark(Model model) {
        it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap light = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();
        Deque<BlockPos> open = new ArrayDeque<>();
        for (Model.Cell cell : model.buildOrder()) {
            int power = cell.state().getLightEmission();
            if (power > 0) {
                light.put(cell.pos().asLong(), power);
                open.add(cell.pos());
            }
        }
        while (!open.isEmpty()) {
            BlockPos pos = open.poll();
            int next = light.get(pos.asLong()) - 1;
            for (Direction side : Direction.values()) {
                BlockPos to = pos.relative(side);
                if (next > light.get(to.asLong()) && !at(model, to).isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) {
                    light.put(to.asLong(), next);
                    open.add(to);
                }
            }
        }
        List<BlockPos> dark = new ArrayList<>();
        for (Model.Cell cell : model.buildOrder()) {
            BlockState state = cell.state();
            BlockPos above = cell.pos().above();
            if (state.isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.UP) && state.canOcclude() && !(state.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock)
                    && at(model, above).isAir() && at(model, above.above()).isAir() && light.get(above.asLong()) == 0) {
                dark.add(above);
            }
        }
        return dark;
    }

    private static boolean free(Model model, BlockPos pos) {
        BlockState state = at(model, pos);
        return state.getBlock() instanceof DoorBlock || state.getBlock() instanceof net.minecraft.world.level.block.TrapDoorBlock
                || state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).max(Direction.Axis.Y) < 0.1 || state.getBlock() instanceof LadderBlock;
    }

    private static int highest(Model model) {
        return walk(model).stream().mapToInt(BlockPos::getY).max().orElse(0);
    }

    /** Alle Stellen, zu denen man von der Tür aus laufen und klettern kann. */
    private static Set<BlockPos> walk(Model model) {
        Deque<BlockPos> open = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        for (Model.Cell cell : model.buildOrder()) {
            if (cell.pos().getY() == 1 && cell.state().getBlock() instanceof DoorBlock) {
                open.add(cell.pos());
                seen.add(cell.pos());
            }
        }
        if (open.isEmpty()) { // offene Anlage ohne Tür
            for (int x = model.min.getX(); x <= model.max.getX(); x++) {
                BlockPos pos = new BlockPos(x, 1, model.max.getZ() - 1);
                if (free(model, pos) && !free(model, pos.below())) {
                    open.add(pos);
                    seen.add(pos);
                }
            }
        }
        while (!open.isEmpty()) {
            BlockPos pos = open.poll();
            List<BlockPos> next = new ArrayList<>();
            boolean ladder = at(model, pos).getBlock() instanceof LadderBlock;
            if (ladder) {
                next.add(pos.above());
                next.add(pos.below());
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos beside = pos.relative(side);
                next.add(beside);
                next.add(beside.below());
                // Eine Stufe hoch, wenn über dem Kopf Platz ist
                if (free(model, pos.above(2))) {
                    next.add(beside.above());
                }
            }
            for (BlockPos to : next) {
                boolean stand = !free(model, to.below()) || at(model, to).getBlock() instanceof LadderBlock || at(model, to.below()).getBlock() instanceof LadderBlock;
                if (!seen.contains(to) && model.blocks.containsKey(to.asLong()) && free(model, to) && free(model, to.above()) && stand) {
                    seen.add(to);
                    open.add(to);
                }
            }
        }
        return seen;
    }

    // ---------------------------------------------------------------- Bezahlen

    /** Jeder Test bekommt seinen eigenen Himmel, weit weg von den anderen. */
    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper helper, int field) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        BlockPos pos = origin(field);
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                helper.getLevel().setChunkForced((pos.getX() >> 4) + x, (pos.getZ() >> 4) + z, true);
                helper.getLevel().getChunk((pos.getX() >> 4) + x, (pos.getZ() >> 4) + z);
            }
        }
        player.moveTo(pos.getX() + 25, pos.getY(), pos.getZ());
        player.getInventory().clearContent();
        return player;
    }

    private static BlockPos origin(int field) {
        return new BlockPos(3000 + field * 300, 120, 3000);
    }

    private static Site site(ServerPlayer player, int field, Plan plan, GlobalPos link) {
        GlobalPos at = GlobalPos.of(player.level().dimension(), origin(field));
        return new Site(player.getUUID(), at, Rotation.CLOCKWISE_90, plan, true, link, Site.foundation(player.serverLevel(), at.pos(), Rotation.CLOCKWISE_90, plan));
    }

    private static boolean run(Site site, ServerPlayer player, int ticks) {
        for (int i = 0; i < ticks; i++) {
            if (site.tick(player, player.serverLevel())) {
                return true;
            }
        }
        return false;
    }

    private static void give(ServerPlayer player, Map<Item, Integer> items) {
        items.forEach((item, count) -> {
            for (int left = count; left > 0; left -= item.getDefaultMaxStackSize()) {
                ItemStack stack = new ItemStack(item, Math.min(left, item.getDefaultMaxStackSize()));
                if (!player.getInventory().add(stack)) {
                    throw new IllegalStateException("Inventar voll");
                }
            }
        });
    }

    private static Map<Item, Integer> held(ServerPlayer player) {
        Map<Item, Integer> held = new java.util.HashMap<>();
        player.getInventory().items.forEach(stack -> {
            if (!stack.isEmpty()) {
                held.merge(stack.getItem(), stack.getCount(), Integer::sum);
            }
        });
        return held;
    }

    private static int wrong(ServerLevel level, BlockPos origin, Plan plan) {
        int wrong = 0;
        for (Model.Cell cell : Model.of(plan).buildOrder()) {
            BlockState now = level.getBlockState(origin.offset(cell.pos().rotate(Rotation.CLOCKWISE_90)));
            wrong += now.getBlock() == cell.state().getBlock() ? 0 : 1;
        }
        return wrong;
    }

    private static final Plan SMALL = HOUSE.withSize(9, 9, 1).withOptions(Option.FURNITURE.bit());

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void paysExactlyAndUndoReturnsEverything(GameTestHelper helper) {
        ServerPlayer player = player(helper, 0);
        Map<Item, Integer> cost = Model.of(SMALL).materials();
        give(player, cost);
        Site site = site(player, 0, SMALL, null);
        helper.assertTrue(run(site, player, 400), "Wird nicht fertig");
        helper.assertTrue(held(player).isEmpty(), "Material übrig: " + held(player));
        int wrong = wrong(player.serverLevel(), origin(0), SMALL);
        helper.assertTrue(wrong == 0, wrong + " falsche Blöcke");
        site.undo();
        helper.assertTrue(run(site, player, 400), "Abbau wird nicht fertig");
        helper.assertTrue(held(player).equals(cost), "Zurück kam " + held(player) + " statt " + cost);
        helper.assertTrue(player.level().getBlockStates(new AABB(origin(0)).inflate(14)).allMatch(BlockState::isAir), "Es blieb etwas stehen");
        helper.assertTrue(drops(player) == 0, "Es liegen Gegenstände herum");
        helper.succeed();
    }

    private static int drops(ServerPlayer player) {
        return player.level().getEntitiesOfClass(ItemEntity.class, new AABB(player.blockPosition()).inflate(50)).stream().mapToInt(e -> e.getItem().getCount()).sum();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void waitsForMissingMaterialAndSurvivesRestart(GameTestHelper helper) {
        ServerPlayer player = player(helper, 1);
        Map<Item, Integer> cost = new java.util.HashMap<>(Model.of(SMALL).materials());
        int concrete = Objects.requireNonNull(cost.remove(Items.WHITE_CONCRETE));
        give(player, cost);
        Site site = site(player, 1, SMALL, null);
        helper.assertFalse(run(site, player, 400), "Fertig, obwohl Beton fehlt");
        helper.assertTrue(held(player).isEmpty(), "Der Rest wurde nicht verbaut: " + held(player));
        Site loaded = Site.load(site.save(), player.registryAccess().lookupOrThrow(Registries.BLOCK));
        helper.assertTrue(loaded != null, "Baustelle geht beim Speichern verloren");
        give(player, Map.of(Items.WHITE_CONCRETE, concrete));
        helper.assertTrue(run(loaded, player, 400), "Wird nach der Lieferung nicht fertig");
        helper.assertTrue(held(player).isEmpty() && wrong(player.serverLevel(), origin(1), SMALL) == 0, "Falsch gebaut nach dem Neustart");
        loaded = Objects.requireNonNull(Site.load(loaded.save(), player.registryAccess().lookupOrThrow(Registries.BLOCK)));
        loaded.undo();
        helper.assertTrue(run(loaded, player, 400), "Abbau wird nicht fertig");
        cost.put(Items.WHITE_CONCRETE, concrete);
        helper.assertTrue(held(player).equals(cost), "Zurück kam " + held(player));
        helper.succeed();
    }

    /** Umgebaute Stellen und Kisten bleiben, nichts wird verdoppelt, Ersatz wird als Ersatz zurückgegeben. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void undoNeverDuplicates(GameTestHelper helper) {
        ServerPlayer player = player(helper, 2);
        ServerLevel level = player.serverLevel();
        BlockPos chest = origin(2).above(2);
        level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        Map<Item, Integer> cost = new java.util.HashMap<>(Model.of(SMALL).materials());
        int lights = Objects.requireNonNull(cost.remove(Items.SEA_LANTERN));
        cost.put(Items.GLOWSTONE, lights);
        give(player, cost);
        Site site = site(player, 2, SMALL, null);
        helper.assertTrue(run(site, player, 400), "Wird nicht fertig");
        helper.assertTrue(level.getBlockState(chest).is(Blocks.CHEST), "Kiste überbaut");
        // Der Spieler nimmt sich einen Betonblock und ersetzt ihn durch Gold
        BlockPos taken = null;
        for (Model.Cell cell : Model.of(SMALL).buildOrder()) {
            if (cell.state().is(Blocks.WHITE_CONCRETE)) {
                taken = origin(2).offset(cell.pos().rotate(Rotation.CLOCKWISE_90));
            }
        }
        level.setBlockAndUpdate(Objects.requireNonNull(taken), Blocks.GOLD_BLOCK.defaultBlockState());
        site.undo();
        helper.assertTrue(run(site, player, 400), "Abbau wird nicht fertig");
        cost.merge(Items.WHITE_CONCRETE, -1, Integer::sum);
        helper.assertTrue(held(player).equals(cost), "Zurück kam " + held(player) + " statt " + cost);
        helper.assertTrue(level.getBlockState(taken).is(Blocks.GOLD_BLOCK) && level.getBlockState(chest).is(Blocks.CHEST), "Fremde Blöcke entfernt");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void takesFromLinkedChestAndDropsContents(GameTestHelper helper) {
        ServerPlayer player = player(helper, 3);
        ServerLevel level = player.serverLevel();
        BlockPos store = origin(3).offset(20, 0, 0);
        level.setBlockAndUpdate(store, Blocks.BARREL.defaultBlockState());
        GlobalPos link = GlobalPos.of(level.dimension(), store);
        Source source = Objects.requireNonNull(Source.at(level, link), "Fass wird nicht erkannt");
        Map<Item, Integer> cost = Model.of(SMALL).materials();
        cost.forEach((item, count) -> {
            for (int left = count; left > 0; left -= 64) {
                helper.assertTrue(source.give(new ItemStack(item, Math.min(left, 64))).isEmpty(), "Fass zu klein");
            }
        });
        Site site = site(player, 3, SMALL, link);
        helper.assertTrue(run(site, player, 400), "Wird nicht fertig");
        helper.assertTrue(cost.keySet().stream().allMatch(item -> source.count(item) == 0), "Fass nicht leer");
        site.undo();
        helper.assertTrue(run(site, player, 400), "Abbau wird nicht fertig");
        cost.forEach((item, count) -> helper.assertTrue(source.count(item) == count, item + ": " + source.count(item) + " statt " + count));
        helper.succeed();
    }

    /** Muster kosten gewöhnlichen Beton, schon gemeißelter zählt mit, und zurück kommt gewöhnlicher. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void patternsCostPlainConcrete(GameTestHelper helper) {
        ServerPlayer player = player(helper, 5);
        Plan plan = SMALL.withFinish(new Finish(Lamp.AUTO, Carving.LARGE_TILE, Carving.CHIPPED_HAZARD, Carving.PILLAR));
        Map<Item, Integer> cost = Model.of(plan).materials();
        helper.assertTrue(Objects.equals(cost.get(Items.WHITE_CONCRETE), Model.of(SMALL).materials().get(Items.WHITE_CONCRETE)), "Muster ändern den Preis: " + cost);
        Map<Item, Integer> stock = new java.util.HashMap<>(cost);
        if (Carving.LARGE_TILE.exists()) {
            helper.assertTrue(Model.of(plan).blocks.values().stream().anyMatch(s -> s.is(Carving.LARGE_TILE.block(net.minecraft.world.item.DyeColor.WHITE))), "Kein Muster im Gebäude");
            stock.merge(Items.WHITE_CONCRETE, -5, Integer::sum);
            stock.put(Carving.ZAG.block(net.minecraft.world.item.DyeColor.WHITE).asItem(), 5);
        }
        give(player, stock);
        Site site = site(player, 5, plan, null);
        helper.assertTrue(run(site, player, 400), "Wird nicht fertig");
        helper.assertTrue(held(player).isEmpty() && wrong(player.serverLevel(), origin(5), plan) == 0, "Falsch gebaut, übrig: " + held(player));
        site = Objects.requireNonNull(Site.load(site.save(), player.registryAccess().lookupOrThrow(Registries.BLOCK)));
        site.undo();
        helper.assertTrue(run(site, player, 400), "Abbau wird nicht fertig");
        helper.assertTrue(held(player).equals(cost), "Zurück kam " + held(player) + " statt " + cost);
        helper.succeed();
    }

    /** Baustellen aus der Zeit vor den Mustern lassen sich weiter abbauen. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void oldSitesStillLoad(GameTestHelper helper) {
        ServerPlayer player = player(helper, 6);
        net.minecraft.nbt.CompoundTag tag = site(player, 6, SMALL, null).save();
        tag.remove("format");
        tag.getCompound("plan").remove("finish");
        helper.assertTrue(Site.load(tag, player.registryAccess().lookupOrThrow(Registries.BLOCK)) != null, "Alte Baustelle geht verloren");
        helper.succeed();
    }

    /** Jeder Lichtblock leuchtet voll, jedes Muster ist ein ganzer Block in allen Farben. */
    @GameTest(template = "empty")
    public static void modBlocksFit(GameTestHelper helper) {
        for (Lamp lamp : Lamp.values()) {
            for (int accent = Plan.NO_ACCENT; accent < 16; accent++) {
                BlockState state = lamp.state(accent);
                helper.assertTrue(state.getLightEmission() == 15 && state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) && Model.material(state) != Items.AIR,
                        lamp + " taugt nicht: " + state + " Licht " + state.getLightEmission());
            }
        }
        for (Carving carving : Carving.choices()) {
            for (net.minecraft.world.item.DyeColor color : net.minecraft.world.item.DyeColor.values()) {
                if (carving == Carving.AUTO) {
                    continue;
                }
                net.minecraft.world.level.block.Block block = carving.block(color);
                helper.assertTrue(block.defaultBlockState().isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) && block.asItem() != Items.AIR
                        && (carving == Carving.PLAIN) == (block == Carving.PLAIN.block(color)), carving + " taugt nicht in " + color);
            }
        }
        LogUtils.getLogger().info("Luftschloss: {} Lampen, {} Muster", Lamp.choices().size(), Carving.choices().size());
        helper.succeed();
    }

    /** Am Hang reicht das Fundament bis zum Boden, in der Leere entsteht keines. */
    @GameTest(template = "empty")
    public static void foundationReachesTheGround(GameTestHelper helper) {
        ServerPlayer player = player(helper, 4);
        ServerLevel level = player.serverLevel();
        helper.assertTrue(Site.foundation(level, origin(4), Rotation.NONE, SMALL).length == 0, "Fundament in der Leere");
        level.setBlockAndUpdate(origin(4).below(4), Blocks.STONE.defaultBlockState());
        helper.assertTrue(Site.foundation(level, origin(4), Rotation.NONE, SMALL).length == 3, "Fundament hat die falsche Höhe");
        helper.succeed();
    }

    @net.minecraft.gametest.framework.GameTestGenerator
    public static Collection<net.minecraft.gametest.framework.TestFunction> networks() {
        return net.neoforged.fml.ModList.get().isLoaded("ae2") ? List.of(new net.minecraft.gametest.framework.TestFunction("ae2", "ae2_network_pays",
                Luftschloss.ID + ":empty", 1200, 0, true, MeGameTest::networkPays)) : List.of();
    }

    static ServerPlayer testPlayer(GameTestHelper helper, int field) {
        return player(helper, field);
    }

    static Site testSite(ServerPlayer player, int field, GlobalPos link) {
        return site(player, field, SMALL, link);
    }

    static Map<Item, Integer> testCost() {
        return Model.of(SMALL).materials();
    }

    static boolean testRun(Site site, ServerPlayer player) {
        return run(site, player, 400);
    }
}
