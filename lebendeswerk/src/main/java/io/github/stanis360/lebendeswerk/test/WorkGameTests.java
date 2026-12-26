package io.github.stanis360.lebendeswerk.test;

import io.github.stanis360.lebendeswerk.Content;
import io.github.stanis360.lebendeswerk.Lebendeswerk;
import io.github.stanis360.lebendeswerk.block.NestBlock;
import io.github.stanis360.lebendeswerk.block.NestBlockEntity;
import io.github.stanis360.lebendeswerk.item.OrganItem;
import io.github.stanis360.lebendeswerk.logic.Body;
import io.github.stanis360.lebendeswerk.logic.Organ;
import io.github.stanis360.lebendeswerk.logic.WorkMath;
import io.github.stanis360.lebendeswerk.menu.WorkMenu;
import io.github.stanis360.lebendeswerk.net.WorkAction;
import io.github.stanis360.lebendeswerk.net.WorkAction.Op;
import io.github.stanis360.lebendeswerk.work.Metabolism.Status;
import io.github.stanis360.lebendeswerk.work.Way;
import io.github.stanis360.lebendeswerk.work.Ways;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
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
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Lebendeswerk.ID)
@PrefixGameTestTemplate(false)
public final class WorkGameTests {
    /** Das Nest, das Werk wächst nach Süden. */
    private static final BlockPos NEST = new BlockPos(7, 4, 3);
    private static final BlockPos CHEST = NEST.below();

    private WorkGameTests() {}

    private static NestBlockEntity nest(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(1, 3, 1, 14, 3, 14)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        helper.setBlock(CHEST, Blocks.CHEST);
        helper.setBlock(NEST, Content.NEST.get().defaultBlockState().setValue(NestBlock.FACING, Direction.SOUTH));
        NestBlockEntity nest = helper.getBlockEntity(NEST);
        nest.cheat(1, false, 200_000);
        return nest;
    }

    private static int at(int column, int row) {
        return WorkMath.chamber(column, row);
    }

    private static void put(NestBlockEntity nest, int column, int row, Organ organ, int level) {
        ItemStack stack = Content.ORGANS.get(organ).toStack();
        if (level > 1) {
            stack.set(Content.LEVEL.get(), level);
        }
        nest.organs.setStackInSlot(at(column, row), stack);
    }

    private static void toggle(NestBlockEntity nest, int column, int row, String program) {
        ItemStack stack = nest.organs.getStackInSlot(at(column, row)).copy();
        OrganItem.toggle(stack, program);
        nest.organs.setStackInSlot(at(column, row), stack);
    }

    private static void water(NestBlockEntity nest) {
        nest.fluids().fill(new FluidStack(Fluids.WATER, 100_000), FluidAction.EXECUTE);
    }

    /** Legt etwas über die Schnittstelle für Rohre hinein und gibt zurück, was nicht angenommen wurde. */
    private static int feed(NestBlockEntity nest, Item item, int count) {
        return ItemHandlerHelper.insertItemStacked(nest.automation(), new ItemStack(item, count), false).getCount();
    }

    private static int inChest(GameTestHelper helper, Item item) {
        ChestBlockEntity chest = helper.getBlockEntity(CHEST);
        return chest.countItem(item);
    }

    private static void equal(GameTestHelper helper, int wanted, int got, String what) {
        helper.assertTrue(wanted == got, what + ": erwartet " + wanted + ", ist " + got);
    }

    private static FakePlayer player(GameTestHelper helper) {
        FakePlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.getInventory().clearContent();
        player.setGameMode(GameType.SURVIVAL);
        player.setShiftKeyDown(false);
        Vec3 at = helper.absoluteVec(new Vec3(5.5, 4, 4.5));
        player.setPos(at.x, at.y, at.z);
        return player;
    }

    private static Item dust(GameTestHelper helper, String metal) {
        for (Ways.Program program : Ways.of(helper.getLevel()).programs(Organ.MARROW)) {
            for (Way way : program.ways) {
                if (way.id().equals("crystal/" + metal)) {
                    return way.makes().getFirst().getItem();
                }
            }
        }
        throw new IllegalStateException("Kein Staub für " + metal);
    }

    // ---------------------------------------------------------------- Körper

