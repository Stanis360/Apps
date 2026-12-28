package io.github.stanis360.leerenwerk.test;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.blockentity.storage.DriveBlockEntity;
import io.github.stanis360.leerenwerk.Inhalt;
import io.github.stanis360.leerenwerk.Leerenwerk;
import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.Stufe;
import io.github.stanis360.leerenwerk.anlage.AkkuBE;
import io.github.stanis360.leerenwerk.anlage.AnlagenBE;
import io.github.stanis360.leerenwerk.anlage.WeltmaschineBE;
import io.github.stanis360.leerenwerk.kraftwerk.ErdwaermeBE;
import io.github.stanis360.leerenwerk.kraftwerk.LeerenkraftwerkBE;
import io.github.stanis360.leerenwerk.kraftwerk.Leerenwert;
import io.github.stanis360.leerenwerk.maschine.MaschinenBlock;
import io.github.stanis360.leerenwerk.maschine.Rezept;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tiefenwärme und Leerenkraftwerk. */
@GameTestHolder(Leerenwerk.ID)
@PrefixGameTestTemplate(false)
public final class KraftwerkTests {
    private static final BlockPos M = new BlockPos(4, 4, 4);

    private KraftwerkTests() {}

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

    private static FluidStack nebel(int mb) {
        return new FluidStack(Register.FLUID.get("leerennebel").get(), mb);
    }

    // ------------------------------------------------------------ Tiefenwärme

    @GameTest(template = "anlagen", timeoutTicks = 1100)
    public static void erdwaermeTiefeMachtStrom(GameTestHelper h) {
        ErdwaermeBE flach = setze(h, M, "erdwaerme", 1);
        ErdwaermeBE tief = setze(h, M.east(2), "erdwaerme", 1);
        ErdwaermeBE trocken = setze(h, M.west(2), "erdwaerme", 1);
        AkkuBE a = setze(h, M.above(), "akku", 2);
        AkkuBE b = setze(h, M.east(2).above(), "akku", 2);
        Item rohr = Register.item("bohrgestaenge");
        flach.rein.insertItem(0, new ItemStack(rohr, 4), false);
        tief.rein.insertItem(0, new ItemStack(rohr, 20), false);
        trocken.rein.insertItem(0, new ItemStack(rohr, 20), false);
        pruefe(tief.tankRein.fill(new FluidStack(Fluids.LAVA, 10), FluidAction.EXECUTE) == 0, "Lava darf nicht hinein");
        flach.tankRein.fill(new FluidStack(Fluids.WATER, 8000), FluidAction.EXECUTE);
        tief.tankRein.fill(new FluidStack(Fluids.WATER, 8000), FluidAction.EXECUTE);
        long[] vorher = new long[2];
        h.runAfterDelay(900, () -> {
            vorher[0] = a.da() + flach.strom.getEnergyStored();
            vorher[1] = b.da() + tief.strom.getEnergyStored();
        });
        h.runAfterDelay(1000, () -> {
            long f = a.da() + flach.strom.getEnergyStored() - vorher[0];
            long t = b.da() + tief.strom.getEnergyStored() - vorher[1];
            pruefe(tief.gestaengeZahl() == 16 && tief.tiefe() == 16, "Stufe 1 hängt höchstens 16 tief, es sind " + tief.tiefe());
            pruefe(Math.abs(t - 15_000) <= 200, "Voll sind es 150 FE je Tick, in 100 Ticks kamen " + t);
            pruefe(Math.abs(f - 3750) <= 100, "Ein Viertel der Tiefe gibt ein Viertel, in 100 Ticks kamen " + f);
            int wasser = 8000 - tief.tankRein.menge(Fluids.WATER);
            int dampf = tief.tankRaus.menge(Register.FLUID.get("dampf").get());
            pruefe(dampf == wasser && wasser > 3500, "Aus " + wasser + " mB Wasser wurden " + dampf + " mB Dampf");
            pruefe(trocken.strom.getEnergyStored() == 0 && !trocken.getBlockState().getValue(MaschinenBlock.AKTIV), "Ohne Wasser darf nichts kommen");
            tief.tankRein.drain(8000, FluidAction.EXECUTE);
        });
        h.runAfterDelay(1010, () -> vorher[1] = b.da() + tief.strom.getEnergyStored());
        h.runAfterDelay(1030, () -> {
            pruefe(b.da() + tief.strom.getEnergyStored() == vorher[1], "Ohne Wasser läuft es weiter");
            CompoundTag t = tief.saveWithoutMetadata(h.getLevel().registryAccess());
            ErdwaermeBE neu = new ErdwaermeBE(tief.getBlockPos(), tief.getBlockState());
            neu.loadWithComponents(t, h.getLevel().registryAccess());
            pruefe(neu.gestaengeZahl() == 16 && neu.tiefe() == 16, "Die Sonde geht beim Speichern verloren");
            h.succeed();
        });
    }

