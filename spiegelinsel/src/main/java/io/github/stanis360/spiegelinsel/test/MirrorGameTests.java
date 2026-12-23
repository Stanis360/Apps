package io.github.stanis360.spiegelinsel.test;

import io.github.stanis360.spiegelinsel.ModContent;
import io.github.stanis360.spiegelinsel.Spiegelinsel;
import io.github.stanis360.spiegelinsel.block.MirrorBlockEntity;
import io.github.stanis360.spiegelinsel.block.MirrorStore;
import io.github.stanis360.spiegelinsel.item.UpgradeType;
import io.github.stanis360.spiegelinsel.logic.MirrorMath;
import io.github.stanis360.spiegelinsel.menu.MirrorMenu;
import io.github.stanis360.spiegelinsel.net.StoreClickPayload;
import io.github.stanis360.spiegelinsel.reverse.Kind;
import io.github.stanis360.spiegelinsel.reverse.Reversal;
import io.github.stanis360.spiegelinsel.reverse.ReverseIndex;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.item.armortrim.TrimMaterials;
import net.minecraft.world.item.armortrim.TrimPatterns;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(Spiegelinsel.ID)
@PrefixGameTestTemplate(false)
public final class MirrorGameTests {
    private static final BlockPos CORE = new BlockPos(8, 4, 8);
    private static final BlockPos MACHINE = new BlockPos(6, 4, 8);
    /** Bis dahin hat sich der Kern sicher umgesehen. */
    private static final int LOOKED = 60;

    private MirrorGameTests() {}

    /** Ein schneller Kern der ersten Stufe mit Strom und den genannten Maschinen daneben. */
    private static MirrorBlockEntity place(GameTestHelper helper, Block... machines) {
        for (int i = 0; i < machines.length; i++) {
            helper.setBlock(MACHINE.north(i), machines[i]);
        }
        helper.setBlock(CORE, ModContent.MIRROR.get());
        MirrorBlockEntity mirror = helper.getBlockEntity(CORE);
        mirror.items().setStackInSlot(UpgradeType.TEMPO.ordinal(), ModContent.TEMPO.toStack(8));
        mirror.items().setStackInSlot(UpgradeType.TWIN.ordinal(), ModContent.TWIN.toStack(4));
        mirror.setEnergy(mirror.energyCapacity() / 2);
        return mirror;
    }

