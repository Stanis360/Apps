package io.github.stanis360.ameisenstaat.test;

import io.github.stanis360.ameisenstaat.Ameisenstaat;
import io.github.stanis360.ameisenstaat.ModContent;
import io.github.stanis360.ameisenstaat.block.AntGlassBlock;
import io.github.stanis360.ameisenstaat.block.Cell;
import io.github.stanis360.ameisenstaat.block.Depot;
import io.github.stanis360.ameisenstaat.block.GlassShape;
import io.github.stanis360.ameisenstaat.block.NestBlockEntity;
import io.github.stanis360.ameisenstaat.block.Nests;
import io.github.stanis360.ameisenstaat.craft.Ovens;
import io.github.stanis360.ameisenstaat.item.QueenItem;
import io.github.stanis360.ameisenstaat.logic.AntMath;
import io.github.stanis360.ameisenstaat.logic.Chamber;
import io.github.stanis360.ameisenstaat.logic.Queen;
import io.github.stanis360.ameisenstaat.logic.Species;
import io.github.stanis360.ameisenstaat.net.NestAction;
import io.github.stanis360.ameisenstaat.net.NestAction.Op;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Ameisenstaat.ID)
@PrefixGameTestTemplate(false)
public final class AntGameTests {
    private static final BlockPos NEST = new BlockPos(8, 3, 8);
    private static final Queen QUEEN = new Queen(Species.MEADOW, Species.MEADOW, 2, 2, 2, 2, 1);

    private AntGameTests() {}

    /** Eine Wand aus 5 x 3 Blöcken mit dem Nest in der Mitte, Vorderseite nach Süden. */
    static NestBlockEntity wall(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(1, 1, 1, 14, 1, 14)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        BlockState nest = ModContent.NEST.get().defaultBlockState().setValue(GlassShape.FACING, Direction.SOUTH);
        BlockState glass = ModContent.GLASS.get().defaultBlockState().setValue(GlassShape.FACING, Direction.SOUTH);
        for (BlockPos pos : BlockPos.betweenClosed(6, 2, 8, 10, 4, 8)) {
            if (!pos.equals(NEST)) {
                helper.setBlock(pos, glass);
            }
        }
        helper.setBlock(NEST, nest);
        return helper.getBlockEntity(NEST);
    }

    /** Ein sattes Volk mit Königin, dessen Bauten sofort fertig sind. */
    static NestBlockEntity colony(GameTestHelper helper, int level, int ants, Object... cells) {
        NestBlockEntity nest = wall(helper);
        nest.items().setStackInSlot(NestBlockEntity.QUEEN, QueenItem.stack(QUEEN));
        nest.cheat(level, ants, 100, 50);
        nest.step(helper.getLevel());
        for (int i = 0; i < cells.length; i += 3) {
            int key = Cell.key((int) cells[i], (int) cells[i + 1]);
            helper.assertTrue(nest.dig(player(helper, true), key, (Chamber) cells[i + 2]), "Hier lässt sich nicht graben: " + cells[i + 2]);
        }
        nest.finishDigging(level);
        return nest;
    }

    private static Player player(GameTestHelper helper, boolean creative) {
        Player player = helper.makeMockPlayer(creative ? GameType.CREATIVE : GameType.SURVIVAL);
        player.getAbilities().instabuild = creative;
        return player;
    }

    static void steps(GameTestHelper helper, NestBlockEntity nest, int count) {
        for (int i = 0; i < count; i++) {
            nest.step(helper.getLevel());
        }
    }

