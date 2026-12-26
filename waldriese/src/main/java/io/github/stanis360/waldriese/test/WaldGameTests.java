package io.github.stanis360.waldriese.test;

import com.mojang.authlib.GameProfile;
import io.github.stanis360.waldriese.Upgrade;
import io.github.stanis360.waldriese.WaldContent;
import io.github.stanis360.waldriese.Waldriese;
import io.github.stanis360.waldriese.block.Giant;
import io.github.stanis360.waldriese.block.NestBlockEntity;
import io.github.stanis360.waldriese.block.NestBlockEntity.Status;
import io.github.stanis360.waldriese.entity.GiantEntity;
import io.github.stanis360.waldriese.logic.GiantMath;
import io.github.stanis360.waldriese.menu.NestMenu;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Waldriese.ID)
@PrefixGameTestTemplate(false)
public final class WaldGameTests {
    private static final BlockPos NEST = new BlockPos(1, 2, 8);
    private static final BlockPos CHEST = NEST.south();

    private WaldGameTests() {}

    /** Ein Feld von x = 2 an, mit Nest und Kiste an der Seite. */
    static NestBlockEntity forest(GameTestHelper helper, int width, int depth, Item... seeds) {
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                helper.setBlock(new BlockPos(2 + x, 1, 8 - depth / 2 + z), WaldContent.SOIL.get());
            }
        }
        helper.setBlock(NEST, WaldContent.NEST.get());
        helper.setBlock(CHEST, Blocks.CHEST);
        NestBlockEntity nest = helper.getBlockEntity(NEST);
        for (int i = 0; i < seeds.length; i++) {
            nest.seeds().setStackInSlot(i, new ItemStack(seeds[i], 16));
        }
        return nest;
    }

    static Giant giant(GameTestHelper helper, NestBlockEntity nest, int stage) {
        helper.assertTrue(nest.addGiant(null), "Kein Platz im Nest");
        Giant giant = nest.herd().getLast();
        nest.feed(giant, GiantMath.growthFor(stage));
        helper.assertValueEqual(giant.stage(), stage, "Größe");
        return giant;
    }

    static int chest(GameTestHelper helper, Predicate<ItemStack> what) {
        ChestBlockEntity chest = helper.getBlockEntity(CHEST);
        int count = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            if (what.test(chest.getItem(i))) {
                count += chest.getItem(i).getCount();
            }
        }
        return count;
    }

    static void needsInChest(GameTestHelper helper, Item item, int count) {
        helper.succeedWhen(() -> {
            int found = chest(helper, stack -> stack.is(item));
            helper.assertTrue(found >= count, "Erst " + found + " " + item + " in der Kiste");
            soilIsWhole(helper);
        });
    }

    static void soilIsWhole(GameTestHelper helper) {
        for (int x = 2; x < 8; x++) {
            helper.assertBlockPresent(WaldContent.SOIL.get(), new BlockPos(x, 1, 8));
        }
    }

    static ServerPlayer player(GameTestHelper helper) {
        // Ein FakePlayer, weil andere Mods dem Testspieler sonst Pakete schicken wollen.
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "test"));
        player.setPos(helper.absolutePos(NEST.north(2)).getBottomCenter());
        player.getAbilities().instabuild = false;
        player.getInventory().clearContent();
        return player;
    }

    // ---------------------------------------------------------------- Bäume

    @GameTest(template = "empty", timeoutTicks = 2400)
    public static void plantsFellsAndDelivers(GameTestHelper helper) {
        giant(helper, forest(helper, 9, 9, Items.OAK_SAPLING), 1);
        needsInChest(helper, Items.OAK_LOG, 20);
    }

    @GameTest(template = "empty", timeoutTicks = 3000)
    public static void aSingleSaplingKeepsGoing(GameTestHelper helper) {
        NestBlockEntity nest = forest(helper, 6, 5);
        nest.seeds().setStackInSlot(0, new ItemStack(Items.BIRCH_SAPLING));
        giant(helper, nest, 2);
        needsInChest(helper, Items.BIRCH_LOG, 15);
    }

    @GameTest(template = "empty", timeoutTicks = 3000)
    public static void darkOakGrowsFromFour(GameTestHelper helper) {
        giant(helper, forest(helper, 9, 9, Items.DARK_OAK_SAPLING), 3);
        needsInChest(helper, Items.DARK_OAK_LOG, 20);
    }

    @GameTest(template = "empty", timeoutTicks = 3000)
    public static void thickSpruceLeavesSoilAlone(GameTestHelper helper) {
        NestBlockEntity nest = forest(helper, 9, 9, Items.SPRUCE_SAPLING);
        nest.toggleThick();
        giant(helper, nest, 4);
        needsInChest(helper, Items.SPRUCE_LOG, 60);
    }

    @GameTest(template = "empty", timeoutTicks = 3000)
    public static void netherFungus(GameTestHelper helper) {
        giant(helper, forest(helper, 9, 9, Items.CRIMSON_FUNGUS), 3);
        needsInChest(helper, Items.CRIMSON_STEM, 10);
    }

    @GameTest(template = "empty", timeoutTicks = 3000)
    public static void hugeMushroom(GameTestHelper helper) {
        giant(helper, forest(helper, 9, 9, Items.RED_MUSHROOM), 3);
        helper.succeedWhen(() -> helper.assertTrue(chest(helper, stack -> stack.is(Items.RED_MUSHROOM)) >= 10, "Keine Pilze"));
    }

    @GameTest(template = "empty", timeoutTicks = 3000)
    public static void mangroveAndAzalea(GameTestHelper helper) {
        giant(helper, forest(helper, 9, 9, Items.MANGROVE_PROPAGULE, Items.AZALEA), 3);
        helper.succeedWhen(() -> {
            helper.assertTrue(chest(helper, stack -> stack.is(Items.MANGROVE_LOG)) >= 5, "Keine Mangrove");
            helper.assertTrue(chest(helper, stack -> stack.is(Items.OAK_LOG)) >= 5, "Keine Azalee");
            soilIsWhole(helper);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 2400)
    public static void keepsLeavesWhenAsked(GameTestHelper helper) {
        NestBlockEntity nest = forest(helper, 9, 9, Items.OAK_SAPLING);
        nest.toggleLeaves();
        giant(helper, nest, 2);
        needsInChest(helper, Items.OAK_LEAVES, 30);
    }

    @GameTest(template = "empty", timeoutTicks = 260)
    public static void leavesHousesAlone(GameTestHelper helper) {
        NestBlockEntity nest = forest(helper, 9, 9);
        giant(helper, nest, 3);
        BlockPos pillar = new BlockPos(5, 2, 8);
        for (int i = 0; i < 4; i++) {
            helper.setBlock(pillar.above(i), Blocks.OAK_LOG);
        }
        helper.setBlock(pillar.above(4), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        helper.setBlock(new BlockPos(7, 2, 6), Blocks.PUMPKIN);
        helper.runAfterDelay(240, () -> {
            for (int i = 0; i < 4; i++) {
                helper.assertBlockPresent(Blocks.OAK_LOG, pillar.above(i));
            }
            helper.assertBlockPresent(Blocks.PUMPKIN, new BlockPos(7, 2, 6));
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- Felder

    @GameTest(template = "empty", timeoutTicks = 2400)
    public static void wheatField(GameTestHelper helper) {
        giant(helper, forest(helper, 7, 7, Items.WHEAT_SEEDS), 2);
        needsInChest(helper, Items.WHEAT, 40);
    }

    @GameTest(template = "empty", timeoutTicks = 4000)
    public static void mixedFieldHarvestsEverything(GameTestHelper helper) {
        NestBlockEntity nest = forest(helper, 12, 12, Items.CARROT, Items.NETHER_WART, Items.SWEET_BERRIES, Items.SUGAR_CANE, Items.CACTUS, Items.BAMBOO);
        nest.upgrades().setStackInSlot(Upgrade.RAIN.ordinal(), new ItemStack(WaldContent.UPGRADES.get(Upgrade.RAIN).get(), 4));
        giant(helper, nest, 4);
        helper.succeedWhen(() -> {
            for (Item item : List.of(Items.CARROT, Items.NETHER_WART, Items.SWEET_BERRIES, Items.SUGAR_CANE, Items.CACTUS, Items.BAMBOO)) {
                helper.assertTrue(chest(helper, stack -> stack.is(item)) > 0, "Fehlt: " + item);
            }
            soilIsWhole(helper);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 4000)
    public static void melonsHaveRoom(GameTestHelper helper) {
        NestBlockEntity nest = forest(helper, 7, 7, Items.MELON_SEEDS, Items.PUMPKIN_SEEDS);
        nest.upgrades().setStackInSlot(Upgrade.RAIN.ordinal(), new ItemStack(WaldContent.UPGRADES.get(Upgrade.RAIN).get(), 4));
        giant(helper, nest, 4);
        helper.succeedWhen(() -> {
            helper.assertTrue(chest(helper, stack -> stack.is(Items.MELON_SLICE)) >= 9, "Keine Melonen");
            helper.assertTrue(chest(helper, stack -> stack.is(Items.PUMPKIN)) >= 3, "Keine Kürbisse");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 4000)
    public static void treesAndCropsTogether(GameTestHelper helper) {
        giant(helper, forest(helper, 9, 9, Items.OAK_SAPLING, Items.WHEAT_SEEDS), 3);
        helper.succeedWhen(() -> {
            helper.assertTrue(chest(helper, stack -> stack.is(Items.OAK_LOG)) >= 10, "Kein Holz");
            helper.assertTrue(chest(helper, stack -> stack.is(Items.WHEAT)) >= 10, "Kein Weizen");
        });
    }

    // ---------------------------------------------------------------- Boden

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void staysOnSoil(GameTestHelper helper) {
        // Ein Hufeisen: Der kurze Weg führt über Stein, der richtige außen herum.
        NestBlockEntity nest = forest(helper, 12, 9);
        for (int x = 2; x < 11; x++) {
            for (int z = 6; z < 11; z++) {
                if (x > 2 || z != 8) {
                    helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
                }
            }
        }
        for (int z = 6; z < 11; z++) {
            helper.setBlock(new BlockPos(2, 1, z), WaldContent.SOIL.get());
        }
        // Die einzige Arbeit wartet ganz am anderen Ende.
        helper.setBlock(new BlockPos(13, 2, 8), ((CropBlock) Blocks.WHEAT).getStateForAge(CropBlock.MAX_AGE));
        Giant giant = giant(helper, nest, 2);
        int[] walked = {0};
        helper.onEachTick(() -> {
            GiantEntity entity = giant.entity();
            if (entity != null && helper.getTick() > 5) {
                BlockPos under = entity.blockPosition().below();
                helper.assertTrue(helper.getLevel().getBlockState(under).is(WaldContent.SOIL.get()), "Er steht auf " + helper.getLevel().getBlockState(under));
                walked[0] = Math.max(walked[0], entity.getBlockX() - helper.absolutePos(BlockPos.ZERO).getX());
            }
        });
        helper.runAfterDelay(1100, () -> {
            helper.assertTrue(walked[0] >= 10, "Nur bis " + walked[0] + " gekommen, " + nest.describe());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void climbsStepsAndRespectsLimit(GameTestHelper helper) {
        NestBlockEntity nest = forest(helper, 4, 4);
        for (int x = 6; x < 14; x++) {
            for (int z = 0; z < 15; z++) {
                helper.setBlock(new BlockPos(x, 2, z), WaldContent.SOIL.get());
            }
        }
        giant(helper, nest, 0);
        helper.runAfterDelay(60, () -> {
            helper.assertValueEqual(nest.describe().getInt("Soil"), GiantMath.soil(0, 0), "Felder");
            helper.assertTrue(nest.describe().getBoolean("More"), "Mehr Boden nicht bemerkt");
            nest.upgrades().setStackInSlot(Upgrade.WIDE.ordinal(), new ItemStack(WaldContent.UPGRADES.get(Upgrade.WIDE).get(), 4));
        });
        helper.runAfterDelay(120, () -> {
            helper.assertValueEqual(nest.describe().getInt("Soil"), 16 + 8 * 15, "Felder mit Ausbau");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void warnsWhatIsMissing(GameTestHelper helper) {
        helper.setBlock(NEST, WaldContent.NEST.get());
        NestBlockEntity nest = helper.getBlockEntity(NEST);
        helper.assertValueEqual(nest.status(), Status.NO_GIANT, "Zustand");
        nest.addGiant(null);
        helper.runAfterDelay(5, () -> {
            helper.assertValueEqual(nest.status(), Status.NO_SOIL, "Zustand");
            helper.setBlock(new BlockPos(2, 1, 8), WaldContent.SOIL.get());
        });
        helper.runAfterDelay(50, () -> {
            helper.assertValueEqual(nest.status(), Status.NO_SEEDS, "Zustand");
            nest.seeds().setStackInSlot(0, new ItemStack(Items.DARK_OAK_SAPLING, 4));
        });
        helper.runAfterDelay(55, () -> {
            helper.assertValueEqual(nest.status(), Status.NO_SPACE, "Zustand");
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- Lager

    @GameTest(template = "empty", timeoutTicks = 3000)
    public static void waitsWhenEverythingIsFull(GameTestHelper helper) {
        NestBlockEntity nest = forest(helper, 9, 9, Items.OAK_SAPLING);
        Giant giant = giant(helper, nest, 1);
        ChestBlockEntity chest = helper.getBlockEntity(CHEST);
        for (int i = 0; i < 27; i++) {
            chest.setItem(i, new ItemStack(Items.STONE, 64));
        }
        for (int i = 0; i < NestBlockEntity.OUTPUT; i++) {
            nest.output().setStackInSlot(i, new ItemStack(Items.STONE, 64));
        }
        helper.startSequence().thenWaitUntil(() -> helper.assertValueEqual(nest.status(), Status.FULL, "Zustand"))
                .thenExecute(() -> {
                    helper.assertTrue(giant.cargo() > 0, "Der Korb ist leer");
                    chest.clearContent();
                })
                .thenWaitUntil(() -> {
                    helper.assertTrue(chest(helper, stack -> stack.is(ItemTags.LOGS)) > 0, "Kein Holz");
                    helper.assertTrue(nest.status() != Status.FULL, "Immer noch voll");
                }).thenSucceed();
    }

    @GameTest(template = "empty")
    public static void pipesOnlyReachHarvestAndKnownSeeds(GameTestHelper helper) {
        NestBlockEntity nest = forest(helper, 3, 3);
        nest.seeds().setStackInSlot(2, new ItemStack(Items.OAK_SAPLING, 3));
        IItemHandler pipes = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(NEST), Direction.UP);
        helper.assertTrue(pipes.insertItem(2, new ItemStack(Items.OAK_SAPLING, 5), false).isEmpty(), "Setzling abgelehnt");
        helper.assertValueEqual(nest.seeds().getStackInSlot(2).getCount(), 8, "Setzlinge");
        helper.assertValueEqual(pipes.insertItem(0, new ItemStack(Items.OAK_SAPLING, 5), false).getCount(), 5, "Falsches Fach");
        helper.assertTrue(pipes.extractItem(2, 1, false).isEmpty(), "Saat lässt sich absaugen");
        nest.output().setStackInSlot(0, new ItemStack(Items.OAK_LOG, 9));
        helper.assertValueEqual(pipes.extractItem(6, 64, false).getCount(), 9, "Holz");
        helper.succeed();
    }

    // ---------------------------------------------------------------- Herde

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void herdGrowsWithTheEldest(GameTestHelper helper) {
        NestBlockEntity nest = forest(helper, 6, 6);
        Giant first = giant(helper, nest, 0);
        helper.assertFalse(nest.addGiant(null), "Zweiter Riese zu früh");
        nest.feed(first, GiantMath.growthFor(4));
        for (int i = 1; i < GiantMath.HERD; i++) {
            helper.assertTrue(nest.addGiant(null), "Riese " + (i + 1) + " passt nicht");
        }
        helper.assertFalse(nest.addGiant(null), "Siebter Riese");
        helper.assertValueEqual(nest.herd().stream().map(giant -> giant.save(BlockPos.ZERO, helper.getLevel().registryAccess()).getString("Name")).distinct().count(), 6L, "Namen");
        helper.runAfterDelay(60, () -> {
            helper.assertEntityPresent(WaldContent.GIANT.get());
            helper.destroyBlock(NEST);
        });
        helper.runAfterDelay(80, () -> {
            helper.assertEntityNotPresent(WaldContent.GIANT.get());
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void nestItemCarriesTheHerd(GameTestHelper helper) {
        NestBlockEntity nest = forest(helper, 3, 3, Items.OAK_SAPLING);
        giant(helper, nest, 2);
        BlockPos pos = helper.absolutePos(NEST);
        BlockState state = helper.getBlockState(NEST);
        List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), pos, nest);
        helper.assertValueEqual(drops.size(), 1, "Beute");
        helper.setBlock(NEST, Blocks.AIR);
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, drops.getFirst());
        helper.setBlock(NEST.below(), Blocks.STONE);
        BlockPos below = helper.absolutePos(NEST.below());
        drops.getFirst().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(below.getCenter().add(0, 0.5, 0), Direction.UP, below, false)));
        NestBlockEntity again = helper.getBlockEntity(NEST);
        helper.assertValueEqual(again.herd().size(), 1, "Herde");
        helper.assertValueEqual(again.herd().getFirst().stage(), 2, "Größe");
        helper.assertValueEqual(again.seeds().getStackInSlot(0).getCount(), 16, "Setzlinge");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void giantListensToThePlayer(GameTestHelper helper) {
        NestBlockEntity nest = forest(helper, 3, 3);
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WaldContent.SPROUT.get(), 2));
        BlockPos pos = helper.absolutePos(NEST);
        helper.getBlockState(NEST).useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
        helper.assertValueEqual(nest.herd().size(), 1, "Herde");
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "Setzlinge in der Hand");
        helper.runAfterDelay(10, () -> {
            Giant giant = nest.herd().getFirst();
            GiantEntity entity = giant.entity();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CHERRY_SAPLING, 2));
            entity.interact(player, InteractionHand.MAIN_HAND);
            helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "Kirschsetzlinge");
            ItemStack tag = new ItemStack(Items.NAME_TAG);
            tag.set(DataComponents.CUSTOM_NAME, Component.literal("Fridolin"));
            player.setItemInHand(InteractionHand.MAIN_HAND, tag);
            entity.interact(player, InteractionHand.MAIN_HAND);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE_MEAL, 64));
            player.setShiftKeyDown(true);
            entity.interact(player, InteractionHand.MAIN_HAND);
            helper.assertValueEqual(giant.stage(), 1, "Größe nach 64 Knochenmehl");
        });
        helper.runAfterDelay(14, () -> {
            GiantEntity entity = nest.herd().getFirst().entity();
            helper.assertValueEqual(entity.look(), 3, "Aussehen");
            helper.assertValueEqual(entity.getName().getString(), "Fridolin", "Name");
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- Fenster

    @GameTest(template = "empty")
    public static void shiftClickSortsSeedsAndUpgrades(GameTestHelper helper) {
        NestBlockEntity nest = forest(helper, 3, 3);
        ServerPlayer player = player(helper);
        player.getInventory().setItem(9, new ItemStack(Items.OAK_SAPLING, 40));
        player.getInventory().setItem(10, new ItemStack(Items.WHEAT_SEEDS, 7));
        player.getInventory().setItem(11, new ItemStack(WaldContent.UPGRADES.get(Upgrade.BASKET).get(), 9));
        player.getInventory().setItem(12, new ItemStack(Items.STONE, 5));
        player.getInventory().setItem(13, new ItemStack(Items.OAK_SAPLING, 40));
        NestMenu menu = new NestMenu(1, player.getInventory(), nest);
        int first = menu.slots.size() - 36;
        for (int i = 0; i < 5; i++) {
            menu.quickMoveStack(player, first + i);
        }
        helper.assertValueEqual(nest.seeds().getStackInSlot(0).getCount(), 64, "Eichensetzlinge");
        helper.assertValueEqual(player.getInventory().getItem(13).getCount(), 16, "Rest");
        helper.assertTrue(nest.seeds().getStackInSlot(1).is(Items.WHEAT_SEEDS), "Weizen fehlt");
        helper.assertTrue(nest.seeds().getStackInSlot(2).isEmpty(), "Eiche doppelt");
        helper.assertValueEqual(nest.upgrades().getStackInSlot(Upgrade.BASKET.ordinal()).getCount(), 4, "Ausbau");
        helper.assertValueEqual(player.getInventory().getItem(12).getCount(), 5, "Stein");
        // Ein geleertes Fach merkt sich seine Saat, bis man es vergessen lässt.
        nest.seeds().setStackInSlot(1, ItemStack.EMPTY);
        helper.assertTrue(nest.seeds().remembered(1).is(Items.WHEAT_SEEDS), "Vergessen");
        nest.seeds().forget(1);
        helper.assertTrue(nest.seeds().remembered(1).isEmpty(), "Nicht vergessen");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 700)
    public static void pauseMeansPause(GameTestHelper helper) {
        NestBlockEntity nest = forest(helper, 9, 9, Items.WHEAT_SEEDS);
        nest.togglePaused();
        giant(helper, nest, 3);
        helper.runAfterDelay(200, () -> {
            helper.assertValueEqual(nest.seeds().getStackInSlot(0).getCount(), 16, "Trotz Pause gesät");
            helper.assertValueEqual(nest.status(), Status.PAUSED, "Zustand");
            nest.togglePaused();
        });
        helper.runAfterDelay(400, () -> helper.succeedIf(() -> {
            BlockState state = helper.getBlockState(new BlockPos(3, 2, 8));
            helper.assertTrue(state.getBlock() instanceof CropBlock, "Nichts gesät: " + state);
            helper.assertTrue(state.is(BlockTags.CROPS), "Kein Feld");
        }));
    }
}
