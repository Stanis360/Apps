package io.github.stanis360.miniplanet.test;

import io.github.stanis360.miniplanet.MiniPlanet;
import io.github.stanis360.miniplanet.ModContent;
import io.github.stanis360.miniplanet.PlanetConfig;
import io.github.stanis360.miniplanet.block.AnchorBlockEntity;
import io.github.stanis360.miniplanet.block.LaserTier;
import io.github.stanis360.miniplanet.block.OrbitBlockEntity;
import io.github.stanis360.miniplanet.block.ShellBlockEntity;
import io.github.stanis360.miniplanet.block.StarBlockEntity;
import io.github.stanis360.miniplanet.data.OreDrops;
import io.github.stanis360.miniplanet.data.PlanetOres;
import io.github.stanis360.miniplanet.item.MoonData;
import io.github.stanis360.miniplanet.item.MoonItem;
import io.github.stanis360.miniplanet.item.MoonType;
import io.github.stanis360.miniplanet.item.PlanetData;
import io.github.stanis360.miniplanet.item.UpgradeType;
import io.github.stanis360.miniplanet.menu.AnchorMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Läuft nur mit {@code gradlew runGameTestServer}, im normalen Spiel passiert hier nichts. */
@GameTestHolder(MiniPlanet.ID)
@PrefixGameTestTemplate(false)
public final class PlanetGameTests {
    private static final BlockPos ANCHOR = new BlockPos(8, 1, 8);

    private PlanetGameTests() {}

    private static AnchorBlockEntity placeAnchor(GameTestHelper helper, int coreTier) {
        helper.setBlock(ANCHOR, ModContent.ANCHOR.get());
        AnchorBlockEntity anchor = helper.getBlockEntity(ANCHOR);
        if (coreTier > 1) {
            anchor.items().setStackInSlot(AnchorBlockEntity.FIRST_UPGRADE_SLOT, ModContent.CORES.get(coreTier - 2).toStack());
        }
        return anchor;
    }

