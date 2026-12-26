package io.github.stanis360.schwarzesloch.test;

import io.github.stanis360.schwarzesloch.ModContent;
import io.github.stanis360.schwarzesloch.SchwarzesLoch;
import io.github.stanis360.schwarzesloch.block.HoleBlockEntity;
import io.github.stanis360.schwarzesloch.block.LootStore;
import io.github.stanis360.schwarzesloch.fusion.FusionRecipe;
import io.github.stanis360.schwarzesloch.fusion.TransformRecipe;
import io.github.stanis360.schwarzesloch.item.ShadowData;
import io.github.stanis360.schwarzesloch.item.ShadowItem;
import io.github.stanis360.schwarzesloch.item.UpgradeType;
import io.github.stanis360.schwarzesloch.logic.HoleMath;
import io.github.stanis360.schwarzesloch.menu.HoleMenu;
import io.github.stanis360.schwarzesloch.net.LootClickPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(SchwarzesLoch.ID)
@PrefixGameTestTemplate(false)
public final class HoleGameTests {
    private static final BlockPos HOLE = new BlockPos(8, 2, 8);
    private static final int ROUND = HoleMath.CYCLE_TICKS;

    private HoleGameTests() {}

    private static HoleBlockEntity place(GameTestHelper helper, int stage) {
        helper.setBlock(HOLE, ModContent.HOLE.get());
        HoleBlockEntity hole = helper.getBlockEntity(HOLE);
        if (stage > 1) {
            hole.items().setStackInSlot(HoleBlockEntity.FIRST_UPGRADE_SLOT, ModContent.RINGS.get(stage - 2).toStack());
        }
        hole.setMass(hole.massCapacity());
        hole.setEnergy(hole.energyCapacity());
        return hole;
    }

    private static void shadow(HoleBlockEntity hole, int slot, EntityType<?> type, int level) {
        hole.items().setStackInSlot(slot, ShadowItem.of(EntityType.getKey(type), HoleMath.killsForLevel(level)));
    }

    private static void upgrade(HoleBlockEntity hole, UpgradeType type, ItemStack stack) {
        hole.items().setStackInSlot(HoleBlockEntity.FIRST_UPGRADE_SLOT + type.ordinal(), stack);
    }

    private static long count(HoleBlockEntity hole, Item item) {
        LootStore.Entry entry = hole.loot().find(new ItemStack(item));
        return entry == null ? 0 : entry.count();
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void cobbleGrowsAHoleAndPipesFeedIt(GameTestHelper helper) {
        helper.setBlock(HOLE, ModContent.HOLE.get());
        HoleBlockEntity hole = helper.getBlockEntity(HOLE);
        IItemHandler pipe = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(HOLE), Direction.UP);
        helper.assertTrue(pipe != null && hole.stage() == 0, "Neuer Sockel ist nicht leer");
        helper.assertTrue(pipe.insertItem(0, new ItemStack(Items.COBBLESTONE, 64), true).isEmpty() && hole.mass() == 0, "Simulieren darf nichts fressen");
        pipe.insertItem(0, new ItemStack(Items.COBBLESTONE, 64), false);
        helper.assertTrue(hole.stage() == 1 && hole.mass() == 64, "Masse: " + hole.mass());
        for (int i = 0; i < 3; i++) {
            pipe.insertItem(0, new ItemStack(Items.COBBLESTONE, 64), false);
        }
        helper.assertTrue(pipe.insertItem(0, new ItemStack(Items.COBBLESTONE, 64), false).getCount() == 64, "Ein volles kleines Loch muss ablehnen");
        helper.assertTrue(pipe.insertItem(0, ModContent.DARK_MATTER.toStack(), false).getCount() == 1, "Dunkle Materie darf nicht gefressen werden");
        helper.succeed();
    }

