package io.github.stanis360.sternweber.test;

import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.Sternweber;
import io.github.stanis360.sternweber.block.LoomBlock;
import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.item.OwnSpells;
import io.github.stanis360.sternweber.item.WandData;
import io.github.stanis360.sternweber.logic.Constellation;
import io.github.stanis360.sternweber.logic.Shape;
import io.github.stanis360.sternweber.logic.Star;
import io.github.stanis360.sternweber.logic.StarColor;
import io.github.stanis360.sternweber.logic.StarMath;
import io.github.stanis360.sternweber.logic.Upgrade;
import io.github.stanis360.sternweber.magic.Casting;
import io.github.stanis360.sternweber.magic.Rain;
import io.github.stanis360.sternweber.magic.Weaving;
import io.github.stanis360.sternweber.net.LoomPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts.
 * Jeder Test hat seine eigene Gruppe und räumt auf, weil Webstühle weit über das Testfeld hinaus wirken.
 */
@GameTestHolder(Sternweber.ID)
@PrefixGameTestTemplate(false)
public final class LoomGameTests {
    private static final BlockPos LOOM = new BlockPos(8, 2, 8);

    private LoomGameTests() {}

    private static LoomBlockEntity placeLoom(GameTestHelper helper) {
        helper.setBlock(LOOM, ModContent.LOOM.get());
        return helper.getBlockEntity(LOOM);
    }

