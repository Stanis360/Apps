package io.github.stanis360.stahlhimmel.test;

import com.mojang.authlib.GameProfile;
import io.github.stanis360.stahlhimmel.Config;
import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.ModContent;
import io.github.stanis360.stahlhimmel.Stahlhimmel;
import io.github.stanis360.stahlhimmel.block.ControlRoom;
import io.github.stanis360.stahlhimmel.block.Machine;
import io.github.stanis360.stahlhimmel.block.Plant;
import io.github.stanis360.stahlhimmel.block.Status;
import io.github.stanis360.stahlhimmel.cable.CableBlockEntity;
import io.github.stanis360.stahlhimmel.cable.CableItem;
import io.github.stanis360.stahlhimmel.cable.End;
import io.github.stanis360.stahlhimmel.cable.EndConfig;
import io.github.stanis360.stahlhimmel.cable.Lane;
import io.github.stanis360.stahlhimmel.data.Ledger;
import io.github.stanis360.stahlhimmel.data.ProcessRecipe;
import io.github.stanis360.stahlhimmel.data.Upgrade;
import io.github.stanis360.stahlhimmel.item.FlightBelt;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Stahlhimmel.ID)
@PrefixGameTestTemplate(false)
public final class StahlhimmelTests {
    private static final BlockPos AT = new BlockPos(3, 2, 3);
    private static final BlockPos MIDDLE = new BlockPos(7, 2, 7);

    private StahlhimmelTests() {}

    // --- Helfer ---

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

    private static Item item(String name) {
        return ModContent.simple(name);
    }

    private static int count(Machine machine, Item item) {
        int n = 0;
        for (int i = machine.kind.inputs; i < machine.items().getSlots(); i++) {
            ItemStack stack = machine.items().getStackInSlot(i);
            n += stack.is(item) ? stack.getCount() : 0;
        }
        return n;
    }

    private static void put(GameTestHelper helper, Machine machine, Item item, int count) {
        ItemStack rest = ItemHandlerHelper.insertItem(machine.automation(), new ItemStack(item, count), false);
        helper.assertTrue(rest.isEmpty(), machine.kind.id() + " nimmt nicht: " + rest);
    }

    private static void pour(GameTestHelper helper, Machine machine, Fluid fluid, int amount) {
        helper.assertValueEqual(machine.fluids().fill(new FluidStack(fluid, amount), FluidAction.EXECUTE), amount, "eingefüllt");
    }

