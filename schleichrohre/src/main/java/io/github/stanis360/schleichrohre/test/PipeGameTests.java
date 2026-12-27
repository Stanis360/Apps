package io.github.stanis360.schleichrohre.test;

import com.mojang.authlib.GameProfile;
import io.github.stanis360.schleichrohre.Content;
import io.github.stanis360.schleichrohre.Schleichrohre;
import io.github.stanis360.schleichrohre.line.End;
import io.github.stanis360.schleichrohre.line.Line;
import io.github.stanis360.schleichrohre.line.Lines;
import io.github.stanis360.schleichrohre.line.Node;
import io.github.stanis360.schleichrohre.menu.PipeMenu;
import io.github.stanis360.schleichrohre.net.PipeAction;
import io.github.stanis360.schleichrohre.net.PipeAction.Op;
import io.github.stanis360.schleichrohre.part.FunnelBlockEntity;
import io.github.stanis360.schleichrohre.part.RelayBlockEntity;
import io.github.stanis360.schleichrohre.pipe.EndConfig;
import io.github.stanis360.schleichrohre.pipe.EndConfig.Mode;
import io.github.stanis360.schleichrohre.pipe.EndConfig.Order;
import io.github.stanis360.schleichrohre.pipe.Lane;
import io.github.stanis360.schleichrohre.pipe.PipeBlock;
import io.github.stanis360.schleichrohre.pipe.PipeBlockEntity;
import io.github.stanis360.schleichrohre.pipe.PipeFilter.Match;
import io.github.stanis360.schleichrohre.pipe.PipeItem;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Schleichrohre.ID)
@PrefixGameTestTemplate(false)
public final class PipeGameTests {
    private static final Direction DOWN = Direction.DOWN;
    private static final Direction WEST = Direction.WEST;
    private static final Direction EAST = Direction.EAST;

    private PipeGameTests() {}

    static BlockPos at(int x, int y, int z) {
        return new BlockPos(x, y, z);
    }

    static PipeBlockEntity pipe(GameTestHelper helper, BlockPos pos, Lane lane, Direction face) {
        if (!helper.getBlockState(pos).is(Content.PIPE.get())) {
            helper.setBlock(pos, Content.PIPE.get());
        }
        PipeBlockEntity pipe = helper.getBlockEntity(pos);
        helper.assertTrue(pipe.add(lane, face), "Rohr lässt sich nicht legen");
        return pipe;
    }

    static PipeBlockEntity hide(GameTestHelper helper, BlockPos pos, Lane lane) {
        var before = helper.getBlockState(pos);
        boolean inside = before.is(Content.PIPE.get());
        if (!inside) {
            helper.setBlock(pos, Content.PIPE.get().defaultBlockState().setValue(PipeBlock.COVERED, true));
        }
        PipeBlockEntity pipe = helper.getBlockEntity(pos);
        helper.assertTrue(pipe.hide(lane, inside ? null : before), "Rohr lässt sich nicht verstecken");
        return pipe;
    }

    static BaseContainerBlockEntity box(GameTestHelper helper, BlockPos pos, ItemStack... content) {
        helper.setBlock(pos, Blocks.BARREL);
        BaseContainerBlockEntity box = helper.getBlockEntity(pos);
        for (int i = 0; i < content.length; i++) {
            box.setItem(i, content[i]);
        }
        return box;
    }

    static int count(GameTestHelper helper, BlockPos pos, Item item) {
        BaseContainerBlockEntity box = helper.getBlockEntity(pos);
        return box.countItem(item);
    }

    static void has(GameTestHelper helper, BlockPos pos, Item item, int count) {
        helper.assertValueEqual(count(helper, pos, item), count, item + " in " + pos.toShortString());
    }

    static EndConfig end(GameTestHelper helper, BlockPos pos, Lane lane, Direction d) {
        PipeBlockEntity pipe = helper.getBlockEntity(pos);
        pipe.refresh();
        End end = pipe.endAt(lane.ordinal(), d);
        helper.assertTrue(end != null, "Kein Ende bei " + pos.toShortString() + " nach " + d);
        return end.config;
    }

    static void apply(GameTestHelper helper, BlockPos pos, Lane lane) {
        PipeBlockEntity pipe = helper.getBlockEntity(pos);
        pipe.settingsChanged();
        Line line = Lines.of(helper.getLevel()).lineOf(new Node(helper.getLevel().dimension(), helper.absolutePos(pos), lane.ordinal()));
        if (line != null) {
            line.settingsChanged();
        }
    }

