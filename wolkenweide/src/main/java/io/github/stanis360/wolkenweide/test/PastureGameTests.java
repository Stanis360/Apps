package io.github.stanis360.wolkenweide.test;

import io.github.stanis360.wolkenweide.CloudRescue;
import io.github.stanis360.wolkenweide.ModContent;
import io.github.stanis360.wolkenweide.Wolkenweide;
import io.github.stanis360.wolkenweide.animal.Decor;
import io.github.stanis360.wolkenweide.animal.Species;
import io.github.stanis360.wolkenweide.block.AnchorBlockEntity;
import io.github.stanis360.wolkenweide.item.AnimalItem;
import io.github.stanis360.wolkenweide.logic.PastureMath;
import io.github.stanis360.wolkenweide.menu.AnchorMenu;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Wolkenweide.ID)
@PrefixGameTestTemplate(false)
public final class PastureGameTests {
    private static final BlockPos ANCHOR = new BlockPos(2, 3, 2);

    private PastureGameTests() {}

    private static AnchorBlockEntity place(GameTestHelper helper, Block below) {
        helper.setBlock(ANCHOR.below(), below);
        helper.setBlock(ANCHOR, ModContent.ANCHOR.get());
        return helper.getBlockEntity(ANCHOR);
    }

    private static void seconds(GameTestHelper helper, AnchorBlockEntity anchor, int seconds) {
        for (int i = 0; i < seconds; i++) {
            anchor.second(helper.getLevel());
        }
    }

    private static FakePlayer player(GameTestHelper helper) {
        FakePlayer player = FakePlayerFactory.get(helper.getLevel(), new com.mojang.authlib.GameProfile(UUID.randomUUID(), "Hirte"));
        player.getInventory().clearContent();
        return player;
    }

