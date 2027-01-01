package io.github.stanis360.lebendeswerkzeug.test;

import com.mojang.authlib.GameProfile;
import io.github.stanis360.lebendeswerkzeug.Content;
import io.github.stanis360.lebendeswerkzeug.LebendesWerkzeug;
import io.github.stanis360.lebendeswerkzeug.egg.EggBlock;
import io.github.stanis360.lebendeswerkzeug.egg.EggBlockEntity;
import io.github.stanis360.lebendeswerkzeug.logic.LifeMath;
import io.github.stanis360.lebendeswerkzeug.logic.Talent;
import io.github.stanis360.lebendeswerkzeug.logic.Trait;
import io.github.stanis360.lebendeswerkzeug.net.ToolAction;
import io.github.stanis360.lebendeswerkzeug.net.ToolAction.Op;
import io.github.stanis360.lebendeswerkzeug.offshoot.Gene;
import io.github.stanis360.lebendeswerkzeug.offshoot.Kind;
import io.github.stanis360.lebendeswerkzeug.offshoot.OffshootBlock;
import io.github.stanis360.lebendeswerkzeug.offshoot.OffshootBlockEntity;
import io.github.stanis360.lebendeswerkzeug.offshoot.OffshootMenu.Button;
import io.github.stanis360.lebendeswerkzeug.tool.Digging;
import io.github.stanis360.lebendeswerkzeug.tool.Food;
import io.github.stanis360.lebendeswerkzeug.tool.Growth;
import io.github.stanis360.lebendeswerkzeug.tool.Life;
import io.github.stanis360.lebendeswerkzeug.tool.Pouch;
import io.github.stanis360.lebendeswerkzeug.tool.LivingToolItem;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(LebendesWerkzeug.ID)
@PrefixGameTestTemplate(false)
public final class ToolGameTests {
    private static final BlockPos MID = new BlockPos(8, 5, 8);

    private ToolGameTests() {}

    static ItemStack tool(int stage, Consumer<Life.Edit> change) {
        ItemStack stack = Content.grown(stage);
        Life.Edit life = Life.of(stack).edit();
        change.accept(life);
        life.save(stack);
        return stack;
    }

    static void learn(Life.Edit life, Talent talent, int level) {
        life.practice[talent.ordinal()] = talent.needed(level);
    }

    static void trait(Life.Edit life, Trait trait) {
        life.traits[trait.stage() - 1] = trait.ordinal();
    }

