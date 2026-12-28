package io.github.stanis360.leerenwerk.test;

import appeng.api.config.Actionable;
import appeng.api.networking.IGridNode;
import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.crafting.ICraftingSimulationRequester;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.blockentity.storage.DriveBlockEntity;
import io.github.stanis360.leerenwerk.Leerenwerk;
import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.anlage.AkkuBE;
import io.github.stanis360.leerenwerk.anlage.Anlagen;
import io.github.stanis360.leerenwerk.anlage.AnlagenBE;
import io.github.stanis360.leerenwerk.anlage.Bohrplan;
import io.github.stanis360.leerenwerk.anlage.HeliostatBE;
import io.github.stanis360.leerenwerk.anlage.LeerenbohrerBE;
import io.github.stanis360.leerenwerk.anlage.MagnetkranBE;
import io.github.stanis360.leerenwerk.anlage.NebelfaengerBE;
import io.github.stanis360.leerenwerk.anlage.SchwungradBE;
import io.github.stanis360.leerenwerk.anlage.SpiegelturmBE;
import io.github.stanis360.leerenwerk.anlage.TankBE;
import io.github.stanis360.leerenwerk.anlage.VerbrennerBE;
import io.github.stanis360.leerenwerk.anlage.WeltmaschineBE;
import io.github.stanis360.leerenwerk.maschine.Lager;
import io.github.stanis360.leerenwerk.maschine.MaschinenBlock;
import io.github.stanis360.leerenwerk.maschine.Seite;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Läuft nur mit {@code gradlew runGameTestServer}. */
@GameTestHolder(Leerenwerk.ID)
@PrefixGameTestTemplate(false)
public final class AnlagenTests {
    private static final BlockPos M = new BlockPos(4, 4, 4);

    private AnlagenTests() {}

