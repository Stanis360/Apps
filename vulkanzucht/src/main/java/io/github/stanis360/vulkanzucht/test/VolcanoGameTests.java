package io.github.stanis360.vulkanzucht.test;

import io.github.stanis360.vulkanzucht.ModContent;
import io.github.stanis360.vulkanzucht.Vulkanzucht;
import io.github.stanis360.vulkanzucht.block.CoreBlockEntity;
import io.github.stanis360.vulkanzucht.block.Site;
import io.github.stanis360.vulkanzucht.block.TapBlockEntity;
import io.github.stanis360.vulkanzucht.block.TurbineTier;
import io.github.stanis360.vulkanzucht.item.UpgradeType;
import io.github.stanis360.vulkanzucht.logic.Layer;
import io.github.stanis360.vulkanzucht.logic.VolcanoMath;
import io.github.stanis360.vulkanzucht.menu.CoreMenu;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Vulkanzucht.ID)
@PrefixGameTestTemplate(false)
public final class VolcanoGameTests {
    private static final BlockPos CORE = new BlockPos(8, 4, 8);
    private static final BlockPos TURBINE = CORE.east(3);
    private static final BlockPos BOWL = CORE.west(3);
    /** So lange dauert es höchstens, bis alle Bomben gelandet sind. */
    private static final int ALL_LANDED = 200;

    private VolcanoGameTests() {}

