package io.github.stanis360.wetterwerkstatt.test;

import io.github.stanis360.wetterwerkstatt.ModContent;
import io.github.stanis360.wetterwerkstatt.Wetterwerkstatt;
import io.github.stanis360.wetterwerkstatt.block.CannonBlockEntity;
import io.github.stanis360.wetterwerkstatt.block.CatcherBlockEntity;
import io.github.stanis360.wetterwerkstatt.block.MixerBlockEntity;
import io.github.stanis360.wetterwerkstatt.block.TrayBlockEntity;
import io.github.stanis360.wetterwerkstatt.item.BottleItem;
import io.github.stanis360.wetterwerkstatt.logic.Weather;
import io.github.stanis360.wetterwerkstatt.logic.WeatherMath;
import io.github.stanis360.wetterwerkstatt.world.WeatherCell;
import io.github.stanis360.wetterwerkstatt.world.WeatherMap;
import io.github.stanis360.wetterwerkstatt.world.Weathers;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Wetterwerkstatt.ID)
@PrefixGameTestTemplate(false)
public final class WeatherGameTests {
    private static final BlockPos MID = new BlockPos(8, 2, 8);
    /** Klein genug, dass sich benachbarte Tests nicht ins Wetter kommen. */
    private static final int SMALL = 6;

    private WeatherGameTests() {}

