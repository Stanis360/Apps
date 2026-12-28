package io.github.stanis360.leerenwerk.maschine;

import appeng.api.networking.IGridNode;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.util.AECableType;
import io.github.stanis360.leerenwerk.Inhalt;
import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.Stufe;
import io.github.stanis360.leerenwerk.item.AusbauItem;
import io.github.stanis360.leerenwerk.leitwarte.Meldend;
import io.github.stanis360.leerenwerk.leitwarte.Verzeichnis;
import io.github.stanis360.leerenwerk.leitwarte.Zaehlwerk;
import io.github.stanis360.leerenwerk.me.MeAnschluss;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Jede der dreißig Maschinen. Was sie kann, steht in ihren Rezepten. */
public final class MaschinenBE extends BlockEntity implements MenuProvider, IInWorldGridNodeHost, AusbauItem.Ausbaubar, Meldend {
    /** Warum die Maschine gerade steht, die Reihenfolge ist die der Texte im Menü. */
    public enum Lage { WARTET, LAEUFT, STROM, VOLL, PROBE }

    /** Ein Auftrag aus dem ME-Netz. Die Zutaten sind schon eingelagert, darum reicht die Anzahl. */
    public record Auftrag(ResourceLocation rezept, int anzahl) {}

    private static final int NACHBARN_ALLE = 8;

    private final Inhalt.Maschine art;
    public final Lager rein;
    public final Lager raus;
    public final Lager proben;
    public final Lager module;
    public final Tanks tankRein;
    public final Tanks tankRaus;
    public final Strom strom = new Strom(this::stromGrenze, true, false, this::setChanged);
    private final Seite[] seiten = new Seite[6];
    private final MeAnschluss me;

    @Nullable
    private ResourceLocation laeuft;
    @Nullable
    private ResourceLocation zuletzt;
    private int menge;
    private boolean fuersNetz;
    private double fortschritt;
    private double dauer = 1;
    private final List<ItemStack> fertig = new ArrayList<>();
    private final List<FluidStack> fertigFluessig = new ArrayList<>();
    private final Deque<Auftrag> auftraege = new ArrayDeque<>();
    /** Nur dieses Rezept aus den Fächern verarbeiten, sonst das passende. */
    @Nullable
    private ResourceLocation fest;
    private boolean insNetz = true;
    private Lage lage = Lage.WARTET;
    private int suchpause;
    private int wartezeit;
    private int aus;
    private boolean unterwegs;
    private final Zaehlwerk zaehlwerk = new Zaehlwerk();
    /** Was gerade zermahlen wird, nur damit der Staub im Client die richtige Farbe hat. */
    @Nullable
    private net.minecraft.world.item.Item stoff;
    private long stoffZeit;
    private long letzterTon;

    public MaschinenBE(BlockPos pos, BlockState state) {
        super(Register.MASCHINENBE.get(), pos, state);
        art = ((MaschinenBlock) state.getBlock()).art();
        java.util.Arrays.fill(seiten, Seite.PASSIV);
        rein = new Lager(6, () -> Stufe.fach(stufe()), (i, s) -> i < art.faecherEin() && nimmt(s), this::inhaltNeu);
        raus = new Lager(6, () -> Stufe.fach(stufe()), (i, s) -> true, this::inhaltNeu);
        proben = new Lager(4, () -> 1, (i, s) -> i < art.faecherProben() && level != null && Rezepte.probe(level, art.id(), s), this::probenNeu);
        module = new Lager(4, () -> 1, (i, s) -> modulPasst(i, s), this::inhaltNeu);
        tankRein = new Tanks(3, () -> Stufe.tank(stufe()), f -> level != null && nimmt(f), this::inhaltNeu);
        tankRaus = new Tanks(3, () -> Stufe.tank(stufe()), f -> true, this::inhaltNeu);
        me = new MeAnschluss(this);
    }

    public Inhalt.Maschine art() {
        return art;
    }

    public MeAnschluss me() {
        return me;
    }

    @Override
    public int stufe() {
        return getBlockState().getValue(MaschinenBlock.STUFE);
    }

    private int stromGrenze() {
        return (int) Math.min(2_000_000_000L, (long) art.fe() * 6 * 200 * Stufe.gleichzeitig(stufe()));
    }