    @GameTest(template = "anlagen", timeoutTicks = 400)
    public static void erdwaermeStufeFuenf(GameTestHelper h) {
        ErdwaermeBE e = setze(h, M, "erdwaerme", 5);
        AkkuBE akku = setze(h, M.above(), "akku", 5);
        CompoundTag t = e.saveWithoutMetadata(h.getLevel().registryAccess());
        t.putInt("gestaenge", 256);
        t.putDouble("tiefe", 256);
        t.putDouble("waerme", 1);
        e.loadWithComponents(t, h.getLevel().registryAccess());
        e.tankRein.fill(new FluidStack(Fluids.WATER, 1_000_000), FluidAction.EXECUTE);
        h.runAfterDelay(100, () -> {
            long da = akku.da() + e.strom.getEnergyStored();
            pruefe(da >= 95 * 90_000L && da <= 101 * 90_000L, "Stufe 5 gibt 90000 FE je Tick, in 100 Ticks kamen " + da);
            h.succeed();
        });
    }

    // ------------------------------------------------------------ Leerenkraftwerk

    @GameTest(template = "anlagen", timeoutTicks = 400)
    public static void leereVerbrennt(GameTestHelper h) {
        LeerenkraftwerkBE ohne = setze(h, M, "leerenkraftwerk", 1);
        LeerenkraftwerkBE mit = setze(h, M.east(2), "leerenkraftwerk", 1);
        AkkuBE a = setze(h, M.above(), "akku", 2);
        AkkuBE b = setze(h, M.east(2).above(), "akku", 2);
        Item ding = Register.item("motor");
        double wert = Leerenwert.steckt(h.getLevel(), ding);
        pruefe(wert > 100, "Ein Motor ist mehr wert als Bruchstein: " + wert);
        mit.tankRein.fill(nebel(8000), FluidAction.EXECUTE);
        ohne.rein.insertItem(0, new ItemStack(ding, 16), false);
        mit.rein.insertItem(0, new ItemStack(ding, 16), false);
        h.succeedWhen(() -> {
            pruefe(ohne.rein.getStackInSlot(0).isEmpty() && mit.rein.getStackInSlot(0).isEmpty(), "Noch nicht alles verbrannt");
            long x = a.da() + ohne.strom.getEnergyStored();
            long y = b.da() + mit.strom.getEnergyStored();
            pruefe(Math.abs(x - 16 * wert * 0.4) <= 5, "Stufe 1 gibt 40 % zurück, das sind " + 16 * wert * 0.4 + ", es kamen " + x);
            pruefe(Math.abs(y - 16 * wert * 0.6) <= 5, "Mit Nebel sind es 60 %, das sind " + 16 * wert * 0.6 + ", es kamen " + y);
            pruefe(mit.tankRein.getFluidInTank(0).getAmount() < 8000, "Der Nebel muss weniger werden");
        });
    }

