package io.github.stanis360.wurmloch.test;

import io.github.stanis360.wurmloch.Kind;
import io.github.stanis360.wurmloch.ModContent;
import io.github.stanis360.wurmloch.Wurmloch;
import io.github.stanis360.wurmloch.block.EternalWormhole;
import io.github.stanis360.wurmloch.block.LinkHole;
import io.github.stanis360.wurmloch.block.Machine;
import io.github.stanis360.wurmloch.block.Status;
import io.github.stanis360.wurmloch.data.Trade;
import io.github.stanis360.wurmloch.data.Worlds;
import io.github.stanis360.wurmloch.menu.MachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Wurmloch.ID)
@PrefixGameTestTemplate(false)
public final class WurmlochTests {
    private static final BlockPos AT = new BlockPos(1, 2, 1);

    private static Machine place(GameTestHelper helper, Kind kind, BlockPos pos, int tier) {
        helper.setBlock(pos, ModContent.MACHINES.get(kind).get());
        Machine machine = helper.getBlockEntity(pos);
        while (machine.tier() < tier) {
            machine.upgrade();
        }
        fill(machine);
        return machine;
    }

    private static void fill(Machine machine) {
        machine.energy().receiveEnergy(Integer.MAX_VALUE, false);
    }

    private static int count(Machine machine, Item item) {
        int n = 0;
        for (int i = machine.kind.inputs; i < machine.items().getSlots(); i++) {
            ItemStack stack = machine.items().getStackInSlot(i);
            n += stack.is(item) ? stack.getCount() : 0;
        }
        return n;
    }

    private static int total(Machine machine) {
        int n = 0;
        for (int i = machine.kind.inputs; i < machine.items().getSlots(); i++) {
            n += machine.items().getStackInSlot(i).getCount();
        }
        return n;
    }

    private static ItemStack lens(Worlds.Lens lens) {
        return ModContent.LENSES.get(lens.ordinal()).toStack();
    }