    private boolean nimmt(ItemStack s) {
        if (level == null) {
            return true;
        }
        RecipeHolder<Rezept> r = Rezepte.finde(level, art.id(), fest);
        return r == null ? Rezepte.nimmt(level, art.id(), s) : r.value().eingaben().stream().anyMatch(z -> z.zutat().test(s));
    }

    private boolean nimmt(Fluid f) {
        RecipeHolder<Rezept> r = Rezepte.finde(level, art.id(), fest);
        return r == null ? Rezepte.nimmt(level, art.id(), f) : r.value().fluessigEin().stream().anyMatch(m -> m.fluid() == f);
    }

    private boolean modulPasst(int fach, ItemStack s) {
        if (s.is(Register.item("modul_ertrag"))) {
            return art.ertrag() && module(s.getItem()) < 2;
        }
        if (s.is(Register.item("modul_ueberlauf"))) {
            return module(s.getItem()) < 1;
        }
        return s.is(Register.item("modul_tempo")) || s.is(Register.item("modul_spar")) || s.is(Register.item("modul_stern"));
    }

    public int module(net.minecraft.world.item.Item item) {
        int n = 0;
        for (ItemStack s : module.alles()) {
            n += s.is(item) ? 1 : 0;
        }
        return n;
    }

    public double tempo() {
        return Stufe.tempo(stufe()) * (1 + 0.5 * module(Register.item("modul_tempo")) + 2 * module(Register.item("modul_stern")));
    }

    /** Strom je Vorgang im Verhältnis zum Rezept. */
    public double verbrauch() {
        return Stufe.verbrauch(stufe()) * Math.pow(1.3, module(Register.item("modul_tempo"))) * Math.pow(0.75, module(Register.item("modul_spar")))
                * Math.pow(1.4, module(Register.item("modul_ertrag")));
    }

    /** Wo ein Ertragsmodul nichts bringt, kostet es auch nichts. */
    private double verbrauch(Rezept r) {
        return r.ertrag() ? verbrauch() : verbrauch() / Math.pow(1.4, module(Register.item("modul_ertrag")));
    }

    private void inhaltNeu() {
        suchpause = 0;
        setChanged();
    }

    private void probenNeu() {
        inhaltNeu();
        me.musterNeu();
    }

    // ------------------------------------------------------------ Arbeit

    public void tick() {
        me.tick();
        if (unterwegs || !fertig.isEmpty() || !fertigFluessig.isEmpty()) {
            liefern();
        }
        if (laeuft == null && !unterwegs && suchpause-- <= 0) {
            suchpause = 20;
            starten();
        }
        if (laeuft != null) {
            arbeiten();
        }
        zeigen();
        if ((level.getGameTime() + worldPosition.hashCode()) % NACHBARN_ALLE == 0) {
            nachbarn();
        }
    }

    /** Das Leuchten am Gehäuse soll bei kurzen Pausen nicht flackern. */
    private void zeigen() {
        aus = lage == Lage.LAEUFT ? 0 : Math.min(aus + 1, 30);
        boolean an = aus < 20 && (laeuft != null || getBlockState().getValue(MaschinenBlock.AKTIV));
        if (getBlockState().getValue(MaschinenBlock.AKTIV) != an) {
            level.setBlock(worldPosition, getBlockState().setValue(MaschinenBlock.AKTIV, an), 3);
        }
    }

    private void starten() {
        lage = Lage.WARTET;
        while (!auftraege.isEmpty()) {
            Auftrag a = auftraege.peek();
            RecipeHolder<Rezept> r = Rezepte.finde(level, art.id(), a.rezept());
            if (r == null) {
                auftraege.poll();
                continue;
            }
            if (!probenDa(r.value())) {
                lage = Lage.PROBE;
                break;
            }
            int n = Math.min(a.anzahl(), Stufe.gleichzeitig(stufe()));
            auftraege.poll();
            if (a.anzahl() > n) {
                auftraege.addFirst(new Auftrag(a.rezept(), a.anzahl() - n));
            }
            beginnen(r, n, true);
            return;
        }
        RecipeHolder<Rezept> naechstes = null;
        for (RecipeHolder<Rezept> r : Rezepte.von(level, art.id())) {
            if (fest != null && !r.id().equals(fest)) {
                continue;
            }
            // Rezepte mit mehr Zutaten gehen vor, gleichrangige wechseln sich ab.
            if (naechstes != null && r.value().zutaten() < naechstes.value().zutaten()) {
                break;
            }
            boolean dran = zuletzt != null && r.id().toString().compareTo(zuletzt.toString()) > 0;
            if (naechstes != null && !dran || moeglich(r.value()) == 0) {
                continue;
            }
            if (!hatPlatz(r.value())) {
                // Ein volles Fach hält nur dieses Rezept auf, nicht die anderen.
                lage = Lage.VOLL;
                continue;
            }
            naechstes = r;
            if (dran) {
                break;
            }
        }
        if (naechstes != null) {
            int n = Math.min(moeglich(naechstes.value()), Stufe.gleichzeitig(stufe()));
            verbrauchen(naechstes.value(), n);
            beginnen(naechstes, n, false);
            zuletzt = naechstes.id();
        }
    }

