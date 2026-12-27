package io.github.stanis360.sternweber.test;

import com.mojang.authlib.GameProfile;
import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.Sternweber;
import io.github.stanis360.sternweber.beast.Beast;
import io.github.stanis360.sternweber.beast.Beasts;
import io.github.stanis360.sternweber.beast.StarBeast;
import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.logic.BeastKind;
import io.github.stanis360.sternweber.logic.BeastMath;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Die sechs Sternentiere bei der Arbeit. */
@GameTestHolder(Sternweber.ID)
@PrefixGameTestTemplate(false)
public final class BeastGameTests {
    private static final BlockPos LOOM = new BlockPos(8, 2, 14);
    private static final BlockPos LEFT = new BlockPos(3, 2, 5);
    private static final BlockPos RIGHT = new BlockPos(12, 2, 5);

    private BeastGameTests() {}

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(new UUID(7, 8), "Hirte"));
        player.getInventory().clearContent();
        return player;
    }

    private static Beast call(GameTestHelper helper, BeastKind kind, Block left, Block right) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 16, 1, 16)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        helper.setBlock(LOOM, ModContent.LOOM.get());
        helper.setBlock(LEFT, left);
        helper.setBlock(RIGHT, right);
        LoomBlockEntity loom = helper.getBlockEntity(LOOM);
        loom.addLight(10_000);
        helper.assertTrue(loom.beasts().call(kind, player(helper)) == null, "ohne Stern gerufen");
        loom.pouch().add(kind.color, 3);
        Beast beast = loom.beasts().call(kind, player(helper));
        helper.assertTrue(beast != null, "Tier kommt nicht");
        return beast;
    }

    private static void show(GameTestHelper helper, Beast beast, BlockPos pos, String expected) {
        Beasts beasts = helper.<LoomBlockEntity>getBlockEntity(LOOM).beasts();
        String result = beasts.show(helper.getLevel(), beast.id(), helper.absolutePos(pos), Direction.UP);
        helper.assertTrue(expected.equals(result), "Meldung " + result + " statt " + expected);
    }

    private static int count(GameTestHelper helper, BlockPos pos, Item item) {
        return helper.<ChestBlockEntity>getBlockEntity(pos).countItem(item);
    }

    private static void put(GameTestHelper helper, BlockPos pos, int slot, ItemStack stack) {
        helper.<ChestBlockEntity>getBlockEntity(pos).setItem(slot, stack);
    }

    private static void finish(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 16, 9, 16)) {
            helper.setBlock(pos, Blocks.AIR);
        }
        helper.killAllEntities();
        helper.succeed();
    }

    @GameTest(batch = "beast1", template = "empty", timeoutTicks = 600)
    public static void foxCarriesOnlyWhatItShould(GameTestHelper helper) {
        Beast fox = call(helper, BeastKind.FOX, Blocks.CHEST, Blocks.CHEST);
        put(helper, LEFT, 0, new ItemStack(Items.IRON_INGOT, 40));
        put(helper, LEFT, 1, new ItemStack(Items.DIRT, 10));
        show(helper, fox, LEFT, "fox.take");
        show(helper, fox, RIGHT, "fox.take");
        show(helper, fox, RIGHT, "fox.give");
        helper.<LoomBlockEntity>getBlockEntity(LOOM).beasts().wish(fox, 0, new ItemStack(Items.IRON_INGOT), 1, false);
        helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, RIGHT, Items.IRON_INGOT) == 40, "Eisen: " + count(helper, RIGHT, Items.IRON_INGOT));
            helper.assertTrue(count(helper, LEFT, Items.DIRT) == 10, "Erde fehlt");
            finish(helper);
        });
    }

    @GameTest(batch = "beast2", template = "empty", timeoutTicks = 600)
    public static void owlKeepsTheStock(GameTestHelper helper) {
        Beast owl = call(helper, BeastKind.OWL, Blocks.CHEST, Blocks.CHEST);
        put(helper, LEFT, 0, new ItemStack(Items.TORCH, 64));
        put(helper, RIGHT, 0, new ItemStack(Items.TORCH, 5));
        show(helper, owl, RIGHT, "owl.give");
        show(helper, owl, LEFT, "owl.give");
        show(helper, owl, LEFT, "owl.take");
        helper.<LoomBlockEntity>getBlockEntity(LOOM).beasts().wish(owl, 0, new ItemStack(Items.TORCH), 20, false);
        helper.runAtTickTime(400, () -> {
            helper.assertTrue(count(helper, RIGHT, Items.TORCH) == 20, "Fackeln: " + count(helper, RIGHT, Items.TORCH));
            helper.assertTrue(count(helper, LEFT, Items.TORCH) == 49, "Rest: " + count(helper, LEFT, Items.TORCH));
            finish(helper);
        });
    }

    @GameTest(batch = "beast3", template = "empty", timeoutTicks = 600)
    public static void hareSpeedsUpFurnace(GameTestHelper helper) {
        Beast hare = call(helper, BeastKind.HARE, Blocks.FURNACE, Blocks.STONE);
        AbstractFurnaceBlockEntity furnace = helper.getBlockEntity(LEFT);
        furnace.setItem(0, new ItemStack(Items.RAW_IRON, 64));
        furnace.setItem(1, new ItemStack(Items.COAL_BLOCK, 1));
        show(helper, hare, RIGHT, "hare.wrong");
        show(helper, hare, LEFT, "hare.work");
        helper.runAtTickTime(400, () -> {
            int done = furnace.getItem(2).getCount();
            helper.assertTrue(done >= 6, "Mit Hase nur " + done + " Barren, ohne wären es 2");
            finish(helper);
        });
    }

    @GameTest(batch = "beast4", template = "empty", timeoutTicks = 900)
    public static void whaleBringsWaterAndFish(GameTestHelper helper) {
        Beast whale = call(helper, BeastKind.WHALE, Blocks.CAULDRON, Blocks.CHEST);
        show(helper, whale, LEFT, "whale.work");
        show(helper, whale, RIGHT, "whale.give");
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.WATER_CAULDRON, LEFT);
            helper.assertTrue(!helper.<ChestBlockEntity>getBlockEntity(RIGHT).isEmpty(), "Kein Fisch");
            finish(helper);
        });
    }

    @GameTest(batch = "beast5", template = "empty", timeoutTicks = 600)
    public static void lionHuntsWithoutLoot(GameTestHelper helper) {
        Beast lion = call(helper, BeastKind.LION, Blocks.STONE, Blocks.STONE);
        show(helper, lion, LEFT, "lion.work");
        Zombie wild = helper.spawn(EntityType.ZOMBIE, new BlockPos(12, 2, 9));
        Zombie named = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 2, 9));
        named.setCustomName(net.minecraft.network.chat.Component.literal("Karl"));
        for (Zombie zombie : new Zombie[] {wild, named}) {
            zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
            zombie.setNoAi(true);
        }
        helper.succeedWhen(() -> {
            helper.assertTrue(!wild.isAlive(), "Zombie lebt noch");
            helper.assertTrue(named.isAlive() && named.getHealth() == named.getMaxHealth(), "Karl wurde verletzt");
            helper.assertItemEntityNotPresent(Items.ROTTEN_FLESH);
            finish(helper);
        });
    }

    @GameTest(batch = "beast6", template = "empty", timeoutTicks = 600)
    public static void swanBrews(GameTestHelper helper) {
        Beast swan = call(helper, BeastKind.SWAN, Blocks.CHEST, Blocks.CHEST);
        ItemStack wanted = PotionContents.createItemStack(Items.POTION, Potions.LONG_SWIFTNESS);
        put(helper, LEFT, 0, new ItemStack(Items.GLASS_BOTTLE, 10));
        put(helper, LEFT, 1, new ItemStack(Items.NETHER_WART, 5));
        put(helper, LEFT, 2, new ItemStack(Items.SUGAR, 5));
        put(helper, LEFT, 3, new ItemStack(Items.REDSTONE, 5));
        show(helper, swan, LEFT, "swan.take");
        show(helper, swan, RIGHT, "swan.take");
        show(helper, swan, RIGHT, "swan.give");
        helper.<LoomBlockEntity>getBlockEntity(LOOM).beasts().wish(swan, 0, wanted, 3, false);
        helper.runAtTickTime(400, () -> {
            helper.assertTrue(count(helper, RIGHT, Items.POTION) == 3, "Tränke: " + count(helper, RIGHT, Items.POTION));
            helper.assertTrue(ItemStack.isSameItemSameComponents(helper.<ChestBlockEntity>getBlockEntity(RIGHT).getItem(0), wanted), "Falscher Trank");
            helper.assertTrue(count(helper, LEFT, Items.GLASS_BOTTLE) == 7 && count(helper, LEFT, Items.NETHER_WART) == 4
                    && count(helper, LEFT, Items.REDSTONE) == 4, "Zutaten falsch verbraucht");
            finish(helper);
        });
    }

    @GameTest(batch = "beast7", template = "empty", timeoutTicks = 300)
    public static void beastsSurviveSavingAndRest(GameTestHelper helper) {
        Beast fox = call(helper, BeastKind.FOX, Blocks.CHEST, Blocks.CHEST);
        LoomBlockEntity loom = helper.getBlockEntity(LOOM);
        show(helper, fox, LEFT, "fox.take");
        show(helper, fox, RIGHT, "fox.take");
        show(helper, fox, RIGHT, "fox.give");
        put(helper, LEFT, 0, new ItemStack(Items.IRON_INGOT, 64));
        double fed = fox.fed();
        loom.pouch().add(BeastKind.FOX.color, 4);
        helper.assertTrue(loom.beasts().feed(fox) && fox.fed() > fed && fox.level() > BeastMath.level(fed), "Wächst nicht");
        helper.runAtTickTime(80, () -> {
            loom.beasts().rest(fox);
            var registries = helper.getLevel().registryAccess();
            LoomBlockEntity copy = new LoomBlockEntity(loom.getBlockPos(), loom.getBlockState());
            copy.loadWithComponents(loom.saveWithoutMetadata(registries), registries);
            Beast loaded = copy.beasts().all().getFirst();
            helper.assertTrue(loaded.places().equals(fox.places()) && loaded.fed() == fox.fed() && loaded.resting(), "Nicht richtig gespeichert");
        });
        helper.runAtTickTime(200, () -> {
            helper.assertTrue(fox.position() == null, "Ruht nicht am Himmel");
            helper.setBlock(LOOM, Blocks.AIR);
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(StarBeast.class, new net.minecraft.world.phys.AABB(helper.absolutePos(LOOM)).inflate(90)).isEmpty(),
                    "Tier ohne Webstuhl");
            finish(helper);
        });
    }
}
