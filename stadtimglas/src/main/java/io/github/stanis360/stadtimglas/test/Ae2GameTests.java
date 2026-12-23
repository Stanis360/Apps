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
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.helpers.patternprovider.PatternContainer;
import io.github.stanis360.stadtimglas.ModContent;
import io.github.stanis360.stadtimglas.StadtImGlas;
import io.github.stanis360.stadtimglas.block.CityBlockEntity;
import io.github.stanis360.stadtimglas.logic.BuildingType;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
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

/**
 * Ein echtes ME-Netz mit Musterverteiler direkt an der Kuppel. Die Klasse wird nur angemeldet, wenn AE2 da ist, sonst
 * würde sie die Tests ohne AE2 zum Absturz bringen.
 */
public final class Ae2GameTests {
    private static final BlockPos CORE = new BlockPos(8, 2, 8);

    private Ae2GameTests() {}

    @GameTestGenerator
    public static Collection<TestFunction> networks() {
        return Stream.of("ae2:pattern_provider", "extendedae:ex_pattern_provider")
                .filter(id -> BuiltInRegistries.BLOCK.containsKey(ResourceLocation.parse(id)))
                .map(id -> new TestFunction("ae2", "ae2_" + id.replace(':', '_'), StadtImGlas.ID + ":empty", 12000, 0, true,
                        helper -> cityWorksForTheNetwork(helper, id)))
                .toList();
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