    private void beginnen(RecipeHolder<Rezept> r, int n, boolean netz) {
        laeuft = r.id();
        menge = n;
        fuersNetz = netz;
        fortschritt = 0;
        dauer = r.value().ticks();
        lage = Lage.LAEUFT;
        stoffZeigen(r.value());
        setChanged();
    }

    private boolean hatPlatz(Rezept r) {
        if (insNetz && me.verbunden() || module(Register.item("modul_ueberlauf")) > 0) {
            return true;
        }
        return r.ausgaben().stream().allMatch(a -> !a.sicher() || raus.dazu(a.stapel(), true).isEmpty())
                && r.fluessigAus().stream().allMatch(m -> tankRaus.dazu(new FluidStack(m.fluid(), m.menge()), true) == m.menge());
    }

    public boolean probenDa(Rezept r) {
        for (net.minecraft.world.item.crafting.Ingredient p : r.proben()) {
            if (proben.alles().stream().noneMatch(p)) {
                return false;
            }
        }
        return true;
    }

    /** Wie oft das Rezept mit dem Inhalt der Fächer geht. */
    private int moeglich(Rezept r) {
        if (!probenDa(r)) {
            return 0;
        }
        int n = r.eingaben().isEmpty() && r.fluessigEin().isEmpty() ? 0 : Integer.MAX_VALUE;
        for (Rezept.Zutat z : r.eingaben()) {
            int da = 0;
            for (ItemStack s : rein.alles()) {
                if (z.zutat().test(s)) {
                    da += s.getCount();
                }
            }
            n = Math.min(n, da / z.anzahl());
        }
        for (Rezept.Menge m : r.fluessigEin()) {
            n = Math.min(n, tankRein.menge(m.fluid()) / m.menge());
        }
        return n;
    }

    private void verbrauchen(Rezept r, int n) {
        for (Rezept.Zutat z : r.eingaben()) {
            int offen = z.anzahl() * n;
            for (int i = 0; i < rein.getSlots() && offen > 0; i++) {
                ItemStack s = rein.getStackInSlot(i);
                if (z.zutat().test(s)) {
                    int weg = Math.min(offen, s.getCount());
                    offen -= weg;
                    rein.nimm(i, weg);
                }
            }
        }
        for (Rezept.Menge m : r.fluessigEin()) {
            tankRein.drain(new FluidStack(m.fluid(), m.menge() * n), IFluidHandler.FluidAction.EXECUTE);
        }
    }

    private void arbeiten() {
        RecipeHolder<Rezept> r = Rezepte.finde(level, art.id(), laeuft);
        if (r == null) {
            laeuft = null;
            return;
        }
        dauer = r.value().ticks();
        double schritt = Math.min(tempo(), dauer - fortschritt);
        double kosten = schritt * r.value().fe() * menge * verbrauch(r.value());
        int bezahlt = strom.weg((int) Math.min(Integer.MAX_VALUE, Math.ceil(kosten)), false);
        // Zu wenig Strom macht langsam, nicht kaputt.
        double anteil = kosten <= 0 ? 1 : Math.min(1, bezahlt / kosten);
        lage = anteil < 0.02 ? Lage.STROM : Lage.LAEUFT;
        fortschritt += schritt * anteil;
        if (fortschritt >= dauer - 1e-6) {
            fertigstellen(r.value());
            liefern();
            if (!unterwegs) {
                starten();
                fertigton();
            }
        }
    }

