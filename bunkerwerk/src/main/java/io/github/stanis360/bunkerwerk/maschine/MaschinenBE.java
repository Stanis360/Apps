package io.github.stanis360.bunkerwerk.maschine;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import io.github.stanis360.bunkerwerk.Inhalt;
import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.Stufe;
import io.github.stanis360.bunkerwerk.me.Angebot;
import io.github.stanis360.bunkerwerk.me.WerksBE;
import io.github.stanis360.bunkerwerk.me.Werksnetz;
import io.github.stanis360.bunkerwerk.me.Zustand;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Eine der 72 Maschinen. Aufträge kommen aus zwei Richtungen: Zutaten in den Fächern (von Hand, Trichter, Leitung) oder bezahlte Bestellungen aus dem ME-Netz.
 * Je Durchgang laufen so viele gleiche Aufträge zusammen, wie die Ausbaustufe erlaubt.
 */
public final class MaschinenBE extends WerksBE implements ICraftingProvider, io.github.stanis360.bunkerwerk.item.AusbauItem.Ausbaubar {
    public static final int EIN = 6;
    public static final int AUS = 4;

    private record Bestellung(ResourceLocation rezept, int anzahl) {}

    private int stufe = 1;
    public final Lager ein = new Lager(EIN, () -> Math.max(512, 64 * gleichzeitig()), this::darfHinein, this::setChanged);
    public final Lager aus = new Lager(AUS, () -> Math.max(64, 64 * gleichzeitig()), (i, s) -> false, this::setChanged);
    public final Tanks tanks = new Tanks(2, 2, () -> 8000 * Math.max(1, gleichzeitig() / 2), this::darfHinein, this::setChanged);
    public final Strom strom = new Strom(() -> Math.max(20_000L, 40L * fe() * gleichzeitig()), this::setChanged);

    /** Für Rohre und Trichter: hinein nur in die Eingänge, heraus nur aus den Ausgängen. Bei fest gewähltem Rezept geht auch heraus, was es nicht braucht. */
    public final IItemHandler anschluss = new IItemHandler() {
        @Override
        public int getSlots() {
            return EIN + AUS;
        }

        @Override
        public ItemStack getStackInSlot(int i) {
            return i < EIN ? ein.getStackInSlot(i) : aus.getStackInSlot(i - EIN);
        }

        @Override
        public ItemStack insertItem(int i, ItemStack s, boolean nurProbe) {
            return i < EIN ? ein.insertItem(i, s, nurProbe) : s;
        }

        @Override
        public ItemStack extractItem(int i, int n, boolean nurProbe) {
            return i >= EIN ? aus.extractItem(i - EIN, n, nurProbe) : fremd(ein.getStackInSlot(i)) ? ein.extractItem(i, n, nurProbe) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int i) {
            return i < EIN ? ein.getSlotLimit(i) : aus.getSlotLimit(i - EIN);
        }

        @Override
        public boolean isItemValid(int i, ItemStack s) {
            return i < EIN && ein.isItemValid(i, s);
        }
    };

    private final List<Bestellung> bestellt = new ArrayList<>();
    /** Fertiges, das gerade nirgends hinpasst. */
    private final List<ItemStack> rest = new ArrayList<>();
    private final List<FluidStack> restFluid = new ArrayList<>();
    @Nullable
    private ResourceLocation laeuft;
    /** Zuletzt fertig geworden. Zwischen zwei Läufen zeigt das Menü es weiter an, sonst flackert die Anzeige. */
    @Nullable
    private ResourceLocation letztes;
    private int laeuftAnzahl;
    private int laeuftTicks;
    @Nullable
    private ResourceLocation gewaehlt;
    /** Rezepte, bei denen der Spieler von der Vorgabe abweicht. */
    private final Set<ResourceLocation> umgeschaltet = new HashSet<>();
    private final Map<AEItemKey, Angebot> angebote = new HashMap<>();
    private List<IPatternDetails> muster = List.of();
    private boolean musterNeu = true;
    @Nullable
    private Object rezeptStand;
    private Zustand zustand = Zustand.BEREIT;
    private int anNachlauf;
    private int pause;

