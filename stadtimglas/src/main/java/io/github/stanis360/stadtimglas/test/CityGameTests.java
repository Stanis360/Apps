package io.github.stanis360.stadtimglas.test;

import com.mojang.logging.LogUtils;
import io.github.stanis360.stadtimglas.ModContent;
import io.github.stanis360.stadtimglas.StadtImGlas;
import io.github.stanis360.stadtimglas.block.CityBlockEntity;
import io.github.stanis360.stadtimglas.block.DomeShape;
import io.github.stanis360.stadtimglas.craft.Cost;
import io.github.stanis360.stadtimglas.craft.Job;
import io.github.stanis360.stadtimglas.craft.Order;
import io.github.stanis360.stadtimglas.craft.Planner;
import io.github.stanis360.stadtimglas.craft.RecipeIndex;
import io.github.stanis360.stadtimglas.craft.Stock;
import io.github.stanis360.stadtimglas.data.WishList;
import io.github.stanis360.stadtimglas.logic.BuildingType;
import io.github.stanis360.stadtimglas.logic.CityGrid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(StadtImGlas.ID)
@PrefixGameTestTemplate(false)
public final class CityGameTests {
    private static final BlockPos CORE = new BlockPos(8, 2, 8);

    private CityGameTests() {}

    /** Stellt den Gegenstand so hin, wie es ein Spieler täte. */
    private static boolean place(GameTestHelper helper, ItemStack stack, BlockPos where) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new Vec3(0.5, 2, 0.5)));
        BlockPos pos = helper.absolutePos(where);
        BlockHitResult hit = new BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
        return ((BlockItem) stack.getItem()).place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit)).consumesAction();
    }

    static CityBlockEntity newCity(GameTestHelper helper, BlockPos where) {
        helper.assertTrue(place(helper, ModContent.CITY.toStack(), where), "Stadt lässt sich nicht aufstellen");
        return helper.getBlockEntity(where);
    }

    private static void put(CityBlockEntity city, Item item, int count) {
        city.stock().insert(new ItemStack(item), count, false);
    }

    static int count(CityBlockEntity city, Item item) {
        return city.stock().count(stack -> stack.is(item));
    }

    static int lot(CityBlockEntity city) {
        return CityGrid.lots(city.tier()).stream().filter(lot -> city.building(lot) == null).findFirst().orElseThrow();
    }

    static void feed(CityBlockEntity city) {
        city.pantry().setStackInSlot(0, new ItemStack(Items.BREAD, 64));
    }

    @GameTest(template = "empty")
    public static void brokenDomeKeepsTheCity(GameTestHelper helper) {
        CityBlockEntity city = newCity(helper, CORE);
        for (DomeShape.Part part : DomeShape.parts(1)) {
            helper.assertBlockPresent(ModContent.PART.get(), CORE.offset(part.offset()));
        }
        city.setPopulation(9);
        put(city, Items.DIAMOND, 500);
        city.setOrder(0, new ItemStack(Items.CHEST));
        helper.getLevel().destroyBlock(helper.absolutePos(CORE.offset(1, 0, 1)), true);
        helper.assertBlockPresent(Blocks.AIR, CORE);
        helper.assertBlockPresent(Blocks.AIR, CORE.above());
        ItemEntity drop = helper.getEntities(EntityType.ITEM, CORE, 5).stream().filter(e -> e.getItem().is(ModContent.CITY.get())).findFirst().orElseThrow();
        ItemStack stack = drop.getItem().copy();
        drop.discard();
        helper.assertTrue(place(helper, stack, CORE), "Umzug klappt nicht");
        CityBlockEntity moved = helper.getBlockEntity(CORE);
        helper.assertTrue((int) moved.population() == 9 && count(moved, Items.DIAMOND) == 500 && moved.orders().size() == 1, "Beim Umzug ging etwas verloren");
        helper.assertTrue(moved.stock().insert(stack, 1, true) == 0, "Eine Stadt darf nicht in eine Stadt");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blockedSpaceIsRefused(GameTestHelper helper) {
        helper.setBlock(CORE.offset(1, 1, 0), Blocks.STONE);
        helper.assertFalse(place(helper, ModContent.CITY.toStack(), CORE), "Kuppel steht trotz Hindernis");
        helper.assertBlockPresent(Blocks.STONE, CORE.offset(1, 1, 0));
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void craftsThroughSeveralSteps(GameTestHelper helper) {
        CityBlockEntity city = newCity(helper, CORE);
        city.setPopulation(8);
        feed(city);
        put(city, Items.OAK_LOG, 8);
        put(city, Items.COBBLESTONE, 16);
        put(city, Items.IRON_INGOT, 4);
        put(city, Items.REDSTONE, 4);
        city.setOrder(0, new ItemStack(Items.PISTON));
        city.changeAmount(0, false);
        helper.succeedWhen(() -> {
            helper.assertTrue(count(city, Items.PISTON) == 4, "Kolben: " + count(city, Items.PISTON) + ", " + city.orders().getFirst().state);
            helper.assertTrue(count(city, Items.IRON_INGOT) == 0 && count(city, Items.OAK_LOG) == 5, "Material stimmt nicht, Stämme: " + count(city, Items.OAK_LOG));
            helper.assertTrue(city.orders().getFirst().state == Order.State.DONE, "Auftrag nicht fertig");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void missingMaterialIsNamed(GameTestHelper helper) {
        CityBlockEntity city = newCity(helper, CORE);
        city.setPopulation(4);
        put(city, Items.OAK_LOG, 8);
        put(city, Items.COBBLESTONE, 16);
        put(city, Items.REDSTONE, 4);
        city.setOrder(0, new ItemStack(Items.PISTON));
        city.setOrder(1, new ItemStack(Items.GLASS));
        city.setOrder(2, new ItemStack(Items.BEDROCK));
        helper.runAfterDelay(60, () -> {
            Order order = city.orders().getFirst();
            helper.assertTrue(order.state == Order.State.MISSING && order.missing.is(Items.IRON_INGOT), "Kolben: " + order.state + " " + order.missing);
            helper.assertTrue(city.orders().get(1).state == Order.State.NO_SMELTER, "Glas: " + city.orders().get(1).state);
            helper.assertTrue(city.orders().get(2).state == Order.State.NO_RECIPE, "" + city.orders().get(2).state);
            helper.assertTrue(count(city, Items.OAK_LOG) == 8, "Material wurde angebrochen, obwohl etwas fehlt");
            helper.succeed();
        });
    }

    /** Teile, die nur die Stadt kann, gibt es erst ab ihrer Stufe. So überspringt niemand etwas. */
    @GameTest(template = "empty", timeoutTicks = 4000)
    public static void cityPartsNeedTheirTier(GameTestHelper helper) {
        CityBlockEntity city = newCity(helper, CORE);
        city.setPopulation(8);
        feed(city);
        put(city, Items.IRON_INGOT, 64);
        put(city, Items.COPPER_INGOT, 64);
        put(city, Items.GOLD_INGOT, 64);
        put(city, Items.REDSTONE, 64);
        city.setOrder(0, new ItemStack(ModContent.GEARBOX.get()));
        city.changeAmount(0, false);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(city.orders().getFirst().state == Order.State.LOCKED && count(city, Items.IRON_INGOT) == 64, "" + city.orders().getFirst().state);
            city.setTier(2);
            helper.succeedWhen(() -> helper.assertTrue(count(city, ModContent.GEARBOX.get()) >= 4 && count(city, Items.IRON_INGOT) == 56
                    && count(city, Items.GOLD_INGOT) == 62, "Getriebe: " + count(city, ModContent.GEARBOX.get())));
        });
    }

    /** Kein Rezept einer Werkbank darf die Teile der Stadt ergeben, sonst wären sie nichts Besonderes. */
    @GameTest(template = "empty")
    public static void cityPartsComeOnlyFromTheCity(GameTestHelper helper) {
        for (Item part : List.of(ModContent.GEARBOX.get(), ModContent.LENS.get(), ModContent.CLOCKWORK_HEART.get(), ModContent.MASTERPIECE.get())) {
            List<RecipeIndex.Source> sources = RecipeIndex.get(helper.getLevel()).of(part);
            helper.assertTrue(!sources.isEmpty() && sources.stream().allMatch(RecipeIndex.Source::cityOnly), "Rezepte für " + part + ": " + sources.size());
        }
        helper.succeed();
    }

    /** Ein Großprojekt läuft neben den kleinen Aufträgen her, und sein Fortschritt übersteht das Speichern. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void projectsRunBesideSmallOrders(GameTestHelper helper) {
        CityBlockEntity city = newCity(helper, CORE);
        city.setTier(4);
        city.setPopulation(18);
        feed(city);
        for (Item item : new Item[] {ModContent.GEARBOX.get(), ModContent.LENS.get(), Items.GOLD_BLOCK, Items.REDSTONE_BLOCK, Items.EMERALD, Items.CLOCK, Items.OAK_LOG}) {
            put(city, item, 64);
        }
        city.setOrder(0, new ItemStack(ModContent.CLOCKWORK_HEART.get()));
        city.setOrder(1, new ItemStack(Items.CHEST));
        helper.runAfterDelay(500, () -> {
            Order heart = city.orders().getFirst();
            helper.assertTrue(heart.state == Order.State.WORKING && heart.effort == 40000 && heart.progress > 20, heart.state + " " + heart.progress + "/" + heart.effort);
            helper.assertTrue(count(city, Items.CHEST) > 0, "Kleine Aufträge bleiben liegen");
            helper.assertTrue(count(city, ModContent.LENS.get()) == 64, "Material ist zu früh weg");
            double progress = heart.progress;
            CityBlockEntity copy = new CityBlockEntity(city.getBlockPos(), city.getBlockState());
            copy.loadWithComponents(city.saveWithoutMetadata(helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
            helper.assertTrue(copy.orders().getFirst().progress == progress, "Fortschritt geht beim Speichern verloren");
            heart.progress = heart.effort;
            helper.succeedWhen(() -> helper.assertTrue(count(city, ModContent.CLOCKWORK_HEART.get()) == 1 && count(city, ModContent.LENS.get()) == 62, "Herz wird nicht fertig"));
        });
    }

    /** Eine Arbeit aus einem Netz geht an den Auftraggeber zurück, auch nach dem Neuladen. Ohne ihn landet sie im Lager. */
    @GameTest(template = "empty", timeoutTicks = 8000)
    public static void networkJobsAreDelivered(GameTestHelper helper) {
        CityBlockEntity city = newCity(helper, CORE);
        city.setTier(2);
        city.setPopulation(8);
        feed(city);
        BlockPos barrel = new BlockPos(1, 2, 1);
        helper.setBlock(barrel, Blocks.BARREL);
        List<ItemStack> needs = List.of(new ItemStack(Items.IRON_INGOT, 8), new ItemStack(Items.COPPER_INGOT, 8), new ItemStack(Items.GOLD_INGOT, 2), new ItemStack(Items.REDSTONE, 8));
        ItemStack gears = new ItemStack(ModContent.GEARBOX.get(), 4);
        BlockPos from = helper.absolutePos(barrel);
        helper.assertTrue(Job.of(helper.getLevel(), 1, needs, gears, from, Direction.UP) == null, "Stufe wird nicht geprüft");
        helper.assertTrue(Job.of(helper.getLevel(), 2, needs.subList(0, 3), gears, from, Direction.UP) == null, "Fehlendes Material fällt nicht auf");
        helper.assertTrue(Job.of(helper.getLevel(), 2, needs, gears.copyWithCount(6), from, Direction.UP) == null, "Zu viel Ergebnis fällt nicht auf");
        Job job = Job.of(helper.getLevel(), 2, needs, gears, from, Direction.UP);
        helper.assertTrue(job != null && city.takeJob(Job.load(job.save(helper.getLevel().registryAccess()), helper.getLevel().registryAccess())), "Arbeit abgelehnt");
        helper.assertTrue(city.takeJob(Job.of(helper.getLevel(), 2, needs, gears, helper.absolutePos(barrel.above()), Direction.UP)), "Zweite Arbeit abgelehnt");
        helper.succeedWhen(() -> {
            IItemHandler inside = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, from, Direction.UP);
            helper.assertTrue(inside != null && inside.getStackInSlot(0).is(ModContent.GEARBOX.get()) && inside.getStackInSlot(0).getCount() == 4, "Fass ist leer");
            helper.assertTrue(count(city, ModContent.GEARBOX.get()) == 4 && city.jobCount() == 0, "Lager bekommt nichts");
        });
    }

    /** Ein Auftrag aus JEI bringt sein Rezept mit und ersetzt das alte, statt ein zweites Mal aufzutauchen. */
    @GameTest(template = "empty")
    public static void orderWithRecipe(GameTestHelper helper) {
        CityBlockEntity city = newCity(helper, CORE);
        ResourceLocation fromBlock = ResourceLocation.withDefaultNamespace("iron_ingot_from_iron_block");
        city.setOrder(0, new ItemStack(Items.IRON_INGOT));
        city.setOrder(-1, new ItemStack(Items.IRON_INGOT), fromBlock);
        helper.assertTrue(city.orders().size() == 1 && fromBlock.equals(city.orders().getFirst().recipe), "Rezept fehlt");
        city.setOrder(-1, new ItemStack(Items.STICK), fromBlock);
        helper.assertTrue(city.orders().size() == 1, "Ein Rezept für etwas anderes wurde angenommen");
        helper.succeed();
    }

    /** Barren und Blöcke lassen sich ineinander umwandeln. Das darf nicht endlos hin und her gehen. */
    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void reversibleOrdersSettle(GameTestHelper helper) {
        CityBlockEntity city = newCity(helper, CORE);
        city.setPopulation(8);
        feed(city);
        put(city, Items.IRON_INGOT, 40);
        city.setOrder(0, new ItemStack(Items.IRON_BLOCK));
        city.setOrder(1, new ItemStack(Items.IRON_INGOT));
        helper.runAfterDelay(900, () -> {
            int ingots = count(city, Items.IRON_INGOT);
            int blocks = count(city, Items.IRON_BLOCK);
            helper.assertTrue(ingots == 22 && blocks == 2, "Barren " + ingots + ", Blöcke " + blocks);
            int version = city.stock().version();
            helper.runAfterDelay(300, () -> {
                helper.assertTrue(city.stock().version() == version, "Das Lager kommt nicht zur Ruhe");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 3000)
    public static void bigCitiesGetMoreFromRawOre(GameTestHelper helper) {
        CityBlockEntity city = newCity(helper, CORE);
        put(city, Items.COBBLESTONE, 100);
        put(city, Items.COPPER_INGOT, 10);
        put(city, Items.FURNACE, 2);
        put(city, Items.RAW_IRON, 32);
        city.setOrder(0, new ItemStack(Items.IRON_INGOT));
        city.changeAmount(0, true);
        helper.runAfterDelay(40, () -> helper.assertTrue(city.orders().getFirst().state == Order.State.NO_SMELTER, "Hinweis fehlt: " + city.orders().getFirst().state));
        helper.assertTrue(city.build(lot(city), BuildingType.SMELTER, null), "Schmelzhütte lässt sich nicht bauen");
        helper.assertTrue(count(city, Items.COBBLESTONE) == 84 && count(city, Items.FURNACE) == 1, "Baukosten stimmen nicht");
        city.setTier(3);
        city.setPopulation(30);
        feed(city);
        helper.succeedWhen(() -> helper.assertTrue(count(city, Items.IRON_INGOT) == 48 && count(city, Items.RAW_IRON) == 0,
                "Barren: " + count(city, Items.IRON_INGOT) + ", roh: " + count(city, Items.RAW_IRON) + ", " + city.orders().getFirst().state + ", Arbeitsplätze: " + city.workplaces()));
    }

    @GameTest(template = "empty")
    public static void pipesOnlyTakeWhatWasOrdered(GameTestHelper helper) {
        CityBlockEntity city = newCity(helper, CORE);
        IItemHandler pipe = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(CORE.offset(1, 0, 0)), Direction.EAST);
        helper.assertTrue(pipe != null, "Rohre finden an der Kuppel keinen Anschluss");
        helper.assertTrue(helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(CORE.offset(0, 0, 1)), Direction.UP) != null, "Kein Stromanschluss");
        helper.assertTrue(pipe.insertItem(5, new ItemStack(Items.BREAD, 64), false).isEmpty(), "Brot passt nicht");
        helper.assertTrue(city.pantry().getStackInSlot(0).is(Items.BREAD) && count(city, Items.BREAD) == 0, "Essen gehört in die Speisekammer");
        pipe.insertItem(0, new ItemStack(Items.GOLDEN_APPLE), false);
        helper.assertTrue(count(city, Items.GOLDEN_APPLE) == 1, "Goldäpfel dürfen nicht gegessen werden");
        for (int i = 0; i < 20; i++) {
            pipe.insertItem(i, new ItemStack(Items.COBBLESTONE, 64), false);
        }
        helper.assertTrue(count(city, Items.COBBLESTONE) == 1024, "Grenze: " + count(city, Items.COBBLESTONE));
        put(city, Items.CHEST, 100);
        city.setOrder(0, new ItemStack(Items.CHEST));
        int taken = 0;
        for (int i = 0; i < pipe.getSlots(); i++) {
            ItemStack stack = pipe.extractItem(i, 1000, false);
            helper.assertTrue(stack.isEmpty() || stack.is(Items.CHEST), "Falsche Ware: " + stack);
            taken += stack.getCount();
        }
        helper.assertTrue(taken == 64, "Entnommen: " + taken);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 1500)
    public static void peopleComeForFoodAndLeaveHungry(GameTestHelper helper) {
        CityBlockEntity city = newCity(helper, CORE);
        helper.runAfterDelay(150, () -> {
            helper.assertTrue(city.population() == 0, "Ohne Essen kommt niemand");
            city.pantry().setStackInSlot(0, new ItemStack(Items.DRIED_KELP, 2));
        });
        helper.runAfterDelay(400, () -> {
            helper.assertTrue(city.population() >= 2, "Einwohner: " + city.population());
            city.pantry().setStackInSlot(0, ItemStack.EMPTY);
            city.setPopulation(10);
        });
        helper.succeedWhen(() -> helper.assertTrue(helper.getTick() > 420 && city.isHungry() && city.population() < 9 && city.population() >= 2,
                "Einwohner: " + city.population() + ", hungrig: " + city.isHungry()));
    }

    @GameTest(template = "empty")
    public static void upgradeNeedsPeopleSpaceAndMaterial(GameTestHelper helper) {
        CityBlockEntity city = newCity(helper, CORE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (Cost cost : Cost.upgrade(2)) {
            put(city, cost.example(), cost.count());
        }
        helper.assertTrue(city.upgrade(player) != null && city.tier() == 1, "Ausbau ohne Einwohner");
        city.setPopulation(16);
        helper.setBlock(CORE.offset(2, 0, 0), Blocks.STONE);
        helper.assertTrue(city.upgrade(player) != null && city.tier() == 1, "Ausbau trotz Hindernis");
        helper.assertTrue(count(city, Items.GLASS) == 32, "Material weg, obwohl nichts gebaut wurde");
        helper.setBlock(CORE.offset(2, 0, 0), Blocks.AIR);
        helper.assertTrue(city.upgrade(player) == null && city.tier() == 2, "Ausbau klappt nicht");
        helper.assertTrue(count(city, Items.GLASS) == 0, "Ausbau war kostenlos");
        for (DomeShape.Part part : DomeShape.parts(2)) {
            helper.assertBlockPresent(ModContent.PART.get(), CORE.offset(part.offset()));
        }
        helper.assertTrue(city.upgrade(player) != null, "Ausbau ohne Material");
        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (DomeShape.Part part : DomeShape.parts(2)) {
            helper.assertBlockPresent(Blocks.AIR, CORE.offset(part.offset()));
        }
        helper.succeed();
    }

    /** Abreißen und neu bauen darf auf keiner Stufe Material erzeugen. */
    @GameTest(template = "empty")
    public static void rebuildingNeverPays(GameTestHelper helper) {
        CityBlockEntity city = newCity(helper, CORE);
        for (int tier = 1; tier <= CityGrid.MAX_TIER; tier++) {
            city.setTier(tier);
            for (BuildingType type : BuildingType.values()) {
                for (Cost cost : Cost.building(type, tier)) {
                    city.stock().take(cost::matches, Integer.MAX_VALUE);
                    put(city, cost.example(), cost.count());
                }
                int lot = lot(city);
                helper.assertTrue(city.build(lot, type, null), type + " lässt sich nicht bauen");
                helper.assertFalse(city.build(lot, type, null), "Doppelt bebaut");
                helper.assertTrue(city.demolish(lot, null), "Abriss klappt nicht");
                for (Cost cost : Cost.building(type, tier)) {
                    helper.assertTrue(city.stock().count(cost::matches) <= cost.count(), type + " erzeugt Material");
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void marketsShareMaterial(GameTestHelper helper) {
        CityBlockEntity buyer = newCity(helper, new BlockPos(3, 2, 8));
        CityBlockEntity seller = newCity(helper, new BlockPos(12, 2, 8));
        for (CityBlockEntity city : new CityBlockEntity[] {buyer, seller}) {
            for (Cost cost : Cost.building(BuildingType.MARKET, 1)) {
                put(city, cost.example(), cost.count());
            }
            helper.assertTrue(city.build(lot(city), BuildingType.MARKET, null), "Markt lässt sich nicht bauen");
        }
        buyer.setPopulation(8);
        feed(buyer);
        // Kirsche hat kein anderer Test, denn auch dessen Städte könnten in Handelsreichweite stehen.
        put(seller, Items.CHERRY_LOG, 64);
        buyer.setOrder(0, new ItemStack(Items.CHERRY_PLANKS));
        buyer.changeAmount(0, false);
        helper.succeedWhen(() -> helper.assertTrue(count(buyer, Items.CHERRY_PLANKS) == 4
                        && buyer.partners().contains(seller.getBlockPos()) && count(seller, Items.CHERRY_LOG) < 64,
                "Bretter: " + count(buyer, Items.CHERRY_PLANKS) + ", " + buyer.orders().getFirst().state));
    }

    /** Zwei Städte wollen dasselbe Material. Eine muss fertig werden, statt dass sie es sich ewig wegnehmen. */
    @GameTest(template = "empty", timeoutTicks = 2500)
    public static void rivalMarketsDoNotStealForever(GameTestHelper helper) {
        CityBlockEntity a = newCity(helper, new BlockPos(3, 2, 8));
        CityBlockEntity b = newCity(helper, new BlockPos(12, 2, 8));
        for (CityBlockEntity city : new CityBlockEntity[] {a, b}) {
            for (Cost cost : Cost.building(BuildingType.MARKET, 1)) {
                put(city, cost.example(), cost.count());
            }
            city.build(lot(city), BuildingType.MARKET, null);
            city.setPopulation(8);
            feed(city);
            put(city, Items.IRON_INGOT, 5);
            city.setOrder(0, new ItemStack(Items.IRON_BLOCK));
        }
        helper.succeedWhen(() -> helper.assertTrue(count(a, Items.IRON_BLOCK) + count(b, Items.IRON_BLOCK) == 1, "Kein Block fertig"));
    }

    @GameTest(template = "empty")
    public static void damagedToolsMeanNewOnes(GameTestHelper helper) {
        CityBlockEntity city = newCity(helper, CORE);
        ItemStack worn = new ItemStack(Items.IRON_PICKAXE);
        worn.setDamageValue(50);
        city.setOrder(0, worn);
        helper.assertFalse(city.orders().getFirst().target.isDamaged(), "Auftrag für eine kaputte Spitzhacke");
        helper.succeed();
    }

    /** Die Suche läuft im Serverfaden. Auch die teuerste darf dort nicht als Ruckler auffallen. */
    @GameTest(template = "empty")
    public static void planningIsFast(GameTestHelper helper) {
        Stock stock = new Stock(() -> {});
        for (Item item : new Item[] {Items.OAK_LOG, Items.COBBLESTONE, Items.RAW_IRON, Items.REDSTONE, Items.STRING, Items.SAND, Items.COAL, Items.RAW_GOLD,
                Items.LAPIS_LAZULI, Items.BONE, Items.LEATHER, Items.SUGAR_CANE, Items.WHEAT, Items.CLAY_BALL, Items.QUARTZ}) {
            stock.insert(new ItemStack(item), 1000, false);
        }
        // Ein volles Lager mit vielen Sorten, wie es in einem großen Modpack üblich ist.
        BuiltInRegistries.ITEM.stream().filter(item -> BuiltInRegistries.ITEM.getId(item) % 40 == 0 && item != Items.AIR)
                .forEach(item -> stock.insert(new ItemStack(item), 50, false));
        RecipeIndex index = RecipeIndex.get(helper.getLevel());
        // Je Gegenstand zählt der schnellste von drei Versuchen, damit eine Pause der Speicherverwaltung nicht stört.
        Map<Item, Long> times = new HashMap<>();
        int found = 0;
        for (int round = 0; round < 3; round++) {
            found = 0;
            for (Item item : index.results()) {
                long start = System.nanoTime();
                Planner planner = new Planner(helper.getLevel(), 5, true, List.of(stock), kind -> 0);
                if (planner.plan(new ItemStack(item), null) != null) {
                    found++;
                } else {
                    planner.missing(new ItemStack(item), null);
                }
                times.merge(item, System.nanoTime() - start, Math::min);
            }
        }
        List<Map.Entry<Item, Long>> slow = times.entrySet().stream().sorted(Map.Entry.<Item, Long>comparingByValue().reversed()).limit(8).toList();
        long worst = slow.getFirst().getValue();
        LogUtils.getLogger().info("Planer: {} von {} Plänen gefunden, im Schnitt {} ms, am langsamsten {}", found, times.size(),
                times.values().stream().mapToLong(t -> t).average().orElse(0) / 1e6,
                slow.stream().map(e -> e.getKey() + " " + e.getValue() / 1e6).toList());
        helper.assertTrue(found > 200, "Nur " + found + " Pläne gefunden");
        helper.assertTrue(worst < 50_000_000, "Suche dauert " + worst / 1e6 + " ms bei " + slow.getFirst().getKey());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wishesAndGiftsAreLoaded(GameTestHelper helper) {
        for (int tier = 1; tier <= CityGrid.MAX_TIER; tier++) {
            helper.assertTrue(WishList.pick(tier, helper.getLevel().random, null) != null, "Keine Wünsche für Stufe " + tier);
            LootTable gifts = helper.getLevel().getServer().reloadableRegistries()
                    .getLootTable(ResourceKey.create(Registries.LOOT_TABLE, StadtImGlas.id("gifts/tier_" + tier)));
            helper.assertTrue(gifts != LootTable.EMPTY, "Keine Geschenke für Stufe " + tier);
        }
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(StadtImGlas.id("city")).isPresent(), "Rezept fehlt");
        helper.assertTrue(Stock.SLOTS == 27, "Lagergröße passt nicht zum Menü");
        helper.succeed();
    }
}