    /** Nur wenn wirklich nichts mehr zu tun ist, und höchstens alle zehn Sekunden. */
    private void fertigton() {
        if (laeuft == null && !beschaeftigt() && level.getGameTime() - letzterTon > 200) {
            letzterTon = level.getGameTime();
            level.playSound(null, worldPosition, io.github.stanis360.leerenwerk.leben.Leben.FERTIG.get(), net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 1);
        }
    }

    /** Schickt den Stoff nur beim Zerlegen und höchstens alle zwei Sekunden an die Clients. */
    private void stoffZeigen(Rezept r) {
        if (!art.familie().equals("zerlegen") || r.eingaben().isEmpty() || level.getGameTime() - stoffZeit < 40) {
            return;
        }
        ItemStack[] s = r.eingaben().getFirst().zutat().getItems();
        if (s.length > 0 && s[0].getItem() != stoff) {
            stoff = s[0].getItem();
            stoffZeit = level.getGameTime();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    @Nullable
    public net.minecraft.world.item.Item gezeigterStoff() {
        return stoff;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider p) {
        CompoundTag t = new CompoundTag();
        if (stoff != null) {
            t.putString("stoff", net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stoff).toString());
        }
        return t;
    }

    @Override
    public void handleUpdateTag(CompoundTag t, HolderLookup.Provider p) {
        ResourceLocation id = t.contains("stoff") ? ResourceLocation.tryParse(t.getString("stoff")) : null;
        stoff = id == null ? null : net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id);
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection c, net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket paket, HolderLookup.Provider p) {
        handleUpdateTag(paket.getTag(), p);
    }

    private void fertigstellen(Rezept r) {
        RandomSource zufall = level.random;
        double mehr = r.ertrag() ? 1 + 0.15 * module(Register.item("modul_ertrag")) : 1;
        for (Rezept.Ausgabe a : r.ausgaben()) {
            // Bei großen Mengen genügt der Erwartungswert, gewürfelt wird nur der Rest.
            double erwartet = a.anzahl() * (double) menge;
            if (!a.sicher()) {
                double treffer = menge * (double) a.chance();
                erwartet = a.anzahl() * (menge > 16 ? wuerfeln(treffer, zufall) : wuerfe(menge, a.chance(), zufall));
            }
            int n = wuerfeln(erwartet * mehr, zufall);
            if (n > 0) {
                fertig.add(new ItemStack(a.item(), n));
                zaehlwerk.dazu(a.item(), n, level.getGameTime());
            }
        }
        for (Rezept.Menge m : r.fluessigAus()) {
            fertigFluessig.add(new FluidStack(m.fluid(), m.menge() * menge));
            zaehlwerk.dazu(m.fluid(), m.menge() * menge, level.getGameTime());
        }
        laeuft = null;
        fortschritt = 0;
        unterwegs = true;
        setChanged();
    }

    private static int wuerfeln(double wert, RandomSource zufall) {
        int ganz = (int) Math.floor(wert + 1e-9);
        return ganz + (zufall.nextDouble() < wert - ganz - 1e-9 ? 1 : 0);
    }

    private static int wuerfe(int wieOft, float chance, RandomSource zufall) {
        int n = 0;
        for (int i = 0; i < wieOft; i++) {
            n += zufall.nextFloat() < chance ? 1 : 0;
        }
        return n;
    }

    /** Fertiges ins Netz oder in die Ausgangsfächer legen. Was nirgends passt, wartet und hält die Maschine an. */
    private void liefern() {
        if (fuersNetz && !me.verbunden() && wartezeit++ < 200) {
            // Der Auftrag im Netz wartet auf genau diese Stücke, darum kurz auf das Netz warten.
            lage = Lage.VOLL;
            return;
        }
        wartezeit = 0;
        boolean netz = fuersNetz || insNetz;
        fertig.replaceAll(s -> raus.dazu(netz ? me.einlagern(s) : s, false));
        fertig.removeIf(ItemStack::isEmpty);
        fertigFluessig.replaceAll(f -> {
            FluidStack rest = netz ? me.einlagern(f) : f;
            return rest.isEmpty() ? rest : rest.copyWithAmount(rest.getAmount() - tankRaus.dazu(rest, false));
        });
        fertigFluessig.removeIf(FluidStack::isEmpty);
        if (module(Register.item("modul_ueberlauf")) > 0 && !fuersNetz) {
            fertig.clear();
            fertigFluessig.clear();
        }
        boolean vorher = unterwegs;
        unterwegs = !fertig.isEmpty() || !fertigFluessig.isEmpty();
        if (unterwegs) {
            lage = Lage.VOLL;
        } else if (vorher) {
            suchpause = 0;
        }
        setChanged();
    }