    public MaschinenBE(BlockPos pos, BlockState state) {
        super(Register.MASCHINE_BE.get(), pos, state);
    }

    @Override
    protected void knotenEinrichten(IManagedGridNode k) {
        k.addService(ICraftingProvider.class, this);
    }

    public Inhalt.Maschine art() {
        return ((MaschinenBlock) getBlockState().getBlock()).art;
    }

    private int fe() {
        return art().fe();
    }

    @Override
    public int stufe() {
        return stufe;
    }

    public void stufe(int n) {
        stufe = Math.clamp(n, 1, Stufe.HOECHSTE);
        geaendert();
    }

    public int gleichzeitig() {
        return Stufe.gleichzeitig(stufe);
    }

    // ------------------------------------------------------------ Was hinein darf

    private boolean darfHinein(int i, ItemStack s) {
        // Eine Zutat belegt nur ein Fach, sonst verstopft ein Trichter alle mit derselben
        for (int j = 0; j < EIN; j++) {
            if (j != i && ItemStack.isSameItemSameComponents(ein.getStackInSlot(j), s)) {
                return false;
            }
        }
        RecipeHolder<Rezept> g = level == null ? null : Rezepte.finde(level, gewaehlt);
        return level == null || (g != null ? g.value().ein().stream().anyMatch(z -> z.zutat().test(s)) : Rezepte.braucht(level, art().id(), s));
    }

    /** Liegt noch von früher da, das fest gewählte Rezept kann damit nichts anfangen. */
    private boolean fremd(ItemStack s) {
        RecipeHolder<Rezept> g = s.isEmpty() || level == null ? null : Rezepte.finde(level, gewaehlt);
        return g != null && g.value().ein().stream().noneMatch(z -> z.zutat().test(s));
    }

    /** Ist diese Zutat hier richtig, oder geht es nur auch? Leitungen beliefern zuerst die Maschinen, für die sie der vorgesehene Weg ist. */
    public boolean bevorzugt(ItemStack s) {
        RecipeHolder<Rezept> g = Rezepte.finde(level, gewaehlt);
        return (g != null ? List.of(g) : Rezepte.von(level, art().id())).stream().anyMatch(h -> (g != null || h.value().netz()) && h.value().ein().stream().anyMatch(z -> z.zutat().test(s)));
    }

    private boolean darfHinein(int i, FluidStack f) {
        RecipeHolder<Rezept> g = level == null ? null : Rezepte.finde(level, gewaehlt);
        return level == null || (g != null ? g.value().fluidEin().stream().anyMatch(m -> m.fluid() == f.getFluid()) : Rezepte.braucht(level, art().id(), f));
    }

    // ------------------------------------------------------------ Arbeit

    @Override
    public void arbeiten() {
        if (musterNeu || (level.getGameTime() + worldPosition.hashCode()) % 100 == 0 && rezeptStand != Rezepte.von(level, art().id())) {
            musterBauen();
        }
        abgeben();
        Zustand neu = schritt();
        if (neu != zustand) {
            zustand = neu;
            setChanged();
        }
        // Kurze Pausen zwischen zwei Durchgängen sollen nicht flackern
        anNachlauf = neu == Zustand.LAEUFT ? 10 : Math.max(0, anNachlauf - 1);
        boolean an = anNachlauf > 0;
        if (getBlockState().getValue(MaschinenBlock.AN) != an) {
            level.setBlock(worldPosition, getBlockState().setValue(MaschinenBlock.AN, an), Block.UPDATE_CLIENTS);
        }
    }