    private static ChestBlockEntity chest(GameTestHelper helper, BlockPos pos, ItemStack... content) {
        helper.setBlock(pos, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(pos);
        for (int i = 0; i < content.length; i++) {
            chest.setItem(i, content[i]);
        }
        return chest;
    }

    static int count(IItemHandler items, Item item) {
        int sum = 0;
        for (int i = 0; i < items.getSlots(); i++) {
            sum += items.getStackInSlot(i).is(item) ? items.getStackInSlot(i).getCount() : 0;
        }
        return sum;
    }

    private static String dump(NestBlockEntity nest) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < nest.items().getSlots(); i++) {
            text.append(' ').append(nest.items().getStackInSlot(i));
        }
        return text.toString();
    }

    private static void mode(NestBlockEntity nest, GameTestHelper helper, BlockPos chest, Depot.Mode mode) {
        nest.act(player(helper, true), new NestAction(0, Op.DEPOT_MODE, helper.absolutePos(chest).asLong(), mode.ordinal(), ItemStack.EMPTY));
    }

    private static void act(NestBlockEntity nest, GameTestHelper helper, Op op, int cell, int value, Item item) {
        nest.act(player(helper, true), new NestAction(0, op, cell, value, item == null ? ItemStack.EMPTY : new ItemStack(item)));
    }

    private static final int LEFT = Cell.key(-1, 0);
    private static final int RIGHT = Cell.key(1, 0);

    // ---------------------------------------------------------------- Aufbau

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void sugarBringsAQueenAndTheColonyDigs(GameTestHelper helper) {
        NestBlockEntity nest = wall(helper);
        Player player = player(helper, false);
        ItemStack sugar = new ItemStack(Items.SUGAR, 10);
        helper.assertTrue(nest.useByHand(sugar, player) && sugar.getCount() == 9, "Zucker lockt niemanden an");
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(nest.queen() != null && nest.queen().species() == Species.MEADOW && nest.ants() >= AntMath.START_ANTS, "Es kam keine Königin");
            helper.assertTrue(nest.dig(player, LEFT, Chamber.TUNNEL), "Der Gang geht nicht");
            helper.assertFalse(nest.dig(player, Cell.key(2, 0), Chamber.TUNNEL), "Ohne Verbindung darf niemand graben");
            helper.assertFalse(nest.dig(player, RIGHT, Chamber.SMELT), "Ohne Material darf es keine Schmelzkammer geben");
            player.getInventory().add(new ItemStack(Items.COBBLESTONE, 20));
            helper.assertTrue(nest.dig(player, RIGHT, Chamber.SMELT), "Mit Bruchstein muss es gehen");
            helper.assertTrue(player.getInventory().countItem(Items.COBBLESTONE) == 4, "Der Preis stimmt nicht");
            steps(helper, nest, 60);
            helper.assertTrue(nest.cell(LEFT).open() && nest.cell(RIGHT).open(), "Nach einer Minute ist nichts gegraben");
            helper.assertTrue(count(nest.items(), Items.DIRT) >= 5, "Der Aushub fehlt");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void wallFollowsGlassAndLimit(GameTestHelper helper) {
        NestBlockEntity nest = colony(helper, 1, 10, 1, 0, Chamber.TUNNEL, 2, 0, Chamber.SORT);
        helper.assertTrue(nest.linked().size() == AntMath.cells(1), "Auf Stufe 1 gehören " + nest.linked().size() + " Felder dazu");
        helper.assertTrue(nest.linked().contains(Cell.key(2, 0)), "Gegrabenes muss Vorrang haben");
        nest.cheat(2, 10, 100, 0);
        steps(helper, nest, 1);
        helper.assertTrue(nest.linked().size() == 15, "Mit Stufe 2 muss die ganze Wand dazugehören");
        BlockPos corner = helper.absolutePos(new BlockPos(6, 2, 8));
        helper.assertTrue(Nests.at(helper.getLevel(), corner) == nest, "Die Ecke findet ihr Nest nicht");
        helper.assertTrue(helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, corner, Direction.DOWN) != null, "Rohre finden keinen Anschluss");
        helper.setBlock(new BlockPos(9, 3, 8), Blocks.AIR);
        steps(helper, nest, 1);
        helper.assertTrue(nest.cell(Cell.key(2, 0)).ants() == 0, "Abgeschnittene Kammern dürfen nicht arbeiten");
        helper.setBlock(new BlockPos(9, 3, 8), ModContent.GLASS.get().defaultBlockState().setValue(GlassShape.FACING, Direction.SOUTH));
        steps(helper, nest, 1);
        helper.assertTrue(nest.cell(Cell.key(2, 0)).ants() > 0, "Neues Glas muss die Kammer zurückbringen");
        BlockState state = helper.getBlockState(new BlockPos(6, 2, 8));
        helper.assertTrue(state.getBlock() instanceof AntGlassBlock && !state.getValue(GlassShape.DOWN) && state.getValue(GlassShape.UP)
                && !state.getValue(GlassShape.LEFT) && state.getValue(GlassShape.RIGHT), "Der Rahmen sitzt falsch: " + state);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void everythingSurvivesMovingTheNest(GameTestHelper helper) {
        NestBlockEntity nest = colony(helper, 3, 77, -1, 0, Chamber.SMELT, 1, 0, Chamber.CRAFT);
        act(nest, helper, Op.LIST, RIGHT, 4, Items.OAK_LOG);
        nest.items().setStackInSlot(NestBlockEntity.INPUTS, new ItemStack(Items.DIAMOND, 5));
        ItemStack drop = Block.getDrops(nest.getBlockState(), helper.getLevel(), nest.getBlockPos(), nest).getFirst();
        helper.assertTrue(drop.has(DataComponents.BLOCK_ENTITY_DATA), "Das Nest vergisst beim Abbauen alles");
        helper.setBlock(NEST, Blocks.AIR);
        helper.setBlock(NEST, ModContent.NEST.get().defaultBlockState().setValue(GlassShape.FACING, Direction.SOUTH));
        BlockItem.updateCustomBlockEntityTag(helper.getLevel(), null, helper.absolutePos(NEST), drop);
        NestBlockEntity again = helper.getBlockEntity(NEST);
        helper.assertTrue(again != nest && again.ants() == 77 && again.level() == 3 && again.queen().equals(QUEEN), "Volk oder Königin fehlen");
        helper.assertTrue(again.cell(LEFT).chamber == Chamber.SMELT && again.cell(RIGHT).listed(4).is(Items.OAK_LOG), "Kammern fehlen");
        helper.assertTrue(count(again.items(), Items.DIAMOND) == 5, "Das Lager fehlt");
        CompoundTag tag = again.saveWithoutMetadata(helper.getLevel().registryAccess());
        again.loadWithComponents(tag, helper.getLevel().registryAccess());
        helper.assertTrue(tag.equals(again.saveWithoutMetadata(helper.getLevel().registryAccess())), "Speichern und Laden ergibt nicht dasselbe");
        helper.succeed();
    }

    // ---------------------------------------------------------------- Schmelzen

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void smeltsOresFromInputAndSharedChest(GameTestHelper helper) {
        NestBlockEntity nest = colony(helper, 1, 8, 1, 0, Chamber.SMELT);
        IItemHandler pipe = nest.automation();
        helper.assertTrue(ItemHandlerHelper.insertItem(pipe, new ItemStack(Items.RAW_IRON, 10), false).isEmpty(), "Rohre kommen nicht hinein");
        steps(helper, nest, 60);
        helper.assertTrue(count(nest.items(), Items.IRON_INGOT) == 10 && count(nest.items(), Items.RAW_IRON) == 0,
                "Eisen: " + count(nest.items(), Items.IRON_INGOT));
        ItemStack out = ItemStack.EMPTY;
        for (int i = 0; i < pipe.getSlots() && out.isEmpty(); i++) {
            out = pipe.extractItem(i, 64, false);
        }
        helper.assertTrue(out.is(Items.IRON_INGOT) && out.getCount() == 10, "Rohre bekommen das Fertige nicht heraus: " + out);
        ChestBlockEntity chest = chest(helper, new BlockPos(7, 3, 7), new ItemStack(Items.RAW_GOLD, 5), new ItemStack(Items.COBBLESTONE, 20), new ItemStack(Items.IRON_SWORD));
        steps(helper, nest, 40);
        helper.assertTrue(chest.countItem(Items.GOLD_INGOT) == 5, "Gold: " + chest.countItem(Items.GOLD_INGOT));
        helper.assertTrue(chest.countItem(Items.COBBLESTONE) == 20, "Bruchstein ist kein Erz");
        act(nest, helper, Op.SMELT_MODE, RIGHT, 1, null);
        steps(helper, nest, 200);
        helper.assertTrue(chest.countItem(Items.STONE) == 20 && chest.countItem(Items.SMOOTH_STONE) == 0,
                "Alles heißt: Bruchstein wird Stein, aber nicht weiter: " + chest.countItem(Items.STONE));
        helper.assertTrue(chest.countItem(Items.IRON_SWORD) == 1, "Das Schwert wurde eingeschmolzen");
        helper.succeed();
    }

    /** Die Ameisen sollen Öfen ersetzen: alle Rezepte, am Ende mindestens so schnell wie die besten Öfen. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void replacesFurnaces(GameTestHelper helper) {
        for (Item item : new Item[] {Items.SAND, Items.COBBLESTONE, Items.OAK_LOG, Items.BEEF, Items.CACTUS, Items.ANCIENT_DEBRIS, Items.CLAY_BALL, Items.KELP}) {
            helper.assertTrue(Ovens.of(helper.getLevel(), new ItemStack(item)) != null, item + " lässt sich nicht schmelzen");
        }
        NestBlockEntity nest = colony(helper, 5, 420, 0, -1, Chamber.SMELT);
        nest.items().setStackInSlot(NestBlockEntity.QUEEN, QueenItem.stack(new Queen(Species.FIRE, Species.FIRE, 10, 10, 10, 10, 9)));
        act(nest, helper, Op.LIST, Cell.key(0, -1), 0, Items.SAND);
        for (int x = 6; x <= 10; x++) {
            ItemStack[] sand = new ItemStack[20];
            java.util.Arrays.setAll(sand, i -> new ItemStack(Items.SAND, 64));
            chest(helper, new BlockPos(x, 2, x % 2 == 0 ? 7 : 9), sand);
        }
        steps(helper, nest, 21);
        long perSecond = nest.totalMade() / 21;
        helper.assertTrue(perSecond >= 40, "Voll ausgebaut schafft eine Kammer nur " + perSecond + " Teile pro Sekunde, " + nest.cell(Cell.key(0, -1)).ants() + " Ameisen, Kraft " + nest.power(nest.cell(Cell.key(0, -1))) + ", " + nest.cell(Cell.key(0, -1)).state() + ", Futter " + nest.food() + ", Kisten " + nest.depots().size());
        helper.succeed();
    }

    /** Ohne Kiste landet Gesammeltes in der Ausgabe. Auch von dort muss es in den Ofen kommen. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void smeltsGatheredOreWithoutChest(GameTestHelper helper) {
        NestBlockEntity nest = colony(helper, 2, 20, 1, 0, Chamber.SMELT);
        nest.items().setStackInSlot(NestBlockEntity.INPUTS, new ItemStack(Items.RAW_IRON, 20));
        nest.items().setStackInSlot(NestBlockEntity.INPUTS + 1, new ItemStack(Items.COBBLESTONE, 10));
        act(nest, helper, Op.SMELT_MODE, RIGHT, 1, null);
        steps(helper, nest, 100);
        helper.assertTrue(count(nest.items(), Items.IRON_INGOT) == 20 && count(nest.items(), Items.STONE) == 10
                && count(nest.items(), Items.SMOOTH_STONE) == 0, dump(nest));
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void hoppersWorkAtTheGlass(GameTestHelper helper) {
        colony(helper, 2, 8, 1, 0, Chamber.SMELT);
        helper.setBlock(new BlockPos(6, 1, 8), Blocks.HOPPER);
        helper.setBlock(new BlockPos(10, 5, 8), Blocks.HOPPER);
        helper.<HopperBlockEntity>getBlockEntity(new BlockPos(10, 5, 8)).setItem(0, new ItemStack(Items.RAW_IRON, 6));
        helper.succeedWhen(() -> helper.assertContainerContains(new BlockPos(6, 1, 8), Items.IRON_INGOT));
    }

    /** Rohre aus Pipez, falls die Mod da ist: Erz aus einer Kiste ins Glas, Barren vom Glas in eine andere. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void pipesWorkAtTheGlass(GameTestHelper helper) {
        Block pipe = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("pipez:item_pipe"));
        if (pipe == Blocks.AIR) {
            helper.succeed();
            return;
        }
        colony(helper, 2, 8, 1, 0, Chamber.SMELT);
        chest(helper, new BlockPos(13, 2, 8), new ItemStack(Items.RAW_IRON, 20));
        ChestBlockEntity bars = chest(helper, new BlockPos(3, 4, 8));
        for (BlockPos pos : new BlockPos[] {new BlockPos(12, 2, 8), new BlockPos(11, 2, 8), new BlockPos(4, 4, 8), new BlockPos(5, 4, 8)}) {
            helper.setBlock(pos, pipe);
        }
        helper.runAfterDelay(5, () -> {
            for (BlockPos pos : new BlockPos[] {new BlockPos(12, 2, 8), new BlockPos(5, 4, 8)}) {
                try {
                    pipe.getClass().getMethod("setExtracting", Level.class, BlockPos.class, Direction.class, boolean.class)
                            .invoke(pipe, helper.getLevel(), helper.absolutePos(pos), Direction.EAST, true);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(bars.countItem(Items.IRON_INGOT) == 20, "Barren: " + bars.countItem(Items.IRON_INGOT)));
    }

    // ---------------------------------------------------------------- Kisten und Sortieren

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void sortsIntoMatchingChests(GameTestHelper helper) {
        NestBlockEntity nest = colony(helper, 2, 30, 1, 0, Chamber.SORT);
        BlockPos from = new BlockPos(7, 3, 7);
        ChestBlockEntity source = chest(helper, from, new ItemStack(Items.OAK_LOG, 30), new ItemStack(Items.DIAMOND, 7), new ItemStack(Items.BONE, 9), new ItemStack(Items.STICK, 40));
        ChestBlockEntity logs = chest(helper, new BlockPos(9, 3, 7), new ItemStack(Items.OAK_LOG));
        ChestBlockEntity listed = chest(helper, new BlockPos(9, 5, 8));
        ChestBlockEntity rest = chest(helper, new BlockPos(6, 5, 8));
        steps(helper, nest, 1);
        helper.assertTrue(nest.depots().size() == 4, "Kisten: " + nest.depots().size());
        helper.assertTrue(source.countItem(Items.OAK_LOG) == 30, "Aus gemeinsamen Kisten darf nichts wegsortiert werden");
        mode(nest, helper, from, Depot.Mode.TAKE);
        long at = helper.absolutePos(new BlockPos(9, 5, 8)).asLong();
        nest.act(player(helper, true), new NestAction(0, Op.DEPOT_FILTER, at, 0, new ItemStack(Items.DIAMOND)));
        nest.items().setStackInSlot(0, new ItemStack(Items.DIAMOND, 3));
        steps(helper, nest, 20);
        helper.assertTrue(source.isEmpty(), "Die Kiste zum Holen ist nicht leer");
        helper.assertTrue(logs.countItem(Items.OAK_LOG) == 31, "Stämme: " + logs.countItem(Items.OAK_LOG));
        helper.assertTrue(listed.countItem(Items.DIAMOND) == 10 && listed.countItem(Items.BONE) == 0, "Diamanten: " + listed.countItem(Items.DIAMOND));
        helper.assertTrue(rest.countItem(Items.BONE) + logs.countItem(Items.BONE) == 9 && rest.countItem(Items.STICK) + logs.countItem(Items.STICK) == 40, "Etwas ging verloren");
        helper.succeed();
    }

    /** Das ganze Beispiel: Erz aus der Laserkiste holen, schmelzen, Barren in die Barrenkiste. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void factoryFromOreToTheRightChest(GameTestHelper helper) {
        NestBlockEntity nest = colony(helper, 3, 100, 1, 0, Chamber.SMELT, -1, 0, Chamber.SORT);
        BlockPos from = new BlockPos(7, 3, 7);
        ChestBlockEntity source = chest(helper, from, new ItemStack(Items.RAW_COPPER, 64), new ItemStack(Items.COAL, 12), new ItemStack(Items.RAW_IRON, 64));
        ChestBlockEntity bars = chest(helper, new BlockPos(9, 3, 7), new ItemStack(Items.COPPER_INGOT), new ItemStack(Items.IRON_INGOT));
        ChestBlockEntity coal = chest(helper, new BlockPos(9, 5, 8), new ItemStack(Items.COAL));
        steps(helper, nest, 1);
        mode(nest, helper, from, Depot.Mode.TAKE);
        steps(helper, nest, 150);
        helper.assertTrue(source.isEmpty(), "Die Laserkiste ist nicht leer");
        helper.assertTrue(bars.countItem(Items.COPPER_INGOT) == 65 && bars.countItem(Items.IRON_INGOT) == 65, "Barren: " + bars.countItem(Items.COPPER_INGOT));
        helper.assertTrue(coal.countItem(Items.COAL) == 13, "Kohle: " + coal.countItem(Items.COAL));
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void chestsChainAndMachinesStayAlone(GameTestHelper helper) {
        NestBlockEntity nest = colony(helper, 1, 10, 1, 0, Chamber.SMELT);
        chest(helper, new BlockPos(7, 3, 7));
        helper.setBlock(new BlockPos(7, 3, 6), Blocks.BARREL);
        helper.setBlock(new BlockPos(7, 3, 5), Blocks.BARREL);
        helper.setBlock(new BlockPos(9, 3, 7), Blocks.FURNACE);
        helper.setBlock(new BlockPos(9, 5, 8), Blocks.HOPPER);
        steps(helper, nest, 1);
        helper.assertTrue(nest.depots().size() == 4, "Angeschlossen: " + nest.depots().size());
        long off = nest.depots().stream().filter(d -> d.mode() == Depot.Mode.OFF).count();
        helper.assertTrue(off == 1, "Nur der Ofen darf aus sein: " + off);
        helper.setBlock(new BlockPos(7, 3, 6), Blocks.AIR);
        steps(helper, nest, 1);
        helper.assertTrue(nest.depots().size() == 2, "Die abgetrennte Kiste bleibt in der Liste");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void fullChestsStopWorkWithoutLosingAnything(GameTestHelper helper) {
        NestBlockEntity nest = colony(helper, 1, 8, 1, 0, Chamber.SMELT);
        for (int i = 0; i < NestBlockEntity.OUTPUTS; i++) {
            nest.items().setStackInSlot(NestBlockEntity.INPUTS + i, new ItemStack(Items.DIRT, 64));
        }
        nest.items().setStackInSlot(0, new ItemStack(Items.RAW_IRON, 64));
        steps(helper, nest, 40);
        helper.assertTrue(count(nest.items(), Items.RAW_IRON) == 64 && nest.cell(RIGHT).state() == Cell.State.FULL, "Zustand: " + nest.cell(RIGHT).state());
        nest.items().setStackInSlot(NestBlockEntity.INPUTS, ItemStack.EMPTY);
        steps(helper, nest, 40);
        helper.assertTrue(count(nest.items(), Items.IRON_INGOT) > 0
                && count(nest.items(), Items.IRON_INGOT) + count(nest.items(), Items.RAW_IRON) == 64, "Es fehlt Eisen");
        helper.succeed();
    }

    // ---------------------------------------------------------------- Bauen

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void craftsUntilStockIsFull(GameTestHelper helper) {
        NestBlockEntity nest = colony(helper, 2, 20, 1, 0, Chamber.CRAFT);
        int[] ring = {0, 1, 2, 3, 5, 6, 7, 8};
        for (int slot : ring) {
            act(nest, helper, Op.LIST, RIGHT, slot, Items.OAK_PLANKS);
        }
        helper.assertTrue(nest.cell(RIGHT).result().is(Items.CHEST), "Das Rezept wird nicht erkannt");
        act(nest, helper, Op.KEEP, RIGHT, 3, null);
        // Gemischtes Holz muss auch gehen, das Rezept erlaubt jede Sorte.
        ChestBlockEntity chest = chest(helper, new BlockPos(7, 3, 7), new ItemStack(Items.OAK_PLANKS, 5), new ItemStack(Items.BIRCH_PLANKS, 64));
        steps(helper, nest, 60);
        helper.assertTrue(chest.countItem(Items.CHEST) == 3, "Truhen: " + chest.countItem(Items.CHEST));
        helper.assertTrue(chest.countItem(Items.OAK_PLANKS) + chest.countItem(Items.BIRCH_PLANKS) == 69 - 24, "Bretter stimmen nicht");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void craftingReturnsBuckets(GameTestHelper helper) {
        NestBlockEntity nest = colony(helper, 2, 20, 1, 0, Chamber.CRAFT);
        Item[] cake = {Items.MILK_BUCKET, Items.MILK_BUCKET, Items.MILK_BUCKET, Items.SUGAR, Items.EGG, Items.SUGAR, Items.WHEAT, Items.WHEAT, Items.WHEAT};
        for (int i = 0; i < cake.length; i++) {
            act(nest, helper, Op.LIST, RIGHT, i, cake[i]);
            nest.items().setStackInSlot(i, new ItemStack(cake[i]));
        }
        act(nest, helper, Op.KEEP, RIGHT, 0, null);
        steps(helper, nest, 20);
        helper.assertTrue(count(nest.items(), Items.CAKE) == 1 && count(nest.items(), Items.BUCKET) == 3,
                "Kuchen: " + count(nest.items(), Items.CAKE) + ", Eimer: " + count(nest.items(), Items.BUCKET));
        helper.succeed();
    }

    // ---------------------------------------------------------------- Draußen

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void harvestsAndReplants(GameTestHelper helper) {
        NestBlockEntity nest = colony(helper, 2, 30, 0, 1, Chamber.HARVEST);
        for (int x = 3; x <= 6; x++) {
            helper.setBlock(new BlockPos(x, 1, 11), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
            helper.setBlock(new BlockPos(x, 2, 11), ((CropBlock) Blocks.WHEAT).getStateForAge(x == 6 ? 3 : 7));
        }
        helper.setBlock(new BlockPos(3, 1, 13), Blocks.GRASS_BLOCK);
        helper.setBlock(new BlockPos(3, 2, 13), Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 3));
        helper.setBlock(new BlockPos(5, 1, 13), Blocks.SAND);
        helper.setBlock(new BlockPos(5, 1, 14), Blocks.WATER);
        for (int y = 2; y <= 4; y++) {
            helper.setBlock(new BlockPos(5, y, 13), Blocks.SUGAR_CANE);
        }
        helper.runAfterDelay(1, () -> {
            steps(helper, nest, 30);
            for (int x = 3; x <= 5; x++) {
                helper.assertTrue(helper.getBlockState(new BlockPos(x, 2, 11)).getValue(CropBlock.AGE) == 0, "Feld " + x + " wurde nicht geerntet");
            }
            helper.assertTrue(helper.getBlockState(new BlockPos(6, 2, 11)).getValue(CropBlock.AGE) == 3, "Unreifes muss stehen bleiben");
            helper.assertTrue(count(nest.items(), Items.WHEAT) == 3, "Weizen: " + count(nest.items(), Items.WHEAT) + dump(nest));
            helper.assertTrue(helper.getBlockState(new BlockPos(3, 2, 13)).getValue(SweetBerryBushBlock.AGE) == 1 && count(nest.items(), Items.SWEET_BERRIES) >= 2, "Beeren fehlen");
            helper.assertTrue(helper.getBlockState(new BlockPos(5, 2, 13)).getBlock() instanceof SugarCaneBlock
                    && helper.getBlockState(new BlockPos(5, 3, 13)).isAir() && count(nest.items(), Items.SUGAR_CANE) == 2, "Zuckerrohr: " + count(nest.items(), Items.SUGAR_CANE));
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void gathersItemsIntoChests(GameTestHelper helper) {
        NestBlockEntity nest = colony(helper, 1, 12, 0, 1, Chamber.GATHER);
        ChestBlockEntity chest = chest(helper, new BlockPos(7, 3, 7));
        ItemEntity item = new ItemEntity(helper.getLevel(), 0, 0, 0, new ItemStack(Items.ROTTEN_FLESH, 40));
        item.setPos(helper.absolutePos(new BlockPos(12, 2, 12)).getCenter());
        item.setNoPickUpDelay();
        helper.getLevel().addFreshEntity(item);
        helper.runAfterDelay(5, () -> {
            steps(helper, nest, 10);
            helper.assertTrue(chest.countItem(Items.ROTTEN_FLESH) == 40 && !item.isAlive(), "In der Kiste: " + chest.countItem(Items.ROTTEN_FLESH));
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- Volk

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void colonyGrowsEatsAndMakesJelly(GameTestHelper helper) {
        NestBlockEntity nest = colony(helper, 1, 4, 1, 0, Chamber.BROOD, -1, 0, Chamber.FUNGUS);
        steps(helper, nest, 400);
        helper.assertTrue(nest.ants() == nest.maxAnts() && nest.maxAnts() > 20, "Volk: " + nest.ants() + " von " + nest.maxAnts());
        helper.assertTrue(nest.jelly() > 50.5, "Gelee: " + nest.jelly());
        double food = nest.food();
        steps(helper, nest, 300);
        helper.assertTrue(nest.food() > food, "Eine Pilzkammer muss ein kleines Volk satt machen: " + food + " -> " + nest.food());
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void hungryColonyRecovers(GameTestHelper helper) {
        NestBlockEntity nest = colony(helper, 1, 20, 1, 0, Chamber.SMELT);
        nest.cheat(1, 20, 0, 0);
        nest.items().setStackInSlot(0, new ItemStack(Items.RAW_IRON, 64));
        steps(helper, nest, 60);
        int slow = count(nest.items(), Items.IRON_INGOT);
        helper.assertTrue(slow > 0 && nest.ants() == 20, "Hungrige arbeiten langsam weiter, niemand stirbt");
        nest.items().setStackInSlot(NestBlockEntity.FOOD, new ItemStack(Items.COOKED_BEEF, 64));
        steps(helper, nest, 60);
        helper.assertTrue(count(nest.items(), Items.IRON_INGOT) - slow > slow * 3, "Satt muss es viel schneller gehen");
        helper.assertTrue(nest.food() > 100, "Das Futter kommt nicht an: " + nest.food());
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void nuptialFlightBreedsADaughter(GameTestHelper helper) {
        NestBlockEntity nest = colony(helper, 1, 20, 1, 0, Chamber.BROOD);
        helper.assertFalse(nest.startFlight(), "Allein geht kein Hochzeitsflug");
        nest.items().setStackInSlot(NestBlockEntity.MATE, QueenItem.stack(new Queen(Species.FIRE, Species.FIRE, 4, 4, 4, 4, 1)));
        helper.assertTrue(nest.startFlight() && nest.jelly() < 50, "Der Flug startet nicht");
        steps(helper, nest, AntMath.FLIGHT_SECONDS + 1);
        Queen daughter = nest.mate();
        helper.assertTrue(daughter.generation() == 2 && nest.flightSeconds() == 0, "Es kam keine Tochter");
        helper.assertTrue(daughter.species() != daughter.second() && daughter.sum() >= 8, "Sie erbt nicht richtig: " + daughter);
        act(nest, helper, Op.SWAP_QUEENS, 0, 0, null);
        helper.assertTrue(nest.queen().equals(daughter) && nest.mate().equals(QUEEN), "Tauschen geht nicht");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void upgradesNeedMaterialAndNestLevel(GameTestHelper helper) {
        NestBlockEntity nest = colony(helper, 1, 20, 1, 0, Chamber.SMELT);
        Player player = player(helper, false);
        player.getInventory().add(new ItemStack(Items.IRON_INGOT, 64));
        helper.assertFalse(nest.upgrade(player, RIGHT), "Eine Kammer darf nicht weiter sein als das Nest");
        helper.assertFalse(nest.upgrade(player, Cell.key(0, 0)), "Kupfer fehlt noch");
        chest(helper, new BlockPos(7, 3, 7), new ItemStack(Items.COPPER_INGOT, 16));
        steps(helper, nest, 1);
        helper.assertTrue(nest.upgrade(player, Cell.key(0, 0)) && nest.level() == 2, "Material aus der Kiste zählt nicht");
        helper.assertTrue(nest.upgrade(player, RIGHT) && nest.cell(RIGHT).level() == 2, "Die Kammer lässt sich nicht ausbauen");
        helper.assertTrue(player.getInventory().countItem(Items.IRON_INGOT) == 64 - 8 - 4, "Eisen: " + player.getInventory().countItem(Items.IRON_INGOT));
        helper.assertTrue(Math.abs(nest.jelly() - (50 - 6 - 3)) < 0.2, "Gelee: " + nest.jelly());
        helper.succeed();
    }

    /** Ein Riesenvolk mit vollen Kisten darf den Server nicht bremsen. */
    @GameTest(template = "empty", timeoutTicks = 200, batch = "big")
    public static void bigColonyStaysFast(GameTestHelper helper) {
        NestBlockEntity nest = colony(helper, 5, 3000, 1, 0, Chamber.SMELT, -1, 0, Chamber.SORT, 0, 1, Chamber.HARVEST, 0, -1, Chamber.CRAFT,
                1, 1, Chamber.GATHER, -1, 1, Chamber.SORT, 1, -1, Chamber.SMELT, -1, -1, Chamber.SMELT, 2, 0, Chamber.HARVEST, -2, 0, Chamber.CRAFT);
        for (int slot = 0; slot < 9; slot++) {
            act(nest, helper, Op.LIST, Cell.key(0, -1), slot, Items.IRON_INGOT);
        }
        Item[] items = {Items.RAW_IRON, Items.COBBLESTONE, Items.OAK_LOG, Items.BONE, Items.STRING, Items.DIRT, Items.RAW_GOLD, Items.SAND, Items.STICK};
        for (int x = 4; x <= 12; x++) {
            for (int z = 2; z <= 7; z++) {
                helper.setBlock(new BlockPos(x, 3, z), Blocks.BARREL);
                IItemHandler barrel = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(new BlockPos(x, 3, z)), null);
                for (int i = 0; i < 20; i++) {
                    barrel.insertItem(i, new ItemStack(items[(x * 3 + z + i) % items.length], 64), false);
                }
            }
        }
        steps(helper, nest, 100);
        long start = System.nanoTime();
        steps(helper, nest, 200);
        double perTick = (System.nanoTime() - start) / 1e6 / 200 / AntMath.STEP;
        org.slf4j.LoggerFactory.getLogger("ameisen").info("TEMPO {} Kisten, {} ms pro Tick", nest.depots().size(), String.format("%.3f", perTick));
        // Sonst erntet es den anderen Tests die Felder weg.
        helper.setBlock(NEST, Blocks.AIR);
        helper.assertTrue(perTick < 1, "Zu langsam: " + perTick + " ms pro Tick");
        helper.succeed();
    }
}
