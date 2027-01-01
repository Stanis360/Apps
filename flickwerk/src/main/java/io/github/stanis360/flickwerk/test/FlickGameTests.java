package io.github.stanis360.flickwerk.test;

import io.github.stanis360.flickwerk.Content;
import io.github.stanis360.flickwerk.Flickwerk;
import io.github.stanis360.flickwerk.Mending;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Flickwerk.ID)
@PrefixGameTestTemplate(false)
public final class FlickGameTests {
    private FlickGameTests() {}

    private static ItemStack damaged(ItemLike item, int damage) {
        ItemStack stack = new ItemStack(item);
        stack.setDamageValue(damage);
        return stack;
    }

    private static ItemStack craft(GameTestHelper helper, int width, ItemStack... grid) {
        List<ItemStack> items = Stream.concat(Stream.of(grid), Stream.generate(() -> ItemStack.EMPTY)).limit((long) width * width).toList();
        var input = CraftingInput.of(width, width, items);
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(recipe -> recipe.value().assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.getInventory().clearContent();
        player.swinging = false;
        return player;
    }

    @GameTest(template = "empty")
    public static void diamondsRepairAndKeepEverything(GameTestHelper helper) {
        ItemStack pick = damaged(Items.DIAMOND_PICKAXE, 1500);
        var efficiency = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY);
        pick.enchant(efficiency, 5);
        pick.set(DataComponents.CUSTOM_NAME, Component.literal("Meine"));
        ItemStack one = craft(helper, 2, pick, new ItemStack(Items.DIAMOND));
        helper.assertTrue(one.is(Items.DIAMOND_PICKAXE) && one.getDamageValue() == 1500 - 531, "Ein Diamant repariert ein Drittel, war " + one.getDamageValue());
        helper.assertTrue(one.getEnchantmentLevel(efficiency) == 5 && one.getHoverName().getString().equals("Meine"), "Verzauberung und Name bleiben");
        ItemStack three = craft(helper, 3, new ItemStack(Items.DIAMOND), new ItemStack(Items.DIAMOND), pick, new ItemStack(Items.DIAMOND));
        helper.assertTrue(three.getDamageValue() == 0, "Drei Diamanten reparieren ganz");
        helper.assertTrue(pick.getDamageValue() == 1500, "Die Vorlage bleibt unverändert");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wrongOrNeedlessDoesNothing(GameTestHelper helper) {
        helper.assertTrue(craft(helper, 2, damaged(Items.DIAMOND_PICKAXE, 100), new ItemStack(Items.IRON_INGOT)).isEmpty(), "Falsches Material");
        helper.assertTrue(craft(helper, 2, new ItemStack(Items.DIAMOND_PICKAXE), new ItemStack(Items.DIAMOND)).isEmpty(), "Nichts zu reparieren");
        helper.assertTrue(craft(helper, 2, damaged(Items.DIAMOND_PICKAXE, 9)).isEmpty(), "Ohne Material");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void otherMaterials(GameTestHelper helper) {
        helper.assertTrue(craft(helper, 2, damaged(Items.IRON_CHESTPLATE, 50), new ItemStack(Items.IRON_INGOT)).getDamageValue() == 0, "Eisen");
        helper.assertTrue(craft(helper, 2, damaged(Items.BOW, 50), new ItemStack(Items.STRING)).getDamageValue() == 0, "Bogen mit Faden");
        helper.assertTrue(craft(helper, 2, damaged(Items.SHEARS, 50), new ItemStack(Items.IRON_INGOT)).is(Items.SHEARS), "Schere mit Eisen");
        helper.assertTrue(craft(helper, 2, damaged(Items.ELYTRA, 50), new ItemStack(Items.PHANTOM_MEMBRANE)).is(Items.ELYTRA), "Elytren");
        helper.assertTrue(craft(helper, 2, damaged(Items.STONE_AXE, 50), new ItemStack(Items.COBBLESTONE)).is(Items.STONE_AXE), "Stein");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void inventoryGridTakesOnlyWhatItNeeds(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        var menu = player.inventoryMenu;
        menu.getCraftSlots().setItem(0, damaged(Items.DIAMOND_PICKAXE, 100));
        menu.getCraftSlots().setItem(1, new ItemStack(Items.DIAMOND, 5));
        menu.getCraftSlots().setItem(2, new ItemStack(Items.DIAMOND, 1));
        menu.clicked(0, 0, ClickType.PICKUP, player);
        helper.assertTrue(menu.getCarried().is(Items.DIAMOND_PICKAXE) && menu.getCarried().getDamageValue() == 0, "Repariert in der Hand");
        int left = IntStream.range(0, 4).mapToObj(menu.getCraftSlots()::getItem).filter(s -> s.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(left == 5, "Genau ein Diamant verbraucht, übrig " + left);
        helper.assertTrue(menu.getCraftSlots().getItem(0).isEmpty(), "Die alte Spitzhacke ist weg");
        menu.setCarried(ItemStack.EMPTY);
        menu.getCraftSlots().clearContent();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void talismanRepairsTheInventory(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.getInventory().selected = 0;
        player.getInventory().setItem(5, damaged(Items.DIAMOND_PICKAXE, 500));
        player.setItemSlot(EquipmentSlot.CHEST, damaged(Items.IRON_CHESTPLATE, 100));
        player.getInventory().setItem(0, damaged(Items.DIAMOND_SWORD, 500));
        for (int t = 0; t < 200; t++) {
            Mending.tick(player, t);
        }
        helper.assertTrue(player.getInventory().getItem(5).getDamageValue() == 500, "Ohne Talisman passiert nichts");
        player.getInventory().setItem(9, Content.SMALL.toStack());
        player.getInventory().setItem(10, Content.MEDIUM.toStack());
        for (int t = 0; t < 200; t++) {
            Mending.tick(player, t);
        }
        int pick = player.getInventory().getItem(5).getDamageValue();
        helper.assertTrue(pick == 480, "Der bessere zählt: 10 Sekunden mal 2, war " + pick);
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).getDamageValue() == 80, "Rüstung auch");
        helper.assertTrue(player.getMainHandItem().getDamageValue() == 480, "Hand bekommt gleich viel, war " + player.getMainHandItem().getDamageValue());
        player.swinging = true;
        for (int t = 200; t < 400; t++) {
            Mending.tick(player, t);
        }
        helper.assertTrue(player.getMainHandItem().getDamageValue() == 480, "Beim Arbeiten bleibt die Hand ruhig");
        player.getInventory().clearContent();
        player.swinging = false;
        helper.succeed();
    }
}
