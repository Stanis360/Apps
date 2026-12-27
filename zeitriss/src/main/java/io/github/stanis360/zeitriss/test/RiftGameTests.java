package io.github.stanis360.zeitriss.test;

import io.github.stanis360.zeitriss.ModContent;
import io.github.stanis360.zeitriss.Zeitriss;
import io.github.stanis360.zeitriss.block.AnchorBlockEntity;
import io.github.stanis360.zeitriss.block.RiftStore;
import io.github.stanis360.zeitriss.data.Epochs;
import io.github.stanis360.zeitriss.data.Timeline;
import io.github.stanis360.zeitriss.entity.KnotEntity;
import io.github.stanis360.zeitriss.item.LoopData;
import io.github.stanis360.zeitriss.item.UpgradeType;
import io.github.stanis360.zeitriss.logic.RiftMath;
import io.github.stanis360.zeitriss.menu.AnchorMenu;
import io.github.stanis360.zeitriss.net.StoreClickPayload;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Zeitriss.ID)
@PrefixGameTestTemplate(false)
public final class RiftGameTests {
    private static final BlockPos ANCHOR = new BlockPos(8, 2, 8);

    private RiftGameTests() {}

    private static AnchorBlockEntity place(GameTestHelper helper, int tier, int epoch) {
        Timeline timeline = Timeline.of(helper.getLevel().getServer());
        Epochs.INSTANCE.all().forEach(e -> timeline.cross(e.id()));
        helper.setBlock(ANCHOR, ModContent.ANCHOR.get());
        AnchorBlockEntity anchor = helper.getBlockEntity(ANCHOR);
        if (tier > 1) {
            upgrade(anchor, UpgradeType.FRAME, ModContent.FRAMES.get(tier - 2).toStack());
        }
        anchor.selectEpoch(epoch);
        anchor.setEnergyForTest(Long.MAX_VALUE);
        return anchor;
    }

    private static void upgrade(AnchorBlockEntity anchor, UpgradeType type, ItemStack stack) {
        anchor.items().setStackInSlot(type.ordinal(), stack);
        anchor.upgradesChanged();
    }

    private static long count(RiftStore store, Item item) {
        RiftStore.Entry entry = store.find(new ItemStack(item));
        return entry == null ? 0 : entry.count();
    }

    private static long total(RiftStore store) {
        return store.entries().stream().mapToLong(RiftStore.Entry::count).sum();
    }

