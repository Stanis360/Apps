package io.github.stanis360.klangkraftwerk.test;

import io.github.stanis360.klangkraftwerk.Klangkraftwerk;
import io.github.stanis360.klangkraftwerk.ModContent;
import io.github.stanis360.klangkraftwerk.block.CrystalBlock;
import io.github.stanis360.klangkraftwerk.block.CrystalBlockEntity;
import io.github.stanis360.klangkraftwerk.block.HeartBlockEntity;
import io.github.stanis360.klangkraftwerk.item.UpgradeType;
import io.github.stanis360.klangkraftwerk.logic.Chord;
import io.github.stanis360.klangkraftwerk.logic.Harmony;
import io.github.stanis360.klangkraftwerk.logic.KlangMath;
import io.github.stanis360.klangkraftwerk.menu.HeartMenu;
import io.github.stanis360.klangkraftwerk.world.SongBook;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts.
 * Jeder Test hat seine eigene Gruppe und räumt auf, weil Herzen sonst die Kristalle des Nachbartests finden
 * und das Klangbuch für die ganze Welt gilt.
 */
@GameTestHolder(Klangkraftwerk.ID)
@PrefixGameTestTemplate(false)
public final class KlangGameTests {
    private static final BlockPos HEART = new BlockPos(8, 2, 8);
    private static final int ALL_CHORDS = (1 << Chord.values().length) - 1;

    private KlangGameTests() {}

    private static HeartBlockEntity placeHeart(GameTestHelper helper, int tier, int crystals, int crystalTier, double growth) {
        for (int i = 0; i < crystals; i++) {
            BlockPos pos = new BlockPos(1 + i % 8 * 2, 1, 2 + i / 8 * 3);
            helper.setBlock(pos, ModContent.CRYSTALS.get(crystalTier - 1).get());
            CrystalBlockEntity crystal = helper.getBlockEntity(pos);
            crystal.setGrowth(growth);
        }
        helper.setBlock(HEART, ModContent.HEART.get());
        HeartBlockEntity heart = helper.getBlockEntity(HEART);
        if (tier > 1) {
            heart.items().setStackInSlot(UpgradeType.HEART.ordinal(), ModContent.HEART_TIERS.get(tier - 2).toStack());
        }
        return heart;
    }

    private static SongBook book(GameTestHelper helper, int known) {
        SongBook book = SongBook.of(helper.getLevel());
        book.setKnown(known);
        return book;
    }