    private static void finish(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 16, 6, 16)) {
            helper.setBlock(pos, Blocks.AIR);
        }
        helper.killAllEntities();
        helper.succeed();
    }

    /** Hängt ein Sternbild der gewünschten Form direkt an den Himmel. */
    private static Constellation draw(LoomBlockEntity loom, Shape shape, StarColor color, int size) {
        int[][] links = switch (shape) {
            case TRIANGLE -> new int[][] {{0, 1}, {1, 2}, {2, 0}};
            case RING -> new int[][] {{0, 1}, {1, 2}, {2, 3}, {3, 0}};
            case CROWN -> new int[][] {{0, 1}, {0, 2}, {0, 3}};
            case HOURGLASS -> new int[][] {{0, 1}, {1, 2}, {2, 0}, {2, 3}, {3, 4}, {4, 2}};
            case CHAIN -> new int[][] {{0, 1}, {1, 2}};
            case KITE -> new int[][] {{0, 1}, {1, 2}, {2, 0}, {2, 3}};
        };
        for (int[] link : links) {
            for (int cell : link) {
                if (loom.sky().star(cell) == null) {
                    loom.sky().put(new Star(cell, 0, color, size, true));
                }
            }
            loom.sky().toggleLink(link[0], link[1]);
        }
        Constellation result = loom.sky().constellations().getFirst();
        if (result.shape() != shape) {
            throw new IllegalStateException("Form " + result.shape() + " statt " + shape);
        }
        return result;
    }

    @GameTest(batch = "1", template = "empty", timeoutTicks = 700)
    public static void baitAttractsItsColor(GameTestHelper helper) {
        LoomBlockEntity loom = placeLoom(helper);
        loom.items().setStackInSlot(LoomBlockEntity.BAIT_SLOT, new ItemStack(Items.REDSTONE, 2));
        helper.runAfterDelay(420, () -> {
            helper.assertTrue(loom.pouch().count(StarColor.RED, 1) == 2, "Zwei rote Sterne erwartet");
            helper.assertTrue(loom.items().getStackInSlot(LoomBlockEntity.BAIT_SLOT).isEmpty(), "Köder muss verbraucht sein");
            loom.act(new LoomPayload(LoomPayload.Action.PLACE, 5, StarColor.RED.ordinal() << 4 | 1));
            helper.assertTrue(loom.sky().stars().size() == 1 && loom.pouch().count(StarColor.RED, 1) == 1, "Stern hängt nicht");
            loom.act(new LoomPayload(LoomPayload.Action.PLACE, 6, StarColor.BLUE.ordinal() << 4 | 9));
            loom.act(new LoomPayload(LoomPayload.Action.PLACE, 9999, StarColor.RED.ordinal() << 4 | 1));
            helper.assertTrue(loom.sky().stars().size() == 1, "Sterne aus dem Nichts");
            double before = loom.light();
            helper.runAfterDelay(20, () -> {
                double expected = 20 * loom.lightPerTick();
                helper.assertTrue(Math.abs(loom.light() - before - expected) < expected * 0.1, "Licht: " + (loom.light() - before));
                finish(helper);
            });
        });
    }

    @GameTest(batch = "2", template = "empty", timeoutTicks = 400)
    public static void crownFillsTheChestNextToIt(GameTestHelper helper) {
        LoomBlockEntity loom = placeLoom(helper);
        helper.setBlock(LOOM.east(), Blocks.CHEST);
        Constellation crown = draw(loom, Shape.CROWN, StarColor.BLUE, 5);
        double expected = StarMath.itemsPerTick(loom.power(crown)) * 300;
        helper.runAfterDelay(300, () -> {
            ChestBlockEntity chest = helper.getBlockEntity(LOOM.east());
            int count = 0;
            for (int i = 0; i < chest.getContainerSize(); i++) {
                count += chest.getItem(i).getCount();
            }
            helper.assertTrue(count >= expected * 0.8 && count <= expected * 5, "Gegenstände: " + count + ", Würfe " + expected);
            finish(helper);
        });
    }

    @GameTest(batch = "3", template = "empty", timeoutTicks = 200)
    public static void hugeCrownStopsWhenFull(GameTestHelper helper) {
        LoomBlockEntity loom = placeLoom(helper);
        draw(loom, Shape.CROWN, StarColor.RED, StarMath.MAX_SIZE);
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(loom.status() == LoomBlockEntity.Status.FULL, "Status: " + loom.status());
            for (int i = LoomBlockEntity.FIRST_OUTPUT; i < LoomBlockEntity.SLOTS; i++) {
                ItemStack stack = loom.items().getStackInSlot(i);
                helper.assertTrue(stack.getCount() <= stack.getMaxStackSize(), "Stapel zu groß: " + stack);
            }
            finish(helper);
        });
    }

    @GameTest(batch = "4", template = "empty", timeoutTicks = 400)
    public static void ringWeavesItemsFromPipes(GameTestHelper helper) {
        LoomBlockEntity loom = placeLoom(helper);
        draw(loom, Shape.RING, StarColor.GOLD, 6);
        var handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(LOOM), Direction.UP);
        helper.assertTrue(handler != null, "Kein Anschluss für Rohre");
        ItemStack iron = new ItemStack(Items.IRON_INGOT, 42);
        int fits = 0;
        for (int i = 0; i < handler.getSlots(); i++) {
            fits += iron.getCount() - handler.insertItem(i, iron, true).getCount();
        }
        helper.assertTrue(fits == 42 * 3, "Eisen passt vor dem ersten Einlegen in jeden Zutatenplatz: " + fits);
        handler.insertItem(LoomBlockEntity.FIRST_INPUT, iron, false);
        helper.assertTrue(handler.insertItem(LoomBlockEntity.FIRST_INPUT + 1, iron, true).getCount() == 42, "Zweiter Platz muss frei bleiben");
        helper.assertTrue(handler.insertItem(LoomBlockEntity.FIRST_INPUT + 1, new ItemStack(Items.STICK), true).getCount() == 1, "Stock darf nicht hinein");
        helper.succeedWhen(() -> {
            helper.assertTrue(loom.items().getStackInSlot(LoomBlockEntity.FIRST_INPUT).getCount() == 2, "Rest: 2 Eisen");
            helper.assertTrue(loom.items().getStackInSlot(LoomBlockEntity.FIRST_OUTPUT).is(Items.GOLD_INGOT), "Kein Gold");
            helper.assertTrue(loom.items().getStackInSlot(LoomBlockEntity.FIRST_OUTPUT).getCount() == 10, "10 Gold erwartet");
            helper.setBlock(LOOM, Blocks.AIR);
        });
    }

    @GameTest(batch = "16", template = "empty", timeoutTicks = 400)
    public static void preciousItemsTakeLonger(GameTestHelper helper) {
        LoomBlockEntity loom = placeLoom(helper);
        draw(loom, Shape.RING, StarColor.GOLD, 8);
        loom.items().setStackInSlot(LoomBlockEntity.FIRST_INPUT, new ItemStack(Items.COAL, 64));
        helper.runAfterDelay(20, () -> helper.assertTrue(loom.items().getStackInSlot(LoomBlockEntity.FIRST_OUTPUT).isEmpty(), "Diamanten kommen zu schnell"));
        helper.succeedWhen(() -> {
            helper.assertTrue(loom.items().getStackInSlot(LoomBlockEntity.FIRST_INPUT).isEmpty(), "Kohle ist noch da");
            helper.assertTrue(loom.items().getStackInSlot(LoomBlockEntity.FIRST_OUTPUT).is(Items.DIAMOND)
                    && loom.items().getStackInSlot(LoomBlockEntity.FIRST_OUTPUT).getCount() == 2, "2 Diamanten erwartet");
            helper.setBlock(LOOM, Blocks.AIR);
        });
    }

    @GameTest(batch = "5", template = "empty")
    public static void redSmeltsAndWhiteEnchants(GameTestHelper helper) {
        var level = helper.getLevel();
        Weaving.Result smelted = Weaving.find(level, new ItemStack(Items.RAW_IRON), StarColor.RED, 1);
        helper.assertTrue(smelted != null && smelted.stack().is(Items.IRON_INGOT), "Roheisen wird nicht geschmolzen");
        Weaving.Result enchanted = Weaving.find(level, new ItemStack(Items.DIAMOND_PICKAXE), StarColor.WHITE, 6);
        helper.assertTrue(enchanted != null && enchanted.stack().isEnchanted(), "Spitzhacke wird nicht verzaubert");
        Weaving.Result book = Weaving.find(level, new ItemStack(Items.BOOK), StarColor.WHITE, 3);
        helper.assertTrue(book != null && book.stack().is(Items.ENCHANTED_BOOK), "Buch wird nicht verzaubert");
        helper.assertTrue(Weaving.find(level, new ItemStack(Items.GOLD_INGOT), StarColor.GOLD, 5) == null, "Netherit braucht Stufe 6");
        helper.assertTrue(Weaving.find(level, enchanted.stack(), StarColor.WHITE, 6) == null, "Verzaubertes bleibt, wie es ist");
        helper.succeed();
    }

    /** Fehlende Beutetabellen fallen sonst nicht auf, weil Minecraft dafür eine leere Tabelle nimmt. */
    @GameTest(batch = "6", template = "empty")
    public static void everyCrownHasLoot(GameTestHelper helper) {
        for (StarColor color : StarColor.values()) {
            for (int spellLevel : new int[] {1, 5, 10}) {
                for (int i = 0; i < 60; i++) {
                    helper.assertTrue(!Rain.roll(helper.getLevel(), color, spellLevel).isEmpty(), "Leere Beute: " + color + " Stufe " + spellLevel);
                }
            }
        }
        for (StarColor color : StarColor.values()) {
            long recipes = helper.getLevel().getRecipeManager().getAllRecipesFor(ModContent.WEAVING.get()).stream()
                    .filter(r -> r.value().color() == color && r.value().ingredient().getItems().length > 0).count();
            helper.assertTrue(recipes >= 4, "Verwandlungen " + color + ": " + recipes);
        }
        helper.succeed();
    }

    @GameTest(batch = "7", template = "empty", timeoutTicks = 200)
    public static void triangleLetsPlayersFly(GameTestHelper helper) {
        LoomBlockEntity loom = placeLoom(helper);
        draw(loom, Shape.TRIANGLE, StarColor.VIOLET, 1);
        Player player = helper.makeMockServerPlayerInLevel();
        player.moveTo(helper.absoluteVec(new Vec3(5, 2, 5)));
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(player.hasEffect(ModContent.STAR_FLIGHT), "Kein Sternenflug");
            helper.assertTrue(player.getAttributeValue(NeoForgeMod.CREATIVE_FLIGHT) > 0, "Fliegen ist nicht erlaubt");
            player.removeAllEffects();
            loom.sky().toggleConstellation(0);
            helper.runAfterDelay(85, () -> {
                helper.assertFalse(player.hasEffect(ModContent.STAR_FLIGHT), "Ausgeschaltetes Sternbild wirkt weiter");
                player.discard();
                finish(helper);
            });
        });
    }

    @GameTest(batch = "8", template = "empty", timeoutTicks = 300)
    public static void hourglassSpeedsUpFurnaces(GameTestHelper helper) {
        LoomBlockEntity loom = placeLoom(helper);
        draw(loom, Shape.HOURGLASS, StarColor.RED, 6);
        BlockPos pos = new BlockPos(3, 2, 3);
        helper.setBlock(pos, Blocks.FURNACE);
        FurnaceBlockEntity furnace = helper.getBlockEntity(pos);
        furnace.setItem(0, new ItemStack(Items.RAW_IRON, 64));
        furnace.setItem(1, new ItemStack(Items.COAL_BLOCK, 1));
        helper.runAfterDelay(250, () -> {
            // Ohne Hilfe wäre nach 250 Ticks genau ein Barren fertig.
            int bars = furnace.getItem(2).getCount();
            helper.assertTrue(bars >= 4 && bars <= 7, "Barren: " + bars);
            finish(helper);
        });
    }

    @GameTest(batch = "9", template = "empty", timeoutTicks = 700)
    public static void hourglassGrowsPlants(GameTestHelper helper) {
        LoomBlockEntity loom = placeLoom(helper);
        draw(loom, Shape.HOURGLASS, StarColor.GREEN, 10);
        for (int x = 2; x < 7; x++) {
            helper.setBlock(new BlockPos(x, 1, 3), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
            helper.setBlock(new BlockPos(x, 2, 3), Blocks.WHEAT);
        }
        helper.setBlock(new BlockPos(4, 1, 4), Blocks.WATER);
        helper.setBlock(new BlockPos(4, 3, 4), Blocks.GLOWSTONE);
        helper.runAfterDelay(650, () -> {
            int age = 0;
            for (int x = 2; x < 7; x++) {
                age += helper.getBlockState(new BlockPos(x, 2, 3)).getValue(CropBlock.AGE);
            }
            // Ohne Hilfe wächst in dieser Zeit fast nichts, im Schnitt 0,2 Stufen zusammen.
            helper.assertTrue(age >= 4, "Wachstum zusammen: " + age);
            finish(helper);
        });
    }

    @GameTest(batch = "10", template = "empty", timeoutTicks = 300)
    public static void violetChainCollectsLoot(GameTestHelper helper) {
        LoomBlockEntity loom = placeLoom(helper);
        draw(loom, Shape.CHAIN, StarColor.VIOLET, 8);
        for (int i = 0; i < 6; i++) {
            helper.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(3 + i, 2, 3));
        }
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(4, 2, 12));
        helper.runAfterDelay(200, () -> {
            helper.assertEntityNotPresent(EntityType.CREEPER);
            helper.assertTrue(pig.isAlive() && pig.getHealth() == pig.getMaxHealth(), "Schwein: Leben " + pig.getHealth() + ", entfernt " + pig.getRemovalReason()
                    + ", zuletzt verletzt durch " + pig.getLastDamageSource() + ", bei " + helper.relativeVec(pig.position()));
            helper.assertItemEntityNotPresent(Items.GUNPOWDER);
            helper.assertTrue(loom.items().getStackInSlot(LoomBlockEntity.FIRST_OUTPUT).is(Items.GUNPOWDER), "Kein Schwarzpulver im Webstuhl");
            finish(helper);
        });
    }

    @GameTest(batch = "11", template = "empty", timeoutTicks = 100)
    public static void brokenLoomKeepsItsSky(GameTestHelper helper) {
        LoomBlockEntity loom = placeLoom(helper);
        draw(loom, Shape.KITE, StarColor.WHITE, 3);
        loom.addLight(1000);
        helper.assertTrue(loom.buy(Upgrade.PLACES), "Kraft lässt sich nicht kaufen");
        helper.assertFalse(loom.buy(Upgrade.SIZE), "Zu teure Kraft gekauft");
        loom.items().setStackInSlot(LoomBlockEntity.FIRST_OUTPUT, new ItemStack(Items.DIAMOND, 5));
        double light = loom.light();
        var drops = Block.getDrops(helper.getBlockState(LOOM), helper.getLevel(), helper.absolutePos(LOOM), loom);
        helper.assertTrue(drops.size() == 1, "Genau ein Gegenstand erwartet: " + drops);
        helper.setBlock(LOOM, Blocks.AIR);
        helper.setBlock(LOOM, ModContent.LOOM.get());
        net.minecraft.world.item.BlockItem.updateCustomBlockEntityTag(helper.getLevel(), null, helper.absolutePos(LOOM), drops.getFirst());
        LoomBlockEntity copy = helper.getBlockEntity(LOOM);
        helper.assertTrue(copy.sky().constellations().getFirst().shape() == Shape.KITE, "Sternbild verloren");
        helper.assertTrue(copy.light() == light && copy.upgrade(Upgrade.PLACES) == 1, "Licht oder Kräfte verloren");
        helper.assertTrue(copy.items().getStackInSlot(LoomBlockEntity.FIRST_OUTPUT).getCount() == 5, "Vorrat verloren");
        finish(helper);
    }

    @GameTest(batch = "12", template = "empty", timeoutTicks = 100)
    public static void newSkyGivesOriginLight(GameTestHelper helper) {
        LoomBlockEntity loom = placeLoom(helper);
        draw(loom, Shape.TRIANGLE, StarColor.RED, 2);
        helper.assertFalse(loom.newSky(), "Neuer Himmel ohne genug Licht");
        loom.addLight(StarMath.lightForOrigin(2) + 1);
        loom.buy(Upgrade.GLOW);
        helper.assertTrue(loom.newSky() && loom.origin() == 2, "Urlicht: " + loom.origin());
        helper.assertTrue(loom.addPrism() && Math.abs(loom.bonus() - 1.5) < 1e-9, "Prisma und Urlicht zusammen: " + loom.bonus());
        helper.assertTrue(loom.sky().stars().isEmpty() && loom.light() == 0 && loom.upgrade(Upgrade.GLOW) == 0, "Nicht zurückgesetzt");
        finish(helper);
    }

    @GameTest(batch = "13", template = "empty", timeoutTicks = 300)
    public static void wandCastsForLight(GameTestHelper helper) {
        LoomBlockEntity loom = placeLoom(helper);
        draw(loom, Shape.TRIANGLE, StarColor.GREEN, 1);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new Vec3(5, 2, 5)));
        ItemStack wand = ModContent.WAND.toStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, wand);
        wand.set(ModContent.WAND_DATA.get(), new WandData(GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(LOOM)), 0, 0, java.util.List.of(), OwnSpells.NONE, -1));
        wand.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertFalse(player.hasEffect(MobEffects.REGENERATION), "Zauber ohne Licht");
        loom.addLight(100);
        double before = loom.light();
        wand.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.hasEffect(MobEffects.REGENERATION), "Zauber wirkt nicht");
        helper.assertTrue(before - loom.light() == StarMath.castCost(Shape.TRIANGLE, 1), "Kosten: " + (before - loom.light()));
        helper.assertTrue(wand.get(ModContent.WAND_DATA.get()).spells().size() == 1, "Stab kennt den Zauber nicht");
        finish(helper);
    }

    @GameTest(batch = "14", template = "empty", timeoutTicks = 300)
    public static void kiteRaisesLandAroundBuildings(GameTestHelper helper) {
        LoomBlockEntity loom = placeLoom(helper);
        Constellation kite = draw(loom, Shape.KITE, StarColor.GREEN, 1);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new Vec3(8, 20, 8)));
        // Geradeaus nach unten auf den Glasblock schauen.
        player.setXRot(90);
        BlockPos target = new BlockPos(8, 12, 8);
        helper.setBlock(target, Blocks.GLASS);
        helper.assertTrue(Casting.cast(helper.getLevel(), player, kite, 1) == null, "Insel entsteht nicht");
        helper.runAfterDelay(120, () -> {
            helper.assertBlockPresent(Blocks.GLASS, target);
            helper.assertBlockPresent(Blocks.GRASS_BLOCK, target.north());
            for (BlockPos pos : BlockPos.betweenClosed(2, 7, 2, 14, 20, 14)) {
                helper.setBlock(pos, Blocks.AIR);
            }
            finish(helper);
        });
    }

    /** Im fertigen Spiel darf keine Form ohne Wirkung sein: Jeder Zauber muss mit einem Ziel klappen. */
    @GameTest(batch = "15", template = "empty", timeoutTicks = 400)
    public static void everySpellCanBeCast(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new Vec3(8.5, 4, 8.5)));
        player.setXRot(90);
        for (Shape shape : new Shape[] {Shape.TRIANGLE, Shape.CROWN, Shape.CHAIN}) {
            for (StarColor color : StarColor.values()) {
                helper.setBlock(LOOM, Blocks.AIR);
                LoomBlockEntity loom = placeLoom(helper);
                Constellation c = draw(loom, shape, color, 2);
                String problem = Casting.cast(helper.getLevel(), player, c, 2);
                helper.assertTrue(problem == null, shape + " " + color + ": " + problem);
            }
        }
        helper.assertTrue(helper.getBlockState(LOOM).getValue(LoomBlock.FACING) == Direction.NORTH, "Webstuhl fehlt");
        helper.runAfterDelay(150, () -> {
            helper.assertTrue(!helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    player.getBoundingBox().inflate(16)).isEmpty(), "Meteore bringen nichts");
            finish(helper);
        });
    }
}
