package io.github.stanis360.himmelsherz.test;

import io.github.stanis360.himmelsherz.HeartConfig;
import io.github.stanis360.himmelsherz.Himmelsherz;
import io.github.stanis360.himmelsherz.ModContent;
import io.github.stanis360.himmelsherz.block.PedestalBlockEntity;
import io.github.stanis360.himmelsherz.block.PedestalBlockEntity.Phase;
import io.github.stanis360.himmelsherz.data.Goal;
import io.github.stanis360.himmelsherz.logic.HeartMath;
import io.github.stanis360.himmelsherz.menu.PedestalMenu;
import io.github.stanis360.himmelsherz.world.Flight;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Läuft nur mit {@code gradlew runGameTestServer}. Netheritblöcke gibt es immer, darum prüfen die Tests an der Schale. */
@GameTestHolder(Himmelsherz.ID)
@PrefixGameTestTemplate(false)
public final class HeartGameTests {
    private static final BlockPos PEDESTAL = new BlockPos(8, 1, 8);
    private static final BlockPos[] PILLARS = {
            new BlockPos(3, 1, 8), new BlockPos(13, 1, 8), new BlockPos(5, 1, 4), new BlockPos(11, 1, 4), new BlockPos(5, 1, 12), new BlockPos(11, 1, 12)};

    private HeartGameTests() {}

    private static PedestalBlockEntity place(GameTestHelper helper) {
        helper.setBlock(PEDESTAL, ModContent.PEDESTAL.get());
        return helper.getBlockEntity(PEDESTAL);
    }

    private static void placePillars(GameTestHelper helper, int count) {
        for (int i = 0; i < count; i++) {
            helper.setBlock(PILLARS[i], ModContent.PILLAR.get());
        }
    }

    private static Goal.Active shell(PedestalBlockEntity pedestal) {
        return pedestal.goals().stream().filter(g -> g.goal().kind() == Goal.Kind.SHELL).findFirst().orElseThrow();
    }

    private static Goal.Need netherite(Goal.Active shell) {
        return shell.needs().stream().filter(n -> n.get() == Items.NETHERITE_BLOCK).findFirst().orElseThrow();
    }

