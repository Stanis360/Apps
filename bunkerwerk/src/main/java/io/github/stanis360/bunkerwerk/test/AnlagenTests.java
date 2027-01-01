package io.github.stanis360.bunkerwerk.test;

import appeng.api.config.Actionable;
import appeng.api.networking.IGridNode;
import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.crafting.ICraftingSimulationRequester;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.util.AEColor;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEParts;
import io.github.stanis360.bunkerwerk.Bunkerwerk;
import io.github.stanis360.bunkerwerk.Inhalt;
import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.anlage.AkkuBE;
import io.github.stanis360.bunkerwerk.anlage.AnlagenBE;
import io.github.stanis360.bunkerwerk.anlage.AnlagenRegister;
import io.github.stanis360.bunkerwerk.anlage.Anlagen;
import io.github.stanis360.bunkerwerk.anlage.AnlagenteilBlock;
import io.github.stanis360.bunkerwerk.anlage.BohrerBE;
import io.github.stanis360.bunkerwerk.anlage.BrunnenBE;
import io.github.stanis360.bunkerwerk.anlage.FoerderBE;
import io.github.stanis360.bunkerwerk.anlage.PlasmaBE;
import io.github.stanis360.bunkerwerk.anlage.Preise;
import io.github.stanis360.bunkerwerk.anlage.SchwungradBE;
import io.github.stanis360.bunkerwerk.anlage.TankBE;
import io.github.stanis360.bunkerwerk.anlage.VerbrennerBE;
import io.github.stanis360.bunkerwerk.anlage.WeltmaschineBE;
import io.github.stanis360.bunkerwerk.item.AusbauItem;
import io.github.stanis360.bunkerwerk.leitung.LeitungBE;
import io.github.stanis360.bunkerwerk.leitung.Modus;
import io.github.stanis360.bunkerwerk.maschine.Lager;
import io.github.stanis360.bunkerwerk.maschine.MaschinenBE;
import io.github.stanis360.bunkerwerk.maschine.Rezept;
import io.github.stanis360.bunkerwerk.maschine.Rezepte;
import io.github.stanis360.bunkerwerk.me.Angebot;
import io.github.stanis360.bunkerwerk.me.WerksBE;
import io.github.stanis360.bunkerwerk.me.Zustand;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Future;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Läuft nur mit {@code gradlew runGameTestServer}. */
@GameTestHolder(Bunkerwerk.ID)
@PrefixGameTestTemplate(false)
public final class AnlagenTests {
    private static final String LEER = "anlagen";
    private static final BlockPos M = new BlockPos(6, 3, 6);

    private AnlagenTests() {}

    private static void pruefe(boolean ok, String text) {
        if (!ok) {
            throw new GameTestAssertException(text);
        }
    }

    // ------------------------------------------------------------ Helfer

    @SuppressWarnings("unchecked")
    private static <T extends AnlagenBE> T stelle(GameTestHelper h, String id, BlockPos p, int stufe) {
        T be = (T) Anlagen.aufstellen(h.getLevel(), id, h.absolutePos(p), Direction.NORTH);
        be.stufe(stufe);
        return be;
    }

    private static MaschinenBE maschine(GameTestHelper h, String id, BlockPos p) {
        h.setBlock(p, Register.MASCHINEN.get(id).get());
        return h.getBlockEntity(p);
    }