    private static IItemHandler side(GameTestHelper helper, Direction side) {
        return helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(CORE), side);
    }

    private static ItemStack pipe(GameTestHelper helper, ItemStack stack) {
        return ItemHandlerHelper.insertItem(side(helper, Direction.UP), stack, false);
    }

    private static long count(MirrorBlockEntity mirror, Item item) {
        return mirror.store().entries().stream().filter(e -> e.item.is(item)).mapToLong(MirrorStore.Entry::count).sum();
    }

    private static Holder<Enchantment> enchantment(GameTestHelper helper, ResourceKey<Enchantment> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    private static Reversal find(GameTestHelper helper, Item item, Kind kind) {
        return ReverseIndex.of(helper.getLevel()).find(new ItemStack(item), kind);
    }

    private static double part(Reversal reversal, Item item) {
        return reversal == null ? 0 : reversal.parts().stream().filter(p -> p.item().is(item)).mapToDouble(Reversal.Part::amount).sum();
    }

    // ---------------------------------------------------------------- Zerlegen

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void takesApartWithTheRightShare(GameTestHelper helper) {
        MirrorBlockEntity mirror = place(helper, Blocks.CRAFTING_TABLE);
        helper.assertTrue(pipe(helper, new ItemStack(Items.DIAMOND_PICKAXE)).getCount() == 1, "Ohne gefundene Werkbank darf nichts hineingehen");
        long energy = mirror.energy();
        helper.runAfterDelay(LOOKED, () -> {
            for (int i = 0; i < 10; i++) {
                helper.assertTrue(pipe(helper, new ItemStack(Items.DIAMOND_PICKAXE)).isEmpty(), "Spitzhacke passt nicht hinein");
            }
        });
        helper.runAfterDelay(LOOKED + 150, () -> {
            helper.assertTrue(count(mirror, Items.DIAMOND) == 18 && count(mirror, Items.STICK) == 12,
                    "Diamanten: " + count(mirror, Items.DIAMOND) + ", Stöcke: " + count(mirror, Items.STICK));
            helper.assertTrue(energy - mirror.energy() == 2000, "Strom: " + (energy - mirror.energy()));
            helper.assertTrue(Math.abs(mirror.shimmer() - 20) < 0.01, "Schimmer: " + mirror.shimmer());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void worksSlowlyWithoutPower(GameTestHelper helper) {
        MirrorBlockEntity mirror = place(helper, Blocks.CRAFTING_TABLE);
        mirror.setEnergy(0);
        helper.runAfterDelay(LOOKED, () -> {
            for (int i = 0; i < 20; i++) {
                pipe(helper, new ItemStack(Items.IRON_SWORD));
            }
        });
        helper.runAfterDelay(LOOKED + 100, () -> {
            long iron = count(mirror, Items.IRON_INGOT);
            helper.assertTrue(iron >= 3 && iron <= 7, "Eisen: " + iron);
            helper.assertTrue(mirror.status() == MirrorBlockEntity.Status.NO_POWER, "Status: " + mirror.status());
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void recipesThatCouldLoopAreLocked(GameTestHelper helper) {
        for (Item item : List.of(Items.STICK, Items.BLAZE_POWDER, Items.BONE_MEAL, Items.IRON_INGOT, Items.IRON_BLOCK, Items.IRON_NUGGET, Items.RAW_IRON_BLOCK,
                Items.OAK_PLANKS, Items.DIAMOND, Items.GOLD_INGOT, Items.NETHERITE_INGOT, Items.GLASS_PANE, Items.SUGAR, Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE)) {
            helper.assertTrue(find(helper, item, Kind.TAKE_APART) == null, item + " darf nicht zerlegbar sein");
        }
        for (Item item : List.of(Items.IRON_INGOT, Items.IRON_NUGGET, Items.GOLD_NUGGET, Items.COPPER_INGOT, Items.DIAMOND, Items.COAL, Items.REDSTONE, Items.NETHERITE_SCRAP)) {
            helper.assertTrue(find(helper, item, Kind.UNBURN) == null, item + " darf nicht entbrennbar sein");
        }
        for (Item item : List.of(Items.HAY_BLOCK, Items.BONE_BLOCK, Items.DRIED_KELP_BLOCK)) {
            helper.assertTrue(find(helper, item, Kind.TAKE_APART) == null, item + " geht an der Werkbank ohne Verlust auf");
        }
        for (Item item : List.of(Items.GREEN_DYE, Items.BROWN_DYE, Items.WATER_BUCKET, Items.MILK_BUCKET)) {
            helper.assertTrue(find(helper, item, Kind.TAKE_APART) == null && find(helper, item, Kind.UNBURN) == null, item + " darf nicht umkehrbar sein");
        }
        // Ein weißes Bett färbt drei Wolle mit einem Farbstoff, eine Säge holt die Wolle wieder heraus.
        helper.assertTrue(part(find(helper, Items.RED_WOOL, Kind.TAKE_APART), Items.RED_DYE) == 0, "Farbstoff darf nicht zurückkommen");
        helper.assertTrue(part(find(helper, Items.DISPENSER, Kind.TAKE_APART), Items.BOW) == 0, "Ein abgenutzter Bogen käme neu zurück");
        helper.assertTrue(part(find(helper, Items.FURNACE, Kind.TAKE_APART), Items.COBBLESTONE) == 8, "Ein Ofen besteht aus 8 Bruchstein");
        helper.assertTrue(part(find(helper, Items.CAKE, Kind.TAKE_APART), Items.MILK_BUCKET) == 0, "Ein Kuchen darf keine Eimer erzeugen");
        helper.assertTrue(part(find(helper, Items.CAKE, Kind.TAKE_APART), Items.WHEAT) == 3, "Ein Kuchen besteht aus 3 Weizen");
        // An der Steinsäge kostet eine Treppe nur einen Stein, an der Werkbank anderthalb.
        helper.assertTrue(part(find(helper, Items.STONE_STAIRS, Kind.TAKE_APART), Items.STONE) == 1, "Treppen geben zu viel Stein");
        Reversal bed = find(helper, Items.WHITE_BED, Kind.TAKE_APART);
        helper.assertTrue(part(bed, Items.WHITE_WOOL) == 3 && part(bed, Items.OAK_PLANKS) == 3, "Bett: " + bed);
        helper.assertTrue(part(find(helper, Items.OAK_DOOR, Kind.TAKE_APART), Items.OAK_PLANKS) == 2, "Eine Tür besteht aus 2 Brettern");
        helper.assertTrue(part(find(helper, Items.GLASS, Kind.UNBURN), Items.SAND) == 1, "Glas wird zu Sand");
        helper.assertTrue(part(find(helper, Items.STONE, Kind.UNBURN), Items.COBBLESTONE) == 1, "Stein wird zu Bruchstein");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wornAndFilledThingsAreHandledFairly(GameTestHelper helper) {
        ReverseIndex index = ReverseIndex.of(helper.getLevel());
        ItemStack worn = new ItemStack(Items.IRON_CHESTPLATE);
        worn.setDamageValue(worn.getMaxDamage() / 2);
        helper.assertTrue(Math.abs(part(index.find(worn, Kind.TAKE_APART), Items.IRON_INGOT) - 4) < 0.05, "Halb abgenutzt gibt halb so viel");
        ItemStack box = new ItemStack(Items.SHULKER_BOX);
        helper.assertTrue(index.find(box, Kind.TAKE_APART) != null, "Eine leere Kiste ist zerlegbar");
        box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(NonNullList.of(ItemStack.EMPTY, new ItemStack(Items.DIAMOND))));
        helper.assertTrue(index.find(box, Kind.TAKE_APART) == null, "Eine volle Kiste darf nicht zerlegt werden");
        helper.succeed();
    }

    // ---------------------------------------------------------------- Die anderen Umkehrungen

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void enchantedLootBecomesBooksAndMaterial(GameTestHelper helper) {
        MirrorBlockEntity mirror = place(helper, Blocks.CRAFTING_TABLE, Blocks.ENCHANTING_TABLE);
        helper.runAfterDelay(LOOKED, () -> {
            ItemStack sword = new ItemStack(Items.GOLDEN_SWORD);
            sword.enchant(enchantment(helper, Enchantments.SHARPNESS), 3);
            sword.enchant(enchantment(helper, Enchantments.VANISHING_CURSE), 1);
            helper.assertTrue(pipe(helper, sword).isEmpty(), "Schwert passt nicht hinein");
        });
        helper.runAfterDelay(LOOKED + 60, () -> {
            helper.assertTrue(count(mirror, Items.ENCHANTED_BOOK) == 2, "Bücher: " + count(mirror, Items.ENCHANTED_BOOK));
            helper.assertTrue(count(mirror, Items.GOLD_INGOT) == 1, "Gold: " + count(mirror, Items.GOLD_INGOT));
            ItemStack mending = EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment(helper, Enchantments.MENDING), 1));
            helper.assertTrue(mirror.store().find(mending) != null, "Der Fluch muss zu Reparatur werden");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void refreshesOnlyForShimmer(GameTestHelper helper) {
        MirrorBlockEntity mirror = place(helper, Blocks.ANVIL);
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        pick.setDamageValue(1000);
        pick.enchant(enchantment(helper, Enchantments.EFFICIENCY), 5);
        mirror.items().setStackInSlot(MirrorBlockEntity.HAND_SLOT, pick);
        helper.runAfterDelay(LOOKED, () -> mirror.act(Kind.REPAIR));
        helper.runAfterDelay(LOOKED + 40, () -> {
            helper.assertTrue(mirror.hand().getDamageValue() == 1000 && mirror.status() == MirrorBlockEntity.Status.NEED_SHIMMER, "Status: " + mirror.status());
            mirror.setShimmer(50);
        });
        helper.runAfterDelay(LOOKED + 80, () -> {
            helper.assertTrue(mirror.hand().getDamageValue() == 0 && mirror.action() == null, "Muss repariert sein: " + mirror.hand());
            helper.assertTrue(EnchantmentHelper.getEnchantmentsForCrafting(mirror.hand()).size() == 1, "Verzauberung muss bleiben");
            helper.assertTrue(mirror.shimmer() == 30, "Schimmer: " + mirror.shimmer());
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void unforgesNetheriteAndTrims(GameTestHelper helper) {
        ReverseIndex index = ReverseIndex.of(helper.getLevel());
        ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
        sword.setDamageValue(7);
        Reversal plain = index.find(sword, Kind.UNFORGE);
        helper.assertTrue(plain.kept().getFirst().is(Items.DIAMOND_SWORD) && plain.kept().getFirst().getDamageValue() == 7, "Wird zu: " + plain);
        helper.assertTrue(part(plain, Items.NETHERITE_INGOT) == 1 && part(plain, Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE) == 1, "Teile: " + plain.parts());
        ItemStack chest = new ItemStack(Items.IRON_CHESTPLATE);
        var access = helper.getLevel().registryAccess();
        chest.set(DataComponents.TRIM, new ArmorTrim(access.lookupOrThrow(Registries.TRIM_MATERIAL).getOrThrow(TrimMaterials.EMERALD),
                access.lookupOrThrow(Registries.TRIM_PATTERN).getOrThrow(TrimPatterns.SILENCE)));
        helper.assertTrue(index.find(chest, Kind.TAKE_APART) == null, "Besatz darf beim Zerlegen nicht verloren gehen");
        Reversal trimmed = index.find(chest, Kind.UNFORGE);
        helper.assertTrue(trimmed.kept().getFirst().get(DataComponents.TRIM) == null, "Der Besatz muss ab sein");
        helper.assertTrue(part(trimmed, Items.EMERALD) == 1 && part(trimmed, Items.SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE) == 1, "Teile: " + trimmed.parts());
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void revivesOnlyWhenAsked(GameTestHelper helper) {
        MirrorBlockEntity mirror = place(helper, Blocks.HAY_BLOCK);
        helper.runAfterDelay(LOOKED, () -> {
            helper.assertTrue(pipe(helper, new ItemStack(Items.BEEF, 40)).getCount() == 40, "Wiederbeleben muss anfangs aus sein");
            mirror.toggle(Kind.BIRTH);
            helper.assertTrue(pipe(helper, new ItemStack(Items.BEEF, 40)).isEmpty(), "Fleisch passt nicht hinein");
        });
        helper.runAfterDelay(LOOKED + 60, () -> {
            helper.assertTrue(count(mirror, Items.COW_SPAWN_EGG) == 2, "Kühe: " + count(mirror, Items.COW_SPAWN_EGG));
            mirror.toggle(Kind.BIRTH);
        });
        helper.runAfterDelay(LOOKED + 70, () -> {
            helper.assertTrue(count(mirror, Items.BEEF) == 8, "Rest: " + count(mirror, Items.BEEF));
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void condensesPowerButKeepsAReserve(GameTestHelper helper) {
        MirrorBlockEntity mirror = place(helper, Blocks.LIGHTNING_ROD);
        IEnergyStorage cable = helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(CORE), Direction.NORTH);
        helper.assertTrue(cable != null && cable.receiveEnergy(20_000, false) == 20_000, "Kein Stromanschluss");
        helper.runAfterDelay(LOOKED + 60, () -> {
            helper.assertTrue(mirror.energy() == mirror.energyCapacity() / 2, "Strom: " + mirror.energy());
            helper.assertTrue(Math.abs(mirror.shimmer() - 10) < 0.01, "Schimmer: " + mirror.shimmer());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void copiesBooksForShimmer(GameTestHelper helper) {
        MirrorBlockEntity mirror = place(helper, Blocks.LECTERN);
        mirror.items().setStackInSlot(UpgradeType.FRAME.ordinal(), ModContent.FRAMES.getFirst().toStack());
        mirror.setEnergy(mirror.energyCapacity() / 2);
        ItemStack mending = EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment(helper, Enchantments.MENDING), 1));
        mirror.items().setStackInSlot(MirrorBlockEntity.HAND_SLOT, mending.copy());
        mirror.setShimmer(4500);
        helper.runAfterDelay(LOOKED * 2, () -> mirror.act(Kind.COPY));
        helper.runAfterDelay(LOOKED * 2 + 120, () -> {
            helper.assertTrue(count(mirror, Items.ENCHANTED_BOOK) == 2 && mirror.shimmer() == 500, "Bücher: " + count(mirror, Items.ENCHANTED_BOOK) + ", Schimmer: " + mirror.shimmer());
            helper.assertTrue(ItemStack.isSameItemSameComponents(mirror.hand(), mending), "Das Original muss bleiben");
            helper.assertTrue(mirror.reversal(new ItemStack(Items.DIAMOND), Kind.COPY) == null, "Rohstoffe darf man nicht abschreiben");
            helper.assertTrue(mirror.reversal(new ItemStack(Items.WARD_ARMOR_TRIM_SMITHING_TEMPLATE), Kind.COPY).cost() == 3000, "Preis der Vorlage");
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- Rohre, Lager, Menü

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void pipesOnlyFeedFromAboveAndChestsFill(GameTestHelper helper) {
        MirrorBlockEntity mirror = place(helper, Blocks.CRAFTING_TABLE);
        helper.setBlock(CORE.east(), Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(CORE.east());
        helper.runAfterDelay(LOOKED, () -> {
            for (Direction side : List.of(Direction.NORTH, Direction.DOWN)) {
                helper.assertTrue(ItemHandlerHelper.insertItem(side(helper, side), new ItemStack(Items.ANVIL), false).getCount() == 1, "Seite nimmt etwas an");
            }
            helper.assertTrue(pipe(helper, new ItemStack(Items.COBBLESTONE, 5)).getCount() == 5, "Bruchstein hat kein Gegenteil");
            helper.assertTrue(pipe(helper, new ItemStack(Items.BOOKSHELF, 5)).isEmpty(), "Regale passen nicht hinein");
        });
        helper.runAfterDelay(LOOKED + 100, () -> {
            helper.assertTrue(chest.countItem(Items.BOOK) == 9 && chest.countItem(Items.OAK_PLANKS) == 18,
                    "Bücher: " + chest.countItem(Items.BOOK) + ", Bretter: " + chest.countItem(Items.OAK_PLANKS));
            helper.assertTrue(mirror.waiting() == 0, "Im Eingang: " + mirror.waiting());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void menuButtonsWork(GameTestHelper helper) {
        MirrorBlockEntity mirror = place(helper, Blocks.CRAFTING_TABLE);
        mirror.setShimmer(1000);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        MirrorMenu menu = new MirrorMenu(1, player.getInventory(), mirror);
        menu.clickMenuButton(player, 0);
        helper.assertTrue(mirror.returnShare() == 0, "Regler links gibt nichts zurück");
        menu.clickMenuButton(player, MirrorMenu.BUTTON_SHARDS);
        helper.assertTrue(player.getInventory().countItem(ModContent.SHARD.get()) == 10 && mirror.shimmer() == 0, "Splitter: " + player.getInventory());
        helper.assertTrue(mirror.insertByHand(ModContent.SHARD.toStack(12)).getCount() == 2 && mirror.shimmer() == 1000, "Splitter müssen zurückgehen");
        menu.clickMenuButton(player, MirrorMenu.BUTTON_TOGGLE + Kind.TAKE_APART.ordinal());
        helper.runAfterDelay(LOOKED, () -> {
            helper.assertTrue(pipe(helper, new ItemStack(Items.BOOKSHELF)).getCount() == 1, "Ausgeschaltet darf nichts hineingehen");
            menu.clickMenuButton(player, MirrorMenu.BUTTON_TOGGLE + Kind.TAKE_APART.ordinal());
            menu.clickMenuButton(player, 10);
            menu.getSlot(MirrorMenu.FEED_SLOT).set(new ItemStack(Items.BOOKSHELF, 5));
            helper.assertTrue(!menu.getSlot(MirrorMenu.FEED_SLOT).hasItem(), "Der Einwurf muss leer werden");
        });
        helper.runAfterDelay(LOOKED + 80, () -> {
            menu.clickStore(player, new ItemStack(Items.BOOK), StoreClickPayload.TAKE_TO_INVENTORY);
            helper.assertTrue(player.getInventory().countItem(Items.BOOK) == 9 && count(mirror, Items.BOOK) == 0, "Bücher im Inventar: " + player.getInventory().countItem(Items.BOOK));
            menu.clickStore(player, new ItemStack(Items.OAK_PLANKS), StoreClickPayload.TOGGLE_DISCARDED);
            mirror.setShimmer(0);
            pipe(helper, new ItemStack(Items.BOOKSHELF, 5));
        });
        helper.runAfterDelay(LOOKED + 160, () -> {
            helper.assertTrue(count(mirror, Items.OAK_PLANKS) == 18, "Verworfene Bretter dürfen nicht mehr werden");
            helper.assertTrue(mirror.shimmer() > 5 * 9 * 0.4 + 18 * MirrorMath.DISCARD_SHIMMER - 0.1, "Schimmer: " + mirror.shimmer());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void breakingKeepsEverything(GameTestHelper helper) {
        MirrorBlockEntity mirror = place(helper);
        mirror.setShimmer(777);
        List<ItemStack> drops = Block.getDrops(mirror.getBlockState(), helper.getLevel(), mirror.getBlockPos(), mirror);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().has(DataComponents.BLOCK_ENTITY_DATA), "Drops: " + drops);
        var data = drops.getFirst().get(DataComponents.BLOCK_ENTITY_DATA);
        helper.assertTrue(data != null && data.copyTag().getDouble("shimmer") == 777, "Schimmer muss mitkommen");
        helper.succeed();
    }

    // ---------------------------------------------------------------- Auffangen

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void catchesFallingItems(GameTestHelper helper) {
        MirrorBlockEntity mirror = place(helper);
        helper.runAfterDelay(LOOKED, () -> {
            int depth = mirror.plane() - 1 - helper.absolutePos(BlockPos.ZERO).getY();
            helper.setBlock(new BlockPos(8, depth, 8), Blocks.AIR);
            helper.spawnItem(Items.EMERALD, new Vec3(8.5, depth, 8.5)).setNoGravity(true);
        });
        helper.runAfterDelay(LOOKED + 20, () -> {
            helper.assertTrue(count(mirror, Items.EMERALD) == 1, "Der Smaragd muss im Lager sein");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void throwsFallingPlayersBack(GameTestHelper helper) {
        MirrorBlockEntity mirror = place(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        helper.runAfterDelay(LOOKED, () -> {
            Vec3 core = Vec3.atBottomCenterOf(helper.absolutePos(CORE));
            player.teleportTo(core.x, mirror.plane() - 2, core.z);
            player.fallDistance = 12;
        });
        helper.runAfterDelay(LOOKED + 5, () -> {
            boolean back = player.getY() > mirror.getBlockPos().getY() && player.fallDistance == 0;
            double y = player.getY();
            player.discard();
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(back, "Höhe: " + y + ", Kern: " + mirror.getBlockPos().getY());
            helper.succeed();
        });
    }
}