    static void take(GameTestHelper helper, BlockPos pos, Lane lane, Direction d) {
        end(helper, pos, lane, d).mode = Mode.TAKE;
        apply(helper, pos, lane);
    }

    /** Fass bei x=2, Rohre von 3 bis 7 am Boden, Fass bei x=8. */
    static void straight(GameTestHelper helper, Lane lane, ItemStack... content) {
        box(helper, at(2, 2, 4), content);
        box(helper, at(8, 2, 4));
        for (int x = 3; x < 8; x++) {
            pipe(helper, at(x, 2, 4), lane, DOWN);
        }
    }

    static ServerPlayer player(GameTestHelper helper, ItemStack held) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "[Rohre]"));
        player.setPos(helper.absolutePos(at(4, 3, 4)).getCenter());
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        return player;
    }

    static InteractionResult use(GameTestHelper helper, ServerPlayer player, BlockPos pos, Direction face, boolean sneak) {
        BlockPos real = helper.absolutePos(pos);
        player.setShiftKeyDown(sneak);
        Vec3 at = real.getCenter().add(face.getStepX() * .5, face.getStepY() * .5, face.getStepZ() * .5);
        InteractionResult result = player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(at, face, real, false)));
        player.setShiftKeyDown(false);
        return result;
    }

    // ------------------------------------------------------------------ Verbinden

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void movesFromBarrelToBarrel(GameTestHelper helper) {
        straight(helper, Lane.ORANGE, new ItemStack(Items.IRON_INGOT, 40), new ItemStack(Items.DIAMOND, 3));
        take(helper, at(3, 2, 4), Lane.ORANGE, WEST);
        helper.succeedWhen(() -> {
            has(helper, at(8, 2, 4), Items.IRON_INGOT, 40);
            has(helper, at(8, 2, 4), Items.DIAMOND, 3);
            has(helper, at(2, 2, 4), Items.IRON_INGOT, 0);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void nothingMovesUntilToldTo(GameTestHelper helper) {
        straight(helper, Lane.ORANGE, new ItemStack(Items.IRON_INGOT, 40));
        helper.runAfterDelay(60, () -> {
            has(helper, at(2, 2, 4), Items.IRON_INGOT, 40);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void goesAroundInnerAndOuterCorners(GameTestHelper helper) {
        // Block bei (5,2,4): außen hoch, oben drüber, außen wieder herunter.
        helper.setBlock(at(5, 2, 4), Blocks.STONE);
        box(helper, at(2, 2, 4), new ItemStack(Items.IRON_INGOT, 10));
        box(helper, at(8, 2, 4));
        pipe(helper, at(3, 2, 4), Lane.RED, DOWN);
        pipe(helper, at(4, 2, 4), Lane.RED, DOWN);
        pipe(helper, at(4, 2, 4), Lane.RED, EAST);
        pipe(helper, at(5, 3, 4), Lane.RED, DOWN);
        pipe(helper, at(6, 2, 4), Lane.RED, WEST);
        pipe(helper, at(6, 2, 4), Lane.RED, DOWN);
        pipe(helper, at(7, 2, 4), Lane.RED, DOWN);
        take(helper, at(3, 2, 4), Lane.RED, WEST);
        helper.succeedWhen(() -> has(helper, at(8, 2, 4), Items.IRON_INGOT, 10));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aSolidBlockSeparatesAnOuterCorner(GameTestHelper helper) {
        helper.setBlock(at(5, 2, 4), Blocks.STONE);
        PipeBlockEntity side = pipe(helper, at(4, 2, 4), Lane.RED, EAST);
        pipe(helper, at(5, 3, 4), Lane.RED, DOWN);
        side.refresh();
        helper.assertValueEqual(side.links(Lane.RED.ordinal()).size(), 1, "Verbindungen vorher");
        helper.setBlock(at(4, 3, 4), Blocks.STONE);
        side.refresh();
        helper.assertValueEqual(side.links(Lane.RED.ordinal()).size(), 0, "Verbindungen mit Block davor");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void coloursStayApart(GameTestHelper helper) {
        straight(helper, Lane.ORANGE, new ItemStack(Items.IRON_INGOT, 5));
        box(helper, at(8, 2, 6));
        for (int x = 3; x < 8; x++) {
            pipe(helper, at(x, 2, 4), Lane.BLUE, DOWN);
        }
        pipe(helper, at(7, 2, 5), Lane.BLUE, DOWN);
        pipe(helper, at(7, 2, 6), Lane.BLUE, DOWN);
        end(helper, at(7, 2, 4), Lane.BLUE, EAST).mode = Mode.OFF;
        apply(helper, at(7, 2, 4), Lane.BLUE);
        take(helper, at(3, 2, 4), Lane.BLUE, WEST);
        helper.runAfterDelay(60, () -> {
            has(helper, at(8, 2, 6), Items.IRON_INGOT, 5);
            has(helper, at(8, 2, 4), Items.IRON_INGOT, 0);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void cuttingTheLineStopsIt(GameTestHelper helper) {
        straight(helper, Lane.ORANGE);
        take(helper, at(3, 2, 4), Lane.ORANGE, WEST);
        helper.runAfterDelay(20, () -> {
            helper.setBlock(at(5, 2, 4), Blocks.AIR);
            BaseContainerBlockEntity box = helper.getBlockEntity(at(2, 2, 4));
            box.setItem(0, new ItemStack(Items.IRON_INGOT, 5));
        });
        helper.runAfterDelay(60, () -> has(helper, at(2, 2, 4), Items.IRON_INGOT, 5));
        helper.runAfterDelay(61, () -> pipe(helper, at(5, 2, 4), Lane.ORANGE, DOWN));
        helper.runAfterDelay(100, () -> {
            has(helper, at(8, 2, 4), Items.IRON_INGOT, 5);
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ In der Wand

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void runsHiddenInsideAWall(GameTestHelper helper) {
        for (int x = 2; x <= 8; x++) {
            helper.setBlock(at(x, 2, 5), Blocks.STONE_BRICKS);
            hide(helper, at(x, 2, 5), Lane.GREEN);
        }
        box(helper, at(2, 2, 4), new ItemStack(Items.GOLD_INGOT, 20));
        box(helper, at(8, 2, 4));
        take(helper, at(2, 2, 5), Lane.GREEN, Direction.NORTH);
        helper.succeedWhen(() -> has(helper, at(8, 2, 4), Items.GOLD_INGOT, 20));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void surfacePipesRunIntoTheWall(GameTestHelper helper) {
        box(helper, at(2, 2, 4), new ItemStack(Items.GOLD_INGOT, 20));
        pipe(helper, at(3, 2, 4), Lane.ORANGE, DOWN);
        helper.setBlock(at(4, 2, 4), Blocks.STONE);
        hide(helper, at(4, 2, 4), Lane.ORANGE);
        pipe(helper, at(4, 3, 4), Lane.ORANGE, DOWN);
        pipe(helper, at(5, 3, 4), Lane.ORANGE, Direction.UP);
        pipe(helper, at(4, 3, 4), Lane.ORANGE, Direction.UP);
        box(helper, at(6, 3, 4));
        take(helper, at(3, 2, 4), Lane.ORANGE, WEST);
        helper.succeedWhen(() -> has(helper, at(6, 3, 4), Items.GOLD_INGOT, 20));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void sneakingHidesAndTheWrenchGivesTheWallBack(GameTestHelper helper) {
        helper.setBlock(at(5, 2, 5), Blocks.STONE_BRICKS);
        ServerPlayer player = player(helper, new ItemStack(Content.PIPE_ITEM.get(), 3));
        helper.assertTrue(use(helper, player, at(5, 2, 5), Direction.NORTH, true).consumesAction(), "Verstecken geht nicht");
        PipeBlockEntity pipe = helper.getBlockEntity(at(5, 2, 5));
        helper.assertTrue(pipe.cover() == Blocks.STONE_BRICKS.defaultBlockState() && pipe.has(0), "Verkleidung fehlt");
        helper.assertValueEqual(player.getMainHandItem().getCount(), 2, "Rohre übrig");
        ItemStack blue = PipeItem.of(Lane.BLUE);
        player.setItemInHand(InteractionHand.MAIN_HAND, blue);
        use(helper, player, at(5, 2, 5), Direction.NORTH, true);
        helper.assertValueEqual(pipe.parts(), 2, "Farben in der Wand");
        player.setItemInHand(InteractionHand.MAIN_HAND, Content.WRENCH.toStack());
        use(helper, player, at(5, 2, 5), Direction.NORTH, true);
        helper.assertBlockPresent(Content.PIPE.get(), at(5, 2, 5));
        use(helper, player, at(5, 2, 5), Direction.NORTH, true);
        helper.assertBlockPresent(Blocks.STONE_BRICKS, at(5, 2, 5));
        helper.assertValueEqual(player.getInventory().countItem(Content.PIPE_ITEM.get()), 2, "Rohre zurück");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void onlyPlainBlocksCanHidePipes(GameTestHelper helper) {
        Block[] no = {Blocks.CHEST, Blocks.CRAFTING_TABLE, Blocks.FURNACE, Blocks.GLASS, Blocks.OAK_SLAB, Blocks.GLOWSTONE, Blocks.REDSTONE_BLOCK, Blocks.BEDROCK, Blocks.OAK_LEAVES};
        Block[] yes = {Blocks.STONE, Blocks.OAK_PLANKS, Blocks.GRASS_BLOCK, Blocks.WHITE_WOOL, Blocks.OAK_LOG};
        for (Block block : no) {
            helper.setBlock(at(5, 2, 5), block);
            helper.assertFalse(PipeItem.canHide(helper.getLevel(), helper.absolutePos(at(5, 2, 5)), helper.getBlockState(at(5, 2, 5))), block + " sollte nicht gehen");
        }
        for (Block block : yes) {
            helper.setBlock(at(5, 2, 5), block);
            helper.assertTrue(PipeItem.canHide(helper.getLevel(), helper.absolutePos(at(5, 2, 5)), helper.getBlockState(at(5, 2, 5))), block + " sollte gehen");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void miningAHiddenPipeGivesWallAndPipe(GameTestHelper helper) {
        helper.setBlock(at(5, 2, 5), Blocks.STONE);
        PipeBlockEntity pipe = hide(helper, at(5, 2, 5), Lane.RED);
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        ServerPlayer player = player(helper, pick);
        BlockPos pos = helper.absolutePos(at(5, 2, 5));
        var drops = Block.getDrops(pipe.getBlockState(), helper.getLevel(), pos, pipe, player, pick);
        helper.assertTrue(drops.stream().anyMatch(s -> s.is(Items.COBBLESTONE)) && drops.stream().anyMatch(s -> s.is(Content.PIPE_ITEM.get())), "Beute " + drops);
        var bare = Block.getDrops(pipe.getBlockState(), helper.getLevel(), pos, pipe, player, ItemStack.EMPTY);
        helper.assertTrue(bare.size() == 1 && bare.getFirst().is(Content.PIPE_ITEM.get()), "Beute ohne Werkzeug " + bare);
        helper.assertTrue(pipe.getBlockState().canOcclude() && pipe.getBlockState().isSolidRender(helper.getLevel(), pos), "Wand ist undicht");
        helper.succeed();
    }

    // ------------------------------------------------------------------ Legen

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void layingAlongTheFloorAndUpAWall(GameTestHelper helper) {
        for (int x = 3; x <= 5; x++) {
            helper.setBlock(at(x, 1, 4), Blocks.STONE);
        }
        helper.setBlock(at(6, 2, 4), Blocks.STONE);
        ServerPlayer player = player(helper, new ItemStack(Content.PIPE_ITEM.get(), 8));
        use(helper, player, at(3, 1, 4), Direction.UP, false);
        PipeBlockEntity first = helper.getBlockEntity(at(3, 2, 4));
        helper.assertTrue(first.has(0, DOWN), "liegt nicht am Boden");
        // Auf das Rohr geklickt läuft es weiter, an der Wand steigt es hoch.
        Vec3 east = helper.absolutePos(at(3, 2, 4)).getCenter().add(.1, -.37, 0);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(east, Direction.UP, helper.absolutePos(at(3, 2, 4)), false)));
        helper.assertTrue(((PipeBlockEntity) helper.getBlockEntity(at(4, 2, 4))).has(0, DOWN), "läuft nicht weiter");
        use(helper, player, at(5, 1, 4), Direction.UP, false);
        Vec3 wall = helper.absolutePos(at(5, 2, 4)).getCenter().add(.1, -.37, 0);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(wall, Direction.UP, helper.absolutePos(at(5, 2, 4)), false)));
        PipeBlockEntity corner = helper.getBlockEntity(at(5, 2, 4));
        helper.assertTrue(corner.has(0, DOWN) && corner.has(0, EAST), "steigt nicht an der Wand hoch");
        helper.assertValueEqual(player.getMainHandItem().getCount(), 4, "Rohre verbraucht");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void waterDoesNotWashPipesAway(GameTestHelper helper) {
        pipe(helper, at(5, 2, 4), Lane.ORANGE, DOWN);
        helper.setBlock(at(4, 2, 4), Blocks.WATER);
        helper.runAfterDelay(30, () -> {
            helper.assertBlockPresent(Content.PIPE.get(), at(5, 2, 4));
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ Verteilen

    /** Quelle bei x=2, Ziele bei x=4, 6 und 8 vor einer Leitung am Boden. */
    static void fork(GameTestHelper helper, int amount) {
        box(helper, at(2, 2, 4), new ItemStack(Items.IRON_INGOT, amount));
        for (int x = 3; x <= 8; x++) {
            pipe(helper, at(x, 2, 4), Lane.ORANGE, DOWN);
        }
        for (int x = 4; x <= 8; x += 2) {
            box(helper, at(x, 2, 5));
        }
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void takesTurns(GameTestHelper helper) {
        fork(helper, 60);
        take(helper, at(3, 2, 4), Lane.ORANGE, WEST);
        helper.runAfterDelay(120, () -> {
            for (int x = 4; x <= 8; x += 2) {
                has(helper, at(x, 2, 5), Items.IRON_INGOT, 20);
            }
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void nearestFirst(GameTestHelper helper) {
        fork(helper, 40);
        end(helper, at(3, 2, 4), Lane.ORANGE, WEST).order = Order.NEAREST;
        take(helper, at(3, 2, 4), Lane.ORANGE, WEST);
        helper.runAfterDelay(90, () -> {
            has(helper, at(4, 2, 5), Items.IRON_INGOT, 40);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void priorityWithStockThenTheRest(GameTestHelper helper) {
        fork(helper, 40);
        EndConfig last = end(helper, at(8, 2, 4), Lane.ORANGE, Direction.SOUTH);
        last.priority = 5;
        last.keep = 10;
        EndConfig source = end(helper, at(3, 2, 4), Lane.ORANGE, WEST);
        source.keep = 6;
        take(helper, at(3, 2, 4), Lane.ORANGE, WEST);
        helper.runAfterDelay(120, () -> {
            has(helper, at(8, 2, 5), Items.IRON_INGOT, 10);
            has(helper, at(4, 2, 5), Items.IRON_INGOT, 12);
            has(helper, at(6, 2, 5), Items.IRON_INGOT, 12);
            has(helper, at(2, 2, 4), Items.IRON_INGOT, 6);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void filtersSort(GameTestHelper helper) {
        fork(helper, 7);
        BaseContainerBlockEntity source = helper.getBlockEntity(at(2, 2, 4));
        source.setItem(1, new ItemStack(Items.GOLD_INGOT, 7));
        source.setItem(2, new ItemStack(Items.RAW_IRON, 7));
        source.setItem(3, new ItemStack(Items.DIAMOND_SWORD));
        EndConfig ingots = end(helper, at(4, 2, 4), Lane.ORANGE, Direction.SOUTH);
        ingots.filter.patterns.set(0, new ItemStack(Items.COPPER_INGOT));
        ingots.filter.match = Match.KIND;
        EndConfig raw = end(helper, at(6, 2, 4), Lane.ORANGE, Direction.SOUTH);
        raw.filter.patterns.set(3, new ItemStack(Items.RAW_IRON));
        EndConfig rest = end(helper, at(8, 2, 4), Lane.ORANGE, Direction.SOUTH);
        rest.filter.patterns.set(0, new ItemStack(Items.COPPER_INGOT));
        rest.filter.patterns.set(1, new ItemStack(Items.RAW_GOLD));
        rest.filter.match = Match.KIND;
        rest.filter.deny = true;
        take(helper, at(3, 2, 4), Lane.ORANGE, WEST);
        helper.runAfterDelay(100, () -> {
            has(helper, at(4, 2, 5), Items.IRON_INGOT, 7);
            has(helper, at(4, 2, 5), Items.GOLD_INGOT, 7);
            has(helper, at(6, 2, 5), Items.RAW_IRON, 7);
            has(helper, at(8, 2, 5), Items.DIAMOND_SWORD, 1);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void fullTargetsLoseNothing(GameTestHelper helper) {
        straight(helper, Lane.ORANGE);
        BaseContainerBlockEntity from = helper.getBlockEntity(at(2, 2, 4));
        BaseContainerBlockEntity to = helper.getBlockEntity(at(8, 2, 4));
        for (int i = 0; i < 27; i++) {
            from.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
            to.setItem(i, new ItemStack(i < 20 ? Items.DIRT : Items.COBBLESTONE, i < 20 ? 64 : 10));
        }
        end(helper, at(3, 2, 4), Lane.ORANGE, WEST).pump = new ItemStack(Content.NETHERITE_PUMP.get());
        take(helper, at(3, 2, 4), Lane.ORANGE, WEST);
        helper.runAfterDelay(100, () -> {
            has(helper, at(8, 2, 4), Items.COBBLESTONE, 7 * 64);
            has(helper, at(2, 2, 4), Items.COBBLESTONE, 27 * 64 - 7 * 54);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void pumpsMakeItFaster(GameTestHelper helper) {
        straight(helper, Lane.ORANGE);
        BaseContainerBlockEntity from = helper.getBlockEntity(at(2, 2, 4));
        for (int i = 0; i < 27; i++) {
            from.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
        }
        take(helper, at(3, 2, 4), Lane.ORANGE, WEST);
        helper.runAfterDelay(41, () -> {
            int slow = count(helper, at(8, 2, 4), Items.COBBLESTONE);
            helper.assertTrue(slow >= 32 && slow <= 40, "Stufe 1 in zwei Sekunden: " + slow);
            end(helper, at(3, 2, 4), Lane.ORANGE, WEST).pump = new ItemStack(Content.DIAMOND_PUMP.get());
            apply(helper, at(3, 2, 4), Lane.ORANGE);
            helper.runAfterDelay(21, () -> {
                int fast = count(helper, at(8, 2, 4), Items.COBBLESTONE) - slow;
                helper.assertTrue(fast >= 640 && fast <= 960, "Stufe 3 in einer Sekunde: " + fast);
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void feedsAFurnaceFromTheRightSides(GameTestHelper helper) {
        // Oben Erz, seitlich Kohle, unten kommen die Barren heraus.
        helper.setBlock(at(5, 3, 4), Blocks.FURNACE);
        box(helper, at(5, 5, 3), new ItemStack(Items.RAW_IRON, 2));
        pipe(helper, at(5, 4, 4), Lane.ORANGE, Direction.DOWN);
        pipe(helper, at(5, 5, 4), Lane.ORANGE, EAST);
        pipe(helper, at(5, 4, 4), Lane.ORANGE, EAST);
        box(helper, at(2, 3, 4), new ItemStack(Items.COAL, 2));
        pipe(helper, at(3, 3, 4), Lane.BLUE, DOWN);
        pipe(helper, at(4, 3, 4), Lane.BLUE, DOWN);
        pipe(helper, at(5, 2, 4), Lane.GREEN, DOWN);
        box(helper, at(6, 2, 4));
        take(helper, at(5, 5, 4), Lane.ORANGE, Direction.NORTH);
        take(helper, at(3, 3, 4), Lane.BLUE, WEST);
        take(helper, at(5, 2, 4), Lane.GREEN, Direction.UP);
        helper.succeedWhen(() -> has(helper, at(6, 2, 4), Items.IRON_INGOT, 1));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void lavaFlowsBetweenCauldrons(GameTestHelper helper) {
        helper.setBlock(at(2, 2, 4), Blocks.LAVA_CAULDRON);
        helper.setBlock(at(5, 2, 4), Blocks.CAULDRON);
        pipe(helper, at(3, 2, 4), Lane.YELLOW, DOWN);
        pipe(helper, at(4, 2, 4), Lane.YELLOW, DOWN);
        EndConfig source = end(helper, at(3, 2, 4), Lane.YELLOW, WEST);
        source.filter.patterns.set(0, new ItemStack(Items.WATER_BUCKET));
        take(helper, at(3, 2, 4), Lane.YELLOW, WEST);
        helper.runAfterDelay(40, () -> {
            helper.assertBlockPresent(Blocks.LAVA_CAULDRON, at(2, 2, 4));
            source.filter.patterns.set(1, new ItemStack(Items.LAVA_BUCKET));
            apply(helper, at(3, 2, 4), Lane.YELLOW);
        });
        helper.runAfterDelay(80, () -> {
            helper.assertBlockPresent(Blocks.LAVA_CAULDRON, at(5, 2, 4));
            helper.assertBlockPresent(Blocks.CAULDRON, at(2, 2, 4));
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void redstoneSwitchesAnEnd(GameTestHelper helper) {
        straight(helper, Lane.ORANGE, new ItemStack(Items.IRON_INGOT, 5));
        end(helper, at(3, 2, 4), Lane.ORANGE, WEST).redstone = EndConfig.Redstone.WITH;
        take(helper, at(3, 2, 4), Lane.ORANGE, WEST);
        helper.runAfterDelay(50, () -> {
            has(helper, at(2, 2, 4), Items.IRON_INGOT, 5);
            helper.setBlock(at(3, 3, 4), Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(90, () -> {
            has(helper, at(8, 2, 4), Items.IRON_INGOT, 5);
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ Funkstück und Trichter

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void relaysBridgeAGap(GameTestHelper helper) {
        box(helper, at(2, 2, 4), new ItemStack(Items.IRON_INGOT, 9));
        pipe(helper, at(3, 2, 4), Lane.BLUE, DOWN);
        helper.setBlock(at(4, 2, 4), Content.RELAY.get());
        helper.setBlock(at(9, 4, 9), Content.RELAY.get());
        pipe(helper, at(9, 4, 10), Lane.BLUE, Direction.UP);
        box(helper, at(9, 4, 11));
        ServerPlayer player = player(helper, Content.WRENCH.toStack());
        use(helper, player, at(4, 2, 4), Direction.UP, false);
        use(helper, player, at(9, 4, 9), Direction.UP, false);
        RelayBlockEntity relay = helper.getBlockEntity(at(4, 2, 4));
        helper.assertTrue(relay.partner() != null, "nicht verbunden");
        take(helper, at(3, 2, 4), Lane.BLUE, WEST);
        helper.runAfterDelay(50, () -> {
            has(helper, at(9, 4, 11), Items.IRON_INGOT, 9);
            helper.setBlock(at(9, 4, 9), Blocks.AIR);
            helper.assertTrue(relay.partner() == null, "noch verbunden");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void relaysReachOtherDimensions(GameTestHelper helper) {
        var nether = helper.getLevel().getServer().overworld() == helper.getLevel() ? helper.getLevel().getServer().getLevel(net.minecraft.world.level.Level.NETHER) : null;
        if (nether == null) {
            helper.succeed();
            return;
        }
        BlockPos far = new BlockPos(8, 60, 8);
        nether.setChunkForced(0, 0, true);
        nether.setBlockAndUpdate(far, Content.RELAY.get().defaultBlockState());
        nether.setBlockAndUpdate(far.east(), Content.PIPE.get().defaultBlockState());
        ((PipeBlockEntity) nether.getBlockEntity(far.east())).add(Lane.ORANGE, DOWN);
        nether.setBlockAndUpdate(far.east(2), Blocks.AIR.defaultBlockState());
        nether.setBlockAndUpdate(far.east(2), Blocks.BARREL.defaultBlockState());
        box(helper, at(2, 2, 4), new ItemStack(Items.IRON_INGOT, 9));
        pipe(helper, at(3, 2, 4), Lane.ORANGE, DOWN);
        helper.setBlock(at(4, 2, 4), Content.RELAY.get());
        ((RelayBlockEntity) helper.getBlockEntity(at(4, 2, 4))).link(GlobalPos.of(nether.dimension(), far));
        take(helper, at(3, 2, 4), Lane.ORANGE, WEST);
        helper.succeedWhen(() -> helper.assertValueEqual(((BaseContainerBlockEntity) nether.getBlockEntity(far.east(2))).countItem(Items.IRON_INGOT), 9, "im Nether"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void theFunnelPicksUpAndThePipeEmptiesIt(GameTestHelper helper) {
        helper.setBlock(at(5, 2, 4), Content.FUNNEL.get());
        pipe(helper, at(6, 2, 4), Lane.ORANGE, DOWN);
        box(helper, at(7, 2, 4));
        Vec3 at = helper.absolutePos(at(5, 4, 6)).getCenter();
        ItemEntity item = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, new ItemStack(Items.EMERALD, 12));
        item.setNoPickUpDelay();
        helper.getLevel().addFreshEntity(item);
        helper.succeedWhen(() -> {
            has(helper, at(7, 2, 4), Items.EMERALD, 12);
            helper.assertTrue(((FunnelBlockEntity) helper.getBlockEntity(at(5, 2, 4))).items().getStackInSlot(0).isEmpty(), "Trichter nicht leer");
        });
    }

    // ------------------------------------------------------------------ Menü und Speichern

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void theMenuReachesEveryEnd(GameTestHelper helper) {
        straight(helper, Lane.ORANGE, new ItemStack(Items.IRON_INGOT, 5));
        PipeBlockEntity middle = helper.getBlockEntity(at(5, 2, 4));
        ((PipeBlockEntity) helper.getBlockEntity(at(3, 2, 4))).refresh();
        ((PipeBlockEntity) helper.getBlockEntity(at(7, 2, 4))).refresh();
        ServerPlayer player = player(helper, new ItemStack(Content.GOLD_PUMP.get(), 2));
        PipeMenu.open(player, middle, -1, Direction.UP);
        // Ein FakePlayer öffnet keine Menüs, darum direkt.
        End source = ((PipeBlockEntity) helper.getBlockEntity(at(3, 2, 4))).endAt(0, WEST);
        End target = ((PipeBlockEntity) helper.getBlockEntity(at(7, 2, 4))).endAt(0, EAST);
        PipeMenu menu = PipeMenu.forTest(player, source);
        menu.act(player, new PipeAction(0, Op.MODE, Mode.TAKE.ordinal(), ItemStack.EMPTY));
        menu.act(player, new PipeAction(0, Op.FILTER, 2, new ItemStack(Items.IRON_INGOT, 33)));
        menu.act(player, new PipeAction(0, Op.COPY, 0, ItemStack.EMPTY));
        helper.assertTrue(source.config.mode == Mode.TAKE && source.config.filter.patterns.get(2).getCount() == 1, "Einstellung kommt nicht an");
        ItemStack left = menu.quickMoveStack(player, 1 + 27);
        helper.assertTrue(source.config.level() == 1 && source.config.pump.getCount() == 1, "Pumpe " + source.config.pump + left);
        for (int i = 0; i < 2 && menu.end() != target; i++) {
            menu.act(player, new PipeAction(0, Op.SELECT, i, ItemStack.EMPTY));
        }
        helper.assertTrue(menu.end() == target, "anderes Ende nicht erreichbar");
        helper.assertTrue(menu.slots.get(0).getItem().isEmpty(), "zeigt die Pumpe des alten Endes");
        menu.act(player, new PipeAction(0, Op.PASTE, 0, ItemStack.EMPTY));
        helper.assertTrue(target.config.mode == Mode.TAKE && target.config.pump.isEmpty() && !target.config.filter.isEmpty(), "Einsetzen");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void survivesSavingAndLoading(GameTestHelper helper) {
        helper.setBlock(at(5, 2, 5), Blocks.STONE);
        PipeBlockEntity pipe = hide(helper, at(5, 2, 5), Lane.GREEN);
        box(helper, at(5, 2, 4));
        EndConfig config = end(helper, at(5, 2, 5), Lane.GREEN, Direction.NORTH);
        config.mode = Mode.TAKE;
        config.keep = 123;
        config.energy = true;
        config.priority = -4;
        config.pump = new ItemStack(Content.DIAMOND_PUMP.get());
        config.filter.patterns.set(8, new ItemStack(Items.BEDROCK));
        CompoundTag tag = pipe.saveWithFullMetadata(helper.getLevel().registryAccess());
        PipeBlockEntity copy = (PipeBlockEntity) BlockEntity.loadStatic(pipe.getBlockPos(), pipe.getBlockState(), tag, helper.getLevel().registryAccess());
        EndConfig loaded = copy.endAt(Lane.GREEN.ordinal(), Direction.NORTH).config;
        helper.assertTrue(copy.cover() == Blocks.STONE.defaultBlockState() && copy.has(Lane.GREEN.ordinal()), "Wand");
        helper.assertTrue(loaded.mode == Mode.TAKE && loaded.keep == 123 && loaded.energy && loaded.priority == -4 && loaded.level() == 2, "Werte");
        helper.assertTrue(loaded.filter.patterns.get(8).is(Items.BEDROCK), "Filter");
        helper.succeed();
    }
}