    @GameTest(template = "anlagen", timeoutTicks = 200)
    public static void leereSchlucktNurAufWunsch(GameTestHelper h) {
        LeerenkraftwerkBE k = setze(h, M, "leerenkraftwerk", 2);
        k.strom.setzen(k.strom.getMaxEnergyStored());
        k.rein.insertItem(0, new ItemStack(Items.COBBLESTONE, 64), false);
        ItemStack kiste = new ItemStack(Items.CHEST);
        kiste.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND))));
        pruefe(k.rein.insertItem(1, kiste, true).getCount() == 1, "Volle Kisten dürfen nicht hinein");
        pruefe(k.rein.insertItem(1, new ItemStack(Items.SHULKER_BOX), true).getCount() == 1, "Shulkerkisten dürfen nicht hinein");
        pruefe(k.rein.insertItem(1, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:item_storage_cell_64k"))), true).getCount() == 1, "Speicherzellen dürfen nicht hinein");
        h.runAfterDelay(20, () -> {
            pruefe(k.rein.getStackInSlot(0).getCount() == 64, "Voll darf es nichts verschwenden");
            k.immer(true);
        });
        h.runAfterDelay(40, () -> {
            pruefe(k.rein.getStackInSlot(0).isEmpty(), "Als Müllschlucker muss es weiterlaufen");
            h.succeed();
        });
    }

    @GameTest(template = "anlagen", timeoutTicks = 400)
    public static void leereLaesstMindestbestand(GameTestHelper h) {
        LeerenkraftwerkBE k = setze(h, M, "leerenkraftwerk", 3);
        k.aktion(null, "filter", "minecraft:cobblestone", 2);
        k.aktion(null, "behalten", "", 2 * 16 + 2);
        k.immer(true);
        h.setBlock(M.above(), ae("creative_energy_cell"));
        h.setBlock(M.above(2), ae("drive"));
        DriveBlockEntity laufwerk = h.getBlockEntity(M.above(2));
        laufwerk.getInternalInventory().addItems(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:item_storage_cell_64k"))));
        IActionSource quelle = IActionSource.ofMachine(k.me);
        boolean[] voll = new boolean[1];
        long[] seit = new long[1];
        h.succeedWhen(() -> {
            pruefe(k.me.verbunden(), "Netz noch nicht bereit");
            var lager = k.me.knoten().getGrid().getStorageService().getInventory();
            if (!voll[0]) {
                voll[0] = lager.insert(AEItemKey.of(Items.COBBLESTONE), 3000, Actionable.MODULATE, quelle) == 3000 && lager.insert(AEItemKey.of(Items.DIRT), 3000, Actionable.MODULATE, quelle) == 3000;
                pruefe(voll[0], "Lager zu klein");
            }
            long stein = lager.extract(AEItemKey.of(Items.COBBLESTONE), 9999, Actionable.SIMULATE, quelle);
            pruefe(stein == 256 && k.rein.alles().stream().allMatch(ItemStack::isEmpty), "Noch " + stein + " Bruchstein");
            seit[0]++;
            pruefe(seit[0] > 40, "Noch etwas warten, ob es dabei bleibt");
            pruefe(lager.extract(AEItemKey.of(Items.DIRT), 9999, Actionable.SIMULATE, quelle) == 3000, "Was nicht auf der Liste steht, bleibt");
        });
    }

    @GameTest(template = "anlagen")
    public static void leereMerktSichDieListe(GameTestHelper h) {
        LeerenkraftwerkBE k = setze(h, M, "leerenkraftwerk", 1);
        k.aktion(null, "filter", "minecraft:dirt", 0);
        k.aktion(null, "filter", "minecraft:dirt", 1);
        k.aktion(null, "filter", "minecraft:shulker_box", 3);
        k.aktion(null, "behalten", "", 4);
        k.aktion(null, "behalten", "", 9999);
        k.aktion(null, "filter", "Unsinn!", -1);
        k.immer(true);
        LeerenkraftwerkBE neu = new LeerenkraftwerkBE(k.getBlockPos(), k.getBlockState());
        neu.loadWithComponents(k.saveWithoutMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess());
        neu.setLevel(h.getLevel());
        CompoundTag z = neu.zustandFuersMenue();
        var l = z.getList("filter", net.minecraft.nbt.Tag.TAG_COMPOUND);
        pruefe(l.size() == LeerenkraftwerkBE.FILTER && l.getCompound(0).getString("id").equals("minecraft:dirt") && l.getCompound(0).getInt("behalten") == 4096, "Liste verloren: " + l);
        pruefe(l.getCompound(1).getString("id").isEmpty() && l.getCompound(3).getString("id").isEmpty(), "Doppeltes und Verbotenes gehört nicht auf die Liste");
        pruefe(z.getBoolean("immer"), "Schalter verloren");
        h.succeed();
    }

    /**
     * Kein Strom aus dem Nichts. Was hineingeht, ist höchstens so viel wert, wie es an Strom gekostet hat. Gilt das für jeden einzelnen Schritt
     * mit der sparsamsten Maschine und kommt aus dem Kraftwerk immer weniger als der Wert zurück, bleibt auch jede Kette im Minus.
     */
    @GameTest(template = "anlagen")
    public static void leereMachtKeinenStromAusDemNichts(GameTestHelper h) {
        Level level = h.getLevel();
        double zurueck = LeerenkraftwerkBE.anteil(Stufe.HOECHSTE) * LeerenkraftwerkBE.MIT_NEBEL;
        pruefe(zurueck < 1 && zurueck <= Leerenwert.HOECHSTENS_ZURUECK + 1e-9, "Es kommt zu viel zurück: " + zurueck);
        List<String> schlecht = new ArrayList<>();
        int geprueft = 0;
        for (var halter : level.getRecipeManager().getAllRecipesFor(Register.REZEPTTYP.get())) {
            Rezept r = halter.value();
            boolean darfErtrag = r.ertrag() && Inhalt.ALLES.maschinen().stream().anyMatch(m -> m.id().equals(r.maschine()) && m.ertrag());
            for (int stufe = r.mindestStufe(); stufe <= Stufe.HOECHSTE; stufe++) {
                for (int ertrag = 0; ertrag <= (darfErtrag ? 2 : 0); ertrag++) {
                    double mehr = 1 + 0.15 * ertrag;
                    double strom = (double) r.ticks() * r.fe() * Stufe.verbrauch(stufe) * Math.pow(0.75, 4 - ertrag) * Math.pow(1.4, ertrag);
                    double ein = r.eingaben().stream().mapToDouble(z -> z.anzahl() * billigster(level, z.zutat())).sum();
                    double aus = r.ausgaben().stream().mapToDouble(a -> a.anzahl() * a.chance() * Leerenwert.steckt(level, a.item())).sum() * mehr;
                    double gas = r.fluessigAus().stream().mapToDouble(f -> f.menge() * Leerenwert.brennwert(f.fluid())).sum() * mehr;
                    double gasEin = r.fluessigEin().stream().mapToDouble(f -> f.menge() * Leerenwert.brennwert(f.fluid())).sum();
                    geprueft++;
                    // Ist ein Rezept schon durch sein Gas im Plus, gehört das der Turbine. Sein Gegenstand zählt dann nur noch 1 FE.
                    double geschenkt = r.ausgaben().stream().mapToDouble(a -> a.anzahl() * a.chance()).sum() * mehr;
                    if (aus > geschenkt * 1.001 && zurueck * aus + gas > zurueck * (ein + strom) * 1.001 + gasEin) {
                        schlecht.add(halter.id().getPath() + " Stufe " + stufe + ": " + Math.round(zurueck * aus + gas) + " aus " + Math.round(zurueck * (ein + strom)));
                    }
                }
            }
        }
        // Werkbank und Ofen dürfen den Wert auch nicht vermehren, sonst ließe er sich dort hochtreiben.
        for (var halter : level.getRecipeManager().getRecipes()) {
            ItemStack aus = halter.value() instanceof Rezept ? ItemStack.EMPTY : halter.value().getResultItem(level.registryAccess());
            double w = aus.isEmpty() ? 0 : Leerenwert.steckt(level, aus.getItem());
            double ein = halter.value().getIngredients().stream().filter(i -> !i.isEmpty()).mapToDouble(i -> billigster(level, i)).sum();
            if (w > 1 && !halter.value().getIngredients().isEmpty() && aus.getCount() * w > ein * 1.001 + 0.01) {
                schlecht.add(halter.id() + ": " + aus.getCount() * w + " aus " + ein);
            }
        }
        Leerenwert.funde((item, fe) -> {
            if (Leerenwert.steckt(level, item) > fe * 1.001) {
                schlecht.add("Fund " + item);
            }
        });
        for (Item i : BuiltInRegistries.ITEM) {
            double w = Leerenwert.steckt(level, i);
            if (!(w > 0) || w > Leerenwert.GROESSTER || w * zurueck >= WeltmaschineBE.preis(i)) {
                schlecht.add("Weltmaschine " + i + ": " + w);
            }
        }
        pruefe(geprueft > 2000, "Nur " + geprueft + " Fälle geprüft");
        pruefe(schlecht.isEmpty(), schlecht.size() + " Wege mit Gewinn: " + schlecht.stream().limit(10).toList());
        // Die einfache Regel: je weiter verarbeitet, desto mehr
        double stein = Leerenwert.steckt(level, Items.COBBLESTONE);
        double barren = Leerenwert.steckt(level, Items.IRON_INGOT);
        double chip = Leerenwert.steckt(level, Register.item("schaltkreis_3"));
        double kern = Leerenwert.steckt(level, Register.item("nullkern"));
        pruefe(stein <= 10 && barren > stein && chip > 10 * barren && kern > chip, "Reihenfolge stimmt nicht: " + stein + ", " + barren + ", " + chip + ", " + kern);
        StringBuilder liste = new StringBuilder("Leerenwerte:");
        for (String id : List.of("minecraft:cobblestone", "minecraft:raw_iron", "minecraft:iron_ingot", "leerenwerk:platte_eisen", "leerenwerk:motor", "leerenwerk:schaltkreis_1", "leerenwerk:schaltkreis_2", "leerenwerk:schaltkreis_3",
                "leerenwerk:schaltkreis_5", "leerenwerk:rahmen_3", "leerenwerk:rahmen_5", "leerenwerk:leerenstaub", "leerenwerk:nullkern", "minecraft:diamond", "minecraft:nether_star")) {
            liste.append(' ').append(id).append('=').append(Math.round(Leerenwert.steckt(level, BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)))));
        }
        Leerenwerk.LOG.info(liste.toString());
        h.succeed();
    }

    private static double billigster(Level level, Ingredient i) {
        return Arrays.stream(i.getItems()).mapToDouble(s -> {
            ItemStack rest = s.hasCraftingRemainingItem() ? s.getCraftingRemainingItem() : ItemStack.EMPTY;
            double w = Leerenwert.steckt(level, s.getItem());
            return rest.isEmpty() ? w : Math.max(0, w - Leerenwert.steckt(level, rest.getItem()));
        }).min().orElse(0);
    }
}
