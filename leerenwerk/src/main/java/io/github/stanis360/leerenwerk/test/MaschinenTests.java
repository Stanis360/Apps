package io.github.stanis360.leerenwerk.test;

import appeng.api.config.Actionable;
import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.crafting.ICraftingSimulationRequester;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.MEStorage;
import appeng.blockentity.storage.DriveBlockEntity;
import io.github.stanis360.leerenwerk.Inhalt;
import io.github.stanis360.leerenwerk.Leerenwerk;
import io.github.stanis360.leerenwerk.anlage.Bohrplan;
import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.maschine.Lager;
import io.github.stanis360.leerenwerk.maschine.MaschinenBE;
import io.github.stanis360.leerenwerk.maschine.MaschinenBlock;
import io.github.stanis360.leerenwerk.maschine.MaschinenMenu;
import io.github.stanis360.leerenwerk.maschine.Rezept;
import io.github.stanis360.leerenwerk.maschine.Rezepte;
import io.github.stanis360.leerenwerk.maschine.Seite;
import io.github.stanis360.leerenwerk.me.MeAnschluss;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import appeng.api.stacks.AEKey;
import net.minecraft.world.level.material.Fluid;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.Future;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Läuft nur mit {@code gradlew runGameTestServer}. */
@GameTestHolder(Leerenwerk.ID)
@PrefixGameTestTemplate(false)
public final class MaschinenTests {
    private static final BlockPos M = new BlockPos(4, 4, 4);

    private MaschinenTests() {}

    private static void pruefe(boolean ok, String text) {
        if (!ok) {
            throw new GameTestAssertException(text);
        }
    }

    private static MaschinenBE setze(GameTestHelper h, BlockPos p, String id, int stufe) {
        h.setBlock(p, Register.MASCHINE.get(id).get().defaultBlockState().setValue(MaschinenBlock.STUFE, stufe));
        MaschinenBE be = h.getBlockEntity(p);
        be.strom.setzen(be.strom.getMaxEnergyStored());
        return be;
    }

    private static int zahl(Lager l, Item i) {
        return l.alles().stream().filter(s -> s.is(i)).mapToInt(ItemStack::getCount).sum();
    }

    private static ResourceLocation rezept(String id) {
        return Leerenwerk.id(id);
    }

    private static Item ae(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:" + id));
    }

    /** Jedes Rezept einmal in seiner Maschine: Es muss mit genau seinen Zutaten anlaufen und genau sein Ergebnis bringen. */
    private static void alleRezepte(GameTestHelper h, int teil) {
        List<String> fehler = new ArrayList<>();
        int anzahl = 0;
        for (int i = teil; i < Inhalt.ALLES.maschinen().size(); i += 3) {
            Inhalt.Maschine art = Inhalt.ALLES.maschinen().get(i);
            for (RecipeHolder<Rezept> r : Rezepte.von(h.getLevel(), art.id())) {
                anzahl++;
                String f = einRezept(h, art, r);
                if (f != null) {
                    fehler.add(r.id().getPath() + ": " + f);
                }
            }
        }
        h.setBlock(M, Blocks.AIR);
        pruefe(anzahl > 50, "Nur " + anzahl + " Rezepte geladen");
        fehler.forEach(f -> Leerenwerk.LOG.error("REZEPTFEHLER {}", f));
        pruefe(fehler.isEmpty(), fehler.size() + " Rezepte gehen nicht, zum Beispiel " + (fehler.isEmpty() ? "" : fehler.getFirst()));
        h.succeed();
    }

