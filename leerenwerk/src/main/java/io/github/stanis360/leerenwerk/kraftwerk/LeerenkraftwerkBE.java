package io.github.stanis360.leerenwerk.kraftwerk;

import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.Stufe;
import io.github.stanis360.leerenwerk.anlage.AnlagenBE;
import io.github.stanis360.leerenwerk.anlage.AnlagenMenu;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Wirft Überschuss in die Leere. Zurück kommt ein Teil des Stroms, der in den Gegenständen steckt, siehe Leerenwert. */
public final class LeerenkraftwerkBE extends AnlagenBE {
    private static final int[] LEISTUNG = {600, 4000, 25_000, 150_000, 1_000_000};
    /** Dieser Teil kommt zurück, mit Leerennebel die Hälfte mehr. Beides zusammen muss unter 1 bleiben. */
    private static final double[] ANTEIL = {0.4, 0.45, 0.5, 0.55, 0.6};
    public static final double MIT_NEBEL = 1.5;
    public static final int FILTER = 10;
    /** So viel bleibt jeweils im Netz. */
    public static final int[] SCHRITTE = {0, 64, 256, 1024, 4096, 16_384, 65_536, 262_144, 1_048_576, 4_194_304, 16_777_216};
    private static final int TAKT = 5;

    private final Item[] filter = new Item[FILTER];
    private final int[] behalten = new int[FILTER];
    private boolean immer;
    private double glut;
    private double nebelRest;
    private double schnitt;
    private double stueck;
    private boolean nebelAn;
    private int reihe;
    private int fach;
    /** Nur im Client: wie schnell der Wirbel dreht, 0 bis 1 */
    public float gezeigt;

    public LeerenkraftwerkBE(BlockPos pos, BlockState state) {
        super("leerenkraftwerk", pos, state, new Mass(6, 0, 0, 1, 0, false, true));
        Arrays.fill(filter, Items.AIR);
        Arrays.fill(behalten, 1024);
    }

    @Override
    protected boolean nimmt(int fach, ItemStack s) {
        return Leerenwert.erlaubt(s);
    }

    /** Aus der Hand soll niemand aus Versehen sein Werkzeug hineinwerfen. */
    @Override
    protected boolean ausDerHand(ItemStack s) {
        return false;
    }

    @Override
    protected boolean nimmt(Fluid f) {
        return f == Register.FLUID.get("leerennebel").get();
    }

    public int leistung() {
        return LEISTUNG[stufe() - 1];
    }

    /** Stück je Tick */
    public int durchsatz() {
        return 2 * Stufe.gleichzeitig(stufe());
    }

    public static double anteil(int stufe) {
        return ANTEIL[stufe - 1];
    }

    /** mB Leerennebel je Tick bei voller Leistung */
    private int nebelJeTick() {
        return 4 * Stufe.gleichzeitig(stufe());
    }

    @Override
    protected long stromPlatz() {
        return leistung() * 200L;
    }

    public void filter(int i, Item item, int bleibt) {
        filter[i] = item;
        behalten[i] = Math.max(0, bleibt);
        merken();
    }

    public void immer(boolean an) {
        immer = an;
        merken();
    }

    @Override
    protected boolean arbeiten() {
        if (level.getGameTime() % TAKT == 0) {
            holen();
        }
        double platz = strom.getMaxEnergyStored() - strom.getEnergyStored();
        boolean voll = platz <= 0;
        double will = Math.min(platz, leistung());
        int darf = durchsatz();
        int weg = 0;
        Fluid nebel = Register.FLUID.get("leerennebel").get();
        for (int i = 0; i < rein.getSlots() && darf > 0 && (voll ? immer : glut < will); i++) {
            int f = (fach + i) % rein.getSlots();
            ItemStack s = rein.getStackInSlot(f);
            if (s.isEmpty()) {
                continue;
            }
            double je = Leerenwert.steckt(level, s.getItem()) * ANTEIL[stufe() - 1];
            boolean mit = !voll && tankRein.menge(nebel) > nebelJeTick();
            double wert = mit ? je * MIT_NEBEL : je;
            int n = Math.min(Math.min(darf, s.getCount()), voll ? darf : (int) Math.ceil((will - glut) / wert));
            rein.nimm(f, n);
            darf -= n;
            weg += n;
            nebelAn = mit;
            if (!voll) {
                glut += n * wert;
                if (mit) {
                    nebelRest += n * wert / leistung() * nebelJeTick();
                }
            }
        }
        fach = (fach + 1) % rein.getSlots();
        if (nebelRest >= 1) {
            int n = (int) nebelRest;
            nebelRest -= n;
            tankRein.drain(new FluidStack(nebel, n), IFluidHandler.FluidAction.EXECUTE);
        }
        int n = (int) Math.min(will, glut);
        glut -= n;
        strom.dazu(n, false);
        if (n > 0) {
            merken();
        }
        schnitt += (n - schnitt) / 20;
        stueck += (weg - stueck) / 20;
        lage = voll ? weg > 0 ? "schluckt" : "stromvoll" : n > 0 || weg > 0 ? "laeuft" : "futter";
        return n > 0 || weg > 0;
    }