    private static CoreBlockEntity place(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, ModContent.CORE.get());
        CoreBlockEntity core = helper.getBlockEntity(pos);
        core.items().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        return core;
    }

    private static CoreBlockEntity place(GameTestHelper helper) {
        return place(helper, CORE);
    }

    private static void heart(CoreBlockEntity core, int tier) {
        core.items().setStackInSlot(CoreBlockEntity.FIRST_UPGRADE_SLOT, ModContent.HEARTS.get(tier - 2).toStack());
    }

    private static void upgrade(CoreBlockEntity core, UpgradeType type, Item item) {
        core.items().setStackInSlot(CoreBlockEntity.FIRST_UPGRADE_SLOT + type.ordinal(), new ItemStack(item, type.max));
    }

    private static void turbine(GameTestHelper helper, TurbineTier tier) {
        helper.setBlock(TURBINE, ModContent.TURBINES.get(tier).get());
    }

    private static List<Layer> full(Layer layer, int count) {
        return Collections.nCopies(count, layer);
    }

    private static <T> T capability(GameTestHelper helper, net.neoforged.neoforge.capabilities.BlockCapability<T, Direction> type, BlockPos pos) {
        return helper.getLevel().getCapability(type, helper.absolutePos(pos), Direction.UP);
    }

    // ---------------------------------------------------------------- Strom

    @GameTest(template = "empty")
    public static void turbineMakesSteadyPower(GameTestHelper helper) {
        CoreBlockEntity core = place(helper);
        core.setValve(100);
        turbine(helper, TurbineTier.MK1);
        helper.runAfterDelay(60, () -> {
            long before = core.energy();
            helper.runAfterDelay(20, () -> {
                long made = core.energy() - before;
                helper.assertTrue(made >= 780 && made <= 900, "Erwartet rund 800 FE in 20 Ticks, war " + made);
                helper.assertTrue(helper.<TapBlockEntity>getBlockEntity(TURBINE).load() > 0, "Die Turbine steht still");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty")
    public static void closedValveBuildsPressure(GameTestHelper helper) {
        CoreBlockEntity core = place(helper);
        core.setValve(0);
        turbine(helper, TurbineTier.MK4);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(core.pressureShare() > 0.05, "Kein Druck");
            helper.assertTrue(core.energy() == 0, "Bei geschlossenem Ventil darf kein Strom fließen");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void smallTurbinesLimitTheFlow(GameTestHelper helper) {
        CoreBlockEntity core = place(helper);
        heart(core, 5);
        core.setLayers(full(Layer.BASALT, 26), 0);
        core.items().setStackInSlot(0, new ItemStack(Items.BLAZE_ROD, 64));
        core.setValve(100);
        turbine(helper, TurbineTier.MK1);
        helper.runAfterDelay(80, () -> {
            long before = core.energy();
            helper.runAfterDelay(10, () -> {
                helper.assertTrue(core.energy() - before == 10L * TurbineTier.MK1.maxPerTick, "Mk1 machte " + (core.energy() - before));
                helper.assertTrue(core.status() == CoreBlockEntity.Status.TURBINES_TOO_SMALL, "Status war " + core.status());
                helper.succeed();
            });
        });
    }

    /** Voll ausgebaut müssen rund 20 Mio. FE pro Tick durch einen einzigen Anschluss passen. */
    @GameTest(template = "empty")
    public static void fullVolcanoFeedsOneConnection(GameTestHelper helper) {
        CoreBlockEntity core = place(helper);
        heart(core, 5);
        core.setLayers(full(Layer.STAR, 26), 10);
        upgrade(core, UpgradeType.HEAT, ModContent.HEAT.get());
        core.items().setStackInSlot(0, new ItemStack(Items.BLAZE_ROD, 64));
        core.setValve(100);
        turbine(helper, TurbineTier.MK4);
        helper.setBlock(TURBINE.south(), ModContent.TURBINES.get(TurbineTier.MK4).get());
        helper.runAfterDelay(80, () -> {
            IEnergyStorage tap = capability(helper, Capabilities.EnergyStorage.BLOCK, TURBINE);
            long before = core.energy();
            helper.runAfterDelay(10, () -> {
                long perTick = (core.energy() - before) / 10;
                helper.assertTrue(perTick > 17_000_000 && perTick <= 20_000_000, "Strom pro Tick: " + perTick);
                int taken = tap.extractEnergy(20_000_000, false);
                helper.assertTrue(taken == 20_000_000, "An der Turbine kamen nur " + taken + " FE heraus");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty")
    public static void neverErasesOrInventsEnergyWhenExtracting(GameTestHelper helper) {
        CoreBlockEntity core = place(helper);
        core.setValve(100);
        turbine(helper, TurbineTier.MK1);
        helper.runAfterDelay(60, () -> {
            IEnergyStorage storage = capability(helper, Capabilities.EnergyStorage.BLOCK, CORE);
            long before = core.energy();
            helper.assertTrue(storage.extractEnergy(100, true) == 100 && core.energy() == before, "Simulieren darf nichts ändern");
            helper.assertTrue(storage.extractEnergy(Integer.MAX_VALUE, false) == before && core.energy() == 0, "Falsche Menge entnommen");
            helper.assertTrue(storage.receiveEnergy(1000, false) == 0, "Der Kern darf keinen Strom annehmen");
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- Ausbruch

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void bowlsCatchTheWholeEruption(GameTestHelper helper) {
        CoreBlockEntity core = place(helper);
        core.setValve(0);
        helper.setBlock(BOWL, ModContent.BOWL.get());
        helper.runAfterDelay(60, () -> {
            core.setPressure(0.9);
            double expected = VolcanoMath.eruptionEnergy(core.pressureLimit() * 0.9, core.layers());
            helper.assertTrue(core.ignite(), "Der Vulkan zündet nicht");
            helper.assertTrue(core.layers().equals(List.of(Layer.SLAG)), "Ohne Material muss eine Schlackenschicht entstehen");
            helper.runAfterDelay(ALL_LANDED, () -> {
                helper.assertTrue(Math.abs(core.energy() - expected) < expected * 0.01 + 5, "Erwartet " + expected + ", gefangen " + core.energy());
                helper.assertTrue(helper.<TapBlockEntity>getBlockEntity(BOWL).caught() == VolcanoMath.bombs(0), "Nicht alle Bomben gefangen");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void strayBombsLeaveBlocksAlone(GameTestHelper helper) {
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                helper.setBlock(new BlockPos(x, 3, z), Blocks.OAK_PLANKS);
                helper.setBlock(new BlockPos(x, 4, z), Blocks.WHITE_CARPET);
            }
        }
        CoreBlockEntity core = place(helper);
        helper.runAfterDelay(20, () -> {
            core.setPressure(1);
            core.ignite();
        });
        helper.runAfterDelay(20 + ALL_LANDED, () -> {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    helper.assertBlockPresent(Blocks.OAK_PLANKS, new BlockPos(x, 3, z));
                    if (!new BlockPos(x, 4, z).equals(CORE)) {
                        helper.assertBlockPresent(Blocks.WHITE_CARPET, new BlockPos(x, 4, z));
                    }
                }
            }
            helper.assertTrue(core.energy() == 0, "Ohne Kelch darf ein Ausbruch keinen Strom bringen");
            helper.killAllEntitiesOfClass(ItemEntity.class);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void eruptsByItself(GameTestHelper helper) {
        CoreBlockEntity core = place(helper);
        core.setValve(0);
        core.setPressure(0.99);
        helper.succeedWhen(() -> helper.assertTrue(core.layers().size() == 1, "Noch kein Ausbruch"));
    }

    @GameTest(template = "empty")
    public static void layerSlotDecidesTheLayer(GameTestHelper helper) {
        CoreBlockEntity core = place(helper);
        heart(core, 2);
        core.setLayers(full(Layer.SLAG, 5), 0);
        core.items().setStackInSlot(CoreBlockEntity.LAYER_SLOT, new ItemStack(Items.REDSTONE, 3));
        core.setPressure(1);
        core.ignite();
        helper.assertTrue(core.layers().getLast() == Layer.REDSTONE, "Oben liegt " + core.layers().getLast());
        helper.assertTrue(core.items().getStackInSlot(CoreBlockEntity.LAYER_SLOT).getCount() == 1, "Die sechste Schicht kostet zwei Stück");
        core.setPressure(1);
        core.ignite();
        helper.assertTrue(core.layers().getLast() == Layer.SLAG, "Zu wenig Material muss Schlacke geben");
        helper.assertTrue(core.items().getStackInSlot(CoreBlockEntity.LAYER_SLOT).getCount() == 1, "Zu wenig Material darf nicht verschwinden");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fullMountainRestacksOnlyWhenAllowed(GameTestHelper helper) {
        CoreBlockEntity core = place(helper);
        core.setLayers(List.of(Layer.DIAMOND, Layer.SLAG, Layer.SLAG, Layer.BASALT), 0);
        core.items().setStackInSlot(CoreBlockEntity.LAYER_SLOT, new ItemStack(Items.REDSTONE, 10));
        core.toggleRestack();
        core.setPressure(1);
        core.ignite();
        helper.assertTrue(core.layers().equals(List.of(Layer.DIAMOND, Layer.SLAG, Layer.SLAG, Layer.BASALT)), "Umschichten war aus: " + core.layers());
        helper.assertTrue(core.items().getStackInSlot(CoreBlockEntity.LAYER_SLOT).getCount() == 10, "Material verschwunden");
        core.toggleRestack();
        core.setPressure(1);
        core.ignite();
        helper.assertTrue(core.layers().equals(List.of(Layer.DIAMOND, Layer.REDSTONE, Layer.SLAG, Layer.BASALT)), "Falsch umgeschichtet: " + core.layers());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void calderaMakesTheMountainHotterForever(GameTestHelper helper) {
        CoreBlockEntity core = place(helper);
        heart(core, 3);
        core.setLayers(full(Layer.BASALT, 12), 0);
        core.setPressure(1);
        helper.assertTrue(!core.collapse(), "Ein halber Berg darf nicht einstürzen");
        core.setLayers(full(Layer.BASALT, 13), 0);
        core.setPressure(0.5);
        helper.assertTrue(!core.collapse(), "Ohne Druck darf er nicht einstürzen");
        core.setPressure(1);
        helper.assertTrue(core.collapse(), "Der Berg stürzt nicht ein");
        helper.assertTrue(core.layers().size() == 6 && core.calderas() == 1, "Schichten " + core.layers().size() + ", Kalderen " + core.calderas());
        double plain = VolcanoMath.heat(core.layers(), 0, 0);
        helper.assertTrue(Math.abs(core.heat() / plain - 1.2) < 1e-6, "Der Berg ist nicht 20 % heißer");
        helper.succeed();
    }

    // ---------------------------------------------------------------- Futter

    @GameTest(template = "empty")
    public static void hungryVolcanoRestsWithoutLoss(GameTestHelper helper) {
        CoreBlockEntity core = place(helper);
        core.items().setStackInSlot(0, ItemStack.EMPTY);
        core.setLayers(full(Layer.BASALT, 3), 0);
        core.setPressure(0.4);
        double before = core.pressureShare();
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(core.status() == CoreBlockEntity.Status.HUNGRY, "Status war " + core.status());
            helper.assertTrue(core.layers().size() == 3 && core.pressureShare() == before, "Der Berg hat etwas verloren");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void selfFeedingUsesOwnPower(GameTestHelper helper) {
        CoreBlockEntity core = place(helper);
        heart(core, 5);
        core.setLayers(full(Layer.BASALT, 26), 0);
        core.setValve(100);
        turbine(helper, TurbineTier.MK4);
        upgrade(core, UpgradeType.SELF_FEEDING, ModContent.SELF_FEEDING.get());
        // So ein Berg verdaut das restliche Futter in wenigen Ticks.
        helper.runAfterDelay(80, () -> core.items().setStackInSlot(0, ItemStack.EMPTY));
        helper.runAfterDelay(94, () -> {
            helper.assertTrue(core.status() != CoreBlockEntity.Status.HUNGRY, "Der Vulkan schläft trotz Selbstfütterung");
            core.energyOutput().extractEnergy(Integer.MAX_VALUE, false);
            helper.assertTrue(core.energy() > 0, "Leitungen dürfen die Reserve nicht leeren");
            core.items().setStackInSlot(CoreBlockEntity.FIRST_UPGRADE_SLOT + UpgradeType.SELF_FEEDING.ordinal(), ItemStack.EMPTY);
            helper.runAfterDelay(3, () -> {
                helper.assertTrue(core.status() == CoreBlockEntity.Status.HUNGRY, "Ohne Upgrade müsste er jetzt Hunger haben");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty")
    public static void pipesReachOnlyTheRightSlots(GameTestHelper helper) {
        CoreBlockEntity core = place(helper);
        core.items().setStackInSlot(0, ItemStack.EMPTY);
        IItemHandler pipe = capability(helper, Capabilities.ItemHandler.BLOCK, CORE);
        helper.assertTrue(ItemHandlerHelper.insertItem(pipe, new ItemStack(Items.COBBLESTONE, 64), false).isEmpty(), "Futter passt nicht hinein");
        helper.assertTrue(ItemHandlerHelper.insertItem(pipe, new ItemStack(Items.DIAMOND, 5), false).isEmpty(), "Material passt nicht hinein");
        helper.assertTrue(core.items().getStackInSlot(CoreBlockEntity.LAYER_SLOT).is(Items.DIAMOND), "Diamanten liegen am falschen Platz");
        helper.assertTrue(ItemHandlerHelper.insertItem(pipe, ModContent.HEAT.toStack(), false).getCount() == 1, "Rohre dürfen keine Upgrades einsetzen");
        helper.assertTrue(ItemHandlerHelper.insertItem(pipe, new ItemStack(Items.STICK), false).getCount() == 1, "Stöcke sind kein Futter");
        core.items().setStackInSlot(CoreBlockEntity.FIRST_OUTPUT_SLOT, ModContent.EMBER.toStack(3));
        int taken = 0;
        for (int slot = 0; slot < pipe.getSlots(); slot++) {
            ItemStack out = pipe.extractItem(slot, 64, false);
            helper.assertTrue(out.isEmpty() || out.is(ModContent.EMBER), "Rohre dürfen " + out + " nicht herausholen");
            taken += out.getCount();
        }
        helper.assertTrue(taken == 3, "Nur " + taken + " Splitter kamen heraus");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void lavaCanBeTapped(GameTestHelper helper) {
        CoreBlockEntity core = place(helper);
        helper.runAfterDelay(60, () -> {
            IFluidHandler tank = capability(helper, Capabilities.FluidHandler.BLOCK, CORE);
            int amount = tank.drain(1000, IFluidHandler.FluidAction.EXECUTE).getAmount();
            helper.assertTrue(amount >= 25 && amount <= 31 && core.lava() == 0, "Lava: " + amount);
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- Drumherum

    @GameTest(template = "empty")
    public static void tapsBelongToTheNearestCore(GameTestHelper helper) {
        CoreBlockEntity near = place(helper, new BlockPos(2, 4, 8));
        CoreBlockEntity far = place(helper, new BlockPos(14, 4, 8));
        helper.setBlock(new BlockPos(5, 4, 8), ModContent.TURBINES.get(TurbineTier.MK1).get());
        helper.setBlock(new BlockPos(11, 4, 8), ModContent.BOWL.get());
        helper.runAfterDelay(90, () -> {
            helper.assertTrue(near.turbineCount() == 1 && near.bowlCount() == 0, "Naher Kern: " + near.turbineCount() + "/" + near.bowlCount());
            helper.assertTrue(far.turbineCount() == 0 && far.bowlCount() == 1, "Ferner Kern: " + far.turbineCount() + "/" + far.bowlCount());
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void theVolcanoSurvivesMovingTheCore(GameTestHelper helper) {
        CoreBlockEntity core = place(helper);
        heart(core, 3);
        core.setLayers(List.of(Layer.BASALT, Layer.DIAMOND, Layer.STAR), 2);
        BlockPos at = helper.absolutePos(CORE);
        BlockState state = helper.getLevel().getBlockState(at);
        List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), at, core);
        helper.assertTrue(drops.size() == 1, "Der Kern gibt " + drops.size() + " Stapel");
        BlockPos next = CORE.above(3);
        helper.setBlock(next, ModContent.CORE.get());
        net.minecraft.world.item.BlockItem.updateCustomBlockEntityTag(helper.getLevel(), null, helper.absolutePos(next), drops.getFirst());
        CoreBlockEntity moved = helper.getBlockEntity(next);
        helper.assertTrue(moved.layers().equals(core.layers()) && moved.calderas() == 2 && moved.tier() == 3, "Der Berg ist verloren: " + moved.layers());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void extraTicksGiveNoExtraPower(GameTestHelper helper) {
        CoreBlockEntity core = place(helper);
        core.setValve(0);
        helper.runAfterDelay(20, () -> {
            double before = core.pressureShare();
            for (int i = 0; i < 100; i++) {
                core.serverTick();
            }
            helper.assertTrue(core.pressureShare() - before < 0.01, "Zeitbeschleuniger vervielfachen den Druck");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void menuButtonsWork(GameTestHelper helper) {
        CoreBlockEntity core = place(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        CoreMenu menu = new CoreMenu(1, player.getInventory(), core);
        menu.clickMenuButton(player, 73);
        helper.assertTrue(core.valve() == 73, "Ventil: " + core.valve());
        Site before = core.site();
        menu.clickMenuButton(player, CoreMenu.SITE);
        helper.assertTrue(core.site() == before.next(), "Der Platz wechselt nicht");
        int summit = core.summit();
        menu.clickMenuButton(player, CoreMenu.UP);
        helper.assertTrue(core.summit() > summit, "Der Berg steigt nicht");
        helper.assertTrue(!menu.clickMenuButton(player, 9999) && !menu.clickMenuButton(player, -1), "Unbekannte Knöpfe müssen abprallen");
        core.setPressure(0.5);
        menu.clickMenuButton(player, CoreMenu.IGNITE);
        helper.assertTrue(core.layers().isEmpty(), "Zünden ging schon bei halbem Druck");
        player.getInventory().setItem(9, new ItemStack(Items.DIAMOND, 7));
        menu.quickMoveStack(player, CoreBlockEntity.SLOTS);
        helper.assertTrue(core.items().getStackInSlot(CoreBlockEntity.LAYER_SLOT).getCount() == 7, "Umschalt-Klick legt Diamanten falsch ab");
        helper.succeed();
    }
}