    /** Ein Rezept vom Typ transform verwandelt, statt zu fressen, und nimmt nur an, wofür Strom, Größe und Platz reichen. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void transformsInsteadOfEating(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        var all = new ArrayList<>(recipes.getRecipes());
        all.add(new RecipeHolder<>(SchwarzesLoch.id("test_transform"), new TransformRecipe(Ingredient.of(Items.HEART_OF_THE_SEA), new ItemStack(Items.CONDUIT), 3, 10_000_000)));
        recipes.replaceRecipes(all);
        HoleBlockEntity hole = place(helper, 3);
        IItemHandler pipe = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(HOLE), Direction.UP);
        ItemStack hearts = new ItemStack(Items.HEART_OF_THE_SEA, 10);
        long mass = hole.mass();
        helper.assertTrue(pipe.insertItem(0, hearts, true).getCount() == 6 && hole.energy() == 40_000_000, "Simulieren darf nichts ändern");
        helper.assertTrue(pipe.insertItem(0, hearts, false).getCount() == 6, "Strom reicht für genau vier");
        helper.assertTrue(count(hole, Items.CONDUIT) == 4 && hole.energy() == 0 && hole.mass() == mass, "Verwandelt: " + count(hole, Items.CONDUIT));
        helper.assertTrue(pipe.insertItem(0, hearts, false).getCount() == 10 && !hole.accepts(hearts), "Ohne Strom muss das Loch ablehnen");
        hole.setEnergy(20_000_000);
        helper.spawnItem(Items.HEART_OF_THE_SEA, new Vec3(11, 3, 8.5)).setItem(hearts.copyWithCount(2));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(count(hole, Items.CONDUIT) == 6, "Hingeworfenes wird nicht verwandelt")).thenExecute(() -> {
            hole.items().setStackInSlot(HoleBlockEntity.FIRST_UPGRADE_SLOT, ModContent.RINGS.get(0).toStack());
            hole.setEnergy(hole.energyCapacity());
            helper.assertTrue(pipe.insertItem(0, hearts, false).getCount() == 10, "Ein zu kleines Loch muss ablehnen");
        }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void swallowsThrownCobbleButNoGear(GameTestHelper helper) {
        helper.setBlock(HOLE, ModContent.HOLE.get());
        HoleBlockEntity hole = helper.getBlockEntity(HOLE);
        helper.spawnItem(Items.COBBLESTONE, new Vec3(11, 3, 8.5)).setItem(new ItemStack(Items.COBBLESTONE, 40));
        helper.spawnItem(Items.DIAMOND_SWORD, new Vec3(8.5, 3.2, 8.5));
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(hole.mass() == 40, "Masse: " + hole.mass());
            helper.assertItemEntityPresent(Items.DIAMOND_SWORD, HOLE.above(), 4);
            helper.succeed();
        });
    }

    /** Eine Umlaufbahn der ersten Stufe reißt genau einen Mob pro Runde auseinander. */
    @GameTest(template = "empty", timeoutTicks = 900)
    public static void zombieShadowGivesLoot(GameTestHelper helper) {
        HoleBlockEntity hole = place(helper, 1);
        shadow(hole, 0, EntityType.ZOMBIE, 1);
        long before = hole.energy();
        helper.runAfterDelay(ROUND * 4 + 2, () -> {
            ShadowData data = ShadowItem.data(hole.items().getStackInSlot(0));
            helper.assertTrue(data != null && data.kills() >= 3 && data.kills() <= 4, "Mobs: " + data);
            helper.assertTrue(hole.experience() == data.kills() * 5, "Erfahrung: " + hole.experience());
            long used = before - hole.energy();
            helper.assertTrue(used >= 3200 && used < 4200, "Strom: " + used);
            helper.assertTrue(hole.mass() < hole.massCapacity(), "Das Loch muss Masse verbrauchen");
            helper.assertTrue(hole.status() == HoleBlockEntity.Status.WORKING, "Status: " + hole.status());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void bigHoleGivesExpectedAmounts(GameTestHelper helper) {
        HoleBlockEntity hole = place(helper, 5);
        shadow(hole, 0, EntityType.WITHER, HoleMath.MAX_LEVEL);
        shadow(hole, 1, EntityType.WITHER_SKELETON, 1);
        shadow(hole, 2, EntityType.MAGMA_CUBE, 1);
        shadow(hole, 3, EntityType.SLIME, 1);
        helper.runAfterDelay(ROUND * 2 + 2, () -> {
            ShadowData wither = ShadowItem.data(hole.items().getStackInSlot(0));
            double expected = (wither.kills() - HoleMath.killsForLevel(HoleMath.MAX_LEVEL)) * HoleMath.lootFactor(HoleMath.MAX_LEVEL);
            helper.assertTrue(expected > 10 && Math.abs(count(hole, Items.NETHER_STAR) - expected) <= 15,
                    "Nethersterne: " + count(hole, Items.NETHER_STAR) + " statt " + expected);
            helper.assertTrue(count(hole, Items.BONE) > 500, "Knochen: " + count(hole, Items.BONE));
            helper.assertTrue(count(hole, Items.MAGMA_CREAM) > 100, "Magmacreme: " + count(hole, Items.MAGMA_CREAM));
            helper.assertTrue(count(hole, Items.SLIME_BALL) > 500, "Schleim: " + count(hole, Items.SLIME_BALL));
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 900)
    public static void luckMakesSkullsCommon(GameTestHelper helper) {
        HoleBlockEntity hole = place(helper, 4);
        hole.items().setStackInSlot(0, ShadowItem.of(EntityType.getKey(EntityType.WITHER_SKELETON), HoleMath.killsForLevel(HoleMath.MAX_LEVEL)));
        upgrade(hole, UpgradeType.LUCK, ModContent.LUCK.toStack(8));
        hole.setNearness(100);
        helper.runAfterDelay(ROUND * 4 + 2, () -> {
            ShadowData data = ShadowItem.data(hole.items().getStackInSlot(0));
            double share = count(hole, Items.WITHER_SKELETON_SKULL)
                    / (double) (data.kills() - HoleMath.killsForLevel(HoleMath.MAX_LEVEL)) / HoleMath.lootFactor(HoleMath.MAX_LEVEL);
            // Rechnerisch 0,025 hoch 1 / 2,2, also etwa 19 %. Ohne Glück wären es 2,5 %.
            helper.assertTrue(share > 0.07 && share < 0.35, "Schädel pro Mob: " + share);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void statusTellsWhatIsMissing(GameTestHelper helper) {
        HoleBlockEntity hole = place(helper, 1);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(hole.status() == HoleBlockEntity.Status.NO_SHADOW, "Status: " + hole.status());
            shadow(hole, 0, EntityType.ENDERMAN, 1);
            helper.runAfterDelay(2, () -> {
                helper.assertTrue(hole.status() == HoleBlockEntity.Status.TOO_SMALL, "Status: " + hole.status());
                shadow(hole, 0, EntityType.ZOMBIE, 1);
                hole.setEnergy(0);
                helper.runAfterDelay(2, () -> {
                    helper.assertTrue(hole.status() == HoleBlockEntity.Status.NO_POWER, "Status: " + hole.status());
                    hole.setMass(0);
                    helper.runAfterDelay(2, () -> {
                        helper.assertTrue(hole.status() == HoleBlockEntity.Status.EMPTY, "Status: " + hole.status());
                        helper.succeed();
                    });
                });
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 700)
    public static void unwantedLootFeedsTheHoleAndRestGoesToChest(GameTestHelper helper) {
        HoleBlockEntity hole = place(helper, 3);
        helper.setBlock(HOLE.east(), Blocks.CHEST);
        shadow(hole, 0, EntityType.SKELETON, 5);
        helper.runAfterDelay(ROUND + 10, () -> {
            LootStore.Entry bones = hole.loot().find(new ItemStack(Items.BONE));
            helper.assertTrue(bones != null && bones.count() == 0, "Knochen müssen in der Kiste liegen");
            ChestBlockEntity chest = helper.getBlockEntity(HOLE.east());
            helper.assertTrue(chest.countItem(Items.BONE) > 0 && chest.countItem(Items.ARROW) > 0, "Kiste ist leer");
            hole.loot().toggleEaten(bones);
            chest.clearContent();
            helper.runAfterDelay(ROUND * 2, () -> {
                helper.assertTrue(chest.countItem(Items.BONE) == 0 && chest.countItem(Items.ARROW) > 0, "Knochen wurden nicht gefressen");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 700)
    public static void fullStorageStopsAndPipesFreeIt(GameTestHelper helper) {
        HoleBlockEntity hole = place(helper, 1);
        shadow(hole, 0, EntityType.WITHER_SKELETON, 1);
        hole.toggleAutoOutput();
        IItemHandler pipe = hole.automationItems(Direction.NORTH);
        hole.fillForTest(new ItemStack(Items.BONE));
        hole.fillForTest(new ItemStack(Items.COAL));
        hole.fillForTest(new ItemStack(Items.WITHER_SKELETON_SKULL));
        helper.succeedWhen(() -> {
            helper.assertTrue(hole.status() == HoleBlockEntity.Status.FULL, "Status: " + hole.status());
            helper.assertTrue(pipe.extractItem(0, 64, false).getCount() == 64, "Rohr bekommt keine Beute");
        });
    }

    @GameTest(template = "empty")
    public static void fusionNeedsBothShadowsAndKeepsThem(GameTestHelper helper) {
        HoleBlockEntity hole = place(helper, 4);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        List<FusionRecipe> all = hole.fusions();
        helper.assertTrue(all.size() == 16, "Kollisionen: " + all.size());
        FusionRecipe wither = all.stream().filter(r -> r.result().equals(EntityType.getKey(EntityType.WITHER))).findFirst().orElseThrow();
        shadow(hole, 0, EntityType.WITHER_SKELETON, wither.level());
        shadow(hole, 1, EntityType.GHAST, wither.level() - 1);
        helper.assertTrue(!hole.fuse(player, wither), "Zu niedrige Stufe darf nicht reichen");
        shadow(hole, 1, EntityType.GHAST, wither.level());
        long before = hole.energy();
        helper.assertTrue(hole.fuse(player, wither), "Kollision ging nicht");
        helper.assertTrue(before - hole.energy() == wither.energy(), "Strom fehlt nicht");
        helper.assertTrue(player.getInventory().contains(s -> s.is(ModContent.SHADOW) && ShadowItem.data(s).mob().equals(wither.result())), "Kein Wither");
        helper.assertTrue(hole.hasShadow(wither.first(), 1) && hole.hasShadow(wither.second(), 1), "Schatten sind weg");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void glassTakesTheShadowAndSparesTheMob(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, ModContent.SHADOW_GLASS.toStack(2));
        LivingEntity cow = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(4, 2, 4));
        LivingEntity villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new Vec3(6, 2, 4));
        LivingEntity wither = helper.spawnWithNoFreeWill(EntityType.WITHER, new Vec3(12, 2, 12));
        for (LivingEntity target : List.of(cow, villager, wither)) {
            player.getMainHandItem().interactLivingEntity(player, target, InteractionHand.MAIN_HAND);
        }
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "Gläser übrig: " + player.getMainHandItem().getCount());
        helper.assertTrue(cow.isAlive(), "Die Kuh muss leben");
        wither.setHealth(50);
        player.getMainHandItem().interactLivingEntity(player, wither, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getInventory().countItem(ModContent.SHADOW.get()) == 2, "Schatten: " + player.getInventory().countItem(ModContent.SHADOW.get()));
        wither.discard();
        helper.succeed();
    }

    /** Zwei gleiche Öfen, einer im Umkreis der Zeitlinse. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void timeLensSpeedsUpFurnaces(GameTestHelper helper) {
        HoleBlockEntity hole = place(helper, 2);
        upgrade(hole, UpgradeType.LENS, ModContent.LENS.toStack(2));
        BlockPos near = HOLE.east(3);
        BlockPos far = new BlockPos(0, 2, 0);
        for (BlockPos pos : List.of(near, far)) {
            helper.setBlock(pos, Blocks.FURNACE);
            AbstractFurnaceBlockEntity furnace = helper.getBlockEntity(pos);
            furnace.setItem(0, new ItemStack(Items.RAW_IRON, 64));
            furnace.setItem(1, new ItemStack(Items.COAL, 64));
        }
        helper.runAfterDelay(190, () -> {
            AbstractFurnaceBlockEntity fast = helper.getBlockEntity(near);
            AbstractFurnaceBlockEntity slow = helper.getBlockEntity(far);
            helper.assertTrue(slow.getItem(2).isEmpty(), "Der ferne Ofen ist zu schnell");
            helper.assertTrue(fast.getItem(2).getCount() == 4, "Der nahe Ofen schaffte " + fast.getItem(2).getCount());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void breakingKeepsEverything(GameTestHelper helper) {
        HoleBlockEntity hole = place(helper, 3);
        shadow(hole, 0, EntityType.BLAZE, 4);
        hole.setNearness(70);
        long mass = hole.mass();
        List<ItemStack> drops = Block.getDrops(helper.getBlockState(HOLE), helper.getLevel(), helper.absolutePos(HOLE), hole);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().has(DataComponents.BLOCK_ENTITY_DATA), "Beute: " + drops);
        helper.setBlock(HOLE, Blocks.AIR);
        helper.setBlock(HOLE, ModContent.HOLE.get());
        HoleBlockEntity again = helper.getBlockEntity(HOLE);
        drops.getFirst().get(DataComponents.BLOCK_ENTITY_DATA).loadInto(again, helper.getLevel().registryAccess());
        helper.assertTrue(again.mass() == mass && again.stage() == 3 && again.nearness() == 70 && again.energy() == again.energyCapacity()
                && again.hasShadow(EntityType.getKey(EntityType.BLAZE), 4), "Inhalt ging verloren");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void energyInputWorksBeyondIntRange(GameTestHelper helper) {
        HoleBlockEntity hole = place(helper, 5);
        hole.setEnergy(0);
        IEnergyStorage input = helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(HOLE), null);
        for (int i = 0; i < 6; i++) {
            input.receiveEnergy(Integer.MAX_VALUE, false);
        }
        helper.assertTrue(hole.energy() == hole.energyCapacity() && input.receiveEnergy(100, false) == 0, "Strom: " + hole.energy());
        helper.assertTrue(input.getEnergyStored() == input.getMaxEnergyStored() && input.extractEnergy(5, false) == 0, "Anzeige falsch");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void overflowBecomesDarkMatter(GameTestHelper helper) {
        HoleBlockEntity hole = place(helper, 3);
        helper.assertTrue(hole.feed(new ItemStack(Items.NETHER_STAR), false).isEmpty(), "Großes Loch muss immer fressen");
        helper.assertTrue(count(hole, ModContent.DARK_MATTER.get()) == 8, "Dunkle Materie: " + count(hole, ModContent.DARK_MATTER.get()));
        helper.succeed();
    }

    /** Ein ME-Speicherbus an der Seite sieht die Beute, darf aber nichts hineinlegen. */
    @GameTest(template = "empty")
    public static void sidesOnlyGiveLoot(GameTestHelper helper) {
        HoleBlockEntity hole = place(helper, 3);
        hole.fillForTest(new ItemStack(Items.ENDER_PEARL));
        for (Direction side : Direction.values()) {
            IItemHandler items = hole.automationItems(side);
            boolean eats = items.insertItem(0, new ItemStack(Items.ENDER_PEARL), true).isEmpty();
            helper.assertTrue(eats == (side == Direction.UP), side + " frisst: " + eats);
            helper.assertTrue(items.getStackInSlot(0).isEmpty() == (side == Direction.UP), side + " zeigt falsche Beute");
        }
        helper.succeed();
    }

    /** Mit einem billigen Mob vorarbeiten und dann einen Boss einsetzen darf nichts bringen. */
    @GameTest(template = "empty", timeoutTicks = 700)
    public static void swappingShadowsStartsOver(GameTestHelper helper) {
        HoleBlockEntity hole = place(helper, 5);
        shadow(hole, 0, EntityType.ZOMBIE, 1);
        // Erst nach einer Ankunft gibt es sicher eine fast volle Runde Vorlauf.
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(ShadowItem.data(hole.items().getStackInSlot(0)).kills() > 0, "wartet"))
                .thenIdle(ROUND - 20)
                .thenExecute(() -> shadow(hole, 0, EntityType.WITHER, 1))
                .thenIdle(25)
                .thenExecute(() -> {
                    long kills = ShadowItem.data(hole.items().getStackInSlot(0)).kills();
                    helper.assertTrue(kills < 2, "Wither bekam " + kills + " Mobs");
                }).thenSucceed();
    }

    /** Beim Tauschen liegt kurz gar kein Ring im Sockel, davon darf nichts verloren gehen. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void swappingTheRingKeepsMassAndEnergy(GameTestHelper helper) {
        HoleBlockEntity hole = place(helper, 4);
        long mass = hole.mass();
        long energy = hole.energy();
        upgrade(hole, UpgradeType.RING, ItemStack.EMPTY);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(hole.stage() == 1 && hole.mass() == mass && hole.energy() == energy, "Masse " + hole.mass() + ", Strom " + hole.energy());
            helper.assertTrue(!hole.accepts(new ItemStack(Items.COBBLESTONE)), "Überfülltes Loch darf nichts annehmen");
            ItemStack rest = hole.insertByHand(ModContent.RINGS.getLast().toStack(2));
            helper.assertTrue(rest.getCount() == 1 && hole.ringTier() == 5 && hole.stage() == 4, "Stufe " + hole.stage());
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void menuTakesLootAndFeeds(GameTestHelper helper) {
        HoleBlockEntity hole = place(helper, 3);
        hole.feed(new ItemStack(Items.NETHER_STAR, 2), false);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        HoleMenu menu = new HoleMenu(1, player.getInventory(), hole);
        ItemStack kind = ModContent.DARK_MATTER.toStack();
        menu.clickLoot(player, kind, LootClickPayload.TAKE_TO_INVENTORY);
        helper.assertTrue(player.getInventory().countItem(kind.getItem()) == 16 && count(hole, kind.getItem()) == 0, "Beute kam nicht an");
        hole.setMass(20_000);
        long before = hole.mass();
        player.getInventory().setItem(20, new ItemStack(Items.COBBLESTONE, 64));
        int slot = menu.slots.stream().filter(s -> s.getItem().is(Items.COBBLESTONE)).findFirst().orElseThrow().index;
        menu.quickMoveStack(player, slot);
        helper.assertTrue(hole.mass() == before + 64 && player.getInventory().countItem(Items.COBBLESTONE) == 0, "Umschalt-Klick füttert nicht");
        menu.slots.get(HoleMenu.FEED_SLOT).set(new ItemStack(Items.STICK, 10));
        helper.assertTrue(hole.mass() == before + 74 && !menu.slots.get(HoleMenu.FEED_SLOT).hasItem(), "Futterplatz frisst nicht: " + hole.mass());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipesAndMassLoad(GameTestHelper helper) {
        long recipes = helper.getLevel().getRecipeManager().getRecipes().stream()
                .map(RecipeHolder::id).filter(id -> id.getNamespace().equals(SchwarzesLoch.ID)).count();
        helper.assertTrue(recipes == 28 + (ModList.get().isLoaded("mekanism") ? 2 : 0), "28 Rezepte erwartet, mit Mekanism 30, geladen: " + recipes);
        helper.assertTrue(ModContent.mass(new ItemStack(Items.COBBLESTONE)) == 1, "Bruchstein");
        helper.assertTrue(ModContent.mass(new ItemStack(Items.IRON_INGOT)) == 3, "Eisen");
        helper.assertTrue(ModContent.mass(new ItemStack(Items.NETHERITE_BLOCK)) == 4000, "Netheritblock " + ModContent.mass(new ItemStack(Items.NETHERITE_BLOCK)));
        helper.succeed();
    }
}