    private static void floor(GameTestHelper helper, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(3, 1, 3, 13, 1, 13)) {
            helper.setBlock(pos, block);
        }
    }

    private static WeatherCell release(GameTestHelper helper, Weather weather, int grade) {
        return WeatherMap.of(helper.getLevel()).release(helper.getLevel(), helper.absolutePos(MID), weather, grade, SMALL, 2 * WeatherMath.MINUTE);
    }

    private static IItemHandler pipe(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), Direction.DOWN);
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        BlockPos at = helper.absolutePos(MID);
        player.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        return player;
    }

    private static void leave(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
    }

    private static int dropped(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(MID)).inflate(7)).stream()
                .map(ItemEntity::getItem).filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static void clearItems(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(MID)).inflate(7)).forEach(ItemEntity::discard);
    }

    // ---------------------------------------------------------------- Fangen

    @GameTest(template = "empty", skyAccess = true, timeoutTicks = 400)
    public static void catcherReadsTheFloor(GameTestHelper helper) {
        Block[] floors = {Blocks.GLOWSTONE, Blocks.WATER_CAULDRON, Blocks.WHITE_WOOL, Blocks.PACKED_ICE, Blocks.CAMPFIRE, Blocks.REDSTONE_BLOCK};
        for (int i = 0; i < floors.length; i++) {
            helper.setBlock(new BlockPos(3 + 2 * i, 1, 4), floors[i]);
            helper.setBlock(new BlockPos(3 + 2 * i, 2, 4), ModContent.CATCHER.get());
        }
        helper.setBlock(new BlockPos(5, 1, 10), Blocks.STONE);
        helper.setBlock(new BlockPos(5, 2, 10), ModContent.CATCHER.get());
        helper.setBlock(new BlockPos(9, 2, 10), ModContent.CATCHER.get());
        helper.setBlock(new BlockPos(9, 4, 10), Blocks.STONE);
        helper.runAfterDelay(60, () -> {
            for (int i = 0; i < floors.length; i++) {
                CatcherBlockEntity catcher = helper.getBlockEntity(new BlockPos(3 + 2 * i, 2, 4));
                helper.assertTrue(catcher.weather() == Weather.BASICS.get(i), floors[i] + " liefert " + catcher.weather());
                helper.assertTrue(catcher.status() == CatcherBlockEntity.Status.NO_BOTTLES, "Status ist " + catcher.status());
            }
            CatcherBlockEntity plain = helper.getBlockEntity(new BlockPos(5, 2, 10));
            helper.assertTrue(plain.weather() == Weather.SUN, "Am Tag wäre Sonne richtig, ist " + plain.weather());
            CatcherBlockEntity covered = helper.getBlockEntity(new BlockPos(9, 2, 10));
            helper.assertTrue(covered.status() == CatcherBlockEntity.Status.NO_SKY, "Unter einem Dach: " + covered.status());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", skyAccess = true, timeoutTicks = 700)
    public static void catcherFillsBottlesThroughPipes(GameTestHelper helper) {
        helper.setBlock(MID.below(), Blocks.PACKED_ICE);
        helper.setBlock(MID, ModContent.CATCHER.get());
        CatcherBlockEntity catcher = helper.getBlockEntity(MID);
        // Mit Sternenfahne und Schnee darüber: 8 mal 4, also rund 57 Ticks pro Flasche.
        CompoundTag tag = catcher.saveWithoutMetadata(helper.getLevel().registryAccess());
        tag.putInt("vane", 3);
        catcher.loadWithComponents(tag, helper.getLevel().registryAccess());
        release(helper, Weather.SNOW, 1);
        IItemHandler pipe = pipe(helper, MID);
        helper.assertTrue(!pipe.insertItem(0, new ItemStack(Items.DIRT), false).isEmpty(), "Erde gehört nicht in den Fänger");
        helper.assertTrue(pipe.insertItem(0, new ItemStack(Items.GLASS_BOTTLE, 3), false).isEmpty(), "Glasflaschen passen nicht hinein");
        helper.assertTrue(pipe.extractItem(0, 64, true).isEmpty(), "Rohre dürfen leere Flaschen nicht wieder herausziehen");
        helper.runAfterDelay(300, () -> {
            int full = 0;
            for (int slot = 1; slot < pipe.getSlots(); slot++) {
                ItemStack out = pipe.extractItem(slot, 64, false);
                helper.assertTrue(out.isEmpty() || BottleItem.weather(out) == Weather.SNOW, "Falsche Flasche: " + out);
                full += out.getCount();
            }
            helper.assertTrue(full == 3 && catcher.glass().isEmpty(), "Es kamen " + full + " Flaschen");
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- Mischen

    @GameTest(template = "empty", timeoutTicks = 700)
    public static void mixerMixesAndStrengthens(GameTestHelper helper) {
        BlockPos[] at = {new BlockPos(4, 2, 4), new BlockPos(7, 2, 4), new BlockPos(10, 2, 4), new BlockPos(4, 2, 8)};
        for (BlockPos pos : at) {
            helper.setBlock(pos, ModContent.MIXER.get());
        }
        fill(helper, at[0], BottleItem.stack(Weather.SUN, 1), BottleItem.stack(Weather.RAIN, 2), Items.AMETHYST_SHARD);
        fill(helper, at[1], BottleItem.stack(Weather.RAINBOW, 1), BottleItem.stack(Weather.MONSOON, 1), Items.DIAMOND);
        fill(helper, at[2], BottleItem.stack(Weather.FOG, 1).copyWithCount(2), ItemStack.EMPTY, Items.GLOWSTONE_DUST);
        fill(helper, at[3], BottleItem.stack(Weather.SUN, 1), BottleItem.stack(Weather.SNOW, 1), Items.AMETHYST_SHARD);
        MixerBlockEntity clash = helper.getBlockEntity(at[3]);
        helper.assertTrue(clash.status() == MixerBlockEntity.Status.CLASH, "Sonne und Schnee dürfen sich nicht vertragen");
        helper.runAfterDelay(420, () -> {
            result(helper, at[0], Weather.RAINBOW, 1);
            result(helper, at[1], Weather.GOLD, 1);
            result(helper, at[2], Weather.FOG, 2);
            helper.assertTrue(clash.items().getStackInSlot(0).getCount() == 1, "Ein Fehlversuch darf nichts verbrauchen");
            helper.succeed();
        });
    }

    private static void fill(GameTestHelper helper, BlockPos pos, ItemStack first, ItemStack second, Item stir) {
        MixerBlockEntity mixer = helper.getBlockEntity(pos);
        mixer.items().setStackInSlot(MixerBlockEntity.FIRST, first);
        mixer.items().setStackInSlot(MixerBlockEntity.SECOND, second);
        mixer.items().setStackInSlot(MixerBlockEntity.STIR, new ItemStack(stir));
    }

    private static void result(GameTestHelper helper, BlockPos pos, Weather weather, int grade) {
        IItemHandler pipe = pipe(helper, pos);
        ItemStack out = pipe.extractItem(MixerBlockEntity.RESULT, 64, false);
        helper.assertTrue(BottleItem.weather(out) == weather && BottleItem.grade(out) == grade && out.getCount() == 1, "Erwartet " + weather + " " + grade + ", ist " + out);
        helper.assertTrue(pipe.extractItem(MixerBlockEntity.GLASS, 64, false).getCount() == 1, "Eine Glasflasche muss übrig bleiben");
        for (int slot = 0; slot < MixerBlockEntity.RESULT; slot++) {
            helper.assertTrue(pipe.getStackInSlot(slot).isEmpty(), "Platz " + slot + " ist nicht leer");
        }
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void pipesNeverClogTheMixer(GameTestHelper helper) {
        helper.setBlock(MID, ModContent.MIXER.get());
        IItemHandler pipe = pipe(helper, MID);
        // Zwei Sorten in einem Rohr, immer vier von einer Sorte hintereinander.
        for (int i = 0; i < 8; i++) {
            ItemStack rest = ItemHandlerHelper.insertItem(pipe, BottleItem.stack(i < 4 ? Weather.WIND : Weather.SNOW, 1), false);
            helper.assertTrue(rest.isEmpty(), "Flasche " + i + " passt nicht");
        }
        helper.assertTrue(!ItemHandlerHelper.insertItem(pipe, BottleItem.stack(Weather.SUN, 1), false).isEmpty(), "Sonne hätte den Kessel verstopft");
        ItemHandlerHelper.insertItem(pipe, new ItemStack(Items.AMETHYST_SHARD, 8), false);
        helper.runAfterDelay(4 * WeatherMath.mixTicks(2) + 20, () -> {
            ItemStack out = pipe.getStackInSlot(MixerBlockEntity.RESULT);
            helper.assertTrue(BottleItem.weather(out) == Weather.BLIZZARD && out.getCount() == 4, "Ergebnis: " + out);
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- Freilassen

    @GameTest(template = "empty")
    public static void sameWeatherLastsLongerAndOthersReplace(GameTestHelper helper) {
        WeatherMap map = WeatherMap.of(helper.getLevel());
        BlockPos pos = helper.absolutePos(MID);
        long now = helper.getLevel().getGameTime();
        WeatherCell cell = release(helper, Weather.FOG, 1);
        int once = cell.left(now);
        for (int i = 0; i < 5; i++) {
            cell = release(helper, Weather.FOG, 1);
        }
        helper.assertTrue(cell.left(now) == WeatherMath.MAX_STACKED * once, "Dauer ist " + cell.left(now));
        WeatherCell stronger = release(helper, Weather.FOG, 2);
        helper.assertTrue(stronger.left(now) == once && !map.cells().contains(cell), "Stärkeres Wetter löst das schwache ab");
        WeatherCell sun = release(helper, Weather.SUN, 1);
        helper.assertTrue(sun.equals(Weathers.at(helper.getLevel(), pos)) && !map.cells().contains(stronger), "Es darf nur ein Wetter geben");
        helper.assertTrue(Weathers.at(helper.getLevel(), pos.east(SMALL + 2)) != sun, "Das Wetter reicht zu weit");
        CompoundTag saved = map.save(new CompoundTag(), helper.getLevel().registryAccess());
        helper.assertTrue(saved.toString().contains("\"sun\""), "Wetter wird nicht gespeichert");
        map.end(sun);
        helper.assertTrue(!sun.equals(Weathers.at(helper.getLevel(), pos)), "Beendetes Wetter wirkt noch");
        helper.succeed();
    }

    @GameTest(template = "empty", skyAccess = true, timeoutTicks = 500, batch = "cannon")
    public static void cannonFollowsItsProgram(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        helper.setBlock(MID, ModContent.CANNON.get());
        CannonBlockEntity cannon = helper.getBlockEntity(MID);
        IItemHandler pipe = pipe(helper, MID);
        cannon.items().setStackInSlot(0, BottleItem.stack(Weather.RAIN, 1));
        cannon.items().setStackInSlot(3, BottleItem.stack(Weather.SUN, 1));
        cannon.items().setStackInSlot(CannonBlockEntity.RANGE, new ItemStack(ModContent.RANGE_UPGRADE.get(), 2));
        helper.assertTrue(cannon.maxRadius() == WeatherMath.cannonRadius(2), "Reichweite ist " + cannon.maxRadius());
        cannon.changeRadius(-100);
        helper.assertTrue(cannon.radius() == WeatherMath.MIN_RADIUS, "Kleinster Umkreis ist " + cannon.radius());
        // Ein Hebel an der Kanone hält das Programm an.
        helper.setBlock(MID.west(), Blocks.REDSTONE_BLOCK);
        cannon.toggleAutomatic();
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(cannon.current() == null && cannon.status() == CannonBlockEntity.Status.PAUSED, "Redstone hält nicht an: " + cannon.status());
            helper.setBlock(MID.west(), Blocks.AIR);
        });
        helper.runAfterDelay(140, () -> {
            helper.assertTrue(cannon.current() != null && cannon.current().weather() == Weather.RAIN, "Zuerst kommt Regen: " + cannon.current());
            helper.assertTrue(!pipe.insertItem(0, BottleItem.stack(Weather.SUN, 1), true).isEmpty(), "Der leere Platz ist für Regen reserviert");
            helper.assertTrue(pipe.insertItem(0, BottleItem.stack(Weather.RAIN, 1), false).isEmpty(), "Regen muss nachgefüllt werden können");
            WeatherMap.of(helper.getLevel()).end(cannon.current());
        });
        helper.runAfterDelay(240, () -> {
            helper.assertTrue(cannon.current() != null && cannon.current().weather() == Weather.SUN, "Danach kommt Sonne: " + cannon.current());
            helper.assertTrue(cannon.current().radius() == WeatherMath.MIN_RADIUS, "Umkreis ist " + cannon.current().radius());
            cannon.stopWeather();
            helper.assertTrue(cannon.current() == null && !cannon.automatic(), "Beenden wirkt nicht");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", skyAccess = true, batch = "throw")
    public static void thrownBottleReleasesWeather(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        ServerPlayer player = player(helper);
        player.setXRot(90);
        ItemStack bottles = BottleItem.stack(Weather.WIND, 3).copyWithCount(2);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, bottles);
        bottles.use(helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND);
        helper.assertTrue(bottles.getCount() == 1, "Es muss genau eine Flasche fehlen");
        helper.runAfterDelay(60, () -> {
            WeatherCell cell = Weathers.at(helper.getLevel(), helper.absolutePos(MID));
            leave(helper, player);
            helper.assertTrue(cell != null && cell.weather() == Weather.WIND && cell.grade() == 3 && cell.radius() == WeatherMath.HAND_RADIUS, "Wetter: " + cell);
            helper.assertTrue(player.hasEffect(MobEffects.MOVEMENT_SPEED) && player.hasEffect(MobEffects.JUMP), "Rückenwind wirkt nicht");
            WeatherMap.of(helper.getLevel()).end(cell);
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- Wirkungen

    private static void field(GameTestHelper helper, int age) {
        for (BlockPos pos : BlockPos.betweenClosed(5, 1, 5, 11, 1, 11)) {
            helper.setBlock(pos, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
            helper.setBlock(pos.above(), ((CropBlock) Blocks.WHEAT).getStateForAge(age));
        }
    }

    private static int growth(GameTestHelper helper) {
        int sum = 0;
        for (BlockPos pos : BlockPos.betweenClosed(5, 2, 5, 11, 2, 11)) {
            var state = helper.getBlockState(pos);
            sum += state.getBlock() instanceof CropBlock crop ? crop.getAge(state) : 0;
        }
        return sum;
    }

    @GameTest(template = "empty", skyAccess = true, timeoutTicks = 900)
    public static void rainMakesCropsGrow(GameTestHelper helper) {
        field(helper, 0);
        release(helper, Weather.GOLD, 3);
        helper.runAfterDelay(20, () -> helper.assertTrue(helper.getLevel().isRainingAt(helper.absolutePos(MID).above(3)), "Es gilt nicht als echter Regen"));
        // Ohne Regen kommen in 600 Ticks im Schnitt drei Stufen zusammen, mit dem stärksten Regen rund dreißig.
        helper.runAfterDelay(600, () -> {
            helper.assertTrue(growth(helper) > 12, "Wuchs: " + growth(helper));
            helper.succeed();
        });
    }

    @GameTest(template = "empty", skyAccess = true, timeoutTicks = 900)
    public static void monsoonHarvestsAndReplants(GameTestHelper helper) {
        field(helper, 7);
        release(helper, Weather.MONSOON, 3);
        helper.runAfterDelay(400, () -> {
            helper.assertTrue(dropped(helper, Items.WHEAT) > 5, "Geerntet: " + dropped(helper, Items.WHEAT));
            for (BlockPos pos : BlockPos.betweenClosed(5, 2, 5, 11, 2, 11)) {
                helper.assertBlockPresent(Blocks.WHEAT, pos);
            }
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void sunSpeedsUpFurnaces(GameTestHelper helper) {
        BlockPos outside = new BlockPos(1, 2, 1);
        for (BlockPos pos : List.of(MID, outside)) {
            helper.setBlock(pos, Blocks.FURNACE);
            FurnaceBlockEntity furnace = helper.getBlockEntity(pos);
            furnace.setItem(0, new ItemStack(Items.RAW_IRON, 64));
            furnace.setItem(1, new ItemStack(Items.COAL, 64));
        }
        // Stärke III und Meisterwetter: 1 + 1,5 = zweieinhalbmal so schnell.
        WeatherCell cell = release(helper, Weather.GOLD, 3);
        helper.runAfterDelay(410, () -> {
            int warm = helper.<FurnaceBlockEntity>getBlockEntity(MID).getItem(2).getCount();
            int cold = helper.<FurnaceBlockEntity>getBlockEntity(outside).getItem(2).getCount();
            helper.assertTrue(cold == 2 && warm >= 4 && warm <= 5, "Mit Sonne " + warm + ", ohne " + cold);
            helper.assertTrue(WeatherMap.of(helper.getLevel()).machines(cell) == 1, "Gezählte Anlagen stimmen nicht");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void sunHelpsBabiesAndBlizzardHurtsMonsters(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        Cow calf = helper.spawnWithNoFreeWill(EntityType.COW, MID);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, MID.east());
        calf.setAge(-24000);
        release(helper, Weather.SUN, 3);
        helper.runAfterDelay(65, () -> {
            helper.assertTrue(calf.getAge() > -24000 + 65 + 100, "Alter: " + calf.getAge());
            helper.assertTrue(husk.getHealth() == husk.getMaxHealth(), "Sonne darf Monstern nichts tun");
            release(helper, Weather.BLIZZARD, 3);
        });
        helper.runAfterDelay(130, () -> {
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth() - 4, "Leben: " + husk.getHealth());
            helper.assertTrue(calf.getHealth() == calf.getMaxHealth(), "Tiere dürfen keinen Schaden nehmen");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", skyAccess = true, timeoutTicks = 500, batch = "player")
    public static void weatherHelpsThePlayer(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        ServerPlayer player = player(helper);
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        pick.setDamageValue(500);
        player.getInventory().setItem(4, pick);
        player.getFoodData().setFoodLevel(10);
        release(helper, Weather.GOLD, 3);
        helper.runAfterDelay(210, () -> {
            helper.assertTrue(pick.getDamageValue() < 460, "Schaden: " + pick.getDamageValue());
            helper.assertTrue(player.getFoodData().getFoodLevel() > 10, "Hunger: " + player.getFoodData().getFoodLevel());
            // Weich fallen
            float health = player.getHealth();
            player.causeFallDamage(20, 1, player.damageSources().fall());
            helper.assertTrue(player.getHealth() == health, "Der Sturz tut trotz Wind weh");
            helper.assertTrue(player.totalExperience == 0, "Goldregen gibt keine Erfahrung");
            release(helper, Weather.AURORA, 3);
        });
        helper.runAfterDelay(320, () -> {
            leave(helper, player);
            helper.assertTrue(player.totalExperience >= 9, "Erfahrung: " + player.totalExperience);
            helper.assertTrue(player.hasEffect(MobEffects.NIGHT_VISION), "Kein Nachtsehen");
            WeatherMap.of(helper.getLevel()).end(Weathers.at(helper.getLevel(), helper.absolutePos(MID)));
            helper.succeed();
        });
    }

    @GameTest(template = "empty", skyAccess = true, timeoutTicks = 200, batch = "drops")
    public static void rainbowDoublesAndHeatSmelts(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        ServerPlayer player = player(helper);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        release(helper, Weather.RAINBOW, 3);
        mine(helper, player, Blocks.IRON_ORE);
        helper.assertTrue(dropped(helper, Items.RAW_IRON) == 2, "Regenbogen III: " + dropped(helper, Items.RAW_IRON));
        clearItems(helper);
        mine(helper, player, Blocks.STONE);
        helper.assertTrue(dropped(helper, Items.COBBLESTONE) == 1, "Nur Erz und Felder werden verdoppelt");
        clearItems(helper);
        release(helper, Weather.EMBER, 1);
        mine(helper, player, Blocks.IRON_ORE);
        helper.assertTrue(dropped(helper, Items.IRON_INGOT) == 1 && dropped(helper, Items.RAW_IRON) == 0, "Gluthitze schmilzt nicht");
        clearItems(helper);
        leave(helper, player);
        WeatherMap.of(helper.getLevel()).end(Weathers.at(helper.getLevel(), helper.absolutePos(MID)));
        helper.succeed();
    }

    private static void mine(GameTestHelper helper, ServerPlayer player, Block block) {
        BlockPos pos = MID.offset(2, 0, 0);
        helper.setBlock(pos, block);
        helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(pos)), "Abbauen geht nicht");
    }

    // ---------------------------------------------------------------- Wetterschale

    @GameTest(template = "empty", skyAccess = true, timeoutTicks = 500)
    public static void trayWeathersOnlyInTheRightWeather(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        helper.setBlock(MID, ModContent.TRAY.get());
        TrayBlockEntity tray = helper.getBlockEntity(MID);
        IItemHandler pipe = pipe(helper, MID);
        release(helper, Weather.FOG, 1);
        helper.assertTrue(!ItemHandlerHelper.insertItem(pipe, new ItemStack(Items.STICK), false).isEmpty(), "Stöcke verwandeln sich nicht");
        helper.assertTrue(ItemHandlerHelper.insertItem(pipe, new ItemStack(Items.RED_CONCRETE_POWDER, 4), false).isEmpty(), "Beton passt nicht hinein");
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(tray.output(0).isEmpty(), "Im Nebel darf Beton nicht hart werden");
            release(helper, Weather.RAIN, 3);
        });
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(tray.output(0).is(Items.RED_CONCRETE) && tray.output(0).getCount() == 4 && tray.input(0).isEmpty(), "Ergebnis: " + tray.output(0));
            helper.assertTrue(pipe.extractItem(TrayBlockEntity.INPUTS, 64, false).getCount() == 4, "Rohre bekommen das Ergebnis nicht");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", skyAccess = true, timeoutTicks = 500)
    public static void meteorsLandInTheTray(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        helper.setBlock(MID, ModContent.TRAY.get());
        TrayBlockEntity tray = helper.getBlockEntity(MID);
        release(helper, Weather.METEOR, 3);
        helper.runAfterDelay(300, () -> {
            int items = 0;
            for (int slot = 0; slot < TrayBlockEntity.OUTPUTS; slot++) {
                items += tray.output(slot).getCount();
            }
            helper.assertTrue(items >= 2, "In der Schale: " + items);
            helper.assertBlockPresent(Blocks.STONE, MID.below().east());
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- Speichern

    @GameTest(template = "empty")
    public static void everythingSurvivesSavingAndBreaking(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        helper.setBlock(MID, ModContent.CANNON.get());
        CannonBlockEntity cannon = helper.getBlockEntity(MID);
        cannon.items().setStackInSlot(2, BottleItem.stack(Weather.SOLAR, 3).copyWithCount(5));
        cannon.items().setStackInSlot(4, BottleItem.stack(Weather.FOG, 1));
        cannon.items().setStackInSlot(4, ItemStack.EMPTY);
        cannon.toggleAutomatic();
        BlockEntity copy = BlockEntity.loadStatic(cannon.getBlockPos(), cannon.getBlockState(), cannon.saveWithFullMetadata(registries), registries);
        helper.assertTrue(copy instanceof CannonBlockEntity loaded && loaded.automatic() && loaded.items().getStackInSlot(2).getCount() == 5
                && BottleItem.grade(loaded.items().getStackInSlot(2)) == 3 && BottleItem.weather(loaded.planned(4)) == Weather.FOG, "Die Kanone vergisst etwas");
        helper.destroyBlock(MID);
        Item solar = ModContent.BOTTLES.get(Weather.SOLAR).get();
        helper.assertTrue(dropped(helper, solar) == 5, "Beim Abbauen gehen Flaschen verloren: " + dropped(helper, solar));
        clearItems(helper);
        helper.succeed();
    }

    /** Fehlt in einem Rezept oder Tag etwas, fällt das hier auf und nicht erst beim Spielen. */
    @GameTest(template = "empty")
    public static void everyDataFileLoads(GameTestHelper helper) {
        var level = helper.getLevel();
        long crafting = level.getRecipeManager().getRecipeIds().filter(id -> id.getNamespace().equals(Wetterwerkstatt.ID)).count();
        int weathering = level.getRecipeManager().getAllRecipesFor(ModContent.WEATHERING.get()).size();
        helper.assertTrue(weathering >= 51, "Verwandlungen: " + weathering);
        helper.assertTrue(crafting - weathering == 11, "Baurezepte: " + (crafting - weathering));
        long advancements = level.getServer().getAdvancements().getAllAdvancements().stream().filter(a -> a.id().getNamespace().equals(Wetterwerkstatt.ID) && a.value().display().isPresent()).count();
        helper.assertTrue(advancements == 13, "Fortschritte: " + advancements);
        helper.assertTrue(Blocks.FURNACE.defaultBlockState().is(ModContent.LIKES.get(Weather.SUN)), "Der Ofen mag keine Sonne");
        helper.assertTrue(Blocks.WHEAT.defaultBlockState().is(ModContent.GROWS), "Weizen wächst nicht");
        helper.succeed();
    }
}