    // ------------------------------------------------------------ Aufträge aus dem Netz

    public boolean hatPlatzFuerAuftrag() {
        long offen = 0;
        for (Auftrag a : auftraege) {
            offen += a.anzahl();
        }
        return offen < Stufe.gleichzeitig(stufe()) * 2L;
    }

    public void auftrag(ResourceLocation rezept, int anzahl) {
        Auftrag letzter = auftraege.peekLast();
        if (letzter != null && letzter.rezept().equals(rezept)) {
            auftraege.pollLast();
            anzahl += letzter.anzahl();
        }
        auftraege.add(new Auftrag(rezept, anzahl));
        inhaltNeu();
    }

    /** Rohmetall direkt zu schmelzen bringt nur einen Barren statt zwei und bleibt aus, denn das Netz nimmt sonst irgendeinen der Wege. */
    public void alleAnhaken(boolean an) {
        Rezepte.von(level, art.id()).forEach(r -> me.anhaken(r.id(), an && !roh(r.value())));
    }

    private boolean roh(Rezept r) {
        return art.familie().equals("schmelzen") && r.eingaben().stream().flatMap(z -> java.util.Arrays.stream(z.zutat().getItems())).anyMatch(s -> s.is(net.neoforged.neoforge.common.Tags.Items.RAW_MATERIALS));
    }

    public boolean beschaeftigt() {
        return laeuft != null || !auftraege.isEmpty() || unterwegs;
    }

    // ------------------------------------------------------------ Nachbarn

