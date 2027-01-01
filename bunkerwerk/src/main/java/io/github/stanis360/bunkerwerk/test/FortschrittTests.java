package io.github.stanis360.bunkerwerk.test;

import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.crafting.ICraftingSimulationRequester;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import io.github.stanis360.bunkerwerk.Bunkerwerk;
import io.github.stanis360.bunkerwerk.Inhalt;
import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.anlage.AkkuBE;
import io.github.stanis360.bunkerwerk.anlage.Anlagen;
import io.github.stanis360.bunkerwerk.anlage.FoerderBE;
import io.github.stanis360.bunkerwerk.maschine.MaschinenBE;
import io.github.stanis360.bunkerwerk.me.WerksBE;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.Future;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Alle 72 Maschinen an einem Netz, im Lager nur Rohstoffe: Lässt sich damit alles bestellen, was die Hallen und das große Tor verlangen? */
@GameTestHolder(Bunkerwerk.ID)
@PrefixGameTestTemplate(false)
public final class FortschrittTests {
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    /** Was nicht aus Bohrer, Brunnen und Schrottschacht kommt, sondern von Hand oder aus Rezepten mit Zufall. */
    private static final List<String> SONST = List.of("minecraft:amethyst_block", "minecraft:bone", "minecraft:oak_leaves", "minecraft:oak_log", "minecraft:oak_planks",
            "minecraft:oak_sapling", "minecraft:sugar_cane", "minecraft:wither_skeleton_skull");

    private FortschrittTests() {}

