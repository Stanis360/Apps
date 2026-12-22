package io.github.stanis360.miniplanet.test;

import io.github.stanis360.miniplanet.MiniPlanet;
import io.github.stanis360.miniplanet.ModContent;
import io.github.stanis360.miniplanet.block.AnchorBlockEntity;
import io.github.stanis360.miniplanet.block.LaserTier;
import io.github.stanis360.miniplanet.data.PlanetOres;
import io.github.stanis360.miniplanet.item.UpgradeType;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(MiniPlanet.ID)
@PrefixGameTestTemplate(false)
public final class PlanetGameTests {
    private static final BlockPos ANCHOR = new BlockPos(8, 1, 8);

    private PlanetGameTests() {}

    private static AnchorBlockEntity placeAnchor(GameTestHelper helper, int coreTier) {
        helper.setBlock(ANCHOR, ModContent.ANCHOR.get());
        AnchorBlockEntity anchor = helper.getBlockEntity(ANCHOR);
        if (coreTier > 1) {
            anchor.items().setStackInSlot(AnchorBlockEntity.FIRST_UPGRADE_SLOT, ModContent.CORES.get(coreTier - 2).toStack());
        }
        return anchor;
    }

    private static int planetBlocks(GameTestHelper helper) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(0, 6, 0, 16, 22, 16)) {
            if (!helper.getBlockState(pos).isAir()) {
                count++;
            }
        }
        return count;
    }

    @GameTest(template = "empty", timeoutTicks = 700)
    public static void startPlanetGrowsWithoutFuel(GameTestHelper helper) {
        AnchorBlockEntity anchor = placeAnchor(helper, 1);
        anchor.items().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        helper.runAfterDelay(620, () -> {
            int blocks = planetBlocks(helper);
            helper.assertTrue(blocks >= 19 && blocks <= 22, "20 Blöcke in 600 Ticks erwartet, waren " + blocks);
            helper.assertTrue(anchor.mass() == 64 - 2 * blocks, "Masse passt nicht: " + anchor.mass());
            helper.assertBlockPresent(ModContent.PLANET_CORE.get(), ANCHOR.above(13));
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void heatNeedsFuel(GameTestHelper helper) {
        AnchorBlockEntity anchor = placeAnchor(helper, 5);
        anchor.setSettings(80, 80);
        anchor.items().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(planetBlocks(helper) == 0, "Ohne Energie darf nichts wachsen");
            helper.assertTrue(anchor.status() == AnchorBlockEntity.Status.NO_ENERGY, "Status: " + anchor.status());
            anchor.items().setStackInSlot(AnchorBlockEntity.FUEL_SLOT, new ItemStack(Items.LAVA_BUCKET));
            helper.runAfterDelay(20, () -> {
                helper.assertTrue(planetBlocks(helper) > 5, "Mit Lava muss der Planet wachsen");
                helper.assertTrue(anchor.items().getStackInSlot(AnchorBlockEntity.FUEL_SLOT).is(Items.BUCKET), "Eimer fehlt");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 2400)
    public static void laserFillsChestAndPlanetSurvives(GameTestHelper helper) {
        AnchorBlockEntity anchor = placeAnchor(helper, 5);
        anchor.items().setStackInSlot(AnchorBlockEntity.FIRST_UPGRADE_SLOT + UpgradeType.GROWTH.ordinal(), ModContent.GROWTH.toStack(8));
        anchor.addMass(50_000);
        anchor.energyInput().receiveEnergy(2_000_000, false);
        BlockPos laser = new BlockPos(2, 1, 2);
        helper.setBlock(laser.west(), Blocks.CHEST);
        helper.runAfterDelay(1250, () -> {
            int grown = planetBlocks(helper);
            helper.assertTrue(grown == anchor.cellCount(), "Planet nicht voll: " + grown + "/" + anchor.cellCount());
            helper.assertTrue(anchor.status() == AnchorBlockEntity.Status.COMPLETE, "Status: " + anchor.status());
            helper.setBlock(laser, ModContent.LASERS.get(LaserTier.MK3).get());
            helper.runAfterDelay(600, () -> {
                ChestBlockEntity chest = helper.getBlockEntity(laser.west());
                int items = 0;
                for (int i = 0; i < chest.getContainerSize(); i++) {
                    items += chest.getItem(i).getCount();
                }
                helper.assertTrue(items > 100, "Zu wenig Beute: " + items);
                helper.assertTrue(planetBlocks(helper) > anchor.cellCount() * 0.8, "Planet schrumpft trotz Wachstum");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty")
    public static void playerBlocksInsideThePlanetAreSafe(GameTestHelper helper) {
        AnchorBlockEntity anchor = placeAnchor(helper, 1);
        BlockPos own = ANCHOR.above(13).east(3);
        helper.setBlock(own, Blocks.GOLD_BLOCK);
        for (int i = 0; i < 200; i++) {
            helper.assertTrue(anchor.findHarvestTarget(helper.getLevel()) == null, "Laser zielt auf Spielerblock");
        }
        helper.assertBlockPresent(Blocks.GOLD_BLOCK, own);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void settingsDecideWhichOreGrows(GameTestHelper helper) {
        assertMostCommon(helper, 1, 10, 10, Blocks.COAL_ORE);
        assertMostCommon(helper, 1, 35, 26, Blocks.IRON_ORE);
        assertMostCommon(helper, 1, 84, 20, Blocks.NETHER_QUARTZ_ORE);
        assertMostCommon(helper, 2, 52, 92, Blocks.DIAMOND_ORE);
        helper.succeed();
    }

    private static void assertMostCommon(GameTestHelper helper, int tier, int heat, int pressure, Block expected) {
        Block first = PlanetOres.INSTANCE.preview(tier, 0, heat, pressure, 1, 1).getFirst().block();
        helper.assertTrue(first == expected, "Bei " + heat + "/" + pressure + " kam " + first);
    }

    @GameTest(template = "empty")
    public static void everyItemHasARecipe(GameTestHelper helper) {
        long recipes = helper.getLevel().getRecipeManager().getRecipes().stream()
                .map(RecipeHolder::id).filter(id -> id.getNamespace().equals(MiniPlanet.ID)).count();
        helper.assertTrue(recipes == 14, "14 Rezepte erwartet, geladen: " + recipes);
        helper.succeed();
    }
}
