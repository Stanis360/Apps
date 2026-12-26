package io.github.stanis360.lagerkrake.test;

import com.mojang.authlib.GameProfile;
import io.github.stanis360.lagerkrake.KrakenContent;
import io.github.stanis360.lagerkrake.Lagerkrake;
import io.github.stanis360.lagerkrake.block.KrakenBlockEntity;
import io.github.stanis360.lagerkrake.craft.Known;
import io.github.stanis360.lagerkrake.logic.KrakenMath;
import io.github.stanis360.lagerkrake.menu.KrakenMenu;
import io.github.stanis360.lagerkrake.net.KrakenAction.Op;
import io.github.stanis360.lagerkrake.net.KrakenAction;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Lagerkrake.ID)
@PrefixGameTestTemplate(false)
public final class KrakenGameTests {
    private static final BlockPos BARREL = new BlockPos(8, 2, 8);
    private static final BlockPos TABLE = new BlockPos(9, 2, 8);
    private static final BlockPos CHEST = new BlockPos(5, 2, 8);

    private KrakenGameTests() {}

    static KrakenBlockEntity kraken(GameTestHelper helper) {
        helper.setBlock(BARREL, KrakenContent.KRAKEN.get());
        helper.setBlock(TABLE, Blocks.CRAFTING_TABLE);
        return helper.getBlockEntity(BARREL);
    }

