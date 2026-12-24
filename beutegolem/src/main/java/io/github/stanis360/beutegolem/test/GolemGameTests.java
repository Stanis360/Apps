package io.github.stanis360.beutegolem.test;

import io.github.stanis360.beutegolem.Beutegolem;
import io.github.stanis360.beutegolem.ModContent;
import io.github.stanis360.beutegolem.block.GateBlockEntity;
import io.github.stanis360.beutegolem.block.GearStats;
import io.github.stanis360.beutegolem.data.Area;
import io.github.stanis360.beutegolem.entity.GolemEntity;
import io.github.stanis360.beutegolem.item.Rune;
import io.github.stanis360.beutegolem.logic.GolemMath;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Beutegolem.ID)
@PrefixGameTestTemplate(false)
public final class GolemGameTests {
    private static final BlockPos GATE = new BlockPos(8, 2, 8);
    private static final Item[] IRON = {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS, Items.IRON_SWORD, Items.SHIELD};
    private static final Item[] NETHERITE = {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS,
            Items.NETHERITE_SWORD, Items.SHIELD};

    private GolemGameTests() {}

    private static GateBlockEntity place(GameTestHelper helper, Item... gear) {
        for (BlockPos pos : BlockPos.betweenClosed(3, 1, 3, 13, 1, 13)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        helper.setBlock(GATE, ModContent.GATE.get());
        GateBlockEntity gate = helper.getBlockEntity(GATE);
        gate.awaken();
        for (int i = 0; i < gear.length; i++) {
            gate.items().setStackInSlot(i, new ItemStack(gear[i]));
        }
        gate.setHealth(gate.stats().health());
        return gate;
    }

    private static int area(GateBlockEntity gate, String name) {
        List<Area.Active> areas = gate.areas();
        for (int i = 0; i < areas.size(); i++) {
            if (areas.get(i).id().equals(Beutegolem.id(name))) {
                return i;
            }
        }
        throw new IllegalStateException("Gebiet fehlt: " + name);
    }

    /** Lässt eine ganze Reise auf einmal ablaufen. */
    private static void travel(GameTestHelper helper, GateBlockEntity gate) {
        helper.assertTrue(gate.start(), "Der Golem zieht nicht los");
        int trips = gate.trips();
        for (int i = 0; i < 40_000 && gate.trips() == trips; i++) {
            gate.serverTick();
        }
        helper.assertTrue(gate.trips() == trips + 1 && gate.phase() == GateBlockEntity.Phase.HOME, "Der Golem kommt nicht zurück");
    }

    private static long count(GateBlockEntity gate) {
        return gate.loot().entries().stream().mapToLong(e -> e.count()).sum();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void coreAwakensGolemAndHandEquipsIt(GameTestHelper helper) {
        helper.setBlock(GATE.below(), Blocks.STONE);
        helper.setBlock(GATE, ModContent.GATE.get());
        GateBlockEntity gate = helper.getBlockEntity(GATE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        helper.assertFalse(gate.useByHand(player, InteractionHand.MAIN_HAND), "Ohne Golem darf das Tor kein Schwert nehmen");
        player.setItemInHand(InteractionHand.MAIN_HAND, ModContent.CORE.toStack());
        helper.assertTrue(gate.useByHand(player, InteractionHand.MAIN_HAND) && player.getMainHandItem().isEmpty(), "Der Kern wirkt nicht");
        for (Item item : new Item[] {Items.IRON_SWORD, Items.IRON_HELMET, Items.SHIELD, Items.COBBLESTONE}) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
            helper.assertTrue(gate.useByHand(player, InteractionHand.MAIN_HAND) && player.getMainHandItem().isEmpty(), item + " passt nicht");
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        gate.useByHand(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(gate.items().getStackInSlot(GateBlockEntity.WEAPON).is(Items.DIAMOND_SWORD), "Das bessere Schwert wird nicht getauscht");
        helper.assertTrue(player.getInventory().contains(new ItemStack(Items.IRON_SWORD)), "Das alte Schwert ist weg");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT));
        helper.assertFalse(gate.useByHand(player, InteractionHand.MAIN_HAND), "Erde darf nicht hineingehen");
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(gate.golem() != null && gate.golem().getMainHandItem().is(Items.DIAMOND_SWORD), "Der sichtbare Golem trägt das Schwert nicht");
            helper.succeed();
        });
    }