    private static void pruefe(boolean ok, String text) {
        if (!ok) {
            throw new GameTestAssertException(text);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends AnlagenBE> T setze(GameTestHelper h, BlockPos p, String id, int stufe) {
        h.setBlock(p, Register.BLOCK.get(id).get().defaultBlockState().setValue(MaschinenBlock.STUFE, stufe));
        return (T) h.getBlockEntity(p);
    }

    private static Block ae(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2:" + id));
    }

    private static ServerPlayer spieler(GameTestHelper h) {
        ServerPlayer p = FakePlayerFactory.get(h.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "pruefer"));
        BlockPos o = h.absolutePos(new BlockPos(0, 1, 0));
        p.setPos(o.getX(), o.getY(), o.getZ());
        return p;
    }

    private static int zahl(Lager l) {
        return l.alles().stream().mapToInt(ItemStack::getCount).sum();
    }

    private static Set<Item> sorten(Lager l) {
        return l.alles().stream().filter(s -> !s.isEmpty()).map(ItemStack::getItem).collect(Collectors.toSet());
    }

    private static Fluid fluid(String id) {
        return Register.FLUID.get(id).get();
    }

    // ------------------------------------------------------------ Leerenbohrer

    @GameTest(template = "anlagen")
    public static void bohrplanStimmt(GameTestHelper h) {
        pruefe(Bohrplan.schichten().size() == 5, "Es müssen fünf Schichten sein");
        for (int i = 0; i < 5; i++) {
            Map<Item, Double> c = Bohrplan.chancen(i, Items.AIR);
            int soll = Bohrplan.schichten().get(i).funde().size() + (i > 0 ? Bohrplan.schichten().get(i - 1).funde().size() : 0);
            pruefe(c.size() == soll && !c.containsKey(Items.AIR), "Unbekannte Ids in Schicht " + (i + 1));
            pruefe(Math.abs(c.values().stream().mapToDouble(d -> d).sum() - 1) < 1e-6, "Chancen ergeben nicht 1");
        }
        pruefe(Bohrplan.kranChancen().size() == Bohrplan.kran().size(), "Unbekannte Ids beim Kran");
        double ohne = Bohrplan.chancen(0, Items.AIR).get(Items.RAW_IRON);
        double mit = Bohrplan.chancen(0, Items.RAW_IRON).get(Items.RAW_IRON);
        pruefe(Math.abs(mit / (1 - mit) / (ohne / (1 - ohne)) - 5) < 1e-6, "Das Suchmuster wirkt nicht fünffach");
        h.succeed();
    }

    @GameTest(template = "anlagen", timeoutTicks = 500)
    public static void bohrerFoerdertUndHaeltTiefe(GameTestHelper h) {
        LeerenbohrerBE oben = setze(h, M, "leerenbohrer", 2);
        LeerenbohrerBE tief = setze(h, M.east(2), "leerenbohrer", 1);
        oben.strom.setzen(oben.strom.getMaxEnergyStored());
        tief.strom.setzen(tief.strom.getMaxEnergyStored());
        oben.rein.insertItem(0, new ItemStack(Register.item("bohrgestaenge"), 64), false);
        tief.rein.insertItem(0, new ItemStack(Register.item("bohrgestaenge"), 64), false);
        oben.ziel(0);
        h.runAfterDelay(405, () -> {
            pruefe(oben.gestaengeZahl() == 48 && zahl(oben.rein) == 16, "Stufe 2 darf nur 48 Gestänge verbauen, es sind " + oben.gestaengeZahl());
            pruefe(tief.gestaengeZahl() == 16 && tief.tiefe() == 16 && tief.schicht() == 1, "Stufe 1 muss Schicht 2 erreichen");
            pruefe(oben.schicht() == 0 && oben.tiefe() == 15, "Der Kopf bleibt nicht in Schicht 1");
            Set<Item> erlaubt = Bohrplan.chancen(0, Items.AIR).keySet();
            pruefe(erlaubt.containsAll(sorten(oben.raus)), "Falsche Funde in Schicht 1: " + sorten(oben.raus));
            pruefe(zahl(oben.raus) == 40, "Stufe 2 muss 4 je 40 Ticks fördern, es sind " + zahl(oben.raus));
            pruefe(zahl(tief.raus) == 10, "Stufe 1 muss 1 je 40 Ticks fördern, es sind " + zahl(tief.raus));
            h.succeed();
        });
    }

    @GameTest(template = "anlagen", timeoutTicks = 200)
    public static void bohrerStufeFuenf(GameTestHelper h) {
        LeerenbohrerBE b = setze(h, M, "leerenbohrer", 5);
        CompoundTag t = b.saveCustomOnly(h.getLevel().registryAccess());
        t.putInt("gestaenge", 256);
        t.putDouble("tiefe", 256);
        b.loadCustomOnly(t, h.getLevel().registryAccess());
        b.strom.setzen(b.strom.getMaxEnergyStored());
        int vorher = b.strom.getEnergyStored();
        h.runAfterDelay(121, () -> {
            int n = zahl(b.raus);
            pruefe(n > 740 && n < 800, "Stufe 5 muss 256 je 40 Ticks fördern, es sind " + n);
            pruefe(Bohrplan.chancen(4, Items.AIR).keySet().containsAll(sorten(b.raus)), "Falsche Funde in Schicht 5: " + sorten(b.raus));
            int je = (vorher - b.strom.getEnergyStored()) / 121;
            pruefe(je > 3000 && je < 3150, "Strom je Tick: " + je);
            h.succeed();
        });
    }

    @GameTest(template = "anlagen", timeoutTicks = 200)
    public static void bohrerOhneStromUndAuswurf(GameTestHelper h) {
        LeerenbohrerBE b = setze(h, M, "leerenbohrer", 3);
        h.setBlock(M.above(), Blocks.CHEST);
        b.seite(1, Seite.AUSWERFEN);
        h.runAfterDelay(50, () -> {
            pruefe(zahl(b.raus) == 0, "Ohne Strom darf nichts kommen");
            b.strom.setzen(b.strom.getMaxEnergyStored());
        });
        h.runAfterDelay(150, () -> {
            Container kiste = h.getBlockEntity(M.above());
            pruefe(kiste.countItem(Items.RAW_IRON) > 0, "Nichts in der Kiste");
            h.succeed();
        });
    }

    // ------------------------------------------------------------ Kran und Nebel

    @GameTest(template = "anlagen", timeoutTicks = 200)
    public static void kranZiehtSchrott(GameTestHelper h) {
        MagnetkranBE k = setze(h, M, "magnetkran", 4);
        k.strom.setzen(k.strom.getMaxEnergyStored());
        h.runAfterDelay(130, () -> {
            pruefe(zahl(k.raus) > 110 && zahl(k.raus) < 145, "Stufe 4 muss 64 je 60 Ticks bringen, es sind " + zahl(k.raus));
            pruefe(sorten(k.raus).contains(Register.item("schrott")), "Kein Schrott");
            h.succeed();
        });
    }

    @GameTest(template = "anlagen", timeoutTicks = 300)
    public static void nebelfaenger(GameTestHelper h) {
        NebelfaengerBE ohne = setze(h, M, "nebelfaenger", 1);
        NebelfaengerBE mit = setze(h, M.east(2), "nebelfaenger", 1);
        mit.strom.setzen(mit.strom.getMaxEnergyStored());
        mit.anteil(100);
        h.runAfterDelay(202, () -> {
            int wasser = ohne.tankRaus.menge(Fluids.WATER);
            pruefe(wasser >= 950 && wasser <= 1050, "100 mB Wasser je Sekunde, es sind " + wasser + " in 10 Sekunden");
            pruefe(ohne.tankRaus.menge(fluid("leerennebel")) == 0, "Nebel ohne Strom");
            int nebel = mit.tankRaus.menge(fluid("leerennebel"));
            pruefe(nebel >= 1900 && nebel <= 2100 && mit.tankRaus.menge(Fluids.WATER) < 100, "Mit Strom 200 mB Nebel je Sekunde, es sind " + nebel);
            h.succeed();
        });
    }

    // ------------------------------------------------------------ Kraftwerke

    @GameTest(template = "anlagen", timeoutTicks = 500)
    public static void schwungradStoss(GameTestHelper h) {
        SchwungradBE rad = setze(h, M, "schwungrad", 1);
        LeerenbohrerBE bohrer = setze(h, M.east(), "leerenbohrer", 1);
        ServerPlayer p = spieler(h);
        for (int i = 0; i < 4; i++) {
            h.runAfterDelay(1 + i * 10, () -> pruefe(rad.anstossen(p), "Stoß ging nicht"));
        }
        h.runAfterDelay(300, () -> {
            pruefe(rad.drehzahl() > 0.6 && rad.drehzahl() < 1, "Drehzahl " + rad.drehzahl());
            pruefe(bohrer.strom.getEnergyStored() > 5000, "Der Bohrer bekommt keinen Strom");
            pruefe(zahl(bohrer.raus) >= 5, "Der Bohrer fördert mit dem Startstrom nichts");
            h.succeed();
        });
    }

    @GameTest(template = "anlagen", timeoutTicks = 1800)
    public static void schwungradKohle(GameTestHelper h) {
        SchwungradBE rad = setze(h, M, "schwungrad", 1);
        AkkuBE akku = setze(h, M.above(), "akku", 1);
        rad.rein.insertItem(0, new ItemStack(Items.COAL, 2), false);
        double[] nach = new double[1];
        h.runAfterDelay(1590, () -> {
            pruefe(rad.rein.getStackInSlot(0).getCount() == 1, "Eine Kohle muss 1600 Ticks reichen");
            nach[0] = rad.drehzahl();
            pruefe(nach[0] > 0.7, "Das Rad kommt nicht auf Drehzahl: " + nach[0]);
        });
        h.runAfterDelay(1610, () -> {
            pruefe(rad.rein.getStackInSlot(0).isEmpty(), "Die zweite Kohle muss jetzt brennen");
            pruefe(akku.da() > 40_000, "Zu wenig Strom: " + akku.da());
            h.succeed();
        });
    }

    @GameTest(template = "anlagen", timeoutTicks = 800)
    public static void turbineVerbrennt(GameTestHelper h) {
        VerbrennerBE t = setze(h, M, "gasturbine", 1);
        AkkuBE akku = setze(h, M.above(), "akku", 2);
        pruefe(t.tankRein.fill(new FluidStack(Fluids.WATER, 100), FluidAction.EXECUTE) == 0, "Wasser brennt nicht");
        pruefe(t.tankRein.fill(new FluidStack(fluid("methan"), 1000), FluidAction.EXECUTE) == 1000, "Methan passt nicht hinein");
        h.succeedWhen(() -> {
            pruefe(t.tankRein.menge(fluid("methan")) == 0, "Noch Methan da");
            pruefe(akku.da() + t.strom.getEnergyStored() >= 119_800 && akku.da() <= 120_000, "1000 mB Methan sind 120000 FE, es sind " + akku.da());
        });
    }

    @GameTest(template = "anlagen", timeoutTicks = 400)
    public static void plasmaLohntSich(GameTestHelper h) {
        VerbrennerBE t = setze(h, M, "plasmakraftwerk", 1);
        AkkuBE akku = setze(h, M.above(), "akku", 2);
        t.tankRein.fill(new FluidStack(fluid("plasma"), 1000), FluidAction.EXECUTE);
        h.succeedWhen(() -> {
            long da = akku.da() + t.strom.getEnergyStored();
            pruefe(da >= 2_395_000 && da <= 2_400_000, "Ein Eimer Plasma bringt " + da + " FE");
        });
    }

    @GameTest(template = "anlagen", timeoutTicks = 300, skyAccess = true, batch = "turm")
    public static void spiegelturmZaehlt(GameTestHelper h) {
        h.setDayTime(6000);
        SpiegelturmBE turm = setze(h, M, "spiegelturm", 1);
        int n = 0;
        for (int x = 0; x < 9 && n < 20; x += 2) {
            for (int z = 0; z < 9 && n < 20; z += 2) {
                if (x != 4 || z != 4) {
                    h.setBlock(new BlockPos(x, 2, z), Register.BLOCK.get("heliostat").get());
                    n++;
                }
            }
        }
        // Einer steht im Schatten
        h.setBlock(new BlockPos(0, 6, 0), Blocks.STONE);
        h.runAfterDelay(140, () -> {
            pruefe(turm.benutzt() == 16, "Stufe 1 darf 16 Spiegel benutzen, es sind " + turm.benutzt());
            pruefe(turm.leistung() == 16 * 12, "Leistung mittags: " + turm.leistung());
            HeliostatBE schatten = h.getBlockEntity(new BlockPos(0, 2, 0));
            pruefe(schatten.turm() == null, "Der Spiegel im Schatten darf nicht zählen");
            turm.ausbauen(2);
            h.setNight();
        });
        h.runAfterDelay(145, () -> {
            pruefe(turm.benutzt() == 19, "Stufe 2 muss alle 19 hellen Spiegel benutzen, es sind " + turm.benutzt());
            pruefe(turm.leistung() > 0 && turm.leistung() < 19 * 40 / 3, "Restwärme nachts: " + turm.leistung());
            h.setDayTime(6000);
            h.succeed();
        });
    }

    // ------------------------------------------------------------ Speicher

    @GameTest(template = "anlagen")
    public static void akkuFasstMehrAlsInt(GameTestHelper h) {
        AkkuBE a = setze(h, M, "akku", 5);
        IEnergyStorage e = h.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, h.absolutePos(M), Direction.UP);
        pruefe(e != null, "Keine Strom-Schnittstelle");
        long soll = 0;
        for (int i = 0; i < 5; i++) {
            soll += e.receiveEnergy(Integer.MAX_VALUE, false);
        }
        pruefe(soll == 5L * Integer.MAX_VALUE && a.da() == soll, "Akku fasst nur " + a.da());
        pruefe(e.getEnergyStored() > 0 && e.getEnergyStored() < e.getMaxEnergyStored(), "Der Akku meldet sich falsch");
        AkkuBE neu = new AkkuBE(a.getBlockPos(), a.getBlockState());
        neu.loadCustomOnly(a.saveCustomOnly(h.getLevel().registryAccess()), h.getLevel().registryAccess());
        pruefe(neu.da() == soll, "Nach dem Laden fehlt Strom");
        // Vorne gibt er ab, dort nimmt er nichts an
        AkkuBE ziel = setze(h, M.north(), "akku", 4);
        IEnergyStorage vorne = h.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, h.absolutePos(M), Direction.NORTH);
        pruefe(vorne != null && !vorne.canReceive(), "Die Abgabeseite nimmt Strom an");
        long s = soll;
        h.runAfterDelay(4, () -> {
            pruefe(ziel.da() == 1_800_000_000L && a.da() == s - ziel.da(), "Der Nachbar hat " + ziel.da());
            h.succeed();
        });
    }

    @GameTest(template = "anlagen")
    public static void tankMitEimer(GameTestHelper h) {
        TankBE t = setze(h, M, "tank", 1);
        ServerPlayer p = spieler(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LAVA_BUCKET));
        h.useBlock(M, p);
        pruefe(t.tankRein.menge(Fluids.LAVA) == 1000 && p.getMainHandItem().is(Items.BUCKET), "Der Eimer wurde nicht geleert");
        h.useBlock(M, p);
        pruefe(t.tankRein.menge(Fluids.LAVA) == 0 && p.getMainHandItem().is(Items.LAVA_BUCKET), "Der Eimer wurde nicht gefüllt");
        TankBE gross = setze(h, M.east(), "tank", 5);
        pruefe(gross.tankRein.fill(new FluidStack(Fluids.WATER, 2_000_000_000), FluidAction.EXECUTE) == 1_000_000_000, "Stufe 5 fasst nicht 1 Milliarde");
        pruefe(gross.tankRein.fill(new FluidStack(Fluids.LAVA, 1), FluidAction.EXECUTE) == 0, "Zwei Sorten in einem Tank");
        h.succeed();
    }

    // ------------------------------------------------------------ Abbau und Menüs

    @GameTest(template = "anlagen", timeoutTicks = 200)
    public static void abbauBehaeltInhalt(GameTestHelper h) {
        LeerenbohrerBE b = setze(h, M, "leerenbohrer", 2);
        b.rein.insertItem(0, new ItemStack(Register.item("bohrgestaenge"), 20), false);
        b.filter.insertItem(0, new ItemStack(Items.RAW_IRON), false);
        b.module.insertItem(0, new ItemStack(Register.item("modul_tempo")), false);
        TankBE leer = setze(h, M.west(2), "tank", 1);
        AkkuBE akku = setze(h, M.west(3), "akku", 3);
        akku.stromAussen(null).receiveEnergy(123_456_789, false);
        h.runAfterDelay(40, () -> {
            ItemStack s = abbauen(h, M);
            pruefe(s.getOrDefault(Register.STUFE.get(), 1) == 2, "Stufe weg");
            LeerenbohrerBE neu = wieder(h, M, s);
            pruefe(neu.stufe() == 2 && neu.gestaengeZahl() == 20 && !neu.filter.getStackInSlot(0).isEmpty() && neu.modul("modul_tempo") == 1, "Inhalt des Bohrers weg");
            AkkuBE a = wieder(h, M.west(3), abbauen(h, M.west(3)));
            pruefe(a.da() == 123_456_789, "Strom weg: " + a.da());
            pruefe(ItemStack.isSameItemSameComponents(abbauen(h, M.west(2)), new ItemStack(Register.item("tank"))), "Ein leerer Tank muss stapelbar bleiben");
            h.succeed();
        });
    }

    private static ItemStack abbauen(GameTestHelper h, BlockPos p) {
        BlockPos w = h.absolutePos(p);
        BlockState s = h.getLevel().getBlockState(w);
        List<ItemStack> l = Block.getDrops(s, h.getLevel(), w, h.getLevel().getBlockEntity(w));
        pruefe(l.size() == 1, "Es muss genau ein Gegenstand fallen");
        h.setBlock(p, Blocks.AIR);
        return l.getFirst();
    }

    @SuppressWarnings("unchecked")
    private static <T extends AnlagenBE> T wieder(GameTestHelper h, BlockPos p, ItemStack s) {
        h.setBlock(p, ((BlockItem) s.getItem()).getBlock().defaultBlockState().setValue(MaschinenBlock.STUFE, s.getOrDefault(Register.STUFE.get(), 1)));
        BlockItem.updateCustomBlockEntityTag(h.getLevel(), null, h.absolutePos(p), s);
        return (T) h.getBlockEntity(p);
    }

    @GameTest(template = "anlagen")
    public static void menuesUndEinlegen(GameTestHelper h) {
        ServerPlayer p = spieler(h);
        for (String id : Anlagen.BE.keySet()) {
            if (id.equals("heliostat")) {
                continue;
            }
            AnlagenBE be = setze(h, M, id, 1);
            var menue = be.createMenu(1, p.getInventory(), p);
            pruefe(menue.slots.size() >= 36, "Menü ohne Inventar: " + id);
            pruefe(be.zustandFuersMenue().contains("lage"), "Kein Zustand: " + id);
            be.ausbauen(5);
            pruefe(h.getBlockEntity(M) == be && be.stufe() == 5, "Ausbau verliert den Inhalt: " + id);
        }
        LeerenbohrerBE b = setze(h, M, "leerenbohrer", 1);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Register.item("bohrgestaenge"), 10));
        h.useBlock(M, p);
        pruefe(zahl(b.rein) == 10 && p.getMainHandItem().isEmpty(), "Gestänge lässt sich nicht aus der Hand einlegen");
        h.succeed();
    }

    // ------------------------------------------------------------ Weltmaschine

    /** Baut den Würfel um die Maschine, sie steht bei x 4, z 2 und schaut nach Norden. */
    private static WeltmaschineBE welt(GameTestHelper h, ServerPlayer p) {
        WeltmaschineBE w = setze(h, new BlockPos(4, 4, 2), "weltmaschine", 1);
        p.getInventory().clearContent();
        p.getInventory().add(new ItemStack(Register.item("weltgehaeuse"), 64));
        p.getInventory().add(new ItemStack(Register.item("weltglas"), 40));
        w.pruefen();
        pruefe(!w.gebildet(), "Ohne Hülle darf sie nicht laufen");
        int n = w.bauen(p);
        pruefe(n == 97 && w.gebildet(), "Bauen setzt " + n + " Blöcke");
        pruefe(p.getInventory().countItem(Register.item("weltgehaeuse")) == 7 && p.getInventory().countItem(Register.item("weltglas")) == 0, "Falsch bezahlt");
        return w;
    }

    @GameTest(template = "anlagen", timeoutTicks = 300)
    public static void weltmaschineBautUndStelltHer(GameTestHelper h) {
        WeltmaschineBE w = welt(h, spieler(h));
        pruefe(!w.vorlage.isItemValid(0, w.getBlockState().getBlock().asItem().getDefaultInstance()), "Sich selbst darf sie nicht kopieren");
        ItemStack mitDaten = new ItemStack(Items.DIAMOND);
        mitDaten.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("x"));
        pruefe(!w.vorlage.isItemValid(0, mitDaten), "Gegenstände mit Daten sind verboten");
        w.vorlage.insertItem(0, new ItemStack(Items.DIAMOND), false);
        w.vorlage.insertItem(1, new ItemStack(Items.OAK_LOG), false);
        w.strom.setzen(4_000_000);
        h.runAfterDelay(100, () -> {
            pruefe(sorten(w.raus).equals(Set.of(Items.DIAMOND)) || sorten(w.raus).equals(Set.of(Items.DIAMOND, Items.OAK_LOG)), "Falsches Ergebnis " + sorten(w.raus));
            pruefe(zahl(w.raus) == 4, "4 Millionen FE sind 4 Stück, es sind " + zahl(w.raus));
            h.setBlock(new BlockPos(2, 2, 2), Blocks.AIR);
            w.pruefen();
            pruefe(!w.gebildet(), "Eine fehlende Ecke muss auffallen");
            h.succeed();
        });
    }

    @GameTest(template = "anlagen", timeoutTicks = 600)
    public static void weltmaschineImNetz(GameTestHelper h) {
        WeltmaschineBE w = welt(h, spieler(h));
        w.aktion(null, "vorrat", "", 0);
        w.vorlage.insertItem(0, new ItemStack(Items.DIAMOND), false);
        w.strom.setzen(4_000_000);
        // Vor der Maschine: Energiezelle, Laufwerk und ein Prozessor zum Herstellen
        BlockPos vorne = new BlockPos(4, 4, 1);
        h.setBlock(vorne, ae("creative_energy_cell"));
        h.setBlock(vorne.east(), ae("drive"));
        h.setBlock(vorne.west(), ae("1k_crafting_storage"));
        DriveBlockEntity laufwerk = h.getBlockEntity(vorne.east());
        laufwerk.getInternalInventory().addItems(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:item_storage_cell_64k"))));
        AEItemKey diamant = AEItemKey.of(Items.DIAMOND);
        IActionSource quelle = IActionSource.ofMachine(w.me);
        @SuppressWarnings("unchecked")
        Future<ICraftingPlan>[] plan = new Future[1];
        boolean[] los = new boolean[1];
        h.succeedWhen(() -> {
            pruefe(w.me.verbunden(), "Netz noch nicht bereit");
            IGridNode knoten = w.me.knoten();
            var lager = knoten.getGrid().getStorageService().getInventory();
            var herstellung = knoten.getGrid().getCraftingService();
            if (plan[0] == null) {
                pruefe(herstellung.isCraftable(diamant), "Das Netz kennt das Muster nicht");
                pruefe(lager.insert(AEItemKey.of(Register.item("leerenstaub")), 3, Actionable.MODULATE, quelle) == 3, "Leerenstaub passt nicht ins Netz");
                ICraftingSimulationRequester wer = () -> quelle;
                plan[0] = herstellung.beginCraftingCalculation(h.getLevel(), wer, diamant, 3, CalculationStrategy.REPORT_MISSING_ITEMS);
            }
            pruefe(plan[0].isDone(), "Plan rechnet noch");
            if (!los[0]) {
                var ergebnis = herstellung.submitJob(plan[0].resultNow(), null, null, false, quelle);
                pruefe(ergebnis.successful(), "Auftrag abgelehnt: " + ergebnis.errorCode());
                los[0] = true;
            }
            pruefe(lager.extract(diamant, 100, Actionable.SIMULATE, quelle) == 3, "Noch keine 3 Diamanten im Netz");
            pruefe(lager.extract(AEItemKey.of(Register.item("leerenstaub")), 100, Actionable.SIMULATE, quelle) == 0, "Leerenstaub muss weg sein");
            pruefe(!herstellung.isRequestingAny(), "Der Auftrag ist nicht zu Ende");
        });
    }

    @GameTest(template = "anlagen", timeoutTicks = 400)
    public static void bohrerLegtInsNetz(GameTestHelper h) {
        LeerenbohrerBE b = setze(h, M, "leerenbohrer", 4);
        b.strom.setzen(b.strom.getMaxEnergyStored());
        h.setBlock(M.above(), ae("creative_energy_cell"));
        h.setBlock(M.above(2), ae("drive"));
        DriveBlockEntity laufwerk = h.getBlockEntity(M.above(2));
        laufwerk.getInternalInventory().addItems(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:item_storage_cell_64k"))));
        h.succeedWhen(() -> {
            pruefe(b.me.verbunden(), "Netz noch nicht bereit");
            long n = b.me.knoten().getGrid().getStorageService().getInventory().extract(AEItemKey.of(Items.RAW_IRON), 1000, Actionable.SIMULATE, IActionSource.ofMachine(b.me));
            pruefe(n > 10 && zahl(b.raus) == 0, "Im Netz liegen " + n);
        });
    }
}