    private static void finish(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 16, 4, 16)) {
            helper.setBlock(pos, Blocks.AIR);
        }
        book(helper, 0);
        helper.succeed();
    }

    /** Glaskristalle hinstellen genügt: Die Quinte im ersten Takt klingt von allein. */
    @GameTest(batch = "start", template = "empty", timeoutTicks = 200)
    public static void newHeartPlaysAtOnce(GameTestHelper helper) {
        SongBook book = book(helper, 0);
        HeartBlockEntity heart = placeHeart(helper, 1, 3, 1, 0);
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(heart.energy() > 1_000 && heart.energy() < 4_000, "Strom: " + heart.energy());
            helper.assertTrue(book.known() == Chord.FIFTH.bit(), "Die Quinte fehlt im Klangbuch");
            helper.assertTrue(heart.status() == HeartBlockEntity.Status.RISING, "Status: " + heart.status());
            CrystalBlockEntity crystal = helper.getBlockEntity(new BlockPos(1, 1, 2));
            helper.assertTrue(crystal.growth() > 0.015 && crystal.growth() < 0.035, "Wachstum: " + crystal.growth());
            finish(helper);
        });
    }

    /** Beim Umziehen bleibt das Lied im Klangherz, ein frisches Herz bleibt stapelbar. */
    @GameTest(batch = "moving", template = "empty", timeoutTicks = 200)
    public static void keepsTheSongWhenMoved(GameTestHelper helper) {
        HeartBlockEntity heart = placeHeart(helper, 1, 0, 1, 0);
        helper.assertTrue(!dropped(helper, heart).has(ModContent.SONG.get()), "Ein frisches Herz braucht kein Lied am Gegenstand");
        heart.setBar(0, Chord.MAJOR.mask);
        heart.setBar(1, Chord.MINOR.mask);
        ItemStack stack = dropped(helper, heart);
        BlockPos target = helper.absolutePos(new BlockPos(4, 2, 4));
        helper.setBlock(new BlockPos(4, 1, 4), Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(target.getBottomCenter(), Direction.UP, target.below(), false)));
        HeartBlockEntity moved = helper.getBlockEntity(new BlockPos(4, 2, 4));
        helper.assertTrue(moved.bar(0) == Chord.MAJOR.mask && moved.bar(1) == Chord.MINOR.mask, "Das Lied ist weg");
        finish(helper);
    }

    private static ItemStack dropped(GameTestHelper helper, HeartBlockEntity heart) {
        List<ItemStack> drops = Block.getDrops(heart.getBlockState(), helper.getLevel(), heart.getBlockPos(), heart);
        helper.assertTrue(drops.size() == 1, "Beute: " + drops);
        return drops.getFirst();
    }

    @GameTest(batch = "power", template = "empty", timeoutTicks = 200)
    public static void deliversTheComputedPowerAtEveryCrystal(GameTestHelper helper) {
        book(helper, 0);
        HeartBlockEntity heart = placeHeart(helper, 2, 6, 2, 1);
        heart.setBar(0, Chord.MAJOR.mask);
        heart.setBar(1, Harmony.transpose(Chord.MINOR.mask, 9));
        heart.setResonance(1);
        helper.runAfterDelay(10, () -> {
            heart.energyOutput().extractEnergy(Integer.MAX_VALUE, false);
            helper.runAfterDelay(100, () -> {
                List<Integer> song = heart.song();
                double expected = 100 * 6 * KlangMath.crystalPower(2, 1) * Harmony.meanChordPower(song, 6) * Harmony.songPower(song)
                        * KlangMath.bookPower(0b11);
                double ratio = heart.energy() / expected;
                helper.assertTrue(ratio > 0.98 && ratio < 1.02, "Strom " + heart.energy() + " statt " + expected);
                IEnergyStorage crystal = helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK,
                        helper.absolutePos(new BlockPos(1, 1, 2)), null);
                helper.assertTrue(crystal != null && crystal.extractEnergy(1000, false) == 1000, "Kristall gibt keinen Strom");
                finish(helper);
            });
        });
    }

    /** Volle Ausbaustufe: über 19 Mio. FE pro Tick müssen auch durch eine einzige Seite passen. */
    @GameTest(batch = "endgame", template = "empty", timeoutTicks = 200)
    public static void endgameReachesTwentyMillion(GameTestHelper helper) {
        book(helper, ALL_CHORDS);
        HeartBlockEntity heart = placeHeart(helper, 5, 16, 5, 1);
        heart.items().setStackInSlot(UpgradeType.POWER.ordinal(), ModContent.POWER.toStack(8));
        heart.items().setStackInSlot(UpgradeType.ECHO.ordinal(), ModContent.ECHO.toStack(8));
        heart.items().setStackInSlot(UpgradeType.CONDUCTOR.ordinal(), ModContent.CONDUCTOR.toStack());
        helper.runAfterDelay(10, () -> {
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            helper.assertTrue(new HeartMenu(1, player.getInventory(), heart).clickMenuButton(player, HeartMenu.CONDUCT_BUTTON), "Dirigent");
            helper.assertTrue(heart.song().size() == 8, "Lied: " + heart.song());
            heart.setResonance(1);
            heart.energyOutput().extractEnergy(Integer.MAX_VALUE, false);
            helper.runAfterDelay(50, () -> {
                IEnergyStorage side = helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(HEART), Direction.DOWN);
                int taken = side == null ? 0 : side.extractEnergy(Integer.MAX_VALUE, false);
                helper.assertTrue(taken > 50 * 19_000_000 && taken < 52 * 21_000_000, "Strom: " + taken);
                helper.assertTrue(heart.stage() == 5, "Stufe: " + heart.stage());
                finish(helper);
            });
        });
    }

    @GameTest(batch = "discover", template = "empty")
    public static void chordsNeedEnoughCrystals(GameTestHelper helper) {
        SongBook book = book(helper, 0);
        HeartBlockEntity heart = placeHeart(helper, 1, 2, 1, 0);
        heart.setBar(0, Chord.MAJOR.mask);
        helper.assertTrue(book.known() == 0, "Zwei Kristalle können kein Dur spielen");
        helper.assertTrue(heart.status() == HeartBlockEntity.Status.FEW_CRYSTALS, "Status: " + heart.status());
        heart.setBar(1, Chord.MAJOR_7.mask);
        helper.assertTrue(heart.bar(1) == 0, "Vier Töne sind auf Stufe 1 zu viel");
        heart.setBar(2, Chord.FIFTH.mask);
        helper.assertTrue(heart.bar(2) == 0, "Takt 3 gibt es auf Stufe 1 noch nicht");
        heart.setBar(0, 1 << 14);
        helper.assertTrue(heart.bar(0) == Chord.MAJOR.mask, "Töne außerhalb des Rads müssen abgelehnt werden");
        // Ein zu voller Takt aus besseren Zeiten lässt sich Ton für Ton leeren.
        heart.items().setStackInSlot(UpgradeType.HEART.ordinal(), ModContent.HEART_TIERS.getLast().toStack());
        heart.setBar(1, Chord.MAJOR_SCALE.mask);
        heart.items().setStackInSlot(UpgradeType.HEART.ordinal(), ItemStack.EMPTY);
        heart.setBar(1, Chord.PENTATONIC.mask);
        helper.assertTrue(heart.bar(1) == Chord.PENTATONIC.mask, "Töne wegnehmen muss immer gehen");
        heart.setBar(1, 0);
        helper.setBlock(new BlockPos(13, 1, 13), ModContent.CRYSTALS.getFirst().get());
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(book.known() == Chord.MAJOR.bit(), "Dur nicht entdeckt");
            finish(helper);
        });
    }

    @GameTest(batch = "surplus", template = "empty")
    public static void strongestCrystalsPlayFirst(GameTestHelper helper) {
        book(helper, 0);
        HeartBlockEntity heart = placeHeart(helper, 1, 5, 1, 1);
        BlockPos star = new BlockPos(15, 1, 15);
        helper.setBlock(star, ModContent.CRYSTALS.get(4).get());
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(heart.crystals().size() == 3 && heart.surplusCrystals() == 3, "Kristalle: " + heart.crystals().size());
            helper.assertTrue(heart.crystals().contains(helper.absolutePos(star)), "Der Sternkristall muss mitspielen");
            finish(helper);
        });
    }

    @GameTest(batch = "shards", template = "empty", timeoutTicks = 500)
    public static void ripeCrystalsShedShards(GameTestHelper helper) {
        book(helper, 0);
        HeartBlockEntity heart = placeHeart(helper, 3, 9, 1, 1);
        helper.runAfterDelay(420, () -> {
            IItemHandler pipe = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(HEART), Direction.UP);
            helper.assertTrue(pipe != null, "Kein Rohranschluss");
            int shards = pipe.getStackInSlot(0).getCount();
            helper.assertTrue(shards >= 1 && shards <= 3, "Splitter: " + shards);
            helper.assertTrue(pipe.insertItem(0, ModContent.SHARD.toStack(), true).getCount() == 1, "Rohre dürfen nichts hineinlegen");
            helper.assertTrue(pipe.extractItem(0, 64, false).is(ModContent.SHARD.get()), "Rohr bekommt nichts");
            helper.assertTrue(heart.items().getStackInSlot(UpgradeType.HEART.ordinal()).getCount() == 1, "Der Resonanzkern muss bleiben");
            finish(helper);
        });
    }

    @GameTest(batch = "accelerate", template = "empty")
    public static void timeAcceleratorsDoNotMultiplyPower(GameTestHelper helper) {
        book(helper, 0);
        HeartBlockEntity heart = placeHeart(helper, 1, 3, 1, 1);
        helper.runAfterDelay(25, () -> {
            int before = heart.energy();
            var state = heart.getBlockState();
            @SuppressWarnings("unchecked")
            BlockEntityTicker<HeartBlockEntity> ticker = (BlockEntityTicker<HeartBlockEntity>) (BlockEntityTicker<?>)
                    state.getTicker(helper.getLevel(), ModContent.HEART_ENTITY.get());
            for (int i = 0; ticker != null && i < 100; i++) {
                ticker.tick(helper.getLevel(), heart.getBlockPos(), state, heart);
            }
            helper.assertTrue(heart.energy() - before <= 2 * heart.output() + 2, "Zuwachs: " + (heart.energy() - before));
            finish(helper);
        });
    }

    @GameTest(batch = "save", template = "empty")
    public static void songSurvivesSaving(GameTestHelper helper) {
        book(helper, 0);
        HeartBlockEntity heart = placeHeart(helper, 4, 4, 3, 0.5);
        heart.setBar(5, Chord.MINOR_7.mask);
        heart.setResonance(0.7);
        CompoundTag tag = heart.saveWithFullMetadata(helper.getLevel().registryAccess());
        BlockEntity loaded = BlockEntity.loadStatic(heart.getBlockPos(), heart.getBlockState(), tag, helper.getLevel().registryAccess());
        helper.assertTrue(loaded instanceof HeartBlockEntity copy && copy.bar(5) == Chord.MINOR_7.mask && copy.bar(0) == Chord.FIFTH.mask
                && copy.tier() == 4 && Math.abs(copy.resonance() - 0.7) < 1e-9, "Lied, Stufe oder Resonanz verloren");
        finish(helper);
    }

    @GameTest(batch = "neighbours", template = "empty")
    public static void crystalsJoinTheNearestHeart(GameTestHelper helper) {
        book(helper, 0);
        HeartBlockEntity first = placeHeart(helper, 5, 8, 1, 0);
        BlockPos secondPos = new BlockPos(1, 1, 4);
        helper.setBlock(secondPos, ModContent.HEART.get());
        HeartBlockEntity second = helper.getBlockEntity(secondPos);
        helper.runAfterDelay(45, () -> {
            helper.assertTrue(first.crystals().stream().noneMatch(second.crystals()::contains), "Ein Kristall spielt doppelt");
            helper.assertTrue(second.crystals().contains(helper.absolutePos(new BlockPos(1, 1, 2))), "Der nächste Kristall fehlt");
            helper.assertTrue(!first.crystals().isEmpty(), "Das erste Herz hat keine Kristalle mehr");
            finish(helper);
        });
    }

    @GameTest(batch = "menu", template = "empty")
    public static void shiftClickSortsUpgrades(GameTestHelper helper) {
        HeartBlockEntity heart = placeHeart(helper, 1, 0, 1, 0);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        HeartMenu menu = new HeartMenu(1, player.getInventory(), heart);
        player.getInventory().setItem(9, ModContent.ECHO.toStack(12));
        player.getInventory().setItem(10, ModContent.SHARD.toStack(5));
        menu.quickMoveStack(player, HeartBlockEntity.SLOTS);
        menu.quickMoveStack(player, HeartBlockEntity.SLOTS + 1);
        helper.assertTrue(heart.upgrades(UpgradeType.ECHO) == 8, "Echo: " + heart.upgrades(UpgradeType.ECHO));
        helper.assertTrue(player.getInventory().getItem(9).getCount() == 4, "Der Rest muss im Inventar bleiben");
        helper.assertTrue(heart.items().getStackInSlot(HeartBlockEntity.SHARD_SLOT).isEmpty(), "Splitter darf man nicht einlegen");
        finish(helper);
    }

    @GameTest(batch = "facing", template = "empty")
    public static void crystalsStickToCeilings(GameTestHelper helper) {
        book(helper, 0);
        HeartBlockEntity heart = placeHeart(helper, 1, 0, 1, 0);
        for (Direction side : List.of(Direction.DOWN, Direction.NORTH, Direction.EAST)) {
            helper.setBlock(HEART.offset(3, 1, 0).relative(side), ModContent.CRYSTALS.getFirst().get().defaultBlockState()
                    .setValue(CrystalBlock.FACING, side));
        }
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(heart.crystals().size() == 3, "Kristalle: " + heart.crystals().size());
            finish(helper);
        });
    }

    @GameTest(batch = "data", template = "empty")
    public static void recipesAndAdvancementsLoad(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        long recipes = server.getRecipeManager().getRecipes().stream().filter(r -> r.id().getNamespace().equals(Klangkraftwerk.ID)).count();
        helper.assertTrue(recipes == 15, "Rezepte: " + recipes);
        for (String name : List.of("root", "first_song", "resonance", "book_half", "book_full", "megawatt", "sphere")) {
            helper.assertTrue(server.getAdvancements().get(Klangkraftwerk.id(name)) != null, "Fortschritt fehlt: " + name);
        }
        for (var crystal : ModContent.CRYSTALS) {
            helper.assertTrue(!new ItemStack(crystal.get()).isEmpty() && crystal.get().getLootTable() != null, "Kristall ohne Gegenstand");
        }
        helper.succeed();
    }
}
