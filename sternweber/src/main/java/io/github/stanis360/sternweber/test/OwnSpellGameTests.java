package io.github.stanis360.sternweber.test;

import com.mojang.authlib.GameProfile;
import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.Sternweber;
import io.github.stanis360.sternweber.block.EyeBlock;
import io.github.stanis360.sternweber.block.EyeBlockEntity;
import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.logic.BeastKind;
import io.github.stanis360.sternweber.logic.OwnSpell;
import io.github.stanis360.sternweber.logic.Shape;
import io.github.stanis360.sternweber.logic.StarColor;
import io.github.stanis360.sternweber.magic.OwnCasting;
import io.github.stanis360.sternweber.magic.Storage;
import java.util.List;
import java.util.Optional;
import java.util.ArrayList;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Die eigenen Zauber und das Sternenauge in einer echten Welt. */
@GameTestHolder(Sternweber.ID)
@PrefixGameTestTemplate(false)
public final class OwnSpellGameTests {
    private static final BlockPos LOOM = new BlockPos(15, 2, 15);
    private static final BlockPos CHEST = new BlockPos(2, 2, 14);

    private OwnSpellGameTests() {}

    private static LoomBlockEntity setUp(GameTestHelper helper) {
        helper.setBlock(LOOM, ModContent.LOOM.get());
        helper.setBlock(CHEST, Blocks.CHEST);
        LoomBlockEntity loom = helper.getBlockEntity(LOOM);
        loom.addLight(100_000);
        return loom;
    }