    /** Ohne Strom, ohne Upgrades: Der erste Anker muss Beute liefern, und sie ist erst nach dem Sichern im Lager. */
    @GameTest(template = "empty", timeoutTicks = 700)
    public static void firstRiftWorksWithoutAnything(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, 1, 0);
        anchor.setEnergyForTest(0);
        anchor.setOpening(RiftMath.FREE_OPENING);
        helper.assertTrue(anchor.open(), "Der Riss geht nicht auf");
        helper.runAfterDelay(500, () -> {
            long haul = total(anchor.haul());
            helper.assertTrue(haul >= 6 && total(anchor.store()) == 0, "Ernte " + haul + ", Lager " + total(anchor.store()));
            helper.assertTrue(!anchor.starved() && anchor.depth() > 12, "Tiefe " + anchor.depth());
            anchor.secure();
            helper.assertTrue(!anchor.isOpen() && total(anchor.store()) >= haul && total(anchor.haul()) == 0, "Gesichert: " + total(anchor.store()));
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void collapseKeepsPartAndLeavesTheIslandAlone(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(4, 1, 4, 12, 1, 12)) {
            helper.setBlock(pos, Blocks.GRASS_BLOCK);
        }
        helper.setBlock(ANCHOR.east(2), Blocks.GLASS);
        AnchorBlockEntity anchor = place(helper, 5, 0);
        upgrade(anchor, UpgradeType.NET, ModContent.NET.toStack(1));
        anchor.setOpening(100);
        anchor.open();
        helper.runAfterDelay(60, () -> {
            long before = total(anchor.haul());
            helper.assertTrue(before > 25, "Ernte nur " + before);
            anchor.setRunForTest(120, 200);
            helper.runAfterDelay(2, () -> {
                double kept = total(anchor.store()) / (double) before;
                helper.assertTrue(!anchor.isOpen() && anchor.rest() > 600, "Der Riss müsste zusammengebrochen sein");
                helper.assertTrue(kept > 0.4 && kept < 0.8, "Behalten: " + kept);
                helper.assertTrue(!anchor.open(), "Während der Ruhezeit darf nichts aufgehen");
                BlockPos.betweenClosedStream(4, 1, 4, 12, 1, 12).forEach(pos -> helper.assertBlockPresent(Blocks.GRASS_BLOCK, pos));
                helper.assertBlockPresent(Blocks.GLASS, ANCHOR.east(2));
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void deepHarvestGivesTheRelicOfEveryEpoch(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, 5, 0);
        String[] names = {"green", "ice", "ember", "sea", "crystal", "origin"};
        helper.assertTrue(Epochs.INSTANCE.all().size() == names.length, "Epochen: " + Epochs.INSTANCE.all().size());
        for (int i = 0; i < names.length; i++) {
            int index = i;
            helper.runAfterDelay(1 + i * 90L, () -> {
                anchor.selectEpoch(index);
                helper.assertTrue(anchor.open(), names[index] + " geht nicht auf, Ruhe " + anchor.rest());
                anchor.setRunForTest(RiftMath.RELIC_DEPTH + 1, 5);
                anchor.secure();
                helper.assertTrue(count(anchor.store(), ModContent.RELICS.get(index).get()) == 1, "Kein Relikt aus " + names[index]);
                helper.assertTrue(count(anchor.store(), ModContent.SHARD.get()) >= 4, "Keine Zeitsplitter");
            });
        }
        helper.runAfterDelay(500, helper::succeed);
    }

    /** Uhrwerk, Leitung und Truhe: Die ganze Mine läuft ohne Spieler. */
    @GameTest(template = "empty", timeoutTicks = 1300)
    public static void clockworkRunsAloneAndFillsAChest(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, 2, 1);
        helper.setBlock(ANCHOR.north(), Blocks.CHEST);
        upgrade(anchor, UpgradeType.CLOCKWORK, ModContent.CLOCKWORK.toStack());
        anchor.setThreshold(30);
        anchor.setOpening(80);
        if (!anchor.auto()) {
            anchor.toggleAuto();
        }
        int[] harvests = {0};
        boolean[] was = {false};
        helper.onEachTick(() -> {
            harvests[0] += was[0] && !anchor.isOpen() ? 1 : 0;
            was[0] = anchor.isOpen();
            helper.assertTrue(anchor.instability() < 60, "Uhrwerk sichert zu spät: " + anchor.instability());
        });
        helper.succeedWhen(() -> {
            ChestBlockEntity chest = helper.getBlockEntity(ANCHOR.north());
            helper.assertTrue(harvests[0] >= 2, "Ernten: " + harvests[0]);
            helper.assertTrue(!chest.isEmpty(), "Die Truhe bleibt leer");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void pipesFeedFuelAndDrainStorage(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, 1, 0);
        anchor.setEnergyForTest(0);
        IItemHandler pipe = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(ANCHOR), Direction.DOWN);
        helper.assertTrue(pipe != null && pipe.insertItem(0, new ItemStack(Items.CHARCOAL, 3), false).isEmpty(), "Holzkohle wird nicht angenommen");
        helper.assertTrue(pipe.insertItem(0, new ItemStack(Items.COBBLESTONE), false).getCount() == 1, "Bruchstein ist kein Brennstoff");
        helper.assertTrue(helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(ANCHOR), Direction.NORTH).receiveEnergy(500, false) == 500, "Strom");
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(anchor.energy() > 40_000, "Strom aus Holzkohle: " + anchor.energy());
            anchor.open();
            anchor.setRunForTest(RiftMath.RELIC_DEPTH + 1, 5);
            anchor.secure();
            boolean relic = false;
            for (int slot = 1; slot < pipe.getSlots(); slot++) {
                relic |= pipe.extractItem(slot, 64, false).is(ModContent.RELICS.getFirst());
            }
            helper.assertTrue(relic && total(anchor.store()) == 0, "Das Lager lässt sich nicht leeren");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void untyingAKnotCalmsAndPops(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, 3, 0);
        anchor.setOpening(10);
        anchor.open();
        anchor.setRunForTest(10, 50);
        KnotEntity knot = KnotEntity.create(helper.getLevel(), anchor.getBlockPos(), 0xFFFFFF, anchor.riftCenter(), anchor.getBlockPos().getCenter().add(0, 1, 2));
        KnotEntity ignored = KnotEntity.create(helper.getLevel(), anchor.getBlockPos(), 0xFFFFFF, anchor.riftCenter(), anchor.getBlockPos().getCenter().add(1, 1, 2));
        helper.getLevel().addFreshEntity(knot);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        knot.hurt(helper.getLevel().damageSources().playerAttack(player), 1);
        helper.assertTrue(knot.isRemoved() && anchor.instability() < 45, "Unruhe " + anchor.instability());
        helper.assertItemEntityPresent(ModContent.SHARD.get(), ANCHOR.above(), 8);
        helper.getLevel().addFreshEntity(ignored);
        double[] before = {0};
        helper.runAfterDelay(KnotEntity.LIFETIME - 3, () -> before[0] = anchor.instability());
        helper.runAfterDelay(KnotEntity.LIFETIME + 3, () -> {
            helper.assertTrue(ignored.isRemoved() && anchor.instability() > before[0] + 0.5, "Kein Beben: " + before[0] + " zu " + anchor.instability());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void loopsRecordRepeatAndStack(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, 4, 0);
        int slot = AnchorBlockEntity.FIRST_LOOP_SLOT;
        anchor.items().setStackInSlot(slot, ModContent.SPOOL.toStack());
        helper.assertTrue(!anchor.items().isItemValid(slot + 2, ModContent.SPOOL.toStack()), "Stufe 4 hat nur zwei Plätze");
        anchor.setOpening(100);
        anchor.open();
        helper.runAfterDelay(100, () -> {
            anchor.secure();
            ItemStack spool = anchor.items().getStackInSlot(slot);
            LoopData loop = spool.get(ModContent.LOOP.get());
            helper.assertTrue(loop != null && loop.rate() > 2, "Nichts aufgenommen");
            CraftingInput grid = CraftingInput.of(2, 1, List.of(spool.copy(), spool.copy()));
            ItemStack both = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel())
                    .orElseThrow().value().assemble(grid, helper.getLevel().registryAccess());
            LoopData stacked = both.get(ModContent.LOOP.get());
            helper.assertTrue(stacked != null && stacked.layers() == 2 && Math.abs(stacked.rate() - 2 * loop.rate()) < 1e-6, "Stapeln klappt nicht");
            long before = total(anchor.store());
            helper.runAfterDelay(300, () -> {
                long made = total(anchor.store()) - before;
                double expected = loop.rate() * RiftMath.LOOP_SPEED * 15;
                helper.assertTrue(made > expected * 0.4 && made <= expected * 1.2, "Schleife brachte " + made + ", erwartet " + expected);
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void turningNeedsDepthAndPaysForever(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, 5, 5);
        anchor.items().setStackInSlot(AnchorBlockEntity.IGNITER_SLOT, ModContent.IGNITER.toStack());
        anchor.setOpening(100);
        helper.assertTrue(anchor.open() && anchor.armed(), "Zünder macht nicht scharf");
        helper.runAfterDelay(60, () -> {
            long before = total(anchor.haul());
            anchor.setRunForTest(RiftMath.TURNING_DEPTH + 5, 200);
            helper.runAfterDelay(2, () -> {
                helper.assertTrue(anchor.turns() == 1 && count(anchor.store(), ModContent.MOMENT.get()) >= 4, "Keine Zeitenwende");
                helper.assertTrue(total(anchor.store()) >= before * 5, "Beute: " + total(anchor.store()) + " aus " + before);
                helper.assertTrue(anchor.items().getStackInSlot(AnchorBlockEntity.IGNITER_SLOT).isEmpty(), "Der Zünder bleibt liegen");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void pylonsAreFoundAndKeepCalm(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, 1, 0);
        for (int i = 0; i < 5; i++) {
            helper.setBlock(new BlockPos(2 + i * 2, 2, 12), ModContent.STABILIZERS.get(i == 0 ? 2 : 0).get());
        }
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(anchor.pylons().size() == RiftMath.MAX_STABILIZERS && anchor.pylons().getFirst().mark() == 3, "Pfeiler: " + anchor.pylons());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void redstoneOpensAndSecures(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, 1, 0);
        helper.runAfterDelay(2, () -> helper.setBlock(ANCHOR.east(), Blocks.REDSTONE_BLOCK));
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(anchor.isOpen(), "Redstone öffnet nicht");
            helper.setBlock(ANCHOR.east(), Blocks.AIR);
        });
        helper.runAfterDelay(35, () -> {
            helper.assertTrue(!anchor.isOpen(), "Redstone sichert nicht");
            helper.succeed();
        });
    }

    /** Abbauen nimmt Lager, Rahmen und Schleifen mit. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void breakingKeepsEverything(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, 3, 2);
        anchor.setTurnsForTest(2);
        anchor.open();
        anchor.setRunForTest(RiftMath.RELIC_DEPTH + 1, 5);
        anchor.secure();
        List<ItemStack> drops = Block.getDrops(helper.getBlockState(ANCHOR), helper.getLevel(), anchor.getBlockPos(), anchor);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().has(DataComponents.BLOCK_ENTITY_DATA), "Drops: " + drops);
        helper.setBlock(ANCHOR, Blocks.AIR);
        helper.setBlock(ANCHOR, ModContent.ANCHOR.get());
        AnchorBlockEntity fresh = helper.getBlockEntity(ANCHOR);
        drops.getFirst().get(DataComponents.BLOCK_ENTITY_DATA).loadInto(fresh, helper.getLevel().registryAccess());
        helper.assertTrue(fresh.tier() == 3 && fresh.turns() == 2 && count(fresh.store(), ModContent.RELICS.get(2).get()) == 1, "Etwas ging verloren");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void menuTakesDiscardsAndShiftClicks(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, 1, 0);
        anchor.open();
        anchor.setRunForTest(RiftMath.RELIC_DEPTH + 1, 5);
        anchor.secure();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().setItem(0, ModContent.PULL.toStack(3));
        player.getInventory().setItem(1, new ItemStack(Items.CHARCOAL, 5));
        AnchorMenu menu = new AnchorMenu(1, player.getInventory(), anchor);
        ItemStack relic = ModContent.RELICS.getFirst().toStack();
        menu.clickStore(player, relic, StoreClickPayload.TAKE_TO_INVENTORY);
        helper.assertTrue(player.getInventory().contains(relic), "Relikt kommt nicht ins Inventar");
        int hotbar = menu.slots.size() - 9;
        menu.quickMoveStack(player, hotbar);
        menu.quickMoveStack(player, hotbar + 1);
        helper.assertTrue(anchor.upgrades(UpgradeType.PULL) == 3 && anchor.items().getStackInSlot(AnchorBlockEntity.FUEL_SLOT).getCount() == 5, "Umschaltklick sortiert falsch ein");
        ItemStack shard = ModContent.SHARD.toStack();
        menu.clickStore(player, shard, StoreClickPayload.TOGGLE_DROPPED);
        helper.assertTrue(anchor.store().find(shard).dropped(), "Wegwerfen geht nicht");
        helper.assertTrue(menu.clickMenuButton(player, 40) && anchor.opening() == 40, "Regler kommt nicht an");
        helper.succeed();
    }

    /** Alles, was das Modpack aus dieser Mine erwartet und was es ohne andere Mods schon gibt. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void everyVanillaResourceIsThere(GameTestHelper helper) {
        List<Item> icons = Epochs.INSTANCE.all().stream().filter(e -> e.epoch().minTier() <= 5).flatMap(e -> e.sources().stream()).map(s -> s.icon().getItem()).toList();
        Stream.of("coal_ore", "copper_ore", "iron_ore", "gold_ore", "redstone_ore", "lapis_ore", "nether_quartz_ore", "netherrack", "magma_block", "glowstone", "soul_soil", "clay",
                "sand", "gravel", "moss_block", "packed_ice", "diamond_ore", "emerald_ore", "amethyst_block", "obsidian", "end_stone", "ancient_debris").forEach(name -> {
                    Item item = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace(name));
                    helper.assertTrue(icons.contains(item), "Fehlt: " + name);
                });
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void everyRecipeLoads(GameTestHelper helper) {
        long recipes = helper.getLevel().getRecipeManager().getRecipes().stream().filter(r -> r.id().getNamespace().equals(Zeitriss.ID)).count();
        helper.assertTrue(recipes == 20, "Rezepte: " + recipes);
        helper.assertTrue(helper.getLevel().getServer().getAdvancements().getAllAdvancements().stream().filter(a -> a.id().getNamespace().equals(Zeitriss.ID)).count() == 9, "Fortschritte");
        helper.succeed();
    }
}
