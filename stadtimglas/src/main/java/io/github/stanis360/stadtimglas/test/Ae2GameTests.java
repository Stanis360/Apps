package io.github.stanis360.stadtimglas.test;

import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.crafting.ICraftingSimulationRequester;
import appeng.api.networking.crafting.ICraftingSubmitResult;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.IPartItem;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.blockentity.networking.CableBusBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.helpers.patternprovider.PatternContainer;
import io.github.stanis360.stadtimglas.ModContent;
import io.github.stanis360.stadtimglas.StadtImGlas;
import io.github.stanis360.stadtimglas.block.CityBlockEntity;
import io.github.stanis360.stadtimglas.block.CityNetwork;
import io.github.stanis360.stadtimglas.craft.Order;
import io.github.stanis360.stadtimglas.craft.Stock;
import io.github.stanis360.stadtimglas.logic.BuildingType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Ein echtes ME-Netz mit Musterverteiler direkt an der Kuppel. Die Klasse wird nur angemeldet, wenn AE2 da ist, sonst
 * würde sie die Tests ohne AE2 zum Absturz bringen.
 */
public final class Ae2GameTests {
    private static final BlockPos CORE = new BlockPos(8, 2, 8);

    private Ae2GameTests() {}

    @GameTestGenerator
    public static Collection<TestFunction> networks() {
        List<TestFunction> tests = new ArrayList<>(List.of(
                test("cable_shares_the_storage", 6000, Ae2GameTests::cableSharesTheStorage),
                test("terminal_orders_from_the_city", 20000, Ae2GameTests::terminalOrdersFromTheCity),
                test("orders_never_circle", 1200, Ae2GameTests::ordersNeverCircle),
                test("networks_stay_apart", 1200, Ae2GameTests::networksStayApart),
                test("storage_bus_counts_once", 1200, Ae2GameTests::storageBusCountsOnce),
                test("building_uses_the_network", 1200, Ae2GameTests::buildingUsesTheNetwork)));
        Stream.of("ae2:pattern_provider", "extendedae:ex_pattern_provider")
                .filter(id -> BuiltInRegistries.BLOCK.containsKey(ResourceLocation.parse(id)))
                .map(id -> new TestFunction("ae2", "ae2_" + id.replace(':', '_'), StadtImGlas.ID + ":empty", 12000, 0, true,
                        helper -> cityWorksForTheNetwork(helper, id)))
                .forEach(tests::add);
        return tests;
    }

    private static TestFunction test(String name, int ticks, Consumer<GameTestHelper> body) {
        return new TestFunction("ae2", "ae2_" + name, StadtImGlas.ID + ":empty", ticks, 0, true, body);
    }

    /** Kabel an der Ostseite der Kuppel, dahinter Strom, Laufwerk und Crafting Storage. */
    private static IGrid network(GameTestHelper helper, BlockPos cable) {
        IGridNode node = ((CableBusBlockEntity) helper.getBlockEntity(cable)).getCableBus().getGridNode(Direction.EAST);
        check(node != null, "Kabel ist noch nicht bereit");
        return node.getGrid();
    }

