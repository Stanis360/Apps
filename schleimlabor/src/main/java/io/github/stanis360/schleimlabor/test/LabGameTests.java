package io.github.stanis360.schleimlabor.test;

import io.github.stanis360.schleimlabor.Content;
import io.github.stanis360.schleimlabor.Schleimlabor;
import io.github.stanis360.schleimlabor.block.BreederBlockEntity;
import io.github.stanis360.schleimlabor.block.JarBlockEntity;
import io.github.stanis360.schleimlabor.block.JarBlockEntity.Status;
import io.github.stanis360.schleimlabor.item.SlimeItem;
import io.github.stanis360.schleimlabor.logic.Genes;
import io.github.stanis360.schleimlabor.logic.SlimeMath;
import io.github.stanis360.schleimlabor.logic.Species;
import io.github.stanis360.schleimlabor.net.JarAction;
import io.github.stanis360.schleimlabor.net.JarAction.Op;
import io.github.stanis360.schleimlabor.work.Work;
import io.github.stanis360.schleimlabor.work.Works;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Schleimlabor.ID)
@PrefixGameTestTemplate(false)
public final class LabGameTests {
    private static final BlockPos JAR = new BlockPos(7, 4, 7);
    private static final Genes GIANT = new Genes(10, 10, 10, 5);
    /** Groß und schnell, aber ohne Zusatzertrag, damit sich Mengen genau prüfen lassen. */
    private static final Genes QUICK = new Genes(10, 1, 1, 3);

    private LabGameTests() {}

    private static JarBlockEntity jar(GameTestHelper helper, BlockPos pos, Species species, Genes genes) {
        helper.setBlock(pos, Content.JAR.get());
        JarBlockEntity jar = helper.getBlockEntity(pos);
        if (species != null) {
            click(helper, player(helper), pos, Content.slime(species, genes));
            helper.assertTrue(jar.species() == species, "Der Schleim sitzt nicht im Glas");
        }
        return jar;
    }

    private static FakePlayer player(GameTestHelper helper) {
        FakePlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.getInventory().clearContent();
        player.containerMenu.setCarried(ItemStack.EMPTY);
        player.setGameMode(GameType.SURVIVAL);
        player.setShiftKeyDown(false);
        Vec3 at = helper.absoluteVec(new Vec3(7.5, 4, 4.5));
        player.setPos(at.x, at.y, at.z);
        return player;
    }

    private static void click(GameTestHelper helper, FakePlayer player, BlockPos pos, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        BlockPos at = helper.absolutePos(pos);
        player.gameMode.useItemOn(player, helper.getLevel(), held, InteractionHand.MAIN_HAND, new BlockHitResult(at.getCenter(), Direction.UP, at, false));
    }

    private static void order(FakePlayer player, JarBlockEntity jar, String id) {
        jar.act(player, new JarAction(0, Op.ORDER, 0, 0, ResourceLocation.parse(id)));
        if (jar.order() == null) {
            throw new IllegalStateException("Auftrag nicht angenommen: " + id);
        }
    }

    private static void give(GameTestHelper helper, JarBlockEntity jar, Item item, int count) {
        equal(helper, count, jar.offer(new ItemStack(item), count, true, false), "angenommen " + item);
    }

    private static void give(GameTestHelper helper, JarBlockEntity jar, Fluid fluid, int amount) {
        equal(helper, amount, jar.offer(new FluidStack(fluid, amount), false), "angenommen in mB");
    }

    private static void output(GameTestHelper helper, JarBlockEntity jar, Item item, int count) {
        helper.assertTrue(jar.output().kind().is(item), "Ausgabe ist " + jar.output().kind() + ", erwartet " + item);
        equal(helper, count, jar.output().count(), "Ausgabe " + item);
    }

    private static void equal(GameTestHelper helper, int wanted, int got, String what) {
        helper.assertTrue(wanted == got, what + ": erwartet " + wanted + ", ist " + got);
    }

