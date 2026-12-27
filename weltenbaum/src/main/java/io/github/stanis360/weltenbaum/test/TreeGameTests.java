package io.github.stanis360.weltenbaum.test;

import io.github.stanis360.weltenbaum.ModContent;
import io.github.stanis360.weltenbaum.Weltenbaum;
import io.github.stanis360.weltenbaum.block.BasketBlockEntity;
import io.github.stanis360.weltenbaum.block.FruitBlock;
import io.github.stanis360.weltenbaum.block.HeartBlockEntity;
import io.github.stanis360.weltenbaum.block.TreePart;
import io.github.stanis360.weltenbaum.data.FruitLoot;
import io.github.stanis360.weltenbaum.data.Power;
import io.github.stanis360.weltenbaum.data.Powers;
import io.github.stanis360.weltenbaum.item.ScionItem;
import io.github.stanis360.weltenbaum.item.UpgradeType;
import io.github.stanis360.weltenbaum.logic.Sort;
import io.github.stanis360.weltenbaum.logic.TreeMath;
import io.github.stanis360.weltenbaum.logic.TreeShape;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Weltenbaum.ID)
@PrefixGameTestTemplate(false)
public final class TreeGameTests {
    private static final BlockPos HEART = new BlockPos(16, 1, 16);

    private TreeGameTests() {}

    private static HeartBlockEntity plant(GameTestHelper helper, int stage) {
        helper.setBlock(HEART, ModContent.HEART.get());
        HeartBlockEntity heart = helper.getBlockEntity(HEART);
        if (stage > 1) {
            heart.items().setStackInSlot(HeartBlockEntity.FIRST_UPGRADE_SLOT, ModContent.RINGS.get(stage - 2).toStack());
        }
        return heart;
    }

    private static HeartBlockEntity grownTree(GameTestHelper helper, int stage) {
        HeartBlockEntity heart = plant(helper, stage);
        heart.finishNow(helper.getLevel());
        return heart;
    }