    @GameTest(template = "empty")
    public static void takesOnlyWhatIsMissing(GameTestHelper helper) {
        PedestalBlockEntity pedestal = place(helper);
        IItemHandler pipe = pedestal.automationItems();
        Goal.Active shell = shell(pedestal);
        long needed = HeartConfig.needed(netherite(shell));
        ItemStack dirt = new ItemStack(Items.DIRT, 5);
        helper.assertTrue(pipe.insertItem(0, dirt, false).getCount() == 5, "Erde darf nicht hinein");
        helper.assertTrue(!pipe.isItemValid(0, dirt), "Erde gilt als passend");
        pipe.insertItem(0, new ItemStack(Items.NETHERITE_BLOCK, 64), true);
        helper.assertTrue(pedestal.given(shell, netherite(shell)) == 0, "Simulieren darf nichts ändern");
        int offered = (int) needed + 7;
        ItemStack rest = pipe.insertItem(0, new ItemStack(Items.NETHERITE_BLOCK, offered), false);
        helper.assertTrue(rest.getCount() == 7, "7 sollten übrig bleiben, waren " + rest.getCount());
        helper.assertTrue(pedestal.given(shell, netherite(shell)) == needed, "Zähler falsch");
        helper.assertTrue(pipe.extractItem(0, 64, false).isEmpty(), "Abgegebenes darf nicht wieder heraus");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void specialItemsAreSafe(GameTestHelper helper) {
        PedestalBlockEntity pedestal = place(helper);
        ItemStack named = new ItemStack(Items.NETHERITE_BLOCK);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Erinnerung"));
        helper.assertTrue(pedestal.insert(named, false, null).getCount() == 1, "Benanntes wurde verschluckt");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void depositButtonTakesFromInventory(GameTestHelper helper) {
        PedestalBlockEntity pedestal = place(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().setItem(20, new ItemStack(Items.NETHERITE_BLOCK, 10));
        player.getInventory().setItem(3, new ItemStack(Items.DIRT, 10));
        PedestalMenu menu = new PedestalMenu(1, player.getInventory(), pedestal);
        Goal.Active shell = shell(pedestal);
        menu.clickMenuButton(player, PedestalMenu.FIRST_GOAL + pedestal.goals().indexOf(shell));
        helper.assertTrue(player.getInventory().getItem(20).isEmpty() && player.getInventory().getItem(3).getCount() == 10, "Inventar falsch geleert");
        helper.assertTrue(pedestal.given(shell, netherite(shell)) == 10, "Nicht angekommen");
        player.getInventory().setItem(9, new ItemStack(Items.NETHERITE_BLOCK, 3));
        menu.quickMoveStack(player, 1);
        helper.assertTrue(pedestal.given(shell, netherite(shell)) == 13 && player.getInventory().getItem(9).isEmpty(), "Umschalt-Klick gibt nicht ab");
        helper.assertTrue(!menu.clickMenuButton(player, 999), "Unbekannter Knopf");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breakingKeepsEverything(GameTestHelper helper) {
        PedestalBlockEntity pedestal = place(helper);
        Goal.Active shell = shell(pedestal);
        pedestal.insert(new ItemStack(Items.NETHERITE_BLOCK, 42), false, null);
        pedestal.energyPort().receiveEnergy(1_000_000, false);
        List<ItemStack> drops = Block.getDrops(pedestal.getBlockState(), helper.getLevel(), pedestal.getBlockPos(), pedestal);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().has(ModContent.PROGRESS), "Fortschritt fehlt am Gegenstand");
        helper.destroyBlock(PEDESTAL);
        PedestalBlockEntity again = place(helper);
        again.applyComponentsFromItemStack(drops.getFirst());
        helper.assertTrue(again.given(shell, netherite(shell)) == 42 && again.charge() == 1_000_000, "Fortschritt verloren");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ritualNeedsSixPillars(GameTestHelper helper) {
        PedestalBlockEntity pedestal = place(helper);
        placePillars(helper, 5);
        helper.assertTrue(pedestal.phase() == Phase.COLLECT && "collect".equals(pedestal.obstacle()), "Anfang falsch");
        pedestal.finishStep();
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(pedestal.phase() == Phase.READY && "pillars".equals(pedestal.obstacle()), "Fünf Säulen reichen nicht");
            helper.assertTrue(!pedestal.startRitual(), "Ritual startet zu früh");
            placePillars(helper, 6);
        });
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(pedestal.startRitual(), "Ritual startet nicht: " + pedestal.obstacle());
            helper.assertTrue(pedestal.phase() == Phase.RITUAL, "Kein Ritual");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void ritualRunsOnPowerAndFadesWithout(GameTestHelper helper) {
        PedestalBlockEntity pedestal = place(helper);
        placePillars(helper, 6);
        pedestal.finishStep();
        double[] peak = {0};
        helper.runAfterDelay(25, () -> helper.assertTrue(pedestal.startRitual(), "Ritual startet nicht"));
        // Die Reserve hält HeartMath.BUFFER_TICKS lang, danach geht es rückwärts.
        helper.runAfterDelay(25 + HeartMath.BUFFER_TICKS - 20, () -> {
            peak[0] = pedestal.ritual();
            helper.assertTrue(peak[0] > 0 && pedestal.powered(), "Ritual kommt nicht voran");
        });
        helper.runAfterDelay(25 + HeartMath.BUFFER_TICKS + 100, () -> {
            helper.assertTrue(!pedestal.powered() && pedestal.ritual() < peak[0], "Ohne Strom muss es zurückgehen");
            helper.assertTrue(pedestal.phase() == Phase.RITUAL, "Das Ritual bricht nicht ab");
            pedestal.energyPort().receiveEnergy(Integer.MAX_VALUE, false);
        });
        helper.runAfterDelay(25 + HeartMath.BUFFER_TICKS + 110, () -> {
            helper.assertTrue(pedestal.powered(), "Neuer Strom hilft nicht");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 3000)
    public static void flickeringPillarCanBeCaught(GameTestHelper helper) {
        PedestalBlockEntity pedestal = place(helper);
        placePillars(helper, 6);
        pedestal.finishStep();
        helper.runAfterDelay(25, () -> helper.assertTrue(pedestal.startRitual(), "Ritual startet nicht"));
        int[] caught = {0};
        helper.onEachTick(() -> {
            // Strom für einen Tick, sonst wäre die Reserve vor dem ersten Flackern leer.
            pedestal.energyPort().receiveEnergy((int) HeartConfig.ritualPower(), false);
            if (pedestal.phase() != Phase.RITUAL) {
                return;
            }
            for (int i = 0; i < pedestal.pillars().size(); i++) {
                if (pedestal.flicker(i) > 0 && caught[0] == 0) {
                    BlockPos at = pedestal.pillars().get(i);
                    double before = pedestal.ritual();
                    helper.assertTrue(pedestal.touch(at) && !pedestal.touch(at), "Berühren zählt genau einmal");
                    helper.assertTrue(pedestal.ritual() == before, "Fangen darf nichts kosten");
                    caught[0] = 1;
                } else if (pedestal.flicker(i) == 1 && caught[0] == 1) {
                    // Die zweite lassen wir verlöschen.
                    caught[0] = 2;
                    double before = pedestal.ritual();
                    helper.runAfterDelay(2, () -> {
                        helper.assertTrue(pedestal.ritual() < before - HeartMath.STUMBLE / 2 || pedestal.ritual() < 0.01, "Verpassen kostet nichts");
                        helper.succeed();
                    });
                }
            }
        });
    }

    @GameTest(template = "empty")
    public static void burningHeartGivesEndlessly(GameTestHelper helper) {
        PedestalBlockEntity pedestal = place(helper);
        IItemHandler pipe = pedestal.automationItems();
        IEnergyStorage port = pedestal.energyPort();
        pedestal.setEndless(0, new ItemStack(Items.DIAMOND));
        helper.assertTrue(pipe.extractItem(1, 64, false).isEmpty() && port.extractEnergy(1000, false) == 0, "Vor der Zündung gibt es nichts");
        pedestal.heart().setStackInSlot(0, ModContent.HEART.toStack());
        for (int i = 0; i < 5; i++) {
            helper.assertTrue(pipe.extractItem(1, 64, false).getCount() == 64, "Diamanten gehen aus");
        }
        helper.assertTrue(port.extractEnergy(Integer.MAX_VALUE, false) == Integer.MAX_VALUE && port.receiveEnergy(5, false) == 0, "Strom falsch");
        pedestal.setEndless(1, ModContent.HEART.toStack());
        pedestal.setEndless(1, new ItemStack(Items.ELYTRA));
        helper.assertTrue(pedestal.endless(1).isEmpty(), "Nur Rohstoffe sind erlaubt");
        pedestal.setEndless(99, new ItemStack(Items.DIAMOND));
        ItemStack named = new ItemStack(Items.DIAMOND);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("X"));
        pedestal.setEndless(2, named);
        helper.assertTrue(pedestal.endless(2).getComponentsPatch().isEmpty(), "Zusatzdaten müssen weg");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void flightSurvivesDeath(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(!player.mayFly(), "Fliegt schon vorher");
        helper.assertTrue(Flight.grant(player) && !Flight.grant(player), "Nur beim ersten Mal neu");
        helper.assertTrue(player.mayFly(), "Kann nicht fliegen");
        Player reborn = helper.makeMockPlayer(GameType.SURVIVAL);
        // Genau das übernimmt NeoForge nach dem Tod.
        reborn.getPersistentData().put(Player.PERSISTED_NBT_TAG, player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG));
        Flight.apply(reborn);
        helper.assertTrue(reborn.mayFly(), "Nach dem Tod weg");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void heartCannotBeLostInTheVoid(GameTestHelper helper) {
        ItemEntity item = helper.spawnItem(ModContent.HEART.get(), 8, 3, 8);
        ItemEntity show = helper.spawnItem(ModContent.HEART.get(), 4, 3, 4);
        show.makeFakeItem();
        helper.runAfterDelay(3, () -> item.teleportTo(item.getX(), helper.getLevel().getMinBuildHeight() - 30, item.getZ()));
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(item.isAlive() && item.getY() > helper.getLevel().getMinBuildHeight(), "Im Nichts verloren");
            item.hurt(helper.getLevel().damageSources().lava(), 100);
            helper.assertTrue(item.isAlive() && item.getType() == EntityType.ITEM, "Verbrannt");
            helper.assertTrue(show.isRemoved(), "Die Zierkopie von /give bleibt liegen");
            item.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void commandWalksThroughAllSteps(GameTestHelper helper) {
        PedestalBlockEntity pedestal = place(helper);
        placePillars(helper, 6);
        pedestal.finishStep();
        helper.runAfterDelay(25, pedestal::finishStep);
        helper.runAfterDelay(27, pedestal::finishStep);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(pedestal.phase() == Phase.ALIGHT, "Herz brennt nicht: " + pedestal.phase());
            helper.assertTrue(pedestal.heart().extractItem(0, 1, false).is(ModContent.HEART), "Kein Herz im Sockel");
            helper.assertTrue(pedestal.phase() == Phase.DARK, "Ohne Herz muss der Sockel dunkel sein");
            helper.succeed();
        });
    }
}
