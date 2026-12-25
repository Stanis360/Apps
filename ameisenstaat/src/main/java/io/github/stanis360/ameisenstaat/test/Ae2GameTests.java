package io.github.stanis360.ameisenstaat.test;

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
import io.github.stanis360.ameisenstaat.Ameisenstaat;
import io.github.stanis360.ameisenstaat.block.Depot;
import io.github.stanis360.ameisenstaat.block.NestBlockEntity;
import io.github.stanis360.ameisenstaat.logic.Chamber;
import io.github.stanis360.ameisenstaat.net.NestAction;
import io.github.stanis360.ameisenstaat.net.NestAction.Op;
import java.util.ArrayList;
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
 * Ein echtes ME-Netz mit Musterverteiler direkt am Ameisenglas. Die Klasse wird nur angemeldet, wenn AE2 da ist, sonst
 * würde sie die Tests ohne AE2 zum Absturz bringen.
 */
public final class Ae2GameTests {
    /** Neben der rechten unteren Ecke der Testwand. */
    private static final BlockPos BESIDE = new BlockPos(11, 2, 8);

    private Ae2GameTests() {}

    @GameTestGenerator
    public static Collection<TestFunction> networks() {
        List<TestFunction> tests = new ArrayList<>(Stream.of("ae2:pattern_provider", "extendedae:ex_pattern_provider")
                .filter(id -> BuiltInRegistries.BLOCK.containsKey(ResourceLocation.parse(id)))
                .map(id -> new TestFunction("ae2", "ae2_" + id.replace(':', '_'), Ameisenstaat.ID + ":empty", 12000, 0, true,
                        helper -> antsWorkForTheNetwork(helper, id)))
                .toList());
        tests.add(new TestFunction("ae2", "ae2_interface", Ameisenstaat.ID + ":empty", 12000, 0, true, Ae2GameTests::antsUseTheNetworkAsAChest));
        return tests;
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

    /** Baut ein Netz, dessen erster Block an der Wand hängt. Rückgabe ist das Laufwerk. */
    private static void network(GameTestHelper helper, String first) {
        helper.setBlock(BESIDE, block(first));
        helper.setBlock(BESIDE.east(), block("ae2:creative_energy_cell"));
        helper.setBlock(BESIDE.east(2), block("ae2:drive"));
        helper.setBlock(BESIDE.east().above(), block("ae2:64k_crafting_storage"));
        DriveBlockEntity drive = helper.getBlockEntity(BESIDE.east(2));
        drive.getInternalInventory().addItems(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:item_storage_cell_64k"))));
    }

    private static void store(IGrid grid, Item item, int count) {
        check(grid.getStorageService().getInventory().insert(AEItemKey.of(item), count, Actionable.MODULATE, IActionSource.empty()) == count, "Speicher nimmt nichts an");
    }

    private static long stored(IGrid grid, Item item) {
        return grid.getStorageService().getInventory().getAvailableStacks().get(AEItemKey.of(item));
    }

    private static void antsWorkForTheNetwork(GameTestHelper helper, String providerId) {
        NestBlockEntity nest = AntGameTests.colony(helper, 2, 40, 1, 0, Chamber.SMELT, -1, 0, Chamber.CRAFT);
        network(helper, providerId);
        PatternContainer container = (PatternContainer) helper.getLevel().getBlockEntity(helper.absolutePos(BESIDE));
        ItemStack planks = new ItemStack(Items.OAK_PLANKS);
        @SuppressWarnings("unchecked")
        RecipeHolder<CraftingRecipe> chest = (RecipeHolder<CraftingRecipe>) helper.getLevel().getRecipeManager()
                .byKey(ResourceLocation.withDefaultNamespace("chest")).orElseThrow();
        container.getTerminalPatternInventory().addItems(PatternDetailsHelper.encodeCraftingPattern(chest,
                new ItemStack[] {planks, planks, planks, planks, ItemStack.EMPTY, planks, planks, planks, planks}, new ItemStack(Items.CHEST), false, false));
        container.getTerminalPatternInventory().addItems(PatternDetailsHelper.encodeProcessingPattern(
                List.of(stack(Items.RAW_IRON, 8)), List.of(stack(Items.IRON_INGOT, 8))));

        Future<?>[] plans = new Future<?>[2];
        boolean[] sent = new boolean[2];
        Item[] wanted = {Items.CHEST, Items.IRON_INGOT};
        int[] amounts = {8, 32};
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
                        store(grid, Items.OAK_PLANKS, 64);
                        store(grid, Items.RAW_IRON, 32);
                    }
                    plans[i] = grid.getCraftingService().beginCraftingCalculation(helper.getLevel(), new Requester(grid.getPivot()),
                            AEItemKey.of(wanted[i]), amounts[i], CalculationStrategy.REPORT_MISSING_ITEMS);
                }
                check(plans[i].isDone(), "Netz rechnet noch");
                ICraftingSubmitResult result = grid.getCraftingService().submitJob((ICraftingPlan) plans[i].resultNow(), null, null, false, IActionSource.empty());
                check(result.successful() || i == 1, "Auftrag " + i + " abgelehnt: " + result.errorCode());
                check(result.successful(), "Der Rechner ist noch beschäftigt");
                sent[i] = true;
            }
            for (int i = 0; i < 2; i++) {
                check(stored(grid, wanted[i]) == amounts[i], wanted[i] + ": " + stored(grid, wanted[i]) + " von " + amounts[i]);
            }
            check(!grid.getCraftingService().isRequestingAny(), "Netz wartet noch auf etwas");
            check(nest.jobs().isEmpty(), "Es bleibt etwas liegen");
        });
    }

    /** Eine ME-Schnittstelle am Glas ist eine Kiste mit dem ganzen Netz darin. */
    private static void antsUseTheNetworkAsAChest(GameTestHelper helper) {
        NestBlockEntity nest = AntGameTests.colony(helper, 2, 40, 1, 0, Chamber.SMELT);
        network(helper, "ae2:interface");
        DriveBlockEntity drive = helper.getBlockEntity(BESIDE.east(2));
        boolean[] filled = new boolean[1];
        helper.succeedWhen(() -> {
            IGrid grid = drive.getMainNode().getGrid();
            check(grid != null && grid.getEnergyService().isNetworkPowered(), "Netz startet nicht");
            if (!filled[0]) {
                store(grid, Items.RAW_IRON, 200);
                filled[0] = true;
            }
            check(nest.depots().size() == 1, "Angeschlossen: " + nest.depots().size());
            if (nest.depots().iterator().next().mode() != Depot.Mode.BOTH) {
                nest.act(helper.makeMockPlayer(net.minecraft.world.level.GameType.CREATIVE),
                        new NestAction(0, Op.DEPOT_MODE, helper.absolutePos(BESIDE).asLong(), Depot.Mode.BOTH.ordinal(), ItemStack.EMPTY));
            }
            check(stored(grid, Items.IRON_INGOT) == 200 && stored(grid, Items.RAW_IRON) == 0, "Im Netz: " + stored(grid, Items.IRON_INGOT));
        });
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
