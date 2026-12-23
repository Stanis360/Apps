package io.github.stanis360.albtraumfaenger.test;

import io.github.stanis360.albtraumfaenger.Albtraumfaenger;
import io.github.stanis360.albtraumfaenger.ModContent;
import io.github.stanis360.albtraumfaenger.block.CatcherBlockEntity;
import io.github.stanis360.albtraumfaenger.block.CushionBlockEntity;
import io.github.stanis360.albtraumfaenger.entity.NightmareEntity;
import io.github.stanis360.albtraumfaenger.entity.OmenEntity;
import io.github.stanis360.albtraumfaenger.entity.OrbEntity;
import io.github.stanis360.albtraumfaenger.logic.DreamMath;
import io.github.stanis360.albtraumfaenger.logic.Fear;
import io.github.stanis360.albtraumfaenger.logic.Nightmare;
import io.github.stanis360.albtraumfaenger.player.Gifts;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Albtraumfaenger.ID)
@PrefixGameTestTemplate(false)
public final class DreamGameTests {
    private static final int FLOOR = 2;
    private static final BlockPos CATCHER = new BlockPos(8, FLOOR + 1, 4);
    private static final BlockPos CHEST = new BlockPos(8, FLOOR + 1, 8);
    private static final BlockPos CUSHION = CHEST.above();
    private static final int LONG = 1200;

    private DreamGameTests() {}

    // ---------------------------------------------------------------- Aufbau

    private static void floor(GameTestHelper helper) {
        for (int x = 1; x < 16; x++) {
            for (int z = 1; z < 16; z++) {
                helper.setBlock(new BlockPos(x, FLOOR, z), Blocks.STONE);
            }
        }
    }

    private static CatcherBlockEntity catcher(GameTestHelper helper, int tier, int depth, Fear... fears) {
        floor(helper);
        helper.setBlock(CATCHER, ModContent.CATCHER.get().defaultBlockState().setValue(
                net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        CatcherBlockEntity catcher = helper.getBlockEntity(CATCHER);
        if (tier > 1) {
            catcher.items().setStackInSlot(CatcherBlockEntity.NET_SLOT, ModContent.NETS.get(tier - 2).toStack());
        }
        catcher.setDepth(depth);
        for (int i = 0; i < fears.length; i++) {
            catcher.items().setStackInSlot(i, fearItem(fears[i], 64));
        }
        return catcher;
    }

    private static ItemStack fearItem(Fear fear, int count) {
        Item item = switch (fear) {
            case DARK -> Items.COAL;
            case DEEP -> Items.KELP;
            case FIRE -> Items.MAGMA_BLOCK;
            case HEIGHT -> Items.FEATHER;
            case SILENCE -> Items.WHITE_WOOL;
            case HUNGER -> Items.ROTTEN_FLESH;
        };
        return new ItemStack(item, count);
    }

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper helper, Vec3 spot) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 at = helper.absoluteVec(spot);
        player.moveTo(at.x, at.y, at.z, 180, 0);
        player.setOnGround(true);
        return player;
    }

    private static ServerPlayer player(GameTestHelper helper) {
        return player(helper, new Vec3(8.5, FLOOR + 1, 13.5));
    }