    private static List<BlockPos> naturalBlocks(GameTestHelper helper) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 32, 33, 32)) {
            if (TreePart.grown(helper.getBlockState(pos))) {
                found.add(pos.immutable());
            }
        }
        return found;
    }

    private static int fruits(GameTestHelper helper, Sort sort) {
        return (int) naturalBlocks(helper).stream().filter(p -> helper.getBlockState(p).is(ModContent.FRUITS.get(sort).get())).count();
    }

    /** Ein Baum aus 0.2.0 baut sich um: keine Reste, keine Kosten, reife Früchte und Fenster bleiben. */
    @GameTest(template = "empty", timeoutTicks = 900)
    public static void treesFromOlderVersionsAreRebuilt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        HeartBlockEntity heart = plant(helper, 1);
        long seed = 7;
        TreeShape old = TreeShape.build(1, seed, 0);
        TreeShape next = TreeShape.build(1, seed);
        for (TreeShape.Cell cell : old.cells) {
            helper.setBlock(HEART.offset(cell.x(), cell.y(), cell.z()), (cell.site() < 0 ? ModContent.WOOD : ModContent.LEAVES.get(Sort.WILD)).get()
                    .defaultBlockState().setValue(TreePart.NATURAL, true));
        }
        BlockPos window = HEART.above(3);
        helper.setBlock(window, Blocks.AIR);
        CompoundTag tag = heart.saveWithoutMetadata(level.registryAccess());
        tag.remove("shape_version");
        tag.putLong("seed", seed);
        tag.putInt("built", old.cells.size());
        tag.putIntArray("cut", new int[] {TreeShape.key(0, 3, 0)});
        int[] ripe = tag.getIntArray("ripeness");
        Arrays.fill(ripe, Float.floatToIntBits(1));
        tag.putIntArray("ripeness", ripe);
        heart.loadWithComponents(tag, level.registryAccess());
        helper.succeedWhen(() -> {
            for (BlockPos pos : naturalBlocks(helper)) {
                BlockPos offset = pos.subtract(HEART);
                helper.assertTrue(next.at(offset.getX(), offset.getY(), offset.getZ()) != null, "left over from the old shape at " + offset);
            }
            for (TreeShape.Cell cell : next.cells) {
                BlockPos pos = HEART.offset(cell.x(), cell.y(), cell.z());
                helper.assertTrue(pos.equals(window) || pos.getY() < 1 || TreePart.grown(helper.getBlockState(pos)), "missing at " + cell);
            }
            helper.assertBlockPresent(Blocks.AIR, window);
            helper.assertTrue(heart.water() == 0 && heart.nutrients() == 0, "the rebuild was not free");
            for (TreeShape.Cell cell : next.cells) {
                if (cell.role() == TreeShape.Role.FRUIT) {
                    helper.assertBlockProperty(HEART.offset(cell.x(), cell.y(), cell.z()), FruitBlock.AGE, 3);
                }
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 900)
    public static void saplingGrowsFromCompostAndWater(GameTestHelper helper) {
        HeartBlockEntity heart = plant(helper, 1);
        heart.items().setStackInSlot(0, new ItemStack(Items.OAK_LEAVES, 16));
        heart.waterInput().fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);
        helper.runAfterDelay(100, () -> {
            int early = naturalBlocks(helper).size();
            helper.assertTrue(early > 5 && early < 20, "Nach 5 Sekunden " + early + " Blöcke");
        });
        helper.runAfterDelay(800, () -> {
            helper.assertTrue(heart.growth() == 1000, "Wachstum: " + heart.growth());
            helper.assertTrue(fruits(helper, Sort.WILD) == 2 * TreeMath.fruitsPerCrown(1), "Früchte: " + fruits(helper, Sort.WILD));
            helper.assertTrue(heart.water() < 1000, "Wasser muss sinken");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void withoutWaterNothingGrows(GameTestHelper helper) {
        HeartBlockEntity heart = plant(helper, 1);
        heart.items().setStackInSlot(0, new ItemStack(Items.OAK_LEAVES, 16));
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(naturalBlocks(helper).isEmpty(), "Ohne Wasser gewachsen");
            helper.assertTrue(heart.status() == HeartBlockEntity.Status.THIRSTY, "Status: " + heart.status());
            helper.setBlock(HEART.east(3), Blocks.WATER);
            helper.runAfterDelay(140, () -> {
                helper.assertTrue(heart.water() > 0 && !naturalBlocks(helper).isEmpty(), "Wasser in der Nähe hilft nicht");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void graftingRecolorsOnlyThatCrown(GameTestHelper helper) {
        HeartBlockEntity heart = grownTree(helper, 2);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack scions = ScionItem.of(Sort.COPPER, 5);
        heart.graft(player, scions, 1, 5);
        // 1 zum Einsetzen, 1 für Güte 2, 2 für Güte 3, 1 bleibt als Anzahlung im Ast.
        helper.assertTrue(heart.sort(1) == Sort.COPPER && heart.quality(1) == 3 && heart.invested(1) == 1 && scions.isEmpty(),
                "Güte " + heart.quality(1) + ", Rest " + scions.getCount());
        ItemStack early = ScionItem.of(Sort.DIAMOND, 1);
        heart.graft(player, early, 2, 1);
        helper.assertTrue(heart.sort(2) == Sort.WILD && early.getCount() == 1, "Diamant darf auf Größe 2 nicht anwachsen");
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(fruits(helper, Sort.COPPER) == TreeMath.fruitsPerCrown(2), "Kupferfrüchte: " + fruits(helper, Sort.COPPER));
            helper.assertTrue(fruits(helper, Sort.WILD) == 2 * TreeMath.fruitsPerCrown(2), "Wildfrüchte: " + fruits(helper, Sort.WILD) + ", soll " + 2 * TreeMath.fruitsPerCrown(2));
            heart.graft(player, ScionItem.of(Sort.FROST, 1), 1, 1);
            helper.assertTrue(player.getInventory().countItem(ModContent.SCIONS.get(Sort.COPPER).get()) == 5, "Alte Reiser nicht zurück");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void newBranchTakesScionWhileReshaping(GameTestHelper helper) {
        HeartBlockEntity heart = grownTree(helper, 1);
        heart.items().setStackInSlot(HeartBlockEntity.FIRST_UPGRADE_SLOT, ModContent.RINGS.get(1).toStack());
        heart.graft(helper.makeMockPlayer(GameType.SURVIVAL), ScionItem.of(Sort.COPPER, 1), 4, 1);
        helper.assertTrue(heart.sort(4) == Sort.COPPER, "Neuer Ast: " + heart.sort(4));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void neighborsDecideCrossing(GameTestHelper helper) {
        HeartBlockEntity heart = plant(helper, 1);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(heart.crossings(1).isEmpty(), "Wild mit Wild kreuzt nichts");
        heart.graft(player, ScionItem.of(Sort.COPPER, 1), 0, 1);
        heart.graft(player, ScionItem.of(Sort.FROST, 1), 1, 1);
        helper.assertTrue(heart.crossings(1).equals(List.of(Sort.IRON)), "Kupfer und Frost: " + heart.crossings(1));
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void basketEmptiesIntoChestBelow(GameTestHelper helper) {
        grownTree(helper, 1);
        BlockPos pos = HEART.offset(6, 1, 6);
        helper.setBlock(pos.below(), Blocks.CHEST);
        helper.setBlock(pos, ModContent.BASKET.get());
        BasketBlockEntity basket = helper.getBlockEntity(pos);
        basket.items().setStackInSlot(BasketBlockEntity.OUTPUT_SLOTS, ModContent.FIREFLIES.toStack(8));
        helper.runAfterDelay(200, () -> {
            ChestBlockEntity chest = helper.getBlockEntity(pos.below());
            helper.assertTrue(chest.countItem(ModContent.FRUIT_ITEMS.get(Sort.WILD).get()) == 6, "Früchte fehlen in der Kiste");
            for (int i = 0; i < BasketBlockEntity.OUTPUT_SLOTS; i++) {
                helper.assertTrue(basket.items().getStackInSlot(i).isEmpty(), "Im Korb liegt noch etwas");
            }
            helper.assertTrue(basket.upgrade(UpgradeType.FIREFLIES) == 8, "Upgrades dürfen nicht mit hinaus");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void basketHarvestsAndPresses(GameTestHelper helper) {
        HeartBlockEntity heart = grownTree(helper, 1);
        BlockPos pos = HEART.offset(6, 0, 6);
        helper.setBlock(pos, ModContent.BASKET.get());
        BasketBlockEntity basket = helper.getBlockEntity(pos);
        basket.items().setStackInSlot(BasketBlockEntity.OUTPUT_SLOTS, ModContent.FIREFLIES.toStack(4));
        helper.runAfterDelay(200, () -> {
            int count = 0;
            for (int i = 0; i < BasketBlockEntity.OUTPUT_SLOTS; i++) {
                ItemStack stack = basket.items().getStackInSlot(i);
                count += stack.is(ModContent.FRUIT_ITEMS.get(Sort.WILD).get()) ? stack.getCount() : 0;
            }
            helper.assertTrue(count == 6, "Alle 6 Früchte erwartet, waren " + count);
            helper.assertTrue(heart.ripeFruits(0) == 0, "Am Baum hängt noch Reifes");
            ItemStack rest = ItemHandlerHelper.insertItem(basket.automationItems(), new ItemStack(Items.BONE_MEAL, 10), false);
            helper.assertTrue(rest.isEmpty() && heart.items().getStackInSlot(0).getCount() == 10, "Dünger kommt nicht am Baum an");
            basket.items().setStackInSlot(BasketBlockEntity.OUTPUT_SLOTS + 1, ModContent.PRESS.toStack());
            heart.finishNow(helper.getLevel());
            helper.runAfterDelay(200, () -> {
                boolean opened = false;
                for (int i = 0; i < BasketBlockEntity.OUTPUT_SLOTS; i++) {
                    opened |= basket.items().getStackInSlot(i).is(Items.COBBLESTONE);
                }
                helper.assertTrue(opened, "Presse öffnet nichts");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void changingSizeLeavesNoRemains(GameTestHelper helper) {
        HeartBlockEntity heart = grownTree(helper, 2);
        BlockPos own = HEART.offset(3, 0, 0);
        helper.setBlock(own, Blocks.GOLD_BLOCK);
        heart.items().setStackInSlot(HeartBlockEntity.FIRST_UPGRADE_SLOT, ItemStack.EMPTY);
        heart.finishNow(helper.getLevel());
        int small = naturalBlocks(helper).size();
        helper.assertTrue(small > 40 && small < 90, "Kleiner Baum hat " + small + " Blöcke, Größe " + heart.stage() + ", Wachstum " + heart.growth());
        helper.assertBlockPresent(Blocks.GOLD_BLOCK, own);
        helper.setBlock(HEART, Blocks.AIR);
        helper.assertTrue(naturalBlocks(helper).isEmpty(), "Ohne Herz bleibt Laub stehen");
        helper.assertBlockPresent(Blocks.GOLD_BLOCK, own);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void choppedHolesStayOpenUntilHealed(GameTestHelper helper) {
        HeartBlockEntity heart = grownTree(helper, 2);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos trunk = HEART.above(3);
        BlockState state = helper.getBlockState(trunk);
        helper.assertTrue(TreePart.grown(state), "Kein Stamm bei " + trunk);
        state.getBlock().playerWillDestroy(helper.getLevel(), helper.absolutePos(trunk), state, player);
        helper.setBlock(trunk, Blocks.AIR);
        helper.runAfterDelay(80, () -> {
            helper.assertBlockPresent(Blocks.AIR, trunk);
            helper.assertTrue(heart.cuts() == 1, "Schnitte: " + heart.cuts());
            heart.healCuts();
            helper.runAfterDelay(40, () -> {
                helper.assertBlockPresent(ModContent.WOOD.get(), trunk);
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void heartRemembersEverythingWhenMoved(GameTestHelper helper) {
        HeartBlockEntity heart = grownTree(helper, 2);
        heart.graft(helper.makeMockPlayer(GameType.SURVIVAL), ScionItem.of(Sort.GOLD, 2), 1, 2);
        ItemStack dug = ModContent.HEART.toStack();
        heart.saveToItem(dug, helper.getLevel().registryAccess());
        helper.setBlock(HEART, Blocks.AIR);
        BlockPos target = HEART.offset(-2, 0, -2);
        helper.setBlock(target.below(), Blocks.DIRT);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(target.below())), Direction.UP, helper.absolutePos(target.below()), false);
        ((BlockItem) dug.getItem()).place(new BlockPlaceContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, dug, hit));
        HeartBlockEntity moved = helper.getBlockEntity(target);
        helper.assertTrue(moved.stage() == 2 && moved.sort(1) == Sort.GOLD && moved.quality(1) == 2, "Daten verloren: " + moved.stage() + " " + moved.sort(1));
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(naturalBlocks(helper).size() > 5, "Umgepflanzter Baum wächst nicht");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void crownFruitsAreCappedAndPermanent(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        double before = player.getAttributeValue(Attributes.MAX_HEALTH);
        for (int i = 0; i < Power.HEART.max + 3; i++) {
            Powers.grant(player, Power.HEART);
        }
        helper.assertTrue(player.getAttributeValue(Attributes.MAX_HEALTH) == before + 2 * Power.HEART.max, "Leben: " + player.getMaxHealth());
        Powers.apply(player);
        helper.assertTrue(player.getAttributeValue(Attributes.MAX_HEALTH) == before + 2 * Power.HEART.max, "Doppelt gezählt");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everySortHasLootAndRecipesLoad(GameTestHelper helper) {
        for (Sort sort : Sort.values()) {
            helper.assertTrue(!FruitLoot.INSTANCE.drops(sort).isEmpty(), sort + " ist leer");
            helper.assertTrue(!FruitLoot.INSTANCE.open(sort, 64, helper.getLevel().random).isEmpty(), sort + " öffnet zu nichts");
        }
        long recipes = helper.getLevel().getRecipeManager().getRecipes().stream()
                .map(RecipeHolder::id).filter(id -> id.getNamespace().equals(Weltenbaum.ID)).count();
        helper.assertTrue(recipes == 25, "25 Rezepte erwartet, geladen: " + recipes);
        helper.assertTrue(HeartBlockEntity.nutrientValue(new ItemStack(Items.OAK_LEAVES)) == 30, "Laub ist kein Kompost");
        helper.succeed();
    }
}
