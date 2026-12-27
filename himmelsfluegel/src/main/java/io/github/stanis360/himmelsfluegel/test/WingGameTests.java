package io.github.stanis360.himmelsfluegel.test;

import com.mojang.authlib.GameProfile;
import io.github.stanis360.himmelsfluegel.Content;
import io.github.stanis360.himmelsfluegel.Himmelsfluegel;
import io.github.stanis360.himmelsfluegel.logic.Mode;
import io.github.stanis360.himmelsfluegel.logic.Trick;
import io.github.stanis360.himmelsfluegel.logic.WingMath;
import io.github.stanis360.himmelsfluegel.net.WingAction;
import io.github.stanis360.himmelsfluegel.net.WingAction.Op;
import io.github.stanis360.himmelsfluegel.wings.Flight;
import io.github.stanis360.himmelsfluegel.wings.Growth;
import io.github.stanis360.himmelsfluegel.wings.Wearing;
import io.github.stanis360.himmelsfluegel.wings.Wings;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Himmelsfluegel.ID)
@PrefixGameTestTemplate(false)
public final class WingGameTests {
    private static final BlockPos MID = new BlockPos(8, 3, 8);

    private WingGameTests() {}

    /** Ein echter Spieler, dessen Pakete ins Leere gehen. Er steht auf einem Stein in der Mitte. */
    static ServerPlayer player(GameTestHelper helper, int stage) {
        GameProfile profile = new GameProfile(UUID.randomUUID(), "test");
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), profile, ClientInformation.createDefault());
        player.connection = new ServerGamePacketListenerImpl(helper.getLevel().getServer(), new Connection(PacketFlow.SERVERBOUND), player, CommonListenerCookie.createInitial(profile, false)) {
            @Override
            public void send(Packet<?> packet, @Nullable PacketSendListener listener) {}
        };
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        helper.setBlock(MID.below(), Blocks.STONE);
        player.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(MID)));
        player.setOnGround(true);
        if (stage > 0) {
            Growth.wear(player, Wings.FLUFF.withStage(stage));
        }
        return player;
    }

    static ServerPlayer flying(GameTestHelper helper, int stage) {
        ServerPlayer player = player(helper, stage);
        player.setPos(player.position().add(0, 4, 0));
        player.setOnGround(false);
        player.getAbilities().flying = true;
        return player;
    }

    static void ticks(ServerPlayer player, int count) {
        for (int i = 0; i < count; i++) {
            player.tickCount++;
            Wearing.tick(player);
        }
    }

    static void mode(ServerPlayer player, Mode mode) {
        new WingAction(Op.MODE, mode.ordinal()).run(player);
    }

    static boolean is(ServerPlayer player, Mode mode) {
        return Flight.of(player).mode == mode;
    }

    // ---------------------------------------------------------------- Anlegen und wachsen

    @GameTest(template = "empty")
    public static void wearAndTakeOff(GameTestHelper helper) {
        ServerPlayer player = player(helper, 0);
        helper.assertFalse(player.mayFly(), "ohne Flügel");
        player.setItemInHand(InteractionHand.MAIN_HAND, Wings.FLUFF.withStage(3).withMetres(777).toStack());
        player.gameMode.useItem(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().isEmpty() && Wings.of(player).stage() == 3 && player.mayFly(), "angelegt");
        player.setItemInHand(InteractionHand.MAIN_HAND, Wings.FLUFF.toStack());
        player.gameMode.useItem(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
        helper.assertTrue(Wings.of(player.getMainHandItem()).stage() == 3 && Wings.of(player).stage() == 1 && !player.mayFly(), "getauscht");
        player.getInventory().clearContent();
        new WingAction(Op.TAKE_OFF, 0).run(player);
        helper.assertTrue(!Wings.of(player).worn() && player.getInventory().countItem(Content.ITEM.get()) == 1, "abgelegt");
        new WingAction(Op.TAKE_OFF, 0).run(player);
        helper.assertValueEqual(player.getInventory().countItem(Content.ITEM.get()), 1, "nicht verdoppelt");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void creativeSwapKeepsTheOldPair(GameTestHelper helper) {
        ServerPlayer player = player(helper, 4);
        player.gameMode.changeGameModeForPlayer(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, Wings.FLUFF.toStack());
        player.gameMode.useItem(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
        helper.assertValueEqual(Wings.of(player).stage(), 1, "angelegt");
        helper.assertValueEqual(Wings.of(player.getMainHandItem()).stage(), 4, "alte in der Hand");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void growingCostsMetalOnce(GameTestHelper helper) {
        ServerPlayer player = player(helper, 1);
        player.getInventory().add(new ItemStack(Items.IRON_INGOT, 20));
        new WingAction(Op.GROW, 0).run(player);
        helper.assertValueEqual(Wings.of(player).stage(), 1, "noch nicht weit genug geflogen");
        Wings.set(player, Wings.of(player).withMetres(1e9));
        new WingAction(Op.GROW, 0).run(player);
        helper.assertTrue(Wings.of(player).stage() == 2 && Wings.of(player).metres() == 0 && player.mayFly(), "gewachsen");
        helper.assertValueEqual(player.getInventory().countItem(Items.IRON_INGOT), 4, "Eisen übrig");
        Wings.set(player, Wings.of(player).withMetres(1e9));
        new WingAction(Op.GROW, 0).run(player);
        helper.assertValueEqual(Wings.of(player).stage(), 2, "ohne Metall");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyStageHasAMetal(GameTestHelper helper) {
        ServerPlayer player = player(helper, 1);
        for (int stage = 2; stage <= WingMath.STAGES; stage++) {
            ItemStack[] options = Growth.metal(stage).getItems();
            helper.assertTrue(options.length > 0, "Metall für Stufe " + stage);
            player.getInventory().add(options[0].copyWithCount(16));
            Wings.set(player, Wings.of(player).withMetres(1e9));
            Growth.grow(player);
            helper.assertValueEqual(Wings.of(player).stage(), stage, "Stufe");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyFlightCounts(GameTestHelper helper) {
        ServerPlayer player = player(helper, 2);
        for (int i = 0; i < 40; i++) {
            player.setPos(player.position().add(0.25, 0, 0));
            ticks(player, 1);
        }
        helper.assertValueEqual(Wings.of(player).metres(), 0.0, "zu Fuß");
        player.getAbilities().flying = true;
        for (int i = 0; i < 40; i++) {
            player.setPos(player.position().add(-0.25, 0, 0));
            ticks(player, 1);
        }
        helper.assertTrue(Math.abs(Wings.of(player).metres() - 10) < 0.6, "geflogen: " + Wings.of(player).metres());
        player.setPos(player.position().add(0, 3000, 0));
        ticks(player, 20);
        helper.assertTrue(Wings.of(player).metres() < 11, "Teleport zählt nicht");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void switchesAreKept(GameTestHelper helper) {
        ServerPlayer player = flying(helper, 3);
        new WingAction(Op.TOGGLE, Trick.FREE.ordinal()).run(player);
        helper.assertFalse(player.mayFly(), "Freiflug aus");
        new WingAction(Op.TOGGLE, Trick.FREE.ordinal()).run(player);
        helper.assertTrue(player.mayFly(), "Freiflug an");
        new WingAction(Op.TOGGLE, Trick.BOOST.ordinal()).run(player);
        mode(player, Mode.BOOST);
        helper.assertTrue(is(player, Mode.NONE), "Boost aus");
        new WingAction(Op.TOGGLE, Trick.HOME.ordinal()).run(player);
        new WingAction(Op.TOGGLE, 77).run(player);
        helper.assertValueEqual(Wings.of(player).off(), Trick.BOOST.bit(), "nur bekannte Tricks");
        new WingAction(Op.LOOK, 2).run(player);
        new WingAction(Op.HIDE, 0).run(player);
        CompoundTag saved = new CompoundTag();
        player.saveWithoutId(saved);
        ServerPlayer later = player(helper, 0);
        later.load(saved);
        helper.assertValueEqual(Wings.of(later), Wings.of(player), "nach dem Laden");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wingsSurviveDeath(GameTestHelper helper) {
        ServerPlayer player = player(helper, 4);
        ServerPlayer reborn = player(helper, 0);
        reborn.restoreFrom(player, false);
        helper.assertValueEqual(Wings.of(reborn).stage(), 4, "nach dem Tod");
        ticks(reborn, 1);
        helper.assertTrue(reborn.mayFly(), "fliegt wieder");
        helper.succeed();
    }

    // ---------------------------------------------------------------- Tricks

    @GameTest(template = "empty")
    public static void boostUsesWindAndRefills(GameTestHelper helper) {
        ServerPlayer player = flying(helper, 3);
        mode(player, Mode.BOOST);
        ticks(player, 100);
        helper.assertTrue(is(player, Mode.BOOST) && Math.abs(Flight.of(player).wind - 0.5) < 0.02, "halber Wind: " + Flight.of(player).wind);
        ticks(player, 105);
        helper.assertTrue(is(player, Mode.NONE), "leer");
        mode(player, Mode.BOOST);
        helper.assertTrue(is(player, Mode.NONE), "erst erholen");
        ticks(player, 40);
        mode(player, Mode.BOOST);
        helper.assertTrue(is(player, Mode.BOOST), "wieder da");
        mode(player, Mode.NONE);
        ticks(player, 170);
        helper.assertValueEqual(Flight.of(player).wind, 1f, "voll");
        ServerPlayer young = flying(helper, 2);
        mode(young, Mode.BOOST);
        helper.assertTrue(is(young, Mode.NONE), "Stufe 2 kann das nicht");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void flyingSuitGivesTailwind(GameTestHelper helper) {
        ServerPlayer player = flying(helper, 3);
        ItemStack suit = new ItemStack(Items.IRON_CHESTPLATE);
        helper.assertFalse(Flight.tailwind(player), "ohne");
        suit.set(DataComponents.ATTRIBUTE_MODIFIERS, suit.getAttributeModifiers().withModifierAdded(NeoForgeMod.CREATIVE_FLIGHT, new AttributeModifier(Himmelsfluegel.id("test"), 1, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.CHEST));
        player.setItemSlot(EquipmentSlot.CHEST, suit);
        helper.assertTrue(Flight.tailwind(player), "mit");
        mode(player, Mode.BOOST);
        ticks(player, 200);
        helper.assertTrue(is(player, Mode.BOOST) && Math.abs(Flight.of(player).wind - 0.5) < 0.02, "hält doppelt so lange");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nothingHitsARoll(GameTestHelper helper) {
        ServerPlayer player = flying(helper, 4);
        mode(player, Mode.ROLL_LEFT);
        helper.assertTrue(CommonHooks.onEntityIncomingDamage(player, new net.neoforged.neoforge.common.damagesource.DamageContainer(player.damageSources().generic(), 5)), "Treffer abgewehrt");
        helper.assertFalse(CommonHooks.onEntityIncomingDamage(player, new net.neoforged.neoforge.common.damagesource.DamageContainer(player.damageSources().fellOutOfWorld(), 5)), "das Nichts bleibt gefährlich");
        ticks(player, WingMath.ROLL_TICKS + 1);
        helper.assertTrue(is(player, Mode.NONE), "vorbei");
        mode(player, Mode.ROLL_RIGHT);
        helper.assertTrue(is(player, Mode.NONE), "nicht ohne Pause");
        helper.assertFalse(CommonHooks.onEntityIncomingDamage(player, new net.neoforged.neoforge.common.damagesource.DamageContainer(player.damageSources().generic(), 5)), "danach wieder verwundbar");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void diveHitsMonstersOnly(GameTestHelper helper) {
        ServerPlayer player = flying(helper, 4);
        for (BlockPos pos : BlockPos.betweenClosed(MID.offset(-4, -1, -4), MID.offset(4, -1, 4))) {
            helper.setBlock(pos, Blocks.GLASS);
        }
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, MID.offset(2, 0, 0));
        var cow = helper.spawnWithNoFreeWill(EntityType.COW, MID.offset(-2, 0, 0));
        mode(player, Mode.DIVE);
        helper.assertTrue(is(player, Mode.DIVE), "Sturzflug");
        player.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(MID)));
        player.setOnGround(true);
        ticks(player, 1);
        helper.assertTrue(is(player, Mode.NONE), "gelandet");
        helper.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "Zombie getroffen");
        helper.assertValueEqual(cow.getHealth(), cow.getMaxHealth(), "Kuh");
        for (BlockPos pos : BlockPos.betweenClosed(MID.offset(-4, -1, -4), MID.offset(4, -1, 4))) {
            helper.assertBlockPresent(Blocks.GLASS, pos);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wingsCatchTheFall(GameTestHelper helper) {
        ServerPlayer player = player(helper, 2);
        Vec3 safe = player.position();
        ticks(player, 10);
        player.setOnGround(false);
        player.setPos(safe.x, player.level().getMinBuildHeight() - 5, safe.z);
        ticks(player, 4);
        helper.assertTrue(player.position().distanceTo(safe) < 0.1, "zurück am Rand: " + player.position());
        // Wer den Trick ausschaltet, fällt weiter.
        Growth.toggle(player, Trick.CATCH.ordinal());
        player.setOnGround(false);
        player.setPos(safe.x, player.level().getMinBuildHeight() - 5, safe.z);
        ticks(player, 8);
        helper.assertTrue(player.getY() < player.level().getMinBuildHeight(), "ausgeschaltet");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void homeGoesToTheChosenPlace(GameTestHelper helper) {
        ServerPlayer player = player(helper, 5);
        Vec3 home = player.position();
        new WingAction(Op.SET_HOME, 0).run(player);
        player.setPos(home.add(30, 40, 10));
        new WingAction(Op.FLY_HOME, 0).run(player);
        helper.assertTrue(player.position().distanceTo(home) < 0.6, "zu Hause: " + player.position());
        player.setPos(home.add(30, 40, 10));
        new WingAction(Op.FLY_HOME, 0).run(player);
        helper.assertTrue(player.position().distanceTo(home) > 20, "nicht zweimal sofort");
        new WingAction(Op.SET_HOME, 0).run(player);
        helper.assertTrue(Wings.of(player).home().isEmpty(), "vergessen");
        ServerPlayer young = player(helper, 4);
        new WingAction(Op.SET_HOME, 0).run(young);
        helper.assertTrue(Wings.of(young).home().isEmpty(), "erst ab Stufe 5");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void softLandingAndFullDigSpeed(GameTestHelper helper) {
        ServerPlayer player = flying(helper, 3);
        float health = player.getHealth();
        player.causeFallDamage(60, 1, player.damageSources().fall());
        helper.assertValueEqual(player.getHealth(), health, "kein Fallschaden");
        float air = EventHooks.getBreakSpeed(player, Blocks.STONE.defaultBlockState(), 1, BlockPos.ZERO);
        helper.assertValueEqual(air, 5f, "in der Luft");
        player.setOnGround(true);
        helper.assertValueEqual(EventHooks.getBreakSpeed(player, Blocks.STONE.defaultBlockState(), 1, BlockPos.ZERO), 1f, "am Boden");
        ServerPlayer young = flying(helper, 2);
        helper.assertValueEqual(EventHooks.getBreakSpeed(young, Blocks.STONE.defaultBlockState(), 1, BlockPos.ZERO), 1f, "Stufe 2");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void groundEndsNothingButTheFlight(GameTestHelper helper) {
        ServerPlayer player = flying(helper, 3);
        mode(player, Mode.HOVER);
        ticks(player, 30);
        helper.assertTrue(is(player, Mode.HOVER), "schwebt");
        player.getAbilities().flying = false;
        ticks(player, 1);
        helper.assertTrue(is(player, Mode.NONE), "gelandet");
        helper.succeed();
    }

    // ---------------------------------------------------------------- Alte Welten

    @GameTest(template = "empty")
    public static void oldJetpacksBecomeWings(GameTestHelper helper) throws Exception {
        if (ModList.get().isLoaded("ironjetpacks")) {
            helper.succeed();
            return;
        }
        CompoundTag old = TagParser.parseTag("{id:\"ironjetpacks:jetpack\",count:1,components:{\"ironjetpacks:jetpack_id\":\"ironjetpacks:diamond\",\"ironjetpacks:jetpack_engine\":1b,\"ironjetpacks:jetpack_hover\":0b,\"ironjetpacks:jetpack_throttle\":1.0d,\"ironjetpacks:jetpack_energy\":120000}}");
        ItemStack stack = ItemStack.parse(helper.getLevel().registryAccess(), old).orElse(ItemStack.EMPTY);
        helper.assertTrue(stack.is(Content.ITEM.get()), "umgewandelt: " + stack);
        ServerPlayer player = player(helper, 0);
        stack.inventoryTick(player.level(), player, 0, false);
        helper.assertValueEqual(Wings.of(stack).stage(), 2, "Stufe");
        helper.assertTrue(ItemStack.isSameItemSameComponents(stack, Wings.FLUFF.withStage(2).toStack()), "keine Reste: " + stack.getComponentsPatch());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipeWorks(GameTestHelper helper) {
        var recipe = helper.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(Himmelsfluegel.ID, "wings"));
        helper.assertTrue(recipe.isPresent() && recipe.get().value().getResultItem(helper.getLevel().registryAccess()).is(Content.ITEM.get()), "Rezept");
        helper.succeed();
    }
}