    private static void pruefe(boolean ok, String text) {
        if (!ok) {
            throw new GameTestAssertException(text);
        }
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    private static List<WerksBE> werk(GameTestHelper h) {
        List<WerksBE> l = new ArrayList<>();
        int n = 0;
        for (Inhalt.Maschine m : Inhalt.MASCHINEN) {
            BlockPos p = new BlockPos(1 + n % 9, 3, 1 + n / 9);
            n++;
            h.setBlock(p, Register.MASCHINEN.get(m.id()).get());
            MaschinenBE be = h.getBlockEntity(p);
            be.stufe(4);
            l.add(be);
        }
        for (int x = 1; x <= 3; x++) {
            BlockPos p = new BlockPos(x, 4, 1);
            h.setBlock(p, AEBlocks.DRIVE.block());
            DriveBlockEntity d = h.getBlockEntity(p);
            for (int i = 0; i < 10; i++) {
                d.getInternalInventory().addItems(i < 7 ? AEItems.ITEM_CELL_256K.stack() : AEItems.FLUID_CELL_256K.stack());
            }
        }
        // Ohne ME-Steuerung gibt es acht Kanäle: drei Laufwerke und vier Prozessoren. Ohne Beschleuniger schaffte jeder nur einen Schritt in drei Ticks
        for (int x : new int[] {1, 7}) {
            for (int z : new int[] {3, 6}) {
                BlockPos p = new BlockPos(x, 4, z);
                BlockPos.betweenClosed(p, p.offset(1, 3, 1)).forEach(q -> h.setBlock(q, (q.equals(p) ? AEBlocks.CRAFTING_STORAGE_256K : AEBlocks.CRAFTING_ACCELERATOR).block()));
            }
        }
        AkkuBE a = (AkkuBE) Anlagen.aufstellen(h.getLevel(), "akku", h.absolutePos(new BlockPos(5, 4, 1)), Direction.NORTH);
        a.stufe(5);
        a.strom.setzen(a.strom.fassung());
        return l;
    }

    private static void fuellen(WerksBE be) {
        List<Inhalt.Fund> roh = new ArrayList<>(Inhalt.SCHROTT);
        Inhalt.BOHRER.forEach(s -> roh.addAll(s.funde()));
        roh.stream().map(FoerderBE::item).distinct().forEach(i -> {
            long n = be.insNetz(AEItemKey.of(i), 30_000);
            pruefe(n == 30_000, "Lager nimmt von " + i + " nur " + n + ", Netz " + be.netz().size() + ", Laufwerke " + be.netz().getMachines(DriveBlockEntity.class).stream().map(d -> d.isPowered() + " " + d.getMainNode().isOnline() + " " + d.getInternalInventory().getStackInSlot(0)).toList());
        });
        be.insNetz(AEItemKey.of(Items.COBBLESTONE), 60_000);
        SONST.forEach(i -> be.insNetz(AEItemKey.of(item(i)), 20_000));
        Inhalt.BRUNNEN.forEach(q -> pruefe(be.insNetz(AEFluidKey.of(BuiltInRegistries.FLUID.get(ResourceLocation.parse(q.fluid()))), 3_000_000) == 3_000_000, "Kein Platz für " + q.fluid()));
    }

    /** Gibt den Auftrag ab, sobald ein Prozessor frei ist. Gerechnet wird dafür neu, denn die anderen Aufträge haben das Lager verändert. */
    private static boolean abgeben(GameTestHelper h, WerksBE be, ICraftingSimulationRequester wer, Map.Entry<AEItemKey, Future<ICraftingPlan>> x) {
        var c = be.netz().getCraftingService();
        if (!x.getValue().isDone()) {
            return false;
        }
        var e = c.submitJob(x.getValue().resultNow(), null, null, false, wer.getActionSource());
        if (e.successful()) {
            LOG.info("Tick {}: {} bestellt", h.getTick(), x.getKey().getId());
            return true;
        }
        if (h.getTick() % 20 == 0) {
            x.setValue(c.beginCraftingCalculation(h.getLevel(), wer, x.getKey(), x.getValue().resultNow().finalOutput().amount(), CalculationStrategy.REPORT_MISSING_ITEMS));
        }
        return false;
    }

    @GameTest(template = "anlagen", timeoutTicks = 24_000)
    public static void allesBestellbar(GameTestHelper h) {
        List<WerksBE> werk = werk(h);
        WerksBE be = werk.getFirst();
        IActionSource quelle = IActionSource.ofMachine(be);
        ICraftingSimulationRequester wer = () -> quelle;
        Map<AEItemKey, Integer> ziel = new LinkedHashMap<>();
        Inhalt.HALLEN.forEach(x -> x.preis().forEach(w -> ziel.merge(AEItemKey.of(item(w.item())), w.anzahl(), Integer::sum)));
        Inhalt.HALLEN.forEach(x -> ziel.put(AEItemKey.of(Register.ITEM.get("meister_" + x.id()).get()), 1));
        Map<AEItemKey, Future<ICraftingPlan>> plaene = new LinkedHashMap<>();
        boolean[] los = new boolean[2];
        h.succeedWhen(() -> {
            pruefe(h.getTick() > 60 && be.verbunden() && be.netz().size() > 80, "Netz noch nicht bereit: " + (be.netz() == null ? 0 : be.netz().size()));
            var c = be.netz().getCraftingService();
            if (!los[0]) {
                fuellen(be);
                los[0] = true;
            }
            if (plaene.isEmpty()) {
                pruefe(h.getTick() > 100, "Lager wird gezählt");
                ziel.forEach((k, n) -> {
                    if (be.ausNetz(k, n, true) < n) {
                        plaene.put(k, c.beginCraftingCalculation(h.getLevel(), wer, k, n, CalculationStrategy.REPORT_MISSING_ITEMS));
                    }
                });
            }
            pruefe(plaene.values().stream().allMatch(Future::isDone), "Pläne rechnen noch");
            if (!los[1]) {
                Map<String, Long> fehlt = new TreeMap<>();
                plaene.forEach((k, f) -> {
                    List<String> hier = new ArrayList<>();
                    f.resultNow().missingItems().forEach(e -> {
                        hier.add(e.getKey().getId() + " " + e.getLongValue());
                        fehlt.merge(e.getKey().getId().toString(), e.getLongValue(), Long::sum);
                    });
                    LOG.info("Plan {}: {} Bytes, fehlt {}", k.getId(), f.resultNow().bytes(), hier);
                });
                pruefe(fehlt.isEmpty(), "Es fehlt: " + fehlt);
                los[1] = true;
            }
            plaene.entrySet().removeIf(x -> c.getCpus().stream().anyMatch(cpu -> !cpu.isBusy()) && abgeben(h, be, wer, x));
            List<String> offen = new ArrayList<>();
            ziel.forEach((AEKey k, Integer n) -> {
                long da = be.ausNetz(k, n, true);
                if (da < n) {
                    offen.add(k.getId() + " " + da + "/" + n);
                }
            });
            if (h.getTick() % 1000 == 0) {
                LOG.info("Tick {}: offen {}", h.getTick(), offen);
            }
            // Spätere Aufträge dürfen verbrauchen, was frühere geliefert haben. Fertig ist es, wenn kein Auftrag mehr läuft und alle neun Meisterstücke da sind.
            pruefe(plaene.isEmpty() && !c.isRequestingAny() && offen.stream().noneMatch(x -> x.contains("meister_")), "Offen: " + offen);
            LOG.info("Alles fertig nach {} Ticks", h.getTick());
        });
    }
}