    private Zustand schritt() {
        if (!eingeschaltet()) {
            return Zustand.AUS;
        }
        if (!rest.isEmpty() || !restFluid.isEmpty()) {
            return Zustand.VOLL;
        }
        if (laeuft == null) {
            if (pause > 0) {
                pause--;
                return zustand == Zustand.LAEUFT ? Zustand.BEREIT : zustand;
            }
            if (!anfangen()) {
                pause = 4;
                return ein.leer() ? Zustand.BEREIT : Zustand.FEHLT;
            }
        }
        RecipeHolder<Rezept> h = Rezepte.finde(level, laeuft);
        if (h == null) {
            laeuft = null;
            return Zustand.BEREIT;
        }
        long braucht = (long) h.value().fe() * laeuftAnzahl;
        if (strom.menge() < Math.max(braucht, strom.fassung() / 2)) {
            Werksnetz w = werk();
            if (w != null) {
                strom.laden(w.holen(strom.platz()), false);
            }
        }
        if (strom.menge() < braucht) {
            return Zustand.KEIN_STROM;
        }
        strom.nehmen(braucht, false);
        if (++laeuftTicks >= h.value().zeit()) {
            fertig(h.value());
        }
        return Zustand.LAEUFT;
    }

    private boolean anfangen() {
        if (!bestellt.isEmpty()) {
            Bestellung b = bestellt.removeFirst();
            ResourceLocation r = b.rezept;
            int n = Math.min(b.anzahl, gleichzeitig());
            // Der Überhang stellt sich hinten an, sonst kämen andere Aufträge nie dran
            if (n < b.anzahl) {
                bestellt.addLast(new Bestellung(r, b.anzahl - n));
            }
            beginne(r, n);
            return true;
        }
        RecipeHolder<Rezept> g = Rezepte.finde(level, gewaehlt);
        for (RecipeHolder<Rezept> h : g != null ? List.of(g) : Rezepte.von(level, art().id())) {
            int n = moeglich(h.value());
            if (n > 0) {
                verbrauchen(h.value(), n);
                beginne(h.id(), n);
                return true;
            }
        }
        return false;
    }

    private void beginne(ResourceLocation r, int n) {
        laeuft = r;
        laeuftAnzahl = n;
        laeuftTicks = 0;
        setChanged();
    }

    /** Wie oft das Rezept mit dem Inhalt der Fächer geht, höchstens so oft wie gleichzeitig erlaubt. */
    private int moeglich(Rezept r) {
        int n = gleichzeitig();
        for (Rezept.Zutat z : r.ein()) {
            int da = 0;
            for (int i = 0; i < EIN; i++) {
                if (z.zutat().test(ein.getStackInSlot(i))) {
                    da += ein.getStackInSlot(i).getCount();
                }
            }
            n = Math.min(n, da / z.anzahl());
        }
        for (Rezept.Menge m : r.fluidEin()) {
            int da = 0;
            for (int i = 0; i < 2; i++) {
                if (tanks.getFluidInTank(i).getFluid() == m.fluid()) {
                    da += tanks.getFluidInTank(i).getAmount();
                }
            }
            n = Math.min(n, da / m.menge());
        }
        return n;
    }

    private void verbrauchen(Rezept r, int n) {
        for (Rezept.Zutat z : r.ein()) {
            int noch = z.anzahl() * n;
            for (int i = 0; i < EIN && noch > 0; i++) {
                if (z.zutat().test(ein.getStackInSlot(i))) {
                    int k = Math.min(noch, ein.getStackInSlot(i).getCount());
                    ein.nehmen(i, k);
                    noch -= k;
                }
            }
        }
        for (Rezept.Menge m : r.fluidEin()) {
            int noch = m.menge() * n;
            for (int i = 0; i < 2 && noch > 0; i++) {
                if (tanks.getFluidInTank(i).getFluid() == m.fluid()) {
                    int k = Math.min(noch, tanks.getFluidInTank(i).getAmount());
                    tanks.nehmen(i, k);
                    noch -= k;
                }
            }
        }
    }