    /** Holt Überschuss aus dem Netz, aber nie mehr, als bis zum nächsten Mal verbrannt wird. */
    private void holen() {
        if (!me.verbunden()) {
            return;
        }
        Fluid nebel = Register.FLUID.get("leerennebel").get();
        int fehlt = tankPlatz() / 2 - tankRein.menge(nebel);
        if (fehlt > 0 && level.getGameTime() % 20 == 0) {
            tankRein.dazu(me.holen(new FluidStack(nebel, fehlt)), false);
        }
        if (strom.getEnergyStored() >= strom.getMaxEnergyStored() && !immer) {
            return;
        }
        int vorrat = Math.min(fachRein(), durchsatz() * TAKT * 2);
        reihe = (reihe + 1) % FILTER;
        for (int i = 0; i < FILTER; i++) {
            int f = (reihe + i) % FILTER;
            if (filter[f] == Items.AIR) {
                continue;
            }
            ItemStack eins = new ItemStack(filter[f]);
            int liegt = rein.alles().stream().filter(s -> ItemStack.isSameItemSameComponents(s, eins)).mapToInt(ItemStack::getCount).sum();
            long zuViel = me.bestand(eins) - behalten[f];
            int n = (int) Math.min(zuViel, vorrat - liegt);
            if (n > 0) {
                n -= rein.dazu(eins.copyWithCount(n), true).getCount();
            }
            if (n > 0) {
                rein.dazu(me.holen(eins.copyWithCount(n)), false);
            }
        }
    }

    @Override
    public void aktion(ServerPlayer p, String was, String text, int wert) {
        switch (was) {
            case "filter" -> {
                if (wert >= 0 && wert < FILTER) {
                    ResourceLocation id = ResourceLocation.tryParse(text);
                    Item i = text.isEmpty() || id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
                    boolean schon = i != Items.AIR && Arrays.asList(filter).contains(i);
                    if (!schon && (i == Items.AIR || Leerenwert.erlaubt(new ItemStack(i)))) {
                        filter(wert, i, behalten[wert]);
                    }
                }
            }
            case "behalten" -> {
                int i = wert / 16;
                int schritt = wert % 16;
                if (wert >= 0 && i < FILTER && schritt < SCHRITTE.length) {
                    filter(i, filter[i], SCHRITTE[schritt]);
                }
            }
            case "immer" -> immer(wert != 0);
            default -> { }
        }
    }

    @Override
    public void faecher(AnlagenMenu m) {
        for (int i = 0; i < 6; i++) {
            m.fach(rein, i, 46 + i % 2 * 18, 32 + i / 2 * 18, true);
        }
    }

    @Override
    protected void zustand(CompoundTag t, HolderLookup.Provider p) {
        t.putLong("fe", Math.round(schnitt));
        t.putLong("feMax", leistung());
        t.putFloat("stueck", (float) (Math.round(stueck * 10) / 10.0));
        t.putInt("durchsatz", durchsatz());
        t.putBoolean("nebel", nebelAn && tankRein.menge(Register.FLUID.get("leerennebel").get()) > nebelJeTick());
        t.putBoolean("immer", immer);
        ListTag l = new ListTag();
        for (int i = 0; i < FILTER; i++) {
            CompoundTag c = new CompoundTag();
            c.putString("id", filter[i] == Items.AIR ? "" : BuiltInRegistries.ITEM.getKey(filter[i]).toString());
            c.putInt("behalten", behalten[i]);
            c.putLong("bestand", filter[i] == Items.AIR ? 0 : me.bestand(new ItemStack(filter[i])));
            c.putFloat("wert", filter[i] == Items.AIR ? 0 : (float) (Leerenwert.steckt(level, filter[i]) * ANTEIL[stufe() - 1]));
            l.add(c);
        }
        t.put("filter", l);
    }

    @Override
    protected void bild(CompoundTag t) {
        t.putFloat("dreht", stueck < 0.01 ? 0 : (float) Math.max(0.3, Math.round(schnitt / leistung() * 10) / 10.0));
    }

    @Override
    protected void bildLesen(CompoundTag t) {
        gezeigt = t.getFloat("dreht");
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.putDouble("glut", glut);
        t.putBoolean("immer", immer);
        ListTag l = new ListTag();
        for (int i = 0; i < FILTER; i++) {
            CompoundTag c = new CompoundTag();
            c.putString("id", BuiltInRegistries.ITEM.getKey(filter[i]).toString());
            c.putInt("behalten", behalten[i]);
            l.add(c);
        }
        t.put("filter", l);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        glut = t.getDouble("glut");
        immer = t.getBoolean("immer");
        ListTag l = t.getList("filter", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(FILTER, l.size()); i++) {
            ResourceLocation id = ResourceLocation.tryParse(l.getCompound(i).getString("id"));
            filter[i] = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
            behalten[i] = l.getCompound(i).getInt("behalten");
        }
    }
}
