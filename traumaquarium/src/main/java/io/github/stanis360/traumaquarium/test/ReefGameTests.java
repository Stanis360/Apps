package io.github.stanis360.traumaquarium.test;

import io.github.stanis360.traumaquarium.Hooks;
import io.github.stanis360.traumaquarium.ModContent;
import io.github.stanis360.traumaquarium.ReefConfig;
import io.github.stanis360.traumaquarium.ReefEvents;
import io.github.stanis360.traumaquarium.Reefs;
import io.github.stanis360.traumaquarium.Traumaquarium;
import io.github.stanis360.traumaquarium.block.HeartBlockEntity;
import io.github.stanis360.traumaquarium.block.TankBuilder;
import io.github.stanis360.traumaquarium.item.CoralItem;
import io.github.stanis360.traumaquarium.item.FishItem;
import io.github.stanis360.traumaquarium.logic.Coral;
import io.github.stanis360.traumaquarium.logic.ReefMath;
import io.github.stanis360.traumaquarium.logic.Species;
import io.github.stanis360.traumaquarium.logic.Tank;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Traumaquarium.ID)
@PrefixGameTestTemplate(false)
public final class ReefGameTests {
    private static final BlockPos HEART = new BlockPos(8, 3, 8);

    private ReefGameTests() {}

    /** Die Tests stehen dicht beieinander, darum läuft jeder in einer eigenen Gruppe und räumt sein Herz am Ende weg. */
    private static HeartBlockEntity place(GameTestHelper helper, int tier) {
        for (HeartBlockEntity old : List.copyOf(Reefs.in(helper.getLevel()))) {
            helper.getLevel().removeBlock(old.getBlockPos(), false);
        }
        helper.setBlock(HEART, ModContent.HEART.get());
        HeartBlockEntity heart = helper.getBlockEntity(HEART);
        heart.placed();
        heart.setTier(tier);
        return heart;
    }

    /** Der Testspieler im Kreativmodus hat von allein keine unendlichen Vorräte. */
    private static Player builder(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.getAbilities().instabuild = true;
        return player;
    }

    private static HeartBlockEntity reef(GameTestHelper helper, int tier) {
        HeartBlockEntity heart = place(helper, tier);
        TankBuilder.build(helper.getLevel(), heart, builder(helper), Math.min(tier, 5));
        for (int i = 0; i < 400 && (heart.filling() || i < 2); i++) {
            heart.serverTick();
        }
        heart.measure();
        heart.serverTick();
        return heart;
    }

    private static void put(HeartBlockEntity heart, Species species, int quality) {
        for (int i = 0; i < HeartBlockEntity.FISH_SLOTS; i++) {
            if (heart.items().getStackInSlot(i).isEmpty()) {
                heart.items().setStackInSlot(i, ModContent.fish(species, quality));
                heart.serverTick();
                return;
            }
        }
    }