    private static ServerPlayer player(GameTestHelper helper, ItemStack... things) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "[Test]"));
        player.setPos(helper.absolutePos(AT.above()).getCenter());
        for (ItemStack thing : things) {
            player.getInventory().add(thing);
        }
        return player;
    }

    private static CableBlockEntity cable(GameTestHelper helper, BlockPos pos, Lane lane, int tier) {
        if (!helper.getBlockState(pos).is(ModContent.CABLE.get())) {
            helper.setBlock(pos, ModContent.CABLE.get());
        }
        CableBlockEntity cable = helper.getBlockEntity(pos);
        helper.assertTrue(cable.add(lane, tier, Direction.DOWN), "Kabel lässt sich nicht legen");
        return cable;
    }

    private static End end(GameTestHelper helper, BlockPos pos, Lane lane, Direction d) {
        CableBlockEntity cable = helper.getBlockEntity(pos);
        cable.refresh();
        End end = cable.endAt(lane.ordinal(), d);
        helper.assertTrue(end != null, "Kein Ende bei " + pos.toShortString() + " nach " + d);
        return end;
    }

    private static BaseContainerBlockEntity barrel(GameTestHelper helper, BlockPos pos, ItemStack... content) {
        helper.setBlock(pos, Blocks.BARREL);
        BaseContainerBlockEntity box = helper.getBlockEntity(pos);
        for (int i = 0; i < content.length; i++) {
            box.setItem(i, content[i]);
        }
        return box;
    }

    /** Schickt etwas durch eine Maschine und wartet, bis so viel herauskommt. Danach geht es mit dem nächsten Schritt weiter. */
    private static void chain(GameTestHelper helper, int tier, Item start, int count, List<Kind> way, Fluid acid, Item end, int expected) {
        step(helper, tier, start, count, new ArrayList<>(way), acid, end, expected);
        // Sonst zählt der Test als fertig, sobald nichts mehr ansteht.
    }

    private static void step(GameTestHelper helper, int tier, Item in, int count, List<Kind> way, Fluid acid, Item end, int expected) {
        Machine machine = place(helper, way.removeFirst(), AT, tier);
        if (machine.kind == Kind.WASHER) {
            pour(helper, machine, Fluids.WATER, 16_000);
        } else if (machine.kind == Kind.ACID_BATH) {
            pour(helper, machine, acid, 16_000);
        }
        if (machine instanceof Plant plant) {
            plant.build(rich(helper));
        }
        put(helper, machine, in, count);
        waitEmpty(helper, machine, () -> {
            ItemStack out = ItemStack.EMPTY;
            for (int i = machine.kind.inputs; i < machine.items().getSlots(); i++) {
                ItemStack stack = machine.items().getStackInSlot(i);
                if (!stack.isEmpty()) {
                    helper.assertTrue(out.isEmpty(), "zwei Sorten");
                    out = stack.copy();
                }
            }
            helper.assertTrue(!out.isEmpty(), machine.kind.id() + " macht nichts aus " + in + ": " + machine.status());
            helper.setBlock(AT, Blocks.AIR);
            if (way.isEmpty()) {
                helper.assertTrue(out.is(end) && out.getCount() == expected, "am Ende " + out + " statt " + expected + " " + end);
                helper.succeed();
            } else {
                step(helper, tier, out.getItem(), out.getCount(), way, acid, end, expected);
            }
        });
    }

    private static void waitEmpty(GameTestHelper helper, Machine machine, Runnable then) {
        helper.runAfterDelay(2, () -> {
            fill(machine);
            if (machine.items().getStackInSlot(0).isEmpty()) {
                then.run();
            } else {
                helper.assertTrue(machine.status() == Status.RUNNING, machine.kind.id() + ": " + machine.status());
                waitEmpty(helper, machine, then);
            }
        });
    }

    private static ServerPlayer rich(GameTestHelper helper) {
        return player(helper, new ItemStack(ModContent.FRAME_LIGHT.get(), 64), new ItemStack(ModContent.FRAME_LIGHT.get(), 64), new ItemStack(ModContent.FRAME_BRASS.get(), 64));
    }

    // --- Rezepte ---

    @GameTest(template = "empty")
    public static void everyRecipeFitsItsMachine(GameTestHelper helper) {
        var all = helper.getLevel().getRecipeManager().getAllRecipesFor(ModContent.PROCESS.get());
        helper.assertTrue(all.size() > 250, "nur " + all.size() + " Rezepte geladen");
        for (var holder : all) {
            ProcessRecipe r = holder.value();
            Kind k = r.machine();
            String id = holder.id().toString();
            helper.assertTrue(r.items().size() + (r.tool().isEmpty() ? 0 : 1) <= k.inputs, id + ": zu viele Zutaten");
            helper.assertTrue(r.fluids().size() <= k.tanksIn, id + ": zu wenig Tanks");
            helper.assertTrue(r.results().size() <= k.outputs, id + ": zu viele Ergebnisse");
            helper.assertTrue(r.fluidResults().size() <= k.tanksOut, id + ": zu wenig Tanks für Fertiges");
            helper.assertTrue(r.tier() >= k.minTier, id + ": Stufe unter der Maschine");
            helper.assertTrue(r.items().stream().allMatch(i -> i.getItems().length > 0 && i.count() <= i.getItems()[0].getMaxStackSize()), id + ": Zutat gibt es nicht");
            helper.assertTrue(r.results().stream().noneMatch(ItemStack::isEmpty) && !(r.results().isEmpty() && r.fluidResults().isEmpty()), id + ": kein Ergebnis");
            helper.assertTrue(r.fluids().stream().allMatch(f -> f.amount() <= k.tankSize()), id + ": Tank zu klein");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 2000)
    public static void ironShortWay(GameTestHelper helper) {
        chain(helper, 1, Items.RAW_IRON, 2, List.of(Kind.CRUSHER, Kind.FURNACE), null, Items.IRON_INGOT, 2);
    }

    @GameTest(template = "empty", timeoutTicks = 2000)
    public static void ironBestWay(GameTestHelper helper) {
        chain(helper, 2, Items.RAW_IRON, 2, List.of(Kind.CRUSHER, Kind.WASHER, Kind.CENTRIFUGE, Kind.FURNACE), null, Items.IRON_INGOT, 6);
    }

    @GameTest(template = "empty", timeoutTicks = 8000)
    public static void nickelBestWay(GameTestHelper helper) {
        chain(helper, 4, item("raw_nickel"), 4, List.of(Kind.CRUSHER, Kind.WASHER, Kind.MAGNET, Kind.ACID_BATH, Kind.ELECTROLYZER, Kind.FURNACE), ModContent.SULFURIC_ACID.get(), item("nickel_ingot"), 16);
    }

    @GameTest(template = "empty", timeoutTicks = 8000)
    public static void chromiumBestWay(GameTestHelper helper) {
        chain(helper, 4, item("raw_chromium"), 4, List.of(Kind.CRUSHER, Kind.WASHER, Kind.CENTRIFUGE, Kind.ACID_BATH, Kind.FURNACE), ModContent.SULFURIC_ACID.get(), item("chromium_ingot"), 16);
    }

    @GameTest(template = "gross", timeoutTicks = 8000)
    public static void titaniumShortWay(GameTestHelper helper) {
        chain(helper, 5, item("raw_titanium"), 2, List.of(Kind.CRUSHER, Kind.ACID_BATH, Kind.ELECTROLYZER, Kind.ARC_FURNACE), ModContent.SULFURIC_ACID.get(), item("titanium_ingot"), 2);
    }

    @GameTest(template = "gross", timeoutTicks = 8000)
    public static void titaniumBestWay(GameTestHelper helper) {
        chain(helper, 5, item("raw_titanium"), 2, List.of(Kind.CRUSHER, Kind.WASHER, Kind.MAGNET, Kind.ACID_BATH, Kind.CENTRIFUGE, Kind.ELECTROLYZER, Kind.ARC_FURNACE), ModContent.SULFURIC_ACID.get(),
                item("titanium_ingot"), 8);
    }

    @GameTest(template = "gross", timeoutTicks = 8000)
    public static void iridiumBestWay(GameTestHelper helper) {
        chain(helper, 5, item("raw_iridium"), 2, List.of(Kind.CRUSHER, Kind.WASHER, Kind.CENTRIFUGE, Kind.MAGNET, Kind.ACID_BATH, Kind.CENTRIFUGE, Kind.ELECTROLYZER, Kind.ARC_FURNACE), ModContent.AQUA_REGIA.get(),
                item("iridium_ingot"), 12);
    }

    @GameTest(template = "empty")
    public static void rawOreDoesNotSmelt(GameTestHelper helper) {
        Machine furnace = place(helper, Kind.FURNACE, AT, 1);
        helper.assertFalse(furnace.items().isItemValid(0, new ItemStack(Items.RAW_IRON)), "Ofen nimmt Roherz");
        helper.assertTrue(furnace.items().isItemValid(0, new ItemStack(Items.SAND)), "Ofen nimmt keinen Sand");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void alloyWaitsForAllMetals(GameTestHelper helper) {
        Machine furnace = place(helper, Kind.FURNACE, AT, 2);
        furnace.choose(option(furnace, "bronze_ingot"), null);
        put(helper, furnace, item("copper_dust"), 2);
        put(helper, furnace, item("tin_dust"), 1);
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(furnace.status() == Status.NEED_ITEM && furnace.missingItem() == item("copper_dust"), "wartet nicht auf Kupfer: " + furnace.status());
            put(helper, furnace, item("copper_dust"), 1);
        });
        helper.succeedWhen(() -> helper.assertTrue(count(furnace, item("bronze_ingot")) == 4, "keine Bronze"));
    }

    @GameTest(template = "empty")
    public static void lockedRecipeNamesTheTier(GameTestHelper helper) {
        Machine crusher = place(helper, Kind.CRUSHER, AT, 1);
        put(helper, crusher, item("raw_titanium"), 1);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(crusher.status() == Status.NEED_TIER && crusher.needed() == 4, "sagt nicht, welche Stufe fehlt: " + crusher.status());
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void cableCannotJamTheAssembler(GameTestHelper helper) {
        Machine table = place(helper, Kind.ASSEMBLER, AT, 2);
        put(helper, table, item("motor_1"), 64);
        ItemStack more = ItemHandlerHelper.insertItem(table.automation(), new ItemStack(item("motor_1"), 8), false);
        helper.assertTrue(more.getCount() == 8, "dieselbe Zutat bekommt zwei Fächer");
        ItemStack wrong = ItemHandlerHelper.insertItem(table.automation(), new ItemStack(item("board")), false);
        helper.assertTrue(wrong.getCount() == 1, "nimmt, was nicht zusammenpasst");
        put(helper, table, item("bronze_gear"), 2);
        helper.succeed();
    }

    // --- Ausbau ---

    @GameTest(template = "empty")
    public static void upgradeTakesPartsFromInventoryAndChest(GameTestHelper helper) {
        Machine crusher = place(helper, Kind.CRUSHER, AT, 1);
        ServerPlayer player = player(helper, new ItemStack(item("casing_2")), new ItemStack(item("motor_2"), 1));
        helper.assertFalse(crusher.upgrade(player), "baut ohne alle Teile aus");
        BaseContainerBlockEntity box = barrel(helper, AT.east(), new ItemStack(item("motor_2"), 3), new ItemStack(item("circuit_2"), 5));
        helper.assertTrue(crusher.upgrade(player), "baut nicht aus");
        helper.assertValueEqual(crusher.tier(), 2, "Stufe");
        helper.assertValueEqual(box.countItem(item("motor_2")), 2, "Motoren in der Kiste");
        helper.assertValueEqual(box.countItem(item("circuit_2")), 3, "Schaltkreise in der Kiste");
        helper.assertFalse(player.getInventory().contains(new ItemStack(item("casing_2"))), "Gehäuse noch da");
        helper.assertValueEqual(Upgrade.to(Kind.CRUSHER, 6).size(), 0, "Kosten über der letzten Stufe");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void brokenMachineKeepsEverything(GameTestHelper helper) {
        Machine washer = place(helper, Kind.WASHER, AT, 3);
        pour(helper, washer, Fluids.WATER, 5000);
        ItemStack stack = new ItemStack(ModContent.MACHINES.get(Kind.WASHER).get());
        washer.saveToItem(stack, helper.getLevel().registryAccess());
        helper.setBlock(AT, Blocks.STONE);
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos real = helper.absolutePos(AT);
        stack.useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, stack, new BlockHitResult(real.above().getBottomCenter(), Direction.UP, real, false)));
        Machine again = helper.getBlockEntity(AT.above());
        helper.assertValueEqual(again.tier(), 3, "Stufe");
        helper.assertValueEqual(again.tanks().getFirst().fluid().getAmount(), 5000, "Wasser");
        helper.assertTrue(again.energy().getEnergyStored() > 0, "Strom weg");
        helper.succeed();
    }

    // --- Kabel und Strom ---

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void cablesFeedMachineAndCarryResultAway(GameTestHelper helper) {
        // Kiste - Kabel - Brecher - Kabel - Kiste. Rechts der Maschine holt das Kabel von selbst heraus.
        Machine crusher = place(helper, Kind.CRUSHER, AT, 1);
        barrel(helper, AT.east(2), new ItemStack(Items.RAW_IRON, 1));
        BaseContainerBlockEntity goal = barrel(helper, AT.west(2));
        helper.assertTrue(crusher.facing() == Direction.NORTH, "steht falsch herum");
        cable(helper, AT.east(), Lane.ITEM, 1);
        cable(helper, AT.west(), Lane.ITEM, 1);
        End source = end(helper, AT.east(), Lane.ITEM, Direction.EAST);
        source.config.mode = EndConfig.Mode.TAKE;
        source.pipe.settingsChanged();
        helper.assertTrue(end(helper, AT.east(), Lane.ITEM, Direction.WEST).config.mode == EndConfig.Mode.PUT, "links wird nicht hineingelegt");
        helper.assertTrue(end(helper, AT.west(), Lane.ITEM, Direction.EAST).config.mode == EndConfig.Mode.TAKE, "rechts wird nicht herausgeholt");
        helper.succeedWhen(() -> helper.assertTrue(goal.countItem(item("crushed_iron")) == 1, "nichts angekommen, Brecher: " + crusher.status()));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void threeCablesShareABlockWithoutMixing(GameTestHelper helper) {
        for (Lane lane : Lane.ALL) {
            cable(helper, AT, lane, 1);
        }
        cable(helper, AT.east(), Lane.POWER, 1);
        helper.runAfterDelay(5, () -> {
            CableBlockEntity cable = helper.getBlockEntity(AT);
            helper.assertValueEqual(cable.links(Lane.POWER.ordinal()).size(), 1, "Strom verbunden");
            helper.assertValueEqual(cable.links(Lane.ITEM.ordinal()).size(), 0, "Items verbunden");
            helper.assertValueEqual(cable.links(Lane.FLUID.ordinal()).size(), 0, "Flüssiges verbunden");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void weakCableDoesNotDriveStrongMachine(GameTestHelper helper) {
        Machine turbine = place(helper, Kind.STEAM_TURBINE, AT.east(2), 2);
        turbine.items().setStackInSlot(0, new ItemStack(Items.COAL, 64));
        pour(helper, turbine, Fluids.WATER, 16_000);
        helper.setBlock(AT.west(), ModContent.MACHINES.get(Kind.CENTRIFUGE).get());
        Machine centrifuge = helper.getBlockEntity(AT.west());
        put(helper, centrifuge, item("washed_iron"), 64);
        cable(helper, AT, Lane.POWER, 1);
        cable(helper, AT.east(), Lane.POWER, 1);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(centrifuge.status() == Status.WEAK_POWER, "meldet keinen zu schwachen Strom: " + centrifuge.status());
            helper.assertValueEqual(centrifuge.energy().getEnergyStored(), 0, "Strom angekommen");
            // Ein Klick mit dem besseren Kabel baut die ganze Leitung aus.
            ItemStack better = CableItem.of(Lane.POWER, 2).copyWithCount(8);
            ServerPlayer player = player(helper);
            player.setItemInHand(InteractionHand.MAIN_HAND, better);
            BlockPos real = helper.absolutePos(AT);
            better.useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, better, new BlockHitResult(real.getBottomCenter().add(0.25, 0.1, 0.25), Direction.UP, real, true)));
            CableBlockEntity far = helper.getBlockEntity(AT.east());
            helper.assertValueEqual(far.tier(Lane.POWER.ordinal()), 2, "Stufe des zweiten Kabels");
            helper.assertValueEqual(better.getCount(), 6, "Kabel übrig");
            helper.succeedWhen(() -> helper.assertTrue(centrifuge.status() == Status.RUNNING, "läuft nicht: " + centrifuge.status()));
        });
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void wellFillsTurbineThroughFluidCable(GameTestHelper helper) {
        place(helper, Kind.WELL, AT.west(2), 1);
        Machine turbine = place(helper, Kind.STEAM_TURBINE, AT.east(), 1);
        turbine.items().setStackInSlot(0, new ItemStack(Items.COAL));
        cable(helper, AT.west(), Lane.FLUID, 1);
        cable(helper, AT, Lane.FLUID, 1);
        helper.succeedWhen(() -> helper.assertTrue(turbine.energy().getEnergyStored() >= 640, "kein Strom: " + turbine.status()));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void gasEngineEatsPlants(GameTestHelper helper) {
        Machine engine = place(helper, Kind.GAS_ENGINE, AT, 1);
        engine.items().setStackInSlot(0, new ItemStack(Items.WHEAT, 16));
        helper.succeedWhen(() -> helper.assertTrue(engine.energy().getEnergyStored() > 1000, "kein Strom: " + engine.status()));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void everyFurnaceHeatsOnlyOnePlant(GameTestHelper helper) {
        Machine furnace = place(helper, Kind.FURNACE, AT, 1);
        put(helper, furnace, Items.SAND, 64);
        Machine one = place(helper, Kind.HEAT_RECOVERY, AT.east(), 1);
        Machine two = place(helper, Kind.HEAT_RECOVERY, AT.west(), 1);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue((one.status() == Status.RUNNING) != (two.status() == Status.RUNNING), "zählt doppelt oder gar nicht: " + one.status() + " " + two.status());
            helper.assertTrue(one.energy().getEnergyStored() + two.energy().getEnergyStored() > 1000, "zu wenig Strom");
            helper.succeed();
        });
    }

    // --- Rohstoffe ---

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void drillNeedsItsHead(GameTestHelper helper) {
        Machine drill = place(helper, Kind.DRILL, AT, 2);
        int iron = option(drill, "drill/iron");
        drill.choose(iron, null);
        drill.items().setStackInSlot(1, new ItemStack(Items.COBBLESTONE, 64));
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(drill.status() == Status.NEED_HEAD, "bohrt ohne Kopf: " + drill.status());
            put(helper, drill, item("drill_head_1"), 1);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(count(drill, Items.RAW_IRON) == 2, "kein Erz: " + drill.status());
            helper.assertTrue(drill.items().getStackInSlot(0).is(item("drill_head_1")), "Bohrkopf verbraucht");
            helper.assertValueEqual(drill.items().getStackInSlot(1).getCount(), 56, "Bruchstein");
        });
    }

    private static int option(Machine machine, String end) {
        for (int i = 0; i < machine.options().size(); i++) {
            if (machine.options().get(i).id().endsWith(end)) {
                return i;
            }
        }
        throw new net.minecraft.gametest.framework.GameTestAssertException("Kein Knopf für " + end);
    }

    // --- Eine Reihe für vier Erze ---

    @GameTest(template = "empty", timeoutTicks = 700)
    public static void drillFetchesFourOresInTurn(GameTestHelper helper) {
        Machine drill = place(helper, Kind.DRILL, AT, 2);
        for (String ore : List.of("iron", "copper", "tin", "gold")) {
            drill.choose(option(drill, "drill/" + ore), null);
        }
        int first = Long.numberOfTrailingZeros(drill.selection());
        helper.assertValueEqual(Long.bitCount(drill.selection()), 4, "gewählt");
        drill.choose(option(drill, "drill/lapis"), null);
        helper.assertValueEqual(Long.bitCount(drill.selection()), 4, "ein fünftes geht nicht");
        helper.assertFalse(drill.obstacle(first).getString().isEmpty(), "sagt nicht, dass der Bohrkopf fehlt");
        // Der bessere Kopf holt auch die einfachen Erze
        drill.items().setStackInSlot(0, new ItemStack(item("drill_head_2")));
        drill.items().setStackInSlot(1, new ItemStack(Items.COBBLESTONE, 64));
        // Ein volles Fach hält die anderen Erze nicht auf
        drill.items().setStackInSlot(2, new ItemStack(Items.RAW_COPPER, 64));
        helper.runAfterDelay(500, () -> {
            helper.assertValueEqual(count(drill, Items.RAW_COPPER), 64, "Kupfer");
            helper.assertTrue(count(drill, item("raw_tin")) >= 2 && count(drill, Items.RAW_GOLD) >= 2, "nicht reihum: " + drill.status());
            fill(drill);
            drill.choose(first, null);
            helper.assertValueEqual(Long.bitCount(drill.selection()), 3, "abgewählt");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 700)
    public static void fourOresSmeltSideBySide(GameTestHelper helper) {
        Machine furnace = place(helper, Kind.FURNACE, AT, 2);
        put(helper, furnace, item("copper_dust"), 3);
        put(helper, furnace, item("tin_dust"), 1);
        put(helper, furnace, item("iron_dust"), 2);
        put(helper, furnace, item("gold_dust"), 2);
        helper.assertFalse(furnace.items().isItemValid(0, new ItemStack(Items.COAL)), "nimmt Kohle, obwohl er nur schmilzt");
        helper.succeedWhen(() -> {
            fill(furnace);
            helper.assertTrue(count(furnace, Items.COPPER_INGOT) == 3 && count(furnace, item("tin_ingot")) == 1 && count(furnace, Items.IRON_INGOT) == 2 && count(furnace, Items.GOLD_INGOT) == 2,
                    "nicht jedes für sich: " + furnace.status());
            helper.assertValueEqual(count(furnace, item("bronze_ingot")), 0, "Bronze");
        });
    }

    /** Waschtrommel, Zentrifuge, Ofen, Kiste, dazwischen je ein Kabel. */
    @GameTest(template = "gross", timeoutTicks = 1200)
    public static void mixedLineLetsRedstoneThrough(GameTestHelper helper) {
        BlockPos start = new BlockPos(2, 2, 5);
        Machine washer = place(helper, Kind.WASHER, start, 2);
        Machine centrifuge = place(helper, Kind.CENTRIFUGE, start.east(2), 2);
        Machine furnace = place(helper, Kind.FURNACE, start.east(4), 2);
        var chest = barrel(helper, start.east(6));
        for (int i = 1; i < 6; i += 2) {
            cable(helper, start.east(i), Lane.ITEM, 1);
            end(helper, start.east(i), Lane.ITEM, Direction.WEST).config.mode = EndConfig.Mode.TAKE;
            end(helper, start.east(i), Lane.ITEM, Direction.EAST).config.mode = EndConfig.Mode.PUT;
        }
        pour(helper, washer, Fluids.WATER, 16_000);
        put(helper, washer, item("crushed_iron"), 2);
        put(helper, washer, item("crushed_copper"), 2);
        put(helper, washer, item("crushed_tin"), 2);
        put(helper, washer, item("crushed_redstone"), 4);
        helper.succeedWhen(() -> {
            List.of(washer, centrifuge, furnace).forEach(StahlhimmelTests::fill);
            helper.assertTrue(chest.countItem(Items.REDSTONE) == 8 && chest.countItem(Items.IRON_INGOT) == 6 && chest.countItem(Items.COPPER_INGOT) == 6 && chest.countItem(item("tin_ingot")) == 6,
                    "es fehlt etwas: Redstone " + chest.countItem(Items.REDSTONE) + ", Eisen " + chest.countItem(Items.IRON_INGOT) + ", " + centrifuge.status() + ", " + furnace.status());
        });
    }

    /** Ein einzelnes Kabel zwischen zwei Maschinen muss auch nach dem Neustart der Welt weiterarbeiten. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void loneCableWorksAfterReload(GameTestHelper helper) {
        barrel(helper, AT.west(), new ItemStack(Items.RAW_IRON, 8));
        Machine crusher = place(helper, Kind.CRUSHER, AT.east(), 1);
        CableBlockEntity cable = cable(helper, AT, Lane.ITEM, 1);
        end(helper, AT, Lane.ITEM, Direction.WEST).config.mode = EndConfig.Mode.TAKE;
        end(helper, AT, Lane.ITEM, Direction.EAST).config.mode = EndConfig.Mode.PUT;
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);
        var saved = cable.saveWithFullMetadata(level.registryAccess());
        level.removeBlockEntity(pos);
        // Eine Leitung gehört zum Kabel, das gerade verschwunden ist, und ist damit hinfällig
        for (Lane lane : Lane.ALL) {
            io.github.stanis360.stahlhimmel.cable.Lines.of(level).changed(new io.github.stanis360.stahlhimmel.cable.Node(level.dimension(), pos, lane.ordinal()));
        }
        helper.runAfterDelay(5, () -> level.setBlockEntity(net.minecraft.world.level.block.entity.BlockEntity.loadStatic(pos, level.getBlockState(pos), saved, level.registryAccess())));
        helper.succeedWhen(() -> helper.assertTrue(crusher.items().getStackInSlot(0).is(Items.RAW_IRON) || count(crusher, item("crushed_iron")) > 0, "Kabel tot nach dem Laden"));
    }

    /** Hängen Maschinen und Kiste an einer einzigen Leitung, geht Fertiges in die Kiste und läuft nicht im Kreis. */
    @GameTest(template = "gross", timeoutTicks = 400)
    public static void sharedLineDoesNotRunInCircles(GameTestHelper helper) {
        BlockPos start = new BlockPos(2, 2, 5);
        Machine washer = place(helper, Kind.WASHER, start, 2);
        Machine centrifuge = place(helper, Kind.CENTRIFUGE, start.east(2), 2);
        for (BlockPos pos : List.of(start.east(), start.east().south(), start.east(2).south())) {
            cable(helper, pos, Lane.ITEM, 1);
        }
        end(helper, start.east(), Lane.ITEM, Direction.WEST).config.mode = EndConfig.Mode.TAKE;
        end(helper, start.east(), Lane.ITEM, Direction.EAST).config.mode = EndConfig.Mode.PUT;
        end(helper, start.east(2).south(), Lane.ITEM, Direction.NORTH).config.mode = EndConfig.Mode.TAKE;
        washer.items().setStackInSlot(washer.kind.inputs, new ItemStack(Items.REDSTONE, 8));
        helper.runAfterDelay(120, () -> {
            helper.assertValueEqual(count(washer, Items.REDSTONE), 8, "Redstone ohne Ziel, in der Zentrifuge " + count(centrifuge, Items.REDSTONE));
            helper.assertValueEqual(count(centrifuge, Items.REDSTONE), 0, "in der Zentrifuge");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void oldWorldKeepsEveryItem(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        Machine crusher = place(helper, Kind.CRUSHER, AT, 2);
        load(crusher, 3, new ItemStack(Items.RAW_IRON, 5), new ItemStack(item("crushed_iron"), 7), new ItemStack(item("crushed_tin"), 3));
        helper.assertTrue(crusher.items().getStackInSlot(0).is(Items.RAW_IRON), "Eingabe weg");
        helper.assertTrue(count(crusher, item("crushed_iron")) == 7 && count(crusher, item("crushed_tin")) == 3, "Ausgabe weg");
        // Einmal neu gespeichert darf nichts weiterrutschen
        crusher.loadWithComponents(crusher.saveWithoutMetadata(registries), registries);
        helper.assertTrue(count(crusher, item("crushed_iron")) == 7 && crusher.items().getStackInSlot(0).getCount() == 5, "beim zweiten Laden verrutscht");
        Machine bronze = place(helper, Kind.FURNACE, AT.east(2), 2);
        load(bronze, 4, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, new ItemStack(item("bronze_ingot"), 4));
        Machine iron = place(helper, Kind.FURNACE, AT.west(2), 2);
        load(iron, 4, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, new ItemStack(Items.IRON_INGOT, 4));
        Machine steel = place(helper, Kind.FURNACE, AT.south(2), 2);
        load(steel, 4, new ItemStack(item("iron_dust"), 9), new ItemStack(Items.COAL, 9));
        Machine open = place(helper, Kind.FURNACE, AT.north(2), 2);
        load(open, 4);
        helper.runAfterDelay(3, () -> {
            helper.assertValueEqual(bronze.choice(), option(bronze, "bronze_ingot"), "Bronzeofen");
            helper.assertValueEqual(iron.choice(), option(iron, "smelt"), "Eisenofen");
            helper.assertValueEqual(steel.choice(), option(steel, "steel_ingot"), "Stahlofen");
            helper.assertValueEqual(open.choice(), option(open, "auto"), "leerer Ofen");
            helper.assertValueEqual(count(bronze, item("bronze_ingot")), 4, "Bronze");
            helper.succeed();
        });
    }

    /** Lädt eine Maschine so, wie 0.2.2 sie gespeichert hat. */
    private static void load(Machine machine, int size, ItemStack... stacks) {
        var registries = machine.getLevel().registryAccess();
        var old = new net.neoforged.neoforge.items.ItemStackHandler(size);
        for (int i = 0; i < stacks.length; i++) {
            old.setStackInSlot(i, stacks[i]);
        }
        var tag = machine.saveWithoutMetadata(registries);
        tag.remove("inputs");
        tag.put("items", old.serializeNBT(registries));
        machine.loadWithComponents(tag, registries);
    }

    @GameTest(template = "empty")
    public static void firstTwoTiersAreTwiceAsFast(GameTestHelper helper) {
        double[] expected = {50, 25, 25, 12.5, 6.25};
        for (int tier = 1; tier <= Kind.MAX_TIER; tier++) {
            helper.assertValueEqual(Kind.time(100, 1, tier), expected[tier - 1], "Dauer auf Stufe " + tier);
        }
        Machine crusher = place(helper, Kind.CRUSHER, AT, 1);
        put(helper, crusher, Items.RAW_IRON, 1);
        helper.runAfterDelay(55, () -> {
            helper.assertValueEqual(count(crusher, item("crushed_iron")), 1, "nach 55 Ticks");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void scrapyardIsFasterWithSurplus(GameTestHelper helper) {
        Machine slow = place(helper, Kind.SCRAPYARD, AT.west(2), 1);
        Machine fast = place(helper, Kind.SCRAPYARD, AT.east(2), 1);
        for (Machine m : List.of(slow, fast)) {
            m.choose(option(m, "scrapyard/iron"), null);
        }
        fast.items().setStackInSlot(0, new ItemStack(Items.DIRT, 64));
        helper.runAfterDelay(170, () -> {
            helper.assertValueEqual(count(slow, item("crushed_iron")), 1, "ohne Zugabe");
            helper.assertValueEqual(count(fast, item("crushed_iron")), 2, "mit Zugabe");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void brineBasinEvaporates(GameTestHelper helper) {
        place(helper, Kind.WELL, AT.east(), 1);
        Machine basin = place(helper, Kind.BRINE_BASIN, AT, 2);
        basin.choose(option(basin, "brine_basin/tin"), null);
        put(helper, basin, Items.GRAVEL, 4);
        helper.succeedWhen(() -> helper.assertTrue(count(basin, item("washed_tin")) == 2, "kein Zinn: " + basin.status()));
    }

    // --- Anlagen ---

    @GameTest(template = "gross", timeoutTicks = 200)
    public static void plantBuildsItsFrameAndWorksInBulk(GameTestHelper helper) {
        Machine machine = place(helper, Kind.GRAND_CRUSHER, MIDDLE, 3);
        Plant plant = (Plant) machine;
        ServerPlayer player = player(helper, new ItemStack(ModContent.FRAME_LIGHT.get(), 20));
        plant.build(player);
        helper.assertValueEqual(plant.built(), 0, "Größe mit zu wenig Blöcken");
        helper.assertValueEqual(plant.missing().size(), 8, "fehlende Blöcke");
        player.getInventory().add(new ItemStack(ModContent.FRAME_DARK.get(), 8));
        plant.build(player);
        helper.assertValueEqual(plant.built(), 1, "Größe");
        helper.runAfterDelay(3, () -> {
            // Hinein geht es über einen beliebigen Block der unteren Kante.
            var port = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(MIDDLE.offset(2, 0, 1)), Direction.EAST);
            helper.assertTrue(port != null, "Rahmen ist kein Anschluss");
            helper.assertTrue(ItemHandlerHelper.insertItem(port, new ItemStack(Items.RAW_GOLD, 12), false).isEmpty(), "nimmt nichts");
        });
        helper.succeedWhen(() -> helper.assertTrue(count(machine, item("crushed_gold")) == 12, "nicht fertig: " + machine.status()));
    }

    @GameTest(template = "gross", timeoutTicks = 100)
    public static void biggerFrameDoesMore(GameTestHelper helper) {
        Machine machine = place(helper, Kind.PLATE_WORKS, MIDDLE, 5);
        Plant plant = (Plant) machine;
        ServerPlayer player = rich(helper);
        for (int size = 1; size <= Plant.MAX_SIZE; size++) {
            plant.build(player);
            helper.assertValueEqual(plant.built(), size, "Größe");
        }
        put(helper, machine, item("steel_ingot"), 64);
        put(helper, machine, item("titanium_ingot"), 64);
        helper.succeedWhen(() -> {
            fill(machine);
            helper.assertTrue(count(machine, item("steel_plate")) == 64 && count(machine, item("titanium_plate")) == 64, "nicht fertig: " + machine.status());
        });
    }

    @GameTest(template = "gross", timeoutTicks = 900)
    public static void acidPlantMakesAcidForTheBath(GameTestHelper helper) {
        Machine plant = place(helper, Kind.ACID_PLANT, MIDDLE, 3);
        ((Plant) plant).build(rich(helper));
        Machine bath = place(helper, Kind.ACID_BATH, MIDDLE.offset(-5, 0, 0), 3);
        put(helper, bath, item("crushed_nickel"), 1);
        put(helper, plant, item("sulfur"), 2);
        pour(helper, plant, Fluids.WATER, 2000);
        // In der Mitte der Kante sitzt Messing, dort kommt Fertiges heraus.
        cable(helper, MIDDLE.offset(-3, 0, 0), Lane.FLUID, 1);
        cable(helper, MIDDLE.offset(-4, 0, 0), Lane.FLUID, 1);
        helper.runAfterDelay(5, () -> helper.assertTrue(bath.status() == Status.NEED_FLUID && bath.missingFluid() == ModContent.SULFURIC_ACID.get(), "sagt nicht, dass Säure fehlt: " + bath.status()));
        helper.succeedWhen(() -> {
            helper.assertTrue(count(bath, item("nickel_dust")) == 1, "kein Nickel: Werk " + plant.status() + ", Bad " + bath.status());
            helper.assertTrue(bath.tanks().get(1).fluid().getAmount() == 50, "kein Gas");
        });
    }

    @GameTest(template = "gross", timeoutTicks = 300)
    public static void acidChainEndsInAquaRegia(GameTestHelper helper) {
        Machine plant = place(helper, Kind.ACID_PLANT, MIDDLE, 4);
        ((Plant) plant).build(rich(helper));
        pour(helper, plant, ModContent.HYDROCHLORIC_ACID.get(), 3000);
        pour(helper, plant, ModContent.SULFURIC_ACID.get(), 1000);
        helper.succeedWhen(() -> helper.assertTrue(plant.tanks().get(2).fluid().is(ModContent.AQUA_REGIA.get()) && plant.tanks().get(2).fluid().getAmount() == 4000, "kein Königswasser: " + plant.status()));
    }

    // --- Ziel ---

    @GameTest(template = "gross", timeoutTicks = 300)
    public static void worldMachineMakesKnownGoods(GameTestHelper helper) {
        Machine world = place(helper, Kind.WORLD_MACHINE, MIDDLE, 5);
        Ledger.of(helper.getLevel().getServer()).note(new ItemStack(item("titanium_ingot")));
        for (int i = 0; i < 7; i++) {
            put(helper, world, ModContent.CORES.get(i).get(), 1);
        }
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(world.status() == Status.NEED_ITEM && world.missingItem() == ModContent.CORES.get(7).get(), "nennt den fehlenden Kern nicht");
            put(helper, world, ModContent.CORES.get(7).get(), 1);
        });
        helper.succeedWhen(() -> {
            fill(world);
            helper.assertTrue(world.extra() >= Config.startEnergy(), "lädt noch: " + world.status());
            world.choose(option(world, "titanium_ingot"), null);
            helper.assertTrue(count(world, item("titanium_ingot")) > 0, "macht nichts: " + world.status());
        });
    }

    // --- Neu in 0.2 ---

    /** Jede große Anlage erledigt, was ihre kleinen Geschwister tun, und viel davon auf einmal. */
    @GameTest(template = "gross", timeoutTicks = 300)
    public static void separationHallDoesBothJobs(GameTestHelper helper) {
        Machine hall = place(helper, Kind.SEPARATION_HALL, MIDDLE, 4);
        ((Plant) hall).build(rich(helper));
        put(helper, hall, item("washed_iron"), 8);
        put(helper, hall, item("washed_nickel"), 8);
        helper.succeedWhen(() -> {
            fill(hall);
            helper.assertTrue(count(hall, item("iron_dust")) == 12 && count(hall, item("nickel_concentrate")) == 12, "nicht fertig: " + hall.status());
        });
    }

    @GameTest(template = "gross", timeoutTicks = 300)
    public static void washingPlantNeedsWater(GameTestHelper helper) {
        Machine plant = place(helper, Kind.WASHING_PLANT, MIDDLE, 4);
        ((Plant) plant).build(rich(helper));
        put(helper, plant, item("crushed_tin"), 8);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(plant.status() == Status.NEED_FLUID && plant.missingFluid() == Fluids.WATER, "sagt nicht, dass Wasser fehlt: " + plant.status());
            pour(helper, plant, Fluids.WATER, 2000);
        });
        helper.succeedWhen(() -> helper.assertTrue(count(plant, item("washed_tin")) == 16, "nicht fertig: " + plant.status()));
    }

    @GameTest(template = "gross", timeoutTicks = 300)
    public static void wireWorksDrawInBulk(GameTestHelper helper) {
        Machine works = place(helper, Kind.WIRE_WORKS, MIDDLE, 4);
        ((Plant) works).build(rich(helper));
        put(helper, works, Items.COPPER_INGOT, 8);
        helper.succeedWhen(() -> helper.assertTrue(count(works, item("copper_wire")) == 16, "nicht fertig: " + works.status()));
    }

    /** Ein Kern hat bis zu acht Zutaten, die passen nur in die Montagehalle. */
    @GameTest(template = "gross", timeoutTicks = 3000)
    public static void assemblyHallBuildsACore(GameTestHelper helper) {
        Machine hall = place(helper, Kind.ASSEMBLY_HALL, MIDDLE, 5);
        ((Plant) hall).build(rich(helper));
        ProcessRecipe core = helper.getLevel().getRecipeManager().getAllRecipesFor(ModContent.PROCESS.get()).stream().map(r -> r.value())
                .filter(r -> r.results().stream().anyMatch(s -> s.is(ModContent.CORES.getFirst().get()))).findFirst().orElseThrow();
        for (var need : core.items()) {
            put(helper, hall, need.getItems()[0].getItem(), need.count());
        }
        helper.succeedWhen(() -> {
            fill(hall);
            helper.assertTrue(count(hall, ModContent.CORES.getFirst().get()) == 1, "kein Kern: " + hall.status() + " " + hall.missingItem());
        });
    }

    @GameTest(template = "gross", timeoutTicks = 100)
    public static void controlRoomNamesWhatIsMissing(GameTestHelper helper) {
        ControlRoom room = (ControlRoom) place(helper, Kind.CONTROL_ROOM, MIDDLE, 1);
        Machine washer = place(helper, Kind.WASHER, MIDDLE.offset(3, 0, 0), 1);
        put(helper, washer, item("crushed_iron"), 1);
        ServerPlayer player = player(helper, new ItemStack(item("mainframe"), 3));
        // Das erste Ziel, das den Zentralrechner braucht, ist der erste Kern hinter den drei Großbauteilen.
        room.choose(3, player);
        helper.runAfterDelay(10, () -> {
            var overview = room.overview(1, player);
            var row = overview.rows().stream().filter(r -> r.pos().equals(washer.getBlockPos())).findFirst().orElseThrow();
            helper.assertTrue(row.status() == Status.NEED_FLUID && row.fluid() == Fluids.WATER, "Zeile falsch: " + row);
            helper.assertTrue(overview.standing() > 0 && overview.rows().getFirst().status() != Status.RUNNING, "Stehende nicht oben");
            helper.assertTrue(overview.parts().stream().anyMatch(p -> p.stack().is(item("mainframe")) && p.have() == 3 && p.need() == 8), "Teile falsch: " + overview.parts());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void worldChipMakesFourTimesAsFast(GameTestHelper helper) {
        Machine plain = place(helper, Kind.CRUSHER, AT, 1);
        Machine quick = place(helper, Kind.CRUSHER, AT.offset(2, 0, 0), 1);
        ServerPlayer player = player(helper, new ItemStack(item("world_chip"), 2));
        BlockPos at = quick.getBlockPos();
        var use = new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, player.getInventory().getItem(0), new BlockHitResult(at.getCenter(), Direction.UP, at, false));
        item("world_chip").onItemUseFirst(player.getInventory().getItem(0), use);
        item("world_chip").onItemUseFirst(player.getInventory().getItem(0), use);
        helper.assertTrue(quick.chipped() && player.getInventory().getItem(0).getCount() == 1, "Chip steckt nicht oder ging doppelt weg");
        put(helper, plain, Items.RAW_IRON, 1);
        put(helper, quick, Items.RAW_IRON, 1);
        helper.runAfterDelay(35, () -> {
            helper.assertTrue(count(quick, item("crushed_iron")) == 1, "mit Chip nicht fertig: " + quick.progress());
            helper.assertTrue(count(plain, item("crushed_iron")) == 0, "ohne Chip schon fertig");
            helper.succeed();
        });
    }

    @GameTest(template = "gross", timeoutTicks = 100)
    public static void starCoreMakesPowerFromNothing(GameTestHelper helper) {
        Machine star = place(helper, Kind.STAR_CORE, MIDDLE, 5);
        helper.succeedWhen(() -> helper.assertTrue(star.energy().getEnergyStored() >= 5_000_000, "macht keinen Strom: " + star.status()));
    }

    @GameTest(template = "empty")
    public static void flightBeltWorksFromTheInventory(GameTestHelper helper) {
        ServerPlayer player = player(helper, new ItemStack(item("flight_belt")));
        FlightBelt.update(player);
        helper.assertTrue(player.mayFly(), "fliegt nicht");
        player.getInventory().clearContent();
        FlightBelt.update(player);
        helper.assertTrue(!player.mayFly(), "fliegt ohne Gurt weiter");
        helper.succeed();
    }

    /** Kies wird im Industrieofen zu Lava, die blaue Kabel und Eimer abholen. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void lavaFromGravel(GameTestHelper helper) {
        Machine furnace = place(helper, Kind.FURNACE, AT, 5);
        put(helper, furnace, Items.GRAVEL, 16);
        helper.succeedWhen(() -> {
            fill(furnace);
            FluidStack there = furnace.fluids().drain(new FluidStack(Fluids.LAVA, 1000), FluidAction.SIMULATE);
            helper.assertValueEqual(there.getAmount(), 1000, "Lava aus 16 Kies");
            ItemStack bucket = net.neoforged.neoforge.fluids.FluidUtil.tryFillContainer(new ItemStack(Items.BUCKET), furnace.fluids(), 1000, null, true).getResult();
            helper.assertTrue(bucket.is(Items.LAVA_BUCKET), "kein Lavaeimer: " + bucket);
        });
    }
}
