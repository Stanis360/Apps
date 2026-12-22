package io.github.stanis360.sturmzucht.test;

import io.github.stanis360.sturmzucht.ModContent;
import io.github.stanis360.sturmzucht.Sturmzucht;
import io.github.stanis360.sturmzucht.block.KettleBlockEntity;
import io.github.stanis360.sturmzucht.block.MastBlockEntity;
import io.github.stanis360.sturmzucht.block.MastTier;
import io.github.stanis360.sturmzucht.item.UpgradeType;
import io.github.stanis360.sturmzucht.logic.StormMath;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts.
 * Jeder Test hat seine eigene Gruppe und räumt auf, weil Kessel sonst die Masten des Nachbartests finden.
 */
@GameTestHolder(Sturmzucht.ID)
@PrefixGameTestTemplate(false)
public final class StormGameTests {
    private static final BlockPos KETTLE = new BlockPos(8, 2, 8);

    private StormGameTests() {}

    private static KettleBlockEntity placeKettle(GameTestHelper helper, int tier) {
        helper.setBlock(KETTLE, ModContent.KETTLE.get());
        KettleBlockEntity kettle = helper.getBlockEntity(KETTLE);
        if (tier > 1) {
            kettle.items().setStackInSlot(KettleBlockEntity.FIRST_UPGRADE_SLOT, ModContent.HEARTS.get(tier - 2).toStack());
        }
        return kettle;
    }

