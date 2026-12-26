package io.github.stanis360.sternengiesserei.test;

import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.Sternengiesserei;
import io.github.stanis360.sternengiesserei.block.BellowsBlock;
import io.github.stanis360.sternengiesserei.block.CasterBlockEntity;
import io.github.stanis360.sternengiesserei.block.CrucibleBlock;
import io.github.stanis360.sternengiesserei.block.CrucibleBlockEntity;
import io.github.stanis360.sternengiesserei.block.TapBlock;
import io.github.stanis360.sternengiesserei.block.TapBlockEntity;
import io.github.stanis360.sternengiesserei.block.WheelBlockEntity;
import io.github.stanis360.sternengiesserei.cast.Casts;
import io.github.stanis360.sternengiesserei.cast.Melting;
import io.github.stanis360.sternengiesserei.logic.Metal;
import io.github.stanis360.sternengiesserei.logic.Shape;
import io.github.stanis360.sternengiesserei.net.CrucibleAction;
import io.github.stanis360.sternengiesserei.net.CrucibleAction.Op;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Sternengiesserei.ID)
@PrefixGameTestTemplate(false)
public final class FoundryGameTests {
    /** Tiegelherz mit dem Feuerloch nach Norden, das Becken liegt südlich davon. */
    private static final BlockPos HEART = new BlockPos(7, 4, 5);

    private FoundryGameTests() {}