    private static String einRezept(GameTestHelper h, Inhalt.Maschine art, RecipeHolder<Rezept> r) {
        h.setBlock(M, Blocks.AIR);
        MaschinenBE be = setze(h, M, art.id(), r.value().mindestStufe());
        for (var p : r.value().proben()) {
            if (p.getItems().length == 0 || !be.proben.dazu(p.getItems()[0].copyWithCount(1), false).isEmpty()) {
                return "Probe passt nicht";
            }
        }
        for (Rezept.Zutat z : r.value().eingaben()) {
            if (z.zutat().getItems().length == 0) {
                return "Zutat gibt es nicht";
            }
            if (!be.rein.dazu(MeAnschluss.vertreter(z.zutat()).copyWithCount(z.anzahl()), false).isEmpty()) {
                return "Zutat passt nicht hinein: " + MeAnschluss.vertreter(z.zutat());
            }
        }
        for (Rezept.Menge m : r.value().fluessigEin()) {
            if (be.tankRein.fill(new FluidStack(m.fluid(), m.menge()), FluidAction.EXECUTE) != m.menge()) {
                return "Flüssigkeit passt nicht hinein";
            }
        }
        for (int t = 0; t < r.value().ticks() + 40; t++) {
            be.tick();
            be.strom.setzen(be.strom.getMaxEnergyStored());
        }
        for (Rezept.Ausgabe a : r.value().ausgaben()) {
            if (a.sicher() && zahl(be.raus, a.item()) < a.anzahl()) {
                return "liefert statt " + a.anzahl() + " " + a.item() + ": " + be.raus.alles() + ", Lage " + be.lage();
            }
        }
        for (Rezept.Menge m : r.value().fluessigAus()) {
            if (be.tankRaus.menge(m.fluid()) != m.menge()) {
                return "liefert zu wenig Flüssigkeit";
            }
        }
        return be.rein.alles().stream().allMatch(ItemStack::isEmpty) ? null : "Es bleibt etwas übrig: " + be.rein.alles();
    }

    @GameTest(template = "anlagen", timeoutTicks = 2000)
    public static void alleRezepteA(GameTestHelper h) {
        alleRezepte(h, 0);
    }

    @GameTest(template = "anlagen", timeoutTicks = 2000)
    public static void alleRezepteB(GameTestHelper h) {
        alleRezepte(h, 1);
    }

    @GameTest(template = "anlagen", timeoutTicks = 2000)
    public static void alleRezepteC(GameTestHelper h) {
        alleRezepte(h, 2);
    }

    /** Ohne ein einziges Rohr: Brecher schiebt in den Ofen, der Ofen in eine Kiste. */
    @GameTest(template = "anlagen", timeoutTicks = 900)
    public static void ketteOhneRohre(GameTestHelper h) {
        MaschinenBE brecher = setze(h, M, "brecher", 1);
        MaschinenBE ofen = setze(h, M.west(), "lichtbogenofen", 1);
        h.setBlock(M.west(2), Blocks.CHEST);
        // Vorne ist Norden, von vorn gesehen liegt Westen rechts.
        int nachWesten = Seite.platz(Direction.NORTH, Direction.WEST);
        brecher.seite(nachWesten, Seite.AUSWERFEN);
        ofen.seite(nachWesten, Seite.AUSWERFEN);
        brecher.rein.dazu(new ItemStack(Items.RAW_IRON, 3), false);
        h.succeedWhen(() -> {
            net.minecraft.world.Container kiste = h.getBlockEntity(M.west(2));
            pruefe(kiste.countItem(Items.IRON_INGOT) == 6, "In der Kiste liegen " + kiste.countItem(Items.IRON_INGOT));
        });
    }

    /** Direkt am Bohrer kommen viele Sorten auf einmal: Alle passen hinein, und keine wartet ewig auf die andere. */
    @GameTest(template = "anlagen", timeoutTicks = 600)
    public static void sortenWechseln(GameTestHelper h) {
        MaschinenBE be = setze(h, M, "brecher", 1);
        for (Item i : List.of(Items.RAW_IRON, Items.RAW_COPPER, Items.RAW_GOLD)) {
            pruefe(be.rein.dazu(new ItemStack(i, 60), false).isEmpty(), i + " passt nicht hinein");
        }
        h.succeedWhen(() -> {
            for (Item i : List.of(Items.RAW_IRON, Items.RAW_COPPER, Items.RAW_GOLD)) {
                pruefe(zahl(be.rein, i) < 60, i + " kommt nicht dran");
            }
        });
    }