    @GameTest(template = "empty")
    public static void hatchesAndLeavesNothingBehind(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        List<BlockPos> blocks = nest.body().blocks();
        equal(helper, 7, blocks.size(), "Körperblöcke der Larve");
        helper.runAfterDelay(3, () -> {
            blocks.forEach(pos -> helper.assertTrue(helper.getLevel().getBlockState(pos).is(Content.BODY), "Hier fehlt Körper: " + pos));
            helper.setBlock(NEST, Blocks.AIR);
            blocks.forEach(pos -> helper.assertTrue(helper.getLevel().getBlockState(pos).isAir(), "Hier blieb Körper stehen: " + pos));
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void breakingTheBodyPacksEverything(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        helper.setBlock(CHEST, Blocks.STONE);
        put(nest, 0, 0, Organ.HEART, 3);
        nest.metabolism.stock.add(new ItemStack(Items.DIAMOND), 5000, true);
        nest.cheat(2, false, 1234);
        helper.runAfterDelay(3, () -> {
            BlockPos body = nest.body().at(1, 1, 0);
            helper.getLevel().destroyBlock(body, true);
            helper.assertBlockPresent(Blocks.AIR, NEST);
            List<ItemEntity> drops = helper.getEntities(net.minecraft.world.entity.EntityType.ITEM, NEST, 3);
            equal(helper, 1, drops.size(), "Gegenstände am Boden");
            ItemStack packed = drops.getFirst().getItem().copy();
            drops.getFirst().discard();
            FakePlayer player = player(helper);
            player.setYRot(0);
            player.setItemInHand(InteractionHand.MAIN_HAND, packed);
            BlockPos floor = helper.absolutePos(NEST.below().east(2));
            player.gameMode.useItemOn(player, helper.getLevel(), packed, InteractionHand.MAIN_HAND, new BlockHitResult(floor.getCenter().add(0, 0.5, 0), Direction.UP, floor, false));
            NestBlockEntity again = helper.getBlockEntity(NEST.east(2));
            equal(helper, 2, again.stage(), "Größe");
            equal(helper, 3, OrganItem.level(again.organs.getStackInSlot(at(0, 0))), "Stufe des Herzens");
            equal(helper, 5000, again.metabolism.stock.count(Items.DIAMOND), "Diamanten");
            equal(helper, 1234, (int) again.metabolism.energy, "Strom");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void growsOnlyWithRoomAndPayment(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        FakePlayer player = player(helper);
        WorkMenu menu = new WorkMenu(1, player.getInventory(), nest, -1);
        WorkAction grow = new WorkAction(1, Op.GROW, 0, "", ItemStack.EMPTY);
        nest.act(player, menu, grow);
        equal(helper, 1, nest.stage(), "Ohne Material");
        player.getInventory().add(new ItemStack(Content.LIVING.get(0).get(), 20));
        nest.metabolism.stock.add(new ItemStack(Content.LIVING.get(0).get()), 20, true);
        BlockPos stone = new Body(nest.getBlockPos(), Direction.SOUTH, 2, false).at(3, 1, 0);
        helper.getLevel().setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        nest.act(player, menu, grow);
        equal(helper, 1, nest.stage(), "Mit Stein im Weg");
        helper.assertTrue(helper.getLevel().getBlockState(stone).is(Blocks.STONE), "Der Stein bleibt stehen");
        helper.getLevel().removeBlock(stone, false);
        nest.act(player, menu, grow);
        equal(helper, 2, nest.stage(), "Mit Platz und Material");
        equal(helper, 8, player.getInventory().countItem(Content.LIVING.get(0).get()) + nest.metabolism.stock.count(Content.LIVING.get(0).get()), "Rest");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void clickingAChamberInsertsTheOrgan(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        helper.runAfterDelay(3, () -> {
            FakePlayer player = player(helper);
            ItemStack held = Content.ORGANS.get(Organ.STOMACH).toStack(3);
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
            BlockPos pos = nest.body().at(2, 2, 0);
            Vec3 west = pos.getCenter().add(-0.5, 0.2, 0.1);
            player.gameMode.useItemOn(player, helper.getLevel(), held, InteractionHand.MAIN_HAND, new BlockHitResult(west, Direction.WEST, pos, false));
            helper.assertTrue(OrganItem.organ(nest.organs.getStackInSlot(at(2, 1))) == Organ.STOMACH, "Das Organ sitzt nicht in der angeklickten Kammer");
            equal(helper, 2, held.getCount(), "Übrige Organe");
            equal(helper, Body.HEAD, nest.body().chamberAt(nest.body().at(3, 2, 0), nest.body().at(3, 2, 0).getCenter()), "Kopf");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void chambersMatchBlocksInAllDirections(GameTestHelper helper) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (int stage = 1; stage <= WorkMath.MAX_STAGE; stage++) {
                Body body = new Body(helper.absolutePos(NEST), facing, stage, false);
                int s = body.scale();
                for (int f = 0; f < body.columns() * s; f++) {
                    for (int u = 0; u < body.rows() * s; u++) {
                        BlockPos pos = body.at(f, s + u, 0);
                        for (Direction side : Direction.values()) {
                            Vec3 hit = pos.getCenter().relative(side, 0.5);
                            equal(helper, at(f / s, u / s), body.chamberAt(pos, hit), facing + " Größe " + stage + " Block " + f + "/" + u + " von " + side);
                        }
                    }
                }
            }
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- Erz

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void stomachAloneMakesThreeFromTwo(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 1, 0, Organ.HEART, 1);
        put(nest, 0, 0, Organ.STOMACH, 1);
        put(nest, 1, 1, Organ.EMBER, 1);
        helper.runAfterDelay(2, () -> equal(helper, 0, feed(nest, Items.RAW_IRON, 10), "Abgelehnt"));
        helper.succeedWhen(() -> equal(helper, 15, inChest(helper, Items.IRON_INGOT), "Barren in der Kiste"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void kidneyNextDoorDoubles(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 1, 0, Organ.HEART, 1);
        put(nest, 0, 0, Organ.STOMACH, 1);
        put(nest, 0, 1, Organ.KIDNEY, 1);
        water(nest);
        helper.runAfterDelay(2, () -> feed(nest, Items.RAW_GOLD, 8));
        Item dust = dust(helper, "gold");
        helper.succeedWhen(() -> equal(helper, 16, inChest(helper, dust), "Goldstaub"));
    }

    @GameTest(template = "empty", timeoutTicks = 900)
    public static void wholeChainTriples(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 1, 0, Organ.HEART, 1);
        put(nest, 0, 0, Organ.STOMACH, 1);
        put(nest, 0, 1, Organ.GALL, 1);
        put(nest, 1, 1, Organ.KIDNEY, 1);
        put(nest, 2, 1, Organ.MARROW, 1);
        put(nest, 2, 0, Organ.EMBER, 1);
        water(nest);
        helper.runAfterDelay(2, () -> {
            equal(helper, 0, feed(nest, Items.OAK_LEAVES, 4), "Abgelehntes Laub");
            feed(nest, Items.RAW_COPPER, 10);
            feed(nest, Items.IRON_ORE, 2);
            feed(nest, Items.DEEPSLATE_REDSTONE_ORE, 1);
        });
        // Der Bauch fasst 4000 mB, die ganze Menge braucht mehr.
        helper.runAfterDelay(150, () -> water(nest));
        helper.succeedWhen(() -> {
            equal(helper, 30, inChest(helper, Items.COPPER_INGOT), "Kupferbarren");
            equal(helper, 9, inChest(helper, Items.IRON_INGOT), "Eisenbarren");
            equal(helper, 9, inChest(helper, Items.REDSTONE), "Redstone");
            helper.assertTrue(nest.metabolism.juices.keySet().stream().noneMatch(j -> j.contains(":")), "Rest von Erzbrei: " + nest.metabolism.juices);
        });
    }

    @GameTest(template = "empty")
    public static void oreNeverGivesBackMoreThanEight(GameTestHelper helper) {
        // Acht Staub werden in manchen Maschinen wieder zu einem Erzblock. Darüber gäbe es unendlich viel.
        for (Ways.Program program : Ways.of(helper.getLevel()).programs(Organ.STOMACH)) {
            for (Way way : program.ways) {
                if (way.id().endsWith("ore/alone") || way.id().endsWith("ore/washed") || way.id().endsWith("ore/pulp")) {
                    int made = way.makes().isEmpty() ? way.juices().values().iterator().next() / 100 : way.makes().getFirst().getCount();
                    boolean rich = way.id().contains("/redstone/") || way.id().contains("/lapis/");
                    helper.assertTrue(made < (rich ? 16 : 8), way.id() + " gibt " + made);
                }
            }
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- Mischen

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void liverOnlyMixesWhatIsSwitchedOn(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 1, 0, Organ.HEART, 1);
        put(nest, 0, 0, Organ.LIVER, 1);
        put(nest, 0, 1, Organ.EMBER, 1);
        nest.metabolism.pour("bile", 4000, false);
        helper.runAfterDelay(2, () -> {
            equal(helper, 4, feed(nest, Items.IRON_INGOT, 4), "Eisen darf noch nicht hinein");
            toggle(nest, 0, 0, "lebendeswerk:liver/living_iron");
            toggle(nest, 0, 0, "lebendeswerk:liver/living_steel");
        });
        helper.runAfterDelay(5, () -> {
            equal(helper, 0, feed(nest, Items.IRON_INGOT, 4), "Eisen abgelehnt");
            equal(helper, 0, feed(nest, Items.COAL, 8), "Kohle abgelehnt");
            equal(helper, 0, feed(nest, Items.REDSTONE, 8), "Redstone abgelehnt");
        });
        helper.succeedWhen(() -> {
            equal(helper, 4, inChest(helper, Content.LIVING.get(1).get()), "Lebender Stahl");
            equal(helper, 0, nest.metabolism.stock.entries.size(), "Rest im Vorrat");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void livingDiamondNeedsPureGoldPulp(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 1, 0, Organ.HEART, 1);
        put(nest, 0, 0, Organ.LIVER, 1);
        put(nest, 0, 1, Organ.KIDNEY, 1);
        put(nest, 1, 1, Organ.MARROW, 4);
        toggle(nest, 0, 0, "lebendeswerk:liver/living_diamond");
        nest.metabolism.pour("essence:gold", 1200, false);
        helper.runAfterDelay(3, () -> {
            feed(nest, Items.DIAMOND, 2);
            feed(nest, Content.LIVING.get(1).get(), 2);
        });
        helper.succeedWhen(() -> {
            equal(helper, 2, inChest(helper, Content.LIVING.get(2).get()), "Lebender Diamant");
            // Das Knochenmark darf der Leber den Brei nicht wegtrinken: Von 1200 waren nur 200 frei.
            equal(helper, 400, nest.metabolism.juice("essence:gold"), "Reiner Goldbrei");
            equal(helper, 2, inChest(helper, dust(helper, "gold")), "Goldstaub");
        });
    }

    // ---------------------------------------------------------------- Körperfunktionen

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void eatsFromChestAndFloorAndDrinks(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 1, 0, Organ.HEART, 1);
        put(nest, 0, 0, Organ.STOMACH, 1);
        BlockPos front = NEST.south(4).above(2);
        helper.setBlock(front, Blocks.CHEST);
        ((ChestBlockEntity) helper.getBlockEntity(front)).setItem(5, new ItemStack(Items.RAW_IRON, 6));
        ((ChestBlockEntity) helper.getBlockEntity(front)).setItem(6, new ItemStack(Items.DIRT, 6));
        helper.setBlock(front.below(), Blocks.WATER);
        helper.runAfterDelay(4, () -> helper.spawnItem(Items.RAW_COPPER, Vec3.atCenterOf(front.above()).add(0, 0, 0)).getItem().setCount(2));
        Item iron = dust(helper, "iron");
        Item copper = dust(helper, "copper");
        helper.succeedWhen(() -> {
            equal(helper, 9, inChest(helper, iron), "Eisenstaub");
            equal(helper, 3, inChest(helper, copper), "Kupferstaub");
            equal(helper, 6, ((ChestBlockEntity) helper.getBlockEntity(front)).countItem(Items.DIRT), "Erde bleibt liegen");
            helper.assertTrue(nest.metabolism.juice("water") > 0, "Kein Wasser getrunken");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void reportsWhatIsWrong(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 0, 0, Organ.STOMACH, 1);
        put(nest, 0, 1, Organ.KIDNEY, 1);
        helper.runAfterDelay(3, () -> {
            equal(helper, Status.BLOODLESS.ordinal(), nest.metabolism.cell(at(0, 0)).status.ordinal(), "Ohne Herz");
            put(nest, 1, 0, Organ.HEART, 1);
        });
        helper.runAfterDelay(6, () -> feed(nest, Items.RAW_IRON, 1));
        helper.runAfterDelay(20, () -> {
            equal(helper, Status.MISSING.ordinal(), nest.metabolism.cell(at(0, 0)).status.ordinal(), "Ohne Wasser");
            nest.metabolism.energy = 0;
            water(nest);
        });
        helper.runAfterDelay(40, () -> {
            equal(helper, Status.ENERGY.ordinal(), nest.metabolism.cell(at(0, 0)).status.ordinal(), "Ohne Strom");
            helper.assertTrue(helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, nest.body().at(1, 2, 0), Direction.UP).receiveEnergy(5000, false) == 5000, "Der Körper nimmt keinen Strom");
        });
        helper.runAfterDelay(70, () -> {
            equal(helper, 2, inChest(helper, dust(helper, "iron")), "Eisenstaub");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void highLevelsAndNeighboursAreFast(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        nest.cheat(2, false, 0);
        put(nest, 1, 1, Organ.HEART, 1);
        put(nest, 0, 1, Organ.STOMACH, 4);
        put(nest, 0, 2, Organ.NERVE, 1);
        put(nest, 0, 0, Organ.EMBER, 1);
        put(nest, 3, 2, Organ.FAT, 3);
        helper.runAfterDelay(2, () -> {
            nest.metabolism.energy = nest.metabolism.energyCap();
            // 64 pro Sekunde, 50 % vom Nerv, 30 % von der Wärme
            helper.assertTrue(Math.abs(nest.metabolism.cell(at(0, 1)).speed - 115.2) < 0.01, "Tempo: " + nest.metabolism.cell(at(0, 1)).speed);
            toggle(nest, 0, 0, Ways.INGOTS);
            equal(helper, 0, feed(nest, Items.RAW_IRON, 2304), "Abgelehnt");
        });
        helper.runAfterDelay(2 + 220, () -> {
            // Zehn Sekunden Arbeit sind geschafft, die 20. noch nicht.
            int left = nest.metabolism.stock.count(Items.RAW_IRON);
            helper.assertTrue(left < 1300 && left > 900, "Nach elf Sekunden übrig: " + left);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void pipesOnlyTakeWhatIsFinished(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        helper.setBlock(CHEST, Blocks.STONE);
        put(nest, 1, 0, Organ.HEART, 1);
        put(nest, 0, 0, Organ.STOMACH, 1);
        nest.metabolism.energy = 0;
        helper.runAfterDelay(2, () -> {
            feed(nest, Items.RAW_IRON, 10);
            nest.metabolism.stock.add(new ItemStack(Items.GOLD_INGOT), 200, true);
            var pipe = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, nest.body().at(0, 1, 0), Direction.UP);
            int gold = 0;
            for (int round = 0; round < 10; round++) {
                for (int i = 0; i < pipe.getSlots(); i++) {
                    ItemStack out = pipe.extractItem(i, 64, false);
                    helper.assertTrue(out.isEmpty() || out.is(Items.GOLD_INGOT), "Das darf nicht heraus: " + out);
                    gold += out.getCount();
                }
            }
            equal(helper, 200, gold, "Gold");
            equal(helper, 10, nest.metabolism.stock.count(Items.RAW_IRON), "Roheisen");
            equal(helper, 5, feed(nest, Items.DIRT, 5), "Erde wird abgelehnt");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void upgradesCostLivingMetal(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 0, 0, Organ.HEART, 1);
        FakePlayer player = player(helper);
        WorkMenu menu = new WorkMenu(1, player.getInventory(), nest, -1);
        WorkAction better = new WorkAction(1, Op.UPGRADE, at(0, 0), "", ItemStack.EMPTY);
        nest.act(player, menu, better);
        equal(helper, 1, OrganItem.level(nest.organs.getStackInSlot(at(0, 0))), "Ohne Material");
        for (int level = 1; level < WorkMath.MAX_LEVEL; level++) {
            player.getInventory().add(NestBlockEntity.upgradePrice(level));
            nest.act(player, menu, better);
            equal(helper, level + 1, OrganItem.level(nest.organs.getStackInSlot(at(0, 0))), "Stufe");
        }
        helper.assertTrue(player.getInventory().isEmpty(), "Es wurde zu wenig bezahlt");
        nest.act(player, menu, better);
        equal(helper, WorkMath.MAX_LEVEL, OrganItem.level(nest.organs.getStackInSlot(at(0, 0))), "Höchste Stufe");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void survivesSavingAndLoading(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 0, 0, Organ.LIVER, 2);
        toggle(nest, 0, 0, "lebendeswerk:liver/obsidian");
        nest.metabolism.stock.add(new ItemStack(Items.RAW_IRON), 70_000, false);
        nest.metabolism.stock.add(new ItemStack(Items.IRON_INGOT), 300, true);
        nest.metabolism.pour("pulp:iron", 777, false);
        var registries = helper.getLevel().registryAccess();
        var tag = nest.saveWithFullMetadata(registries);
        NestBlockEntity copy = new NestBlockEntity(nest.getBlockPos(), nest.getBlockState());
        copy.loadWithComponents(tag, registries);
        equal(helper, 70_000, copy.metabolism.stock.count(Items.RAW_IRON), "Roheisen");
        equal(helper, 300, copy.metabolism.stock.find(new ItemStack(Items.IRON_INGOT)).made, "Fertige Barren");
        equal(helper, 777, copy.metabolism.juice("pulp:iron"), "Erzbrei");
        helper.assertTrue(ItemStack.matches(nest.organs.getStackInSlot(at(0, 0)), copy.organs.getStackInSlot(at(0, 0))), "Organ mit Schalter");
        helper.succeed();
    }
}