    @GameTest(template = "empty")
    public static void tinyHoleWorksWithoutPower(GameTestHelper helper) {
        Machine hole = place(helper, Kind.TINY_HOLE, AT, 1);
        hole.choose(1);
        helper.succeedWhen(() -> helper.assertTrue(total(hole) > 0, "kein Fund"));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void excavatorNeedsLensAndPushesIntoChest(GameTestHelper helper) {
        helper.setBlock(AT.east(), Blocks.CHEST);
        Machine excavator = place(helper, Kind.EXCAVATOR, AT, 3);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(excavator.status() == Status.NEED, "läuft ohne Linse");
            excavator.items().setStackInSlot(0, lens(Worlds.Lens.OVERWORLD));
        });
        helper.runAfterDelay(80, () -> {
            ChestBlockEntity chest = helper.getBlockEntity(AT.east());
            helper.assertFalse(chest.isEmpty(), "Kiste leer");
            excavator.choose(3);
            helper.runAfterDelay(2, () -> {
                helper.assertTrue(excavator.status() == Status.NEED_TIER, "Tiefe 4 geht schon mit Stufe 3");
                helper.succeed();
            });
        });
    }

    /** Mit 256 Zügen je Sekunde muss jede Linse nur liefern, was ihre Welt hat, und nichts verschlucken. */
    @GameTest(template = "empty")
    public static void lensesRollExactAmounts(GameTestHelper helper) {
        for (Worlds.Lens lens : Worlds.Lens.values()) {
            for (int depth = 0; depth < Worlds.DEPTHS; depth++) {
                int d = depth;
                double sum = lens.available().stream().mapToDouble(f -> lens.chance(f, d)).sum();
                helper.assertTrue(Math.abs(sum - 1) < 1e-4, lens + ": Chancen ergeben " + sum);
                helper.assertTrue(lens.roll(depth, 500, helper.getLevel().random).stream().noneMatch(ItemStack::isEmpty), lens + " liefert Leeres");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void endlessFallTurnsCobbleIntoChoice(GameTestHelper helper) {
        Machine fall = place(helper, Kind.ENDLESS_FALL, AT, 3);
        fall.choose(2);
        fall.items().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 16));
        helper.succeedWhen(() -> {
            helper.assertTrue(count(fall, Items.RAW_IRON) == 16, "Eisen: " + count(fall, Items.RAW_IRON));
            helper.assertTrue(fall.items().getStackInSlot(0).isEmpty(), "Bruchstein übrig");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void tradeGateKeepsChange(GameTestHelper helper) {
        Machine gate = place(helper, Kind.TRADE_GATE, AT, 3);
        gate.choose(2);
        gate.items().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        helper.succeedWhen(() -> {
            helper.assertTrue(count(gate, Items.RAW_IRON) == 1, "Eisen: " + count(gate, Items.RAW_IRON));
            helper.assertTrue(gate.extra() == 24, "Guthaben " + gate.extra());
        });
    }

    @GameTest(template = "empty")
    public static void tradingInCirclesLosesValue(GameTestHelper helper) {
        for (Trade.Offer offer : Trade.offers()) {
            int back = Trade.value(offer.goods().stack());
            helper.assertTrue(back < offer.price(), offer.goods().key() + " bringt " + back + " bei Preis " + offer.price());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void turbineNeedsBothSides(GameTestHelper helper) {
        Machine turbine = place(helper, Kind.GRADIENT_TURBINE, AT, 1);
        turbine.items().setStackInSlot(0, new ItemStack(Items.MAGMA_BLOCK));
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(turbine.energy().getEnergyStored() == 0, "läuft ohne kalte Seite");
            turbine.items().setStackInSlot(1, new ItemStack(Items.SNOW_BLOCK));
            helper.runAfterDelay(20, () -> {
                int stored = turbine.energy().getEnergyStored();
                helper.assertTrue(stored >= 15 * 120, "nur " + stored + " FE");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty")
    public static void mirrorsHelpTheSun(GameTestHelper helper) {
        Machine sun = place(helper, Kind.SUN_WINDOW, AT, 1);
        helper.setBlock(AT.east(), ModContent.MIRROR.get());
        helper.setBlock(AT.south(), ModContent.MIRROR.get());
        helper.runAfterDelay(45, () -> {
            helper.assertTrue(sun.extra() % 100 == 2, "Spiegel gezählt: " + sun.extra() % 100);
            helper.assertTrue(sun.energy().getEnergyStored() > 0, "kein Strom");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void collapseGivesBurst(GameTestHelper helper) {
        Machine collapse = place(helper, Kind.COLLAPSE_GENERATOR, AT, 1);
        collapse.items().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 4));
        helper.runAfterDelay(50, () -> helper.assertTrue(collapse.energy().getEnergyStored() == 0, "Strom vor dem Zusammenbruch"));
        helper.runAfterDelay(110, () -> {
            helper.assertTrue(collapse.energy().getEnergyStored() == 8_400, "Strom: " + collapse.energy().getEnergyStored());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void pressSplitsIngredientsAcrossSlots(GameTestHelper helper) {
        Machine press = place(helper, Kind.SPACE_PRESS, AT, 1);
        press.items().setStackInSlot(0, new ItemStack(Items.COPPER_INGOT, 1));
        press.items().setStackInSlot(4, new ItemStack(Items.COPPER_INGOT, 1));
        press.items().setStackInSlot(7, new ItemStack(Items.IRON_INGOT, 1));
        press.items().setStackInSlot(8, ModContent.SHARD.toStack());
        helper.succeedWhen(() -> helper.assertTrue(count(press, ModContent.ALLOY.get()) == 2, "keine Legierung"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void gardenGrowsCropsAndTrees(GameTestHelper helper) {
        Machine garden = place(helper, Kind.GARDEN_HOLE, AT, 3);
        garden.items().setStackInSlot(0, new ItemStack(Items.WHEAT_SEEDS));
        garden.items().setStackInSlot(1, new ItemStack(Items.CHERRY_SAPLING));
        helper.succeedWhen(() -> {
            helper.assertTrue(count(garden, Items.WHEAT) > 0, "kein Weizen");
            helper.assertTrue(count(garden, Items.CHERRY_LOG) > 0, "kein Kirschholz");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void preyHoleYieldsLoot(GameTestHelper helper) {
        Machine prey = place(helper, Kind.PREY_HOLE, AT, 4);
        ItemStack sphere = ModContent.ECHO_SPHERE.toStack();
        sphere.set(ModContent.CAUGHT.get(), BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.BLAZE));
        helper.assertTrue(prey.items().isItemValid(0, sphere) && !prey.items().isItemValid(0, ModContent.ECHO_SPHERE.toStack()), "Kugelprüfung falsch");
        prey.items().setStackInSlot(0, sphere);
        helper.succeedWhen(() -> helper.assertTrue(count(prey, Items.BLAZE_ROD) > 0, "keine Lohenruten"));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void placeAndBreakWorkTogether(GameTestHelper helper) {
        Machine placer = place(helper, Kind.PLACE_HOLE, new BlockPos(1, 2, 2), 3);
        Direction front = placer.facing();
        placer.items().setStackInSlot(0, new ItemStack(Items.STONE, 1));
        BlockPos target = new BlockPos(1, 2, 2).relative(front);
        helper.runAfterDelay(30, () -> {
            helper.assertBlockPresent(Blocks.STONE, target);
            BlockPos behind = target.relative(front.getOpposite());
            helper.setBlock(behind, Blocks.AIR);
            Machine breaker = place(helper, Kind.BREAK_HOLE, behind, 3);
            helper.succeedWhen(() -> helper.assertTrue(count(breaker, Items.COBBLESTONE) == 1, "nichts abgebaut"));
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void suctionKeepsWholeStack(GameTestHelper helper) {
        Machine suction = place(helper, Kind.SUCTION_HOLE, AT, 1);
        helper.spawnItem(Items.DIAMOND, 1.5f, 3.5f, 2.5f).setItem(new ItemStack(Items.DIAMOND, 40));
        helper.succeedWhen(() -> helper.assertTrue(count(suction, Items.DIAMOND) == 40, "Diamanten: " + count(suction, Items.DIAMOND)));
    }

    @GameTest(template = "empty")
    public static void springFillsWithChosenFluid(GameTestHelper helper) {
        Machine spring = place(helper, Kind.SPRING_HOLE, AT, 1);
        spring.choose(1);
        helper.succeedWhen(() -> helper.assertTrue(spring.fluids().getFluidInTank(0).is(Fluids.LAVA) && spring.extra() >= 20, "keine Lava"));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void linksMoveItemsAndPower(GameTestHelper helper) {
        BlockPos from = new BlockPos(0, 2, 0);
        BlockPos to = new BlockPos(2, 2, 2);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Machine entry = place(helper, Kind.LINK_HOLE, from, 1);
        Machine exit = place(helper, Kind.LINK_HOLE, to, 1);
        entry.placedBy(player);
        exit.placedBy(player);
        entry.choose(5);
        exit.choose(5);
        exit.choose(16);
        helper.assertTrue(((LinkHole) exit).isExit(), "Richtung nicht gedreht");
        helper.setBlock(from.above(), Blocks.CHEST);
        helper.setBlock(to.above(), Blocks.CHEST);
        ((ChestBlockEntity) helper.getBlockEntity(from.above())).setItem(0, new ItemStack(Items.EMERALD, 20));
        Machine sun = place(helper, Kind.SUN_WINDOW, from.below(), 1);
        helper.setBlock(to.below(), ModContent.MACHINES.get(Kind.EXCAVATOR).get());
        Machine excavator = helper.getBlockEntity(to.below());
        helper.succeedWhen(() -> {
            helper.assertTrue(((ChestBlockEntity) helper.getBlockEntity(to.above())).countItem(Items.EMERALD) == 20, "Smaragde fehlen");
            helper.assertTrue(((ChestBlockEntity) helper.getBlockEntity(from.above())).isEmpty(), "Smaragde verdoppelt");
            helper.assertTrue(excavator.energy().getEnergyStored() > 0, "kein Strom, Quelle hat " + sun.energy().getEnergyStored());
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void eternalWormholeOpensAndFetches(GameTestHelper helper) {
        EternalWormhole hole = (EternalWormhole) place(helper, Kind.ETERNAL_WORMHOLE, AT, 1);
        hole.wish(new ItemStack(Items.NETHER_STAR));
        for (int i = 0; i < 7; i++) {
            hole.items().setStackInSlot(i, ModContent.SEGMENTS.get(i).toStack());
        }
        helper.assertFalse(hole.items().isItemValid(7, ModContent.SEGMENTS.get(0).toStack()), "falsches Segment passt");
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(hole.status() == Status.NEED && !hole.isOpen(), "öffnet mit sieben Segmenten");
            hole.items().setStackInSlot(7, ModContent.SEGMENTS.get(7).toStack());
        });
        helper.assertFalse(EternalWormhole.canFetch(ModContent.MACHINES.get(Kind.ETERNAL_WORMHOLE).toStack()), "holt sich selbst");
        helper.onEachTick(() -> {
            // Der Test lädt schneller, als es ein Kabel könnte.
            if (!hole.isOpen()) {
                hole.setExtra(Math.max(hole.extra(), 1_999_000_000_000L));
            }
            fill(hole);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(hole.isOpen(), "noch zu");
            helper.assertTrue(count(hole, Items.NETHER_STAR) >= 64, "kein Stern");
            helper.assertTrue(hole.items().getStackInSlot(0).isEmpty(), "Segmente nicht verbraucht");
        });
    }

    /** Stufe, Inhalt und Strom bleiben beim Abbauen erhalten. */
    @GameTest(template = "empty")
    public static void breakingKeepsEverything(GameTestHelper helper) {
        Machine excavator = place(helper, Kind.EXCAVATOR, AT, 4);
        excavator.items().setStackInSlot(0, lens(Worlds.Lens.NETHER));
        int stored = excavator.energy().getEnergyStored();
        ItemStack drop = net.minecraft.world.level.block.Block.getDrops(excavator.getBlockState(), helper.getLevel(), helper.absolutePos(AT), excavator).getFirst();
        helper.setBlock(AT, Blocks.AIR);
        helper.setBlock(AT, ModContent.MACHINES.get(Kind.EXCAVATOR).get());
        net.minecraft.world.item.BlockItem.updateCustomBlockEntityTag(helper.getLevel(), null, helper.absolutePos(AT), drop);
        Machine again = helper.getBlockEntity(AT);
        helper.assertTrue(again.tier() == 4 && again.energy().getEnergyStored() == stored && !again.items().getStackInSlot(0).isEmpty(), "etwas ging verloren");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void upgradeTakesRingFromInventory(GameTestHelper helper) {
        Machine press = place(helper, Kind.SPACE_PRESS, AT, 1);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        MachineMenu menu = new MachineMenu(1, player.getInventory(), press);
        helper.assertFalse(menu.clickMenuButton(player, MachineMenu.BUTTON_UPGRADE), "Ausbau ohne Ring");
        player.getInventory().add(ModContent.ring(3).toStack());
        helper.assertFalse(menu.clickMenuButton(player, MachineMenu.BUTTON_UPGRADE), "Stufe übersprungen");
        player.getInventory().add(ModContent.ring(2).toStack());
        helper.assertTrue(menu.clickMenuButton(player, MachineMenu.BUTTON_UPGRADE) && press.tier() == 2, "kein Ausbau");
        helper.assertTrue(player.getInventory().countItem(ModContent.ring(2).get()) == 0, "Ring nicht verbraucht");
        helper.succeed();
    }

    /** Leitungen dürfen Eingaben nicht wieder herausziehen. */
    @GameTest(template = "empty")
    public static void automationCannotTakeInputs(GameTestHelper helper) {
        Machine fall = place(helper, Kind.ENDLESS_FALL, AT, 1);
        var handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(AT), Direction.UP);
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.COBBLESTONE, 5), false).isEmpty(), "nimmt keinen Bruchstein");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.DIRT), true).getCount() == 1, "nimmt Erde");
        helper.assertTrue(handler.extractItem(0, 5, true).isEmpty(), "gibt Eingabe heraus");
        fall.setChanged();
        helper.succeed();
    }
}