    /** Stufe 5 mit vollen Fächern: 256 gleichzeitig, und nichts geht beim Speichern oder Abbauen verloren. */
    @GameTest(template = "anlagen", timeoutTicks = 400)
    public static void grosseMengenUndAbbau(GameTestHelper h) {
        MaschinenBE be = setze(h, M, "walzwerk", 5);
        be.rein.dazu(new ItemStack(Items.IRON_INGOT, 10_000), false);
        be.module.insertItem(0, new ItemStack(Register.item("modul_tempo")), false);
        h.runAfterDelay(35, () -> {
            int fertig = zahl(be.raus, Register.item("platte_eisen"));
            int rest = zahl(be.rein, Items.IRON_INGOT);
            pruefe(fertig >= 256 && fertig % 256 == 0, "Fertig sind " + fertig);
            List<ItemStack> drops = Block.getDrops(be.getBlockState(), h.getLevel(), h.absolutePos(M), be);
            pruefe(drops.size() == 1 && drops.getFirst().getOrDefault(Register.STUFE.get(), 1) == 5, "Es muss genau die Maschine herauskommen");
            // Einmal durch den Speicher und wieder zurück
            ItemStack gepackt = ItemStack.parseOptional(h.getLevel().registryAccess(), (net.minecraft.nbt.CompoundTag) drops.getFirst().save(h.getLevel().registryAccess()));
            h.setBlock(M, Blocks.AIR);
            var p = FakePlayerFactory.getMinecraft(h.getLevel());
            BlockPos ort = h.absolutePos(M);
            ((BlockItem) gepackt.getItem()).place(new BlockPlaceContext(h.getLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND, gepackt, new BlockHitResult(Vec3.atCenterOf(ort), Direction.UP, ort, false)));
            MaschinenBE neu = h.getBlockEntity(M);
            pruefe(neu.stufe() == 5, "Stufe ging verloren");
            pruefe(zahl(neu.rein, Items.IRON_INGOT) == rest && zahl(neu.raus, Register.item("platte_eisen")) == fertig, "Inhalt ging verloren");
            pruefe(neu.module(Register.item("modul_tempo")) == 1, "Modul ging verloren");
            pruefe(neu.laeuft(), "Der angefangene Vorgang ging verloren");
            h.succeed();
        });
    }