    private static CrucibleBlockEntity heart(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(1, 3, 1, 14, 3, 14)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        helper.setBlock(HEART, Content.CRUCIBLE.get().defaultBlockState().setValue(CrucibleBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(HEART);
    }

    private static FakePlayer player(GameTestHelper helper) {
        FakePlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.getInventory().clearContent();
        player.setShiftKeyDown(false);
        Vec3 at = helper.absoluteVec(new Vec3(7.5, 4, 2.5));
        player.setPos(at.x, at.y, at.z);
        return player;
    }

    private static void click(GameTestHelper helper, FakePlayer player, BlockPos pos, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        BlockPos at = helper.absolutePos(pos);
        player.gameMode.useItemOn(player, helper.getLevel(), held, InteractionHand.MAIN_HAND, new BlockHitResult(at.getCenter(), Direction.NORTH, at, false));
    }

    /** Ein fertiger Tiegel, innen 3 x 3 und zwei hoch. */
    private static CrucibleBlockEntity crucible(GameTestHelper helper, int stage) {
        CrucibleBlockEntity crucible = heart(helper);
        click(helper, player(helper), HEART, new ItemStack(Content.GLASS, 64));
        helper.assertTrue(crucible.room() != null, "Der Tiegel steht nicht");
        crucible.cheat(stage, 1e9);
        return crucible;
    }

    private static int count(IItemHandler items, Item item) {
        int sum = 0;
        for (int i = 0; i < items.getSlots(); i++) {
            sum += items.getStackInSlot(i).is(item) ? items.getStackInSlot(i).getCount() : 0;
        }
        return sum;
    }

    private static int amount(CrucibleBlockEntity crucible, Metal metal) {
        return crucible.amount(Content.molten(metal));
    }

    private static void equal(GameTestHelper helper, int wanted, int got, String what) {
        helper.assertTrue(wanted == got, what + ": erwartet " + wanted + ", ist " + got);
    }

    private static void fuel(CrucibleBlockEntity crucible, Item item, int count) {
        crucible.items().setStackInSlot(CrucibleBlockEntity.FUEL, new ItemStack(item, count));
    }

    // ---------------------------------------------------------------- Bauen

    @GameTest(template = "empty")
    public static void buildsItselfFromHand(GameTestHelper helper) {
        CrucibleBlockEntity crucible = heart(helper);
        FakePlayer player = player(helper);
        ItemStack bricks = new ItemStack(Content.BRICKS, 10);
        click(helper, player, HEART, bricks);
        helper.assertTrue(crucible.room() == null && bricks.isEmpty(), "Zehn Ziegel reichen nicht, müssen aber verbaut sein");
        equal(helper, 13, crucible.missing().size(), "Fehlende Blöcke");
        bricks = new ItemStack(Content.BRICKS, 20);
        click(helper, player, HEART, bricks);
        helper.assertTrue(crucible.room() != null, "Der Tiegel müsste stehen");
        equal(helper, 7, bricks.getCount(), "Übrige Ziegel");
        equal(helper, 18, crucible.room().blocks(), "Innenraum");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void findsSmallAndLargeRooms(GameTestHelper helper) {
        CrucibleBlockEntity crucible = heart(helper);
        for (BlockPos pos : new BlockPos[] {HEART.offset(1, 0, 1), HEART.offset(-1, 0, 1), HEART.offset(0, 0, 2)}) {
            helper.setBlock(pos, Content.BRICKS.get());
        }
        helper.startSequence().thenExecuteAfter(25, () -> {
            helper.assertTrue(crucible.room() != null && crucible.room().blocks() == 1, "1 x 1 geht nicht");
            for (BlockPos pos : BlockPos.betweenClosed(4, 4, 5, 10, 8, 11)) {
                boolean edge = pos.getX() == 4 || pos.getX() == 10 || pos.getZ() == 5 || pos.getZ() == 11;
                if (!pos.equals(HEART)) {
                    helper.setBlock(pos, edge ? Content.GLASS.get().defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
            }
        }).thenExecuteAfter(25, () -> {
            helper.assertTrue(crucible.room() != null, "5 x 5 geht nicht");
            equal(helper, 125, crucible.room().blocks(), "Innenraum");
            equal(helper, 25, crucible.openColumns(), "Offener Himmel");
        }).thenSucceed();
    }

    @GameTest(template = "empty")
    public static void brokenWallKeepsTheMetal(GameTestHelper helper) {
        CrucibleBlockEntity crucible = crucible(helper, 2);
        crucible.add(Content.molten(Metal.IRON, 900));
        helper.setBlock(HEART.offset(2, 0, 2), Blocks.AIR);
        helper.startSequence().thenExecuteAfter(5, () -> {
            helper.assertTrue(crucible.room() == null, "Der Tiegel hat ein Loch");
            equal(helper, 900, amount(crucible, Metal.IRON), "Eisen");
            var drops = Block.getDrops(helper.getBlockState(HEART), helper.getLevel(), helper.absolutePos(HEART), crucible);
            helper.assertTrue(drops.size() == 1 && drops.getFirst().has(DataComponents.BLOCK_ENTITY_DATA), "Das Herz verliert beim Abbauen seinen Inhalt");
            helper.setBlock(HEART.offset(2, 0, 2), Content.BRICKS.get());
        }).thenExecuteAfter(25, () -> helper.assertTrue(crucible.room() != null, "Repariert, steht aber nicht")).thenSucceed();
    }

    // ---------------------------------------------------------------- Schmelzen

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void meltsOreWithExtraYield(GameTestHelper helper) {
        CrucibleBlockEntity crucible = crucible(helper, 1);
        crucible.cheat(1, 0);
        fuel(crucible, Items.COAL, 1);
        crucible.items().setStackInSlot(0, new ItemStack(Items.RAW_IRON, 4));
        helper.startSequence().thenExecuteAfter(90, () -> {
            equal(helper, 4 * 135, amount(crucible, Metal.IRON), "Eisen aus vier Roheisen");
            helper.assertTrue(Math.abs(crucible.burn() - 1200) < 1, "Vier Barren kosten 400 Brennticks, übrig sind " + crucible.burn());
        }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void needsFuelAndTakesLava(GameTestHelper helper) {
        CrucibleBlockEntity crucible = crucible(helper, 1);
        crucible.cheat(1, 0);
        crucible.items().setStackInSlot(0, new ItemStack(Items.RAW_GOLD, 1));
        helper.startSequence().thenExecuteAfter(40, () -> {
            helper.assertTrue(crucible.status() == CrucibleBlockEntity.Status.NO_FUEL && crucible.total() == 0, "Schmilzt ohne Brennstoff");
            ItemStack bucket = new ItemStack(Items.LAVA_BUCKET);
            FakePlayer player = player(helper);
            click(helper, player, HEART.offset(2, 0, 2), bucket);
            helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "Der Eimer ist noch voll");
        }).thenExecuteAfter(40, () -> {
            equal(helper, 135, amount(crucible, Metal.GOLD), "Gold");
            equal(helper, 995, crucible.lava(), "Lava");
        }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void starlightRefinesOre(GameTestHelper helper) {
        CrucibleBlockEntity crucible = crucible(helper, 1);
        crucible.add(Content.molten(Metal.STARLIGHT, 100));
        crucible.items().setStackInSlot(0, new ItemStack(Items.RAW_COPPER, 2));
        crucible.items().setStackInSlot(1, new ItemStack(Items.COPPER_INGOT, 1));
        helper.startSequence().thenExecuteAfter(70, () -> {
            equal(helper, 2 * 180 + 90, amount(crucible, Metal.COPPER), "Kupfer");
            equal(helper, 98, amount(crucible, Metal.STARLIGHT), "Sternenlicht");
        }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void hardMetalsWaitForAHigherStage(GameTestHelper helper) {
        CrucibleBlockEntity crucible = crucible(helper, 2);
        crucible.items().setStackInSlot(0, new ItemStack(Items.ANCIENT_DEBRIS, 1));
        helper.startSequence().thenExecuteAfter(30, () -> {
            helper.assertTrue(crucible.status() == CrucibleBlockEntity.Status.TOO_HOT, "Antiker Schrott braucht Stufe 3");
            crucible.cheat(3, 1e9);
        }).thenExecuteAfter(10, () -> equal(helper, 180, amount(crucible, Metal.NETHERITE_SCRAP), "Netheritschrott")).thenSucceed();
    }

    /** Wer den Tiegel kleiner umbaut, behält sein Metall, und es schmilzt nichts nach. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void overfullCrucibleJustWaits(GameTestHelper helper) {
        CrucibleBlockEntity crucible = crucible(helper, 5);
        crucible.add(Content.molten(Metal.IRON, crucible.capacity()));
        int before = crucible.total();
        crucible.cheat(1, 1e9);
        crucible.items().setStackInSlot(0, new ItemStack(Items.RAW_IRON, 64));
        helper.startSequence().thenExecuteAfter(30, () -> {
            helper.assertTrue(crucible.status() == CrucibleBlockEntity.Status.FULL, "Der Tiegel ist übervoll");
            equal(helper, 64, crucible.items().getStackInSlot(0).getCount(), "Roheisen");
            equal(helper, before, crucible.total(), "Metall");
            equal(helper, 0, crucible.fluids().fill(Content.molten(Metal.IRON, 100), FluidAction.EXECUTE), "Nachfüllen");
        }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void stageFiveWithBellowsIsVeryFast(GameTestHelper helper) {
        CrucibleBlockEntity crucible = crucible(helper, 5);
        for (int z = 1; z <= 3; z++) {
            for (int y = 0; y < 2; y++) {
                helper.setBlock(HEART.offset(3, y, z), Content.BELLOWS.get().defaultBlockState().setValue(BellowsBlock.FACING, Direction.EAST));
                helper.setBlock(HEART.offset(-3, y, z), Content.BELLOWS.get().defaultBlockState().setValue(BellowsBlock.FACING, Direction.WEST));
            }
        }
        for (int i = 0; i < 9; i++) {
            crucible.items().setStackInSlot(i, new ItemStack(Items.RAW_IRON, 64));
        }
        helper.startSequence().thenExecuteAfter(1, () -> {}).thenWaitUntil(() -> helper.assertTrue(crucible.bellows() == 8, "Blasebälge zählen nicht")).thenExecute(() -> {
            crucible.take(Content.molten(Metal.IRON), Integer.MAX_VALUE);
            for (int i = 0; i < 9; i++) {
                crucible.items().setStackInSlot(i, new ItemStack(Items.RAW_IRON, 64));
            }
        }).thenExecuteAfter(10, () -> {
            // 1280 Erze pro Sekunde, in einer halben Sekunde also mehr als alle neun Fächer.
            equal(helper, 576 * 270, amount(crucible, Metal.IRON), "Eisen aus 576 Roheisen in zehn Ticks");
        }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void swallowsThrownOreButReturnsTheRest(GameTestHelper helper) {
        CrucibleBlockEntity crucible = crucible(helper, 1);
        helper.spawnItem(Items.RAW_IRON, new Vec3(7.5, 5.5, 7.5));
        ItemEntity stick = helper.spawnItem(Items.STICK, new Vec3(7.5, 5.5, 7.5));
        helper.startSequence().thenExecuteAfter(50, () -> {
            equal(helper, 135, amount(crucible, Metal.IRON), "Eisen");
            helper.assertTrue(stick.isAlive() && helper.relativePos(stick.blockPosition()).getZ() < HEART.getZ(), "Der Stock liegt nicht vor dem Feuerloch");
        }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void hopperFeedsTheWall(GameTestHelper helper) {
        CrucibleBlockEntity crucible = crucible(helper, 1);
        BlockPos at = HEART.offset(3, 1, 2);
        helper.setBlock(at, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.WEST));
        HopperBlockEntity hopper = helper.getBlockEntity(at);
        hopper.setItem(0, new ItemStack(Items.RAW_IRON, 2));
        hopper.setItem(1, new ItemStack(Items.COAL, 1));
        hopper.setItem(2, new ItemStack(Items.STICK, 1));
        helper.startSequence().thenExecuteAfter(100, () -> {
            equal(helper, 270, amount(crucible, Metal.IRON), "Eisen");
            helper.assertTrue(crucible.items().getStackInSlot(CrucibleBlockEntity.FUEL).is(Items.COAL), "Kohle gehört ins Brennstoff-Fach");
            helper.assertTrue(crucible.items().getStackInSlot(0).isEmpty(), "Stock im Erzfach");
        }).thenSucceed();
    }

    // ---------------------------------------------------------------- Mischen und Ausbauen

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void mixesOnlyWhenSwitchedOn(GameTestHelper helper) {
        CrucibleBlockEntity crucible = crucible(helper, 1);
        crucible.add(Content.molten(Metal.COPPER, 1000));
        crucible.add(Content.molten(Metal.IRON, 400));
        helper.startSequence().thenExecuteAfter(20, () -> {
            equal(helper, 0, amount(crucible, Metal.EMBER_COPPER), "Glutkupfer ohne Auftrag");
            crucible.act(player(helper), new CrucibleAction(0, Op.ALLOY, 0, Sternengiesserei.id("alloy/ember_copper")));
        }).thenExecuteAfter(160, () -> {
            equal(helper, 1200, amount(crucible, Metal.EMBER_COPPER), "Glutkupfer");
            equal(helper, 200, amount(crucible, Metal.COPPER), "Übriges Kupfer");
            equal(helper, 0, amount(crucible, Metal.IRON), "Übriges Eisen");
        }).thenSucceed();
    }

    @GameTest(template = "empty")
    public static void upgradeCostsMetalFromTheCrucible(GameTestHelper helper) {
        CrucibleBlockEntity crucible = crucible(helper, 1);
        crucible.add(Content.molten(Metal.EMBER_COPPER, 1439));
        crucible.act(player(helper), new CrucibleAction(0, Op.UPGRADE, 0, CrucibleAction.NONE));
        equal(helper, 1, crucible.stage(), "Stufe mit zu wenig Metall");
        crucible.add(Content.molten(Metal.EMBER_COPPER, 11));
        crucible.act(player(helper), new CrucibleAction(0, Op.UPGRADE, 0, CrucibleAction.NONE));
        equal(helper, 2, crucible.stage(), "Stufe");
        equal(helper, 10, amount(crucible, Metal.EMBER_COPPER), "Übriges Glutkupfer");
        helper.startSequence().thenExecuteAfter(3, () -> helper.assertBlockProperty(HEART, CrucibleBlock.LEVEL, 2)).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void starFallsIntoTheCrucible(GameTestHelper helper) {
        CrucibleBlockEntity crucible = crucible(helper, 3);
        crucible.throwStar();
        helper.startSequence().thenExecuteAfter(CrucibleBlockEntity.STAR_FLIGHT + 4, () -> equal(helper, 300, amount(crucible, Metal.STARLIGHT), "Sternenlicht"))
                .thenExecute(() -> {
                    for (BlockPos pos : BlockPos.betweenClosed(5, 7, 5, 9, 7, 9)) {
                        helper.setBlock(pos, Blocks.STONE);
                    }
                }).thenExecuteAfter(30, () -> {
                    equal(helper, 0, crucible.openColumns(), "Himmel über dem Deckel");
                    crucible.throwStar();
                }).thenExecuteAfter(30, () -> equal(helper, 300, amount(crucible, Metal.STARLIGHT), "Sternenlicht unter dem Deckel")).thenSucceed();
    }

    // ---------------------------------------------------------------- Gießen

    private static TapBlockEntity tap(GameTestHelper helper, BlockPos pos, Metal only) {
        helper.setBlock(pos, Content.TAP.get().defaultBlockState().setValue(TapBlock.FACING, Direction.EAST));
        TapBlockEntity tap = helper.getBlockEntity(pos);
        if (only != null) {
            tap.set(Content.molten(only), null);
        }
        tap.open(true);
        return tap;
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void castsIngotsIntoTheChestBelow(GameTestHelper helper) {
        CrucibleBlockEntity crucible = crucible(helper, 1);
        crucible.add(Content.molten(Metal.COPPER, 90));
        crucible.add(Content.molten(Metal.IRON, 180));
        BlockPos table = HEART.offset(3, 0, 2);
        helper.setBlock(table.below(), Blocks.CHEST);
        helper.setBlock(table, Content.TABLE.get());
        click(helper, player(helper), table, new ItemStack(Content.MOLDS.get(Shape.INGOT).get()));
        tap(helper, table.above(), Metal.IRON);
        ChestBlockEntity chest = helper.getBlockEntity(table.below());
        helper.startSequence().thenExecuteAfter(200, () -> {
            equal(helper, 2, chest.countItem(Items.IRON_INGOT), "Eisenbarren in der Kiste");
            equal(helper, 0, amount(crucible, Metal.IRON), "Übriges Eisen");
            equal(helper, 90, amount(crucible, Metal.COPPER), "Kupfer bleibt drin");
        }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void channelsFeedEveryMoldWithoutLoss(GameTestHelper helper) {
        CrucibleBlockEntity crucible = crucible(helper, 1);
        crucible.add(Content.molten(Metal.GOLD, 90 + 360 + 810 + 90 + 5));
        // Hahn über der ersten Rinne, von dort nach Osten und um die Ecke, eine Stufe tiefer geht es weiter.
        BlockPos start = HEART.offset(3, 0, 2);
        for (BlockPos pos : new BlockPos[] {start, start.east(), start.east(2), start.east(2).south()}) {
            helper.setBlock(pos, Content.CHANNEL.get());
        }
        BlockPos plates = start.east().north();
        BlockPos gear = start.east().south();
        BlockPos basin = start.east(2).south(2);
        BlockPos ingot = start.north();
        helper.setBlock(plates, Content.TABLE.get());
        helper.setBlock(gear, Content.TABLE.get());
        helper.setBlock(ingot, Content.TABLE.get());
        helper.setBlock(basin, Content.BASIN.get());
        FakePlayer player = player(helper);
        click(helper, player, plates, new ItemStack(Content.MOLDS.get(Shape.INGOT).get()));
        click(helper, player, gear, new ItemStack(Content.MOLDS.get(Shape.PLATE).get()));
        click(helper, player, ingot, new ItemStack(Content.MOLDS.get(Shape.NUGGET).get()));
        tap(helper, start.above(), null);
        helper.startSequence().thenExecuteAfter(250, () -> {
            CasterBlockEntity a = helper.getBlockEntity(plates);
            CasterBlockEntity b = helper.getBlockEntity(ingot);
            CasterBlockEntity c = helper.getBlockEntity(basin);
            CasterBlockEntity d = helper.getBlockEntity(gear);
            helper.assertTrue(a.output().is(Items.GOLD_INGOT), "Kein Goldbarren, sondern " + a.output());
            helper.assertTrue(b.output().is(Items.GOLD_NUGGET), "Kein Goldklumpen, sondern " + b.output());
            helper.assertTrue(c.output().is(Items.GOLD_BLOCK), "Kein Goldblock, sondern " + c.output() + c.fluid());
            int used = 90 + 10 + 810 + d.fluid().getAmount() + (d.output().isEmpty() ? 0 : 90);
            equal(helper, 90 + 360 + 810 + 90 + 5 - used, crucible.total(), "Übriges Gold");
        }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void halfCastBecomesNuggets(GameTestHelper helper) {
        BlockPos table = new BlockPos(3, 2, 3);
        helper.setBlock(table, Content.TABLE.get());
        click(helper, player(helper), table, new ItemStack(Content.MOLDS.get(Shape.INGOT).get()));
        CasterBlockEntity caster = helper.getBlockEntity(table);
        for (int i = 0; i < 4; i++) {
            caster.fluids().fill(Content.molten(Metal.IRON, 10), FluidAction.EXECUTE);
        }
        helper.startSequence().thenExecuteAfter(230, () -> {
            helper.assertTrue(caster.fluid().isEmpty() && caster.output().is(Items.IRON_NUGGET), "Der halbe Guss blockiert den Tisch");
            equal(helper, 4, caster.output().getCount(), "Klumpen");
        }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void wheelCastsNonstopAndUpgrades(GameTestHelper helper) {
        BlockPos at = new BlockPos(3, 3, 3);
        helper.setBlock(at.below(), Blocks.CHEST);
        helper.setBlock(at, Content.WHEEL.get());
        WheelBlockEntity wheel = helper.getBlockEntity(at);
        FakePlayer player = player(helper);
        click(helper, player, at, new ItemStack(Content.MOLDS.get(Shape.INGOT).get()));
        for (Metal metal : new Metal[] {Metal.STAR_STEEL, Metal.COMET_GOLD, Metal.NOVA}) {
            click(helper, player, at, new ItemStack(Content.INGOTS.get(metal).get(), 8));
        }
        equal(helper, 4, wheel.stage(), "Stufe");
        ChestBlockEntity chest = helper.getBlockEntity(at.below());
        int[] given = {0};
        helper.onEachTick(() -> given[0] += wheel.fluids().fill(Content.molten(Metal.IRON, 90 * 40), FluidAction.EXECUTE));
        helper.startSequence().thenExecuteAfter(41, () -> {
            int made = chest.countItem(Items.IRON_INGOT) + count(wheel.automation(), Items.IRON_INGOT);
            helper.assertTrue(made >= 950 && made <= 1100, "In zwei Sekunden sollten es rund 1000 sein, es sind " + made);
            equal(helper, given[0], made * 90 + wheel.fluid().getAmount(), "Eisen insgesamt");
        }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void pipesReachTheMetal(GameTestHelper helper) {
        CrucibleBlockEntity crucible = crucible(helper, 1);
        var tank = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(HEART.offset(2, 1, 2)), Direction.EAST);
        helper.assertTrue(tank != null, "Die Wand hat keinen Anschluss");
        equal(helper, 500, tank.fill(Content.molten(Metal.TIN, 500), FluidAction.EXECUTE), "Zinn hinein");
        equal(helper, 0, tank.fill(new FluidStack(Fluids.WATER, 500), FluidAction.EXECUTE), "Wasser hinein");
        equal(helper, 200, tank.drain(Content.molten(Metal.TIN, 200), FluidAction.EXECUTE).getAmount(), "Zinn heraus");
        equal(helper, 300, amount(crucible, Metal.TIN), "Übriges Zinn");
        helper.succeed();
    }

    /** Gießen und wieder schmelzen darf nie mehr Metall ergeben. */
    @GameTest(template = "empty")
    public static void castingNeverCreatesMetal(GameTestHelper helper) {
        int parts = 0;
        for (Metal metal : Metal.values()) {
            for (Shape shape : Shape.values()) {
                ItemStack result = Casts.result(metal, shape);
                Melting.Melt melt = Melting.of(helper.getLevel(), result);
                if (melt != null) {
                    helper.assertTrue(!melt.ore() && melt.amount() <= shape.cost, result + " gibt mehr Metall zurück, als es kostet");
                    parts++;
                }
            }
        }
        helper.assertTrue(parts >= 20, "Nur " + parts + " Teile gefunden");
        var recipes = helper.getLevel().getRecipeManager().getAllRecipesFor(Content.ALLOYING.get());
        equal(helper, 10, recipes.size(), "Mischrezepte");
        for (var recipe : recipes) {
            int in = recipe.value().inputs().stream().mapToInt(FluidStack::getAmount).sum();
            helper.assertTrue(recipe.value().result().getAmount() <= in, recipe.id() + " gibt mehr, als hineingeht");
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- Werkzeug

    @GameTest(template = "empty")
    public static void cometPickaxeDigsWide(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(5, 4, 5, 9, 8, 6)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        FakePlayer player = player(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setYRot(0);
        player.setXRot(0);
        ItemStack pickaxe = new ItemStack(Content.TOOLS.get(Metal.COMET_GOLD).get(Shape.PICKAXE).get());
        player.setItemInHand(InteractionHand.MAIN_HAND, pickaxe);
        helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(7, 6, 5))), "Abbauen geht nicht");
        int gone = 0;
        for (BlockPos pos : BlockPos.betweenClosed(5, 4, 5, 9, 8, 6)) {
            gone += helper.getBlockState(pos).isAir() ? 1 : 0;
        }
        equal(helper, 9, gone, "Abgebaute Blöcke");
        equal(helper, 9, pickaxe.getDamageValue(), "Abnutzung");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void emberPickaxeSmelts(GameTestHelper helper) {
        BlockPos at = new BlockPos(7, 4, 5);
        helper.setBlock(at, Blocks.IRON_ORE);
        FakePlayer player = player(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Content.TOOLS.get(Metal.EMBER_COPPER).get(Shape.PICKAXE).get()));
        player.gameMode.destroyBlock(helper.absolutePos(at));
        helper.assertItemEntityPresent(Items.IRON_INGOT, at, 2);
        helper.succeed();
    }
}