    private void fertig(Rezept r) {
        RandomSource zufall = level.random;
        for (Rezept.Ausgabe a : r.aus()) {
            int mal = laeuftAnzahl;
            if (!a.sicher()) {
                mal = 0;
                for (int i = 0; i < laeuftAnzahl; i++) {
                    mal += zufall.nextDouble() < a.chance() ? 1 : 0;
                }
            }
            if (mal > 0) {
                rest.add(new ItemStack(a.item(), a.anzahl() * mal));
            }
        }
        r.fluidAus().forEach(m -> restFluid.add(m.stapel(laeuftAnzahl)));
        letztes = laeuft;
        laeuft = null;
        pause = 0;
        abgeben();
        setChanged();
    }

    /** Fertiges geht ins ME-Netz, ohne Netz in die Ausgabefächer. Was dort noch von früher liegt, folgt nach. */
    private void abgeben() {
        boolean netz = verbunden();
        if (!rest.isEmpty()) {
            rest.replaceAll(s -> aus.verteilen(netz ? insNetz(s) : s, false));
            rest.removeIf(ItemStack::isEmpty);
            setChanged();
        }
        if (!restFluid.isEmpty()) {
            restFluid.replaceAll(f -> {
                FluidStack g = netz ? insNetz(f) : f;
                for (int runde = 0; runde < 2 && !g.isEmpty(); runde++) {
                    for (int i = 2; i < 4 && !g.isEmpty(); i++) {
                        if (tanks.getFluidInTank(i).isEmpty() == (runde == 1)) {
                            int n = tanks.fuellen(i, g, false);
                            g = n >= g.getAmount() ? FluidStack.EMPTY : g.copyWithAmount(g.getAmount() - n);
                        }
                    }
                }
                return g;
            });
            restFluid.removeIf(FluidStack::isEmpty);
            setChanged();
        }
        if (netz && level.getGameTime() % 10 == 0) {
            for (int i = 0; i < AUS; i++) {
                if (!aus.getStackInSlot(i).isEmpty()) {
                    aus.setStackInSlot(i, insNetz(aus.getStackInSlot(i)));
                }
            }
            for (int i = 2; i < 4; i++) {
                if (!tanks.getFluidInTank(i).isEmpty()) {
                    tanks.setzen(i, insNetz(tanks.getFluidInTank(i)));
                }
            }
        }
    }

    // ------------------------------------------------------------ Bestellungen aus dem ME-Netz

    public boolean angeboten(RecipeHolder<Rezept> h) {
        return h.value().netz() != umgeschaltet.contains(h.id());
    }

    private void musterBauen() {
        if (!knoten().isReady()) {
            return;
        }
        musterNeu = false;
        rezeptStand = Rezepte.von(level, art().id());
        angebote.clear();
        List<IPatternDetails> l = new ArrayList<>();
        for (Angebot a : Angebot.von(level, art().id(), this::angeboten)) {
            if (angebote.putIfAbsent(a.muster().getDefinition(), a) == null) {
                l.add(a.muster());
            }
        }
        muster = List.copyOf(l);
        ICraftingProvider.requestUpdate(knoten());
    }

    @Override
    public List<IPatternDetails> getAvailablePatterns() {
        return muster;
    }

    @Override
    public boolean pushPattern(IPatternDetails d, KeyCounter[] zutaten) {
        Angebot a = angebote.get(d.getDefinition());
        if (a == null || isBusy()) {
            return false;
        }
        // Gleiches gehört zusammen: Mehrere Aufträge zugleich wechseln sich beim Liefern ab, und einzeln abgearbeitet nützte keine Ausbaustufe etwas
        int i = 0;
        while (i < bestellt.size() && !bestellt.get(i).rezept.equals(a.rezept().id())) {
            i++;
        }
        if (i == bestellt.size()) {
            bestellt.add(new Bestellung(a.rezept().id(), 1));
        } else if (bestellt.get(i).anzahl >= 2 * gleichzeitig()) {
            return false;
        } else {
            bestellt.set(i, new Bestellung(a.rezept().id(), bestellt.get(i).anzahl + 1));
        }
        pause = 0;
        setChanged();
        return true;
    }

    @Override
    public boolean isBusy() {
        return !eingeschaltet() || bestellt.stream().mapToInt(Bestellung::anzahl).sum() >= 8 * gleichzeitig() || !rest.isEmpty() || !restFluid.isEmpty();
    }