    private void nachbarn() {
        Direction vorne = getBlockState().getValue(MaschinenBlock.FACING);
        for (int i = 0; i < 6; i++) {
            if (seiten[i] != Seite.ZIEHEN && seiten[i] != Seite.AUSWERFEN) {
                continue;
            }
            Direction d = Seite.richtung(vorne, i);
            BlockPos dort = worldPosition.relative(d);
            if (!level.isLoaded(dort)) {
                continue;
            }
            IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, dort, d.getOpposite());
            IFluidHandler fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, dort, d.getOpposite());
            if (seiten[i] == Seite.AUSWERFEN) {
                if (items != null) {
                    Transport.auswerfen(raus, items);
                }
                if (fluids != null) {
                    Transport.fluessig(tankRaus, fluids);
                }
            } else {
                if (items != null) {
                    Transport.ziehen(items, rein, art.faecherEin(), Stufe.gleichzeitig(stufe()));
                }
                if (fluids != null) {
                    Transport.fluessig(fluids, tankRein);
                }
            }
        }
        if (insNetz && me.verbunden()) {
            for (int i = 0; i < raus.getSlots(); i++) {
                ItemStack s = raus.getStackInSlot(i);
                if (!s.isEmpty()) {
                    ItemStack rest = me.einlagern(s.copy());
                    if (rest.getCount() < s.getCount()) {
                        raus.nimm(i, s.getCount() - rest.getCount());
                    }
                }
            }
            for (int i = 0; i < tankRaus.getTanks(); i++) {
                FluidStack f = tankRaus.getFluidInTank(i);
                if (!f.isEmpty()) {
                    int weg = f.getAmount() - me.einlagern(f.copy()).getAmount();
                    tankRaus.drain(f.copyWithAmount(weg), IFluidHandler.FluidAction.EXECUTE);
                }
            }
        }
    }

    public Seite seite(int platz) {
        return seiten[platz];
    }

    public void seite(int platz, Seite s) {
        seiten[platz] = s;
        setChanged();
        invalidateCapabilities();
    }

    private boolean offen(@Nullable Direction d) {
        return d == null || seiten[Seite.platz(getBlockState().getValue(MaschinenBlock.FACING), d)] != Seite.ZU;
    }

    @Nullable
    public IItemHandler itemAussen(@Nullable Direction d) {
        return offen(d) ? new Transport.Aussen(rein, art.faecherEin(), raus) : null;
    }

    @Nullable
    public IFluidHandler fluidAussen(@Nullable Direction d) {
        return offen(d) ? fluidAussen() : null;
    }

    IFluidHandler fluidAussen() {
        return new Transport.FluidAussen(tankRein, tankRaus);
    }

    @Nullable
    public Strom stromAussen(@Nullable Direction d) {
        return offen(d) ? strom : null;
    }

    // ------------------------------------------------------------ Zustand fürs Menü

    public boolean laeuft() {
        return laeuft != null;
    }

    public Lage lage() {
        return lage;
    }

    @Nullable
    public ResourceLocation fest() {
        return fest;
    }

    public void fest(@Nullable ResourceLocation r) {
        fest = r;
        inhaltNeu();
    }

    public boolean insNetz() {
        return insNetz;
    }

    public void insNetz(boolean an) {
        insNetz = an;
        setChanged();
    }

    @Override
    public void ausbauen(int stufe) {
        level.setBlock(worldPosition, getBlockState().setValue(MaschinenBlock.STUFE, stufe), 3);
        inhaltNeu();
    }

    public CompoundTag zustand(HolderLookup.Provider p) {
        CompoundTag t = new CompoundTag();
        t.putInt("strom", strom.getEnergyStored());
        t.putInt("stromMax", strom.getMaxEnergyStored());
        t.putInt("lage", lage.ordinal());
        t.putFloat("fortschritt", laeuft == null ? unterwegs ? 1 : 0 : (float) (fortschritt / dauer));
        t.putInt("menge", laeuft == null ? 0 : menge);
        t.putInt("stufe", stufe());
        t.putInt("tank", Stufe.tank(stufe()));
        RecipeHolder<Rezept> r = laeuft == null ? null : Rezepte.finde(level, art.id(), laeuft);
        t.putString("laeuft", laeuft == null ? "" : laeuft.toString());
        t.putInt("fe", r == null ? 0 : (int) Math.min(Integer.MAX_VALUE, r.value().fe() * menge * verbrauch(r.value()) * tempo()));
        t.putFloat("tempo", (float) tempo());
        t.putFloat("verbrauch", (float) verbrauch());
        t.putString("fest", fest == null ? "" : fest.toString());
        t.putBoolean("insNetz", insNetz);
        t.put("ein", tankRein.speichern(p));
        t.put("aus", tankRaus.speichern(p));
        byte[] s = new byte[6];
        for (int i = 0; i < 6; i++) {
            s[i] = (byte) seiten[i].ordinal();
        }
        t.putByteArray("seiten", s);
        int offen = 0;
        for (Auftrag a : auftraege) {
            offen += a.anzahl();
        }
        t.putInt("auftraege", offen);
        me.zustand(t);
        return t;
    }

    // ------------------------------------------------------------ Meldung an die Leitwarte

    @Override
    public Betrieb betrieb() {
        return lage == Lage.LAEUFT ? Betrieb.LAEUFT : lage == Lage.WARTET ? Betrieb.WARTET : Betrieb.STEHT;
    }

    @Override
    public String grund() {
        return "leerenwerk.lage." + lage.name().toLowerCase(java.util.Locale.ROOT);
    }

    @Override
    public Strom stromzaehler() {
        return strom;
    }

    @Override
    public Zaehlwerk zaehlwerk() {
        return zaehlwerk;
    }

    // ------------------------------------------------------------ Einstellungen kopieren

    public CompoundTag einstellungen() {
        CompoundTag t = new CompoundTag();
        t.putString("maschine", art.id());
        byte[] s = new byte[6];
        for (int i = 0; i < 6; i++) {
            s[i] = (byte) seiten[i].ordinal();
        }
        t.putByteArray("seiten", s);
        t.putBoolean("insNetz", insNetz);
        t.putString("fest", fest == null ? "" : fest.toString());
        me.einstellungen(t);
        return t;
    }

    /** Auf eine andere Maschinenart gehen nur die Seiten und der Netzanschluss über. */
    public void einstellen(CompoundTag t) {
        byte[] s = t.getByteArray("seiten");
        for (int i = 0; i < Math.min(6, s.length); i++) {
            seiten[i] = Seite.values()[Math.floorMod(s[i], 4)];
        }
        insNetz = !t.contains("insNetz") || t.getBoolean("insNetz");
        boolean gleich = t.getString("maschine").equals(art.id());
        if (gleich) {
            fest = t.getString("fest").isEmpty() ? null : ResourceLocation.tryParse(t.getString("fest"));
        }
        me.einstellen(t, gleich);
        inhaltNeu();
        invalidateCapabilities();
    }

    // ------------------------------------------------------------ Speichern

    /** Nie benutzt und nie eingestellt: Dann bleibt der Gegenstand stapelbar. */
    boolean unberuehrt() {
        CompoundTag e = einstellungen();
        CompoundTag neu = new MaschinenBE(worldPosition, getBlockState()).einstellungen();
        return e.equals(neu) && strom.getEnergyStored() == 0 && !beschaeftigt() && leer(rein) && leer(raus) && leer(proben) && leer(module) && leer(me.muster) && leer(tankRein) && leer(tankRaus);
    }

    private static boolean leer(Lager l) {
        return l.alles().stream().allMatch(ItemStack::isEmpty);
    }

    private static boolean leer(Tanks t) {
        for (int i = 0; i < t.getTanks(); i++) {
            if (!t.getFluidInTank(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.merge(einstellungen());
        t.put("rein", rein.serializeNBT(p));
        t.put("raus", raus.serializeNBT(p));
        t.put("proben", proben.serializeNBT(p));
        t.put("module", module.serializeNBT(p));
        t.put("tankRein", tankRein.speichern(p));
        t.put("tankRaus", tankRaus.speichern(p));
        t.putInt("strom", strom.getEnergyStored());
        if (laeuft != null) {
            t.putString("laeuft", laeuft.toString());
            t.putInt("menge", menge);
            t.putDouble("fortschritt", fortschritt);
        }
        t.putBoolean("fuersNetz", fuersNetz);
        ListTag offen = new ListTag();
        for (Auftrag a : auftraege) {
            CompoundTag c = new CompoundTag();
            c.putString("rezept", a.rezept().toString());
            c.putInt("anzahl", a.anzahl());
            offen.add(c);
        }
        t.put("auftraege", offen);
        ListTag fertigListe = new ListTag();
        for (ItemStack s : fertig) {
            CompoundTag c = new CompoundTag();
            c.put("ding", s.copyWithCount(1).save(p));
            c.putInt("menge", s.getCount());
            fertigListe.add(c);
        }
        t.put("fertig", fertigListe);
        ListTag fluessig = new ListTag();
        fertigFluessig.forEach(f -> fluessig.add(f.save(p)));
        t.put("fertigFluessig", fluessig);
        me.speichern(t, p);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        einstellen(t);
        rein.deserializeNBT(p, t.getCompound("rein"));
        raus.deserializeNBT(p, t.getCompound("raus"));
        proben.deserializeNBT(p, t.getCompound("proben"));
        module.deserializeNBT(p, t.getCompound("module"));
        tankRein.laden(p, t.getCompound("tankRein"));
        tankRaus.laden(p, t.getCompound("tankRaus"));
        strom.setzen(t.getInt("strom"));
        laeuft = t.contains("laeuft") ? ResourceLocation.tryParse(t.getString("laeuft")) : null;
        menge = t.getInt("menge");
        fortschritt = t.getDouble("fortschritt");
        fuersNetz = t.getBoolean("fuersNetz");
        auftraege.clear();
        for (Tag tag : t.getList("auftraege", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) tag;
            auftraege.add(new Auftrag(ResourceLocation.parse(c.getString("rezept")), c.getInt("anzahl")));
        }
        fertig.clear();
        for (Tag tag : t.getList("fertig", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) tag;
            fertig.add(ItemStack.parseOptional(p, c.getCompound("ding")).copyWithCount(c.getInt("menge")));
        }
        fertigFluessig.clear();
        for (Tag tag : t.getList("fertigFluessig", Tag.TAG_COMPOUND)) {
            fertigFluessig.add(FluidStack.parseOptional(p, (CompoundTag) tag));
        }
        unterwegs = !fertig.isEmpty() || !fertigFluessig.isEmpty();
        me.laden(t, p);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        me.anschliessen();
        Verzeichnis.eintragen(this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        me.trennen();
        Verzeichnis.austragen(this);
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        me.trennen();
        Verzeichnis.austragen(this);
    }

    // ------------------------------------------------------------ ME und Menü

    @Nullable
    @Override
    public IGridNode getGridNode(Direction dir) {
        return me.knoten();
    }

    @Override
    public AECableType getCableConnectionType(Direction dir) {
        return AECableType.SMART;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new MaschinenMenu(id, inv, this);
    }
}