    /** Die erste Reise muss auch ganz ohne Ausrüstung gelingen. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void nakedGolemManagesTheMeadow(GameTestHelper helper) {
        GateBlockEntity gate = place(helper);
        travel(helper, gate);
        helper.assertFalse(gate.fallen(), "Ohne Ausrüstung schafft er nicht einmal die Weide");
        helper.assertTrue(gate.totalKills() == GolemMath.FIGHTS, "Kämpfe: " + gate.totalKills());
        helper.assertTrue(count(gate) >= 9, "Beute: " + count(gate));
        helper.assertTrue(gate.experience() > 0 && gate.clearedStage(gate.areas().getFirst()) == 1, "Fortschritt fehlt");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void ironGolemBringsMobLoot(GameTestHelper helper) {
        GateBlockEntity gate = place(helper, IRON);
        gate.setCleared(Beutegolem.id("meadow"), 1);
        gate.choose(area(gate, "night"));
        for (int i = 0; i < 6; i++) {
            gate.setHealth(1000);
            travel(helper, gate);
            helper.assertFalse(gate.fallen(), "Mit Eisen muss er die Nacht schaffen");
        }
        helper.assertTrue(gate.loot().find(new ItemStack(Items.ROTTEN_FLESH)) != null && gate.loot().find(new ItemStack(Items.BONE)) != null, "Es fehlen Mob-Drops");
        helper.assertTrue(gate.items().getStackInSlot(GateBlockEntity.WEAPON).isDamaged(), "Das Schwert nutzt sich nicht ab");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void fallingKeepsGearAndHalfTheLoot(GameTestHelper helper) {
        GateBlockEntity gate = place(helper, IRON);
        for (Area.Active area : gate.areas()) {
            gate.setCleared(area.id(), GolemMath.MAX_STAGE);
        }
        gate.choose(area(gate, "ancient_city"));
        gate.changeStage(5);
        helper.assertTrue(gate.outlook(helper.getLevel(), gate.chosenArea()) == GolemMath.Outlook.DEADLY, "Die Aussicht muss warnen");
        travel(helper, gate);
        helper.assertTrue(gate.fallen(), "Mit Eisen darf er Stufe 6 der Antiken Stadt nicht schaffen");
        for (int i = 0; i < IRON.length; i++) {
            helper.assertTrue(gate.items().getStackInSlot(i).is(IRON[i]), "Ausrüstung verloren: " + IRON[i]);
        }
        helper.assertTrue(gate.bag().entries().isEmpty(), "Die Tasche muss leer sein");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void enchantmentsRunesAndWearCount(GameTestHelper helper) {
        GateBlockEntity gate = place(helper, NETHERITE);
        var enchantments = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        GearStats plain = gate.stats();
        helper.assertTrue(plain.armor() == 20 && plain.toughness() == 12 && Math.abs(plain.speed() - 1.6) < 0.01, "Werte: " + plain);
        helper.assertTrue(plain.damage() == GolemMath.baseDamage(1) + 7, "Schaden: " + plain.damage());
        helper.assertTrue(plain.shield() && plain.safeFrom().contains(Area.Hazard.HEAT) && !plain.safeFrom().contains(Area.Hazard.VOID), "Schutz: " + plain);
        ItemStack boots = new ItemStack(Items.NETHERITE_BOOTS);
        boots.enchant(enchantments.getOrThrow(Enchantments.FEATHER_FALLING), 1);
        gate.items().setStackInSlot(3, boots);
        helper.assertTrue(gate.stats().safeFrom().contains(Area.Hazard.VOID), "Federfall schützt nicht vor der Leere");
        ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
        sword.setDamageValue(sword.getMaxDamage() - 1);
        gate.items().setStackInSlot(GateBlockEntity.WEAPON, sword);
        helper.assertTrue(gate.stats().damage() == GolemMath.baseDamage(1), "Ein abgenutztes Schwert darf nicht mehr wirken");
        helper.assertTrue(gate.items().insertItem(GateBlockEntity.FIRST_RUNE, ModContent.RUNES.get(Rune.WRATH).toStack(8), false).getCount() == 3, "Höchstens fünf Runen");
        helper.assertTrue(gate.rune(Rune.WRATH) == 5 && gate.stats().strength() > 1.59, "Die Rune wirkt nicht");
        helper.assertFalse(gate.items().isItemValid(GateBlockEntity.FIRST_RUNE + 1, ModContent.RUNES.get(Rune.LUCK).toStack()), "Der zweite Platz ist noch zu");
        gate.setExperience(GolemMath.experienceFor(10));
        helper.assertTrue(gate.items().isItemValid(GateBlockEntity.FIRST_RUNE + 1, ModContent.RUNES.get(Rune.LUCK).toStack()), "Der zweite Platz muss offen sein");
        helper.assertFalse(gate.items().isItemValid(GateBlockEntity.FIRST_RUNE + 1, ModContent.RUNES.get(Rune.WRATH).toStack()), "Eine Rune darf nicht doppelt hinein");
        gate.items().setStackInSlot(GateBlockEntity.OFFHAND, new ItemStack(Items.LANTERN));
        helper.assertTrue(gate.stats().safeFrom().contains(Area.Hazard.DARK), "Die Laterne hilft nicht");
        helper.succeed();
    }

    /** Jedes Gebiet muss sich laden lassen, jeder Mob und jeder Fund muss echt sein. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void allAreasAreComplete(GameTestHelper helper) {
        GateBlockEntity gate = place(helper, NETHERITE);
        helper.assertTrue(gate.areas().size() == 15, "Gebiete: " + gate.areas().size());
        int reachable = 0;
        for (Area.Active area : gate.areas()) {
            helper.assertTrue(area.mobs().size() == area.area().mobs().size() && area.finds().size() == area.area().finds().size(), "Unbekanntes in " + area.id());
            gate.outlook(helper.getLevel(), area);
            for (Area.Find find : area.finds()) {
                helper.assertFalse(find.stack().isEmpty(), "Fund fehlt: " + find);
            }
        }
        // Der Reihe nach aufschließen, bis nichts mehr dazukommt.
        for (int round = 0; round < 15; round++) {
            for (Area.Active area : gate.areas()) {
                if (gate.unlocked(area) && gate.clearedStage(area) == 0) {
                    gate.setCleared(area.id(), 3);
                    reachable++;
                }
            }
        }
        helper.assertTrue(reachable == 15, "Erreichbar: " + reachable);
        helper.succeed();
    }

    /** Ein Golem im Vollausbau schafft jedes Gebiet auf der höchsten Stufe. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void strongestGolemBeatsEverything(GameTestHelper helper) {
        GateBlockEntity gate = place(helper, NETHERITE);
        maximum(helper, gate);
        for (Area.Active area : gate.areas()) {
            gate.setCleared(area.id(), GolemMath.MAX_STAGE);
        }
        for (int i = 0; i < 15; i++) {
            gate.choose(i);
            gate.changeStage(GolemMath.MAX_STAGE);
            gate.setHealth(100_000);
            GolemMath.Outlook outlook = gate.outlook(helper.getLevel(), gate.chosenArea());
            travel(helper, gate);
            helper.assertFalse(gate.fallen(), gate.chosenArea().id() + " ist auch im Vollausbau nicht zu schaffen, Aussicht " + outlook);
        }
        helper.succeed();
    }

    private static void maximum(GameTestHelper helper, GateBlockEntity gate) {
        var enchantments = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        gate.setExperience(GolemMath.experienceFor(GolemMath.MAX_LEVEL));
        for (int i = 0; i < 4; i++) {
            ItemStack armor = new ItemStack(NETHERITE[i]);
            armor.enchant(enchantments.getOrThrow(Enchantments.PROTECTION), 4);
            armor.enchant(enchantments.getOrThrow(Enchantments.UNBREAKING), 3);
            gate.items().setStackInSlot(i, armor);
        }
        ItemStack sword = ModContent.VOID_BREAKER.toStack();
        sword.enchant(enchantments.getOrThrow(Enchantments.SHARPNESS), 5);
        sword.enchant(enchantments.getOrThrow(Enchantments.LOOTING), 3);
        gate.items().setStackInSlot(GateBlockEntity.WEAPON, sword);
        gate.items().setStackInSlot(GateBlockEntity.BODY, ModContent.BODIES.getLast().toStack());
        Rune[] runes = {Rune.WRATH, Rune.WARD, Rune.LEECH, Rune.BULWARK};
        for (int i = 0; i < runes.length; i++) {
            gate.items().setStackInSlot(GateBlockEntity.FIRST_RUNE + i, ModContent.RUNES.get(runes[i]).toStack(5));
        }
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void suppliesPatchGolemAndGear(GameTestHelper helper) {
        GateBlockEntity gate = place(helper, IRON);
        IItemHandler top = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(GATE), Direction.UP);
        helper.assertTrue(top.insertItem(0, new ItemStack(Items.IRON_INGOT, 10), false).isEmpty(), "Eisen muss von oben hineingehen");
        helper.assertTrue(top.insertItem(1, new ItemStack(Items.DIRT), false).getCount() == 1, "Erde darf nicht hineingehen");
        ItemStack sword = gate.items().getStackInSlot(GateBlockEntity.WEAPON);
        sword.setDamageValue(sword.getMaxDamage() - 1);
        gate.setHealth(1);
        for (int i = 0; i < 200; i++) {
            gate.serverTick();
        }
        helper.assertTrue(sword.getDamageValue() < sword.getMaxDamage() * 0.3, "Das Schwert ist nicht repariert: " + sword.getDamageValue());
        helper.assertTrue(gate.health() > 30, "Der Golem ist nicht geflickt: " + gate.health());
        helper.assertTrue(gate.stats().damage() > 7, "Das reparierte Schwert wirkt nicht");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void lootGoesIntoChestAndPipes(GameTestHelper helper) {
        GateBlockEntity gate = place(helper);
        gate.toggleAutoOutput();
        travel(helper, gate);
        IItemHandler side = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(GATE), Direction.DOWN);
        helper.assertTrue(!side.extractItem(0, 1, false).isEmpty(), "Ein Rohr muss Beute ziehen können");
        long before = count(gate);
        helper.setBlock(GATE.east(), Blocks.CHEST);
        gate.toggleAutoOutput();
        helper.runAfterDelay(40, () -> {
            ChestBlockEntity chest = helper.getBlockEntity(GATE.east());
            long inside = 0;
            for (int i = 0; i < chest.getContainerSize(); i++) {
                inside += chest.getItem(i).getCount();
            }
            helper.assertTrue(count(gate) == 0 && inside == before, "In der Kiste: " + inside + " von " + before);
            helper.succeed();
        });
    }

    /** Mitten im Kampf speichern und laden darf nichts verändern. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void savesInTheMiddleOfAFight(GameTestHelper helper) {
        GateBlockEntity gate = place(helper, IRON);
        gate.setGolemName(Component.literal("Brocken"));
        gate.start();
        for (int i = 0; i < 5000 && !(gate.fighting() && gate.fight() >= 3); i++) {
            gate.serverTick();
        }
        helper.assertTrue(gate.fighting(), "Er kämpft nicht");
        CompoundTag saved = gate.saveWithoutMetadata(helper.getLevel().registryAccess());
        GateBlockEntity copy = new GateBlockEntity(gate.getBlockPos(), gate.getBlockState());
        copy.setLevel(helper.getLevel());
        copy.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.assertTrue(saved.equals(copy.saveWithoutMetadata(helper.getLevel().registryAccess())), "Nach dem Laden sieht das Tor anders aus");
        helper.assertTrue(copy.fight() == gate.fight() && copy.golemName() != null, "Reise oder Name fehlt");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void breakingTheGateKeepsEverything(GameTestHelper helper) {
        GateBlockEntity gate = place(helper, IRON);
        travel(helper, gate);
        long loot = count(gate);
        BlockPos pos = helper.absolutePos(GATE);
        ItemStack drop = Block.getDrops(gate.getBlockState(), helper.getLevel(), pos, gate).getFirst();
        helper.assertTrue(drop.has(DataComponents.BLOCK_ENTITY_DATA), "Der Inhalt fehlt im Gegenstand");
        helper.setBlock(GATE, Blocks.AIR);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(GolemEntity.class, new AABB(pos).inflate(12)).isEmpty(), "Der alte Golem steht noch da");
            helper.setBlock(GATE, ModContent.GATE.get());
            GateBlockEntity again = helper.getBlockEntity(GATE);
            BlockItem.updateCustomBlockEntityTag(helper.getLevel(), null, pos, drop);
            helper.assertTrue(again.hasGolem() && count(again) == loot && again.items().getStackInSlot(0).is(Items.IRON_HELMET), "Nach dem Aufstellen fehlt etwas");
            helper.runAfterDelay(5, () -> {
                helper.assertTrue(helper.getLevel().getEntitiesOfClass(GolemEntity.class, new AABB(pos).inflate(12)).size() == 1, "Es muss genau ein Golem dastehen");
                helper.succeed();
            });
        });
    }

    /** Ohne Abkürzungen: Der sichtbare Golem geht selbst durchs Tor, und mit Dauerauftrag bricht er wieder auf. */
    @GameTest(template = "empty", timeoutTicks = 4000)
    public static void repeatsByItself(GameTestHelper helper) {
        GateBlockEntity gate = place(helper, IRON);
        gate.toggleRepeat();
        helper.succeedWhen(() -> {
            helper.assertTrue(gate.trips() >= 1 && gate.phase() == GateBlockEntity.Phase.AWAY, "Noch nicht wieder unterwegs");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(GolemEntity.class, new AABB(helper.absolutePos(GATE)).inflate(12)).isEmpty(),
                    "Unterwegs darf kein Golem am Tor stehen");
        });
    }
}