    /** Alles, was beim Abbauen herausfällt: Fächer, Fertiges und die Zutaten bezahlter Aufträge. */
    public List<ItemStack> inhalt() {
        List<ItemStack> l = new ArrayList<>(rest);
        for (int i = 0; i < EIN; i++) {
            l.add(ein.getStackInSlot(i));
        }
        for (int i = 0; i < AUS; i++) {
            l.add(aus.getStackInSlot(i));
        }
        List<Bestellung> offen = new ArrayList<>(bestellt);
        if (laeuft != null) {
            offen.add(new Bestellung(laeuft, laeuftAnzahl));
        }
        for (Bestellung b : offen) {
            RecipeHolder<Rezept> h = Rezepte.finde(level, b.rezept);
            if (h != null) {
                h.value().ein().forEach(z -> l.add(Angebot.vertreter(z.zutat()).copyWithCount(z.anzahl() * b.anzahl)));
            }
        }
        l.removeIf(ItemStack::isEmpty);
        return l;
    }

    // ------------------------------------------------------------ Auskunft

    @Override
    public Zustand zustand() {
        return zustand;
    }

    @Override
    public double fortschritt() {
        RecipeHolder<Rezept> h = aktuell();
        return h == null ? 0 : Math.min(1, (double) laeuftTicks / h.value().zeit());
    }

    @Override
    public long leistung() {
        RecipeHolder<Rezept> h = zustand == Zustand.LAEUFT ? aktuell() : null;
        return h == null ? 0 : -(long) h.value().fe() * laeuftAnzahl;
    }

    /** Das Rezept, das gerade läuft. */
    @Nullable
    public RecipeHolder<Rezept> aktuell() {
        return Rezepte.finde(level, laeuft == null && zustand == Zustand.LAEUFT ? letztes : laeuft);
    }

    @Override
    public Component meldung() {
        RecipeHolder<Rezept> h = aktuell();
        if (h != null) {
            Component was = h.value().aus().isEmpty() ? h.value().fluidAus().getFirst().stapel(1).getHoverName() : h.value().aus().getFirst().item().getDescription();
            return laeuftAnzahl > 1 ? Component.literal(laeuftAnzahl + "× ").append(was) : was;
        }
        return zustand == Zustand.FEHLT ? fehlend() : zustand.text();
    }

    /** Nennt die erste Zutat, die dem gewählten Rezept fehlt, sonst dem, für das am meisten daliegt. */
    private Component fehlend() {
        RecipeHolder<Rezept> g = Rezepte.finde(level, gewaehlt);
        Component bester = Component.translatable("text.bunkerwerk.passt_nicht");
        int meiste = 0;
        for (RecipeHolder<Rezept> h : g != null ? List.of(g) : Rezepte.von(level, art().id())) {
            int da = 0;
            Component erste = null;
            for (Rezept.Zutat z : h.value().ein()) {
                int n = 0;
                for (int i = 0; i < EIN; i++) {
                    n += z.zutat().test(ein.getStackInSlot(i)) ? ein.getStackInSlot(i).getCount() : 0;
                }
                da += n > 0 ? 1 : 0;
                if (n < z.anzahl() && erste == null) {
                    erste = Component.literal(z.anzahl() - n + "× ").append(Angebot.vertreter(z.zutat()).getHoverName());
                }
            }
            for (Rezept.Menge m : h.value().fluidEin()) {
                int n = 0;
                for (int i = 0; i < 2; i++) {
                    n += tanks.getFluidInTank(i).getFluid() == m.fluid() ? tanks.getFluidInTank(i).getAmount() : 0;
                }
                da += n > 0 ? 1 : 0;
                if (n < m.menge() && erste == null) {
                    erste = Component.literal(m.menge() - n + " mB ").append(m.stapel(1).getHoverName());
                }
            }
            if (erste != null && (da > meiste || g != null)) {
                meiste = da;
                bester = Component.translatable("text.bunkerwerk.fehlt", erste);
            }
        }
        return bester;
    }

