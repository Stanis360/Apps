package io.github.stanis360.bunkerwerk.test;

import appeng.api.stacks.AEItemKey;
import io.github.stanis360.bunkerwerk.Bunkerwerk;
import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.maschine.MaschinenBE;
import io.github.stanis360.bunkerwerk.me.Zustand;
import io.github.stanis360.bunkerwerk.zentrale.GrossbildschirmBE;
import io.github.stanis360.bunkerwerk.zentrale.GrossbildschirmBlock;
import io.github.stanis360.bunkerwerk.zentrale.KommandopultBE;
import io.github.stanis360.bunkerwerk.zentrale.Lagebild;
import io.github.stanis360.bunkerwerk.zentrale.ZentralenBlock;
import io.github.stanis360.bunkerwerk.zentrale.ZentralenRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Prüft das Kontrollzentrum: Vorrat, Fernschalten, Bildwand. */
@GameTestHolder(Bunkerwerk.ID)
@PrefixGameTestTemplate(false)
public final class ZentralenTests {
    private static final String LEER = "zentrale_leer";

    private ZentralenTests() {}

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
    }

    /** Eine Reihe: Strom, Lager, Pult, Brecher und wahlweise eine CPU. */
    private static void werk(GameTestHelper h, boolean cpu) {
        h.setBlock(new BlockPos(1, 1, 1), block("ae2:creative_energy_cell"));
        h.setBlock(new BlockPos(2, 1, 1), block("ae2:drive"));
        h.setBlock(new BlockPos(3, 1, 1), ZentralenRegister.KOMMANDOPULT.get());
        h.setBlock(new BlockPos(4, 1, 1), Register.MASCHINEN.get("brecher").get());
        if (cpu) {
            h.setBlock(new BlockPos(3, 2, 1), block("ae2:64k_crafting_storage"));
        }
        var laufwerk = h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, h.absolutePos(new BlockPos(2, 1, 1)), null);
        h.assertTrue(ItemHandlerHelper.insertItem(laufwerk, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:item_storage_cell_64k"))), false).isEmpty(), "Zelle passt nicht");
    }

    private static KommandopultBE pult(GameTestHelper h) {
        return (KommandopultBE) h.getBlockEntity(new BlockPos(3, 1, 1));
    }

    private static MaschinenBE brecher(GameTestHelper h) {
        return (MaschinenBE) h.getBlockEntity(new BlockPos(4, 1, 1));
    }

    private static long lager(GameTestHelper h, net.minecraft.world.item.Item i) {
        return pult(h).ausNetz(AEItemKey.of(i), 1_000_000, true);
    }

    @GameTest(template = LEER, timeoutTicks = 600)
    public static void vorratBestelltNach(GameTestHelper h) {
        werk(h, true);
        h.runAfterDelay(40, () -> {
            h.assertTrue(pult(h).verbunden(), "Pult hängt nicht am Netz");
            h.assertTrue(pult(h).insNetz(AEItemKey.of(Items.COBBLESTONE), 100) == 100, "Lager nimmt nichts an");
            brecher(h).strom.setzen(20_000);
            pult(h).vorratSetzen(AEItemKey.of(Items.GRAVEL), 5, false);
        });
        h.succeedWhen(() -> {
            h.assertTrue(h.getTick() > 60, "noch nicht");
            long n = lager(h, Items.GRAVEL);
            h.assertTrue(n == 5, "Kies: " + n);
            h.assertTrue(lager(h, Items.COBBLESTONE) == 95, "doppelt bestellt: Bruchstein " + lager(h, Items.COBBLESTONE));
        });
    }

    /** Nach der Lieferung ist Ruhe. Erst wenn jemand etwas nimmt, wird wieder bestellt. */
    @GameTest(template = LEER, timeoutTicks = 900)
    public static void vorratFuelltAuf(GameTestHelper h) {
        werk(h, true);
        h.runAfterDelay(40, () -> {
            pult(h).insNetz(AEItemKey.of(Items.COBBLESTONE), 100);
            brecher(h).strom.setzen(20_000);
            pult(h).vorratSetzen(AEItemKey.of(Items.GRAVEL), 4, false);
        });
        h.runAfterDelay(320, () -> {
            h.assertTrue(lager(h, Items.GRAVEL) == 4, "Kies vorher: " + lager(h, Items.GRAVEL));
            h.assertTrue(lager(h, Items.COBBLESTONE) == 96, "zu viel bestellt");
            pult(h).ausNetz(AEItemKey.of(Items.GRAVEL), 3, false);
        });
        h.runAfterDelay(600, () -> {
            h.assertTrue(lager(h, Items.GRAVEL) == 4, "Kies nachher: " + lager(h, Items.GRAVEL));
            h.assertTrue(lager(h, Items.COBBLESTONE) == 93, "Bruchstein: " + lager(h, Items.COBBLESTONE));
            h.succeed();
        });
    }

    /** Fehlt etwas, sagt das Pult was, und fehlt die CPU, sagt es das. */
    @GameTest(template = LEER, timeoutTicks = 400)
    public static void vorratMeldetFehlendes(GameTestHelper h) {
        werk(h, true);
        h.runAfterDelay(40, () -> pult(h).vorratSetzen(AEItemKey.of(Items.GRAVEL), 5, false));
        h.succeedWhen(() -> {
            h.assertTrue(h.getTick() > 60, "noch nicht");
            String stand = pult(h).stand(AEItemKey.of(Items.GRAVEL));
            h.assertTrue(stand.equals("FEHLT minecraft:cobblestone 5"), stand);
        });
    }

    @GameTest(template = LEER, timeoutTicks = 400)
    public static void vorratOhneCpu(GameTestHelper h) {
        werk(h, false);
        h.runAfterDelay(40, () -> pult(h).vorratSetzen(AEItemKey.of(Items.GRAVEL), 5, false));
        h.succeedWhen(() -> {
            h.assertTrue(h.getTick() > 60, "noch nicht");
            String stand = pult(h).stand(AEItemKey.of(Items.GRAVEL));
            h.assertTrue(stand.startsWith("KEINE_CPU"), stand);
        });
    }

    /** Aus und an über das Lagebild, wie es das Pult tut. */
    @GameTest(template = LEER, timeoutTicks = 200)
    public static void fernschalten(GameTestHelper h) {
        werk(h, false);
        h.runAfterDelay(40, () -> {
            Lagebild b = Lagebild.von(pult(h));
            h.assertTrue(b != null, "Pult hängt nicht am Netz");
            h.assertTrue(b.geraete().size() == 1, "Geräte im Lagebild: " + b.geraete().size() + ", im Netz " + pult(h).netz().size() + ", am Werk " + pult(h).werk().geraete());
            b.geraete().getFirst().einschalten(false);
        });
        h.runAfterDelay(80, () -> {
            h.assertTrue(brecher(h).zustand() == Zustand.AUS, "Brecher läuft noch");
            Lagebild.von(pult(h)).geraete().getFirst().einschalten(true);
        });
        h.runAfterDelay(120, () -> {
            h.assertTrue(brecher(h).zustand() == Zustand.BEREIT, "Brecher ist nicht wieder an: " + brecher(h).zustand());
            h.succeed();
        });
    }

    private static void schirm(GameTestHelper h, int x, int y, Direction d) {
        h.setBlock(new BlockPos(x, y, 5), ZentralenRegister.GROSSBILDSCHIRM.get().defaultBlockState().setValue(ZentralenBlock.SEITE, d));
    }

    private static GrossbildschirmBE schirm(GameTestHelper h, int x, int y) {
        return (GrossbildschirmBE) h.getBlockEntity(new BlockPos(x, y, 5));
    }

    /** 4×3 ist eine Wand, ohne einen Eckblock zwei. Von Norden gesehen liegt links bei großem x. */
    @GameTest(template = LEER, timeoutTicks = 200)
    public static void bildwand(GameTestHelper h) {
        for (int x = 2; x <= 5; x++) {
            for (int y = 1; y <= 3; y++) {
                schirm(h, x, y, Direction.NORTH);
            }
        }
        // Anders gedreht gehört nicht dazu
        schirm(h, 6, 1, Direction.SOUTH);
        h.runAfterDelay(20, () -> {
            GrossbildschirmBE f = schirm(h, 5, 3);
            h.assertTrue(f.fuehrt() && f.breite() == 4 && f.hoehe() == 3, "Wand ist " + f.breite() + "×" + f.hoehe() + ", führt " + f.fuehrt());
            long fuehrende = java.util.stream.IntStream.rangeClosed(2, 5).mapToLong(x -> java.util.stream.IntStream.rangeClosed(1, 3).filter(y -> schirm(h, x, y).fuehrt()).count()).sum();
            h.assertTrue(fuehrende == 1, "Führende: " + fuehrende);
            h.assertTrue(schirm(h, 6, 1).fuehrt() && schirm(h, 6, 1).breite() == 1, "Der gedrehte Block hängt mit dran");
            var ecke = schirm(h, 5, 3).getBlockState();
            h.assertTrue(ecke.getValue(GrossbildschirmBlock.LINKS) && ecke.getValue(GrossbildschirmBlock.OBEN) && !ecke.getValue(GrossbildschirmBlock.RECHTS)
                    && !ecke.getValue(GrossbildschirmBlock.UNTEN), "Rahmen oben links falsch");
            h.setBlock(new BlockPos(2, 1, 5), net.minecraft.world.level.block.Blocks.AIR);
        });
        h.runAfterDelay(40, () -> {
            h.assertTrue(schirm(h, 5, 3).breite() == 4 && schirm(h, 5, 3).hoehe() == 2, "Obere Wand falsch");
            h.assertTrue(schirm(h, 5, 1).fuehrt() && schirm(h, 5, 1).breite() == 3 && schirm(h, 5, 1).hoehe() == 1, "Untere Reihe falsch");
            h.succeed();
        });
    }
}
