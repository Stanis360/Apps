package io.github.stanis360.atomwerk.test;

import io.github.stanis360.atomwerk.Atomwerk;
import io.github.stanis360.atomwerk.Content;
import io.github.stanis360.atomwerk.Element;
import io.github.stanis360.atomwerk.machine.Catcher;
import io.github.stanis360.atomwerk.machine.Collector;
import io.github.stanis360.atomwerk.machine.Fuser;
import io.github.stanis360.atomwerk.machine.HandSplitter;
import io.github.stanis360.atomwerk.machine.Kind;
import io.github.stanis360.atomwerk.machine.MachineBlock;
import io.github.stanis360.atomwerk.machine.Splitter;
import io.github.stanis360.atomwerk.machine.Status;
import io.github.stanis360.atomwerk.recipe.Book;
import io.github.stanis360.atomwerk.recipe.CatchRecipe;
import io.github.stanis360.atomwerk.ring.Ring;
import io.github.stanis360.atomwerk.ring.RingNode;
import io.github.stanis360.atomwerk.ring.TubeBlock;
import io.github.stanis360.atomwerk.ring.TubeEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Atomwerk.ID)
@PrefixGameTestTemplate(false)
public final class AtomwerkTests {
    private static final String ROOM = "raum";
    private static final BlockPos MACHINE = new BlockPos(4, 2, 1);

    private static void machine(GameTestHelper t, BlockPos pos, Kind kind, Direction front) {
        t.setBlock(pos, Content.MACHINES.get(kind).get().defaultBlockState().setValue(MachineBlock.FACING, front));
    }

    private static void tube(GameTestHelper t, BlockPos pos) {
        t.setBlock(pos, Content.TUBE.get());
        // setBlock setzt keine Nachbarn in der eigenen Form, das macht sonst getStateForPlacement
        t.getLevel().setBlock(t.absolutePos(pos), net.minecraft.world.level.block.Block.updateFromNeighbourShapes(t.getBlockState(pos), t.getLevel(), t.absolutePos(pos)), 3);
    }

    /** Rechteck aus Rohren, das am Spalter rechts beginnt und links endet. Spalter schaut nach Norden, rechts ist dann Westen. */
    private static Splitter ring(GameTestHelper t, boolean closed) {
        machine(t, MACHINE, Kind.SPALTER, Direction.NORTH);
        for (int x = 1; x <= 7; x++) {
            for (int z = 1; z <= 4; z++) {
                boolean edge = x == 1 || x == 7 || z == 1 || z == 4;
                if (edge && !(x == 4 && z == 1) && (closed || x != 5 || z != 1)) {
                    tube(t, new BlockPos(x, 2, z));
                }
            }
        }
        Splitter splitter = t.getBlockEntity(MACHINE);
        t.onEachTick(() -> splitter.power.set(splitter.isRemoved() ? 0 : 40_000));
        splitter.slots().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        return splitter;
    }

    private static Catcher catcher(GameTestHelper t, int x, Element element) {
        BlockPos pos = new BlockPos(x, 2, 4);
        t.setBlock(pos.below(), Blocks.CHEST);
        machine(t, pos, Kind.FAENGER, Direction.NORTH);
        Catcher catcher = t.getBlockEntity(pos);
        catcher.element(element);
        return catcher;
    }

    private static int chest(GameTestHelper t, int x, Item item) {
        return ((ChestBlockEntity) t.getBlockEntity(new BlockPos(x, 1, 4))).countItem(item);
    }

    private static Ring at(GameTestHelper t, int x, int z) {
        return ((RingNode) t.getBlockEntity(new BlockPos(x, 2, z))).ring();
    }

