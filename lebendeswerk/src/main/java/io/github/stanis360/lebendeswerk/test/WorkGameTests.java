package io.github.stanis360.lebendeswerk.test;

import io.github.stanis360.lebendeswerk.Content;
import io.github.stanis360.lebendeswerk.Lebendeswerk;
import io.github.stanis360.lebendeswerk.block.Furniture;
import io.github.stanis360.lebendeswerk.block.HousePart;
import io.github.stanis360.lebendeswerk.block.NestBlock;
import io.github.stanis360.lebendeswerk.block.NestBlockEntity;
import io.github.stanis360.lebendeswerk.block.Seat;
import io.github.stanis360.lebendeswerk.item.Living;
import io.github.stanis360.lebendeswerk.item.OrganItem;
import io.github.stanis360.lebendeswerk.logic.Body;
import io.github.stanis360.lebendeswerk.logic.Graft;
import io.github.stanis360.lebendeswerk.logic.Growth;
import io.github.stanis360.lebendeswerk.logic.Organ;
import io.github.stanis360.lebendeswerk.logic.Plan;
import io.github.stanis360.lebendeswerk.logic.RoomKind;
import io.github.stanis360.lebendeswerk.logic.Style;
import io.github.stanis360.lebendeswerk.logic.WorkMath;
import io.github.stanis360.lebendeswerk.menu.WorkMenu;
import io.github.stanis360.lebendeswerk.net.GraftAction;
import io.github.stanis360.lebendeswerk.net.WorkAction.Op;
import io.github.stanis360.lebendeswerk.net.WorkAction;
import io.github.stanis360.lebendeswerk.work.Guide;
import io.github.stanis360.lebendeswerk.work.Juices;
import io.github.stanis360.lebendeswerk.work.Metabolism;
import io.github.stanis360.lebendeswerk.work.Metabolism.Status;
import io.github.stanis360.lebendeswerk.work.Recipe;
import io.github.stanis360.lebendeswerk.work.Shopping;
import io.github.stanis360.lebendeswerk.work.Way;
import io.github.stanis360.lebendeswerk.work.Ways;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Lebendeswerk.ID)
@PrefixGameTestTemplate(false)
public final class WorkGameTests {
    /** Der Grundstein, das Haus wächst nach Süden. Rechts vor der Tür ist dann Westen. */
    private static final BlockPos NEST = new BlockPos(50, 2, 4);

    private WorkGameTests() {}

    private static NestBlockEntity nest(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(1, 1, 1, 63, 1, 30)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        helper.setBlock(NEST, Content.NEST.get().defaultBlockState().setValue(NestBlock.FACING, Direction.SOUTH));
        NestBlockEntity nest = helper.getBlockEntity(NEST);
        nest.cheat(1, 200_000);
        helper.getLevel().setBlockAndUpdate(chest(nest), Blocks.CHEST.defaultBlockState());
        return nest;
    }

    /** Die Kiste hinten neben der Hintertür. */
    private static BlockPos chest(NestBlockEntity nest) {
        return nest.body().at(5, 0, nest.body().plan().back + 1);
    }

    private static BlockState state(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getBlockState(pos);
    }

    private static int at(int column, int row) {
        return WorkMath.chamber(0, row, column);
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
        NestBlockEntity nest = helper.getBlockEntity(NEST);
        return ((ChestBlockEntity) helper.getLevel().getBlockEntity(chest(nest))).countItem(item);
    }

    private static void equal(GameTestHelper helper, int wanted, int got, String what) {
        helper.assertTrue(wanted == got, what + ": erwartet " + wanted + ", ist " + got);
    }