    /** Aus einem Fach mit Tausenden darf im Menü nie mehr als ein gewöhnlicher Stapel kommen. */
    @GameTest(template = "anlagen")
    public static void menueMitGrossenStapeln(GameTestHelper h) {
        MaschinenBE be = setze(h, M, "walzwerk", 5);
        be.raus.dazu(new ItemStack(Items.IRON_INGOT, 5000), false);
        be.raus.dazu(new ItemStack(Items.GOLD_INGOT, 70), false);
        var p = FakePlayerFactory.get(h.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "menue"));
        MaschinenMenu m = new MaschinenMenu(1, p.getInventory(), be);
        int fach = -1;
        for (var s : m.eigeneFaecher()) {
            fach = s.getItem().is(Items.IRON_INGOT) ? s.index : fach;
        }
        m.clicked(fach, 0, ClickType.PICKUP, p);
        pruefe(m.getCarried().getCount() == 64, "Am Mauszeiger hängen " + m.getCarried().getCount());
        m.setCarried(new ItemStack(Items.DIRT));
        m.clicked(fach, 0, ClickType.PICKUP, p);
        pruefe(m.getCarried().is(Items.DIRT), "Tausch mit einem großen Stapel darf nicht gehen");
        m.setCarried(ItemStack.EMPTY);
        m.clicked(fach, 0, ClickType.SWAP, p);
        m.clicked(fach, 0, ClickType.QUICK_MOVE, p);
        for (ItemStack s : p.getInventory().items) {
            pruefe(s.getCount() <= 64, "Im Inventar liegen " + s);
        }
        int insgesamt = zahl(be.raus, Items.IRON_INGOT) + p.getInventory().countItem(Items.IRON_INGOT);
        pruefe(insgesamt == 5000 - 64, "Es fehlen Barren: " + insgesamt);
        // Umschalt-Klick aus dem Inventar in den Eingang
        p.getInventory().clearContent();
        p.getInventory().setItem(9, new ItemStack(Items.COPPER_INGOT, 64));
        for (var s : m.slots) {
            if (s.getItem().is(Items.COPPER_INGOT)) {
                m.clicked(s.index, 0, ClickType.QUICK_MOVE, p);
                break;
            }
        }
        pruefe(zahl(be.rein, Items.COPPER_INGOT) == 64 && p.getInventory().isEmpty(), "Umschalt-Klick legt nichts hinein");
        h.succeed();
    }

    @GameTest(template = "anlagen", timeoutTicks = 300)
    public static void wenigStromMachtLangsam(GameTestHelper h) {
        MaschinenBE be = setze(h, M, "walzwerk", 1);
        be.strom.setzen(600);
        be.rein.dazu(new ItemStack(Items.IRON_INGOT, 2), false);
        h.runAfterDelay(200, () -> {
            pruefe(zahl(be.raus, Register.item("platte_eisen")) == 0 && be.lage() == MaschinenBE.Lage.STROM, "Mit halbem Strom darf nichts fertig werden, Lage " + be.lage());
            be.strom.setzen(5000);
            h.runAfterDelay(95, () -> {
                pruefe(zahl(be.raus, Register.item("platte_eisen")) == 2, "Danach muss es weitergehen");
                h.succeed();
            });
        });
    }

    // ------------------------------------------------------------ ME-Netz

    /** Baut Energiezelle, Laufwerk und Prozessor neben die Maschine. */
    private static void netz(GameTestHelper h, BlockPos p) {
        h.setBlock(p, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2:creative_energy_cell")));
        h.setBlock(p.above(), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2:drive")));
        h.setBlock(p.below(), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2:64k_crafting_storage")));
        DriveBlockEntity laufwerk = h.getBlockEntity(p.above());
        laufwerk.getInternalInventory().addItems(new ItemStack(ae("item_storage_cell_64k")));
        laufwerk.getInternalInventory().addItems(new ItemStack(ae("fluid_storage_cell_64k")));
    }

    private static MEStorage lager(MaschinenBE be) {
        return be.me().knoten().getGrid().getStorageService().getInventory();
    }

    private static long da(MaschinenBE be, Item i) {
        return lager(be).extract(AEItemKey.of(i), Long.MAX_VALUE, Actionable.SIMULATE, IActionSource.empty());
    }

    private static BooleanSupplier bestellen(GameTestHelper h, MaschinenBE be, Item was, long menge) {
        IActionSource quelle = IActionSource.ofMachine(be.me());
        @SuppressWarnings("unchecked")
        Future<ICraftingPlan>[] plan = new Future[1];
        boolean[] los = new boolean[1];
        return () -> {
            var herstellung = be.me().knoten().getGrid().getCraftingService();
            if (plan[0] == null) {
                pruefe(herstellung.isCraftable(AEItemKey.of(was)), "Das Netz kennt das Muster nicht");
                ICraftingSimulationRequester wer = () -> quelle;
                plan[0] = herstellung.beginCraftingCalculation(h.getLevel(), wer, AEItemKey.of(was), menge, CalculationStrategy.REPORT_MISSING_ITEMS);
            }
            pruefe(plan[0].isDone(), "Plan rechnet noch");
            if (!los[0]) {
                var ergebnis = herstellung.submitJob(plan[0].resultNow(), null, null, false, quelle);
                pruefe(ergebnis.successful(), "Auftrag abgelehnt: " + ergebnis.errorCode() + ", es fehlt " + plan[0].resultNow().missingItems().keySet());
                los[0] = true;
            }
            return !herstellung.isRequestingAny() && da(be, was) >= menge;
        };
    }

    /** Zwei Maschinen, ein Auftrag: Rohmetall wird über das Netz zu Barren und die Barren zu Platten, ganz ohne ein Muster von Hand. */
    @GameTest(template = "anlagen", timeoutTicks = 900)
    public static void bestellungAutomatisch(GameTestHelper h) {
        MaschinenBE ofen = setze(h, M, "lichtbogenofen", 4);
        MaschinenBE walze = setze(h, M.west(), "walzwerk", 4);
        netz(h, M.east());
        ofen.me().anhaken(rezept("lichtbogenofen/roh_eisen"), true);
        walze.me().anhaken(rezept("walzwerk/platte_eisen"), true);
        BooleanSupplier[] auftrag = new BooleanSupplier[1];
        h.succeedWhen(() -> {
            pruefe(ofen.me().verbunden() && walze.me().verbunden(), "Netz noch nicht bereit");
            if (auftrag[0] == null) {
                lager(ofen).insert(AEItemKey.of(Items.RAW_IRON), 100, Actionable.MODULATE, IActionSource.empty());
                auftrag[0] = bestellen(h, ofen, Register.item("platte_eisen"), 100);
            }
            pruefe(auftrag[0].getAsBoolean(), "Auftrag läuft noch, Platten: " + da(ofen, Register.item("platte_eisen")));
            pruefe(da(ofen, Items.RAW_IRON) == 0 && da(ofen, Items.IRON_INGOT) == 0, "Es bleibt etwas übrig");
        });
    }

    /** Kodierte Muster in der Maschine, auch als Vielfaches und mit Flüssigkeit. */
    @GameTest(template = "anlagen", timeoutTicks = 900)
    public static void bestellungMitEigenemMuster(GameTestHelper h) {
        MaschinenBE be = setze(h, M, "waferschneider", 2);
        netz(h, M.east());
        be.me().art(MeAnschluss.Musterart.EIGENE);
        be.me().muster.insertItem(0, MeAnschluss.schreiben(Rezepte.finde(h.getLevel(), "waferschneider", rezept("waferschneider/wafer")).value(), 3), false);
        be.me().muster.insertItem(1, MeAnschluss.schreiben(Rezepte.finde(h.getLevel(), "walzwerk", rezept("walzwerk/platte_eisen")).value(), 1), false);
        BooleanSupplier[] auftrag = new BooleanSupplier[1];
        h.succeedWhen(() -> {
            pruefe(be.me().verbunden(), "Netz noch nicht bereit");
            if (auftrag[0] == null) {
                lager(be).insert(AEItemKey.of(Register.item("siliziumstab")), 6, Actionable.MODULATE, IActionSource.empty());
                lager(be).insert(AEFluidKey.of(Fluids.WATER), 600, Actionable.MODULATE, IActionSource.empty());
                auftrag[0] = bestellen(h, be, Register.item("wafer"), 36);
            }
            pruefe(auftrag[0].getAsBoolean(), "Auftrag läuft noch");
            pruefe(be.zustand(h.getLevel().registryAccess()).getInt("unbrauchbar") == 1, "Das falsche Muster muss auffallen");
        });
    }

    /** Ein Pattern Provider zwischen zwei Maschinen, die beide Kupferbarren nehmen: Nur die richtige bekommt sie. */
    @GameTest(template = "anlagen", timeoutTicks = 900)
    public static void providerTrifftDieRichtige(GameTestHelper h) {
        MaschinenBE walze = setze(h, M, "walzwerk", 1);
        BlockPos p = M.south();
        h.setBlock(p, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2:pattern_provider")));
        MaschinenBE draht = setze(h, p.south(), "drahtzieher", 1);
        netz(h, M.east());
        appeng.blockentity.crafting.PatternProviderBlockEntity provider = h.getBlockEntity(p);
        provider.getLogic().getPatternInv().addItems(MeAnschluss.schreiben(Rezepte.finde(h.getLevel(), "drahtzieher", rezept("drahtzieher/draht_kupfer")).value(), 1));
        BooleanSupplier[] auftrag = new BooleanSupplier[1];
        h.succeedWhen(() -> {
            pruefe(walze.me().verbunden() && draht.me().verbunden(), "Netz noch nicht bereit");
            if (auftrag[0] == null) {
                lager(walze).insert(AEItemKey.of(Items.COPPER_INGOT), 5, Actionable.MODULATE, IActionSource.empty());
                auftrag[0] = bestellen(h, walze, Register.item("draht_kupfer"), 10);
            }
            pruefe(auftrag[0].getAsBoolean(), "Auftrag läuft noch");
            pruefe(da(walze, Register.item("platte_kupfer")) == 0, "Das Walzwerk hat mitgenascht");
        });
    }

    /** Vorrat halten: Die Maschine füllt von selbst auf und hört dann auf. */
    @GameTest(template = "anlagen", timeoutTicks = 900)
    public static void vorratHalten(GameTestHelper h) {
        MaschinenBE be = setze(h, M, "walzwerk", 2);
        netz(h, M.east());
        be.me().vorrat(rezept("walzwerk/platte_kupfer"), 50);
        boolean[] voll = new boolean[1];
        h.succeedWhen(() -> {
            pruefe(be.me().verbunden(), "Netz noch nicht bereit");
            if (!voll[0]) {
                lager(be).insert(AEItemKey.of(Items.COPPER_INGOT), 200, Actionable.MODULATE, IActionSource.empty());
                voll[0] = true;
            }
            pruefe(da(be, Register.item("platte_kupfer")) == 50 && !be.beschaeftigt() && da(be, Items.COPPER_INGOT) == 150, "Platten: " + da(be, Register.item("platte_kupfer")));
        });
    }

    /** Alle Rezepte lassen sich als Muster anbieten, und das Muster führt zurück zum selben Rezept. */
    @GameTest(template = "anlagen")
    public static void musterPassenZuRezepten(GameTestHelper h) {
        Set<String> fehler = new HashSet<>();
        for (Inhalt.Maschine art : Inhalt.ALLES.maschinen()) {
            for (RecipeHolder<Rezept> r : Rezepte.von(h.getLevel(), art.id())) {
                ItemStack m = MeAnschluss.schreiben(r.value(), 4);
                if (m.isEmpty() || appeng.api.crafting.PatternDetailsHelper.decodePattern(m, h.getLevel()) == null) {
                    fehler.add(r.id().getPath());
                }
            }
        }
        pruefe(fehler.isEmpty(), "Kein Muster für " + fehler);
        h.succeed();
    }

    /** Hunderte Maschinen dürfen den Server nicht bremsen: Ein Tick einer arbeitenden Maschine bleibt weit unter 20 Mikrosekunden. */
    @GameTest(template = "anlagen", timeoutTicks = 400)
    public static void rechenzeit(GameTestHelper h) {
        MaschinenBE be = setze(h, M, "lichtbogenofen", 5);
        long dauer = 0;
        for (int i = 0; i < 60_000; i++) {
            if (i % 500 == 0) {
                be.rein.dazu(new ItemStack(Items.RAW_IRON, 5000), false);
                be.raus.alles().replaceAll(x -> ItemStack.EMPTY);
                be.strom.setzen(be.strom.getMaxEnergyStored());
            }
            long t = System.nanoTime();
            be.tick();
            dauer += i < 20_000 ? 0 : System.nanoTime() - t;
        }
        double mikro = dauer / 40_000d / 1000;
        Leerenwerk.LOG.info("RECHENZEIT je Tick {} Mikrosekunden", mikro);
        pruefe(mikro < 20, "Ein Tick dauert " + mikro + " Mikrosekunden");
        h.succeed();
    }

    /** Alle Maschinen an einem Netz, überall „Alle“ angehakt. Rohstoffe legt erst {@link #rohstoffe} hinein. */
    private static List<MaschinenBE> fabrik(GameTestHelper h) {
        List<MaschinenBE> alle = new ArrayList<>();
        for (int i = 0; i < Inhalt.ALLES.maschinen().size(); i++) {
            MaschinenBE be = setze(h, new BlockPos(1 + i % 6, 2 + i / 6, 4), Inhalt.ALLES.maschinen().get(i).id(), 5);
            for (int m = 0; m < 4; m++) {
                be.module.insertItem(m, new ItemStack(Register.item("modul_tempo")), false);
            }
            be.alleAnhaken(true);
            alle.add(be);
        }
        netz(h, new BlockPos(1, 3, 3));
        DriveBlockEntity laufwerk = h.getBlockEntity(new BlockPos(1, 4, 3));
        for (int i = 0; i < 4; i++) {
            laufwerk.getInternalInventory().addItems(new ItemStack(ae("item_storage_cell_256k")));
        }
        for (int i = 0; i < 6; i++) {
            h.setBlock(new BlockPos(2 + i, 3, 3), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2:64k_crafting_storage")));
        }
        return alle;
    }

    /** Alles, was Bohrer, Kran und Nebelfänger bringen, dazu was nur mit einer Probe wächst oder aus der Werkbank kommt. */
    private static void rohstoffe(MaschinenBE be) {
        Set<Item> funde = new LinkedHashSet<>(Bohrplan.kranChancen().keySet());
        for (int s = 0; s < Bohrplan.schichten().size(); s++) {
            funde.addAll(Bohrplan.chancen(s, null).keySet());
        }
        funde.addAll(List.of(Items.OAK_LOG, Items.WHEAT, Items.BONE, Items.SAND, Items.SUGAR_CANE, Items.MAGENTA_DYE, Items.GLASS,
                Items.OAK_LEAVES, Items.KELP, Items.CARROT, Items.CHORUS_FRUIT, Items.LIME_DYE, Items.PURPLE_DYE, Items.WHITE_DYE, Items.DANDELION, Items.POPPY, Items.SUGAR,
                Items.RED_MUSHROOM, Items.BROWN_MUSHROOM, Items.COD, Items.INK_SAC, Items.COAL, Items.ROTTEN_FLESH, Items.DIAMOND_BLOCK, ae("cell_component_256k")));
        for (Item i : funde) {
            lager(be).insert(AEItemKey.of(i), 60_000, Actionable.MODULATE, IActionSource.empty());
        }
        for (Fluid f : List.of(Fluids.WATER, Fluids.LAVA, Register.FLUID.get("leerennebel").get())) {
            lager(be).insert(AEFluidKey.of(f), 4_000_000, Actionable.MODULATE, IActionSource.empty());
        }
    }

    /** Aus Bohrfunden, Wasser und Nebel muss mit einer einzigen Bestellung ein Nullkern entstehen. */
    @GameTest(template = "anlagen", timeoutTicks = 4000, batch = "fabrik")
    public static void ganzeFabrik(GameTestHelper h) {
        List<MaschinenBE> alle = fabrik(h);
        BooleanSupplier[] auftrag = new BooleanSupplier[1];
        h.succeedWhen(() -> {
            alle.forEach(b -> b.strom.setzen(b.strom.getMaxEnergyStored()));
            pruefe(alle.stream().allMatch(b -> b.me().verbunden()), "Netz noch nicht bereit");
            if (auftrag[0] == null) {
                rohstoffe(alle.getFirst());
                auftrag[0] = bestellen(h, alle.getFirst(), Register.item("nullkern"), 1);
            }
            pruefe(auftrag[0].getAsBoolean(), "Der Nullkern ist noch nicht fertig. Offen: " + offen(alle.getFirst()));
        });
    }

    /** Jeder Stoff, den eine Maschine ohne Probe herstellt und der nicht schon im Lager liegt, muss sich ohne fehlende Zutaten planen lassen. */
    @GameTest(template = "anlagen", timeoutTicks = 4000, batch = "bestellbar")
    public static void allesBestellbar(GameTestHelper h) {
        List<MaschinenBE> alle = fabrik(h);
        Map<AEKey, Future<ICraftingPlan>> plaene = new LinkedHashMap<>();
        h.succeedWhen(() -> {
            pruefe(alle.stream().allMatch(b -> b.me().verbunden()), "Netz noch nicht bereit");
            var herstellung = alle.getFirst().me().knoten().getGrid().getCraftingService();
            if (plaene.isEmpty()) {
                rohstoffe(alle.getFirst());
                IActionSource quelle = IActionSource.ofMachine(alle.getFirst().me());
                for (AEKey k : herstellung.getCraftables(k -> true)) {
                    plaene.put(k, herstellung.beginCraftingCalculation(h.getLevel(), () -> quelle, k, 1, CalculationStrategy.REPORT_MISSING_ITEMS));
                }
            }
            pruefe(plaene.size() > 200, "Das Netz kennt nur " + plaene.size() + " Stoffe");
            pruefe(plaene.values().stream().allMatch(Future::isDone), "Pläne rechnen noch");
            List<String> fehlt = new ArrayList<>();
            plaene.forEach((k, p) -> {
                if (lager(alle.getFirst()).getAvailableStacks().get(k) == 0 && !p.resultNow().missingItems().isEmpty()) {
                    fehlt.add(k + " braucht " + p.resultNow().missingItems().keySet());
                }
            });
            pruefe(fehlt.isEmpty(), "Nicht bestellbar: " + String.join("; ", fehlt));
        });
    }

    /** Worauf der laufende Auftrag wartet und was er noch verschicken will. */
    private static String offen(MaschinenBE be) {
        StringBuilder text = new StringBuilder();
        for (var cpu : be.me().knoten().getGrid().getCraftingService().getCpus()) {
            if (cpu instanceof appeng.me.cluster.implementations.CraftingCPUCluster c) {
                var alles = new appeng.api.stacks.KeyCounter();
                c.craftingLogic.getAllItems(alles);
                for (var e : alles) {
                    long wartet = c.craftingLogic.getWaitingFor(e.getKey());
                    long geplant = c.craftingLogic.getPendingOutputs(e.getKey());
                    long da = c.craftingLogic.getStored(e.getKey());
                    if (wartet > 0 || geplant > 0 || da > 0) {
                        text.append("da ").append(da).append(' ').append(e.getKey()).append(" wartet ").append(wartet).append(" geplant ").append(geplant).append("; ");
                    }
                }
            }
        }
        return text.toString();
    }
}