    /** Ein echter Spieler, dessen Pakete ins Leere gehen. Er steht südlich der Mitte und schaut nach Norden darauf. */
    static ServerPlayer player(GameTestHelper helper, ItemStack held) {
        GameProfile profile = new GameProfile(UUID.randomUUID(), "test");
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), profile, ClientInformation.createDefault());
        player.connection = FakePlayerFactory.get(helper.getLevel(), profile).connection;
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        Vec3 at = helper.absoluteVec(new Vec3(8.5, 5.5 - player.getEyeHeight(), 11.5));
        player.setPos(at);
        player.setYRot(180);
        player.setYHeadRot(180);
        player.setXRot(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        Growth.enchant(held, helper.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)::getOrThrow);
        return player;
    }

    @GameTest(template = "empty")
    public static void eatsFromItsPouch(GameTestHelper helper) {
        ItemStack tool = tool(2, life -> life.food = 100);
        ServerPlayer player = player(helper, tool);
        ItemStack iron = new ItemStack(Items.IRON_INGOT, 64);
        helper.assertTrue(Pouch.put(tool, iron) && iron.isEmpty(), "Eisen passt nicht in den Beutel");
        ItemStack stone = new ItemStack(Items.STONE);
        helper.assertTrue(!Pouch.put(tool, stone) && stone.getCount() == 1, "Beutel nimmt Stein");
        player.tickCount = 20;
        tool.getItem().inventoryTick(tool, helper.getLevel(), player, 0, true);
        // 1.400 fehlen, ein Eisenbarren bringt 80: 17 Stück ohne Rest.
        helper.assertValueEqual(Life.of(tool).food(), 100 + 17 * 80, "Futter");
        helper.assertValueEqual(Pouch.of(tool).getFirst().getCount(), 47, "Rest im Beutel");
        helper.assertValueEqual(Pouch.take(tool, 0).getCount(), 47, "herausgenommen");
        helper.assertTrue(Pouch.of(tool).stream().allMatch(ItemStack::isEmpty), "Beutel nicht leer");
        helper.succeed();
    }

    static void ticking(GameTestHelper helper, ServerPlayer player) {
        helper.onEachTick(() -> Digging.tick(new PlayerTickEvent.Post(player)));
    }

    static void wall(GameTestHelper helper, Block block, int radius, int depth) {
        for (BlockPos pos : BlockPos.betweenClosed(MID.offset(-radius, -radius, -depth + 1), MID.offset(radius, radius, 0))) {
            helper.setBlock(pos, block);
        }
    }

    static int left(GameTestHelper helper, Block block) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 15, 15, 15)) {
            count += helper.getBlockState(pos).is(block) ? 1 : 0;
        }
        return count;
    }

    static int dropped(GameTestHelper helper, Item item) {
        return helper.getEntities(EntityType.ITEM).stream().map(ItemEntity::getItem).filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    static int inside(ChestBlockEntity chest, Item item) {
        return chest.countItem(item);
    }

    static void dig(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        player.gameMode.destroyBlock(helper.absolutePos(pos));
    }

    // ---------------------------------------------------------------- Ei

    @GameTest(template = "empty", timeoutTicks = 2400)
    public static void warmEggHatches(GameTestHelper helper) {
        helper.setBlock(MID.below(), Blocks.MAGMA_BLOCK);
        helper.setBlock(MID, Content.EGG.get());
        helper.runAfterDelay(1000, () -> helper.assertTrue(helper.getBlockState(MID).is(Content.EGG.get()) && helper.getBlockState(MID).getValue(EggBlock.CRACKS) > 0, "Risse"));
        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(Content.EGG.get(), MID);
            helper.assertValueEqual(dropped(helper, Content.TOOL.get()), 1, "geschlüpft");
        });
    }

    @GameTest(template = "empty")
    public static void eggNeedsLitCampfire(GameTestHelper helper) {
        helper.setBlock(MID, Content.EGG.get());
        EggBlockEntity egg = helper.getBlockEntity(MID);
        helper.assertFalse(egg.isWarm(), "allein kalt");
        helper.setBlock(MID.east(), Blocks.FURNACE);
        helper.assertFalse(egg.isWarm(), "kalter Ofen");
        helper.setBlock(MID.east(), Blocks.CAMPFIRE);
        helper.assertTrue(egg.isWarm(), "Lagerfeuer");
        helper.succeed();
    }

    // ---------------------------------------------------------------- Graben

    @GameTest(template = "empty")
    public static void untrainedDigsOneBlockAndGetsHungry(GameTestHelper helper) {
        wall(helper, Blocks.STONE, 2, 1);
        ServerPlayer player = player(helper, tool(1, l -> {}));
        ticking(helper, player);
        dig(helper, player, MID);
        helper.runAfterDelay(5, () -> {
            helper.assertValueEqual(left(helper, Blocks.STONE), 24, "Steine");
            Life life = Life.of(player.getMainHandItem());
            helper.assertValueEqual(life.food(), 499, "Futter");
            helper.assertValueEqual(life.practice(Talent.STONE), 1, "Übung");
            helper.assertValueEqual(life.growth(), 1, "Wachstum");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void stoneTalentDigsAreas(GameTestHelper helper) {
        wall(helper, Blocks.STONE, 4, 1);
        helper.setBlock(MID.east(), Blocks.FURNACE);
        ServerPlayer player = player(helper, tool(4, l -> learn(l, Talent.STONE, 1)));
        ticking(helper, player);
        dig(helper, player, MID);
        helper.runAfterDelay(5, () -> {
            helper.assertValueEqual(left(helper, Blocks.STONE), 80 - 8, "3 x 3 ohne den Ofen");
            helper.assertBlockPresent(Blocks.FURNACE, MID.east());
            player.setItemInHand(InteractionHand.MAIN_HAND, tool(4, l -> {
                learn(l, Talent.STONE, 3);
                trait(l, Trait.WIDE);
            }));
            helper.setBlock(MID, Blocks.STONE);
            player.setShiftKeyDown(true);
            dig(helper, player, MID);
            player.setShiftKeyDown(false);
        });
        helper.runAfterDelay(10, () -> {
            helper.assertValueEqual(left(helper, Blocks.STONE), 72, "beim Schleichen nur einer");
            helper.setBlock(MID, Blocks.STONE);
            dig(helper, player, MID);
        });
        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(left(helper, Blocks.STONE), 0, "9 x 9");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void tunnelDigsFiveDeepButSparesHardBlocks(GameTestHelper helper) {
        wall(helper, Blocks.STONE, 1, 6);
        helper.setBlock(MID.north(2), Blocks.OBSIDIAN);
        ServerPlayer player = player(helper, tool(5, l -> {
            learn(l, Talent.STONE, 1);
            trait(l, Trait.TUNNEL);
        }));
        ticking(helper, player);
        dig(helper, player, MID);
        helper.runAfterDelay(8, () -> {
            helper.assertValueEqual(left(helper, Blocks.STONE), 9, "nur die sechste Schicht bleibt");
            helper.assertBlockPresent(Blocks.OBSIDIAN, MID.north(2));
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void learnsAtTheThreshold(GameTestHelper helper) {
        wall(helper, Blocks.STONE, 1, 1);
        ServerPlayer player = player(helper, tool(1, l -> l.practice[Talent.STONE.ordinal()] = Talent.STONE.needed(1) - 1));
        ticking(helper, player);
        dig(helper, player, MID);
        helper.assertValueEqual(Life.of(player.getMainHandItem()).level(Talent.STONE), 1, "Talentstufe");
        // Mehr als Stufe 1 lernt ein Schlüpfling nicht, die Übung geht aber nicht verloren.
        Life capped = Life.of(tool(1, l -> learn(l, Talent.STONE, 3)));
        helper.assertValueEqual(capped.level(Talent.STONE), 1, "Grenze Stufe 1");
        helper.assertValueEqual(Life.of(tool(4, l -> learn(l, Talent.STONE, 3))).level(Talent.STONE), 3, "Grenze Stufe 4");
        helper.succeed();
    }

    static void plant(GameTestHelper helper, BlockPos base) {
        helper.setBlock(base.below(), Blocks.DIRT);
        for (int y = 2; y <= 5; y++) {
            for (BlockPos pos : BlockPos.betweenClosed(base.offset(-1, y, -1), base.offset(1, y, 1))) {
                helper.setBlock(pos, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 1));
            }
        }
        for (int y = 0; y < 5; y++) {
            helper.setBlock(base.above(y), Blocks.OAK_LOG);
        }
    }

    @GameTest(template = "empty")
    public static void fellsTreesButNotHouses(GameTestHelper helper) {
        plant(helper, MID);
        for (int y = 0; y < 5; y++) {
            helper.setBlock(new BlockPos(2, 2 + y, 2), Blocks.OAK_LOG);
        }
        ServerPlayer player = player(helper, tool(1, l -> learn(l, Talent.WOOD, 1)));
        ticking(helper, player);
        dig(helper, player, new BlockPos(2, 2, 2));
        dig(helper, player, MID);
        helper.runAfterDelay(6, () -> {
            helper.assertValueEqual(left(helper, Blocks.OAK_LOG), 4, "nur der Pfosten steht noch");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void masterFellerTakesLeavesAndReplants(GameTestHelper helper) {
        plant(helper, MID);
        ServerPlayer player = player(helper, tool(4, l -> {
            learn(l, Talent.WOOD, 3);
            trait(l, Trait.FORTUNE);
        }));
        ticking(helper, player);
        dig(helper, player, MID);
        helper.runAfterDelay(15, () -> {
            helper.assertValueEqual(left(helper, Blocks.OAK_LOG), 0, "Stämme");
            helper.assertValueEqual(left(helper, Blocks.OAK_LEAVES), 0, "Blätter");
            // Setzlinge fallen zufällig. Gab es einen, dann steht er wieder da.
            helper.assertTrue(dropped(helper, Items.OAK_SAPLING) == 0 || helper.getBlockState(MID).is(Blocks.OAK_SAPLING), "nachgepflanzt");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void veinSmeltsDoublesAndGoesHome(GameTestHelper helper) {
        BlockPos home = new BlockPos(2, 2, 2);
        helper.setBlock(home, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(home);
        for (int i = 0; i < 6; i++) {
            helper.setBlock(MID.offset(i % 2, i / 2, 0), Blocks.IRON_ORE);
        }
        ItemStack stack = tool(5, l -> {
            learn(l, Talent.ORE, 1);
            trait(l, Trait.SMELT);
            trait(l, Trait.HOME);
            trait(l, Trait.DOUBLE);
        });
        ServerPlayer player = player(helper, stack);
        ticking(helper, player);
        player.setShiftKeyDown(true);
        BlockPos at = helper.absolutePos(home);
        stack.getItem().onItemUseFirst(stack, new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(at.getCenter(), Direction.UP, at, false)));
        player.setShiftKeyDown(false);
        helper.assertTrue(Life.of(stack).home().isPresent(), "Lager gemerkt");
        dig(helper, player, MID);
        helper.runAfterDelay(6, () -> {
            helper.assertValueEqual(left(helper, Blocks.IRON_ORE), 0, "Ader");
            helper.assertValueEqual(inside(chest, Items.IRON_INGOT), 12, "Barren in der Kiste");
            helper.assertValueEqual(dropped(helper, Items.IRON_INGOT), 0, "nichts am Boden");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void silkAndMagnet(GameTestHelper helper) {
        helper.setBlock(MID, Blocks.STONE);
        ServerPlayer player = player(helper, tool(2, l -> {
            trait(l, Trait.SILK);
            trait(l, Trait.MAGNET);
        }));
        dig(helper, player, MID);
        helper.assertValueEqual(player.getInventory().countItem(Items.STONE), 1, "Stein im Ganzen im Inventar");
        new ToolAction(false, Op.TOGGLE, Trait.SILK.bit()).run(player);
        helper.setBlock(MID, Blocks.STONE);
        dig(helper, player, MID);
        helper.assertValueEqual(player.getInventory().countItem(Items.COBBLESTONE), 1, "ausgeschaltet: Bruchstein");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tiersAndSpeed(GameTestHelper helper) {
        BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState();
        helper.assertFalse(tool(1, l -> {}).isCorrectToolForDrops(obsidian), "Stufe 1 schafft keinen Obsidian");
        helper.assertTrue(tool(2, l -> {}).isCorrectToolForDrops(obsidian), "Stufe 2 schafft Obsidian");
        helper.assertTrue(tool(1, l -> {}).isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()), "Stufe 1 schafft Diamant");
        BlockState stone = Blocks.STONE.defaultBlockState();
        float full = tool(3, l -> {}).getDestroySpeed(stone);
        helper.assertValueEqual(full, 15f, "Tempo");
        helper.assertValueEqual(tool(3, l -> l.food = 0).getDestroySpeed(stone), full * LifeMath.HUNGRY, "hungrig");
        helper.assertValueEqual(tool(3, l -> l.boost = 5).getDestroySpeed(stone), full * LifeMath.BOOST, "beflügelt");
        for (Block block : new Block[] {Blocks.OAK_LOG, Blocks.DIRT, Blocks.HAY_BLOCK, Blocks.OAK_LEAVES}) {
            helper.assertValueEqual(tool(3, l -> {}).getDestroySpeed(block.defaultBlockState()), full, "Tempo " + block);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- Fressen und Wachsen

    @GameTest(template = "empty")
    public static void metalsFeed(GameTestHelper helper) {
        helper.assertValueEqual(Food.of(new ItemStack(Items.IRON_INGOT)).food(), 80, "Eisen");
        helper.assertValueEqual(Food.of(new ItemStack(Items.IRON_BLOCK)).food(), 720, "Eisenblock");
        helper.assertValueEqual(Food.of(new ItemStack(Items.IRON_NUGGET)).food(), 8, "Eisenklumpen");
        helper.assertTrue(Food.of(new ItemStack(Items.DIAMOND)) == null, "Diamant ist kein Metall");
        ServerPlayer player = player(helper, tool(1, l -> l.food = 100));
        player.getInventory().setItem(5, new ItemStack(Items.IRON_INGOT, 20));
        new ToolAction(false, Op.EAT_ONE, 5).run(player);
        helper.assertValueEqual(Life.of(player.getMainHandItem()).food(), 180, "ein Barren");
        new ToolAction(false, Op.EAT_STACK, 5).run(player);
        helper.assertValueEqual(Life.of(player.getMainHandItem()).food(), 500, "satt");
        helper.assertValueEqual(player.getInventory().getItem(5).getCount(), 15, "nichts verschwendet");
        new ToolAction(false, Op.EAT_STACK, 5).run(player);
        helper.assertValueEqual(player.getInventory().getItem(5).getCount(), 15, "satt frisst es nicht");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void growsThroughAllStages(GameTestHelper helper) {
        ServerPlayer player = player(helper, tool(1, l -> {}));
        for (int stage = 1; stage < LifeMath.STAGES; stage++) {
            new ToolAction(false, Op.GROW, 0).run(player);
            helper.assertValueEqual(Life.of(player.getMainHandItem()).stage(), stage, "ohne Übung kein Wachsen");
            Life.Edit life = Life.of(player.getMainHandItem()).edit();
            life.growth = LifeMath.growthNeeded(stage);
            life.save(player.getMainHandItem());
            new ToolAction(false, Op.GROW, 0).run(player);
            helper.assertValueEqual(Life.of(player.getMainHandItem()).stage(), stage, "ohne Metall kein Wachsen");
            ItemStack metal = Growth.metal(stage + 1).getItems()[0].copyWithCount(LifeMath.metalNeeded(stage) + 1);
            player.getInventory().setItem(9, metal);
            new ToolAction(false, Op.GROW, 0).run(player);
            helper.assertValueEqual(Life.of(player.getMainHandItem()).stage(), stage + 1, "gewachsen");
            helper.assertValueEqual(player.getInventory().getItem(9).getCount(), 1, "Metall bezahlt");
            player.getInventory().setItem(9, ItemStack.EMPTY);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void choosesOneOfThreeAndRelearns(GameTestHelper helper) {
        ServerPlayer player = player(helper, tool(3, l -> {}));
        ItemStack stack = player.getMainHandItem();
        new ToolAction(false, Op.CHOOSE, Trait.BLINK.ordinal()).run(player);
        helper.assertFalse(Life.of(stack).has(Trait.BLINK), "Stufe 4 ist noch zu");
        new ToolAction(false, Op.CHOOSE, Trait.SIGHT.ordinal()).run(player);
        helper.assertTrue(Life.of(stack).uses(Trait.SIGHT), "gewählt");
        new ToolAction(false, Op.CHOOSE, Trait.LEAP.ordinal()).run(player);
        helper.assertTrue(Life.of(stack).has(Trait.SIGHT), "Umlernen kostet");
        player.getInventory().setItem(9, Growth.metal(3).getItems()[0].copyWithCount(LifeMath.RELEARN));
        new ToolAction(false, Op.CHOOSE, Trait.LEAP.ordinal()).run(player);
        helper.assertTrue(Life.of(stack).uses(Trait.LEAP) && !Life.of(stack).has(Trait.SIGHT), "umgelernt");
        helper.assertTrue(player.getInventory().getItem(9).isEmpty(), "bezahlt");
        // Zwei Fähigkeiten auf demselben Rechtsklick schalten sich gegenseitig aus.
        Life.Edit life = Life.of(stack).edit();
        life.stage = 4;
        life.save(stack);
        new ToolAction(false, Op.CHOOSE, Trait.BLINK.ordinal()).run(player);
        helper.assertTrue(Life.of(stack).uses(Trait.BLINK) && !Life.of(stack).uses(Trait.LEAP), "Blinzeln an, Satz aus");
        new ToolAction(false, Op.TOGGLE, Trait.LEAP.bit()).run(player);
        helper.assertTrue(!Life.of(stack).uses(Trait.BLINK) && Life.of(stack).uses(Trait.LEAP), "umgeschaltet");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void survivesSaving(GameTestHelper helper) {
        ItemStack stack = tool(4, l -> {
            learn(l, Talent.FIGHT, 2);
            trait(l, Trait.MAGNET);
            l.off = 5;
            l.buds = 3;
            l.owner = java.util.Optional.of(UUID.randomUUID());
        });
        var registries = helper.getLevel().registryAccess();
        ItemStack loaded = ItemStack.parse(registries, stack.save(registries)).orElseThrow();
        helper.assertTrue(ItemStack.isSameItemSameComponents(stack, loaded), "gespeichert und geladen");
        var buffer = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), registries);
        ItemStack.STREAM_CODEC.encode(buffer, stack);
        helper.assertTrue(ItemStack.isSameItemSameComponents(stack, ItemStack.STREAM_CODEC.decode(buffer)), "über das Netz");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void comesBackFromTheVoid(GameTestHelper helper) {
        ItemEntity entity = new ItemEntity(helper.getLevel(), 0, helper.getLevel().getMinBuildHeight() - 20, 0, Content.TOOL.toStack());
        Content.TOOL.get().onEntityItemUpdate(entity.getItem(), entity);
        helper.assertTrue(entity.getY() > helper.getLevel().getMinBuildHeight(), "zurück aus der Leere");
        helper.assertFalse(Content.TOOL.get().canBeHurtBy(entity.getItem(), helper.getLevel().damageSources().cactus()), "Kaktus schadet nicht");
        helper.succeed();
    }

    // ---------------------------------------------------------------- Rechtsklick

    @GameTest(template = "empty")
    public static void harvestsAndReplants(GameTestHelper helper) {
        BlockState ripe = ((CropBlock) Blocks.WHEAT).getStateForAge(7);
        for (BlockPos pos : BlockPos.betweenClosed(MID.offset(-2, 0, -2), MID.offset(2, 0, 2))) {
            helper.setBlock(pos.below(), Blocks.FARMLAND);
            helper.setBlock(pos, ripe);
        }
        helper.setBlock(MID.east(), ((CropBlock) Blocks.WHEAT).getStateForAge(3));
        ServerPlayer player = player(helper, tool(1, l -> learn(l, Talent.HARVEST, 1)));
        BlockPos at = helper.absolutePos(MID);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(at.getCenter(), Direction.UP, at, false)));
        helper.assertValueEqual(dropped(helper, Items.WHEAT), 8, "Weizen");
        helper.assertBlockProperty(MID, CropBlock.AGE, 0);
        helper.assertBlockProperty(MID.east(), CropBlock.AGE, 3);
        helper.assertBlockProperty(MID.east(2), CropBlock.AGE, 7);
        helper.assertValueEqual(Life.of(player.getMainHandItem()).practice(Talent.HARVEST), Talent.HARVEST.needed(1) + 8, "Übung");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sparksStripsAndBlinks(GameTestHelper helper) {
        helper.setBlock(MID, Blocks.STONE);
        helper.setBlock(MID.west(3), Blocks.OAK_LOG);
        ServerPlayer player = player(helper, tool(4, l -> {
            trait(l, Trait.SPARK);
            trait(l, Trait.BLINK);
        }));
        for (BlockPos pos : new BlockPos[] {MID, MID.west(3)}) {
            BlockPos at = helper.absolutePos(pos);
            player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(at.getCenter(), Direction.UP, at, false)));
        }
        helper.assertBlockPresent(Content.SPARK.get(), MID.above());
        helper.assertBlockPresent(Blocks.STRIPPED_OAK_LOG, MID.west(3));
        helper.setBlock(MID.above(), Blocks.AIR);
        Vec3 to = helper.relativeVec(LivingToolItem.blinkTarget(player));
        helper.assertTrue(to.distanceTo(new Vec3(8.5, 6, 8.5)) < 0.6, "landet auf dem Stein, nicht bei " + to);
        helper.succeed();
    }

    // ---------------------------------------------------------------- Kämpfen

    @GameTest(template = "empty")
    public static void fightsAndDoublesLoot(GameTestHelper helper) {
        helper.setBlock(MID.below(), Blocks.STONE);
        var zombie = helper.spawnWithNoFreeWill(EntityType.CREEPER, MID);
        ServerPlayer player = player(helper, tool(5, l -> {
            learn(l, Talent.FIGHT, 3);
            trait(l, Trait.SOUL);
            trait(l, Trait.MAGNET);
        }));
        player.setHealth(10);
        for (int i = 0; i < 3 && zombie.isAlive(); i++) {
            zombie.invulnerableTime = 0;
            player.attack(zombie);
        }
        // Der Testspieler tickt nicht und trägt deshalb keine Waffenwerte.
        if (zombie.isAlive()) {
            zombie.setHealth(0.5f);
            zombie.invulnerableTime = 0;
            zombie.hurt(player.damageSources().playerAttack(player), 100);
        }
        helper.assertFalse(zombie.isAlive(), "besiegt");
        helper.assertValueEqual(player.getHealth(), 12f, "geheilt");
        helper.assertValueEqual(Life.of(player.getMainHandItem()).practice(Talent.FIGHT), Talent.FIGHT.needed(3) + 1, "Übung");
        helper.assertValueEqual(player.getInventory().countItem(Items.GUNPOWDER) % 2, 0, "Beute doppelt");
        helper.assertValueEqual(dropped(helper, Items.GUNPOWDER), 0, "Beute eingesammelt");
        helper.succeed();
    }

    // ---------------------------------------------------------------- Ableger

    static OffshootBlockEntity offshoot(GameTestHelper helper, Kind kind, Direction facing, Life from) {
        helper.setBlock(MID, Content.OFFSHOOT_BLOCKS.get(kind).get().defaultBlockState().setValue(OffshootBlock.FACING, facing));
        OffshootBlockEntity offshoot = helper.getBlockEntity(MID);
        offshoot.inherit(Gene.of(from));
        return offshoot;
    }

    static ChestBlockEntity chest(GameTestHelper helper, BlockPos pos, ItemStack... items) {
        helper.setBlock(pos, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(pos);
        for (int i = 0; i < items.length; i++) {
            chest.setItem(i, items[i]);
        }
        return chest;
    }

    @GameTest(template = "empty")
    public static void budsGrowAndArePicked(GameTestHelper helper) {
        helper.setBlock(MID, Blocks.STONE);
        ServerPlayer player = player(helper, tool(2, l -> {
            l.sap = LifeMath.BUD_COST - 1;
            trait(l, Trait.FORTUNE);
        }));
        dig(helper, player, MID);
        helper.assertValueEqual(Life.of(player.getMainHandItem()).buds(), 1, "Knospe");
        new ToolAction(false, Op.PICK, Kind.TAPPER.ordinal()).run(player);
        new ToolAction(false, Op.PICK, Kind.TAPPER.ordinal()).run(player);
        ItemStack found = player.getInventory().items.stream().filter(s -> s.is(Content.OFFSHOOTS.get(Kind.TAPPER).get())).findFirst().orElse(ItemStack.EMPTY);
        helper.assertValueEqual(found.getCount(), 1, "gepflückt");
        helper.assertTrue(found.get(Content.GENE.get()).has(Trait.FORTUNE), "geerbt");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void nibblerFillsChestAndSmelts(GameTestHelper helper) {
        ChestBlockEntity chest = chest(helper, MID.south());
        for (BlockPos pos : BlockPos.betweenClosed(MID.offset(-1, -1, -1), MID.offset(1, 1, -1))) {
            helper.setBlock(pos, Blocks.COBBLESTONE);
        }
        helper.setBlock(MID.offset(1, 1, -1), Blocks.BEDROCK);
        offshoot(helper, Kind.NIBBLER, Direction.NORTH, Life.of(tool(3, l -> trait(l, Trait.SMELT))));
        helper.succeedWhen(() -> {
            helper.assertValueEqual(inside(chest, Items.STONE), 8, "geschmolzen in der Kiste");
            helper.assertBlockPresent(Blocks.BEDROCK, MID.offset(1, 1, -1));
        });
    }

    @GameTest(template = "empty")
    public static void nibblerWaitsForRipeCrops(GameTestHelper helper) {
        ChestBlockEntity chest = chest(helper, MID.south());
        helper.setBlock(MID.north().below(), Blocks.FARMLAND);
        helper.setBlock(MID.north(), ((CropBlock) Blocks.WHEAT).getStateForAge(4));
        offshoot(helper, Kind.NIBBLER, Direction.NORTH, Life.of(tool(2, l -> {})));
        helper.runAfterDelay(30, () -> {
            helper.assertBlockProperty(MID.north(), CropBlock.AGE, 4);
            helper.setBlock(MID.north(), ((CropBlock) Blocks.WHEAT).getStateForAge(7));
        });
        helper.runAfterDelay(60, () -> {
            helper.assertBlockProperty(MID.north(), CropBlock.AGE, 0);
            helper.assertValueEqual(inside(chest, Items.WHEAT), 1, "geerntet");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void setterPlacesFromChest(GameTestHelper helper) {
        ChestBlockEntity chest = chest(helper, MID.south(), new ItemStack(Items.STICK, 5), new ItemStack(Items.STONE, 7));
        offshoot(helper, Kind.SETTER, Direction.NORTH, Life.of(tool(5, l -> {})));
        helper.succeedWhen(() -> {
            helper.assertValueEqual(left(helper, Blocks.STONE), 7, "gesetzt");
            helper.assertValueEqual(inside(chest, Items.STICK), 5, "Stöcke bleiben");
        });
    }

    @GameTest(template = "empty")
    public static void redstoneStopsAndPulses(GameTestHelper helper) {
        chest(helper, MID.south(), new ItemStack(Items.STONE, 7));
        OffshootBlockEntity offshoot = offshoot(helper, Kind.SETTER, Direction.NORTH, Life.of(tool(3, l -> {})));
        for (int i = 0; i < 3; i++) {
            offshoot.press(Button.MODE);
        }
        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(left(helper, Blocks.STONE), 0, "wartet auf den Impuls");
            helper.setBlock(MID.above(), Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(50, () -> {
            helper.assertValueEqual(left(helper, Blocks.STONE), 1, "einmal je Impuls");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void tapperUsesBlocksAndItems(GameTestHelper helper) {
        helper.setBlock(MID.north(2), Blocks.STONE);
        helper.setBlock(MID.north(), Blocks.STONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACING, Direction.SOUTH));
        offshoot(helper, Kind.TAPPER, Direction.NORTH, Life.of(tool(2, l -> {})));
        helper.runAfterDelay(25, () -> {
            helper.assertBlockProperty(MID.north(), ButtonBlock.POWERED, true);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void tapperMilksCows(GameTestHelper helper) {
        ChestBlockEntity chest = chest(helper, MID.south());
        helper.setBlock(MID.north().below(), Blocks.STONE);
        helper.spawnWithNoFreeWill(EntityType.COW, MID.north());
        OffshootBlockEntity offshoot = offshoot(helper, Kind.TAPPER, Direction.NORTH, Life.of(tool(2, l -> {})));
        offshoot.items().setStackInSlot(0, new ItemStack(Items.BUCKET, 2));
        helper.runAfterDelay(40, () -> {
            int milk = inside(chest, Items.MILK_BUCKET);
            for (int i = 0; i < 9; i++) {
                milk += offshoot.items().getStackInSlot(i).is(Items.MILK_BUCKET) ? 1 : 0;
            }
            helper.assertValueEqual(milk, 2, "Milch");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void tapperStrikesWithLeft(GameTestHelper helper) {
        helper.setBlock(MID.north().below(), Blocks.STONE);
        var pig = helper.spawnWithNoFreeWill(EntityType.PIG, MID.north());
        OffshootBlockEntity offshoot = offshoot(helper, Kind.TAPPER, Direction.NORTH, Life.of(tool(2, l -> {})));
        offshoot.items().setStackInSlot(0, new ItemStack(Items.DIAMOND_SWORD));
        offshoot.press(Button.SIDE);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(pig.getHealth() <= 3, "getroffen, noch " + pig.getHealth());
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void toolRaisesOffshootAndDropKeepsGene(GameTestHelper helper) {
        OffshootBlockEntity offshoot = offshoot(helper, Kind.NIBBLER, Direction.NORTH, Life.of(tool(2, l -> {})));
        ServerPlayer player = player(helper, tool(4, l -> trait(l, Trait.SILK)));
        BlockPos at = helper.absolutePos(MID);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(at.getCenter(), Direction.UP, at, false));
        helper.assertValueEqual(offshoot.gene().stage(), 4, "mitgewachsen");
        helper.assertTrue(offshoot.gene().has(Trait.SILK), "geerbt");
        helper.getLevel().destroyBlock(at, true);
        ItemStack drop = helper.getEntities(EntityType.ITEM).getFirst().getItem();
        helper.assertValueEqual(drop.get(Content.GENE.get()), new Gene(4, 1 << Trait.SILK.ordinal()), "Beute behält das Erbe");
        helper.succeed();
    }

    // ---------------------------------------------------------------- Alte Welten

    @GameTest(template = "empty")
    public static void adoptsJustDireThings(GameTestHelper helper) {
        if (ModList.get().isLoaded("justdirethings")) {
            helper.succeed();
            return;
        }
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "justdirethings:ferricore_ingot");
        tag.putInt("count", 12);
        ItemStack loaded = ItemStack.parse(helper.getLevel().registryAccess(), tag).orElse(ItemStack.EMPTY);
        helper.assertTrue(loaded.is(Items.IRON_INGOT) && loaded.getCount() == 12, "Ferricore wird Eisen, ist " + loaded);
        CompoundTag components = new CompoundTag();
        components.putInt("justdirethings:forge_energy", 5);
        tag.putString("id", "justdirethings:ferricore_pickaxe");
        tag.putInt("count", 1);
        tag.put("components", components);
        ItemStack pickaxe = ItemStack.parse(helper.getLevel().registryAccess(), tag).orElse(ItemStack.EMPTY);
        helper.assertTrue(pickaxe.is(Content.TOOL.get()), "Ferricore-Hacke wird lebendes Werkzeug, ist " + pickaxe);
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("justdirethings:clickert1"));
        helper.assertTrue(block == Content.OFFSHOOT_BLOCKS.get(Kind.TAPPER).get(), "Klicker wird Tipp-Ableger, ist " + block);
        helper.assertTrue(BuiltInRegistries.BLOCK_ENTITY_TYPE.get(ResourceLocation.parse("justdirethings:clickert1")) == Content.OFFSHOOT_ENTITY.get(), "auch sein Inneres");
        helper.succeed();
    }
}