    private static int planetBlocks(GameTestHelper helper) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(0, 6, 0, 16, 22, 16)) {
            if (!helper.getBlockState(pos).isAir()) {
                count++;
            }
        }
        return count;
    }

    @GameTest(template = "empty", timeoutTicks = 700)
    public static void startPlanetGrowsWithoutFuel(GameTestHelper helper) {
        AnchorBlockEntity anchor = placeAnchor(helper, 1);
        anchor.items().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        helper.runAfterDelay(620, () -> {
            int blocks = planetBlocks(helper);
            helper.assertTrue(blocks >= 19 && blocks <= 22, "20 Blöcke in 600 Ticks erwartet, waren " + blocks);
            helper.assertTrue(anchor.mass() == 64 - 2 * blocks, "Masse passt nicht: " + anchor.mass());
            helper.assertBlockPresent(ModContent.PLANET_CORE.get(), ANCHOR.above(13));
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void heatNeedsFuel(GameTestHelper helper) {
        AnchorBlockEntity anchor = placeAnchor(helper, 5);
        anchor.setSettings(80, 80);
        anchor.items().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(planetBlocks(helper) == 0, "Ohne Energie darf nichts wachsen");
            helper.assertTrue(anchor.status() == AnchorBlockEntity.Status.NO_ENERGY, "Status: " + anchor.status());
            anchor.items().setStackInSlot(AnchorBlockEntity.FUEL_SLOT, new ItemStack(Items.LAVA_BUCKET));
            helper.runAfterDelay(20, () -> {
                helper.assertTrue(planetBlocks(helper) > 5, "Mit Lava muss der Planet wachsen");
                helper.assertTrue(anchor.items().getStackInSlot(AnchorBlockEntity.FUEL_SLOT).is(Items.BUCKET), "Eimer fehlt");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 2400)
    public static void laserFillsChestAndPlanetSurvives(GameTestHelper helper) {
        AnchorBlockEntity anchor = placeAnchor(helper, 5);
        anchor.items().setStackInSlot(AnchorBlockEntity.FIRST_UPGRADE_SLOT + UpgradeType.GROWTH.ordinal(), ModContent.GROWTH.toStack(8));
        anchor.addMass(50_000);
        anchor.energyInput().receiveEnergy(2_000_000, false);
        BlockPos laser = new BlockPos(2, 1, 2);
        helper.setBlock(laser.west(), Blocks.CHEST);
        helper.runAfterDelay(1250, () -> {
            int grown = planetBlocks(helper);
            helper.assertTrue(grown == anchor.cellCount(), "Planet nicht voll: " + grown + "/" + anchor.cellCount());
            helper.assertTrue(anchor.status() == AnchorBlockEntity.Status.COMPLETE, "Status: " + anchor.status());
            helper.setBlock(laser, ModContent.LASERS.get(LaserTier.MK3).get());
            helper.runAfterDelay(600, () -> {
                ChestBlockEntity chest = helper.getBlockEntity(laser.west());
                int items = 0;
                for (int i = 0; i < chest.getContainerSize(); i++) {
                    items += chest.getItem(i).getCount();
                }
                helper.assertTrue(items > 100, "Zu wenig Beute: " + items);
                helper.assertTrue(planetBlocks(helper) > anchor.cellCount() * 0.8, "Planet schrumpft trotz Wachstum");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty")
    public static void playerBlocksInsideThePlanetAreSafe(GameTestHelper helper) {
        AnchorBlockEntity anchor = placeAnchor(helper, 1);
        BlockPos own = ANCHOR.above(13).east(3);
        helper.setBlock(own, Blocks.GOLD_BLOCK);
        for (int i = 0; i < 200; i++) {
            helper.assertTrue(anchor.findHarvestTarget(helper.getLevel()) == null, "Laser zielt auf Spielerblock");
        }
        helper.assertBlockPresent(Blocks.GOLD_BLOCK, own);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void settingsDecideWhichOreGrows(GameTestHelper helper) {
        assertMostCommon(helper, 1, 10, 10, Blocks.COAL_ORE);
        assertMostCommon(helper, 1, 35, 26, Blocks.IRON_ORE);
        assertMostCommon(helper, 1, 84, 20, Blocks.NETHER_QUARTZ_ORE);
        assertMostCommon(helper, 2, 52, 92, Blocks.DIAMOND_ORE);
        helper.succeed();
    }

    private static void assertMostCommon(GameTestHelper helper, int tier, int heat, int pressure, Block expected) {
        Block first = PlanetOres.INSTANCE.shares(tier, 0.2, heat, pressure).getFirst().block();
        helper.assertTrue(first == expected, "Bei " + heat + "/" + pressure + " kam " + first);
    }

    @GameTest(template = "empty")
    public static void everyItemHasARecipe(GameTestHelper helper) {
        long recipes = helper.getLevel().getRecipeManager().getRecipes().stream()
                .map(RecipeHolder::id).filter(id -> id.getNamespace().equals(MiniPlanet.ID)).count();
        helper.assertTrue(recipes == 29, "29 Rezepte erwartet, geladen: " + recipes);
        helper.succeed();
    }

    // ---------------------------------------------------------------- Supernova, Monde, Schale, Sonnensystem

    /** Anker mit vollem Stern-Planeten, sofort ausgewachsen. */
    private static AnchorBlockEntity grownStar(GameTestHelper helper, int heat, int pressure) {
        AnchorBlockEntity anchor = placeAnchor(helper, 5);
        anchor.setSettings(heat, pressure);
        anchor.addMass(anchor.massCapacity());
        fillEnergy(anchor);
        anchor.growFully(helper.getLevel());
        return anchor;
    }

    private static void fillEnergy(AnchorBlockEntity anchor) {
        anchor.energyInput().receiveEnergy(anchor.energyCapacity(), false);
    }

    private static int count(IItemHandler handler, Item item) {
        int sum = 0;
        for (int i = 0; i < handler.getSlots(); i++) {
            if (handler.getStackInSlot(i).is(item)) {
                sum += handler.getStackInSlot(i).getCount();
            }
        }
        return sum;
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void supernovaLeavesLootAndStrongerCore(GameTestHelper helper) {
        AnchorBlockEntity anchor = grownStar(helper, 100, 100);
        fillEnergy(anchor);
        anchor.items().setStackInSlot(AnchorBlockEntity.SPECIAL_SLOT, ModContent.NOVA_IGNITER.toStack(2));
        helper.runAfterDelay(300, () -> {
            helper.assertTrue(anchor.nova() == 1, "Nova-Stufe " + anchor.nova());
            helper.assertTrue(anchor.items().getStackInSlot(AnchorBlockEntity.SPECIAL_SLOT).getCount() == 1, "Genau ein Zünder pro Nova");
            helper.assertTrue(anchor.lootCount() > 15_000, "Zu wenig Beute: " + anchor.lootCount());
            helper.assertTrue(count(anchor.automationItems(), ModContent.STAR_REMNANT.get()) == 4, "Vier Sternenreste erwartet");
            helper.assertTrue(planetBlocks(helper) < 200, "Der Planet muss weg sein: " + planetBlocks(helper));

            // Abbauen und neu setzen: Nova-Stufe und Beute bleiben.
            long loot = anchor.lootCount();
            ItemStack dropped = Block.getDrops(anchor.getBlockState(), helper.getLevel(), anchor.getBlockPos(), anchor).getFirst();
            BlockPos other = new BlockPos(1, 1, 1);
            helper.setBlock(other, ModContent.ANCHOR.get());
            AnchorBlockEntity copy = helper.getBlockEntity(other);
            copy.applyComponentsFromItemStack(dropped);
            helper.assertTrue(copy.nova() == 1 && copy.lootCount() == loot, "Anker vergisst beim Abbauen: " + copy.nova() + ", " + copy.lootCount());
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void capsuleCatchesPlanetOnlyAfterNova(GameTestHelper helper) {
        AnchorBlockEntity anchor = grownStar(helper, 35, 26);
        anchor.items().setStackInSlot(AnchorBlockEntity.SPECIAL_SLOT, ModContent.CAPSULE.toStack());
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(anchor.lootCount() == 0, "Ohne Supernova darf nichts eingefangen werden");
            anchor.setPower(3, 0);
            helper.runAfterDelay(25, () -> {
                IItemHandler out = anchor.automationItems();
                PlanetData data = null;
                for (int i = 0; i < out.getSlots(); i++) {
                    if (out.getStackInSlot(i).has(ModContent.PLANET_DATA)) {
                        data = out.getStackInSlot(i).get(ModContent.PLANET_DATA);
                    }
                }
                helper.assertTrue(data != null && data.heat() == 35 && data.nova() == 3, "Kapsel: " + data);
                helper.assertTrue(anchor.nova() == 3, "Der Kern bleibt im Anker");
                helper.succeed();
            });
        });
    }

    /** Eigene Gruppe, weil die Einstellung für den ganzen Server gilt. */
    @GameTest(template = "empty", batch = "capsule_setting")
    public static void capsuleTakesAnyPlanetWhenAllowed(GameTestHelper helper) {
        PlanetConfig.CAPSULE_NEEDS_NOVA.set(false);
        AnchorBlockEntity anchor = placeAnchor(helper, 1);
        anchor.growFully(helper.getLevel());
        anchor.items().setStackInSlot(AnchorBlockEntity.SPECIAL_SLOT, ModContent.CAPSULE.toStack());
        helper.runAfterDelay(25, () -> {
            PlanetConfig.CAPSULE_NEEDS_NOVA.set(true);
            PlanetData data = null;
            IItemHandler out = anchor.automationItems();
            for (int i = 0; i < out.getSlots(); i++) {
                if (out.getStackInSlot(i).has(ModContent.PLANET_DATA)) {
                    data = out.getStackInSlot(i).get(ModContent.PLANET_DATA);
                }
            }
            helper.assertTrue(data != null && data.tier() == 1 && data.nova() == 0, "Kapsel: " + data);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void moonsDeliverGrowAndBoost(GameTestHelper helper) {
        AnchorBlockEntity anchor = placeAnchor(helper, 5);
        anchor.setPower(8, 0);
        BlockPos pos = new BlockPos(3, 1, 8);
        helper.setBlock(pos, ModContent.ORBIT_STATION.get());
        helper.setBlock(pos.west(), Blocks.CHEST);
        OrbitBlockEntity orbit = helper.getBlockEntity(pos);
        for (MoonType type : MoonType.values()) {
            ItemStack rest = orbit.items().insertItem(type.ordinal(), ModContent.MOONS.get(type).toStack(), false);
            helper.assertTrue(rest.isEmpty(), type + " passt nicht hinein");
        }
        helper.assertTrue(!orbit.items().isItemValid(1, ModContent.MOONS.get(MoonType.ICE).toStack()), "Zwei Eismonde dürfen nicht gehen");
        orbit.items().insertItem(OrbitBlockEntity.RING_SLOT, ModContent.RING_SEGMENT.toStack(16), false);
        anchor.addMass(anchor.massCapacity());
        helper.runAfterDelay(400, () -> {
            helper.assertTrue(orbit.status() == OrbitBlockEntity.Status.ORBITING, "Status: " + orbit.status());
            MoonData ice = MoonItem.data(orbit.moon(MoonType.ICE.ordinal()));
            helper.assertTrue(ice.fed() > 0 || ice.level() > 1, "Monde müssen fressen");
            helper.assertTrue(anchor.laserFactor() > 1.05, "Eismond kühlt nicht: " + anchor.laserFactor());
            ChestBlockEntity chest = helper.getBlockEntity(pos.west());
            long kinds = java.util.stream.IntStream.range(0, chest.getContainerSize())
                    .filter(i -> !chest.getItem(i).isEmpty()).count();
            helper.assertTrue(kinds >= 8, "Zu wenig verschiedene Beute: " + kinds);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void shellMakesPowerAndBlocksLasers(GameTestHelper helper) {
        AnchorBlockEntity anchor = grownStar(helper, 100, 50);
        BlockPos pos = new BlockPos(3, 1, 8);
        helper.setBlock(pos, ModContent.SHELL_CONTROLLER.get());
        ShellBlockEntity shell = helper.getBlockEntity(pos);
        shell.items().setStackInSlot(3, ModContent.PLATES.get(3).toStack(96));
        shell.setSlider(50);
        helper.runAfterDelay(200, () -> {
            int before = shell.energy();
            for (int i = 0; i < 50; i++) {
                shell.serverTick();
            }
            helper.assertTrue(shell.energy() - before <= 1_000_000, "Zeitbeschleuniger vervielfacht den Strom");
        });
        helper.runAfterDelay(400, () -> {
            helper.assertTrue(shell.status() == ShellBlockEntity.Status.RUNNING, "Status: " + shell.status());
            helper.assertTrue(shell.perTick() == 1_000_000, "Leistung: " + shell.perTick());
            helper.assertTrue(Math.abs(anchor.laserFactor() - 0.5) < 0.01, "Laser: " + anchor.laserFactor());
            helper.assertTrue(anchor.energy() > anchor.energyCapacity() * 0.9, "Schale muss den Anker versorgen");
            helper.assertTrue(shell.energyOutput().extractEnergy(1_000_000, false) == 1_000_000, "Strom lässt sich nicht abzapfen");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1400)
    public static void closedShellOverheatsWithoutCoolers(GameTestHelper helper) {
        grownStar(helper, 100, 50);
        BlockPos pos = new BlockPos(3, 1, 8);
        helper.setBlock(pos, ModContent.SHELL_CONTROLLER.get());
        ShellBlockEntity shell = helper.getBlockEntity(pos);
        shell.items().setStackInSlot(0, ModContent.PLATES.get(0).toStack(96));
        shell.setSlider(100);
        helper.runAfterDelay(560, () -> {
            helper.assertTrue(shell.status() == ShellBlockEntity.Status.OVERHEATED, "Status: " + shell.status() + " " + shell.temperature());
            helper.assertTrue(shell.perTick() == 2000, "Halbe Leistung erwartet: " + shell.perTick());
            shell.items().setStackInSlot(ShellBlockEntity.COOLER_SLOT, ModContent.COOLER.toStack(4));
            helper.runAfterDelay(600, () -> {
                helper.assertTrue(shell.status() == ShellBlockEntity.Status.RUNNING, "Kühler helfen nicht: " + shell.temperature());
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void starShinesAndDelivers(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 1, 8);
        helper.setBlock(pos, ModContent.STAR_CRADLE.get());
        StarBlockEntity star = helper.getBlockEntity(pos);
        helper.assertTrue(!star.items().isItemValid(StarBlockEntity.FIRST_PLANET_SLOT, ModContent.CAPSULE.toStack()), "Leere Kapsel darf nicht hinein");
        ItemStack capsule = ModContent.CAPSULE.toStack();
        capsule.set(ModContent.PLANET_DATA, new PlanetData(35, 26, 4, 4, 5));
        for (int i = 0; i < 6; i++) {
            star.items().setStackInSlot(StarBlockEntity.FIRST_PLANET_SLOT + i, capsule.copy());
        }
        star.addMass(StarBlockEntity.MASS_CAPACITY);
        helper.runAfterDelay(210, () -> {
            helper.assertTrue(star.ignition() == 1 && star.status() == StarBlockEntity.Status.SHINING, "Status: " + star.status());
            // 6 Planeten, je 40 x 2 (Nova 4) x 1,4 (Erzader) = 672 Blöcke pro Sekunde.
            helper.assertTrue(star.storedCount() > 4_000 && star.storedCount() < 20_000, "Ausbeute: " + star.storedCount());
            helper.assertTrue(count(star.automationItems(), Items.RAW_IRON) > 1000, "Eisen fehlt");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void anchorFromFirstVersionStillLoads(GameTestHelper helper) {
        AnchorBlockEntity anchor = placeAnchor(helper, 3);
        CompoundTag tag = anchor.saveWithFullMetadata(helper.getLevel().registryAccess());
        for (String key : java.util.List.of("nova", "vitality", "nova_flash", "loot")) {
            tag.remove(key);
        }
        tag.getCompound("items").putInt("Size", 8);
        AnchorBlockEntity loaded = (AnchorBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(
                anchor.getBlockPos(), anchor.getBlockState(), tag, helper.getLevel().registryAccess());
        helper.assertTrue(loaded != null && loaded.coreTier() == 3, "Kernstufe verloren");
        loaded.items().insertItem(AnchorBlockEntity.SPECIAL_SLOT, ModContent.NOVA_IGNITER.toStack(), false);
        helper.assertTrue(!loaded.items().getStackInSlot(AnchorBlockEntity.SPECIAL_SLOT).isEmpty(), "Neuer Platz fehlt");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void onlyOneShellAndStationPerPlanet(GameTestHelper helper) {
        grownStar(helper, 100, 50);
        for (int z : new int[] {4, 12}) {
            BlockPos pos = new BlockPos(3, 1, z);
            helper.setBlock(pos, ModContent.SHELL_CONTROLLER.get());
            ShellBlockEntity shell = helper.getBlockEntity(pos);
            shell.items().setStackInSlot(0, ModContent.PLATES.get(0).toStack(96));
            helper.setBlock(pos.west(), ModContent.ORBIT_STATION.get());
        }
        helper.runAfterDelay(120, () -> {
            ShellBlockEntity a = helper.getBlockEntity(new BlockPos(3, 1, 4));
            ShellBlockEntity b = helper.getBlockEntity(new BlockPos(3, 1, 12));
            OrbitBlockEntity c = helper.getBlockEntity(new BlockPos(2, 1, 4));
            OrbitBlockEntity d = helper.getBlockEntity(new BlockPos(2, 1, 12));
            helper.assertTrue((a.status() == ShellBlockEntity.Status.OCCUPIED) != (b.status() == ShellBlockEntity.Status.OCCUPIED),
                    "Schalen: " + a.status() + ", " + b.status());
            helper.assertTrue((c.status() == OrbitBlockEntity.Status.OCCUPIED) != (d.status() == OrbitBlockEntity.Status.OCCUPIED),
                    "Stationen: " + c.status() + ", " + d.status());
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- Fehlerfälle

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void acceleratedNovaPaysOnlyOnce(GameTestHelper helper) {
        AnchorBlockEntity anchor = grownStar(helper, 100, 100);
        anchor.items().setStackInSlot(AnchorBlockEntity.SPECIAL_SLOT, ModContent.NOVA_IGNITER.toStack());
        helper.runAfterDelay(25, () -> {
            // Wie eine Zeitbeschleuniger-Flasche: viele Ticks innerhalb eines einzigen Spieltakts.
            for (int i = 0; i < 400; i++) {
                anchor.serverTick();
            }
            helper.assertTrue(anchor.nova() == 1, "Nova-Stufe " + anchor.nova());
            helper.assertTrue(count(anchor.automationItems(), ModContent.STAR_REMNANT.get()) == 4, "Sternenreste mehrfach ausgezahlt");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void blocksBuiltIntoMinedHolesSurviveTheNova(GameTestHelper helper) {
        AnchorBlockEntity anchor = grownStar(helper, 100, 100);
        BlockPos hole = ANCHOR.above(13).east(6);
        helper.setBlock(hole, Blocks.GOLD_BLOCK);
        anchor.items().setStackInSlot(AnchorBlockEntity.SPECIAL_SLOT, ModContent.NOVA_IGNITER.toStack());
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(anchor.nova() == 1, "Keine Supernova");
            helper.assertBlockPresent(Blocks.GOLD_BLOCK, hole);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void minedPlanetNoLongerCounts(GameTestHelper helper) {
        AnchorBlockEntity anchor = grownStar(helper, 100, 100);
        anchor.takeMass(anchor.mass());
        BlockPos.betweenClosed(0, 6, 0, 16, 22, 16).forEach(pos -> helper.setBlock(pos, Blocks.AIR));
        anchor.items().setStackInSlot(AnchorBlockEntity.SPECIAL_SLOT, ModContent.NOVA_IGNITER.toStack());
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(anchor.grownCells() == 0, "Zählt noch " + anchor.grownCells());
            helper.assertTrue(!anchor.isNova() && anchor.nova() == 0, "Supernova ohne Planet");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void breakingTheAnchorRemovesThePlanetOnly(GameTestHelper helper) {
        grownStar(helper, 30, 30);
        BlockPos own = new BlockPos(1, 8, 1);
        helper.setBlock(own, Blocks.GOLD_BLOCK);
        helper.setBlock(ANCHOR, Blocks.AIR);
        helper.assertTrue(planetBlocks(helper) == 1, "Übrig: " + planetBlocks(helper));
        helper.assertBlockPresent(Blocks.GOLD_BLOCK, own);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void sliderAloneDoesNotHeatThePlanet(GameTestHelper helper) {
        AnchorBlockEntity anchor = grownStar(helper, 10, 10);
        CompoundTag saved = anchor.saveWithFullMetadata(helper.getLevel().registryAccess());
        AnchorBlockEntity loaded = (AnchorBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(
                anchor.getBlockPos(), anchor.getBlockState(), saved, helper.getLevel().registryAccess());
        helper.assertTrue(loaded != null && loaded.grownCells() == anchor.cellCount(), "Zellen beim Laden verloren");
        anchor.setPower(1, 0);
        anchor.setSettings(100, 88);
        helper.assertTrue(Math.round(anchor.grownHeat()) == 10, "Planet hat " + anchor.grownHeat());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shiftClickUpdatesTheAnchor(GameTestHelper helper) {
        AnchorBlockEntity anchor = placeAnchor(helper, 1);
        anchor.setSettings(35, 26);
        int slot = AnchorBlockEntity.FIRST_UPGRADE_SLOT + UpgradeType.RICHNESS.ordinal();
        anchor.items().setStackInSlot(slot, ModContent.RICHNESS.toStack(1));
        int before = anchor.preview().getFirst().permille();
        net.minecraft.world.entity.player.Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.getInventory().setItem(0, ModContent.RICHNESS.toStack(7));
        AnchorMenu menu = new AnchorMenu(1, player.getInventory(), anchor);
        menu.quickMoveStack(player, AnchorBlockEntity.SLOTS + 27);
        helper.assertTrue(anchor.items().getStackInSlot(slot).getCount() == 8, "Upgrades nicht verschoben");
        helper.assertTrue(anchor.preview().getFirst().permille() > before, "Vorschau veraltet");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void sunSurvivesMoving(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 1, 8);
        helper.setBlock(pos, ModContent.STAR_CRADLE.get());
        StarBlockEntity star = helper.getBlockEntity(pos);
        star.addMass(StarBlockEntity.MASS_CAPACITY);
        helper.runAfterDelay(30, () -> {
            ItemStack dropped = Block.getDrops(star.getBlockState(), helper.getLevel(), star.getBlockPos(), star).getFirst();
            BlockPos other = new BlockPos(1, 1, 1);
            helper.setBlock(other, ModContent.STAR_CRADLE.get());
            StarBlockEntity copy = helper.getBlockEntity(other);
            copy.applyComponentsFromItemStack(dropped);
            helper.assertTrue(copy.ignition() == 1 && copy.mass() > 0, "Sonne erloschen: " + copy.ignition());
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void everyActiveOreDropsSomething(GameTestHelper helper) {
        for (PlanetOres.Resolved ore : PlanetOres.INSTANCE.all()) {
            helper.assertTrue(!OreDrops.of(ore.block().defaultBlockState(), helper.getLevel(), helper.absolutePos(ANCHOR),
                    new ItemStack(Items.NETHERITE_PICKAXE)).isEmpty(), ore.block() + " bringt nichts");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void coalIsEnoughForANova(GameTestHelper helper) {
        AnchorBlockEntity anchor = placeAnchor(helper, 5);
        anchor.setSettings(100, 100);
        anchor.items().setStackInSlot(AnchorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL_BLOCK, 16));
        anchor.items().setStackInSlot(AnchorBlockEntity.SPECIAL_SLOT, ModContent.NOVA_IGNITER.toStack());
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(anchor.energy() >= 1_500_000, "Energie: " + anchor.energy());
            helper.succeed();
        });
    }
}