    @Override
    public void menueDaten(CompoundTag t) {
        super.menueDaten(t);
        t.putLong("strom", strom.menge());
        t.putLong("fassung", strom.fassung());
        t.putLong("leistung", leistung());
        RecipeHolder<Rezept> h = aktuell();
        t.putString("laeuft", h == null ? "" : h.id().toString());
        t.putInt("laeuftAnzahl", h == null ? 0 : laeuftAnzahl);
        t.putString("gewaehlt", gewaehlt == null ? "" : gewaehlt.toString());
        t.putInt("bestellt", bestellt.stream().mapToInt(Bestellung::anzahl).sum());
        t.put("tanks", tanks.speichern(level.registryAccess()));
        t.putInt("tankFassung", tanks.getTankCapacity(0));
        ListTag l = new ListTag();
        umgeschaltet.stream().sorted().forEach(r -> l.add(StringTag.valueOf(r.toString())));
        t.put("umgeschaltet", l);
    }

    /** {@code waehlen {rezept}}: nur noch dieses Rezept aus den Fächern, leer hebt auf. {@code anbieten {rezept}}: Angebot im ME-Netz umschalten. {@code leeren {tank}}: Tank ausschütten.
     * {@code fuellen {rezept, alles}}: Zutaten aus dem Inventar einlegen. */
    @Override
    public void aktion(ServerPlayer p, String was, CompoundTag t) {
        ResourceLocation r = t.getString("rezept").isEmpty() ? null : ResourceLocation.tryParse(t.getString("rezept"));
        switch (was) {
            case "waehlen" -> {
                RecipeHolder<Rezept> h = Rezepte.finde(level, r);
                gewaehlt = h != null && h.value().maschine().equals(art().id()) && !h.id().equals(gewaehlt) ? h.id() : null;
                pause = 0;
            }
            case "anbieten" -> {
                RecipeHolder<Rezept> h = Rezepte.finde(level, r);
                if (h != null && h.value().maschine().equals(art().id())) {
                    if (!umgeschaltet.remove(r)) {
                        umgeschaltet.add(r);
                    }
                    musterNeu = true;
                }
            }
            case "fuellen" -> {
                RecipeHolder<Rezept> h = Rezepte.finde(level, r);
                if (h != null && h.value().maschine().equals(art().id())) {
                    fuellen(p, h.value(), t.getBoolean("alles") ? gleichzeitig() : 1);
                }
            }
            case "leeren" -> {
                int i = t.getInt("tank");
                if (i >= 0 && i < 4) {
                    tanks.setzen(i, FluidStack.EMPTY);
                }
            }
            default -> super.aktion(p, was, t);
        }
        setChanged();
    }

    /** Legt die Zutaten aus dem Inventar des Spielers ein. Was nicht zum Rezept gehört, bekommt er vorher zurück. */
    private void fuellen(ServerPlayer p, Rezept r, int mal) {
        for (int i = 0; i < EIN; i++) {
            ItemStack da = ein.getStackInSlot(i);
            if (!da.isEmpty() && r.ein().stream().noneMatch(z -> z.zutat().test(da))) {
                ein.setStackInSlot(i, ItemStack.EMPTY);
                ItemStack weg = da.copy();
                while (!weg.isEmpty()) {
                    p.getInventory().placeItemBackInInventory(weg.split(weg.getMaxStackSize()));
                }
            }
        }
        for (Rezept.Zutat z : r.ein()) {
            int noch = z.anzahl() * mal;
            for (int i = 0; i < EIN; i++) {
                noch -= z.zutat().test(ein.getStackInSlot(i)) ? ein.getStackInSlot(i).getCount() : 0;
            }
            for (ItemStack s : p.getInventory().items) {
                if (noch > 0 && !s.isEmpty() && z.zutat().test(s)) {
                    int n = Math.min(noch, s.getCount());
                    ItemStack rest = s.copyWithCount(n);
                    // Erst zu Gleichem, dann in ein leeres Fach
                    for (int runde = 0; runde < 2; runde++) {
                        for (int i = 0; i < EIN && !rest.isEmpty(); i++) {
                            if (ein.getStackInSlot(i).isEmpty() == (runde == 1)) {
                                rest = ein.insertItem(i, rest, false);
                            }
                        }
                    }
                    s.shrink(n - rest.getCount());
                    noch -= n - rest.getCount();
                }
            }
        }
        pause = 0;
    }