    private static void kabel(GameTestHelper h, BlockPos p) {
        pruefe(PartHelper.setPart(h.getLevel(), h.absolutePos(p), null, null, AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT)) != null, "Kabel ließ sich nicht setzen");
    }

    private static IGridNode kabelKnoten(GameTestHelper h, BlockPos p) {
        return PartHelper.getPartHost(h.getLevel(), h.absolutePos(p)).getPart((Direction) null).getGridNode();
    }

    private static ServerPlayer spieler(GameTestHelper h, boolean kreativ) {
        ServerPlayer p = new FakePlayer(h.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "pruefer"));
        p.setGameMode(kreativ ? GameType.CREATIVE : GameType.SURVIVAL);
        Vec3 o = h.absoluteVec(new Vec3(0.5, 1, 0.5));
        p.setPos(o.x, o.y, o.z);
        return p;
    }

    private static Item item(String id) {
        return Register.ITEM.get(id).get();
    }

    private static net.minecraft.world.level.material.Fluid fluid(String id) {
        return Register.FLUID.get(id).get();
    }

    private static int zahl(Lager l) {
        int n = 0;
        for (int i = 0; i < l.getSlots(); i++) {
            n += l.getStackInSlot(i).getCount();
        }
        return n;
    }

    private static List<BlockPos> hof(BlockPos m) {
        List<BlockPos> l = new ArrayList<>();
        for (Direction d : Direction.values()) {
            for (BlockPos p : BlockPos.betweenClosed(m.offset(-1, -1, -1), m.offset(1, 1, 1))) {
                if (p.subtract(m).get(d.getAxis()) == d.getAxisDirection().getStep()) {
                    l.add(p.relative(d));
                }
            }
        }
        return l;
    }

    private static void laufwerk(GameTestHelper h, BlockPos p) {
        h.setBlock(p, AEBlocks.DRIVE.block());
        DriveBlockEntity d = h.getBlockEntity(p);
        d.getInternalInventory().addItems(AEItems.ITEM_CELL_64K.stack());
        d.getInternalInventory().addItems(AEItems.FLUID_CELL_64K.stack());
    }

    private static long imNetz(WerksBE be, AEKey k) {
        return be.ausNetz(k, Long.MAX_VALUE, true);
    }

    // ------------------------------------------------------------ Netz an der Hülle

    private static void alleKabel(GameTestHelper h, AnlagenBE be) {
        IGridNode wir = be.knoten().getNode();
        pruefe(wir != null, "Die Anlage hat keinen Knoten");
        for (BlockPos p : hof(M)) {
            pruefe(kabelKnoten(h, p).getConnections().stream().filter(v -> v.getOtherSide(kabelKnoten(h, p)) == wir).count() == 1, "Kabel ohne Anschluss bei " + p.subtract(M));
        }
        pruefe(wir.getConnections().size() == 54, "Verbindungen: " + wir.getConnections().size());
        pruefe(wir.getConnections().stream().allMatch(v -> v.a() != v.b()), "Mit sich selbst verbunden");
    }

    @GameTest(template = LEER)
    public static void kabelNachDerAnlage(GameTestHelper h) {
        AnlagenBE be = stelle(h, "schwungrad", M, 1);
        h.runAfterDelay(4, () -> hof(M).forEach(p -> kabel(h, p)));
        h.runAfterDelay(10, () -> {
            alleKabel(h, be);
            h.succeed();
        });
    }

    @GameTest(template = LEER)
    public static void kabelVorDerAnlage(GameTestHelper h) {
        hof(M).forEach(p -> kabel(h, p));
        h.runAfterDelay(4, () -> stelle(h, "schwungrad", M, 1));
        h.runAfterDelay(10, () -> {
            AnlagenBE be = h.getBlockEntity(M);
            alleKabel(h, be);
            // Ändert sich ein Kabel oder die Anlage, bleibt alles verbunden
            be.stufe(3);
            be.knoten().setGridColor(AEColor.TRANSPARENT);
            h.setBlock(M.offset(0, 0, -2), Blocks.AIR);
            pruefe(be.knoten().getNode().getConnections().size() == 53, "Nach dem Abbau eines Kabels: " + be.knoten().getNode().getConnections().size());
            h.succeed();
        });
    }

    @GameTest(template = LEER)
    public static void anlagenUndMaschinenOhneKabel(GameTestHelper h) {
        AnlagenBE a = stelle(h, "schwungrad", new BlockPos(3, 2, 6), 1);
        AnlagenBE b = stelle(h, "erdwaerme", new BlockPos(6, 2, 6), 1);
        AkkuBE akku = stelle(h, "akku", new BlockPos(8, 3, 7), 1);
        h.runAfterDelay(8, () -> {
            pruefe(a.netz() == b.netz() && b.netz() == akku.netz() && a.netz().size() == 3, "Was sich berührt, muss ein Netz sein");
            pruefe(a.knoten().getNode().getConnections().size() == 1, "Zwei Anlagen verbinden sich genau einmal");
            h.succeed();
        });
    }

    // ------------------------------------------------------------ Strom

    @GameTest(template = LEER, timeoutTicks = 400)
    public static void schwungradAkkuMaschine(GameTestHelper h) {
        SchwungradBE rad = stelle(h, "schwungrad", new BlockPos(3, 2, 6), 1);
        rad.brennstoff.insertItem(0, new ItemStack(Items.COAL, 4), false);
        for (int x = 5; x <= 7; x++) {
            kabel(h, new BlockPos(x, 3, 7));
        }
        AkkuBE akku = stelle(h, "akku", new BlockPos(7, 4, 7), 1);
        MaschinenBE brecher = maschine(h, "brecher", new BlockPos(8, 3, 7));
        brecher.ein.insertItem(0, new ItemStack(Items.RAW_IRON, 3), false);
        h.succeedWhen(() -> {
            pruefe(brecher.aus.getStackInSlot(0).is(item("bruch_eisen")) && brecher.aus.getStackInSlot(0).getCount() == 6, "Noch nicht gebrochen: " + brecher.meldung().getString());
            pruefe(akku.strom.menge() > 0 && rad.strom.menge() == 0, "Der Strom liegt nicht im Akku");
            pruefe(rad.zustand() == Zustand.LAEUFT && rad.drehzahl() > 0, "Das Rad steht");
        });
    }

    @GameTest(template = LEER, timeoutTicks = 100)
    public static void schwungradZahlen(GameTestHelper h) {
        SchwungradBE rad = stelle(h, "schwungrad", M, 1);
        rad.brennstoff.insertItem(0, new ItemStack(Items.COAL, 2), false);
        CompoundTag t = rad.saveCustomOnly(h.getLevel().registryAccess());
        t.putDouble("drehzahl", 1);
        rad.loadCustomOnly(t, h.getLevel().registryAccess());
        h.runAfterDelay(20, () -> {
            pruefe(rad.leistung() == 160, "Volle Drehzahl gibt 160 FE/t, nicht " + rad.leistung());
            pruefe(rad.brennstoff.getStackInSlot(0).getCount() == 1, "Kohle hält zu kurz");
        });
        h.runAfterDelay(110 - 20, () -> {
            // Der Puffer ist voll, nichts nimmt Strom ab: es brennt nichts weiter
            rad.strom.setzen(rad.strom.fassung());
        });
        h.runAfterDelay(95, () -> {
            pruefe(rad.leistung() == 0 && rad.zustand() == Zustand.BEREIT, "Ohne Bedarf muss es sparen");
            h.succeed();
        });
    }

    @GameTest(template = LEER, timeoutTicks = 400)
    public static void meNetzLaeuftNurMitAkku(GameTestHelper h) {
        BlockPos k = new BlockPos(6, 2, 6);
        laufwerk(h, k.west());
        kabel(h, k);
        MaschinenBE m = maschine(h, "brecher", k.north());
        h.runAfterDelay(60, () -> {
            pruefe(!m.verbunden(), "Ohne Akku darf das Netz nicht laufen");
            AkkuBE a = stelle(h, "akku", k.east(), 1);
            a.strom.setzen(500_000);
        });
        h.runAfterDelay(140, () -> {
            pruefe(m.verbunden(), "Mit Akku muss das Netz laufen");
            AkkuBE a = h.getBlockEntity(k.east());
            pruefe(a.strom.menge() < 500_000 && a.strom.menge() > 450_000, "Das Netz zieht aus dem Akku, da sind " + a.strom.menge());
            a.strom.setzen(0);
        });
        h.runAfterDelay(260, () -> {
            pruefe(!m.verbunden(), "Leerer Akku, das Netz muss stehen");
            AkkuBE a = h.getBlockEntity(k.east());
            a.strom.setzen(500_000);
        });
        h.runAfterDelay(340, () -> {
            pruefe(m.verbunden(), "Wieder geladen, das Netz muss laufen");
            h.succeed();
        });
    }

    // ------------------------------------------------------------ Bestellungen

    private static void bestelle(GameTestHelper h, WerksBE be, AEItemKey was, int n, Runnable vorher) {
        IActionSource quelle = IActionSource.ofMachine(be);
        @SuppressWarnings("unchecked")
        Future<ICraftingPlan>[] plan = new Future[1];
        boolean[] los = new boolean[2];
        h.succeedWhen(() -> {
            pruefe(be.verbunden(), "Netz noch nicht bereit");
            var netz = be.netz();
            if (!los[1]) {
                los[1] = true;
                vorher.run();
            }
            if (plan[0] == null) {
                pruefe(netz.getCraftingService().isCraftable(was), "Das Netz kennt das Muster nicht");
                pruefe(!netz.getCraftingService().getCpus().isEmpty(), "Kein Prozessor");
                ICraftingSimulationRequester wer = () -> quelle;
                plan[0] = netz.getCraftingService().beginCraftingCalculation(h.getLevel(), wer, was, n, CalculationStrategy.REPORT_MISSING_ITEMS);
            }
            pruefe(plan[0].isDone(), "Plan rechnet noch");
            if (!los[0]) {
                pruefe(plan[0].resultNow().missingItems().isEmpty(), "Es fehlt: " + plan[0].resultNow().missingItems());
                var e = netz.getCraftingService().submitJob(plan[0].resultNow(), null, null, false, quelle);
                pruefe(e.successful(), "Auftrag abgelehnt: " + e.errorCode());
                los[0] = true;
            }
            pruefe(imNetz(be, was) >= n, "Erst " + imNetz(be, was) + " von " + n);
            pruefe(!netz.getCraftingService().isRequestingAny(), "Der Auftrag ist nicht zu Ende");
        });
    }

    @GameTest(template = LEER, timeoutTicks = 900)
    public static void bestellungLaeuftDurch(GameTestHelper h) {
        BlockPos k = new BlockPos(6, 2, 6);
        kabel(h, k);
        laufwerk(h, k.west());
        AkkuBE a = stelle(h, "akku", k.east(), 1);
        a.strom.setzen(900_000);
        h.setBlock(k.above(), AEBlocks.CRAFTING_STORAGE_16K.block());
        maschine(h, "brecher", k.north());
        MaschinenBE ofen = maschine(h, "lichtbogenofen", k.south());
        bestelle(h, ofen, AEItemKey.of(Items.IRON_INGOT), 8, () -> ofen.insNetz(AEItemKey.of(Items.RAW_IRON), 4));
    }

    @GameTest(template = LEER, timeoutTicks = 900)
    public static void weltmaschineBestellung(GameTestHelper h) {
        WeltmaschineBE w = stelle(h, "weltmaschine", M, 1);
        w.faecher.insertItem(0, new ItemStack(Items.DIAMOND), false);
        laufwerk(h, M.north(2));
        AkkuBE a = stelle(h, "akku", M.north(2).east(), 3);
        a.strom.setzen(a.strom.fassung());
        h.setBlock(M.north(2).west(), AEBlocks.CRAFTING_STORAGE_1K.block());
        bestelle(h, w, AEItemKey.of(Items.DIAMOND), 5, () -> {});
    }

    // ------------------------------------------------------------ Weltmaschine

    @GameTest(template = LEER, timeoutTicks = 300)
    public static void weltmaschineVonHand(GameTestHelper h) {
        WeltmaschineBE w = stelle(h, "weltmaschine", M, 1);
        for (Item i : List.of(Items.COMMAND_BLOCK, Items.BEDROCK, Items.BARRIER, Items.DEBUG_STICK, Items.LIGHT, AEBlocks.CREATIVE_ENERGY_CELL.asItem(), Register.BLOCK.get("weltmaschine").asItem())) {
            pruefe(w.faecher.insertItem(0, new ItemStack(i), true).getCount() == 1, "Muss gesperrt sein: " + i);
        }
        ItemStack kiste = new ItemStack(Items.SHULKER_BOX);
        kiste.set(DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND))));
        pruefe(!Preise.erlaubt(kiste) && Preise.erlaubt(new ItemStack(Items.SHULKER_BOX)), "Kisten nur leer");
        long eisen = Preise.von(h.getLevel(), new ItemStack(Items.IRON_INGOT));
        long diamant = Preise.von(h.getLevel(), new ItemStack(Items.DIAMOND));
        long chip = Preise.von(h.getLevel(), new ItemStack(item("schaltkreis_5")));
        long stern = Preise.von(h.getLevel(), new ItemStack(Items.NETHER_STAR));
        LOG.info("Preise: Eisen {}, Diamant {}, Schaltkreis 5 {}, Netherstern {}, Meister {}", eisen, diamant, chip, stern,
                Preise.von(h.getLevel(), new ItemStack(item("meister_hochtechnik"))));
        pruefe(eisen < diamant && diamant < chip && diamant < stern, "Preise nach Seltenheit: " + eisen + ", " + diamant + ", " + chip + ", " + stern);
        w.faecher.insertItem(2, new ItemStack(Items.IRON_INGOT), false);
        w.strom.setzen(eisen * 10);
        pruefe(w.bestellen(2, 10), "Bestellung abgelehnt");
        h.succeedWhen(() -> {
            ItemStack s = w.faecher.getStackInSlot(9);
            pruefe(s.is(Items.IRON_INGOT) && s.getCount() == 10, "Es fehlt noch: " + s);
            pruefe(w.strom.menge() == 0, "Preis stimmt nicht, übrig " + w.strom.menge());
        });
    }

    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();

    @GameTest(template = LEER)
    public static void weltmaschineSteht(GameTestHelper h) {
        stelle(h, "weltmaschine", M, 1);
        ServerPlayer p = spieler(h, false);
        for (BlockPos q : List.of(M, M.above(), M.offset(1, 1, 1))) {
            BlockPos a = h.absolutePos(q);
            pruefe(h.getLevel().getBlockState(a).getDestroyProgress(p, h.getLevel(), a) == 0, "Abbaubar bei " + q);
        }
        h.getLevel().explode(null, h.absolutePos(M).getX(), h.absolutePos(M).getY() + 2.5, h.absolutePos(M).getZ(), 6, net.minecraft.world.level.Level.ExplosionInteraction.TNT);
        h.assertBlockPresent(Register.BLOCK.get("weltmaschine").get(), M);
        h.assertBlockPresent(AnlagenRegister.TEIL.get(), M.above());
        h.succeed();
    }

    // ------------------------------------------------------------ Rohstoffe

    @GameTest(template = LEER)
    public static void funde(GameTestHelper h) {
        List<Inhalt.Fund> alle = new ArrayList<>(Inhalt.SCHROTT);
        Inhalt.BOHRER.forEach(b -> alle.addAll(b.funde()));
        alle.forEach(f -> pruefe(FoerderBE.item(f) != Items.AIR, "Unbekannt: " + f.item()));
        for (String i : List.of("plasmazelle")) {
            pruefe(Register.ITEM.containsKey(i), "Fehlt: " + i);
        }
        for (String i : List.of("rohoel", "diesel", "biooel", "wasserstoff", "erdgas")) {
            pruefe(Register.FLUID.containsKey(i), "Fehlt: " + i);
        }
        h.succeed();
    }

    private static void wand(GameTestHelper h, BlockPos m) {
        BlockPos.betweenClosed(m.offset(-1, -1, 0), m.offset(1, 1, 0)).forEach(p -> h.setBlock(p, Blocks.STONE));
    }

    @GameTest(template = LEER, timeoutTicks = 300)
    public static void bohrerSchichten(GameTestHelper h) {
        BohrerBE b = stelle(h, "tunnelbohrer", M, 1);
        b.strom.setzen(b.strom.fassung());
        h.runAfterDelay(45, () -> {
            pruefe(b.zustand() == Zustand.FEHLT, "Ohne Stein darf er nicht bohren");
            wand(h, M.north(2));
            CompoundTag t = b.saveCustomOnly(h.getLevel().registryAccess());
            t.putDouble("tunnel", 95.999);
            t.putInt("stufe", 5);
            t.remove("lager");
            b.loadCustomOnly(t, h.getLevel().registryAccess());
            b.strom.setzen(b.strom.fassung());
            pruefe(b.offen() == 2, "Schicht bei 95 Blöcken: " + b.offen());
        });
        h.runAfterDelay(130, () -> {
            pruefe(b.offen() == 3 && b.laenge() >= 96, "Er muss Schicht 4 erreichen, Tunnel " + b.laenge());
            pruefe(b.zustand() == Zustand.LAEUFT && zahl(b.aus) >= 256, "Funde: " + zahl(b.aus) + " " + b.zustand());
            b.waehlen(0);
            for (int i = 0; i < b.aus.getSlots(); i++) {
                b.aus.setStackInSlot(i, ItemStack.EMPTY);
            }
            b.strom.setzen(b.strom.fassung());
        });
        int[] lang = new int[1];
        h.runAfterDelay(131, () -> lang[0] = b.laenge());
        h.runAfterDelay(200, () -> {
            List<Item> erlaubt = Inhalt.BOHRER.getFirst().funde().stream().map(FoerderBE::item).toList();
            for (int i = 0; i < b.aus.getSlots(); i++) {
                ItemStack s = b.aus.getStackInSlot(i);
                pruefe(s.isEmpty() || erlaubt.contains(s.getItem()), "In Schicht 1 gibt es kein " + s);
            }
            pruefe(zahl(b.aus) > 0 && b.laenge() == lang[0], "In einer festen Schicht wächst der Tunnel nicht");
            h.succeed();
        });
    }

    @GameTest(template = LEER, timeoutTicks = 200)
    public static void bohrerTempo(GameTestHelper h) {
        wand(h, M.north(2));
        BohrerBE b = stelle(h, "tunnelbohrer", M, 1);
        b.strom.setzen(b.strom.fassung());
        long vorher = b.strom.menge();
        h.runAfterDelay(161, () -> {
            pruefe(zahl(b.aus) == 8, "Stufe 1 bringt einen Fund je Sekunde, nach 8 s sind es " + zahl(b.aus));
            long je = (vorher - b.strom.menge()) / 161;
            pruefe(je >= 39 && je <= 41, "Strom je Tick " + je);
            h.succeed();
        });
    }

    @GameTest(template = LEER, timeoutTicks = 200)
    public static void brunnenQuellen(GameTestHelper h) {
        BrunnenBE b = stelle(h, "tiefbrunnen", M, 5);
        b.strom.setzen(b.strom.fassung());
        h.runAfterDelay(25, () -> {
            pruefe(b.fluide().drain(1_000_000, FluidAction.SIMULATE).getFluid() == Fluids.WATER, "Wasser kommt sofort");
            b.waehlen(1);
            pruefe(!b.offen(1), "Öl erst nach dem Bohren");
            b.strom.setzen(b.strom.fassung());
        });
        h.runAfterDelay(140, () -> {
            pruefe(b.offen(1) && !b.fluide().drain(new FluidStack(fluid("rohoel"), 1000), FluidAction.SIMULATE).isEmpty(), "Kein Öl");
            h.succeed();
        });
    }

    // ------------------------------------------------------------ Brennstoffe

    @GameTest(template = LEER, timeoutTicks = 200)
    public static void dieselUndGas(GameTestHelper h) {
        VerbrennerBE d = stelle(h, "dieselblock", new BlockPos(3, 2, 6), 1);
        VerbrennerBE g = stelle(h, "gasturbine", new BlockPos(9, 2, 6), 1);
        pruefe(d.tank.fill(new FluidStack(fluid("wasserstoff"), 1000), FluidAction.EXECUTE) == 0, "Diesel nimmt kein Gas");
        pruefe(g.tank.fill(new FluidStack(fluid("rohoel"), 1000), FluidAction.EXECUTE) == 0, "Die Turbine nimmt kein Öl");
        d.tank.fill(new FluidStack(fluid("rohoel"), 1000), FluidAction.EXECUTE);
        g.tank.fill(new FluidStack(fluid("erdgas"), 1000), FluidAction.EXECUTE);
        h.runAfterDelay(10, () -> {
            pruefe(d.leistung() == 480 && g.leistung() == 2000, "Leistung " + d.leistung() + " und " + g.leistung());
            h.succeed();
        });
    }

    @GameTest(template = LEER, timeoutTicks = 200)
    public static void plasmaZuendet(GameTestHelper h) {
        PlasmaBE p = stelle(h, "plasmakraftwerk", M, 1);
        p.zellen.insertItem(0, new ItemStack(item("plasmazelle"), 2), false);
        p.tank.fill(new FluidStack(fluid("wasserstoff"), 16_000), FluidAction.EXECUTE);
        h.runAfterDelay(5, () -> {
            pruefe(p.zustand() == Zustand.KEIN_STROM, "Ohne Zündstrom läuft nichts: " + p.zustand());
            p.energie().receiveEnergy(Integer.MAX_VALUE, false);
        });
        h.runAfterDelay(15, () -> {
            pruefe(p.leistung() == 100_000 && zahl(p.zellen) == 1, "Leistung " + p.leistung());
            h.succeed();
        });
    }

    // ------------------------------------------------------------ Tank

    @GameTest(template = LEER, timeoutTicks = 200)
    public static void tankAmNetz(GameTestHelper h) {
        BlockPos k = new BlockPos(6, 2, 6);
        kabel(h, k);
        TankBE t = stelle(h, "tank", k.west(), 1);
        AkkuBE a = stelle(h, "akku", k.east(), 1);
        a.strom.setzen(900_000);
        ServerPlayer p = spieler(h, false);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        BlockPos w = h.absolutePos(k.west());
        h.runAfterDelay(50, () -> {
            pruefe(a.verbunden(), "Netz läuft nicht");
            AEFluidKey wasser = AEFluidKey.of(Fluids.WATER);
            pruefe(a.insNetz(wasser, 1000) == 0, "Ein leerer Tank darf nichts aus dem Netz nehmen");
            h.getLevel().getBlockState(w).useItemOn(p.getMainHandItem(), h.getLevel(), p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(w), Direction.UP, w, false));
            pruefe(p.getMainHandItem().is(Items.BUCKET) && t.inhaltFluid().getAmount() == 1000, "Der Eimer ging nicht hinein");
            pruefe(a.insNetz(wasser, 5000) == 5000 && imNetz(a, wasser) == 6000, "Im Netz sind " + imNetz(a, wasser));
            pruefe(a.ausNetz(wasser, 2000, false) == 2000 && t.inhaltFluid().getAmount() == 4000, "Entnahme aus dem Netz");
            h.succeed();
        });
    }

    // ------------------------------------------------------------ Leitung

    private static void rohr(GameTestHelper h, BlockPos p) {
        h.setBlock(p, AnlagenRegister.LEITUNG.get());
    }

    @GameTest(template = LEER, timeoutTicks = 900)
    public static void leitungKette(GameTestHelper h) {
        // Ein Rohr an allem: Bohrer, Schwungrad, Brecher, Ofen, Kiste. Sonst nichts, keine Einstellung.
        for (int x = 1; x <= 11; x++) {
            rohr(h, new BlockPos(x, 2, 6));
        }
        wand(h, new BlockPos(2, 2, 2));
        BohrerBE bohrer = stelle(h, "tunnelbohrer", new BlockPos(2, 2, 4), 1);
        SchwungradBE rad = stelle(h, "schwungrad", new BlockPos(2, 2, 8), 1);
        rad.stufe(3);
        rad.brennstoff.insertItem(0, new ItemStack(Items.COAL, 4), false);
        MaschinenBE brecher = maschine(h, "brecher", new BlockPos(7, 2, 5));
        MaschinenBE ofen = maschine(h, "lichtbogenofen", new BlockPos(9, 2, 5));
        brecher.stufe(2);
        ofen.stufe(2);
        BlockPos kiste = new BlockPos(11, 2, 5);
        h.setBlock(kiste, Blocks.CHEST);
        h.runAfterDelay(20, () -> bohrer.aus.setStackInSlot(26, new ItemStack(Items.RAW_IRON, 8)));
        h.succeedWhen(() -> {
            ChestBlockEntity c = h.getBlockEntity(kiste);
            int eisen = c.countItem(Items.IRON_INGOT);
            pruefe(eisen >= 6, "Erst " + eisen + " Barren, Bohrer " + bohrer.zustand() + ", Brecher " + brecher.meldung().getString() + ", Ofen " + ofen.meldung().getString());
            pruefe(c.countItem(Items.RAW_IRON) == 0, "Roherz gehört in den Brecher");
            pruefe(bohrer.strom.menge() > 0, "Der Bohrer bekommt keinen Strom");
        });
    }

    @GameTest(template = LEER, timeoutTicks = 200)
    public static void leitungModi(GameTestHelper h) {
        BlockPos a = new BlockPos(4, 2, 6);
        BlockPos b = a.east();
        h.setBlock(a.west(), Blocks.CHEST);
        h.setBlock(b.east(), Blocks.CHEST);
        rohr(h, a);
        rohr(h, b);
        ChestBlockEntity von = h.getBlockEntity(a.west());
        ChestBlockEntity nach = h.getBlockEntity(b.east());
        von.setItem(0, new ItemStack(Items.STICK, 40));
        ServerPlayer p = spieler(h, false);
        h.runAfterDelay(20, () -> {
            pruefe(nach.isEmpty(), "Aus Kisten zieht die Automatik nicht");
            // Zweimal klicken: hinein, heraus
            BlockPos w = h.absolutePos(a);
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(w).add(-0.4, 0, 0), Direction.UP, w, false);
            for (int i = 0; i < 2; i++) {
                h.getLevel().getBlockState(w).useWithoutItem(h.getLevel(), p, hit);
            }
            pruefe(((LeitungBE) h.getBlockEntity(a)).modus(Direction.WEST) == Modus.HERAUS, "Der Klick trifft das falsche Ende");
        });
        h.runAfterDelay(50, () -> {
            pruefe(nach.countItem(Items.STICK) == 40 && von.isEmpty(), "Heraus muss ziehen, drüben sind " + nach.countItem(Items.STICK));
            ((LeitungBE) h.getBlockEntity(b)).modus(Direction.EAST, Modus.ZU);
            von.setItem(0, new ItemStack(Items.STICK, 5));
        });
        h.runAfterDelay(80, () -> {
            pruefe(von.countItem(Items.STICK) == 5, "Durch ein geschlossenes Ende darf nichts");
            // Speichern und Laden behält die Einstellung
            LeitungBE be = h.getBlockEntity(b);
            LeitungBE neu = new LeitungBE(be.getBlockPos(), be.getBlockState());
            neu.loadWithComponents(be.saveWithFullMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess());
            pruefe(neu.modus(Direction.EAST) == Modus.ZU && neu.modus(Direction.UP) == Modus.AUTO, "Die Einstellung ging verloren");
            be.modus(Direction.EAST, Modus.AUTO);
        });
        h.runAfterDelay(110, () -> {
            pruefe(nach.countItem(Items.STICK) == 45, "Wieder offen, drüben sind " + nach.countItem(Items.STICK));
            h.succeed();
        });
    }

    @GameTest(template = LEER, timeoutTicks = 200)
    public static void leitungReihumUndTrennen(GameTestHelper h) {
        for (int x = 3; x <= 8; x++) {
            rohr(h, new BlockPos(x, 2, 6));
        }
        BlockPos q = new BlockPos(3, 2, 5);
        List<BlockPos> ziele = List.of(new BlockPos(5, 2, 5), new BlockPos(6, 2, 7), new BlockPos(8, 2, 5));
        h.setBlock(q, Blocks.CHEST);
        ziele.forEach(z -> h.setBlock(z, Blocks.BARREL));
        // Der Trichter schiebt selbst in die Leitung
        h.setBlock(new BlockPos(4, 3, 6), Blocks.HOPPER);
        ((LeitungBE) h.getBlockEntity(new BlockPos(3, 2, 6))).modus(Direction.NORTH, Modus.HERAUS);
        ((ChestBlockEntity) h.getBlockEntity(q)).setItem(0, new ItemStack(Items.STICK, 60));
        h.runAfterDelay(30, () -> {
            for (BlockPos z : ziele) {
                int n = ((net.minecraft.world.level.block.entity.BarrelBlockEntity) h.getBlockEntity(z)).countItem(Items.STICK);
                pruefe(n == 20, "Reihum sollen es je 20 sein, bei " + z + " sind " + n);
            }
            h.setBlock(new BlockPos(7, 2, 6), Blocks.AIR);
            ((net.minecraft.world.level.block.entity.HopperBlockEntity) h.getBlockEntity(new BlockPos(4, 3, 6))).setItem(0, new ItemStack(Items.APPLE, 4));
        });
        h.runAfterDelay(120, () -> {
            int[] n = ziele.stream().mapToInt(z -> ((net.minecraft.world.level.block.entity.BarrelBlockEntity) h.getBlockEntity(z)).countItem(Items.APPLE)).toArray();
            pruefe(n[0] + n[1] == 4 && n[0] > 0 && n[1] > 0 && n[2] == 0, "Äpfel: " + n[0] + " " + n[1] + " " + n[2]);
            h.succeed();
        });
    }

    @GameTest(template = LEER, timeoutTicks = 200)
    public static void leitungFluidUndStrom(GameTestHelper h) {
        for (int x = 3; x <= 9; x++) {
            rohr(h, new BlockPos(x, 2, 6));
        }
        BrunnenBE brunnen = stelle(h, "tiefbrunnen", new BlockPos(4, 2, 8), 1);
        AkkuBE voll = stelle(h, "akku", new BlockPos(7, 2, 7), 1);
        AkkuBE leer = stelle(h, "akku", new BlockPos(8, 2, 7), 1);
        TankBE tank = stelle(h, "tank", new BlockPos(9, 2, 7), 1);
        h.setBlock(new BlockPos(8, 2, 7), Blocks.AIR);
        AkkuBE zweiter = stelle(h, "akku", new BlockPos(8, 2, 5), 1);
        voll.strom.setzen(800_000);
        h.runAfterDelay(80, () -> {
            pruefe(brunnen.zustand() == Zustand.LAEUFT, "Der Brunnen bekommt keinen Strom: " + brunnen.zustand());
            pruefe(tank.inhaltFluid().getFluid() == Fluids.WATER && tank.inhaltFluid().getAmount() >= 2000, "Im Tank: " + tank.inhaltFluid());
            pruefe(zweiter.strom.menge() == 0 && voll.strom.menge() > 700_000, "Akkus dürfen sich nicht gegenseitig leeren");
            pruefe(leer.isRemoved(), "");
            h.succeed();
        });
    }

    // ------------------------------------------------------------ Hinstellen, ausbauen, abbauen

    private static List<ItemStack> beute(GameTestHelper h) {
        AABB b = new AABB(h.absolutePos(BlockPos.ZERO)).expandTowards(13, 8, 13).inflate(1);
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, b).stream().map(ItemEntity::getItem).toList();
    }

    private static void setzen(GameTestHelper h, ServerPlayer p, ItemStack s, BlockPos boden) {
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        BlockPos w = h.absolutePos(boden);
        s.useOn(new UseOnContext(h.getLevel(), p, InteractionHand.MAIN_HAND, s, new BlockHitResult(Vec3.atCenterOf(w).add(0, 0.5, 0), Direction.UP, w, false)));
    }

    @GameTest(template = LEER, timeoutTicks = 100)
    public static void setzenAusbauenAbbauen(GameTestHelper h) {
        for (BlockPos p : BlockPos.betweenClosed(0, 0, 0, 12, 0, 12)) {
            h.setBlock(p, Blocks.STONE);
        }
        ServerPlayer p = spieler(h, false);
        ItemStack s = new ItemStack(Register.BLOCK.get("schwungrad").get(), 2);
        setzen(h, p, s, new BlockPos(6, 0, 6));
        pruefe(s.getCount() == 1, "Das Setzen verbraucht genau ein Stück");
        BlockPos kern = BlockPos.betweenClosedStream(new BlockPos(0, 0, 0), new BlockPos(12, 7, 12)).filter(q -> h.getBlockState(q).is(Register.BLOCK.get("schwungrad").get())).findFirst()
                .orElseThrow(() -> new GameTestAssertException("Kein Schwungrad da")).immutable();
        pruefe(kern.getY() == 2, "Sie muss auf dem Boden stehen, der Kern ist auf " + kern.getY());
        for (BlockPos q : BlockPos.betweenClosed(kern.offset(-1, -1, -1), kern.offset(1, 1, 1))) {
            pruefe(Anlagen.kern(h.getLevel(), h.absolutePos(q)) == h.getBlockEntity(kern), "Teil ohne Kern");
        }
        // Mittendrin ist kein Platz für eine zweite
        setzen(h, p, s, new BlockPos(6, 0, 6).offset(kern.getX() - 6, 0, kern.getZ() - 6));
        pruefe(s.getCount() == 1, "Ohne Platz darf nichts gesetzt werden");
        // Ausbauen an einer Ecke, falsche Stufe zuerst
        BlockPos ecke = h.absolutePos(kern.offset(1, 1, 1));
        ItemStack satz3 = new ItemStack(item("ausbau_3"));
        ItemStack satz2 = new ItemStack(item("ausbau_2"));
        SchwungradBE be = h.getBlockEntity(kern);
        for (ItemStack i : List.of(satz3, satz2, satz3)) {
            ((AusbauItem) i.getItem()).useOn(new UseOnContext(h.getLevel(), p, InteractionHand.MAIN_HAND, i, new BlockHitResult(Vec3.atCenterOf(ecke), Direction.UP, ecke, false)));
        }
        pruefe(be.stufe() == 3 && satz2.isEmpty() && satz3.isEmpty(), "Stufe " + be.stufe());
        be.brennstoff.insertItem(1, new ItemStack(Items.COAL, 200), false);
        be.strom.setzen(12_345);
        // Irgendein Teil abbauen
        pruefe(p.gameMode.destroyBlock(ecke), "Der Abbau wurde verweigert");
        for (BlockPos q : BlockPos.betweenClosed(kern.offset(-1, -1, -1), kern.offset(1, 1, 1))) {
            pruefe(h.getBlockState(q).isAir(), "Es blieb etwas stehen bei " + q.subtract(kern));
        }
        List<ItemStack> da = beute(h);
        List<ItemStack> rad = da.stream().filter(i -> i.is(Register.BLOCK.get("schwungrad").asItem())).toList();
        pruefe(rad.size() == 1 && rad.getFirst().getCount() == 1 && rad.getFirst().getOrDefault(Register.STUFE.get(), 1) == 3, "Zurück kam " + da);
        int kohle = da.stream().filter(i -> i.is(Items.COAL)).mapToInt(ItemStack::getCount).sum();
        pruefe(kohle >= 199 && kohle <= 200, "Kohle zurück: " + kohle);
        // Wieder hinstellen: Strom und Stufe sind noch da
        setzen(h, p, rad.getFirst().copy(), new BlockPos(3, 0, 3));
        SchwungradBE neu = BlockPos.betweenClosedStream(new BlockPos(0, 0, 0), new BlockPos(12, 7, 12)).filter(q -> h.getBlockState(q).is(Register.BLOCK.get("schwungrad").get())).findFirst()
                .map(q -> (SchwungradBE) h.getBlockEntity(q)).orElseThrow(() -> new GameTestAssertException("Nicht wieder aufgestellt"));
        pruefe(neu.stufe() == 3 && neu.strom.menge() == 12_345, "Stufe " + neu.stufe() + ", Strom " + neu.strom.menge());
        h.succeed();
    }

    @GameTest(template = LEER, timeoutTicks = 100)
    public static void alleAbbaubar(GameTestHelper h) {
        ServerPlayer p = spieler(h, false);
        for (String id : AnlagenRegister.ANLAGEN.keySet()) {
            if (id.equals("weltmaschine")) {
                continue;
            }
            AnlagenBE be = stelle(h, id, M, 2);
            BlockPos teil = be.art().gross ? M.offset(-1, 0, 0) : M;
            if (be instanceof TankBE t) {
                t.fluide().fill(new FluidStack(Fluids.LAVA, 5000), FluidAction.EXECUTE);
            }
            pruefe(p.gameMode.destroyBlock(h.absolutePos(teil)), id + ": Abbau verweigert");
            List<ItemStack> da = beute(h).stream().filter(i -> i.is(Register.BLOCK.get(id).asItem())).toList();
            pruefe(da.size() == 1 && da.getFirst().get(Register.STUFE.get()) == 2, id + " kam nicht zurück: " + da);
            pruefe(!id.equals("tank") || da.getFirst().has(DataComponents.CUSTOM_DATA), "Der Tank hat seinen Inhalt verloren");
            pruefe(h.getBlockState(M).isAir() && h.getBlockState(M.above()).isAir(), id + ": Reste");
        }
        // Kreativ: nichts fällt heraus
        h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(M)).inflate(8)).forEach(ItemEntity::discard);
        stelle(h, "schwungrad", M, 1);
        spieler(h, true).gameMode.destroyBlock(h.absolutePos(M.above()));
        pruefe(h.getBlockState(M).isAir() && beute(h).isEmpty(), "Kreativ: " + beute(h));
        h.succeed();
    }

    @GameTest(template = LEER)
    public static void bohrerSuchtStein(GameTestHelper h) {
        for (BlockPos p : BlockPos.betweenClosed(0, 0, 0, 12, 0, 12)) {
            h.setBlock(p, Blocks.OAK_PLANKS);
        }
        ServerPlayer p = spieler(h, false);
        ItemStack s = new ItemStack(Register.BLOCK.get("tunnelbohrer").get());
        setzen(h, p, s, new BlockPos(6, 0, 6));
        pruefe(s.getCount() == 1, "Ohne Steinwand darf er nicht stehen");
        // Der Prüfer schaut nach Süden
        wand(h, new BlockPos(6, 2, 9));
        setzen(h, p, s, new BlockPos(6, 0, 7));
        pruefe(s.isEmpty(), "Vor der Wand muss er stehen");
        pruefe(Anlagen.kern(h.getLevel(), h.absolutePos(new BlockPos(6, 1, 7))) instanceof BohrerBE b && b.vorn() == Direction.SOUTH, "Der Bohrkopf zeigt nicht in den Stein");
        h.succeed();
    }

    // ------------------------------------------------------------ Speichern und Laden

    @GameTest(template = LEER, timeoutTicks = 100)
    public static void speichernUndLaden(GameTestHelper h) {
        var r = h.getLevel().registryAccess();
        for (String id : AnlagenRegister.ANLAGEN.keySet()) {
            AnlagenBE be = stelle(h, id, M, 4);
            if (be.energie() != null) {
                be.energie().receiveEnergy(1000, false);
            }
            if (be.fluide() != null) {
                be.fluide().fill(new FluidStack(id.equals("dieselblock") ? fluid("diesel") : id.equals("gasturbine") ? fluid("erdgas") : id.equals("tank") ? Fluids.WATER : fluid("wasserstoff"), 700),
                        FluidAction.EXECUTE);
            }
            if (be.items() != null) {
                be.items().insertItem(0, new ItemStack(id.equals("schwungrad") ? Items.COAL : item("plasmazelle"), 90), false);
            }
            CompoundTag t = be.saveWithFullMetadata(r);
            AnlagenBE neu = (AnlagenBE) be.art().newBlockEntity(be.getBlockPos(), be.getBlockState());
            neu.loadWithComponents(t, r);
            CompoundTag u = neu.saveWithFullMetadata(r);
            t.remove("knoten");
            u.remove("knoten");
            pruefe(t.equals(u), id + " vergisst etwas: " + t + " / " + u);
            CompoundTag menue = new CompoundTag();
            be.menueDaten(menue);
            pruefe(menue.contains("balken"), id + ": leeres Menü");
            h.getLevel().setBlockAndUpdate(h.absolutePos(M), Blocks.AIR.defaultBlockState());
        }
        MaschinenBE m = maschine(h, "brecher", M);
        m.stufe(3);
        m.ein.insertItem(0, new ItemStack(Items.RAW_IRON, 300), false);
        m.strom.setzen(50_000);
        h.runAfterDelay(20, () -> {
            pruefe(m.zustand() == Zustand.LAEUFT, "Der Brecher steht");
            CompoundTag t = m.saveWithFullMetadata(r);
            MaschinenBE neu = new MaschinenBE(m.getBlockPos(), m.getBlockState());
            neu.loadWithComponents(t, r);
            CompoundTag u = neu.saveWithFullMetadata(r);
            t.remove("knoten");
            u.remove("knoten");
            pruefe(t.equals(u), "Der Brecher vergisst etwas: " + t + " / " + u);
            pruefe(m.inhalt().stream().mapToInt(ItemStack::getCount).sum() == 300, "Laufendes zählt beim Abbau nicht mit");
            h.succeed();
        });
    }

    @GameTest(template = LEER)
    public static void teileVomModell(GameTestHelper h) {
        for (String id : AnlagenRegister.ANLAGEN.keySet()) {
            AnlagenBE be = stelle(h, id, M, 1);
            if (be.art().gross) {
                int fest = 0;
                for (BlockPos q : BlockPos.betweenClosed(M.offset(-1, -1, -1), M.offset(1, 1, 1))) {
                    pruefe(h.getBlockState(q).getBlock() instanceof AnlagenteilBlock || q.equals(M), "Kein Teil");
                    fest += h.getBlockState(q).getCollisionShape(h.getLevel(), h.absolutePos(q)).isEmpty() ? 0 : 1;
                }
                pruefe(fest >= 9, id + " ist fast überall Luft: " + fest);
                // Wer von vorn, von der Seite oder von hinten auf die Mitte zielt, trifft die Anlage und nicht die Wand dahinter
                Vec3 mitte = Vec3.atCenterOf(h.absolutePos(M));
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    Vec3 weit = Vec3.atLowerCornerOf(d.getNormal()).scale(2.5);
                    var treffer = h.getLevel().clip(new ClipContext(mitte.add(weit), mitte.subtract(weit), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, CollisionContext.empty()));
                    pruefe(treffer.getType() == HitResult.Type.BLOCK, id + ": Klick auf die Mitte geht hindurch, von " + d);
                }
            }
            h.getLevel().setBlockAndUpdate(h.absolutePos(M), Blocks.AIR.defaultBlockState());
        }
        h.succeed();
    }


    // ------------------------------------------------------------ Der Kern der Maschinen

    /** Jedes Rezept einmal von Hand: Zutaten durch den Rohranschluss hinein, laufen lassen, Ergebnis nachzählen. */
    @GameTest(template = LEER, timeoutTicks = 100)
    public static void alleRezepteLaufen(GameTestHelper h) {
        int n = 0;
        List<String> anders = new ArrayList<>();
        for (Inhalt.Maschine art : Inhalt.MASCHINEN) {
            for (var r : Rezepte.von(h.getLevel(), art.id())) {
                for (boolean gewaehlt : new boolean[] {true, false}) {
                    h.setBlock(M, Blocks.AIR);
                    MaschinenBE m = maschine(h, art.id(), M);
                    if (gewaehlt) {
                        CompoundTag t = new CompoundTag();
                        t.putString("rezept", r.id().toString());
                        m.aktion(null, "waehlen", t);
                    }
                    for (Rezept.Zutat z : r.value().ein()) {
                        ItemStack s = Angebot.vertreter(z.zutat()).copyWithCount(z.anzahl());
                        ItemStack rest = net.neoforged.neoforge.items.ItemHandlerHelper.insertItemStacked(m.anschluss, s, false);
                        pruefe(rest.isEmpty(), r.id() + ": passt nicht hinein: " + s);
                    }
                    for (Rezept.Menge f : r.value().fluidEin()) {
                        pruefe(m.tanks.fill(f.stapel(1), FluidAction.EXECUTE) == f.menge(), r.id() + ": Flüssigkeit passt nicht hinein");
                    }
                    m.strom.setzen(Long.MAX_VALUE / 4);
                    m.arbeiten();
                    for (int i = 0; i < 6 && m.aktuell() == null; i++) {
                        m.arbeiten();
                    }
                    pruefe(m.aktuell() != null, r.id() + ": läuft nicht an, " + m.meldung().getString());
                    if (!m.aktuell().id().equals(r.id())) {
                        pruefe(!gewaehlt, r.id() + ": gewählt, aber es läuft " + m.aktuell().id());
                        anders.add(r.id().getPath() + " -> " + m.aktuell().id().getPath());
                        continue;
                    }
                    if (gewaehlt) {
                        pruefe(m.ein.leer() && m.tanks.getFluidInTank(0).isEmpty() && m.tanks.getFluidInTank(1).isEmpty(), r.id() + ": Reste in den Eingängen");
                        for (int i = 0; i < r.value().zeit(); i++) {
                            m.arbeiten();
                        }
                        for (Rezept.Ausgabe a : r.value().aus()) {
                            int da = 0;
                            for (int i = 0; i < MaschinenBE.AUS; i++) {
                                da += m.aus.getStackInSlot(i).is(a.item()) ? m.aus.getStackInSlot(i).getCount() : 0;
                            }
                            pruefe(!a.sicher() || da >= a.anzahl(), r.id() + ": es kam " + da + " von " + a.item());
                        }
                        for (Rezept.Menge f : r.value().fluidAus()) {
                            pruefe(m.tanks.drain(f.stapel(1), FluidAction.SIMULATE).getAmount() == f.menge(), r.id() + ": Flüssigkeit fehlt");
                        }
                        pruefe(m.zustand() != Zustand.VOLL, r.id() + ": bleibt stecken");
                    }
                    n++;
                }
            }
        }
        LOG.info("Rezepte geprüft: {}, ohne Auswahl läuft ein anderes: {}", n, anders);
        h.setBlock(M, Blocks.AIR);
        h.succeed();
    }

    /** Jedes Rezept mit netz:true wird ein Muster, das AE2 versteht. */
    @GameTest(template = LEER)
    public static void alleAngebote(GameTestHelper h) {
        int n = 0;
        for (Inhalt.Maschine art : Inhalt.MASCHINEN) {
            List<Angebot> l = Angebot.von(h.getLevel(), art.id(), r -> r.value().netz());
            long soll = Rezepte.von(h.getLevel(), art.id()).stream().filter(r -> r.value().netz()).count();
            pruefe(l.stream().map(Angebot::rezept).distinct().count() == soll, art.id() + ": nur " + l.size() + " von " + soll + " Mustern");
            n += l.size();
        }
        LOG.info("Muster im Netz: {}", n);
        h.succeed();
    }

    @GameTest(template = LEER, timeoutTicks = 300)
    public static void nachladenAusDemNetz(GameTestHelper h) {
        SchwungradBE rad = stelle(h, "schwungrad", M, 1);
        VerbrennerBE diesel = stelle(h, "dieselblock", M.north(3), 1);
        laufwerk(h, M.south(2));
        AkkuBE a = stelle(h, "akku", M.south(2).east(), 2);
        a.strom.setzen(100_000);
        h.runAfterDelay(60, () -> {
            pruefe(a.insNetz(AEItemKey.of(Items.COAL), 100) == 100 && a.insNetz(AEFluidKey.of(fluid("diesel")), 20_000) == 20_000, "Das Laufwerk nimmt nichts an");
        });
        h.runAfterDelay(160, () -> {
            pruefe(rad.leistung() > 0 && diesel.leistung() == 480, "Rad " + rad.zustand() + ", Diesel " + diesel.zustand());
            pruefe(imNetz(a, AEItemKey.of(Items.COAL)) >= 64 && imNetz(a, AEItemKey.of(Items.COAL)) < 100, "Kohle im Netz: " + imNetz(a, AEItemKey.of(Items.COAL)));
            pruefe(imNetz(a, AEFluidKey.of(fluid("diesel"))) >= 16_000, "Die Reserve muss bleiben");
            pruefe(a.strom.menge() > 100_000 + 480 * 50, "Der Akku lädt nicht: " + a.strom.menge());
            h.succeed();
        });
    }

    /** Eine halb fertige Bestellung geht beim Abbau nicht verloren. */
    @GameTest(template = LEER, timeoutTicks = 60)
    public static void maschineAbbauen(GameTestHelper h) {
        MaschinenBE m = maschine(h, "brecher", M);
        m.stufe(2);
        m.ein.insertItem(0, new ItemStack(Items.RAW_IRON, 100), false);
        m.aus.setStackInSlot(0, new ItemStack(item("bruch_eisen"), 70));
        m.strom.setzen(10_000);
        ServerPlayer p = spieler(h, false);
        h.runAfterDelay(10, () -> {
            pruefe(m.zustand() == Zustand.LAEUFT, "Der Brecher steht");
            p.gameMode.destroyBlock(h.absolutePos(M));
            List<ItemStack> da = beute(h);
            pruefe(da.stream().filter(i -> i.is(Items.RAW_IRON)).mapToInt(ItemStack::getCount).sum() == 100, "Zurück kam " + da);
            pruefe(da.stream().filter(i -> i.is(item("bruch_eisen"))).mapToInt(ItemStack::getCount).sum() == 70, "Zurück kam " + da);
            pruefe(da.stream().anyMatch(i -> i.is(Register.MASCHINEN.get("brecher").asItem()) && i.getOrDefault(Register.STUFE.get(), 1) == 2), "Die Maschine kam nicht zurück: " + da);
            h.succeed();
        });
    }
}