    private static FakePlayer player(GameTestHelper helper) {
        FakePlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.getInventory().clearContent();
        player.setGameMode(GameType.SURVIVAL);
        player.setShiftKeyDown(false);
        Vec3 at = helper.absoluteVec(new Vec3(40.5, 2, 1.5));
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

    @GameTest(template = "lot")
    public static void everySizeStandsAndLeavesNothingBehind(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        helper.getLevel().removeBlock(chest(nest), false);
        for (int step = 1; step < 2 * WorkMath.MAX_STAGE; step++) {
            // Erst das Haus allein, dann noch einmal von klein an mit dem AE2-Raum
            int stage = step <= WorkMath.MAX_STAGE ? step : step - WorkMath.MAX_STAGE;
            nest.cheat(stage, 0, step > WorkMath.MAX_STAGE);
            Body body = nest.body();
            body.plan().pieces.keySet().forEach(spot -> helper.assertTrue(HousePart.is(state(helper, body.at(spot))), "Hier fehlt Wand: " + spot));
            body.plan().hollow.forEach(spot -> helper.assertTrue(state(helper, body.at(spot)).isAir(), "Hier ist nicht frei: " + spot));
            int house = 0;
            for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 64, 40, 31)) {
                house += HousePart.is(helper.getBlockState(pos)) ? 1 : 0;
            }
            equal(helper, body.plan().pieces.size(), house, "Blöcke des Hauses, Größe " + stage);
        }
        helper.setBlock(NEST, Blocks.AIR);
        for (BlockPos pos : BlockPos.betweenClosed(0, 2, 0, 64, 40, 31)) {
            helper.assertBlockPresent(Blocks.AIR, pos);
        }
        helper.succeed();
    }

    @GameTest(template = "lot")
    public static void theCornerstonePacksEverything(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 0, 0, Organ.HEART, 3);
        nest.metabolism.stock.add(new ItemStack(Items.DIAMOND), 5000, true);
        helper.getLevel().removeBlock(chest(nest), false);
        nest.cheat(2, 1234);
        helper.runAfterDelay(3, () -> {
            FakePlayer player = player(helper);
            BlockPos wall = nest.body().at(0, 1, 0);
            equal(helper, 0, (int) (1000 * state(helper, wall).getDestroyProgress(player, helper.getLevel(), wall)), "Abbau einer Wand");
            helper.getLevel().destroyBlock(nest.getBlockPos(), true);
            helper.assertTrue(state(helper, wall).isAir(), "Die Wand steht noch");
            List<ItemEntity> drops = helper.getEntities(net.minecraft.world.entity.EntityType.ITEM, NEST, 3);
            equal(helper, 1, drops.size(), "Gegenstände am Boden");
            ItemStack packed = drops.getFirst().getItem().copy();
            drops.getFirst().discard();
            player.setYRot(0);
            player.setItemInHand(InteractionHand.MAIN_HAND, packed);
            BlockPos floor = helper.absolutePos(NEST.below().south());
            BlockHitResult hit = new BlockHitResult(floor.getCenter().add(0, 0.5, 0), Direction.UP, floor, false);
            // Was im Weg steht, verhindert das Aufstellen. Gras verschwindet.
            helper.setBlock(NEST.south(5).above(2), Blocks.STONE);
            player.gameMode.useItemOn(player, helper.getLevel(), packed, InteractionHand.MAIN_HAND, hit);
            helper.assertBlockPresent(Blocks.AIR, NEST.south());
            helper.setBlock(NEST.south(5).above(2), Blocks.AIR);
            helper.setBlock(NEST.south(4).above(0), Blocks.SHORT_GRASS);
            player.gameMode.useItemOn(player, helper.getLevel(), packed, InteractionHand.MAIN_HAND, hit);
            NestBlockEntity again = helper.getBlockEntity(NEST.south());
            equal(helper, 2, again.stage(), "Größe");
            equal(helper, 3, OrganItem.level(again.organs.getStackInSlot(at(0, 0))), "Stufe des Herzens");
            equal(helper, 5000, again.metabolism.stock.count(Items.DIAMOND), "Diamanten");
            equal(helper, 1234, (int) again.metabolism.energy, "Strom");
            helper.runAfterDelay(3, () -> {
                helper.assertTrue(HousePart.is(state(helper, again.body().at(0, 1, 0))), "Das Haus steht nicht");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "lot")
    public static void growsOnlyWithRoomAndPayment(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        FakePlayer player = player(helper);
        WorkMenu menu = new WorkMenu(1, player.getInventory(), nest, -1);
        WorkAction grow = new WorkAction(1, Op.GROW, 0, "", ItemStack.EMPTY);
        // Möbel in einem Raum, den es schon gibt
        BlockPos table = nest.body().at(1, 1, 1);
        helper.getLevel().setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        nest.act(player, menu, grow);
        equal(helper, 1, nest.stage(), "Ohne Material");
        player.getInventory().add(new ItemStack(Content.LIVING.get(0).get(), 20));
        nest.metabolism.stock.add(new ItemStack(Content.LIVING.get(0).get()), 20, true);
        BlockPos stone = new Body(nest.getBlockPos(), Direction.SOUTH, 2).at(2, 8, 3);
        helper.getLevel().setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        nest.act(player, menu, grow);
        equal(helper, 1, nest.stage(), "Mit Stein im neuen Raum");
        helper.assertTrue(state(helper, stone).is(Blocks.STONE), "Der Stein bleibt stehen");
        helper.getLevel().removeBlock(stone, false);
        nest.act(player, menu, grow);
        equal(helper, 2, nest.stage(), "Mit Platz und Material");
        equal(helper, 8, player.getInventory().countItem(Content.LIVING.get(0).get()) + nest.metabolism.stock.count(Content.LIVING.get(0).get()), "Rest");
        helper.assertTrue(state(helper, table).is(Blocks.CRAFTING_TABLE), "Die Werkbank ist weg");
        helper.succeed();
    }

    @GameTest(template = "lot")
    public static void clickingAPlinthInsertsTheOrgan(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        helper.runAfterDelay(3, () -> {
            FakePlayer player = player(helper);
            ItemStack held = Content.ORGANS.get(Organ.STOMACH).toStack(3);
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
            BlockPos pos = nest.body().at(12, 1, 8);
            player.gameMode.useItemOn(player, helper.getLevel(), held, InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
            helper.assertTrue(OrganItem.organ(nest.organs.getStackInSlot(at(2, 1))) == Organ.STOMACH, "Das Organ sitzt nicht im angeklickten Raum");
            equal(helper, 2, held.getCount(), "Übrige Organe");
            equal(helper, Body.FACE, nest.body().chamberAt(nest.body().at(3, 3, 0)), "Auge");
            equal(helper, Body.NONE, nest.body().chamberAt(nest.body().at(0, 2, 5)), "Seitenwand");
        });
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(state(helper, nest.body().at(12, 2, 8)).getValue(HousePart.Room.FILLED), "Das Organ hat keinen Körper");
            helper.succeed();
        });
    }

    /** Läuft Wege durch das Haus ab, wie ein Spieler sie geht: zwei hoch, eine Stufe hinauf ist erlaubt. */
    @GameTest(template = "lot")
    public static void everyRoomCanBeReachedOnFoot(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        helper.getLevel().removeBlock(chest(nest), false);
        for (int step = 1; step < 2 * WorkMath.MAX_STAGE; step++) {
            int stage = step <= WorkMath.MAX_STAGE ? step : step - WorkMath.MAX_STAGE;
            nest.cheat(stage, 0, step > WorkMath.MAX_STAGE);
            Body body = nest.body();
            Set<BlockPos> seen = new HashSet<>();
            Deque<BlockPos> open = new ArrayDeque<>(List.of(body.at(8, 0, -2)));
            while (!open.isEmpty()) {
                BlockPos pos = open.poll();
                if (!seen.add(pos)) {
                    continue;
                }
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    for (int up = -1; up <= 1; up++) {
                        BlockPos next = pos.relative(side).above(up);
                        BlockPos headroom = up > 0 ? pos.above(2) : next.above(2);
                        if (body.bounds().inflate(1).contains(next.getCenter()) && passable(helper, next) && passable(helper, next.above()) && (up == 0 || passable(helper, headroom))
                                && !passable(helper, next.below()) && (up <= 0 || state(helper, next.below()).is(Content.STEP))) {
                            open.add(next);
                        }
                    }
                }
            }
            for (int c = 0; c < WorkMath.CHAMBERS; c++) {
                if (WorkMath.open(stage, c)) {
                    BlockPos corner = body.at(WorkMath.column(c) * 5 + 1, WorkMath.floor(c) * 5 + 1, WorkMath.row(c) * 5 + 1);
                    helper.assertTrue(seen.contains(corner), "Größe " + stage + ": Raum " + c + " ist nicht erreichbar");
                }
            }
            if (body.plan().wing) {
                for (int x = 23; x < body.plan().wingRight; x += 6) {
                    helper.assertTrue(seen.contains(body.at(x, 1, 13)), "Gang bei " + x + ", Größe " + stage);
                }
                for (List<Plan.Spot> bay : body.plan().bays) {
                    if (bay.size() > Plan.NICHE * Plan.NICHE) {
                        helper.assertTrue(seen.contains(body.at(bay.get(bay.size() / 2).x(), 1, bay.get(bay.size() / 2).d())), "Nische " + bay.getFirst() + ", Größe " + stage);
                    }
                }
            }
            if (stage >= Plan.WING) {
                helper.assertTrue(seen.contains(body.at(32, 1, 0)) && seen.contains(body.at(42, 11, 22)), "Eingang vorn oder Dachgarten");
            }
            helper.assertTrue(seen.contains(body.at(8, 1, body.plan().back)), "Hintertür, Größe " + stage);
            helper.assertTrue(stage < 3 || seen.contains(body.at(18, stage >= 5 ? 11 : 6, 8)), "Terrasse, Größe " + stage);
        }
        helper.succeed();
    }

    /** Der AE2-Raum fängt klein an. Was in einem Fach steht, bleibt beim Wachsen an seinem Platz und in einem Fach. */
    @GameTest(template = "lot")
    public static void theMachineRoomGrowsAroundTheMachines(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        helper.getLevel().removeBlock(chest(nest), false);
        FakePlayer player = player(helper);
        WorkMenu menu = new WorkMenu(1, player.getInventory(), nest, -1);
        WorkAction add = new WorkAction(1, Op.WING, 0, "", ItemStack.EMPTY);
        ItemStack price = NestBlockEntity.wingPrice();
        player.getInventory().add(price.copy());
        nest.act(player, menu, add);
        helper.assertTrue(!nest.body().plan().wing && player.getInventory().countItem(price.getItem()) == price.getCount(), "Die Hütte hat keinen AE2-Raum");
        nest.cheat(2, 0);
        BlockPos stone = new Body(nest.getBlockPos(), Direction.SOUTH, Plan.of(2, Style.MODERN, java.util.Map.of(), true, true)).at(24, 3, 7);
        helper.getLevel().setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        nest.act(player, menu, add);
        helper.assertTrue(!nest.body().plan().wing, "Der Stein steht im Weg");
        helper.getLevel().removeBlock(stone, false);
        nest.act(player, menu, add);
        helper.assertTrue(nest.body().plan().wing, "Der AE2-Raum fehlt");
        equal(helper, 0, player.getInventory().countItem(price.getItem()), "bezahlt");
        Set<BlockPos> used = new HashSet<>();
        for (int stage = 2; stage <= WorkMath.MAX_STAGE; stage++) {
            Body body = nest.body();
            for (List<Plan.Spot> bay : body.plan().bays) {
                for (Plan.Spot spot : List.of(bay.getFirst(), bay.getLast())) {
                    if (used.add(body.at(spot))) {
                        helper.getLevel().setBlock(body.at(spot), Blocks.BARREL.defaultBlockState(), 2);
                    }
                }
            }
            if (stage < WorkMath.MAX_STAGE) {
                Body next = new Body(nest.getBlockPos(), body.facing(), Plan.of(stage + 1, Style.MODERN, java.util.Map.of(), true, true));
                helper.assertTrue(NestBlockEntity.blocked(helper.getLevel(), next, nest) == null, "Maschinen stehen im Weg, Größe " + stage);
                nest.cheat(stage + 1, 0);
            }
            Set<BlockPos> slots = new HashSet<>();
            nest.body().plan().bays.forEach(bay -> bay.forEach(spot -> slots.add(nest.body().at(spot))));
            for (BlockPos pos : used) {
                helper.assertTrue(state(helper, pos).is(Blocks.BARREL) && slots.contains(pos), "Die Maschine ist weg, Größe " + stage + ": " + nest.body().spot(pos));
            }
        }
        used.forEach(pos -> helper.getLevel().removeBlock(pos, false));
        helper.succeed();
    }

    /** Ein AE2-Raum aus 0.8 ändert sich nicht von selbst. Die neuen Nischen gibt es kostenlos auf Knopfdruck, und auch dabei bleibt alles stehen. */
    @GameTest(template = "lot")
    public static void anOlderMachineRoomGetsItsNichesOnRequest(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        helper.getLevel().removeBlock(chest(nest), false);
        FakePlayer player = player(helper);
        WorkMenu menu = new WorkMenu(1, player.getInventory(), nest, -1);
        WorkAction add = new WorkAction(1, Op.WING, 0, "", ItemStack.EMPTY);
        int[] before = {0, 0, 0, 0, 1, 1, 2};
        int[] after = {0, 0, 0, 0, 2, 2, 3};
        for (int stage = Plan.NICHE_STAGE; stage <= WorkMath.MAX_STAGE; stage++) {
            nest.cheat(stage, 0, true);
            var tag = nest.saveWithoutMetadata(helper.getLevel().registryAccess());
            tag.remove("hall");
            tag.remove("built_hall");
            // So stand das Haus unter 0.8 in der Welt.
            nest.loadWithComponents(tag, helper.getLevel().registryAccess());
            helper.assertTrue(nest.lacksNiches(), "Der Raum hat sich von selbst geändert, Größe " + stage);
            equal(helper, before[stage], niches(nest), "Nischen vorher, Größe " + stage);
            Set<BlockPos> used = new HashSet<>();
            nest.body().plan().bays.forEach(bay -> used.add(nest.body().at(bay.getLast())));
            used.forEach(pos -> helper.getLevel().setBlock(pos, Blocks.BARREL.defaultBlockState(), 2));
            nest.act(player, menu, add);
            helper.assertTrue(!nest.lacksNiches(), "Der Knopf tut nichts, Größe " + stage);
            equal(helper, after[stage], niches(nest), "Nischen nachher, Größe " + stage);
            Set<BlockPos> slots = new HashSet<>();
            nest.body().plan().bays.forEach(bay -> bay.forEach(spot -> slots.add(nest.body().at(spot))));
            used.forEach(pos -> helper.assertTrue(state(helper, pos).is(Blocks.BARREL) && slots.contains(pos), "Die Maschine ist weg: " + nest.body().spot(pos)));
            used.forEach(pos -> helper.getLevel().removeBlock(pos, false));
        }
        helper.succeed();
    }

    private static int niches(NestBlockEntity nest) {
        return (int) nest.body().plan().bays.stream().filter(bay -> bay.size() > Plan.NICHE * Plan.NICHE).count();
    }

    /** Das Menü kennt zu einem Ding alle Schritte und weiß, was davon noch fehlt. */
    @GameTest(template = "lot")
    public static void theGuideKnowsTheWay(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        Ways ways = Ways.of(helper.getLevel());
        Guide guide = new Guide(ways);
        Guide.Goal diamond = Guide.Goal.of(Content.LIVING.get(2).toStack());
        helper.assertTrue(guide.goals.contains(diamond) && diamond.equals(Guide.Goal.parse(diamond.key())), "Lebender Diamant fehlt in der Liste");
        java.util.function.Supplier<Guide.Plan> plan = () -> guide.plan(diamond, nest.organs::getStackInSlot, nest.stage());
        helper.assertTrue(plan.get().worst() == Guide.State.NO_ORGAN, "Ohne Organe fehlt alles");
        put(nest, 0, 0, Organ.STOMACH, 1);
        put(nest, 1, 0, Organ.GALL, 1);
        put(nest, 0, 1, Organ.KIDNEY, 1);
        put(nest, 1, 1, Organ.LIVER, 1);
        Guide.Plan now = plan.get();
        helper.assertTrue(now.worst().compareTo(Guide.State.OFF) <= 0, "Alle Räume sind da: " + now);
        equal(helper, 1, (int) now.steps().stream().filter(s -> s.way().organ() == Organ.LIVER && s.way().makes().stream().anyMatch(m -> m.is(diamond.item()))).count(), "Schritte der Leber für den Diamanten");
        for (Guide.Step step : now.steps()) {
            if (step.state() == Guide.State.OFF) {
                nest.act(player(helper), new WorkMenu(1, player(helper).getInventory(), nest, -1), new WorkAction(1, Op.TOGGLE, step.chamber(), step.way().program(), ItemStack.EMPTY));
            }
        }
        helper.assertTrue(plan.get().worst() == Guide.State.ON, "Nach dem Einschalten: " + plan.get());
        helper.succeed();
    }

    /** Der Fall, an dem man früher hängen blieb: alle Schalter aus, nur normale Zutaten, lebendes Netherit für den Ausbau. */
    @GameTest(template = "lot", timeoutTicks = 3000)
    public static void theShoppingListMakesLivingNetherite(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        nest.cheat(4, 200_000);
        ServerPlayer player = player(helper);
        WorkMenu menu = new WorkMenu(1, player.getInventory(), nest, -1);
        Guide guide = Ways.of(helper.getLevel()).guide();
        Guide.Goal netherite = Guide.Goal.of(Content.LIVING.get(3).toStack());
        java.util.function.Supplier<Shopping> list = () -> guide.shop(netherite, 2, nest.metabolism.stock::count, nest.metabolism::juice, nest.organs::getStackInSlot, nest.stage());
        // Ein Klick nach dem anderen setzt jedes fehlende Organ an den richtigen Platz.
        int clicks = 0;
        for (List<Shopping.Fix> fixes = list.get().fixes(nest.organs::getStackInSlot, nest.stage()); !fixes.isEmpty(); fixes = list.get().fixes(nest.organs::getStackInSlot, nest.stage())) {
            Shopping.Fix fix = fixes.getFirst();
            helper.assertTrue(clicks++ < 14, "Es fehlt immer noch: " + fix);
            boolean here = false;
            for (int c = 0; c < WorkMath.CHAMBERS; c++) {
                here |= OrganItem.organ(nest.organs.getStackInSlot(c)) == fix.organ();
            }
            if (!here) {
                player.getInventory().add(Content.ORGANS.get(fix.organ()).toStack());
            }
            nest.act(player, menu, new WorkAction(1, Op.SEAT, 0, fix.organ().id() + (fix.beside() == null ? "" : "/" + fix.beside().id()), ItemStack.EMPTY));
        }
        for (Item organ : Content.ORGANS.values().stream().map(o -> (Item) o.get()).toList()) {
            equal(helper, 0, player.getInventory().countItem(organ), "Übrige Organe");
        }
        nest.metabolism.energy = nest.metabolism.energyCap();
        for (Shopping.Line line : list.get().lines) {
            player.getInventory().add(line.picture(stack -> false).copyWithCount(line.need));
        }
        player.getInventory().add(new ItemStack(Items.DIRT, 5));
        nest.act(player, menu, new WorkAction(1, Op.WISH, 2, netherite.key(), ItemStack.EMPTY));
        equal(helper, 5, player.getInventory().countItem(Items.DIRT), "Was nicht auf dem Zettel steht, bleibt beim Spieler");
        equal(helper, 0, player.getInventory().countItem(Items.NETHERITE_INGOT), "Netherit ist im Haus");
        helper.onEachTick(() -> {
            nest.metabolism.energy = nest.metabolism.energyCap();
            nest.metabolism.pour(Juices.WATER, 1000, false);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(nest.metabolism.stock.count(Content.LIVING.get(3).get()) == 2, "Lebendes Netherit: " + nest.metabolism.stock.count(Content.LIVING.get(3).get()) + ", " + list.get().times + " " + nest.report(1).reports());
            helper.assertTrue(nest.report(1).wish().done(), "Der Zettel ist abgehakt");
            for (int c = 0; c < WorkMath.CHAMBERS; c++) {
                ItemStack organ = nest.organs.getStackInSlot(c);
                Organ self = OrganItem.organ(organ);
                if (self == Organ.LIVER) {
                    helper.assertTrue(Ways.of(helper.getLevel()).programs(self).stream().noneMatch(p -> OrganItem.enabled(organ, p)), "Die Schalter von Hand bleiben, wie sie waren");
                }
            }
        });
    }

    /** Ist jeder Raum besetzt, macht ein doppeltes Organ Platz und kommt zum Spieler zurück. */
    @GameTest(template = "lot")
    public static void aFullHouseSwapsASpareOrgan(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 0, 0, Organ.HEART, 1);
        put(nest, 1, 0, Organ.STOMACH, 1);
        put(nest, 2, 0, Organ.FAT, 1);
        put(nest, 0, 1, Organ.FAT, 1);
        put(nest, 1, 1, Organ.LIVER, 1);
        put(nest, 2, 1, Organ.GALL, 1);
        ServerPlayer player = player(helper);
        player.getInventory().add(Content.ORGANS.get(Organ.EMBER).toStack());
        nest.act(player, new WorkMenu(1, player.getInventory(), nest, -1), new WorkAction(1, Op.SEAT, 0, "ember/liver", ItemStack.EMPTY));
        equal(helper, 0, player.getInventory().countItem(Content.ORGANS.get(Organ.EMBER).get()), "Glutdrüse beim Spieler");
        equal(helper, 1, player.getInventory().countItem(Content.ORGANS.get(Organ.FAT).get()), "Fett beim Spieler");
        Map<Organ, Integer> inside = new HashMap<>();
        boolean beside = false;
        for (int c = 0; c < WorkMath.CHAMBERS; c++) {
            Organ organ = OrganItem.organ(nest.organs.getStackInSlot(c));
            if (organ != null) {
                inside.merge(organ, 1, Integer::sum);
                beside |= organ == Organ.LIVER && Metabolism.neighbours(nest.organs::getStackInSlot, nest.stage(), c).contains(Organ.EMBER);
            }
        }
        helper.assertTrue(beside && inside.size() == 6 && inside.values().stream().allMatch(n -> n == 1), "Im Haus: " + inside);
        // Ohne doppeltes Organ bleibt alles, wie es ist.
        player.getInventory().add(Content.ORGANS.get(Organ.KIDNEY).toStack());
        nest.act(player, new WorkMenu(1, player.getInventory(), nest, -1), new WorkAction(1, Op.SEAT, 0, "kidney/liver", ItemStack.EMPTY));
        equal(helper, 1, player.getInventory().countItem(Content.ORGANS.get(Organ.KIDNEY).get()), "Nieren beim Spieler");
        helper.succeed();
    }

    /** Rohr und Kiste holen nichts weg, was auf dem Zettel gebraucht wird, und das Haus vergisst ihn beim Laden nicht. */
    @GameTest(template = "lot")
    public static void theShoppingListKeepsWhatItNeeds(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        ServerPlayer player = player(helper);
        WorkMenu menu = new WorkMenu(1, player.getInventory(), nest, -1);
        nest.metabolism.stock.add(Content.LIVING.get(0).toStack(), 40, true);
        equal(helper, 40, nest.metabolism.spare(nest.metabolism.stock.find(Content.LIVING.get(0).toStack())), "Ohne Zettel darf alles hinaus");
        int cost = NestBlockEntity.growPrice(nest.stage()).getCount();
        nest.act(player, menu, new WorkAction(1, Op.WISH, 1, NestBlockEntity.GROW, ItemStack.EMPTY));
        equal(helper, Math.max(0, 40 - cost), nest.metabolism.spare(nest.metabolism.stock.find(Content.LIVING.get(0).toStack())), "Der Preis bleibt liegen");
        CompoundTag tag = nest.saveWithoutMetadata(helper.getLevel().registryAccess());
        NestBlockEntity copy = new NestBlockEntity(nest.getBlockPos(), nest.getBlockState());
        copy.loadWithComponents(tag, helper.getLevel().registryAccess());
        copy.setLevel(helper.getLevel());
        helper.assertTrue(copy.report(1).wish().id().equals(NestBlockEntity.GROW) && copy.report(1).wish().count() == cost, "Nach dem Laden: " + copy.report(1).wish());
        nest.act(player, menu, new WorkAction(1, Op.WISH, 0, "", ItemStack.EMPTY));
        equal(helper, 40, nest.metabolism.spare(nest.metabolism.stock.find(Content.LIVING.get(0).toStack())), "Angehalten");
        helper.succeed();
    }

    private static boolean passable(GameTestHelper helper, BlockPos pos) {
        return state(helper, pos).getCollisionShape(helper.getLevel(), pos).isEmpty();
    }

    @GameTest(template = "lot")
    public static void spotsMatchBlocksInAllDirections(GameTestHelper helper) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            Body body = new Body(helper.absolutePos(NEST), facing, 4);
            for (Plan.Spot spot : body.plan().pieces.keySet()) {
                helper.assertTrue(body.spot(body.at(spot)).equals(spot), facing + ": " + spot);
            }
            helper.assertTrue(body.at(Plan.STONE).equals(body.nest()), "Grundstein");
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- Erz

    @GameTest(template = "lot", timeoutTicks = 400)
    public static void stomachAloneMakesThreeFromTwo(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 1, 0, Organ.HEART, 1);
        put(nest, 0, 0, Organ.STOMACH, 1);
        put(nest, 1, 1, Organ.EMBER, 1);
        helper.runAfterDelay(2, () -> equal(helper, 0, feed(nest, Items.RAW_IRON, 10), "Abgelehnt"));
        helper.succeedWhen(() -> equal(helper, 15, inChest(helper, Items.IRON_INGOT), "Barren in der Kiste"));
    }

    @GameTest(template = "lot", timeoutTicks = 400)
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

    @GameTest(template = "lot", timeoutTicks = 900)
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

    @GameTest(template = "lot")
    public static void oreNeverGivesBackMoreThanEight(GameTestHelper helper) {
        // Acht Staub werden in manchen Maschinen wieder zu einem Erzblock. Darüber gäbe es unendlich viel.
        for (Ways.Program program : Ways.of(helper.getLevel()).programs(Organ.STOMACH)) {
            for (Way way : program.ways) {
                if (way.id().endsWith("ore/alone") || way.id().endsWith("ore/washed") || way.id().endsWith("ore/pulp") || way.id().endsWith("ore/acid")) {
                    // Mit Chlor gewaschen wird aus 100 Erzbrei ein Viertel mehr.
                    double made = way.makes().isEmpty() ? way.juices().values().iterator().next() / 100.0 * 1.25 : way.makes().getFirst().getCount();
                    boolean rich = way.id().contains("/redstone/") || way.id().contains("/lapis/");
                    helper.assertTrue(made < (rich ? 16 : 8), way.id() + " gibt " + made);
                }
            }
        }
        helper.succeed();
    }

    /** Säuredrüse am Magen, Lunge an den Nieren: fünf Staub je Roherz. */
    @GameTest(template = "lot", timeoutTicks = 900)
    public static void acidAndChlorineGiveFive(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        nest.cheat(3, 2_000_000);
        helper.getLevel().setBlockAndUpdate(chest(nest), Blocks.CHEST.defaultBlockState());
        put(nest, 1, 1, Organ.HEART, 4);
        put(nest, 0, 0, Organ.STOMACH, 2);
        put(nest, 1, 0, Organ.ACID, 2);
        put(nest, 2, 0, Organ.LUNG, 3);
        put(nest, 2, 1, Organ.KIDNEY, 3);
        put(nest, 2, 2, Organ.MARROW, 3);
        put(nest, 0, 1, Organ.FAT, 1);
        helper.runAfterDelay(2, () -> {
            water(nest);
            nest.metabolism.energy = 2_000_000;
            equal(helper, 0, feed(nest, Items.GUNPOWDER, 4), "Abgelehntes Schwarzpulver");
        });
        helper.onEachTick(() -> water(nest));
        // Erst wenn Säure und Chlor da sind, kommt das Erz.
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(nest.metabolism.juice("acid") >= 1000, "Zu wenig Säure: " + nest.metabolism.juices);
            helper.assertTrue(nest.metabolism.juice("chlorine") >= 1000, "Zu wenig Chlor: " + nest.metabolism.juices);
            water(nest);
            nest.metabolism.energy = 2_000_000;
            feed(nest, Items.RAW_COPPER, 12);
            feed(nest, Items.IRON_ORE, 2);
        });
        helper.succeedWhen(() -> {
            equal(helper, 60, inChest(helper, dust(helper, "copper")), "Kupferstaub");
            equal(helper, 15, inChest(helper, dust(helper, "iron")), "Eisenstaub");
        });
    }

    @GameTest(template = "lot", timeoutTicks = 300)
    public static void excessGasEscapes(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 1, 0, Organ.HEART, 1);
        put(nest, 0, 0, Organ.LUNG, 3);
        nest.metabolism.pour("hydrogen", 100_000, false);
        // Der volle Wasserstoff darf den Sauerstoff nicht aufhalten. Ist beides voll, ruht die Lunge.
        helper.onEachTick(() -> water(nest));
        helper.succeedWhen(() -> {
            equal(helper, 4000, nest.metabolism.juice("oxygen"), "Sauerstoff");
            equal(helper, 4000, nest.metabolism.juice("hydrogen"), "Wasserstoff");
            equal(helper, Status.FULL.ordinal(), nest.metabolism.cell(at(0, 0)).status.ordinal(), "Lunge ruht");
        });
    }

    @GameTest(template = "lot", timeoutTicks = 300)
    public static void copperRustsAndNetheriteLives(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 1, 0, Organ.HEART, 4);
        put(nest, 0, 0, Organ.LUNG, 3);
        put(nest, 2, 0, Organ.LIVER, 3);
        put(nest, 2, 1, Organ.ACID, 1);
        put(nest, 1, 1, Organ.MARROW, 3);
        toggle(nest, 0, 0, Ways.OXIDIZE);
        toggle(nest, 2, 0, "lebendeswerk:liver/living_netherite");
        toggle(nest, 1, 1, "lebendeswerk:marrow/chitin");
        for (String juice : new String[] {"oxygen", "hydrogen", "bile", "acid"}) {
            nest.metabolism.pour(juice, 4000, false);
        }
        helper.runAfterDelay(3, () -> {
            equal(helper, 0, feed(nest, Items.COPPER_BLOCK, 5) + feed(nest, Items.EXPOSED_CUT_COPPER_STAIRS, 3) + feed(nest, Items.BONE_MEAL, 4), "Abgelehnt");
            equal(helper, 0, feed(nest, Content.LIVING.get(2).get(), 2) + feed(nest, Items.NETHERITE_INGOT, 2), "Abgelehnt für lebenden Netherit");
        });
        helper.succeedWhen(() -> {
            equal(helper, 5, inChest(helper, Items.OXIDIZED_COPPER), "Oxidierte Blöcke");
            equal(helper, 3, inChest(helper, Items.OXIDIZED_CUT_COPPER_STAIRS), "Oxidierte Treppen");
            equal(helper, 2, inChest(helper, Content.LIVING.get(3).get()), "Lebender Netherit");
        });
    }

    // ---------------------------------------------------------------- Anzug

    @GameTest(template = "lot", timeoutTicks = 300)
    public static void armsBuildOnePieceAndStop(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 1, 0, Organ.HEART, 4);
        put(nest, 0, 0, Organ.ARMS, 3);
        toggle(nest, 0, 0, "lebendeswerk:arms/living_boots");
        toggle(nest, 0, 0, "lebendeswerk:arms/graft_jump");
        helper.runAfterDelay(3, () -> {
            equal(helper, 0, feed(nest, Content.LIVING.get(3).get(), 5) + feed(nest, Content.LIVING.get(2).get(), 20) + feed(nest, Content.CHITIN.get(), 60) + feed(nest, Items.SLIME_BALL, 40)
                    + feed(nest, Content.LIVING.get(1).get(), 10), "Abgelehnt");
        });
        helper.runAfterDelay(150, () -> {
            equal(helper, 1, inChest(helper, Content.SUIT.get(ArmorItem.Type.BOOTS).get()), "Stiefel");
            equal(helper, 1, inChest(helper, Content.GRAFT_ITEMS.get(Graft.JUMP).get()), "Module");
            equal(helper, Status.OFF.ordinal(), nest.metabolism.cell(at(0, 0)).status.ordinal(), "Arme ruhen");
            helper.succeed();
        });
    }

    private static ItemStack suit(FakePlayer player, ArmorItem.Type type, int energy, Graft... grafts) {
        ItemStack stack = Content.SUIT.get(type).toStack();
        stack.set(Content.CHARGE.get(), energy);
        for (Graft graft : grafts) {
            while (Living.install(stack, graft, player)) {
                // bis es voll ist
            }
        }
        player.setItemSlot(type.getSlot(), stack);
        return stack;
    }

    @GameTest(template = "lot")
    public static void shellBlocksDamageForPower(GameTestHelper helper) {
        FakePlayer player = player(helper);
        ServerPlayer victim = victim(helper);
        List<ItemStack> worn = List.of(suit(player, ArmorItem.Type.HELMET, 1_000_000, Graft.SHIELD), suit(player, ArmorItem.Type.CHESTPLATE, 1_000_000, Graft.SHIELD),
                suit(player, ArmorItem.Type.LEGGINGS, 1_000_000, Graft.SHIELD), suit(player, ArmorItem.Type.BOOTS, 1_000_000, Graft.SHIELD));
        worn.forEach(stack -> victim.setItemSlot(((ArmorItem) stack.getItem()).getEquipmentSlot(), stack));
        victim.setHealth(20);
        // Magischer Schaden geht an gewöhnlicher Rüstung vorbei, der Panzer hält 90 % ab.
        victim.hurt(helper.getLevel().damageSources().magic(), 10);
        equal(helper, 190, Math.round(victim.getHealth() * 10), "Zehntel Leben nach zehn Schaden");
        equal(helper, 1_000_000 - 2250, Living.energy(worn.getFirst()), "Strom im Helm");
        worn.forEach(stack -> stack.set(Content.CHARGE.get(), 0));
        victim.invulnerableTime = 0;
        victim.hurt(helper.getLevel().damageSources().magic(), 10);
        equal(helper, 90, Math.round(victim.getHealth() * 10), "Ohne Strom");
        victim.discard();
        helper.succeed();
    }

    private static ServerPlayer victim(GameTestHelper helper) {
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "probe"), net.minecraft.server.level.ClientInformation.createDefault()) {
            @Override
            public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) {
                return false;
            }
        };
        player.connection = player(helper).connection;
        player.setGameMode(GameType.SURVIVAL);
        try {
            // Frisch erschienene Spieler sind drei Sekunden lang unverwundbar.
            var field = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            field.setAccessible(true);
            field.setInt(player, 0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return player;
    }

    @GameTest(template = "lot")
    public static void modulesGoInAndOut(GameTestHelper helper) {
        FakePlayer player = player(helper);
        ItemStack chest = suit(player, ArmorItem.Type.CHESTPLATE, 1000);
        ItemStack held = Content.GRAFT_ITEMS.get(Graft.FLIGHT).toStack(2);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        held.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        held.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        equal(helper, 1, held.getCount(), "Das zweite Modul passt nicht mehr");
        helper.assertTrue(flies(chest), "Die Flügel tragen nicht");
        new GraftAction(EquipmentSlot.CHEST.ordinal(), Graft.FLIGHT.ordinal(), false).apply(player);
        helper.assertTrue(!flies(chest), "Ausgeschaltet darf es nicht fliegen");
        new GraftAction(EquipmentSlot.CHEST.ordinal(), Graft.FLIGHT.ordinal(), false).apply(player);
        chest.set(Content.CHARGE.get(), 0);
        helper.assertTrue(!flies(chest), "Ohne Strom darf es nicht fliegen");
        new GraftAction(EquipmentSlot.CHEST.ordinal(), Graft.FLIGHT.ordinal(), true).apply(player);
        equal(helper, 0, Living.installed(chest, Graft.FLIGHT), "Herausgenommen");
        equal(helper, 2, player.getInventory().countItem(Content.GRAFT_ITEMS.get(Graft.FLIGHT).get()), "Module zurück");
        // Speicher vergrößert den Platz, beim Herausnehmen geht Überschuss verloren.
        while (Living.install(chest, Graft.STORE, player)) {
            // bis es voll ist
        }
        equal(helper, 256_000_000, Living.capacity(chest), "Platz mit vier Speichern");
        var battery = chest.getCapability(Capabilities.EnergyStorage.ITEM);
        equal(helper, 200_000_000, battery.receiveEnergy(200_000_000, false), "Geladen");
        new GraftAction(EquipmentSlot.CHEST.ordinal(), Graft.STORE.ordinal(), true).apply(player);
        equal(helper, 64_000_000, Living.energy(chest), "Strom nach dem Herausnehmen");
        helper.succeed();
    }

    @GameTest(template = "lot")
    public static void houseChargesWornSuit(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        nest.metabolism.energy = 150_000;
        ServerPlayer guest = victim(helper);
        ItemStack chest = suit(player(helper), ArmorItem.Type.CHESTPLATE, 0);
        guest.setItemSlot(EquipmentSlot.CHEST, chest);
        Vec3 inside = nest.body().bounds().getCenter();
        guest.setPos(inside.x, inside.y, inside.z);
        helper.getLevel().addNewPlayer(guest);
        // Im selben Tick wieder weg, denn manche Mods vertragen keinen Spieler ohne echte Verbindung.
        nest.nurse();
        helper.getLevel().removePlayerImmediately(guest, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        equal(helper, 100_000, Living.energy(guest.getItemBySlot(EquipmentSlot.CHEST)), "Strom im Anzug");
        equal(helper, 50_000, (int) nest.metabolism.energy, "Rest für die Organe");
        helper.succeed();
    }

    private static boolean flies(ItemStack stack) {
        return stack.getAttributeModifiers().modifiers().stream().anyMatch(m -> m.attribute().equals(NeoForgeMod.CREATIVE_FLIGHT));
    }

    // ---------------------------------------------------------------- Mischen

    @GameTest(template = "lot", timeoutTicks = 600)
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

    @GameTest(template = "lot", timeoutTicks = 600)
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

    @GameTest(template = "lot", timeoutTicks = 200)
    public static void eatsFromChestAndFloorAndDrinks(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 1, 0, Organ.HEART, 1);
        put(nest, 0, 0, Organ.STOMACH, 1);
        BlockPos front = nest.body().at(11, 0, -1);
        helper.getLevel().setBlockAndUpdate(front, Blocks.CHEST.defaultBlockState());
        ChestBlockEntity food = (ChestBlockEntity) helper.getLevel().getBlockEntity(front);
        food.setItem(5, new ItemStack(Items.RAW_IRON, 6));
        food.setItem(6, new ItemStack(Items.DIRT, 6));
        helper.getLevel().setBlockAndUpdate(nest.body().at(4, 0, -1), Blocks.WATER.defaultBlockState());
        helper.runAfterDelay(4, () -> helper.spawnItem(Items.RAW_COPPER, Vec3.atCenterOf(NEST.above())).getItem().setCount(2));
        Item iron = dust(helper, "iron");
        Item copper = dust(helper, "copper");
        helper.succeedWhen(() -> {
            equal(helper, 9, inChest(helper, iron), "Eisenstaub");
            equal(helper, 3, inChest(helper, copper), "Kupferstaub");
            equal(helper, 6, food.countItem(Items.DIRT), "Erde bleibt liegen");
            helper.assertTrue(nest.metabolism.juice("water") > 0, "Kein Wasser getrunken");
        });
    }

    @GameTest(template = "lot", timeoutTicks = 100)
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

    @GameTest(template = "lot", timeoutTicks = 300)
    public static void highLevelsAndNeighboursAreFast(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        nest.cheat(3, 0);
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

    @GameTest(template = "lot")
    public static void pipesOnlyTakeWhatIsFinished(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        helper.getLevel().removeBlock(chest(nest), false);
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

    @GameTest(template = "lot")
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

    @GameTest(template = "lot")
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

    /** Alles steht genau nach Plan, und außerhalb des Plans steht nichts vom Haus. */
    private static void standsAsPlanned(GameTestHelper helper, NestBlockEntity nest, String what) {
        Body body = nest.body();
        body.plan().pieces.keySet().forEach(spot -> helper.assertTrue(HousePart.is(state(helper, body.at(spot))), what + ": Hier fehlt etwas: " + spot));
        int house = 0;
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 64, 40, 31)) {
            house += HousePart.is(helper.getBlockState(pos)) ? 1 : 0;
        }
        equal(helper, body.plan().pieces.size(), house, what + ": Blöcke des Hauses");
    }

    @GameTest(template = "lot")
    public static void everyStyleReplacesTheLast(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        FakePlayer player = player(helper);
        helper.getLevel().removeBlock(chest(nest), false);
        for (int stage = 1; stage <= WorkMath.MAX_STAGE; stage++) {
            nest.cheat(stage, 0);
            for (Style style : new Style[] {Style.WOOD, Style.CRYSTAL, Style.CHERRY, Style.MODERN}) {
                nest.restyle(player, style);
                helper.assertTrue(nest.style() == style, "Stil " + style.id() + ", Größe " + stage);
                standsAsPlanned(helper, nest, style.id() + " " + stage);
                BlockState wall = state(helper, nest.body().at(0, 1, 0));
                helper.assertTrue(wall.getValue(HousePart.STYLE).getSerializedName().equals(style.id()), "Die Wand hat den falschen Stil");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "lot")
    public static void roofNeedsRoom(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        FakePlayer player = player(helper);
        Plan modern = nest.body().plan();
        Plan wood = Plan.of(1, Style.WOOD, java.util.Map.of(), false, false);
        Plan.Spot ridge = wood.pieces.keySet().stream().filter(spot -> spot.y() > modern.max.y()).findFirst().orElseThrow();
        BlockPos stone = nest.body().at(ridge);
        helper.getLevel().setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        nest.restyle(player, Style.WOOD);
        helper.assertTrue(nest.style() == Style.MODERN && state(helper, stone).is(Blocks.STONE), "Das Dach hat den Stein verdrängt");
        helper.getLevel().removeBlock(stone, false);
        nest.restyle(player, Style.WOOD);
        helper.assertTrue(nest.style() == Style.WOOD && HousePart.is(state(helper, stone)), "Das Dach fehlt");
        helper.succeed();
    }

    @GameTest(template = "lot")
    public static void roomsCanBeFurnishedTurnedAndEmptied(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        FakePlayer player = player(helper);
        helper.getLevel().removeBlock(chest(nest), false);
        nest.cheat(5, 0);
        for (int c = 0; c < WorkMath.CHAMBERS; c++) {
            if (!WorkMath.open(5, c)) {
                continue;
            }
            for (RoomKind kind : RoomKind.values()) {
                for (int turn = 0; turn < (kind.furnished() ? 4 : 1); turn++) {
                    nest.furnish(player, c, new RoomKind.Use(kind, turn));
                    Body body = nest.body();
                    int chamber = c;
                    body.plan().pieces.forEach((spot, piece) -> {
                        if (piece.chamber() == chamber) {
                            helper.assertTrue(HousePart.is(state(helper, body.at(spot))), kind.id() + " in Raum " + chamber + ": Hier fehlt etwas: " + spot);
                        }
                    });
                }
            }
            nest.furnish(player, c, RoomKind.Use.DEFAULT);
        }
        standsAsPlanned(helper, nest, "Wieder für Organe");
        helper.succeed();
    }

    @GameTest(template = "lot")
    public static void livingRoomsGiveTheOrganBackAndKeepOwnBlocks(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        FakePlayer player = player(helper);
        put(nest, 0, 0, Organ.HEART, 3);
        nest.furnish(player, at(0, 0), new RoomKind.Use(RoomKind.EMPTY, 0));
        equal(helper, 1, player.getInventory().countItem(Content.ORGANS.get(Organ.HEART).get()), "Herz zurück");
        helper.assertTrue(nest.organs.getStackInSlot(at(0, 0)).isEmpty() && !nest.hosts(at(0, 0)), "Hier darf kein Organ mehr hängen");
        equal(helper, 5, WorkMath.CHAMBERS - (int) java.util.stream.IntStream.range(0, WorkMath.CHAMBERS).filter(c -> !(WorkMath.open(1, c) && nest.hosts(c))).count(), "Räume für Organe");
        for (int x = 1; x < 5; x++) {
            for (int d = 1; d < 5; d++) {
                helper.getLevel().setBlockAndUpdate(nest.body().at(x, 1, d), Blocks.GOLD_BLOCK.defaultBlockState());
            }
        }
        nest.furnish(player, at(0, 0), new RoomKind.Use(RoomKind.KITCHEN, 0));
        helper.assertTrue(nest.room(at(0, 0)).kind() == RoomKind.EMPTY, "Die Küche hat Gold verdrängt");
        nest.restyle(player, Style.CHERRY);
        nest.cheat(2, 0);
        nest.cheat(5, 0);
        for (int x = 1; x < 5; x++) {
            helper.assertTrue(state(helper, nest.body().at(x, 1, 2)).is(Blocks.GOLD_BLOCK), "Eigene Möbel sind weg");
        }
        helper.succeed();
    }

    @GameTest(template = "lot")
    public static void chairsCanBeSatOn(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        FakePlayer player = player(helper);
        nest.furnish(player, at(0, 0), new RoomKind.Use(RoomKind.KITCHEN, 0));
        Body body = nest.body();
        Plan.Spot chair = body.plan().pieces.entrySet().stream().filter(e -> e.getValue().fitting() != null && e.getValue().fitting().seat > 0).findFirst().orElseThrow().getKey();
        BlockPos pos = body.at(chair);
        ServerPlayer guest = victim(helper);
        Vec3 near = pos.getCenter();
        guest.setPos(near.x, near.y + 1, near.z);
        guest.gameMode.useItemOn(guest, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(near, Direction.UP, pos, false));
        helper.assertTrue(guest.getVehicle() instanceof Seat, "Niemand sitzt");
        guest.stopRiding();
        guest.discard();
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(Seat.class, new net.minecraft.world.phys.AABB(pos)).isEmpty(), "Der Sitz bleibt zurück");
            helper.succeed();
        });
    }

    @GameTest(template = "lot")
    public static void housesFromOlderVersionsStayAsTheyAre(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 1, 0, Organ.HEART, 2);
        FakePlayer player = player(helper);
        nest.restyle(player, Style.WOOD);
        nest.furnish(player, at(0, 0), new RoomKind.Use(RoomKind.BATH, 2));
        var registries = helper.getLevel().registryAccess();
        var tag = nest.saveWithFullMetadata(registries);
        NestBlockEntity copy = new NestBlockEntity(nest.getBlockPos(), nest.getBlockState());
        copy.loadWithComponents(tag, registries);
        helper.assertTrue(copy.style() == Style.WOOD && copy.room(at(0, 0)).equals(new RoomKind.Use(RoomKind.BATH, 2)), "Stil oder Raum nicht gespeichert");
        // So sah der Speicherstand von 0.4.0 aus
        tag.remove("style");
        tag.remove("rooms");
        NestBlockEntity old = new NestBlockEntity(nest.getBlockPos(), nest.getBlockState());
        old.loadWithComponents(tag, registries);
        helper.assertTrue(old.style() == Style.MODERN && old.room(at(0, 0)).equals(RoomKind.Use.DEFAULT) && old.hosts(at(0, 0)), "Altes Haus");
        equal(helper, 2, OrganItem.level(old.organs.getStackInSlot(at(1, 0))), "Altes Herz");
        helper.succeed();
    }

    private static Recipe offer(NestBlockEntity nest, String start) {
        return nest.metabolism.offers.stream().filter(r -> r.id().startsWith(start)).findFirst().orElse(null);
    }

    /** Fertiges aus Aufträgen: ohne AE2 in der Kiste, mit AE2 wartet es auf ein Netz. */
    private static int ordered(GameTestHelper helper, NestBlockEntity nest, Item item) {
        return inChest(helper, item) + nest.metabolism.orders.out.count(item);
    }

    @GameTest(template = "lot", timeoutTicks = 900)
    public static void ordersRunThroughTheWholeChain(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 1, 0, Organ.HEART, 1);
        put(nest, 0, 0, Organ.STOMACH, 1);
        put(nest, 0, 1, Organ.GALL, 1);
        water(nest);
        Item dust = dust(helper, "iron");
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(offer(nest, "ore/iron/raw/").id().equals("ore/iron/raw/alone"), "Verspricht den einfachen Weg");
            put(nest, 1, 1, Organ.KIDNEY, 1);
            put(nest, 2, 1, Organ.MARROW, 1);
        });
        helper.runAfterDelay(4, () -> {
            Recipe recipe = offer(nest, "ore/iron/raw/");
            nest.metabolism.pour("bile", 1000, false);
            for (int i = 0; i < 5; i++) {
                nest.metabolism.order(recipe);
            }
            equal(helper, 5, (int) nest.metabolism.orders.pending(), "Offen");
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(nest.getLevel().getGameTime() > 0 && nest.metabolism.orders.pending() == 0, "Noch offen: " + nest.metabolism.orders.pending());
            // Fünf Portionen zu zwei Stück Roherz, auf dem besten Weg gibt jedes drei.
            equal(helper, 30, ordered(helper, nest, dust), "Eisenstaub");
            equal(helper, 0, nest.metabolism.juice("pulp:iron"), "Brei im Haus");
        });
    }

    @GameTest(template = "lot")
    public static void ordersFollowTheSwitchAndSurviveSaving(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 1, 0, Organ.HEART, 1);
        put(nest, 0, 0, Organ.STOMACH, 1);
        put(nest, 1, 1, Organ.EMBER, 1);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(offer(nest, "ore/iron/raw/") != null && offer(nest, "powder/") == null && offer(nest, "smelt/") == null, "Hauptaufgaben");
            nest.metabolism.energy = 0;
            nest.metabolism.order(offer(nest, "ore/iron/raw/"));
            nest.metabolism.orders.out.add(new ItemStack(Items.BRICK), 7, true);
            var registries = helper.getLevel().registryAccess();
            NestBlockEntity copy = new NestBlockEntity(nest.getBlockPos(), nest.getBlockState());
            copy.loadWithComponents(nest.saveWithFullMetadata(registries), registries);
            equal(helper, 1, (int) copy.metabolism.orders.pending(), "Auftrag nach dem Laden");
            equal(helper, 7, copy.metabolism.orders.out.count(Items.BRICK), "Fertiges nach dem Laden");
            WorkMenu menu = new WorkMenu(1, player(helper).getInventory(), nest, -1);
            nest.act(player(helper), menu, new WorkAction(1, WorkAction.Op.JOBS, 0, "", ItemStack.EMPTY));
        });
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(offer(nest, "powder/") != null && offer(nest, "smelt/") != null, "Alles");
            WorkMenu menu = new WorkMenu(1, player(helper).getInventory(), nest, -1);
            nest.act(player(helper), menu, new WorkAction(1, WorkAction.Op.JOBS, 0, "", ItemStack.EMPTY));
        });
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(nest.metabolism.offers.isEmpty(), "Aus");
            nest.metabolism.energy = 200_000;
        });
        // Angenommene Aufträge laufen trotzdem zu Ende.
        helper.runAfterDelay(9, () -> helper.succeedWhen(() -> equal(helper, 0, (int) nest.metabolism.orders.pending(), "Offen")));
    }

    @GameTest(template = "lot", timeoutTicks = 200)
    public static void shelvesShowTheStock(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 1, 0, Organ.HEART, 1);
        put(nest, 0, 0, Organ.STOMACH, 1);
        nest.furnish(player(helper), at(1, 1), new RoomKind.Use(RoomKind.STORE, 0));
        nest.metabolism.stock.add(new ItemStack(Items.DIRT), 2_345, true);
        nest.metabolism.stock.add(new ItemStack(Items.STICK), 40, true);
        nest.metabolism.stock.add(new ItemStack(Items.BRICK), 7, true);
        helper.getLevel().removeBlock(chest(nest), false);
        helper.runAfterDelay(50, () -> {
            var racks = nest.body().plan().racks;
            helper.assertTrue(racks.size() >= 12 && racks.size() % 3 == 0, "Regale: " + racks.size());
            helper.assertTrue(nest.good(0).item().is(Items.DIRT) && nest.good(0).label().equals("2.3k") && nest.good(1).item().is(Items.STICK) && nest.good(2).item().is(Items.BRICK), "Regale zeigen " + nest.good(0));
            BlockPos first = nest.body().at(racks.keySet().iterator().next());
            helper.assertTrue(state(helper, first).getValue(Furniture.KIND) == Furniture.Kind.RACK, "Kein Regal");
            FakePlayer player = player(helper);
            BlockHitResult hit = new BlockHitResult(first.getCenter(), Direction.NORTH, first, false);
            state(helper, first).useWithoutItem(helper.getLevel(), player, hit);
            equal(helper, 64, player.getInventory().countItem(Items.DIRT), "Stapel aus dem Regal");
            equal(helper, 2_281, nest.metabolism.stock.count(Items.DIRT), "Rest");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.RAW_IRON, 20));
            state(helper, first).useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
            equal(helper, 0, player.getInventory().countItem(Items.RAW_IRON), "Noch in der Hand");
            helper.assertTrue(nest.good(3).item().is(Items.RAW_IRON), "Neues steht hinten");
            // Was nun am häufigsten ist, tauscht trotzdem nicht den Platz.
            nest.metabolism.stock.add(new ItemStack(Items.BRICK), 50_000, true);
        });
        helper.runAfterDelay(95, () -> {
            helper.assertTrue(nest.good(2).item().is(Items.BRICK) && nest.good(2).label().equals("50k"), "Platz behalten: " + nest.good(2));
            helper.succeed();
        });
    }

    @GameTest(template = "lot", timeoutTicks = 300)
    public static void surplusMakesTheHouseBetterForGood(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 1, 0, Organ.HEART, 1);
        put(nest, 0, 0, Organ.EMBER, 1);
        helper.getLevel().removeBlock(chest(nest), false);
        Growth growth = nest.metabolism.growth;
        int cap = nest.metabolism.itemCap();
        for (int i = 0; i < 400; i++) {
            growth.eat("test:" + i, 1_000_000);
        }
        for (int i = 0; i < 50; i++) {
            growth.spend(Growth.Branch.YIELD, true);
            if (i < 20) {
                growth.spend(Growth.Branch.HOUSE, true);
                growth.spend(Growth.Branch.SUIT, true);
            }
        }
        equal(helper, 3 * cap, nest.metabolism.itemCap(), "Vorrat");
        FakePlayer player = player(helper);
        ItemStack chestplate = Content.SUIT.get(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE).toStack();
        int battery = Living.capacity(chestplate);
        Living.bond(chestplate, 20);
        equal(helper, 3 * battery, Living.capacity(chestplate), "Akku");
        chestplate.set(Content.CHARGE.get(), 1000);
        Living.drain(chestplate, 100, player);
        equal(helper, 950, Living.energy(chestplate), "Verbrauch");
        // Sand zu Glas darf mehr werden, Kupferstaub zu Barren nicht.
        Item dust = dust(helper, "copper");
        toggle(nest, 0, 0, Ways.SMELT);
        toggle(nest, 0, 0, Ways.SMELT);
        nest.metabolism.stock.add(new ItemStack(Items.SAND), 10, false);
        nest.metabolism.stock.add(new ItemStack(dust), 10, false);
        var registries = helper.getLevel().registryAccess();
        NestBlockEntity copy = new NestBlockEntity(nest.getBlockPos(), nest.getBlockState());
        copy.loadWithComponents(nest.saveWithFullMetadata(registries), registries);
        equal(helper, growth.level(), copy.metabolism.growth.level(), "Stufe nach dem Laden");
        helper.succeedWhen(() -> {
            equal(helper, 0, nest.metabolism.stock.count(Items.SAND) + nest.metabolism.stock.count(dust), "Noch übrig");
            equal(helper, 15, nest.metabolism.stock.count(Items.GLASS), "Glas");
            equal(helper, 10, nest.metabolism.stock.count(Items.COPPER_INGOT), "Kupferbarren");
        });
    }

    @GameTest(template = "lot", timeoutTicks = 900)
    public static void ordersGoOnWhenAcidRunsOut(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 1, 0, Organ.HEART, 2);
        put(nest, 0, 0, Organ.STOMACH, 2);
        put(nest, 0, 1, Organ.ACID, 2);
        put(nest, 1, 1, Organ.KIDNEY, 2);
        put(nest, 2, 1, Organ.MARROW, 2);
        water(nest);
        Item dust = dust(helper, "iron");
        helper.runAfterDelay(4, () -> {
            Recipe recipe = offer(nest, "ore/iron/raw/");
            helper.assertTrue(recipe.id().equals("ore/iron/raw/alone"), "Verspricht " + recipe.id());
            // Säure für vier Stück Roherz, bestellt sind zehnmal zwei.
            nest.metabolism.pour("acid", 200, false);
            for (int i = 0; i < 10; i++) {
                nest.metabolism.order(recipe);
            }
        });
        helper.runAfterDelay(8, () -> helper.succeedWhen(() -> {
            equal(helper, 0, (int) nest.metabolism.orders.pending(), "Offen");
            equal(helper, 4 * 4 + 8 * 3, ordered(helper, nest, dust), "Eisenstaub");
        }));
    }

    /** Jeder Weg hält, was AE2 versprochen wurde, und keiner gibt so viel, dass Mekanism aus dem Staub wieder einen Erzblock baut. */
    @GameTest(template = "lot")
    public static void everyOreRouteKeepsItsPromise(GameTestHelper helper) {
        Ways ways = Ways.of(helper.getLevel());
        Map<String, List<Way>> next = new HashMap<>();
        for (Organ organ : Organ.values()) {
            for (Ways.Program program : ways.programs(organ)) {
                program.ways.stream().filter(way -> way.items().isEmpty()).forEach(way -> next.computeIfAbsent(way.mainJuice(), k -> new ArrayList<>()).add(way));
            }
        }
        List<Way> ores = ways.program(Organ.STOMACH, Ways.ORE).ways;
        int blocks = 0;
        for (Way promise : ores) {
            if (promise.makes().isEmpty()) {
                continue;
            }
            String goal = promise.id().substring(0, promise.id().lastIndexOf('/') + 1);
            for (Way route : ores) {
                if (!route.id().startsWith(goal) || route.rank() < promise.rank()) {
                    continue;
                }
                int times = promise.items().getFirst().count() / route.items().getFirst().count();
                double[] range = range(route, times, next, 0);
                int promised = promise.makes().getFirst().getCount();
                helper.assertTrue(range[0] >= promised, route.id() + " gibt nur " + range[0] + " statt " + promised);
                if (goal.endsWith("/ore/")) {
                    blocks++;
                    double most = range[1] / promise.items().getFirst().count();
                    boolean rich = goal.contains("redstone") || goal.contains("lapis");
                    helper.assertTrue(most < (rich ? 16 : 8), route.id() + " gibt " + most);
                }
            }
        }
        helper.assertTrue(blocks > 10, "Nur " + blocks + " Wege für Erzblöcke geprüft");
        helper.succeed();
    }

    /** Wie viel am Ende herauskommt: mindestens, wenn Reste liegen bleiben, und höchstens ohne Reste. */
    private static double[] range(Way way, double times, Map<String, List<Way>> next, int depth) {
        if (!way.makes().isEmpty()) {
            int made = way.makes().getFirst().getCount();
            return new double[] {Math.floor(times + 1e-6) * made, times * made};
        }
        double[] range = {Double.MAX_VALUE, 0};
        for (Map.Entry<String, Integer> juice : way.juices().entrySet()) {
            for (Way after : depth < 6 ? next.getOrDefault(juice.getKey(), List.of()) : List.<Way>of()) {
                double[] one = range(after, times * juice.getValue() / after.drinks().get(juice.getKey()), next, depth + 1);
                if (one[1] > 0) {
                    range[0] = Math.min(range[0], one[0]);
                    range[1] = Math.max(range[1], one[1]);
                }
            }
        }
        return range;
    }

    @GameTest(template = "lot", timeoutTicks = 900)
    public static void oldOrdersGoOn(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        put(nest, 1, 0, Organ.HEART, 1);
        put(nest, 0, 0, Organ.STOMACH, 1);
        ListTag old = new ListTag();
        CompoundTag one = new CompoundTag();
        one.putString("id", "ore/iron/raw/acid>wash/iron>crystal/iron");
        one.putLong("portions", 4);
        one.putLongArray("done", new long[] {2, 3, 0});
        old.add(one);
        nest.metabolism.orders.load(old);
        equal(helper, 4, (int) nest.metabolism.orders.pending(), "Geladen");
        Item dust = dust(helper, "iron");
        helper.runAfterDelay(4, () -> helper.succeedWhen(() -> {
            equal(helper, 0, (int) nest.metabolism.orders.pending(), "Offen");
            equal(helper, 12, ordered(helper, nest, dust), "Eisenstaub");
        }));
    }

    /** Flux Networks schließt nur an Blöcke mit Block Entity an, und es sieht nur einmal nach, vielleicht bevor der Grundstein geladen ist. */
    @GameTest(template = "lot", timeoutTicks = 200)
    public static void everyPartIsASocket(GameTestHelper helper) {
        NestBlockEntity nest = nest(helper);
        helper.runAfterDelay(4, () -> {
            var level = helper.getLevel();
            List<BlockPos> parts = nest.body().plan().pieces.keySet().stream().map(nest.body()::at).filter(pos -> HousePart.is(level.getBlockState(pos))).toList();
            helper.assertTrue(parts.size() > 100, "Nur " + parts.size() + " Teile");
            nest.metabolism.energy = 0;
            for (BlockPos pos : parts) {
                // So sehen Häuser aus älteren Fassungen nach dem Laden aus.
                level.removeBlockEntity(pos);
                helper.assertTrue(level.getBlockEntity(pos) != null, "Ohne Block Entity: " + level.getBlockState(pos));
                IEnergyStorage power = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, Direction.UP);
                helper.assertTrue(power != null && power.canReceive() && power.receiveEnergy(1, false) == 1, "Kein Strom: " + level.getBlockState(pos));
            }
            nest.setRemoved();
            IEnergyStorage early = level.getCapability(Capabilities.EnergyStorage.BLOCK, parts.getFirst(), Direction.UP);
            helper.assertTrue(early != null && early.canReceive() && early.receiveEnergy(1, false) == 0, "Vor dem Grundstein");
            nest.clearRemoved();
            helper.succeed();
        });
    }
}