    private static int count(GameTestHelper helper, BlockPos pos, net.minecraft.world.item.Item item) {
        IItemHandler chest = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), null);
        int found = 0;
        for (int i = 0; chest != null && i < chest.getSlots(); i++) {
            found += chest.getStackInSlot(i).is(item) ? chest.getStackInSlot(i).getCount() : 0;
        }
        return found;
    }

    private static void about(GameTestHelper helper, int real, double wanted, String what) {
        helper.assertTrue(Math.abs(real - wanted) <= 2 + wanted * 0.02, what + ": " + real + " statt " + wanted);
    }

    private static void herd(AnchorBlockEntity anchor, Species species, int amount) {
        for (int i = 0; i < amount; i++) {
            if (anchor.pullUp(species) != null) {
                throw new IllegalStateException(species + " kommt nicht hoch");
            }
        }
    }

    @GameTest(template = "empty")
    public static void woolComesDownIntoTheChest(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, Blocks.CHEST);
        herd(anchor, Species.SHEEP, 2);
        seconds(helper, anchor, 601);
        about(helper, count(helper, ANCHOR.below(), Items.WHITE_WOOL), 20, "Wolle ohne Futter");
        anchor.addFeed(500);
        seconds(helper, anchor, 600);
        about(helper, count(helper, ANCHOR.below(), Items.WHITE_WOOL), 60, "Wolle mit Futter");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void ticksByItself(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, Blocks.CHEST);
        anchor.setTier(5);
        herd(anchor, Species.SHEEP, 60);
        helper.succeedWhen(() -> helper.assertTrue(count(helper, ANCHOR.below(), Items.WHITE_WOOL) > 10, "keine Wolle"));
    }

    @GameTest(template = "empty")
    public static void chestBesideWorksToo(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, Blocks.STONE);
        herd(anchor, Species.CHICKEN, 6);
        seconds(helper, anchor, 60);
        helper.assertTrue(anchor.noChest(), "merkt nicht, dass die Kiste fehlt");
        helper.setBlock(ANCHOR.north(), Blocks.BARREL);
        seconds(helper, anchor, 2);
        helper.assertTrue(!anchor.noChest() && count(helper, ANCHOR.north(), Items.EGG) > 2, "Fass bleibt leer");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fullChestStopsTheWork(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, Blocks.HOPPER);
        helper.setBlock(ANCHOR.below(2), Blocks.STONE);
        anchor.setTier(5);
        herd(anchor, Species.SHEEP, 90);
        seconds(helper, anchor, 4000);
        helper.assertTrue(anchor.jammed(), "läuft über");
        int waiting = 0;
        for (int i = 0; i < anchor.buffer().getSlots(); i++) {
            waiting += anchor.buffer().getStackInSlot(i).getCount();
        }
        helper.assertTrue(waiting >= 17 * 64 && waiting <= 20 * 64, "wartend: " + waiting);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lassoCatchesAndAnchorTakes(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, Blocks.CHEST);
        FakePlayer player = player(helper);
        Chicken chicken = helper.spawn(EntityType.CHICKEN, new BlockPos(4, 2, 4));
        ItemStack lasso = ModContent.LASSO.toStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, lasso);
        lasso.interactLivingEntity(player, chicken, InteractionHand.MAIN_HAND);
        helper.assertTrue(chicken.isRemoved() && lasso.getDamageValue() == 1, "Huhn noch da");
        ItemStack caught = player.getInventory().items.stream().filter(s -> s.getItem() instanceof AnimalItem).findFirst().orElse(ItemStack.EMPTY);
        helper.assertTrue(!caught.isEmpty() && AnimalItem.species(caught) == Species.CHICKEN, "kein Wölkchen");
        player.setItemInHand(InteractionHand.MAIN_HAND, caught.copy());
        BlockPos at = helper.absolutePos(ANCHOR);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        helper.assertTrue(anchor.count(Species.CHICKEN) == 1 && player.getMainHandItem().isEmpty(), "Huhn nicht oben");
        anchor.letDown(player, Species.CHICKEN);
        helper.assertTrue(anchor.count(Species.CHICKEN) == 0 && player.getInventory().contains(s -> s.getItem() instanceof AnimalItem), "Huhn nicht unten");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void namedAnimalsStay(GameTestHelper helper) {
        FakePlayer player = player(helper);
        Chicken chicken = helper.spawn(EntityType.CHICKEN, new BlockPos(4, 2, 4));
        chicken.setCustomName(net.minecraft.network.chat.Component.literal("Berta"));
        ItemStack lasso = ModContent.LASSO.toStack();
        lasso.interactLivingEntity(player, chicken, InteractionHand.MAIN_HAND);
        helper.assertTrue(!chicken.isRemoved(), "Berta ist weg");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void releasesOntoTheGround(GameTestHelper helper) {
        FakePlayer player = player(helper);
        helper.setBlock(new BlockPos(2, 2, 2), Blocks.GRASS_BLOCK);
        BlockPos at = helper.absolutePos(new BlockPos(2, 2, 2));
        for (Species species : List.of(Species.COW, Species.LAVA_COW)) {
            ItemStack stack = ModContent.animal(species);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
            helper.assertTrue(stack.isEmpty() == (species == Species.COW), species + " falsch behandelt");
        }
        helper.assertEntityPresent(EntityType.COW);
        helper.killAllEntities();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void herdGrowsToTheWantedNumber(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, Blocks.CHEST);
        herd(anchor, Species.COW, 2);
        anchor.want(Species.COW, 3);
        seconds(helper, anchor, 600);
        helper.assertTrue(anchor.count(Species.COW) == 2, "Nachwuchs ohne Futter");
        anchor.addFeed(400);
        seconds(helper, anchor, 100);
        helper.assertTrue(anchor.count(Species.COW) == 3, "nach 100 s: " + anchor.count(Species.COW));
        seconds(helper, anchor, 600);
        helper.assertTrue(anchor.count(Species.COW) == 5, "am Ende: " + anchor.count(Species.COW));
        helper.succeed();
    }

    /** Geht den ganzen Stammbaum durch, so wie im Spiel: Schmuck, Eltern, Zutaten, Knopf. */
    @GameTest(template = "empty")
    public static void everySpeciesCanBeReached(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, Blocks.CHEST);
        FakePlayer player = player(helper);
        anchor.setTier(5);
        for (Decor decor : Decor.values()) {
            player.getInventory().add(ModContent.DECOR.get(decor).toStack());
            anchor.toggleDecor(player, decor);
            helper.assertTrue(anchor.has(decor), decor + " steht nicht");
        }
        for (Species species : Species.values()) {
            helper.assertTrue(anchor.obstacle(player, species) != null, species + " kostet nichts");
            for (Species.Cost cost : species.costs()) {
                helper.assertTrue(cost.what().getItems().length > 0, species + ": Zutat fehlt");
                player.getInventory().add(cost.what().getItems()[0].copyWithCount(cost.count()));
            }
            helper.assertTrue(anchor.obstacle(player, species) == null, species + ": " + anchor.obstacle(player, species));
            anchor.start(player, species);
            helper.assertTrue(player.getInventory().isEmpty(), species + " verbraucht nicht alles");
            seconds(helper, anchor, PastureMath.projectSeconds(species.special(), true) + 1);
            helper.assertTrue(anchor.count(species) == 2, species + " kam nicht");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lureNeedsTheRightDecor(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, Blocks.CHEST);
        FakePlayer player = player(helper);
        player.getInventory().add(new ItemStack(Items.KELP, 16));
        anchor.start(player, Species.SQUID);
        helper.assertTrue(anchor.project() == null && anchor.pullUp(Species.SQUID) != null, "Tintenfisch ohne Teich");
        player.getInventory().add(ModContent.DECOR.get(Decor.POND).toStack());
        anchor.toggleDecor(player, Decor.POND);
        anchor.start(player, Species.SQUID);
        helper.assertTrue(anchor.project() == Species.SQUID, "geht nicht los");
        seconds(helper, anchor, 61);
        anchor.toggleDecor(player, Decor.POND);
        helper.assertTrue(anchor.has(Decor.POND), "Teich mit Tintenfischen abgebaut");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void milkAndLavaFlow(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, Blocks.CHEST);
        herd(anchor, Species.COW, 3);
        herd(anchor, Species.LAVA_COW, 3);
        seconds(helper, anchor, 181);
        about(helper, anchor.milk().getFluidAmount(), 2250, "Milch");
        about(helper, anchor.lava().getFluidAmount(), 1800, "Lava");
        FakePlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        BlockPos at = helper.absolutePos(ANCHOR);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        helper.assertTrue(player.getMainHandItem().is(Items.MILK_BUCKET), "Eimer: " + player.getMainHandItem());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mutedProductsStayUp(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, Blocks.CHEST);
        herd(anchor, Species.CHICKEN, 4);
        anchor.mute(Species.CHICKEN, 0);
        seconds(helper, anchor, 300);
        helper.assertTrue(count(helper, ANCHOR.below(), Items.EGG) == 0 && count(helper, ANCHOR.below(), Items.FEATHER) > 5, "Eier trotzdem");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void feedGoesInByHandAndByPipe(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, Blocks.CHEST);
        IItemHandler pipe = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(ANCHOR), Direction.UP);
        helper.assertTrue(pipe != null && pipe.insertItem(0, new ItemStack(Items.WHEAT, 10), false).isEmpty(), "Rohr geht nicht");
        helper.assertTrue(pipe.insertItem(0, new ItemStack(Items.DIRT), true).getCount() == 1, "Erde ist kein Futter");
        seconds(helper, anchor, 1);
        helper.assertTrue(anchor.feed() == 30, "Futter " + anchor.feed());
        FakePlayer player = player(helper);
        ItemStack hay = new ItemStack(Items.HAY_BLOCK, 64);
        player.setItemInHand(InteractionHand.MAIN_HAND, hay);
        anchor.useByHand(player, InteractionHand.MAIN_HAND, hay);
        helper.assertTrue(hay.getCount() == 64 - 17 && anchor.feed() == 30 + 17 * 27, "Rest " + hay.getCount());
        helper.assertTrue(ModContent.feed(new ItemStack(Items.WHEAT_SEEDS)) == 1, "Samen");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void heartsGoInOrder(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, Blocks.CHEST);
        FakePlayer player = player(helper);
        for (int tier : new int[] {3, 2, 2, 3, 4, 5}) {
            int before = anchor.tier();
            ItemStack heart = ModContent.HEARTS.get(tier - 2).toStack();
            player.setItemInHand(InteractionHand.MAIN_HAND, heart);
            anchor.useByHand(player, InteractionHand.MAIN_HAND, heart);
            helper.assertTrue(anchor.tier() == (tier == before + 1 ? tier : before) && heart.isEmpty() == (tier == before + 1), "Herz " + tier + " auf Stufe " + before);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void herdSurvivesMoving(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, Blocks.CHEST);
        FakePlayer player = player(helper);
        anchor.setTier(3);
        anchor.addFeed(300);
        herd(anchor, Species.CRYSTAL_SHEEP, 4);
        herd(anchor, Species.COW, 2);
        anchor.want(Species.COW, 7);
        anchor.move(5, 2, -3);
        anchor.mute(Species.COW, 1);
        player.getInventory().add(ModContent.DECOR.get(Decor.SALT).toStack());
        anchor.toggleDecor(player, Decor.SALT);
        List<ItemStack> drops = Block.getDrops(anchor.getBlockState(), helper.getLevel(), helper.absolutePos(ANCHOR), anchor);
        helper.assertTrue(drops.size() == 1, "Beute " + drops);
        helper.setBlock(ANCHOR, Blocks.AIR);
        BlockPos below = helper.absolutePos(ANCHOR.below());
        player.setItemInHand(InteractionHand.MAIN_HAND, drops.getFirst());
        ((net.minecraft.world.item.BlockItem) ModContent.ANCHOR_ITEM.get()).place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, drops.getFirst(),
                new BlockHitResult(Vec3.atCenterOf(below).add(0, 0.5, 0), Direction.UP, below, false)));
        AnchorBlockEntity again = helper.getBlockEntity(ANCHOR);
        helper.assertTrue(again != anchor && again.count(Species.CRYSTAL_SHEEP) == 4 && again.wanted(Species.COW) == 9 && again.tier() == 3 && again.has(Decor.SALT)
                && again.height() == AnchorBlockEntity.DEFAULT_HEIGHT + 5 && again.shiftX() == 2 && again.shiftZ() == -3 && again.isMuted(Species.COW, 1) && again.feed() == 300, "etwas ging verloren");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void freshAnchorsStack(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, Blocks.CHEST);
        ItemStack drop = Block.getDrops(anchor.getBlockState(), helper.getLevel(), helper.absolutePos(ANCHOR), (BlockEntity) anchor).getFirst();
        helper.assertTrue(ItemStack.isSameItemSameComponents(drop, ModContent.ANCHOR_ITEM.toStack()), "leerer Anker trägt Daten");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void goldenRamHelpsEveryone(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, Blocks.CHEST);
        herd(anchor, Species.SHEEP, 1);
        double before = anchor.perMinute(Species.SHEEP, 0);
        herd(anchor, Species.GOLDEN_RAM, 1);
        helper.assertTrue(Math.abs(anchor.perMinute(Species.SHEEP, 0) / before - 1.5) < 1e-6, "kein Bonus");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menuButtonsReachTheAnchor(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, Blocks.CHEST);
        FakePlayer player = player(helper);
        herd(anchor, Species.SHEEP, 2);
        AnchorMenu menu = new AnchorMenu(1, player.getInventory(), anchor);
        menu.clickMenuButton(player, AnchorMenu.WANT_PLUS_10 * 1000 + Species.SHEEP.ordinal());
        menu.clickMenuButton(player, AnchorMenu.WANT_MINUS * 1000 + Species.SHEEP.ordinal());
        menu.clickMenuButton(player, AnchorMenu.MOVE * 1000);
        for (int wrong : List.of(-5, 1999, 7999, 9999, 10999, 99999)) {
            menu.clickMenuButton(player, wrong);
        }
        helper.assertTrue(anchor.wanted(Species.SHEEP) == 11 && anchor.height() == AnchorBlockEntity.DEFAULT_HEIGHT + 1, "Knöpfe kommen nicht an");
        player.getInventory().setItem(20, new ItemStack(Items.WHEAT, 5));
        menu.quickMoveStack(player, menu.slots.stream().filter(s -> s.getItem().is(Items.WHEAT)).findFirst().orElseThrow().index);
        helper.assertTrue(anchor.feedSlot().getStackInSlot(0).getCount() == 5, "Umschaltklick");
        menu.removed(player);
        helper.succeed();
    }

    /** Wer in die Leere fällt, landet wieder dort, wo er zuletzt stand. Die Rettungswolke ist danach weg, das Vlies nicht. */
    @GameTest(template = "empty")
    public static void rescueFromTheVoid(GameTestHelper helper) {
        FakePlayer player = player(helper);
        BlockPos floor = new BlockPos(2, 2, 2);
        helper.setBlock(floor, Blocks.STONE);
        Vec3 stand = Vec3.atBottomCenterOf(helper.absolutePos(floor.above()));
        for (ItemStack saver : List.of(ItemStack.EMPTY, ModContent.RESCUE.toStack(), ModContent.FLEECE.toStack())) {
            boolean lost = saver.isEmpty();
            boolean spent = saver.is(ModContent.RESCUE);
            player.getInventory().clearContent();
            player.getInventory().setItem(12, saver);
            player.setPos(stand);
            player.setOnGround(true);
            player.tickCount = 10;
            CloudRescue.onTick(new PlayerTickEvent.Post(player));
            player.setOnGround(false);
            player.setPos(stand.x + 30, helper.getLevel().getMinBuildHeight() - 5, stand.z);
            CloudRescue.onTick(new PlayerTickEvent.Post(player));
            // Der Testspieler hat keine Verbindung und lässt sich nicht versetzen, darum zählt hier die Wirkung der Rettung.
            helper.assertTrue(player.hasEffect(MobEffects.SLOW_FALLING) != lost, "Rettung falsch mit " + saver);
            player.removeAllEffects();
            helper.assertTrue(player.getInventory().isEmpty() == (lost || spent), "Inventar falsch: " + player.getInventory().getItem(12));
        }
        helper.succeed();
    }

    /** 20 volle Weiden dürfen den Server nicht bremsen. */
    @GameTest(template = "empty")
    public static void isCheap(GameTestHelper helper) {
        AnchorBlockEntity anchor = place(helper, Blocks.CHEST);
        anchor.setTier(5);
        for (Species species : Species.values()) {
            if (!species.swims()) {
                herd(anchor, species, 4);
            }
        }
        seconds(helper, anchor, 200);
        ((net.minecraft.world.Container) helper.getBlockEntity(ANCHOR.below())).clearContent();
        long start = System.nanoTime();
        seconds(helper, anchor, 400);
        double each = (System.nanoTime() - start) / 400 / 1e6;
        System.out.println("TEMPO " + each + " ms je Weide und Sekunde");
        helper.assertTrue(each < 2, "zu langsam: " + each);
        helper.succeed();
    }
}