    private static int count(ChestBlockEntity chest, Item item) {
        int sum = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            sum += chest.getItem(i).is(item) ? chest.getItem(i).getCount() : 0;
        }
        return sum;
    }

    // ---------------------------------------------------------------- Proben und Schlüpfen

    @GameTest(template = "empty")
    public static void dishTakesTheRightSample(GameTestHelper helper) {
        Block[] blocks = {Blocks.OAK_LOG, Blocks.COBBLESTONE, Blocks.GRASS_BLOCK, Blocks.MAGMA_BLOCK, Blocks.WATER_CAULDRON};
        Species[] wanted = {Species.TREE, Species.STONE, Species.MEADOW, Species.EMBER, Species.WATER};
        for (int i = 0; i < blocks.length; i++) {
            helper.setBlock(JAR, blocks[i]);
            FakePlayer player = player(helper);
            player.setXRot(-90);
            click(helper, player, JAR, new ItemStack(Content.DISH.get(), 2));
            equal(helper, 1, player.getInventory().countItem(Content.SAMPLES.get(wanted[i]).get()), "Probe von " + blocks[i]);
            equal(helper, 1, player.getInventory().countItem(Content.DISH.get()), "Schalen übrig");
        }
        helper.setBlock(JAR, Blocks.IRON_BLOCK);
        FakePlayer player = player(helper);
        player.setXRot(-90);
        click(helper, player, JAR, new ItemStack(Content.DISH.get(), 2));
        equal(helper, 2, player.getInventory().countItem(Content.DISH.get()), "Eisen gibt keine Probe");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void sampleHatches(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, JAR, null, null);
        click(helper, player(helper), JAR, new ItemStack(Content.SAMPLES.get(Species.WATER).get()));
        helper.assertTrue(jar.species() == null, "Zu früh geschlüpft");
        helper.runAfterDelay(SlimeMath.HATCH_TICKS + 40, () -> {
            helper.assertTrue(jar.species() == Species.WATER, "Nicht geschlüpft");
            helper.assertTrue(jar.outputFluid().is(Fluids.WATER), "Macht kein Wasser");
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- Arbeiten

    @GameTest(template = "empty")
    public static void everyJobIsSound(GameTestHelper helper) {
        int total = 0;
        for (Species species : Species.values()) {
            Works.Skills skills = Works.of(helper.getLevel(), species);
            helper.assertTrue(!skills.all.isEmpty(), species + " kann nichts");
            boolean onItsOwn = false;
            for (Work work : skills.all) {
                total++;
                onItsOwn |= !work.manual();
                helper.assertTrue(work.spreads() == work.id().getPath().equals("work/gardener/garden"), work.id() + " ergibt nichts");
                helper.assertTrue(work.items().size() <= JarBlockEntity.INPUTS && work.fluids().size() <= JarBlockEntity.TANKS, work.id() + " braucht zu viele Fächer");
                helper.assertTrue(work.items().stream().allMatch(i -> i.getItems().length > 0), work.id() + " hat eine Zutat ohne Gegenstand");
            }
            helper.assertTrue(onItsOwn == (species != Species.KING), species + " arbeitet von selbst: " + onItsOwn);
        }
        System.out.println("Schleimlabor: " + total + " Arbeiten");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void grindsWhatItGets(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, JAR, Species.STONE, QUICK);
        give(helper, jar, Items.GRAVEL, 80);
        helper.runAfterDelay(150, () -> {
            output(helper, jar, Items.SAND, 80);
            helper.assertTrue(jar.input(0).isEmpty() && jar.status() == Status.WAITING, "Es sollte nichts übrig sein");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void yieldGivesExtra(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, JAR, Species.STONE, GIANT);
        give(helper, jar, Items.GRAVEL, 1000);
        helper.runAfterDelay(100, () -> {
            int got = jar.output().count();
            helper.assertTrue(got >= 1599 && got <= 1600, "Mit 60 % Ertrag sollten es 1600 sein, sind " + got);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void refusesWhatItCannotUse(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, JAR, Species.STONE, GIANT);
        equal(helper, 0, jar.offer(new ItemStack(Items.DIAMOND), 5, true, false), "Diamanten");
        equal(helper, 0, jar.offer(new FluidStack(Fluids.WATER, 1000), false), "Wasser");
        order(player(helper), jar, "schleimlabor:work/stone/flint");
        equal(helper, 0, jar.offer(new ItemStack(Items.COBBLESTONE), 5, true, false), "Bruchstein beim Auftrag Feuerstein");
        give(helper, jar, Items.GRAVEL, 20);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(jar.output().kind().is(Items.FLINT), "Auftrag nicht befolgt: " + jar.output().kind());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void presses(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, JAR, Species.PRESS, QUICK);
        give(helper, jar, Content.RUBBER.get(), 10);
        helper.runAfterDelay(100, () -> {
            output(helper, jar, Content.PLASTIC.get(), 10);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void mixesFluidsAndItems(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, JAR, Species.MIXER, QUICK);
        give(helper, jar, Fluids.WATER, 2500);
        give(helper, jar, Content.LATEX.get(), 5000);
        give(helper, jar, Items.CHARCOAL, 10);
        helper.runAfterDelay(120, () -> {
            output(helper, jar, Content.RUBBER.get(), 20);
            helper.assertTrue(jar.tank(0).isEmpty() && jar.tank(1).isEmpty(), "Flüssigkeit übrig");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void composts(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, JAR, Species.MEADOW, QUICK);
        give(helper, jar, Items.PUMPKIN_PIE, 10);
        helper.runAfterDelay(100, () -> {
            output(helper, jar, Content.FERTILIZER.get(), 10);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void mountainKeepsItsLiquids(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, JAR, Species.MOUNTAIN, QUICK);
        give(helper, jar, Fluids.WATER, 1000);
        give(helper, jar, Fluids.LAVA, 1000);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(jar.output().kind().is(Items.COBBLESTONE) && jar.output().count() > 30, "Kein Bruchstein");
            equal(helper, 2000, jar.tank(0).getAmount() + jar.tank(1).getAmount(), "Flüssigkeit");
            order(player(helper), jar, "schleimlabor:work/mountain/obsidian");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void sawsAndCuts(GameTestHelper helper) {
        JarBlockEntity saw = jar(helper, JAR, Species.SAW, QUICK);
        give(helper, saw, Items.BIRCH_LOG, 8);
        JarBlockEntity cutter = jar(helper, JAR.east(3), Species.SAW, QUICK);
        order(player(helper), cutter, "schleimlabor:cut/minecraft/stone_bricks_from_stone_stonecutting");
        give(helper, cutter, Items.STONE, 8);
        helper.runAfterDelay(80, () -> {
            output(helper, saw, Items.BIRCH_PLANKS, 48);
            output(helper, cutter, Items.STONE_BRICKS, 8);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void triplesDye(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, JAR, Species.DYE, QUICK);
        give(helper, jar, Items.POPPY, 10);
        helper.runAfterDelay(80, () -> {
            output(helper, jar, Items.RED_DYE, 30);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void brews(GameTestHelper helper) {
        JarBlockEntity first = jar(helper, JAR, Species.BREW, QUICK);
        JarBlockEntity second = jar(helper, JAR.east(), Species.BREW, QUICK);
        order(player(helper), second, "schleimlabor:brew/minecraft/potion/minecraft/awkward/minecraft/sugar");
        ItemStack water = PotionContents.createItemStack(Items.POTION, Potions.WATER);
        equal(helper, 6, first.offer(water, 6, true, false), "Wasserflaschen");
        give(helper, first, Items.NETHER_WART, 2);
        give(helper, second, Items.SUGAR, 2);
        helper.runAfterDelay(150, () -> {
            equal(helper, 6, second.output().count(), "Tränke");
            helper.assertTrue(second.output().kind().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.SWIFTNESS), "Kein Schnelligkeitstrank");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void kingOnlyObeysOrders(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, JAR, Species.KING, QUICK);
        give(helper, jar, Items.GRAVEL, 64);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(jar.output().isEmpty(), "Der König arbeitet ohne Auftrag");
            order(player(helper), jar, "schleimlabor:work/stone/sand_from_gravel");
            helper.runAfterDelay(40, () -> {
                output(helper, jar, Items.SAND, 64);
                helper.succeed();
            });
        });
    }

    // ---------------------------------------------------------------- Weitergeben

    /** Die ganze Kette ohne ein einziges Rohr: Wasser und Latex zum Mischer, Gummi zur Presse, Plastik in die Kiste. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void plasticLineRunsByItself(GameTestHelper helper) {
        helper.setBlock(JAR.north().above(), Blocks.CHEST);
        helper.setBlock(JAR.above(), Blocks.CHEST);
        helper.setBlock(JAR.east(2), Blocks.CHEST);
        ((ChestBlockEntity) helper.getBlockEntity(JAR.north().above())).setItem(3, new ItemStack(Items.OAK_LOG, 40));
        ((ChestBlockEntity) helper.getBlockEntity(JAR.above())).setItem(5, new ItemStack(Items.COAL, 20));
        jar(helper, JAR.west(), Species.WATER, QUICK);
        jar(helper, JAR.north(), Species.TREE, QUICK);
        jar(helper, JAR.east(), Species.PRESS, QUICK);
        jar(helper, JAR, Species.MIXER, QUICK);
        ChestBlockEntity end = helper.getBlockEntity(JAR.east(2));
        helper.succeedWhen(() -> equal(helper, 40, count(end, Content.PLASTIC.get()), "Plastik in der Kiste"));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void sidesCanBeSwitchedOff(GameTestHelper helper) {
        helper.setBlock(JAR.above(), Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(JAR.above());
        chest.setItem(0, new ItemStack(Items.GRAVEL, 10));
        JarBlockEntity jar = jar(helper, JAR, Species.STONE, QUICK);
        FakePlayer player = player(helper);
        // Von selbst -> beides -> nur holen
        jar.act(player, new JarAction(0, Op.SIDE, Direction.UP.get3DDataValue(), 0, JarAction.NONE));
        jar.act(player, new JarAction(0, Op.SIDE, Direction.UP.get3DDataValue(), 0, JarAction.NONE));
        helper.runAfterDelay(100, () -> {
            equal(helper, 0, count(chest, Items.GRAVEL), "Kies in der Kiste");
            equal(helper, 0, count(chest, Items.SAND), "Sand in der Kiste");
            output(helper, jar, Items.SAND, 10);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void hoppersWork(GameTestHelper helper) {
        helper.setBlock(JAR.above(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        helper.setBlock(JAR.below(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        jar(helper, JAR, Species.PRESS, QUICK);
        ((HopperBlockEntity) helper.getBlockEntity(JAR.above())).setItem(0, new ItemStack(Content.RUBBER.get(), 4));
        HopperBlockEntity below = helper.getBlockEntity(JAR.below());
        helper.succeedWhen(() -> {
            int sum = 0;
            for (int i = 0; i < 5; i++) {
                sum += below.getItem(i).is(Content.PLASTIC) ? below.getItem(i).getCount() : 0;
            }
            equal(helper, 4, sum, "Plastik im Trichter");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void pipesOnlyTakeResults(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, JAR, Species.MIXER, Genes.START);
        order(player(helper), jar, "schleimlabor:work/mixer/raw_rubber");
        give(helper, jar, Fluids.WATER, 1000);
        helper.assertTrue(jar.fluids().drain(1000, FluidAction.EXECUTE).isEmpty(), "Zutaten dürfen nicht herausfließen");
        give(helper, jar, Items.COAL, 5);
        for (int i = 0; i < jar.automation().getSlots(); i++) {
            helper.assertTrue(jar.automation().extractItem(i, 64, false).isEmpty(), "Zutaten dürfen nicht heraus");
        }
        equal(helper, 0, jar.fluids().fill(new FluidStack(Fluids.LAVA, 1000), FluidAction.EXECUTE), "Lava");
        helper.succeed();
    }

    // ---------------------------------------------------------------- Garten

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void gardenerGrowsWheat(GameTestHelper helper) {
        for (int x = 5; x <= 9; x++) {
            for (int z = 5; z <= 9; z++) {
                helper.setBlock(new BlockPos(x, 3, z), Blocks.FARMLAND);
                if (x != 7 || z != 7) {
                    helper.setBlock(new BlockPos(x, 4, z), Blocks.WHEAT);
                }
            }
        }
        JarBlockEntity jar = jar(helper, JAR, Species.GARDENER, QUICK);
        give(helper, jar, Content.FERTILIZER.get(), 200);
        helper.succeedWhen(() -> {
            for (int x = 5; x <= 9; x++) {
                for (int z = 5; z <= 9; z++) {
                    if (x != 7 || z != 7) {
                        helper.assertBlockProperty(new BlockPos(x, 4, z), CropBlock.AGE, 7);
                    }
                }
            }
            helper.assertTrue(jar.status() == Status.RESTING, "Sollte jetzt ruhen, ist aber " + jar.status());
            helper.assertTrue(jar.input(0).count() > 50, "Verschwendet Dünger");
        });
    }

    // ---------------------------------------------------------------- Zucht und Wachstum

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void crossingKeepsParents(GameTestHelper helper) {
        helper.setBlock(JAR, Content.BREEDER.get());
        BreederBlockEntity breeder = helper.getBlockEntity(JAR);
        FakePlayer player = player(helper);
        click(helper, player, JAR, Content.slime(Species.WATER, Genes.START));
        click(helper, player, JAR, Content.slime(Species.TREE, Genes.START));
        helper.assertTrue(!breeder.canStart(), "Ohne Nährgel darf es nicht losgehen");
        click(helper, player, JAR, new ItemStack(Content.GEL.get(), 5));
        helper.assertTrue(breeder.press(0), "Startet nicht");
        helper.runAfterDelay(SlimeMath.CROSS_TICKS + 5, () -> {
            Species child = SlimeItem.species(breeder.items().getStackInSlot(BreederBlockEntity.CHILD));
            helper.assertTrue(child == Species.WATER || child == Species.TREE || child == Species.MIXER, "Kind ist " + child);
            helper.assertTrue(SlimeItem.species(breeder.items().getStackInSlot(0)) == Species.WATER && SlimeItem.species(breeder.items().getStackInSlot(1)) == Species.TREE, "Eltern fehlen");
            equal(helper, 1, breeder.items().getStackInSlot(BreederBlockEntity.GEL).getCount(), "Nährgel");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1400)
    public static void programImprovesAndKeepsSize(GameTestHelper helper) {
        helper.setBlock(JAR, Content.BREEDER.get());
        BreederBlockEntity breeder = helper.getBlockEntity(JAR);
        breeder.items().setStackInSlot(0, Content.slime(Species.STONE, new Genes(1, 1, 1, 4)));
        breeder.items().setStackInSlot(1, Content.slime(Species.STONE, new Genes(9, 9, 9, 2)));
        breeder.items().setStackInSlot(BreederBlockEntity.GEL, new ItemStack(Content.GEL.get(), 24));
        breeder.press(1);
        helper.runAfterDelay(6 * (SlimeMath.CROSS_TICKS + 4), () -> {
            Genes a = Content.genes(breeder.items().getStackInSlot(0));
            helper.assertTrue(a.sum() > 3, "Kein Fortschritt");
            equal(helper, 4, a.size(), "Größe der Mutter");
            equal(helper, 2, Content.genes(breeder.items().getStackInSlot(1)).size(), "Größe des Vaters");
            helper.assertTrue(breeder.items().getStackInSlot(BreederBlockEntity.CHILD).isEmpty(), "Es sollte kein Kind liegen bleiben");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void growingCosts(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, JAR, Species.STONE, new Genes(3, 2, 1, 2));
        FakePlayer player = player(helper);
        JarAction grow = new JarAction(0, Op.GROW, 0, 0, JarAction.NONE);
        jar.act(player, grow);
        equal(helper, 2, jar.genes().size(), "Größe ohne Bezahlung");
        give(helper, jar, Content.GEL.get(), 10);
        player.getInventory().add(new ItemStack(Content.GEL.get(), 10));
        player.getInventory().add(new ItemStack(Content.PLASTIC.get(), 9));
        jar.act(player, grow);
        equal(helper, 3, jar.genes().size(), "Größe");
        equal(helper, 3, jar.genes().tempo(), "Tempo");
        equal(helper, 4, player.getInventory().countItem(Content.GEL.get()), "Nährgel übrig");
        equal(helper, 1, player.getInventory().countItem(Content.PLASTIC.get()), "Plastik übrig");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void gelDoublesSpeed(GameTestHelper helper) {
        JarBlockEntity slow = jar(helper, JAR, Species.WATER, Genes.START);
        JarBlockEntity fast = jar(helper, JAR.east(3), Species.WATER, Genes.START);
        give(helper, fast, Content.GEL.get(), 2);
        helper.runAfterDelay(121, () -> {
            int a = slow.outputFluid().getAmount();
            int b = fast.outputFluid().getAmount();
            helper.assertTrue(b >= 2 * a - 1000 && b <= 2 * a + 1000 && a > 0, "Ohne " + a + ", mit " + b);
            equal(helper, 1, fast.gel().count(), "Nährgel übrig");
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- Bedienung

    @GameTest(template = "empty")
    public static void breakingKeepsEverything(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, JAR, Species.PRESS, GIANT);
        order(player(helper), jar, "schleimlabor:work/press/plastic");
        give(helper, jar, Content.RUBBER.get(), 5000);
        helper.getLevel().destroyBlock(helper.absolutePos(JAR), true);
        var drops = helper.getEntities(EntityType.ITEM, JAR, 2);
        equal(helper, 1, drops.size(), "Gegenstände am Boden");
        ItemStack stack = ((ItemEntity) drops.getFirst()).getItem();
        FakePlayer player = player(helper);
        helper.setBlock(JAR.below(), Blocks.STONE);
        click(helper, player, JAR.below(), stack.copy());
        drops.forEach(Entity::discard);
        JarBlockEntity again = helper.getBlockEntity(JAR);
        helper.assertTrue(again.species() == Species.PRESS && again.genes().equals(GIANT) && again.order() != null, "Schleim oder Auftrag fehlt");
        equal(helper, 5000, again.input(0).count() + again.output().count(), "Vorrat");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bucketsWork(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, JAR, Species.MOUNTAIN, Genes.START);
        FakePlayer player = player(helper);
        click(helper, player, JAR, new ItemStack(Items.LAVA_BUCKET));
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET) && jar.tank(0).is(Fluids.LAVA), "Lava nicht angekommen");
        click(helper, player, JAR, new ItemStack(Items.BUCKET));
        helper.assertTrue(player.getMainHandItem().is(Items.LAVA_BUCKET) && jar.tank(0).isEmpty(), "Lava kommt nicht zurück");
        player.containerMenu.setCarried(new ItemStack(Items.WATER_BUCKET));
        jar.act(player, new JarAction(0, Op.TANK, 0, 0, JarAction.NONE));
        helper.assertTrue(player.containerMenu.getCarried().is(Items.BUCKET) && jar.tank(0).is(Fluids.WATER), "Eimer im Menü");
        player.containerMenu.setCarried(ItemStack.EMPTY);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void newOrderReturnsOldStock(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, JAR, Species.STONE, GIANT);
        give(helper, jar, Items.COBBLESTONE, 100);
        FakePlayer player = player(helper);
        order(player, jar, "schleimlabor:work/stone/flint");
        equal(helper, 100, player.getInventory().countItem(Items.COBBLESTONE), "Bruchstein zurück");
        give(helper, jar, Items.GRAVEL, 10);
        jar.act(player, new JarAction(0, Op.INPUT, 0, 0, JarAction.NONE));
        equal(helper, 10, player.containerMenu.getCarried().getCount(), "Kies an der Maus");
        player.containerMenu.setCarried(ItemStack.EMPTY);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sneakingTakesTheSlimeOut(GameTestHelper helper) {
        JarBlockEntity jar = jar(helper, JAR, Species.KING, GIANT);
        FakePlayer player = player(helper);
        player.setShiftKeyDown(true);
        click(helper, player, JAR, ItemStack.EMPTY);
        helper.assertTrue(jar.species() == null, "Noch im Glas");
        ItemStack got = player.getInventory().items.stream().filter(s -> s.getItem() instanceof SlimeItem).findFirst().orElse(ItemStack.EMPTY);
        helper.assertTrue(SlimeItem.species(got) == Species.KING && Content.genes(got).equals(GIANT), "Schleim nicht im Inventar");
        player.setShiftKeyDown(false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fertilizerWorksByHand(GameTestHelper helper) {
        for (int x = 6; x <= 8; x++) {
            for (int z = 6; z <= 8; z++) {
                helper.setBlock(new BlockPos(x, 3, z), Blocks.FARMLAND);
                helper.setBlock(new BlockPos(x, 4, z), Blocks.CARROTS);
            }
        }
        FakePlayer player = player(helper);
        click(helper, player, JAR, new ItemStack(Content.FERTILIZER.get(), 3));
        equal(helper, 2, player.getMainHandItem().getCount(), "Dünger übrig");
        for (int x = 6; x <= 8; x++) {
            for (int z = 6; z <= 8; z++) {
                helper.assertTrue(helper.getBlockState(new BlockPos(x, 4, z)).getValue(CropBlock.AGE) >= 2, "Nicht gewachsen");
            }
        }
        helper.succeed();
    }
}