    private static void done(GameTestHelper helper) {
        helper.setBlock(HEART, Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "a", timeoutTicks = 200)
    public static void tankIsBuiltAndFilledFromInventory(GameTestHelper helper) {
        HeartBlockEntity heart = place(helper, 1);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        TankBuilder.build(helper.getLevel(), heart, player, 1);
        helper.assertBlockPresent(Blocks.AIR, HEART.east(2));
        player.getInventory().add(new ItemStack(Items.GLASS, 64));
        player.getInventory().add(ModContent.SAND_ITEM.toStack(25));
        TankBuilder.build(helper.getLevel(), heart, player, 1);
        helper.assertBlockPresent(Blocks.GLASS, HEART.east(2));
        helper.assertBlockPresent(ModContent.SAND.get(), HEART.below());
        helper.assertTrue(player.getInventory().countItem(Items.GLASS) == 64 - 48, "Glas übrig: " + player.getInventory().countItem(Items.GLASS));
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(heart.water() == 27 && heart.places() == 4, "Wasser: " + heart.water() + ", Plätze: " + heart.places());
            // Größer bauen: Das alte Glas kommt zurück, und nichts läuft aus.
            player.getInventory().add(new ItemStack(Items.GLASS, 64));
            player.getInventory().add(new ItemStack(Items.GLASS, 64));
            TankBuilder.build(helper.getLevel(), heart, player, 2);
            helper.assertBlockPresent(Blocks.GLASS, HEART.east(3));
            helper.assertFalse(helper.getBlockState(HEART.east(2)).is(Blocks.GLASS), "Die alte Wand steht noch");
            helper.runAfterDelay(60, () -> {
                helper.assertTrue(heart.water() == 100, "Wasser im großen Becken: " + heart.water());
                helper.assertTrue(helper.getBlockState(HEART.east(4)).isAir() && helper.getBlockState(HEART.east(4).below()).isAir(), "Wasser läuft aus");
                done(helper);
            });
        });
    }

    @GameTest(template = "empty", batch = "b", timeoutTicks = 100)
    public static void leakyTankStaysDry(GameTestHelper helper) {
        HeartBlockEntity heart = place(helper, 1);
        helper.assertTrue(Tank.room(helper.getLevel(), heart.getBlockPos()).leak() != null, "Ohne Becken muss es auslaufen");
        TankBuilder.build(helper.getLevel(), heart, builder(helper), 2);
        // Ein Loch in zwei Blöcken Höhe: Wasser darf nur bis darunter stehen.
        helper.setBlock(HEART.east(3).above(2), Blocks.AIR);
        int cells = Tank.room(helper.getLevel(), heart.getBlockPos()).cells().size();
        helper.assertTrue(cells == 50, "Zellen unter dem Loch: " + cells);
        done(helper);
    }

    @GameTest(template = "empty", batch = "c", timeoutTicks = 100)
    public static void placesAreLimitedAndCoralsHelp(GameTestHelper helper) {
        HeartBlockEntity heart = reef(helper, 2);
        helper.assertTrue(heart.places() == 9, "Plätze: " + heart.places());
        put(heart, Species.ERZWELS, 10);
        double plain = heart.effect(Species.ERZWELS);
        helper.assertTrue(Math.abs(plain - 0.3) < 1e-9, "Erzwels: " + plain);
        ItemStack coral = ModContent.CORALS.get(Coral.BLUE).toStack();
        coral.set(ModContent.GROWTH, 5.0);
        heart.items().setStackInSlot(HeartBlockEntity.CORAL + Coral.BLUE.ordinal(), coral);
        heart.serverTick();
        helper.assertTrue(Math.abs(heart.effect(Species.ERZWELS) - 0.42) < 1e-9, "Mit Koralle: " + heart.effect(Species.ERZWELS));
        put(heart, Species.ZITTERROCHEN, 1);
        put(heart, Species.FRUCHTSEGLER, 1);
        helper.assertTrue(heart.usedPlaces() == 7 && heart.effect(Species.FRUCHTSEGLER) == 0, "Der dritte große Fisch darf keinen Platz haben");
        helper.assertFalse(heart.items().isItemValid(5, ModContent.fish(Species.ERZWELS, 1)), "Eine Art darf nicht doppelt hinein");
        heart.toggleMuted(Species.ERZWELS);
        heart.serverTick();
        helper.assertTrue(heart.effect(Species.ERZWELS) == 0, "Ausgeschaltet wirkt nichts");
        done(helper);
    }

    @GameTest(template = "empty", batch = "d", timeoutTicks = 100)
    public static void breedingRefinesCrossesAndGivesPearls(GameTestHelper helper) {
        ReefConfig.BREEDING.set(1000.0);
        HeartBlockEntity heart = reef(helper, 2);
        var items = heart.items();
        items.setStackInSlot(HeartBlockEntity.NEST, ModContent.fish(Species.FEDERFLOSSER, 1));
        items.setStackInSlot(HeartBlockEntity.NEST + 1, ModContent.fish(Species.FEDERFLOSSER, 1));
        heart.serverTick();
        helper.assertTrue(heart.nest() == HeartBlockEntity.Nest.NO_FOOD, "Ohne Futter: " + heart.nest());
        IItemHandler pipe = heart.automation();
        for (int i = 0; i < 300; i++) {
            pipe.insertItem(0, ModContent.FOOD.toStack(8), false);
            heart.serverTick();
        }
        helper.assertTrue(FishItem.quality(items.getStackInSlot(HeartBlockEntity.NEST)) == 10
                && FishItem.quality(items.getStackInSlot(HeartBlockEntity.NEST + 1)) == 10, "Veredeln bleibt stecken");
        int pearls = items.getStackInSlot(HeartBlockEntity.PEARL).getCount();
        helper.assertTrue(pearls >= 18, "Perlen: " + pearls);
        items.setStackInSlot(HeartBlockEntity.NEST, ModContent.fish(Species.KIESELBEISSER, 1));
        heart.serverTick();
        helper.assertTrue(heart.nest() == HeartBlockEntity.Nest.TOO_WEAK, "Zu schwach: " + heart.nest());
        items.setStackInSlot(HeartBlockEntity.NEST, ModContent.fish(Species.KIESELBEISSER, 2));
        for (int i = 0; i < 100; i++) {
            heart.serverTick();
        }
        helper.assertTrue(heart.species(HeartBlockEntity.FRY) == Species.GREIFKRAKE && heart.nest() == HeartBlockEntity.Nest.FULL, "Kreuzung: " + heart.nest());
        helper.assertTrue(heart.discovered(Species.GREIFKRAKE), "Das Buch kennt die neue Art nicht");
        helper.assertTrue(pipe.extractItem(1, 1, false).is(ModContent.FISH.get(Species.GREIFKRAKE)), "Rohre bekommen keine Jungen");
        items.setStackInSlot(HeartBlockEntity.PEARL, ItemStack.EMPTY);
        items.setStackInSlot(HeartBlockEntity.RELEASE, ModContent.fish(Species.HIMMELSMANTA, 10));
        heart.releaseSlot();
        helper.assertTrue(items.getStackInSlot(HeartBlockEntity.RELEASE).isEmpty() && items.getStackInSlot(HeartBlockEntity.PEARL).getCount() == 10, "Freilassen");
        ReefConfig.BREEDING.set(1.0);
        done(helper);
    }

    @GameTest(template = "empty", batch = "e", timeoutTicks = 100)
    public static void coralsGrowAndDropPearls(GameTestHelper helper) {
        ReefConfig.CORALS.set(1000.0);
        ReefConfig.PEARLS.set(100.0);
        HeartBlockEntity heart = reef(helper, 1);
        for (Coral coral : Coral.values()) {
            helper.assertFalse(heart.items().isItemValid(HeartBlockEntity.CORAL, ModContent.CORALS.get(coral).toStack()) && coral != Coral.BLUE, "Falsche Farbe");
        }
        heart.items().setStackInSlot(HeartBlockEntity.CORAL + Coral.RED.ordinal(), ModContent.CORALS.get(Coral.RED).toStack());
        helper.runAfterDelay(90, () -> {
            ReefConfig.CORALS.set(1.0);
            ReefConfig.PEARLS.set(1.0);
            helper.assertTrue(CoralItem.level(heart.items().getStackInSlot(HeartBlockEntity.CORAL + Coral.RED.ordinal())) >= 3, "Die Koralle wächst nicht");
            done(helper);
        });
    }

    @GameTest(template = "empty", batch = "f", timeoutTicks = 100)
    public static void playerGetsAndLosesGifts(GameTestHelper helper) {
        HeartBlockEntity heart = reef(helper, 5);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(HEART.above(4))));
        double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        put(heart, Species.HERZQUALLE, 10);
        put(heart, Species.GREIFKRAKE, 10);
        put(heart, Species.KIESELBEISSER, 10);
        put(heart, Species.FEDERFLOSSER, 5);
        put(heart, Species.HIMMELSMANTA, 1);
        ReefEvents.refresh(player);
        helper.assertTrue(player.getMaxHealth() == 30, "Leben: " + player.getMaxHealth());
        helper.assertTrue(Math.abs(player.blockInteractionRange() - 8.5) < 0.01, "Reichweite: " + player.blockInteractionRange());
        helper.assertTrue(Math.abs(player.getAttributeValue(Attributes.BLOCK_BREAK_SPEED) - 2) < 0.01, "Abbautempo");
        helper.assertTrue(Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed * 1.2) < 0.001, "Lauftempo");
        helper.assertTrue(player.mayFly(), "Der Manta lässt nicht fliegen");
        helper.assertTrue(player.causeFallDamage(20, 1, helper.getLevel().damageSources().fall()) == false, "Der Sturz tut weh");
        player.setPos(player.position().add(0, 0, 5000));
        ReefEvents.refresh(player);
        helper.assertTrue(player.getMaxHealth() == 20 && !player.mayFly() && player.getAttributeValue(Attributes.MOVEMENT_SPEED) == speed, "Boni bleiben außerhalb");
        done(helper);
    }

    @GameTest(template = "empty", batch = "g", timeoutTicks = 100)
    public static void cropsMonstersAndOres(GameTestHelper helper) {
        HeartBlockEntity heart = reef(helper, 5);
        put(heart, Species.AEHRLING, 10);
        put(heart, Species.LATERNENFISCH, 10);
        put(heart, Species.GLUECKSKROETE, 10);
        put(heart, Species.LAPISBARSCH, 10);
        BlockPos field = HEART.above(12);
        helper.setBlock(field.below(), Blocks.FARMLAND);
        helper.setBlock(field, Blocks.WHEAT);
        CommonHooks.fireCropGrowPost(helper.getLevel(), helper.absolutePos(field), helper.getBlockState(field));
        int age = helper.getBlockState(field).getValue(CropBlock.AGE);
        helper.assertTrue(age == 2, "Weizen: " + age);
        var zombie = EntityType.ZOMBIE.create(helper.getLevel());
        zombie.setPos(Vec3.atCenterOf(helper.absolutePos(field)));
        EventHooks.finalizeMobSpawn(zombie, helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(zombie.blockPosition()), MobSpawnType.NATURAL, null);
        helper.assertTrue(zombie.isSpawnCancelled(), "Ein Monster ist entstanden");
        zombie.setSpawnCancelled(false);
        EventHooks.finalizeMobSpawn(zombie, helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(zombie.blockPosition()), MobSpawnType.SPAWN_EGG, null);
        helper.assertFalse(zombie.isSpawnCancelled(), "Spawn-Eier müssen gehen");
        helper.assertTrue(drops(helper, field, Items.IRON_PICKAXE) > 1.35, "Erz gibt zu wenig: " + drops(helper, field, Items.IRON_PICKAXE));
        done(helper);
    }

    /** Durchschnittliche Zahl der Kohlen aus einem Erz. */
    private static double drops(GameTestHelper helper, BlockPos pos, net.minecraft.world.item.Item tool) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos at = helper.absolutePos(pos);
        BlockState ore = Blocks.COAL_ORE.defaultBlockState();
        int count = 0;
        helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(at).inflate(4)).forEach(e -> e.discard());
        for (int i = 0; i < 200; i++) {
            Block.dropResources(ore, helper.getLevel(), at, null, player, new ItemStack(tool));
        }
        for (var e : helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(at).inflate(4))) {
            count += e.getItem().is(Items.COAL) ? e.getItem().getCount() : 0;
            e.discard();
        }
        return count / 200.0;
    }

    @GameTest(template = "empty", batch = "h", timeoutTicks = 100)
    public static void secondReefSleepsAndItemKeepsEverything(GameTestHelper helper) {
        HeartBlockEntity heart = reef(helper, 3);
        put(heart, Species.AEHRLING, 7);
        BlockPos other = HEART.above(12);
        helper.setBlock(other, ModContent.HEART.get());
        HeartBlockEntity second = helper.getBlockEntity(other);
        second.placed();
        helper.runAfterDelay(45, () -> {
            helper.assertTrue(second.asleep() != heart.asleep(), "Genau eines muss schlafen");
            helper.setBlock(other, Blocks.AIR);
            List<ItemStack> drops = Block.getDrops(helper.getBlockState(HEART), helper.getLevel(), helper.absolutePos(HEART), heart);
            helper.assertTrue(drops.size() == 1, "Ein Gegenstand: " + drops);
            HeartBlockEntity copy = new HeartBlockEntity(helper.absolutePos(other), ModContent.HEART.get().defaultBlockState());
            copy.loadCustomOnly(drops.getFirst().get(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA).copyTag(), helper.getLevel().registryAccess());
            helper.assertTrue(copy.tier() == 3 && copy.species(0) == Species.AEHRLING && FishItem.quality(copy.items().getStackInSlot(0)) == 7, "Das Riff ging verloren");
            done(helper);
        });
    }

    @GameTest(template = "empty", batch = "i", timeoutTicks = 100)
    public static void handUpgradesAndFills(GameTestHelper helper) {
        HeartBlockEntity heart = reef(helper, 1);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, ModContent.SHELLS.get(1).toStack());
        heart.useByHand(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(heart.tier() == 1 && !player.getMainHandItem().isEmpty(), "Stufe 3 darf nicht vor 2 gehen");
        player.setItemInHand(InteractionHand.MAIN_HAND, ModContent.SHELLS.get(0).toStack());
        heart.useByHand(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(heart.tier() == 2 && player.getMainHandItem().isEmpty(), "Die Muschel wirkt nicht");
        for (int quality : new int[] {2, 5}) {
            player.setItemInHand(InteractionHand.MAIN_HAND, ModContent.fish(Species.AEHRLING, quality));
            heart.useByHand(player, InteractionHand.MAIN_HAND);
        }
        helper.assertTrue(FishItem.quality(heart.items().getStackInSlot(0)) == 5 && heart.items().getStackInSlot(1).isEmpty(), "Der bessere Fisch muss tauschen");
        helper.assertTrue(player.getInventory().hasAnyMatching(s -> s.getItem() instanceof FishItem), "Der alte Fisch ist weg");
        done(helper);
    }

    // ---------------------------------------------------------------- Mit den anderen eigenen Mods

    /** Jede Anlage, die einen Bonus bekommen soll, muss den Eingriff wirklich enthalten. Ohne die anderen Mods gibt es nichts zu prüfen. */
    @GameTest(template = "empty", batch = "j", timeoutTicks = 100)
    public static void otherModsAreHooked(GameTestHelper helper) {
        for (String mod : List.of("miniplanet", "leviathan", "zeitriss", "sturmzucht", "klangkraftwerk", "vulkanzucht", "schwarzesloch", "beutegolem", "weltenbaum", "stadtimglas")) {
            if (ModList.get().isLoaded(mod)) {
                BuiltInRegistries.BLOCK_ENTITY_TYPE.entrySet().stream().filter(e -> e.getKey().location().getNamespace().equals(mod)).forEach(e -> {
                    BlockState state = BuiltInRegistries.BLOCK.stream().map(Block::defaultBlockState).filter(e.getValue()::isValid).findFirst().orElseThrow();
                    e.getValue().create(BlockPos.ZERO, state);
                });
            }
        }
        List<String> broken = Hooks.broken();
        helper.assertTrue(broken.isEmpty(), "Ohne Bonus: " + broken);
        done(helper);
    }

    /** Ein Laser am Planeten rechnet wirklich mit dem Erzwels: Der Verbrauch wird über eine echte Methode verglichen. */
    @GameTest(template = "empty", batch = "k", timeoutTicks = 100)
    public static void planetAndVolcanoFeelTheReef(GameTestHelper helper) throws ReflectiveOperationException {
        if (!ModList.get().isLoaded("miniplanet") || !ModList.get().isLoaded("klangkraftwerk")) {
            helper.succeed();
            return;
        }
        HeartBlockEntity heart = reef(helper, 5);
        BlockPos at = HEART.above(12);
        helper.setBlock(at, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("miniplanet:anchor")));
        BlockEntity anchor = helper.getBlockEntity(at);
        Method cost = anchor.getClass().getDeclaredMethod("energyCost", int.class);
        cost.setAccessible(true);
        int before = (int) cost.invoke(anchor, 10_000);
        put(heart, Species.SPARSEEPFERD, 10);
        int after = (int) cost.invoke(anchor, 10_000);
        helper.assertTrue(before == 10_000 && after == 6_666, "Verbrauch " + before + " -> " + after);
        helper.setBlock(at, Blocks.AIR);
        done(helper);
    }
}