    // ------------------------------------------------------------ Speichern

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.putInt("stufe", stufe);
        t.put("ein", ein.speichern(p));
        t.put("aus_", aus.speichern(p));
        t.put("tanks", tanks.speichern(p));
        t.putLong("strom", strom.menge());
        ListTag b = new ListTag();
        for (Bestellung x : bestellt) {
            CompoundTag e = new CompoundTag();
            e.putString("rezept", x.rezept.toString());
            e.putInt("anzahl", x.anzahl);
            b.add(e);
        }
        t.put("bestellt", b);
        if (laeuft != null) {
            t.putString("laeuft", laeuft.toString());
            t.putInt("laeuftAnzahl", laeuftAnzahl);
            t.putInt("laeuftTicks", laeuftTicks);
        }
        if (gewaehlt != null) {
            t.putString("gewaehlt", gewaehlt.toString());
        }
        ListTag u = new ListTag();
        umgeschaltet.forEach(r -> u.add(StringTag.valueOf(r.toString())));
        t.put("umgeschaltet", u);
        Lager r = new Lager(rest.size(), () -> Integer.MAX_VALUE, (i, s) -> true, () -> {});
        for (int i = 0; i < rest.size(); i++) {
            r.setStackInSlot(i, rest.get(i));
        }
        t.put("rest", r.speichern(p));
        ListTag f = new ListTag();
        restFluid.forEach(x -> f.add(x.saveOptional(p)));
        t.put("restFluid", f);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        stufe = Math.clamp(t.getInt("stufe"), 1, Stufe.HOECHSTE);
        if (!t.contains("ein")) {
            return; // Nur der kurze Stand für den Client
        }
        ein.laden(t.getList("ein", Tag.TAG_COMPOUND), p);
        aus.laden(t.getList("aus_", Tag.TAG_COMPOUND), p);
        tanks.laden(t.getList("tanks", Tag.TAG_COMPOUND), p);
        strom.setzen(t.getLong("strom"));
        bestellt.clear();
        for (Tag e : t.getList("bestellt", Tag.TAG_COMPOUND)) {
            bestellt.add(new Bestellung(ResourceLocation.parse(((CompoundTag) e).getString("rezept")), ((CompoundTag) e).getInt("anzahl")));
        }
        laeuft = t.contains("laeuft") ? ResourceLocation.parse(t.getString("laeuft")) : null;
        laeuftAnzahl = t.getInt("laeuftAnzahl");
        laeuftTicks = t.getInt("laeuftTicks");
        gewaehlt = t.contains("gewaehlt") ? ResourceLocation.parse(t.getString("gewaehlt")) : null;
        umgeschaltet.clear();
        t.getList("umgeschaltet", Tag.TAG_STRING).forEach(e -> umgeschaltet.add(ResourceLocation.parse(e.getAsString())));
        rest.clear();
        ListTag r = t.getList("rest", Tag.TAG_COMPOUND);
        Lager l = new Lager(r.size(), () -> Integer.MAX_VALUE, (i, s) -> true, () -> {});
        l.laden(r, p);
        for (int i = 0; i < l.getSlots(); i++) {
            rest.add(l.getStackInSlot(i));
        }
        rest.removeIf(ItemStack::isEmpty);
        restFluid.clear();
        t.getList("restFluid", Tag.TAG_COMPOUND).forEach(e -> restFluid.add(FluidStack.parseOptional(p, (CompoundTag) e)));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider p) {
        CompoundTag t = super.getUpdateTag(p);
        t.putInt("stufe", stufe);
        return t;
    }
}