    private static void finish(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 16, 2, 16)) {
            if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.setBlock(pos, Blocks.AIR);
            }
        }
        helper.succeed();
    }

    private static void supply(KettleBlockEntity kettle) {
        kettle.waterInput().fill(new FluidStack(Fluids.WATER, 1_000_000), IFluidHandler.FluidAction.EXECUTE);
        kettle.items().setStackInSlot(KettleBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL_BLOCK, 64));
    }

    private static void placeMasts(GameTestHelper helper, MastTier tier, int count) {
        for (int i = 0; i < count; i++) {
            helper.setBlock(new BlockPos(1 + i * 2, 1, 1), ModContent.MASTS.get(tier).get());
        }
    }

    @GameTest(batch = "1", template = "empty", timeoutTicks = 500)
    public static void bucketAndLavaStartACloud(GameTestHelper helper) {
        helper.setBlock(KETTLE.below(), Blocks.MAGMA_BLOCK);
        KettleBlockEntity kettle = placeKettle(helper, 1);
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(kettle.size() == 0, "Ohne Wasser darf nichts wachsen");
            helper.assertTrue(kettle.status() == KettleBlockEntity.Status.NO_WATER, "Status: " + kettle.status());
            kettle.items().setStackInSlot(KettleBlockEntity.WATER_SLOT, new ItemStack(Items.WATER_BUCKET));
        });
        helper.runAfterDelay(420, () -> {
            helper.assertTrue(Math.abs(kettle.size() - 2) < 0.05, "Größe 2 nach 400 Ticks erwartet, war " + kettle.size());
            helper.assertTrue(kettle.items().getStackInSlot(KettleBlockEntity.WATER_SLOT).is(Items.BUCKET), "Eimer fehlt");
            helper.assertTrue(kettle.water() > 960 && kettle.water() < 985, "Wasser: " + kettle.water());
            finish(helper);
        });
    }

    @GameTest(batch = "2", template = "empty", timeoutTicks = 200)
    public static void stormShrinksWithoutHeat(GameTestHelper helper) {
        KettleBlockEntity kettle = placeKettle(helper, 1);
        kettle.waterInput().fill(new FluidStack(Fluids.WATER, 4000), IFluidHandler.FluidAction.EXECUTE);
        kettle.setSize(10);
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(kettle.status() == KettleBlockEntity.Status.NO_HEAT, "Status: " + kettle.status());
            helper.assertTrue(kettle.size() < 9.2 && kettle.size() > 8.8, "Größe: " + kettle.size());
            helper.assertTrue(kettle.water() == 4000, "Wasser darf ohne Wärme nicht sinken: " + kettle.water());
            finish(helper);
        });
    }

    /** Der Strom im Spiel muss zur Formel passen und an jedem Mast herauskommen. */
    @GameTest(batch = "3", template = "empty", timeoutTicks = 1100)
    public static void mastsDeliverTheComputedPower(GameTestHelper helper) {
        KettleBlockEntity kettle = placeKettle(helper, 2);
        supply(kettle);
        kettle.items().setStackInSlot(KettleBlockEntity.DUST_SLOT, new ItemStack(Items.REDSTONE, 64));
        kettle.setSettings(40, 40);
        kettle.setSize(40);
        placeMasts(helper, MastTier.MK1, 6);
        helper.runAfterDelay(20, () -> {
            kettle.energyOutput().extractEnergy(Integer.MAX_VALUE, false);
            helper.runAfterDelay(1000, () -> {
                double expected = StormMath.energyPerTick(40, 2, 0, 0) * 1000;
                double ratio = kettle.energy() / expected;
                helper.assertTrue(ratio > 0.97 && ratio < 1.03, "Strom " + kettle.energy() + " statt " + expected);
                helper.assertTrue(kettle.caughtPercent() == 100, "Gefangen: " + kettle.caughtPercent());
                IEnergyStorage mast = helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK,
                        helper.absolutePos(new BlockPos(1, 1, 1)), null);
                helper.assertTrue(mast != null && mast.extractEnergy(1000, false) == 1000, "Mast gibt keinen Strom");
                finish(helper);
            });
        });
    }

    @GameTest(batch = "4", template = "empty", timeoutTicks = 700)
    public static void tooFewMastsLoseStrikesButNoBlocks(GameTestHelper helper) {
        KettleBlockEntity kettle = placeKettle(helper, 5);
        supply(kettle);
        kettle.setSettings(100, 100);
        kettle.setSize(100);
        for (BlockPos pos : BlockPos.betweenClosed(2, 1, 2, 14, 1, 14)) {
            helper.setBlock(pos, Blocks.OAK_PLANKS);
        }
        helper.setBlock(new BlockPos(1, 1, 1), ModContent.MASTS.get(MastTier.MK4).get());
        helper.runAfterDelay(600, () -> {
            helper.assertTrue(kettle.status() == KettleBlockEntity.Status.STRAY, "Status: " + kettle.status());
            helper.assertTrue(kettle.caughtPercent() > 40 && kettle.caughtPercent() < 60, "Gefangen: " + kettle.caughtPercent());
            for (BlockPos pos : BlockPos.betweenClosed(2, 1, 2, 14, 1, 14)) {
                helper.assertBlockPresent(Blocks.OAK_PLANKS, pos);
            }
            finish(helper);
        });
    }

    @GameTest(batch = "5", template = "empty", timeoutTicks = 400)
    public static void weakMastCapsTheStrike(GameTestHelper helper) {
        KettleBlockEntity kettle = placeKettle(helper, 5);
        supply(kettle);
        kettle.setSettings(100, 100);
        kettle.setSize(100);
        placeMasts(helper, MastTier.MK1, 8);
        helper.runAfterDelay(300, () -> {
            helper.assertTrue(kettle.status() == KettleBlockEntity.Status.WEAK_MAST, "Status: " + kettle.status());
            helper.assertTrue(kettle.output() <= 20_000 * 4 / 20 + 200, "Strom über der Grenze: " + kettle.output());
            finish(helper);
        });
    }

    @GameTest(batch = "6", template = "empty", timeoutTicks = 300)
    public static void coilHeatsWithOwnPower(GameTestHelper helper) {
        KettleBlockEntity kettle = placeKettle(helper, 2);
        kettle.waterInput().fill(new FluidStack(Fluids.WATER, 16_000), IFluidHandler.FluidAction.EXECUTE);
        kettle.items().setStackInSlot(KettleBlockEntity.FIRST_UPGRADE_SLOT + UpgradeType.COIL.ordinal(), ModContent.COIL.toStack());
        kettle.items().setStackInSlot(KettleBlockEntity.FUEL_SLOT, new ItemStack(Items.STICK));
        kettle.setSettings(40, 40);
        kettle.setSize(39);
        placeMasts(helper, MastTier.MK1, 6);
        helper.runAfterDelay(290, () -> {
            helper.assertTrue(kettle.warmth() < 2 && kettle.size() > 39.5, "Größe " + kettle.size() + ", Wärme " + kettle.warmth());
            finish(helper);
        });
    }

    @GameTest(batch = "7", template = "empty", timeoutTicks = 200)
    public static void stormSurvivesSaving(GameTestHelper helper) {
        KettleBlockEntity kettle = placeKettle(helper, 3);
        supply(kettle);
        kettle.setSettings(70, 30);
        kettle.setSize(33);
        var registries = helper.getLevel().registryAccess();
        var tag = kettle.saveWithFullMetadata(registries);
        KettleBlockEntity loaded = (KettleBlockEntity) BlockEntity.loadStatic(kettle.getBlockPos(), kettle.getBlockState(), tag, registries);
        helper.assertTrue(loaded != null && loaded.size() == 33 && loaded.waterSetting() == 70 && loaded.heatSetting() == 30
                && loaded.tier() == 3 && loaded.water() == 36_000 && loaded.waterCapacity() == 36_000, "Werte gingen beim Speichern verloren");
        finish(helper);
    }

    @GameTest(batch = "8", template = "empty")
    public static void mastBelongsToOneKettle(GameTestHelper helper) {
        KettleBlockEntity first = placeKettle(helper, 1);
        BlockPos other = KETTLE.east(4);
        placeMasts(helper, MastTier.MK1, 2);
        helper.runAfterDelay(20, () -> {
            helper.setBlock(other, ModContent.KETTLE.get());
            helper.runAfterDelay(60, () -> {
                KettleBlockEntity second = helper.getBlockEntity(other);
                helper.assertTrue(first.mastCount() == 2 && second.mastCount() == 0,
                        "Masten: " + first.mastCount() + " und " + second.mastCount());
                MastBlockEntity mast = helper.getBlockEntity(new BlockPos(1, 1, 1));
                helper.assertTrue(mast.caught() == 0, "Ohne Sturm darf es nicht blitzen");
                finish(helper);
            });
        });
    }

    @GameTest(batch = "9", template = "empty")
    public static void recipesAndDustsLoad(GameTestHelper helper) {
        long recipes = helper.getLevel().getRecipeManager().getRecipes().stream()
                .map(RecipeHolder::id).filter(id -> id.getNamespace().equals(Sturmzucht.ID)).count();
        helper.assertTrue(recipes == 13, "13 Rezepte erwartet, geladen: " + recipes);
        assertDust(helper, new ItemStack(Items.SAND), 1);
        assertDust(helper, new ItemStack(Items.REDSTONE), 2);
        assertDust(helper, new ItemStack(Items.QUARTZ), 3);
        assertDust(helper, new ItemStack(Items.DIAMOND), 4);
        assertDust(helper, new ItemStack(Items.NETHER_STAR), 5);
        assertDust(helper, new ItemStack(Items.STICK), 0);
        finish(helper);
    }

    private static void assertDust(GameTestHelper helper, ItemStack stack, int tier) {
        helper.assertTrue(ModContent.dustTier(stack) == tier, stack + " hat Stufe " + ModContent.dustTier(stack));
    }
}