    @GameTest(template = ROOM)
    public static void handspalterIsExact(GameTestHelper t) {
        BlockPos pos = new BlockPos(2, 2, 2);
        machine(t, pos, Kind.HANDSPALTER, Direction.NORTH);
        HandSplitter hand = t.getBlockEntity(pos);
        var player = t.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE, 64));
        hand.choose(Element.CU);
        for (int i = 0; i < 40; i++) {
            hand.crank(player, player.getMainHandItem());
        }
        t.assertValueEqual(player.getInventory().countItem(Items.COPPER_INGOT), 10, "Kupfer aus 40 Bruchstein");
        t.assertValueEqual(player.getMainHandItem().getCount(), 24, "Bruchstein übrig");
        hand.choose(Element.SI);
        hand.crank(player, player.getMainHandItem());
        hand.crank(player, player.getMainHandItem());
        t.assertValueEqual(player.getInventory().countItem(Items.SAND), 1, "Sand");
        t.succeed();
    }

    @GameTest(template = ROOM, timeoutTicks = 900)
    public static void closedRingLosesNothing(GameTestHelper t) {
        Splitter splitter = ring(t, true);
        catcher(t, 3, Element.FE);
        t.runAtTickTime(800, () -> {
            int used = 64 - splitter.slots().getStackInSlot(0).getCount();
            int iron = chest(t, 3, Items.IRON_INGOT);
            Ring ring = at(t, 1, 1);
            int held = used * 1000 - iron * 250 - ring.total();
            t.assertTrue(iron >= 9 && iron <= 10, "Eisen nach 800 Ticks: " + iron);
            t.assertTrue(held >= 0 && held < 1000, "Nichts geht verloren, im Fänger: " + held);
            t.assertTrue(used < 25, "Überschuss wird neu aufgeteilt, verbraucht: " + used);
            t.assertTrue(splitter.recycles(), "Spalter nimmt den Rücklauf");
            t.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 1200)
    public static void openRingStopsWithHint(GameTestHelper t) {
        Splitter splitter = ring(t, false);
        catcher(t, 3, Element.FE);
        t.runAtTickTime(1100, () -> {
            t.assertValueEqual(splitter.status(), Status.OPEN_RING, "Status");
            tube(t, new BlockPos(5, 2, 1));
            t.runAfterDelay(20, () -> {
                t.assertValueEqual(splitter.status(), Status.RUNS, "Status nach dem Schließen");
                t.succeed();
            });
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 900)
    public static void limitStopsAndFreesTheOthers(GameTestHelper t) {
        Splitter splitter = ring(t, true);
        splitter.slots().setStackInSlot(1, new ItemStack(Content.BESCHLEUNIGER.get(), 8));
        Catcher iron = catcher(t, 3, Element.FE);
        iron.limit(1);
        Catcher copper = catcher(t, 5, Element.CU);
        copper.limit(1);
        t.runAtTickTime(850, () -> {
            int fe = chest(t, 3, Items.IRON_INGOT);
            int cu = chest(t, 5, Items.COPPER_INGOT);
            t.assertTrue(fe >= 64 && fe < 72, "Eisen: " + fe);
            t.assertTrue(cu >= 30, "Kupfer läuft weiter: " + cu);
            t.assertValueEqual(iron.status(), Status.LIMIT, "Status");
            t.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 400)
    public static void breakingAndRejoiningKeepsAtoms(GameTestHelper t) {
        ring(t, true);
        t.runAtTickTime(200, () -> {
            Ring ring = at(t, 1, 1);
            int before = ring.total();
            int size = ring.size();
            t.assertTrue(before > 1000, "Inhalt: " + before);
            t.setBlock(new BlockPos(3, 2, 4), Blocks.AIR);
            ((Splitter) t.getBlockEntity(MACHINE)).slots().setStackInSlot(0, ItemStack.EMPTY);
            t.runAfterDelay(3, () -> {
                int after = at(t, 1, 1).total();
                t.assertTrue(at(t, 1, 1) == at(t, 7, 4) == false, "Zwei Stücke");
                int both = after + at(t, 7, 4).total();
                t.assertTrue(both <= before && both >= before - before / size - Element.COUNT, "Nur der Anteil des Rohrs fehlt: " + both + " von " + before);
                var node = (TubeEntity) t.getBlockEntity(new BlockPos(1, 2, 1));
                var saved = node.saveWithoutMetadata(t.getLevel().registryAccess());
                t.assertTrue(saved.contains("atoms"), "Anteil wird gespeichert");
                tube(t, new BlockPos(3, 2, 4));
                t.runAfterDelay(3, () -> {
                    t.assertValueEqual(at(t, 1, 1).total(), both, "Wieder zusammen");
                    t.succeed();
                });
            });
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 900)
    public static void fuserMakesRedstoneAndQuartz(GameTestHelper t) {
        ring(t, true);
        Fuser[] both = new Fuser[2];
        String[] names = {"redstone", "quartz"};
        for (int i = 0; i < 2; i++) {
            BlockPos pos = new BlockPos(3 + 2 * i, 2, 4);
            t.setBlock(pos.below(), Blocks.CHEST);
            machine(t, pos, Kind.FUEGEKAMMER, Direction.NORTH);
            both[i] = t.getBlockEntity(pos);
            both[i].power.set(1_000_000);
            both[i].choice(Atomwerk.id("fuegen/" + names[i]));
        }
        t.runAtTickTime(850, () -> {
            int red = chest(t, 3, Items.REDSTONE);
            int quartz = chest(t, 5, Items.QUARTZ);
            t.assertTrue(red >= 8, "Redstone: " + red + " " + both[0].status());
            t.assertTrue(quartz >= 8, "Quarz: " + quartz + " " + both[1].status());
            t.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 900)
    public static void airAndBrineSupplyOnlyWhatIsNeeded(GameTestHelper t) {
        Splitter splitter = ring(t, true);
        BlockPos air = new BlockPos(1, 3, 4);
        BlockPos brine = new BlockPos(8, 2, 4);
        machine(t, air, Kind.LUFTSAMMLER, Direction.NORTH);
        machine(t, brine, Kind.SOLEPUMPE, Direction.NORTH);
        t.onEachTick(() -> {
            ((Collector) t.getBlockEntity(air)).power.set(40_000);
            if (t.getLevel().getBlockEntity(t.absolutePos(new BlockPos(3, 2, 4))) instanceof Fuser fuser) {
                fuser.power.set(40_000);
            }
        });
        t.runAtTickTime(60, () -> {
            t.assertTrue(((Collector) t.getBlockEntity(air)).status() == Status.NOBODY, "Luft wartet: " + ((Collector) t.getBlockEntity(air)).status() + " " + t.getBlockState(new BlockPos(1, 2, 4)) + " " + at(t, 1, 4) + " " + at(t, 1, 1));
            t.assertValueEqual(((Collector) t.getBlockEntity(brine)).status(), Status.NO_WATER, "Sole ohne Wasser");
            BlockPos pos = new BlockPos(3, 2, 4);
            t.setBlock(pos.below(), Blocks.CHEST);
            machine(t, pos, Kind.FUEGEKAMMER, Direction.NORTH);
            Fuser fuser = t.getBlockEntity(pos);
            fuser.choice(Atomwerk.id("fuegen/leather"));
        });
        t.runAtTickTime(850, () -> {
            Ring ring = at(t, 1, 1);
            t.assertTrue(chest(t, 3, Items.LEATHER) >= 2, "Leder: " + chest(t, 3, Items.LEATHER));
            t.assertTrue(ring.total() <= ring.capacity(), "Ring nicht überfüllt");
            t.succeed();
        });
    }

    @GameTest(template = ROOM)
    public static void sidesCanBeClosed(GameTestHelper t) {
        tube(t, new BlockPos(2, 2, 2));
        tube(t, new BlockPos(3, 2, 2));
        t.runAfterDelay(2, () -> {
            t.assertTrue(at(t, 2, 2) == at(t, 3, 2), "verbunden");
            TubeBlock.set(t.getLevel(), t.absolutePos(new BlockPos(2, 2, 2)), Direction.EAST, true);
            t.runAfterDelay(2, () -> {
                t.assertTrue(at(t, 2, 2) != at(t, 3, 2), "getrennt");
                t.assertTrue(!t.getBlockState(new BlockPos(3, 2, 2)).getValue(TubeBlock.SIDES.get(Direction.WEST)), "auch der Nachbar zeigt es");
                TubeBlock.set(t.getLevel(), t.absolutePos(new BlockPos(3, 2, 2)), Direction.WEST, false);
                t.runAfterDelay(2, () -> {
                    t.assertTrue(at(t, 2, 2) == at(t, 3, 2), "wieder verbunden");
                    t.succeed();
                });
            });
        });
    }

    @GameTest(template = ROOM)
    public static void automationSides(GameTestHelper t) {
        Splitter splitter = ring(t, true);
        catcher(t, 3, Element.FE);
        var in = t.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, t.absolutePos(MACHINE), Direction.UP);
        splitter.slots().setStackInSlot(0, ItemStack.EMPTY);
        t.assertTrue(in.insertItem(0, new ItemStack(Items.DIRT), true).getCount() == 1, "Erde passt nicht");
        t.assertTrue(in.insertItem(0, new ItemStack(Items.GRAVEL), false).isEmpty(), "Kies passt");
        t.assertTrue(in.extractItem(0, 1, true).isEmpty(), "Nichts kommt heraus");
        t.assertTrue(t.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, t.absolutePos(MACHINE), Direction.UP).canReceive(), "Strom");
        t.succeed();
    }

    @GameTest(template = ROOM)
    public static void recipesAddUp(GameTestHelper t) {
        var manager = t.getLevel().getRecipeManager();
        t.assertValueEqual(manager.getAllRecipesFor(Content.SPLIT.get()).size(), 5, "Stufen");
        t.assertTrue(Book.split(t.getLevel(), new ItemStack(Items.COBBLESTONE)).value().atoms().total == 1000, "Bruchstein");
        var sources = new java.util.HashSet<Element>();
        manager.getAllRecipesFor(Content.SPLIT.get()).forEach(r -> sources.addAll(r.value().atoms().map().keySet()));
        sources.addAll(Collector.AIR.map().keySet());
        sources.addAll(Collector.BRINE.map().keySet());
        t.assertValueEqual(sources.size(), Element.COUNT, "Jedes Element hat eine Quelle");
        for (CatchRecipe recipe : Book.hand(t.getLevel())) {
            t.assertTrue(!recipe.result().isEmpty(), "Ergebnis");
        }
        t.assertTrue(Book.fusing(t.getLevel()).size() > 30, "Formeln");
        t.succeed();
    }
}