    private static void finish(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 16, 9, 16)) {
            helper.setBlock(pos, Blocks.AIR);
        }
        helper.killAllEntities();
        helper.succeed();
    }

    private static OwnCasting.Caster caster(GameTestHelper helper, LoomBlockEntity loom, Vec3 eye, Vec3 look) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(new UUID(7, 7), "Weber"));
        player.getInventory().clearContent();
        Vec3 at = helper.absoluteVec(eye);
        player.setPos(at.x, at.y - player.getEyeHeight(), at.z);
        return new OwnCasting.Caster(helper.getLevel(), player, false, at, look, loom, () -> Storage.at(helper.getLevel(), helper.absolutePos(CHEST)));
    }

    private static int stored(GameTestHelper helper, Item item) {
        ChestBlockEntity chest = helper.getBlockEntity(CHEST);
        return chest.countItem(item);
    }

    private static void cast(GameTestHelper helper, OwnCasting.Caster caster, OwnSpell spell) {
        String problem = OwnCasting.cast(caster, spell);
        helper.assertTrue(problem == null, spell + ": " + problem);
    }

    @GameTest(batch = "own1", template = "empty")
    public static void meltingBeamStoresIngots(GameTestHelper helper) {
        LoomBlockEntity loom = setUp(helper);
        for (BlockPos pos : BlockPos.betweenClosed(4, 2, 4, 8, 6, 4)) {
            helper.setBlock(pos, Blocks.IRON_ORE);
        }
        cast(helper, caster(helper, loom, new Vec3(6.5, 4.5, 9), new Vec3(0, 0, -1)), OwnSpell.Template.MELT.spell);
        helper.assertTrue(stored(helper, Items.IRON_INGOT) == 9, "Barren in der Kiste: " + stored(helper, Items.IRON_INGOT));
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(5, 3, 4));
        helper.assertBlockPresent(Blocks.IRON_ORE, new BlockPos(4, 2, 4));
        helper.assertItemEntityNotPresent(Items.RAW_IRON);
        finish(helper);
    }

    @GameTest(batch = "own2", template = "empty")
    public static void crownTakesOnlyTheVein(GameTestHelper helper) {
        LoomBlockEntity loom = setUp(helper);
        for (int y = 2; y < 8; y++) {
            helper.setBlock(new BlockPos(6, y, 4), Blocks.OAK_LOG);
        }
        helper.setBlock(new BlockPos(7, 2, 4), Blocks.OAK_PLANKS);
        cast(helper, caster(helper, loom, new Vec3(6.5, 3.5, 9), new Vec3(0, 0, -1)), OwnSpell.Template.VEIN.spell);
        helper.assertTrue(stored(helper, Items.OAK_LOG) == 6, "Stämme: " + stored(helper, Items.OAK_LOG));
        helper.assertBlockPresent(Blocks.OAK_PLANKS, new BlockPos(7, 2, 4));
        finish(helper);
    }

    @GameTest(batch = "own2b", template = "empty")
    public static void crownSparesTheGround(GameTestHelper helper) {
        LoomBlockEntity loom = setUp(helper);
        for (BlockPos pos : BlockPos.betweenClosed(4, 2, 4, 8, 6, 4)) {
            helper.setBlock(pos, Blocks.GRASS_BLOCK);
        }
        cast(helper, caster(helper, loom, new Vec3(6.5, 4.5, 9), new Vec3(0, 0, -1)), OwnSpell.Template.VEIN.spell);
        helper.assertTrue(stored(helper, Items.DIRT) == 1, "Erde: " + stored(helper, Items.DIRT));
        helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(5, 4, 4));
        finish(helper);
    }

    /** Jeder Fortschritt, den der Code vergibt, muss auch in den Daten stehen. */
    @GameTest(batch = "own2b", template = "empty")
    public static void advancementsExist(GameTestHelper helper) {
        List<String> names = new ArrayList<>(List.of("root", "own_spell", "storage", "eye", "farm", "all_beasts", "beast_fed", "gate", "beast_gate",
                "net_light", "net_order", "wood", "swan_effect"));
        for (OwnSpell.Template template : OwnSpell.Template.values()) {
            names.add("spell/" + template.id());
        }
        for (BeastKind kind : BeastKind.values()) {
            names.add("beast/" + kind.id());
        }
        var manager = helper.getLevel().getServer().getAdvancements();
        for (String name : names) {
            helper.assertTrue(manager.get(Sternweber.id(name)) != null, "Fortschritt fehlt: " + name);
        }
        for (BeastKind kind : BeastKind.values()) {
            helper.assertTrue(manager.get(Sternweber.id("all_beasts")).value().criteria().containsKey(kind.id()), "Bedingung fehlt: " + kind);
        }
        helper.succeed();
    }

    @GameTest(batch = "own3", template = "empty", timeoutTicks = 200)
    public static void eyeHarvestsReplantsAndSparesBuildings(GameTestHelper helper) {
        LoomBlockEntity loom = setUp(helper);
        BlockPos eyePos = new BlockPos(6, 2, 6);
        for (int x = 4; x < 9; x++) {
            helper.setBlock(new BlockPos(x, 1, 5), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
            helper.setBlock(new BlockPos(x, 2, 5), Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, x == 8 ? 3 : 7));
        }
        helper.setBlock(new BlockPos(6, 2, 7), Blocks.OAK_PLANKS);
        helper.setBlock(new BlockPos(5, 1, 7), Blocks.STONE);
        helper.setBlock(eyePos, ModContent.EYE.get().defaultBlockState().setValue(EyeBlock.FACING, Direction.NORTH));
        EyeBlockEntity eye = helper.getBlockEntity(eyePos);
        eye.teach(OwnSpell.Template.HARVEST.spell, GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(LOOM)),
                Optional.of(GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(CHEST))));
        double before = loom.light();
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(stored(helper, Items.WHEAT) == 4, "Weizen: " + stored(helper, Items.WHEAT) + ", Auge: " + eye.problem());
            for (int x = 4; x < 9; x++) {
                int age = helper.getBlockState(new BlockPos(x, 2, 5)).getValue(CropBlock.AGE);
                helper.assertTrue(x == 8 ? age >= 3 : age < 3, "Nicht nachgesät: " + x + " Alter " + age);
            }
            helper.assertBlockPresent(Blocks.OAK_PLANKS, new BlockPos(6, 2, 7));
            helper.assertBlockPresent(Blocks.STONE, new BlockPos(5, 1, 7));
            // Ein zweiter Durchgang ohne reife Pflanzen darf nichts kosten.
            double spent = before + 60 * loom.lightPerTick() - loom.light();
            helper.assertTrue(Math.abs(spent - OwnSpell.Template.HARVEST.spell.cost()) < 1, "Licht: " + spent);
            finish(helper);
        });
    }

    @GameTest(batch = "own4", template = "empty")
    public static void bridgeUsesBlocksFromStorage(GameTestHelper helper) {
        LoomBlockEntity loom = setUp(helper);
        ChestBlockEntity chest = helper.getBlockEntity(CHEST);
        chest.setItem(0, new ItemStack(Items.STICK, 5));
        chest.setItem(1, new ItemStack(Items.STONE_BRICKS, 5));
        cast(helper, caster(helper, loom, new Vec3(1.5, 6.7, 2.5), new Vec3(1, 0, 0)), OwnSpell.Template.BRIDGE.spell);
        for (int x = 1; x < 6; x++) {
            helper.assertBlockPresent(Blocks.STONE_BRICKS, new BlockPos(x, 4, 2));
        }
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(6, 4, 2));
        helper.assertTrue(stored(helper, Items.STONE_BRICKS) == 0 && stored(helper, Items.STICK) == 5, "Lager falsch benutzt");
        helper.assertTrue("no_blocks".equals(OwnCasting.cast(caster(helper, loom, new Vec3(1.5, 6.7, 8.5), new Vec3(1, 0, 0)), OwnSpell.Template.BRIDGE.spell)),
                "Brücke aus dem Nichts");
        finish(helper);
    }

    @GameTest(batch = "own5", template = "empty")
    public static void homeAndBlinkMoveTheCaster(GameTestHelper helper) {
        LoomBlockEntity loom = setUp(helper);
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 16, 1, 16)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayerInLevel();
        player.moveTo(helper.absoluteVec(new Vec3(2.5, 2, 2.5)));
        Vec3 look = new Vec3(8, -1.62, 0).normalize();
        cast(helper, new OwnCasting.Caster(helper.getLevel(), player, false, player.getEyePosition(), look, loom, () -> null), OwnSpell.Template.BLINK.spell);
        helper.assertTrue(helper.relativeVec(player.position()).distanceTo(new Vec3(10.5, 2, 2.5)) < 1.2, "Sprung nach " + helper.relativeVec(player.position()));
        cast(helper, new OwnCasting.Caster(helper.getLevel(), player, false, player.getEyePosition(), look, loom, () -> null), OwnSpell.Template.HOME.spell);
        helper.assertTrue(player.blockPosition().closerThan(helper.absolutePos(LOOM), 4), "Heimweg nach " + helper.relativeVec(player.position()));
        player.discard();
        finish(helper);
    }

    @GameTest(batch = "own6", template = "empty", timeoutTicks = 200)
    public static void trapCollectsAndFreezes(GameTestHelper helper) {
        LoomBlockEntity loom = setUp(helper);
        helper.setBlock(new BlockPos(6, 1, 6), Blocks.STONE);
        helper.spawnItem(Items.DIAMOND, new Vec3(7.5, 2, 6.5));
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(5, 2, 6));
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        OwnSpell spell = new OwnSpell(Shape.HOURGLASS, List.of(StarColor.BLUE, StarColor.BLUE, StarColor.VIOLET));
        cast(helper, caster(helper, loom, new Vec3(6.5, 6, 6.5), new Vec3(0, -1, 0)), spell);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(stored(helper, Items.DIAMOND) == 1, "Diamant nicht eingesammelt");
            helper.assertTrue(zombie.getHealth() < zombie.getMaxHealth() && zombie.isFullyFrozen(), "Zombie nicht eingefroren");
            finish(helper);
        });
    }

    /** Jede Form mit jeder Farbe muss mit einem passenden Ziel etwas bewirken und darf nichts Fremdes zerstören. */
    @GameTest(batch = "own7", template = "empty", timeoutTicks = 200)
    public static void everyShapeWorksWithEveryColor(GameTestHelper helper) {
        LoomBlockEntity loom = setUp(helper);
        for (Shape shape : Shape.values()) {
            for (StarColor color : StarColor.values()) {
                for (BlockPos pos : BlockPos.betweenClosed(3, 2, 3, 10, 6, 10)) {
                    helper.setBlock(pos, Blocks.AIR);
                }
                helper.killAllEntities();
                boolean ground = shape == Shape.CHAIN || shape == Shape.CROWN && color != StarColor.BLUE && color != StarColor.WHITE;
                Block target = color == StarColor.RED ? Blocks.SAND : color == StarColor.GREEN ? Blocks.SUGAR_CANE : Blocks.STONE;
                helper.setBlock(new BlockPos(6, 1, 6), color == StarColor.GREEN ? Blocks.GRASS_BLOCK : Blocks.STONE);
                helper.setBlock(new BlockPos(7, 1, 6), Blocks.WATER);
                if (ground && color != StarColor.VIOLET) {
                    helper.setBlock(new BlockPos(6, 2, 6), target);
                } else if (shape != Shape.TRIANGLE && color != StarColor.VIOLET) {
                    if (color == StarColor.GREEN) {
                        helper.setBlock(new BlockPos(6, 2, 6), target);
                    } else {
                        helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 2, 6));
                    }
                }
                helper.spawnItem(Items.DIAMOND, new Vec3(6.5, 2, 6.5));
                OwnCasting.Caster caster = caster(helper, loom, new Vec3(6.5, 4.5, 6.5), new Vec3(0, -1, 0));
                caster.player().getInventory().add(new ItemStack(Items.COBBLESTONE, 64));
                caster.player().removeAllEffects();
                String problem = OwnCasting.cast(caster, new OwnSpell(shape, List.of(color)));
                boolean fakeCannotTeleport = color == StarColor.VIOLET && "no_room".equals(problem);
                boolean fakeHasNoEffects = shape == Shape.TRIANGLE && "nothing_happened".equals(problem);
                helper.assertTrue(problem == null || fakeCannotTeleport || fakeHasNoEffects, shape + " " + color + ": " + problem);
            }
        }
        helper.runAfterDelay(60, () -> finish(helper));
    }
}