    /** Nachgestellte Spieler verlassen den Server, sonst stören sie die nächsten Tests. */
    private static void done(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    private static NightmareEntity nightmare(GameTestHelper helper) {
        List<NightmareEntity> found = helper.getEntities(ModContent.NIGHTMARE_ENTITY.get());
        helper.assertTrue(found.size() == 1, "Erwartet genau einen Albtraum, sind " + found.size());
        return found.getFirst();
    }

    private static int count(ServerPlayer player, Item item) {
        return player.getInventory().countItem(item);
    }

    private static CushionBlockEntity cushion(GameTestHelper helper, int depth, Fear fear) {
        floor(helper);
        helper.setBlock(CHEST, Blocks.CHEST);
        helper.setBlock(CUSHION, ModContent.CUSHION.get());
        CushionBlockEntity cushion = helper.getBlockEntity(CUSHION);
        cushion.setItem(ModContent.tamed(new Nightmare(List.of(fear), depth)));
        return cushion;
    }

    private static int inChest(GameTestHelper helper, BlockPos pos, Item item) {
        return helper.<ChestBlockEntity>getBlockEntity(pos).countItem(item);
    }

    /** Startet einen Kampf und ruft in jedem Tick {@code play} auf. */
    private static void fight(GameTestHelper helper, CatcherBlockEntity catcher, ServerPlayer player, BiConsumer<NightmareEntity, Integer> play) {
        catcher.beginDream(1);
        NightmareEntity[] body = {null};
        int[] ticks = {-5};
        helper.onEachTick(() -> {
            int tick = ticks[0]++;
            if (tick == -1) {
                body[0] = nightmare(helper);
                catcher.wake(player);
                helper.assertTrue(body[0].state() == NightmareEntity.State.AWAKE, "Er ist nicht aufgewacht");
            } else if (tick >= 0) {
                play.accept(body[0], tick);
            }
        });
    }

    private static void strikeAll(GameTestHelper helper, ServerPlayer player) {
        helper.getEntities(ModContent.ORB_ENTITY.get()).stream().filter(orb -> !orb.returned()).forEach(orb -> orb.skipAttackInteraction(player));
    }

    // ---------------------------------------------------------------- Träumen

    @GameTest(template = "empty")
    public static void dreamCostsFearAndHangsANightmare(GameTestHelper helper) {
        CatcherBlockEntity catcher = catcher(helper, 4, 40, Fear.DARK, Fear.FIRE);
        catcher.beginDream(1);
        helper.assertTrue(catcher.items().getStackInSlot(0).getCount() == 64 - DreamMath.fearCost(40), "Falscher Preis");
        helper.assertTrue(!catcher.canDream(), "Nur ein Albtraum auf einmal");
        helper.runAfterDelay(5, () -> {
            NightmareEntity body = nightmare(helper);
            helper.assertTrue(body.fears().equals(List.of(Fear.DARK, Fear.FIRE)) && body.depth() == 40, "Falscher Albtraum");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void everyFearHasItsItem(GameTestHelper helper) {
        for (Fear fear : Fear.values()) {
            helper.assertTrue(ModContent.fearOf(fearItem(fear, 1)) == fear, "Falsch zugeordnet: " + fear);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void smallNetLimitsDepthAndFears(GameTestHelper helper) {
        CatcherBlockEntity catcher = catcher(helper, 1, 90, Fear.DARK, Fear.FIRE);
        helper.assertTrue(catcher.depth() == DreamMath.maxDepth(1), "Zu tief: " + catcher.depth());
        helper.assertTrue(catcher.fears().equals(List.of(Fear.DARK)), "Zu viele Ängste");
        helper.succeed();
    }

    /** Ein Nickerchen am Tag, so wie es ein Spieler macht: ins Bett legen und warten. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void napByDayCatchesANightmare(GameTestHelper helper) {
        CatcherBlockEntity catcher = catcher(helper, 2, 8, Fear.HUNGER);
        BlockPos foot = new BlockPos(8, FLOOR + 1, 9);
        helper.setBlock(foot, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.FOOT));
        helper.setBlock(foot.north(), Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.HEAD));
        ServerPlayer player = player(helper, new Vec3(9.5, FLOOR + 1, 9.5));
        helper.getLevel().setDayTime(1000);
        long before = helper.getLevel().getDayTime();
        helper.runAfterDelay(3, () -> {
            player.startSleepInBed(helper.absolutePos(foot.north())).ifLeft(problem -> helper.fail("Kein Schlaf: " + problem));
        });
        helper.onEachTick(() -> {
            if (player.isSleeping()) {
                player.doTick();
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(catcher.dream() != null, "Noch kein Albtraum");
            helper.assertTrue(!player.isSleeping(), "Er schläft noch");
            helper.assertTrue(helper.getLevel().getDayTime() - before < 400, "Die Zeit wurde vorgespult");
            helper.getLevel().getServer().getPlayerList().remove(player);
        });
    }

    @GameTest(template = "empty")
    public static void withoutCatcherNobodyNaps(GameTestHelper helper) {
        floor(helper);
        BlockPos foot = new BlockPos(8, FLOOR + 1, 9);
        helper.setBlock(foot, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.FOOT));
        helper.setBlock(foot.north(), Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.HEAD));
        ServerPlayer player = player(helper, new Vec3(9.5, FLOOR + 1, 9.5));
        helper.getLevel().setDayTime(1000);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(player.startSleepInBed(helper.absolutePos(foot.north())).left().isPresent(), "Schlaf am Tag ohne Fänger");
            done(helper, player);
        });
    }

    // ---------------------------------------------------------------- Kampf

    @GameTest(template = "empty", timeoutTicks = LONG)
    public static void strikingShadowsBackWins(GameTestHelper helper) {
        CatcherBlockEntity catcher = catcher(helper, 3, 20, Fear.DARK);
        ServerPlayer player = player(helper);
        fight(helper, catcher, player, (body, tick) -> {
            if (body.state() == NightmareEntity.State.AWAKE) {
                strikeAll(helper, player);
                return;
            }
            helper.assertTrue(catcher.beaten(), "Nicht als besiegt vermerkt");
            helper.assertTrue(Gifts.active(player, Fear.DARK), "Die Gabe fehlt");
            helper.assertTrue(helper.getEntities(ModContent.ORB_ENTITY.get()).isEmpty(), "Es fliegen noch Schatten");
            body.skipAttackInteraction(player);
            helper.assertTrue(count(player, ModContent.SHARDS.get(Fear.DARK).get()) == DreamMath.shards(20, 1, 1), "Falsche Beute");
            helper.assertTrue(count(player, ModContent.PEARL.get()) == 1, "Perle fehlt");
            helper.assertTrue(catcher.dream() == null, "Das Netz ist nicht frei");
            done(helper, player);
        });
    }

    /** Wer nur dasteht, verliert, behält aber alles, was er hat, und sein Leben. */
    @GameTest(template = "empty", timeoutTicks = LONG)
    public static void doingNothingLosesOnlyTheNightmare(GameTestHelper helper) {
        CatcherBlockEntity catcher = catcher(helper, 3, 25, Fear.DARK);
        ServerPlayer player = player(helper);
        player.getInventory().add(new ItemStack(Items.DIAMOND, 5));
        float health = player.getHealth();
        fight(helper, catcher, player, (body, tick) -> {
            if (catcher.dream() != null) {
                return;
            }
            helper.assertTrue(player.getHealth() == health && count(player, Items.DIAMOND) == 5, "Der Kampf hat mehr als Mut gekostet");
            helper.assertTrue(count(player, ModContent.SHARDS.get(Fear.DARK).get()) == 1, "Der Trost fehlt");
            helper.assertTrue(!Gifts.active(player, Fear.DARK), "Gabe ohne Sieg");
            done(helper, player);
        });
    }

    @GameTest(template = "empty", timeoutTicks = LONG)
    public static void rightClickTames(GameTestHelper helper) {
        CatcherBlockEntity catcher = catcher(helper, 1, 3, Fear.HUNGER);
        ServerPlayer player = player(helper);
        fight(helper, catcher, player, (body, tick) -> {
            if (body.state() == NightmareEntity.State.AWAKE) {
                strikeAll(helper, player);
                return;
            }
            body.interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
            helper.assertTrue(count(player, ModContent.TAMED.get()) == 1, "Kein gezähmter Albtraum");
            helper.assertTrue(count(player, ModContent.SHARDS.get(Fear.HUNGER).get()) == 0, "Beute und Zähmen zugleich");
            helper.assertTrue(!Gifts.active(player, Fear.HUNGER), "Gabe schon vor Tiefe " + DreamMath.GIFT_DEPTH);
            done(helper, player);
        });
    }

    /** Ein Traum aus drei Ängsten nutzt mit der Zeit alle drei Angriffe. */
    @GameTest(template = "empty", timeoutTicks = LONG * 3)
    public static void everyAttackAppears(GameTestHelper helper) {
        CatcherBlockEntity catcher = catcher(helper, 5, 100, Fear.DEEP, Fear.FIRE, Fear.HEIGHT);
        catcher.items().setStackInSlot(CatcherBlockEntity.PLUSH_SLOT, ModContent.PLUSH.toStack(3));
        ServerPlayer player = player(helper);
        Set<OmenEntity.Kind> seen = new HashSet<>();
        fight(helper, catcher, player, (body, tick) -> {
            // Sieht nur zu: Schatten und Zeichen verschwinden, bevor sie treffen.
            helper.getEntities(ModContent.OMEN_ENTITY.get()).forEach(omen -> {
                seen.add(omen.kind());
                omen.discard();
            });
            helper.getEntities(ModContent.ORB_ENTITY.get()).forEach(OrbEntity::discard);
            if (seen.containsAll(Set.of(OmenEntity.Kind.WAVE, OmenEntity.Kind.EMBER, OmenEntity.Kind.REFUGE))) {
                done(helper, player);
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = LONG)
    public static void movingWhileItListensCostsCourage(GameTestHelper helper) {
        CatcherBlockEntity catcher = catcher(helper, 3, 5, Fear.SILENCE);
        ServerPlayer player = player(helper);
        fight(helper, catcher, player, (body, tick) -> {
            helper.getEntities(ModContent.ORB_ENTITY.get()).forEach(OrbEntity::discard);
            if (body.cue() == NightmareEntity.Cue.LISTEN) {
                player.setPos(player.position().add(0.3, 0, 0));
            }
            if (body.courage() < body.maxCourage()) {
                done(helper, player);
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = LONG)
    public static void leavingTheFightCalmsIt(GameTestHelper helper) {
        CatcherBlockEntity catcher = catcher(helper, 1, 3, Fear.FIRE);
        ServerPlayer player = player(helper);
        fight(helper, catcher, player, (body, tick) -> {
            if (tick == 5) {
                player.setPos(player.position().add(500, 0, 0));
            }
            if (tick > 5 && body.state() == NightmareEntity.State.HANGING) {
                helper.assertTrue(catcher.dream() != null, "Der Albtraum ist weg");
                done(helper, player);
            }
        });
    }

    // ---------------------------------------------------------------- Fänger als Maschine

    @GameTest(template = "empty")
    public static void nightWatchFillsTheOutput(GameTestHelper helper) {
        CatcherBlockEntity catcher = catcher(helper, 1, 1);
        catcher.items().setStackInSlot(CatcherBlockEntity.WATCH_SLOT, ModContent.tamed(new Nightmare(List.of(Fear.DEEP), 40)));
        CompoundTag tag = catcher.saveWithoutMetadata(helper.getLevel().registryAccess());
        tag.putDouble("watch", DreamMath.WATCH_TICKS - 3);
        catcher.loadWithComponents(tag, helper.getLevel().registryAccess());
        helper.runAfterDelay(8, () -> {
            IItemHandler pipe = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(CATCHER), Direction.DOWN);
            int half = DreamMath.shards(40, 1, 1) / 2;
            ItemStack out = pipe.extractItem(CatcherBlockEntity.FIRST_OUTPUT_SLOT, 64, false);
            helper.assertTrue(out.is(ModContent.SHARDS.get(Fear.DEEP).get()) && out.getCount() >= half, "Falsche Wache: " + out);
            helper.assertTrue(catcher.watchShare() < 0.1, "Die Wache beginnt nicht von vorn");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void pipesOnlyReachFearsAndLoot(GameTestHelper helper) {
        catcher(helper, 5, 1);
        CatcherBlockEntity catcher = helper.getBlockEntity(CATCHER);
        IItemHandler pipe = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(CATCHER), Direction.UP);
        helper.assertTrue(pipe.insertItem(0, fearItem(Fear.FIRE, 10), false).isEmpty(), "Angst passt nicht hinein");
        helper.assertTrue(pipe.insertItem(1, new ItemStack(Items.STICK), false).getCount() == 1, "Stock ist keine Angst");
        for (int slot = 0; slot < CatcherBlockEntity.FIRST_OUTPUT_SLOT; slot++) {
            helper.assertTrue(pipe.extractItem(slot, 64, false).isEmpty(), "Platz " + slot + " lässt sich leeren");
        }
        helper.assertTrue(!catcher.items().getStackInSlot(CatcherBlockEntity.NET_SLOT).isEmpty(), "Das Netz ist weg");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void catcherRemembersEverything(GameTestHelper helper) {
        CatcherBlockEntity catcher = catcher(helper, 4, 33, Fear.HEIGHT, Fear.DEEP);
        catcher.beginDream(1.6);
        CompoundTag tag = catcher.saveWithoutMetadata(helper.getLevel().registryAccess());
        CatcherBlockEntity copy = new CatcherBlockEntity(catcher.getBlockPos(), catcher.getBlockState());
        copy.loadWithComponents(tag, helper.getLevel().registryAccess());
        helper.assertTrue(copy.dream().equals(catcher.dream()) && copy.tired() == 1.6 && copy.depth() == 33 && copy.tier() == 4, "Etwas ging verloren");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breakingDropsTheContents(GameTestHelper helper) {
        CatcherBlockEntity catcher = catcher(helper, 3, 10, Fear.DARK);
        catcher.beginDream(1);
        helper.runAfterDelay(5, () -> {
            helper.setBlock(CATCHER, Blocks.AIR);
            helper.runAfterDelay(5, () -> {
                helper.assertItemEntityPresent(ModContent.NETS.get(1).get(), CATCHER, 4);
                helper.assertItemEntityPresent(Items.COAL, CATCHER, 4);
                helper.assertEntityNotPresent(ModContent.NIGHTMARE_ENTITY.get());
                helper.succeed();
            });
        });
    }

    // ---------------------------------------------------------------- Arbeiten

    @GameTest(template = "empty")
    public static void whirlCollectsItems(GameTestHelper helper) {
        cushion(helper, 20, Fear.DEEP);
        helper.spawnItem(Items.DIAMOND, new Vec3(4.5, FLOOR + 1.5, 4.5));
        helper.spawnItem(Items.EMERALD, new Vec3(12.5, FLOOR + 1.5, 9.5));
        helper.succeedWhen(() -> helper.assertTrue(inChest(helper, CHEST, Items.DIAMOND) == 1 && inChest(helper, CHEST, Items.EMERALD) == 1, "Noch nicht alles da"));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void heaterSmeltsWithoutFuel(GameTestHelper helper) {
        cushion(helper, 30, Fear.FIRE);
        BlockPos furnace = new BlockPos(11, FLOOR + 1, 8);
        helper.setBlock(furnace, Blocks.FURNACE);
        AbstractFurnaceBlockEntity entity = helper.getBlockEntity(furnace);
        entity.setItem(0, new ItemStack(Items.RAW_IRON, 4));
        helper.succeedWhen(() -> helper.assertTrue(entity.getItem(2).getCount() == 4, "Noch nicht fertig"));
    }

    @GameTest(template = "empty")
    public static void carrierMovesItems(GameTestHelper helper) {
        CushionBlockEntity cushion = cushion(helper, 20, Fear.HEIGHT);
        BlockPos goal = new BlockPos(2, FLOOR + 1, 2);
        helper.setBlock(goal, Blocks.CHEST);
        cushion.setTarget(helper.absolutePos(goal));
        helper.<ChestBlockEntity>getBlockEntity(CHEST).setItem(5, new ItemStack(Items.GOLD_INGOT, 50));
        helper.succeedWhen(() -> helper.assertTrue(inChest(helper, goal, Items.GOLD_INGOT) == 50 && inChest(helper, CHEST, Items.GOLD_INGOT) == 0, "Noch unterwegs"));
    }

    @GameTest(template = "empty", timeoutTicks = 700)
    public static void shepherdBreedsCows(GameTestHelper helper) {
        cushion(helper, 60, Fear.SILENCE);
        helper.<ChestBlockEntity>getBlockEntity(CHEST).setItem(0, new ItemStack(Items.WHEAT, 10));
        Cow a = helper.spawn(EntityType.COW, new BlockPos(5, FLOOR + 1, 8));
        Cow b = helper.spawn(EntityType.COW, new BlockPos(6, FLOOR + 1, 8));
        helper.succeedWhen(() -> {
            helper.assertTrue(a.isInLove() || b.isInLove() || helper.getEntities(EntityType.COW).size() > 2, "Noch nicht gefüttert");
            helper.assertTrue(inChest(helper, CHEST, Items.WHEAT) == 8, "Falsche Menge Weizen");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void harvesterReapsAndReplants(GameTestHelper helper) {
        cushion(helper, 30, Fear.HUNGER);
        BlockPos field = new BlockPos(6, FLOOR + 1, 6);
        helper.setBlock(field.below(), Blocks.FARMLAND);
        helper.setBlock(field, ((CropBlock) Blocks.WHEAT).getStateForAge(CropBlock.MAX_AGE));
        BlockPos cane = new BlockPos(4, FLOOR + 1, 6);
        for (int i = 0; i < 3; i++) {
            helper.setBlock(cane.above(i), Blocks.CACTUS);
        }
        helper.succeedWhen(() -> {
            helper.assertTrue(inChest(helper, CHEST, Items.WHEAT) == 1, "Kein Weizen");
            helper.assertBlockPresent(Blocks.WHEAT, field);
            helper.assertTrue(helper.getBlockState(field).getValue(CropBlock.AGE) < CropBlock.MAX_AGE, "Nicht neu gesät");
        });
    }

    @GameTest(template = "empty")
    public static void guardKeepsMonstersAway(GameTestHelper helper) {
        cushion(helper, 10, Fear.DARK);
        BlockPos center = helper.absolutePos(CUSHION);
        int radius = DreamMath.guardRadius(10);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(CushionBlockEntity.guarded(helper.getLevel(), center.east(radius - 1)), "Zu kleiner Bereich");
            helper.assertTrue(!CushionBlockEntity.guarded(helper.getLevel(), center.above(radius + 200)), "Zu großer Bereich");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void brokenCushionReturnsTheNightmare(GameTestHelper helper) {
        cushion(helper, 10, Fear.DEEP);
        helper.setBlock(CHEST, Blocks.AIR);
        helper.setBlock(CUSHION, Blocks.AIR);
        helper.runAfterDelay(3, () -> {
            List<ItemEntity> items = helper.getEntities(EntityType.ITEM);
            helper.assertTrue(items.stream().anyMatch(i -> i.getItem().has(ModContent.NIGHTMARE.get())), "Der Albtraum ist verloren");
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- Gaben

    @GameTest(template = "empty")
    public static void giftsCanBeSwitchedOff(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        for (Fear fear : Fear.values()) {
            helper.assertTrue(!Gifts.active(player, fear), "Gabe ohne Grund");
            Gifts.give(player, fear);
            helper.assertTrue(Gifts.active(player, fear), "Gabe fehlt");
        }
        Gifts.toggle(player, Fear.HEIGHT);
        helper.assertTrue(!Gifts.active(player, Fear.HEIGHT) && Gifts.active(player, Fear.FIRE), "Falsche Gabe ausgeschaltet");
        player.getFoodData().setFoodLevel(3);
        helper.onEachTick(player::doTick);
        helper.runAfterDelay(90, () -> {
            helper.assertTrue(player.getFoodData().getFoodLevel() >= 5, "Er bleibt hungrig");
            helper.assertTrue(player.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION), "Er sieht nichts");
            done(helper, player);
        });
    }
}