    static ChestBlockEntity chest(GameTestHelper helper, BlockPos pos, ItemStack... content) {
        helper.setBlock(pos, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(pos);
        for (int i = 0; i < content.length; i++) {
            chest.setItem(i, content[i]);
        }
        return chest;
    }

    static KrakenBlockEntity linked(GameTestHelper helper, ItemStack... content) {
        KrakenBlockEntity kraken = kraken(helper);
        chest(helper, CHEST, content);
        kraken.point(helper.absolutePos(CHEST));
        helper.assertValueEqual(kraken.arms().size(), 1, "Arme");
        return kraken;
    }

    static ItemStack[] grid(Item... items) {
        return Stream.concat(Arrays.stream(items), Stream.generate(() -> Items.AIR)).limit(9).map(ItemStack::new).toArray(ItemStack[]::new);
    }

    static int learn(KrakenBlockEntity kraken, Item... items) {
        kraken.learn(grid(items));
        int id = 0;
        for (Known known : kraken.recipes()) {
            id = known.id;
        }
        return id;
    }

    static final Item A = Items.AIR;
    static final Item[] STICKS = {Items.OAK_PLANKS, A, A, Items.OAK_PLANKS};
    static final Item[] TORCHES = {Items.COAL, A, A, Items.STICK};
    static final Item[] PLANKS = {Items.OAK_LOG};

    static void has(GameTestHelper helper, KrakenBlockEntity kraken, Item item, long count) {
        kraken.recount();
        helper.assertValueEqual(kraken.stock().get(new ItemStack(item)), count, "Anzahl " + item);
    }

    static ServerPlayer player(GameTestHelper helper) {
        // Ein FakePlayer, weil andere Mods dem Testspieler sonst Pakete schicken wollen.
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "test"));
        player.setPos(helper.absolutePos(BARREL.north(2)).getBottomCenter());
        player.getAbilities().instabuild = false;
        player.getInventory().clearContent();
        return player;
    }

    static KrakenMenu menu(ServerPlayer player, KrakenBlockEntity kraken) {
        KrakenMenu menu = new KrakenMenu(1, player.getInventory(), kraken);
        player.containerMenu = menu;
        return menu;
    }

    static void act(ServerPlayer player, KrakenMenu menu, Op op, int recipe, int value, ItemStack stack) {
        menu.act(player, new KrakenAction(menu.containerId, op, recipe, value, stack));
    }

    @GameTest(template = "empty")
    public static void touchingChestsJoinAndSecondClickReleases(GameTestHelper helper) {
        KrakenBlockEntity kraken = kraken(helper);
        for (int i = 0; i < 4; i++) {
            chest(helper, CHEST.above(i), new ItemStack(Items.COBBLESTONE, 10));
        }
        chest(helper, new BlockPos(8, 2, 12), new ItemStack(Items.DIRT, 5));
        kraken.point(helper.absolutePos(CHEST));
        helper.assertValueEqual(kraken.chests().boxes().size(), 4, "Kisten");
        has(helper, kraken, Items.COBBLESTONE, 40);
        has(helper, kraken, Items.DIRT, 0);
        kraken.point(helper.absolutePos(CHEST.above(2)));
        helper.assertValueEqual(kraken.arms().size(), 0, "Arme nach dem Loslassen");
        has(helper, kraken, Items.COBBLESTONE, 0);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void doubleChestCountsOnce(GameTestHelper helper) {
        KrakenBlockEntity kraken = kraken(helper);
        helper.setBlock(CHEST, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.LEFT));
        helper.setBlock(CHEST.east(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.RIGHT));
        helper.<ChestBlockEntity>getBlockEntity(CHEST).setItem(0, new ItemStack(Items.DIAMOND, 3));
        helper.<ChestBlockEntity>getBlockEntity(CHEST.east()).setItem(0, new ItemStack(Items.DIAMOND, 4));
        kraken.point(helper.absolutePos(CHEST.east()));
        helper.assertValueEqual(kraken.chests().boxes().size(), 1, "Kisten");
        has(helper, kraken, Items.DIAMOND, 7);
        kraken.point(helper.absolutePos(CHEST));
        helper.assertValueEqual(kraken.arms().size(), 0, "die andere Hälfte gehört dazu");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void furnacesAndFarChestsAreRefused(GameTestHelper helper) {
        KrakenBlockEntity kraken = kraken(helper);
        helper.setBlock(CHEST, Blocks.FURNACE);
        kraken.point(helper.absolutePos(CHEST));
        helper.setBlock(CHEST, Blocks.HOPPER);
        kraken.point(helper.absolutePos(CHEST));
        BlockPos far = new BlockPos(8, 11, 8);
        chest(helper, far);
        kraken.point(helper.absolutePos(far));
        helper.assertValueEqual(kraken.arms().size(), 0, "Arme");
        kraken.feed(new ItemStack(Items.COD), 10);
        helper.assertValueEqual(kraken.stage(), 2, "Stufe");
        kraken.point(helper.absolutePos(far));
        helper.assertValueEqual(kraken.arms().size(), 1, "Größere Krake reicht weiter");
        helper.succeed();
    }

    /** Über denselben Weg wie ein echter Rechtsklick, denn beim Schleichen fragt Minecraft den Block sonst gar nicht. */
    @GameTest(template = "empty")
    public static void sneakingFeedsTheWholeStack(GameTestHelper helper) {
        KrakenBlockEntity kraken = kraken(helper);
        ServerPlayer player = player(helper);
        click(helper, player, new ItemStack(Items.COD, 5));
        helper.assertValueEqual(player.getMainHandItem().getCount(), 4, "Stehend geht nur einer weg, übrig");
        player.setShiftKeyDown(true);
        click(helper, player, new ItemStack(Items.COD, 9));
        helper.assertTrue(player.getMainHandItem().isEmpty(), "Schleichend geht nicht der ganze Stapel weg");
        helper.assertValueEqual(kraken.stage(), 2, "Stufe nach 40 Futter");
        click(helper, player, new ItemStack(Items.STONE));
        helper.assertBlockPresent(Blocks.STONE, BARREL.above());
        player.setShiftKeyDown(false);
        helper.succeed();
    }

    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos pos = helper.absolutePos(BARREL);
        BlockHitResult hit = new BlockHitResult(pos.getCenter().add(0, 0.5, 0), Direction.UP, pos, false);
        player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
    }

    @GameTest(template = "empty")
    public static void armsAreLimited(GameTestHelper helper) {
        KrakenBlockEntity kraken = kraken(helper);
        int placed = 0;
        for (int x = 4; x <= 12; x += 2) {
            for (int z = 4; z <= 6; z += 2) {
                chest(helper, new BlockPos(x, 2, z));
                kraken.point(helper.absolutePos(new BlockPos(x, 2, z)));
                placed++;
            }
        }
        helper.assertTrue(placed > KrakenMath.arms(1), "zu wenige Kisten im Test");
        helper.assertValueEqual(kraken.arms().size(), KrakenMath.arms(1), "Arme");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void itemsGoWhereTheSameLies(GameTestHelper helper) {
        KrakenBlockEntity kraken = linked(helper);
        BlockPos second = CHEST.north(3);
        chest(helper, second, new ItemStack(Items.IRON_INGOT, 1));
        kraken.point(helper.absolutePos(second));
        helper.assertTrue(kraken.put(new ItemStack(Items.IRON_INGOT, 64)).isEmpty(), "passt nicht");
        helper.assertValueEqual(helper.<ChestBlockEntity>getBlockEntity(second).countItem(Items.IRON_INGOT), 65, "Eisen beim Eisen");
        helper.assertValueEqual(kraken.take(new ItemStack(Items.IRON_INGOT), 65), 65, "entnommen");
        has(helper, kraken, Items.IRON_INGOT, 0);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void craftsWithIntermediateSteps(GameTestHelper helper) {
        KrakenBlockEntity kraken = linked(helper, new ItemStack(Items.OAK_LOG, 1), new ItemStack(Items.COAL, 2));
        learn(kraken, PLANKS);
        learn(kraken, STICKS);
        int torches = learn(kraken, TORCHES);
        helper.assertTrue(kraken.order(torches, 8).good(), "Auftrag abgelehnt");
        helper.succeedWhen(() -> {
            has(helper, kraken, Items.TORCH, 8);
            has(helper, kraken, Items.OAK_PLANKS, 2);
            has(helper, kraken, Items.STICK, 2);
            has(helper, kraken, Items.COAL, 0);
            helper.assertTrue(kraken.orders().isEmpty(), "Auftrag noch offen");
        });
    }

    @GameTest(template = "empty")
    public static void saysWhatIsMissing(GameTestHelper helper) {
        KrakenBlockEntity kraken = linked(helper, new ItemStack(Items.STICK, 5));
        int torches = learn(kraken, TORCHES);
        var answer = kraken.order(torches, 12);
        helper.assertFalse(answer.good(), "ohne Kohle");
        helper.assertTrue(answer.text().getString().contains("3 " + new ItemStack(Items.COAL).getHoverName().getString()), answer.text().getString());
        has(helper, kraken, Items.STICK, 5);
        helper.setBlock(TABLE, Blocks.AIR);
        helper.assertTrue(kraken.order(torches, 1).text().equals(Component.translatable("message.lagerkrake.no_table")), "ohne Werkbank");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void usesOtherWoodButNeverNamedItems(GameTestHelper helper) {
        ItemStack named = new ItemStack(Items.SPRUCE_PLANKS, 8);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Andenken"));
        KrakenBlockEntity kraken = linked(helper, new ItemStack(Items.BIRCH_PLANKS, 2), named.copy());
        int sticks = learn(kraken, STICKS);
        helper.assertFalse(kraken.order(sticks, 8).good(), "darf Benanntes nicht einplanen");
        helper.assertTrue(kraken.order(sticks, 4).good(), "Birke geht auch");
        helper.succeedWhen(() -> {
            has(helper, kraken, Items.STICK, 4);
            helper.assertValueEqual(kraken.stock().get(named), 8L, "Andenken");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 700)
    public static void keepsSupplyAndLeavesOtherSupplies(GameTestHelper helper) {
        KrakenBlockEntity kraken = linked(helper, new ItemStack(Items.IRON_INGOT, 40));
        int block = learn(kraken, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT);
        int ingot = learn(kraken, Items.IRON_BLOCK);
        kraken.keep(ingot, 20);
        kraken.keep(block, 10);
        // 40 Barren, 20 bleiben liegen: Es reicht für genau zwei Blöcke, und danach ist Ruhe.
        helper.runAfterDelay(400, () -> {
            has(helper, kraken, Items.IRON_BLOCK, 2);
            has(helper, kraken, Items.IRON_INGOT, 22);
            helper.assertTrue(kraken.orders().isEmpty(), "bastelt hin und her");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void bucketsComeBack(GameTestHelper helper) {
        KrakenBlockEntity kraken = linked(helper, new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.SUGAR, 2),
                new ItemStack(Items.EGG), new ItemStack(Items.WHEAT, 3));
        int cake = learn(kraken, Items.MILK_BUCKET, Items.MILK_BUCKET, Items.MILK_BUCKET, Items.SUGAR, Items.EGG, Items.SUGAR, Items.WHEAT, Items.WHEAT, Items.WHEAT);
        helper.assertTrue(kraken.order(cake, 1).good(), "Kuchen");
        helper.succeedWhen(() -> {
            has(helper, kraken, Items.CAKE, 1);
            has(helper, kraken, Items.BUCKET, 3);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void fullChestsLoseNothing(GameTestHelper helper) {
        ItemStack[] full = Stream.generate(() -> new ItemStack(Items.DIRT, 64)).limit(27).toArray(ItemStack[]::new);
        full[0] = new ItemStack(Items.OAK_LOG, 5);
        KrakenBlockEntity kraken = linked(helper, full);
        int planks = learn(kraken, PLANKS);
        kraken.order(planks, 4);
        helper.runAfterDelay(100, () -> {
            has(helper, kraken, Items.OAK_PLANKS, 0);
            has(helper, kraken, Items.OAK_LOG, 4);
            // Speichern und Laden, während die Bretter noch im Arm liegen
            var saved = kraken.saveWithoutMetadata(helper.getLevel().registryAccess());
            kraken.loadWithComponents(saved, helper.getLevel().registryAccess());
            helper.<ChestBlockEntity>getBlockEntity(CHEST).setItem(5, ItemStack.EMPTY);
        });
        helper.runAfterDelay(200, () -> {
            has(helper, kraken, Items.OAK_PLANKS, 4);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void savingWhileCraftingDuplicatesNothing(GameTestHelper helper) {
        KrakenBlockEntity kraken = linked(helper, new ItemStack(Items.OAK_LOG, 3));
        int planks = learn(kraken, PLANKS);
        kraken.order(planks, 12);
        helper.runAfterDelay(20, () -> {
            var saved = kraken.saveWithoutMetadata(helper.getLevel().registryAccess());
            kraken.loadWithComponents(saved, helper.getLevel().registryAccess());
        });
        helper.runAfterDelay(250, () -> {
            has(helper, kraken, Items.OAK_PLANKS, 12);
            has(helper, kraken, Items.OAK_LOG, 0);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void barrelKeepsRecipesAndSize(GameTestHelper helper) {
        KrakenBlockEntity kraken = linked(helper);
        kraken.feed(new ItemStack(Items.SALMON), 50);
        learn(kraken, STICKS);
        helper.getLevel().destroyBlock(helper.absolutePos(BARREL), true);
        List<ItemEntity> dropped = helper.getEntities(net.minecraft.world.entity.EntityType.ITEM, BARREL, 2);
        helper.assertValueEqual(dropped.size(), 1, "Gegenstände");
        ItemStack barrel = dropped.getFirst().getItem();
        ServerPlayer player = player(helper);
        helper.setBlock(BARREL, KrakenContent.KRAKEN.get());
        net.minecraft.world.item.BlockItem.updateCustomBlockEntityTag(helper.getLevel(), player, helper.absolutePos(BARREL), barrel);
        KrakenBlockEntity again = helper.getBlockEntity(BARREL);
        helper.assertValueEqual(again.stage(), 3, "Stufe");
        helper.assertTrue(again.recipes().iterator().hasNext(), "Rezepte weg");
        helper.assertValueEqual(again.arms().size(), 1, "Arme");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void hopperFeedsStorage(GameTestHelper helper) {
        KrakenBlockEntity kraken = linked(helper);
        helper.setBlock(BARREL.above(), Blocks.HOPPER);
        helper.<net.minecraft.world.level.block.entity.HopperBlockEntity>getBlockEntity(BARREL.above()).setItem(0, new ItemStack(Items.GRAVEL, 3));
        helper.succeedWhen(() -> has(helper, kraken, Items.GRAVEL, 3));
    }

    @GameTest(template = "empty")
    public static void menuTakesStoresAndCrafts(GameTestHelper helper) {
        KrakenBlockEntity kraken = linked(helper, new ItemStack(Items.OAK_PLANKS, 64), new ItemStack(Items.OAK_PLANKS, 64), new ItemStack(Items.OAK_PLANKS, 20));
        ServerPlayer player = player(helper);
        KrakenMenu menu = menu(player, kraken);
        ItemStack planks = new ItemStack(Items.OAK_PLANKS);
        act(player, menu, Op.TAKE, 0, 0, planks);
        helper.assertValueEqual(menu.getCarried().getCount(), 64, "am Zeiger");
        act(player, menu, Op.STORE_ONE, 0, 0, ItemStack.EMPTY);
        helper.assertValueEqual(menu.getCarried().getCount(), 63, "eins abgelegt");
        act(player, menu, Op.STORE, 0, 0, ItemStack.EMPTY);
        helper.assertTrue(menu.getCarried().isEmpty(), "alles abgelegt");
        act(player, menu, Op.TAKE_HALF, 0, 0, planks);
        helper.assertValueEqual(menu.getCarried().getCount(), 32, "halber Stapel");
        act(player, menu, Op.STORE, 0, 0, ItemStack.EMPTY);
        act(player, menu, Op.TAKE_TO_INVENTORY, 0, 0, planks);
        helper.assertValueEqual(player.getInventory().countItem(Items.OAK_PLANKS), 64, "im Inventar");
        for (int i = 10; i < 46; i++) {
            menu.quickMoveStack(player, i);
        }
        has(helper, kraken, Items.OAK_PLANKS, 148);
        // Mehr als da ist und Fremdes gibt es nicht.
        act(player, menu, Op.TAKE, 0, 0, new ItemStack(Items.DIAMOND));
        helper.assertTrue(menu.getCarried().isEmpty(), "Diamant aus dem Nichts");

        menu.lay(player, Arrays.asList(grid(STICKS)), false);
        helper.assertTrue(menu.made().is(Items.STICK), "Ergebnis: " + menu.made());
        menu.clicked(0, 0, ClickType.PICKUP, player);
        helper.assertValueEqual(menu.getCarried().getCount(), 4, "Stöcke");
        helper.assertTrue(menu.made().is(Items.STICK), "Werkbank nicht nachgefüllt");
        act(player, menu, Op.STORE, 0, 0, ItemStack.EMPTY);
        menu.clicked(0, 0, ClickType.QUICK_MOVE, player);
        helper.assertValueEqual(player.getInventory().countItem(Items.STICK), 64, "ein Stapel, nicht mehr");
        act(player, menu, Op.LEARN, 0, 0, ItemStack.EMPTY);
        helper.assertTrue(kraken.recipes().iterator().hasNext(), "nicht gelernt");
        player.closeContainer();
        // 4 + 64 Stöcke brauchen 34 Bretter, der Rest ist wieder im Lager.
        has(helper, kraken, Items.OAK_PLANKS, 148 - 34);
        has(helper, kraken, Items.STICK, 4);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void learnsFromJeiWithoutIngredients(GameTestHelper helper) {
        KrakenBlockEntity kraken = linked(helper);
        ServerPlayer player = player(helper);
        KrakenMenu menu = menu(player, kraken);
        menu.lay(player, Arrays.asList(grid(TORCHES)), true);
        helper.assertTrue(menu.ghost(0).is(Items.COAL), "kein blasses Feld");
        act(player, menu, Op.LEARN, 0, 0, ItemStack.EMPTY);
        helper.assertTrue(kraken.recipes().iterator().next().result.is(Items.TORCH), "Fackel");
        player.closeContainer();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void depositLeavesHotbarAndStrangers(GameTestHelper helper) {
        KrakenBlockEntity kraken = linked(helper, new ItemStack(Items.COBBLESTONE, 1));
        ServerPlayer player = player(helper);
        player.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 7));
        player.getInventory().setItem(10, new ItemStack(Items.COBBLESTONE, 30));
        player.getInventory().setItem(11, new ItemStack(Items.EMERALD, 2));
        KrakenMenu menu = menu(player, kraken);
        act(player, menu, Op.DEPOSIT, 0, 0, ItemStack.EMPTY);
        has(helper, kraken, Items.COBBLESTONE, 31);
        has(helper, kraken, Items.EMERALD, 0);
        helper.assertValueEqual(player.getInventory().countItem(Items.COBBLESTONE), 7, "Schnellleiste");
        player.closeContainer();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void brokenChestIsForgotten(GameTestHelper helper) {
        KrakenBlockEntity kraken = linked(helper, new ItemStack(Items.DIRT, 5));
        helper.setBlock(CHEST, Blocks.AIR);
        has(helper, kraken, Items.DIRT, 0);
        helper.assertValueEqual(kraken.put(new ItemStack(Items.DIRT)).getCount(), 1, "in die Luft gelegt");
        helper.succeedWhen(() -> helper.assertValueEqual(kraken.arms().size(), 0, "Arme"));
    }

    /** Eine ausgewachsene Krake mit 256 vollen Kisten und vielen Rezepten darf den Server nicht bremsen. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void tempo(GameTestHelper helper) {
        KrakenBlockEntity kraken = kraken(helper);
        kraken.feed(new ItemStack(Items.TROPICAL_FISH), 100);
        List<Item> all = net.minecraft.core.registries.BuiltInRegistries.ITEM.stream().filter(i -> i != Items.AIR).toList();
        int n = 0;
        for (BlockPos pos : BlockPos.betweenClosed(1, 6, 1, 8, 9, 8)) {
            helper.setBlock(pos, Blocks.BARREL);
            var barrel = helper.<net.minecraft.world.level.block.entity.BarrelBlockEntity>getBlockEntity(pos);
            for (int i = 0; i < 27; i++) {
                barrel.setItem(i, new ItemStack(all.get(n++ * 7 % all.size())));
            }
        }
        kraken.point(helper.absolutePos(new BlockPos(1, 6, 1)));
        helper.assertValueEqual(kraken.chests().boxes().size(), 256, "Kisten");
        for (int i = 0; i < 20; i++) {
            kraken.take(new ItemStack(Items.COBBLESTONE), 64);
        }
        int planks = learn(kraken, PLANKS);
        int sticks = learn(kraken, STICKS);
        kraken.keep(sticks, 9999);
        kraken.keep(planks, 500);
        long start = System.nanoTime();
        for (int i = 0; i < 200; i++) {
            kraken.recount();
            kraken.stock();
        }
        System.out.println("TEMPO Zählen in 256 Kisten: " + (System.nanoTime() - start) / 200_000 + " µs");
        helper.succeed();
    }
}