    private static void cable(GameTestHelper helper, BlockPos at) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:fluix_glass_cable"));
        check(PartHelper.setPart(helper.getLevel(), helper.absolutePos(at), null, null, (IPartItem<?>) item) != null, "Kabel lässt sich nicht legen");
    }

    private static void base(GameTestHelper helper, BlockPos cable, boolean cpu) {
        cable(helper, cable);
        helper.setBlock(cable.offset(1, 0, 0), block("ae2:creative_energy_cell"));
        helper.setBlock(cable.offset(2, 0, 0), block("ae2:drive"));
        if (cpu) {
            helper.setBlock(cable.offset(1, 1, 0), block("ae2:64k_crafting_storage"));
        }
        DriveBlockEntity drive = helper.getBlockEntity(cable.offset(2, 0, 0));
        drive.getInternalInventory().addItems(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:item_storage_cell_64k"))));
    }

    private static void fill(IGrid grid, Item item, int count) {
        check(grid.getStorageService().getInventory().insert(AEItemKey.of(item), count, Actionable.MODULATE, IActionSource.empty()) == count, "Speicher nimmt nichts an");
    }

    private static long stored(IGrid grid, Item item) {
        return grid.getStorageService().getInventory().getAvailableStacks().get(AEItemKey.of(item));
    }

    private static void cableSharesTheStorage(GameTestHelper helper) {
        CityBlockEntity city = CityGameTests.newCity(helper, CORE);
        CityGameTests.feed(city);
        city.setPopulation(8);
        city.stock().insert(new ItemStack(Items.DIAMOND), 50, false);
        city.setOrder(0, new ItemStack(Items.CHEST));
        BlockPos cable = CORE.offset(2, 1, 0);
        base(helper, cable, true);
        int[] step = {0};
        CityBlockEntity[] now = {city};
        helper.succeedWhen(() -> {
            CityBlockEntity c = now[0];
            if (step[0] == 0) {
                check(c.networkStatus() == CityNetwork.Status.READY, "Kabel verbindet nicht: " + c.networkStatus());
                IGrid grid = network(helper, cable);
                check(stored(grid, Items.DIAMOND) == 50, "Das Netz sieht das Lager der Stadt nicht");
                check(grid.getStorageService().getInventory().extract(AEItemKey.of(Items.DIAMOND), 20, Actionable.MODULATE, IActionSource.empty()) == 20
                        && CityGameTests.count(c, Items.DIAMOND) == 30, "Aus der Stadt lässt sich nichts holen");
                fill(grid, Items.OAK_LOG, 100);
                step[0] = 1;
            }
            IGrid grid = step[0] > 100 ? null : network(helper, cable);
            if (step[0] == 1) {
                check(CityGameTests.count(c, Items.CHEST) == 16, "Kisten: " + CityGameTests.count(c, Items.CHEST) + " " + c.orders().getFirst().state);
                check(stored(grid, Items.CHEST) == 16, "Kisten im Terminal: " + stored(grid, Items.CHEST));
                long wood = (stored(grid, Items.OAK_LOG)) * 4 + stored(grid, Items.OAK_PLANKS) + 16 * 8;
                check(wood == 400, "Holz ist verschwunden oder entstanden: " + wood);
                // Im gemeinsamen Lager zählt es, egal wo die Kisten liegen.
                int moved = c.stock().take(stack -> stack.is(Items.CHEST), 16);
                fill(grid, Items.CHEST, moved);
                step[0] = 2;
                check(false, "weiter");
            }
            if (step[0] >= 2 && step[0] < 100) {
                step[0]++;
                check(stored(grid, Items.CHEST) <= 32, "Die Stadt baut ohne Ende: " + stored(grid, Items.CHEST));
                check(step[0] == 100, "warten");
                check(c.orders().getFirst().state == Order.State.DONE, "Kisten im Netz zählen nicht: " + c.orders().getFirst().state);
                // Abbauen und wieder hinstellen, das Kabel bleibt.
                var tag = c.saveWithoutMetadata(helper.getLevel().registryAccess());
                helper.getLevel().setBlock(helper.absolutePos(CORE), Blocks.AIR.defaultBlockState(), 3);
                check(stored(grid, Items.DIAMOND) == 0, "Eine abgebaute Stadt steht noch im Terminal");
                CityBlockEntity again = CityGameTests.newCity(helper, CORE);
                again.loadWithComponents(tag, helper.getLevel().registryAccess());
                now[0] = again;
                check(false, "weiter");
            }
            if (step[0] == 100) {
                check(c.networkStatus() == CityNetwork.Status.READY && stored(grid, Items.DIAMOND) == 30, "Nach dem Laden nicht wieder verbunden");
                helper.setBlock(cable, Blocks.AIR);
                step[0] = 101;
            }
            check(c.networkStatus() == CityNetwork.Status.NONE, "Ohne Kabel noch verbunden");
        });
    }

    private static void terminalOrdersFromTheCity(GameTestHelper helper) {
        CityBlockEntity city = CityGameTests.newCity(helper, CORE);
        city.setTier(2);
        CityGameTests.feed(city);
        city.stock().insert(new ItemStack(Items.COBBLESTONE), 200, false);
        city.stock().insert(new ItemStack(Items.COPPER_INGOT), 20, false);
        city.stock().insert(new ItemStack(Items.FURNACE), 4, false);
        helper.assertTrue(city.build(CityGameTests.lot(city), BuildingType.SMELTER, null), "Schmelzhütte lässt sich nicht bauen");
        city.setPopulation(12);
        city.setOrder(9, new ItemStack(Items.IRON_INGOT));
        city.setOrder(9, new ItemStack(Items.CHEST));
        for (int i = 0; i < 4; i++) {
            city.changeAmount(0, false);
            city.changeAmount(1, false);
        }
        BlockPos cable = CORE.offset(3, 0, 0);
        base(helper, cable, true);
        Item[] wanted = {ModContent.GEARBOX.get(), Items.CHEST, Items.IRON_INGOT};
        int[] amounts = {4, 12, 40};
        Future<?>[] plans = new Future<?>[3];
        boolean[] sent = new boolean[3];
        boolean[] filled = {false};
        helper.succeedWhen(() -> {
            IGrid grid = network(helper, cable);
            check(city.networkStatus() == CityNetwork.Status.READY, "Kabel verbindet nicht: " + city.networkStatus());
            check(!grid.getCraftingService().isCraftable(AEItemKey.of(ModContent.LENS.get())), "Linse gibt es erst ab Stufe 3");
            check(!grid.getCraftingService().isCraftable(AEItemKey.of(Items.PISTON)), "Kolben stehen nicht auf der Liste");
            if (!filled[0]) {
                fill(grid, Items.RAW_IRON, 200);
                fill(grid, Items.BIRCH_PLANKS, 200);
                fill(grid, Items.GOLD_INGOT, 4);
                fill(grid, Items.COPPER_INGOT, 20);
                fill(grid, Items.REDSTONE, 40);
                filled[0] = true;
            }
            for (int i = 0; i < 3; i++) {
                if (sent[i]) {
                    continue;
                }
                AEItemKey key = AEItemKey.of(wanted[i]);
                if (plans[i] == null) {
                    check(grid.getCraftingService().isCraftable(key), wanted[i] + " lässt sich nicht bestellen");
                    plans[i] = grid.getCraftingService().beginCraftingCalculation(helper.getLevel(), new Requester(grid.getPivot()), key, amounts[i], CalculationStrategy.REPORT_MISSING_ITEMS);
                }
                check(plans[i].isDone(), "Netz rechnet noch");
                ICraftingPlan plan = (ICraftingPlan) plans[i].resultNow();
                if (!grid.getCraftingService().submitJob(plan, null, null, false, IActionSource.empty()).successful()) {
                    plans[i] = null;
                    check(false, "Auftrag " + i + " wartet: " + plan.missingItems().keySet());
                }
                sent[i] = true;
                check(false, "weiter");
            }
            for (int i = 0; i < 3; i++) {
                check(stored(grid, wanted[i]) >= amounts[i], wanted[i] + ": " + stored(grid, wanted[i]) + " von " + amounts[i] + ", Arbeiten " + city.jobCount());
            }
            check(!grid.getCraftingService().isRequestingAny() && city.jobCount() == 0, "Es bleibt etwas liegen");
        });
    }

    /** Barren und Blöcke bestellen sich gegenseitig. Das darf nie endlos hin und her gehen. */
    private static void ordersNeverCircle(GameTestHelper helper) {
        CityBlockEntity city = CityGameTests.newCity(helper, CORE);
        CityGameTests.feed(city);
        city.setPopulation(8);
        city.setOrder(9, new ItemStack(Items.IRON_INGOT));
        city.setOrder(9, new ItemStack(Items.IRON_BLOCK));
        BlockPos cable = CORE.offset(2, 0, 0);
        base(helper, cable, false);
        long[] quiet = {0, -1};
        helper.succeedWhen(() -> {
            check(city.networkStatus() == CityNetwork.Status.NO_CPU, "Zustand: " + city.networkStatus());
            IGrid grid = network(helper, cable);
            if (quiet[1] < 0) {
                fill(grid, Items.IRON_INGOT, 100);
                quiet[1] = 0;
            }
            long blocks = stored(grid, Items.IRON_BLOCK);
            check(blocks * 9 + stored(grid, Items.IRON_INGOT) + hidden(city) == 100, "Eisen stimmt nicht: " + blocks + " Blöcke, " + stored(grid, Items.IRON_INGOT) + " Barren");
            quiet[0] = blocks == quiet[1] ? quiet[0] + 1 : 0;
            quiet[1] = blocks;
            check(blocks > 0 && quiet[0] > 300, "Noch in Bewegung, Blöcke: " + blocks);
        });
    }

    /** Eisen, das die Stadt gerade verarbeitet und dem Netz darum nicht zeigt. */
    private static long hidden(CityBlockEntity city) {
        long sum = 0;
        for (int i = 0; i < Stock.SLOTS; i++) {
            int kept = city.stock().count(i) - (city.stock().count(i) > 0 ? city.free(i) : 0);
            sum += (long) kept * (city.stock().kind(i).is(Items.IRON_BLOCK) ? 9 : 1);
        }
        return sum;
    }

    private static void networksStayApart(GameTestHelper helper) {
        CityBlockEntity city = CityGameTests.newCity(helper, CORE);
        BlockPos east = CORE.offset(2, 0, 0);
        BlockPos second = CORE.offset(2, 1, 1);
        base(helper, east, false);
        cable(helper, second);
        cable(helper, CORE.offset(-2, 0, 0));
        helper.setBlock(CORE.offset(-3, 0, 0), block("ae2:creative_energy_cell"));
        helper.runAfterDelay(300, () -> {
            check(city.networkStatus() == CityNetwork.Status.NO_CPU, "Kein Netz gewählt: " + city.networkStatus());
            IGrid a = network(helper, east);
            IGrid b = ((CableBusBlockEntity) helper.getBlockEntity(CORE.offset(-2, 0, 0))).getCableBus().getGridNode(Direction.WEST).getGrid();
            check(a != b, "Die Kuppel hat zwei Netze verbunden");
            check(a.getMachines(CityBlockEntity.class).size() + b.getMachines(CityBlockEntity.class).size() == 1, "Stadt hängt nicht an genau einem Netz");
            helper.succeed();
        });
    }

    private static void storageBusCountsOnce(GameTestHelper helper) {
        CityBlockEntity city = CityGameTests.newCity(helper, CORE);
        city.stock().insert(new ItemStack(Items.CHEST), 40, false);
        city.stock().insert(new ItemStack(Items.DIAMOND), 10, false);
        city.setOrder(0, new ItemStack(Items.CHEST));
        BlockPos cable = CORE.offset(2, 0, 0);
        base(helper, cable, false);
        cable(helper, cable.offset(0, 1, 0));
        Item bus = BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:storage_bus"));
        PartHelper.setPart(helper.getLevel(), helper.absolutePos(cable.offset(0, 1, 0)), Direction.WEST, null, (IPartItem<?>) bus);
        helper.runAfterDelay(300, () -> {
            IGrid grid = network(helper, cable);
            check(stored(grid, Items.CHEST) == 40 && stored(grid, Items.DIAMOND) == 10, "Kisten " + stored(grid, Items.CHEST) + ", Diamanten " + stored(grid, Items.DIAMOND));
            check(city.orders().getFirst().network == 0, "Die Stadt zählt sich doppelt: " + city.orders().getFirst().network);
            helper.succeed();
        });
    }

    private static void buildingUsesTheNetwork(GameTestHelper helper) {
        CityBlockEntity city = CityGameTests.newCity(helper, CORE);
        city.setOrder(0, new ItemStack(Items.DIAMOND_BLOCK));
        BlockPos cable = CORE.offset(2, 0, 0);
        base(helper, cable, false);
        boolean[] done = new boolean[2];
        helper.succeedWhen(() -> {
            check(city.networkStatus() == CityNetwork.Status.NO_CPU, "Kein Netz");
            IGrid grid = network(helper, cable);
            if (!done[0]) {
                fill(grid, Items.OAK_PLANKS, 10);
                fill(grid, Items.BIRCH_PLANKS, 10);
                fill(grid, Items.COBBLESTONE, 7);
                done[0] = true;
            }
            check(city.networkGoods().size() == 3, "Stadt kennt das Netz nicht");
            if (!done[1]) {
                check(!city.build(CityGameTests.lot(city), BuildingType.HOME, null), "Haus ohne genug Stein");
                check(stored(grid, Items.OAK_PLANKS) + stored(grid, Items.BIRCH_PLANKS) == 20 && stored(grid, Items.COBBLESTONE) == 7, "Fehlversuch kostet Material");
                city.stock().insert(new ItemStack(Items.COBBLESTONE), 1, false);
                check(city.build(CityGameTests.lot(city), BuildingType.HOME, null), "Haus lässt sich nicht bauen");
                done[1] = true;
            }
            check(stored(grid, Items.OAK_PLANKS) + stored(grid, Items.BIRCH_PLANKS) == 8 && stored(grid, Items.COBBLESTONE) == 0, "Falscher Preis");
        });
    }

    private record Requester(IGridNode node) implements ICraftingSimulationRequester {
        @Override
        public IActionSource getActionSource() {
            return IActionSource.empty();
        }

        @Override
        public IGridNode getGridNode() {
            return node;
        }
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
    }

    private static GenericStack stack(Item item, int count) {
        return new GenericStack(AEItemKey.of(item), count);
    }

    private static void cityWorksForTheNetwork(GameTestHelper helper, String providerId) {
        CityBlockEntity city = CityGameTests.newCity(helper, CORE);
        city.setTier(2);
        CityGameTests.feed(city);
        city.stock().insert(new ItemStack(Items.COBBLESTONE), 200, false);
        city.stock().insert(new ItemStack(Items.COPPER_INGOT), 20, false);
        city.stock().insert(new ItemStack(Items.FURNACE), 4, false);
        helper.assertTrue(city.build(CityGameTests.lot(city), BuildingType.SMELTER, null), "Schmelzhütte lässt sich nicht bauen");
        city.setPopulation(12);
        int cobble = CityGameTests.count(city, Items.COBBLESTONE);

        BlockPos provider = CORE.offset(2, 0, 0);
        helper.setBlock(provider, block(providerId));
        helper.setBlock(provider.offset(1, 0, 0), block("ae2:creative_energy_cell"));
        helper.setBlock(provider.offset(2, 0, 0), block("ae2:drive"));
        helper.setBlock(provider.offset(1, 1, 0), block("ae2:64k_crafting_storage"));
        DriveBlockEntity drive = helper.getBlockEntity(provider.offset(2, 0, 0));
        drive.getInternalInventory().addItems(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:item_storage_cell_64k"))));

        PatternContainer container = (PatternContainer) helper.getLevel().getBlockEntity(helper.absolutePos(provider));
        ItemStack planks = new ItemStack(Items.OAK_PLANKS);
        @SuppressWarnings("unchecked")
        RecipeHolder<CraftingRecipe> chest = (RecipeHolder<CraftingRecipe>) helper.getLevel().getRecipeManager()
                .byKey(ResourceLocation.withDefaultNamespace("chest")).orElseThrow();
        container.getTerminalPatternInventory().addItems(PatternDetailsHelper.encodeCraftingPattern(chest,
                new ItemStack[] {planks, planks, planks, planks, ItemStack.EMPTY, planks, planks, planks, planks}, new ItemStack(Items.CHEST), false, false));
        container.getTerminalPatternInventory().addItems(PatternDetailsHelper.encodeProcessingPattern(
                List.of(stack(Items.RAW_IRON, 8)), List.of(stack(Items.IRON_INGOT, 8))));
        container.getTerminalPatternInventory().addItems(PatternDetailsHelper.encodeProcessingPattern(
                List.of(stack(Items.IRON_INGOT, 4), stack(Items.COPPER_INGOT, 4), stack(Items.GOLD_INGOT, 1), stack(Items.REDSTONE, 4)),
                List.of(stack(ModContent.GEARBOX.get(), 2))));

        Future<?>[] plans = new Future<?>[2];
        boolean[] sent = new boolean[2];
        Item[] wanted = {Items.CHEST, ModContent.GEARBOX.get()};
        int[] amounts = {8, 4};
        helper.succeedWhen(() -> {
            IGrid grid = container.getGrid();
            check(grid != null && grid.getEnergyService().isNetworkPowered() && !grid.getCraftingService().getCpus().isEmpty(), "Netz startet nicht");
            for (int i = 0; i < 2; i++) {
                if (sent[i]) {
                    continue;
                }
                if (plans[i] == null) {
                    check(grid.getCraftingService().isCraftable(AEItemKey.of(wanted[i])), "Muster " + i + " ist im Netz nicht bekannt");
                    if (i == 0) {
                        for (GenericStack given : List.of(stack(Items.OAK_PLANKS, 64), stack(Items.RAW_IRON, 8), stack(Items.COPPER_INGOT, 8),
                                stack(Items.GOLD_INGOT, 2), stack(Items.REDSTONE, 8))) {
                            check(grid.getStorageService().getInventory().insert(given.what(), given.amount(), Actionable.MODULATE, IActionSource.empty())
                                    == given.amount(), "Speicher nimmt nichts an");
                        }
                    }
                    plans[i] = grid.getCraftingService().beginCraftingCalculation(helper.getLevel(), new Requester(grid.getPivot()),
                            AEItemKey.of(wanted[i]), amounts[i], CalculationStrategy.REPORT_MISSING_ITEMS);
                }
                check(plans[i].isDone(), "Netz rechnet noch");
                ICraftingSubmitResult result = grid.getCraftingService().submitJob((ICraftingPlan) plans[i].resultNow(), null, null, false, IActionSource.empty());
                check(result.successful(), "Auftrag " + i + " abgelehnt: " + result.errorCode() + " " + ((ICraftingPlan) plans[i].resultNow()).missingItems().keySet());
                sent[i] = true;
            }
            for (int i = 0; i < 2; i++) {
                long have = grid.getStorageService().getInventory().getAvailableStacks().get(AEItemKey.of(wanted[i]));
                check(have == amounts[i], wanted[i] + ": " + have + " von " + amounts[i]);
            }
            check(!grid.getCraftingService().isRequestingAny(), "Netz wartet noch auf etwas");
            check(CityGameTests.count(city, Items.COBBLESTONE) == cobble && CityGameTests.count(city, Items.CHEST) == 0, "Netz und Lager sind durcheinander");
            check(city.jobCount() == 0, "Es bleibt etwas liegen");
        });
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
