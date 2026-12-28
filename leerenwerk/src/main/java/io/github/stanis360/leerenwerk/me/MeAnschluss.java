package io.github.stanis360.leerenwerk.me;

import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.implementations.blockentities.ICraftingMachine;
import appeng.api.implementations.blockentities.PatternContainerGroup;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IGridNodeListener;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import io.github.stanis360.leerenwerk.Stufe;
import io.github.stanis360.leerenwerk.maschine.Lager;
import io.github.stanis360.leerenwerk.maschine.MaschinenBE;
import io.github.stanis360.leerenwerk.maschine.Rezept;
import io.github.stanis360.leerenwerk.maschine.Rezepte;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

/**
 * Hängt eine Maschine ohne Schnittstelle und ohne Kanal ans ME-Netz. Sie bietet dort Muster an, nimmt Aufträge an, legt Ergebnisse ab und hält auf Wunsch
 * von selbst einen Vorrat.
 */
public final class MeAnschluss implements ICraftingProvider, IActionHost, ICraftingMachine {
    /** Woher die Muster kommen. */
    public enum Musterart {
        /** Die Maschine schreibt sie selbst, für jedes angehakte Rezept eins. */
        AUTO,
        /** Kodierte Muster liegen in der Maschine. */
        EIGENE,
        /** Die Maschine bietet nichts an, ein Pattern Provider daneben beliefert sie. */
        PROVIDER
    }

    private record Angebot(ResourceLocation rezept, int vielfaches) {}

    private static final IGridNodeListener<MeAnschluss> HOERER = new IGridNodeListener<>() {
        @Override
        public void onSaveChanges(MeAnschluss a, IGridNode node) {
            a.be.setChanged();
        }

        @Override
        public void onStateChanged(MeAnschluss a, IGridNode node, State state) {
            a.neu = true;
        }
    };

    /**
     * Diese Maschinen trennen einen Stoff in mehrere. Das Netz kann nur die erste Ausgabe eines Musters bestellen,
     * darum bieten sie jede weitere Ausgabe mit einem eigenen Muster an. Überall sonst ist die zweite Ausgabe nur ein Rest,
     * und niemand will einen Quantenkern bauen, um an Helium zu kommen.
     */
    private static final Set<String> TRENNER = Set.of("trennsaeule", "elektrolysebad", "saeurebad", "baumkammer", "pflanzenkammer", "zelltank", "beutesimulator");

    /** Ohne diese Liste verlangt das Muster für Holzkohle Schwarzeiche, nur weil sie im Tag vorn steht. */
    private static final Set<Item> UEBLICH = Set.of(Items.OAK_LOG, Items.OAK_LEAVES, Items.OAK_SAPLING, Items.WHITE_WOOL, Items.WHEAT, Items.WHEAT_SEEDS, Items.DIRT,
            Items.STONE, Items.COBBLESTONE, Items.SAND, Items.GRAVEL, Items.COAL, Items.OBSIDIAN);

    private final MaschinenBE be;
    private final IActionSource quelle = IActionSource.ofMachine(this);
    public final Lager muster = new Lager(9, () -> 1, (i, s) -> PatternDetailsHelper.isEncodedPattern(s), this::musterNeu);
    @Nullable
    private IManagedGridNode knoten;
    @Nullable
    private CompoundTag knotenDaten;
    private Musterart art = Musterart.AUTO;
    private int buendel = 1;
    private final Set<ResourceLocation> angehakt = new LinkedHashSet<>();
    private final Map<ResourceLocation, Integer> vorrat = new TreeMap<>();
    private final List<IPatternDetails> angebote = new ArrayList<>();
    private final Map<AEItemKey, Angebot> zuordnung = new HashMap<>();
    private int unbrauchbar;
    /** Welche Zutat für den Vorrat gerade nicht im Netz liegt, als Text für das Menü. */
    private String vorratFehlt = "";
    private boolean neu = true;

    public MeAnschluss(MaschinenBE be) {
        this.be = be;
    }

    // ------------------------------------------------------------ Knoten

    public void anschliessen() {
        if (be.getLevel() == null || be.getLevel().isClientSide || knoten != null) {
            return;
        }
        GridHelper.onFirstTick(be, b -> {
            if (knoten != null || b.isRemoved()) {
                return;
            }
            knoten = GridHelper.createManagedNode(this, HOERER).setInWorldNode(true).setTagName("knoten").setIdlePowerUsage(0.5)
                    .setVisualRepresentation(b.getBlockState().getBlock()).addService(ICraftingProvider.class, this);
            if (knotenDaten != null) {
                knoten.loadFromNBT(knotenDaten);
            }
            if (besitzer != null) {
                knoten.setOwningPlayer(besitzer);
            }
            knoten.create(b.getLevel(), b.getBlockPos());
            neu = true;
        });
    }

    @Nullable
    private Player besitzer;

    public void besitzer(Player p) {
        besitzer = p;
    }

    public void trennen() {
        if (knoten != null) {
            knoten.destroy();
            knoten = null;
        }
    }

    @Nullable
    public IGridNode knoten() {
        return knoten == null ? null : knoten.getNode();
    }

    @Override
    public IGridNode getActionableNode() {
        return knoten();
    }

    /** Hängt an einem Netz mit Strom, und das besteht nicht nur aus der Maschine selbst. */
    public boolean verbunden() {
        return knoten != null && knoten.isActive() && knoten.getGrid() != null && knoten.getGrid().size() > 1;
    }

    public void tick() {
        if (neu && knoten != null && knoten.isReady()) {
            neu = false;
            angeboteBauen();
            ICraftingProvider.requestUpdate(knoten);
        }
        if (!vorrat.isEmpty() && (be.getLevel().getGameTime() + be.getBlockPos().hashCode()) % 10 == 0 && !be.beschaeftigt() && verbunden()) {
            nachfuellen();
        }
    }

    public void musterNeu() {
        neu = true;
        be.setChanged();
    }

    // ------------------------------------------------------------ Lager

    public ItemStack einlagern(ItemStack s) {
        if (s.isEmpty() || !verbunden()) {
            return s;
        }
        long n = knoten.getGrid().getStorageService().getInventory().insert(AEItemKey.of(s), s.getCount(), Actionable.MODULATE, quelle);
        return n >= s.getCount() ? ItemStack.EMPTY : s.copyWithCount((int) (s.getCount() - n));
    }

    public FluidStack einlagern(FluidStack f) {
        if (f.isEmpty() || !verbunden()) {
            return f;
        }
        long n = knoten.getGrid().getStorageService().getInventory().insert(AEFluidKey.of(f), f.getAmount(), Actionable.MODULATE, quelle);
        return n >= f.getAmount() ? FluidStack.EMPTY : f.copyWithAmount((int) (f.getAmount() - n));
    }

    /** Holt Zutaten selbst aus dem Netz, solange vom Ergebnis weniger als gewünscht da ist. */
    private void nachfuellen() {
        vorratFehlt = "";
        IGrid netz = knoten.getGrid();
        KeyCounter bestand = netz.getStorageService().getCachedInventory();
        for (Map.Entry<ResourceLocation, Integer> e : vorrat.entrySet()) {
            RecipeHolder<Rezept> h = Rezepte.finde(be.getLevel(), be.art().id(), e.getKey());
            if (h == null || !be.probenDa(h.value())) {
                continue;
            }
            Rezept r = h.value();
            AEKey ziel = r.ausgaben().isEmpty() ? AEFluidKey.of(r.fluessigAus().getFirst().fluid()) : AEItemKey.of(r.ausgaben().getFirst().item());
            double je = r.ausgaben().isEmpty() ? r.fluessigAus().getFirst().menge() : r.ausgaben().getFirst().anzahl() * r.ausgaben().getFirst().chance();
            long fehlt = e.getValue() - bestand.get(ziel);
            if (fehlt <= 0) {
                continue;
            }
            long n = Math.min(Stufe.gleichzeitig(be.stufe()), (long) Math.ceil(fehlt / je));
            Map<AEKey, Long> brauche = new HashMap<>();
            for (Rezept.Zutat z : r.eingaben()) {
                AEKey bester = null;
                for (ItemStack s : z.zutat().getItems()) {
                    AEKey k = AEItemKey.of(s);
                    if (bester == null || bestand.get(k) > bestand.get(bester)) {
                        bester = k;
                    }
                }
                if (bester == null) {
                    n = 0;
                    break;
                }
                brauche.merge(bester, (long) z.anzahl(), Long::sum);
            }
            for (Rezept.Menge m : r.fluessigEin()) {
                brauche.merge(AEFluidKey.of(m.fluid()), (long) m.menge(), Long::sum);
            }
            var lager = netz.getStorageService().getInventory();
            for (Map.Entry<AEKey, Long> b : brauche.entrySet()) {
                if (n > 0) {
                    n = Math.min(n, lager.extract(b.getKey(), b.getValue() * n, Actionable.SIMULATE, quelle) / b.getValue());
                }
            }
            if (n <= 0) {
                if (vorratFehlt.isEmpty()) {
                    vorratFehlt = brauche.entrySet().stream().filter(b -> bestand.get(b.getKey()) < b.getValue()).findFirst()
                            .map(b -> net.minecraft.network.chat.Component.Serializer.toJson(b.getKey().getDisplayName(), be.getLevel().registryAccess())).orElse("");
                }
                continue;
            }
            for (Map.Entry<AEKey, Long> b : brauche.entrySet()) {
                lager.extract(b.getKey(), b.getValue() * n, Actionable.MODULATE, quelle);
            }
            be.auftrag(e.getKey(), (int) n);
            return;
        }
    }

    // ------------------------------------------------------------ Muster

    private void angeboteBauen() {
        angebote.clear();
        zuordnung.clear();
        unbrauchbar = 0;
        if (art == Musterart.AUTO) {
            Map<AEKey, Nebenausgabe> neben = new HashMap<>();
            Set<AEKey> haupt = new java.util.HashSet<>();
            for (ResourceLocation id : angehakt) {
                RecipeHolder<Rezept> r = Rezepte.finde(be.getLevel(), be.art().id(), id);
                if (r == null || !be.probenDa(r.value())) {
                    continue;
                }
                IPatternDetails d = anbieten(r, null);
                if (d == null) {
                    continue;
                }
                haupt.add(d.getPrimaryOutput().what());
                if (TRENNER.contains(be.art().id())) {
                    for (GenericStack g : sichereAusgaben(r.value(), buendel)) {
                        neben.merge(g.what(), new Nebenausgabe(r, d.getInputs().length, g.amount()), Nebenausgabe::besser);
                    }
                }
            }
            neben.forEach((was, n) -> {
                if (!haupt.contains(was)) {
                    anbieten(n.rezept(), was);
                }
            });
        } else if (art == Musterart.EIGENE) {
            for (ItemStack m : muster.alles()) {
                if (m.isEmpty()) {
                    continue;
                }
                IPatternDetails d = PatternDetailsHelper.decodePattern(m, be.getLevel());
                Angebot a = d == null ? null : zuordnen(d);
                if (a == null) {
                    unbrauchbar++;
                } else if (zuordnung.put(d.getDefinition(), a) == null) {
                    angebote.add(d);
                }
            }
        }
    }

    /** Die sparsamste Quelle für eine Nebenausgabe: wenige Zutaten, dann viel Ertrag. */
    private record Nebenausgabe(RecipeHolder<Rezept> rezept, int zutaten, long menge) {
        Nebenausgabe besser(Nebenausgabe b) {
            return b.zutaten < zutaten || b.zutaten == zutaten && b.menge > menge ? b : this;
        }
    }

    @Nullable
    private IPatternDetails anbieten(RecipeHolder<Rezept> r, @Nullable AEKey zuerst) {
        ItemStack m = schreiben(r.value(), buendel, zuerst);
        IPatternDetails d = m.isEmpty() ? null : PatternDetailsHelper.decodePattern(m, be.getLevel());
        if (d != null) {
            angebote.add(d);
            zuordnung.put(d.getDefinition(), new Angebot(r.id(), buendel));
        }
        return d;
    }

    public static ItemStack schreiben(Rezept r, int vielfaches) {
        return schreiben(r, vielfaches, null);
    }

    private static List<GenericStack> sichereAusgaben(Rezept r, int vielfaches) {
        List<GenericStack> aus = new ArrayList<>();
        for (Rezept.Ausgabe a : r.ausgaben()) {
            if (a.sicher()) {
                aus.add(new GenericStack(AEItemKey.of(a.item()), (long) a.anzahl() * vielfaches));
            }
        }
        for (Rezept.Menge m : r.fluessigAus()) {
            aus.add(new GenericStack(AEFluidKey.of(m.fluid()), (long) m.menge() * vielfaches));
        }
        return aus;
    }

    /** Das Verarbeitungsmuster zu einem Rezept. Zufällige Beigaben stehen nicht darin, sonst würde das Netz vergeblich darauf warten. */
    private static ItemStack schreiben(Rezept r, int vielfaches, @Nullable AEKey zuerst) {
        List<GenericStack> ein = new ArrayList<>();
        List<GenericStack> aus = sichereAusgaben(r, vielfaches);
        for (Rezept.Zutat z : r.eingaben()) {
            ItemStack s = vertreter(z.zutat());
            if (s.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ein.add(new GenericStack(AEItemKey.of(s), (long) z.anzahl() * vielfaches));
        }
        for (Rezept.Menge m : r.fluessigEin()) {
            ein.add(new GenericStack(AEFluidKey.of(m.fluid()), (long) m.menge() * vielfaches));
        }
        if (zuerst != null) {
            aus.sort(java.util.Comparator.comparing(g -> !g.what().equals(zuerst)));
        }
        // Verspricht ein Muster auch seine Reste, verplant das Netz sie, bevor es sie gibt: Der Quantenkern gibt Helium zurück,
        // das Netz verbraucht dafür das Helium, das der Quantenkern selbst braucht, und der Auftrag steht für immer.
        // Beim Trennen eines einzelnen Stoffs kann das nicht passieren.
        if (ein.size() > 1 && aus.size() > 1) {
            aus = aus.subList(0, 1);
        }
        return ein.isEmpty() || aus.isEmpty() ? ItemStack.EMPTY : PatternDetailsHelper.encodeProcessingPattern(ein, aus);
    }

    /** Steht ein ganzer Tag im Rezept, nimmt das Muster den Gegenstand, den es im Pack am ehesten gibt. */
    public static ItemStack vertreter(Ingredient z) {
        ItemStack bester = ItemStack.EMPTY;
        int rang = 9;
        for (ItemStack s : z.getItems()) {
            int hier = switch (BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace()) {
                case "minecraft" -> UEBLICH.contains(s.getItem()) ? 0 : 1;
                case "leerenwerk" -> 2;
                case "ae2" -> 3;
                default -> 4;
            };
            if (hier < rang) {
                rang = hier;
                bester = s;
            }
        }
        return bester;
    }

    /** Sucht das Rezept zu einem fremden Muster. Es muss ein ganzes Vielfaches davon sein. */
    @Nullable
    private Angebot zuordnen(IPatternDetails d) {
        Map<AEKey, Long> ein = new HashMap<>();
        for (IPatternDetails.IInput i : d.getInputs()) {
            GenericStack g = i.getPossibleInputs()[0];
            ein.merge(g.what(), g.amount() * i.getMultiplier(), Long::sum);
        }
        for (RecipeHolder<Rezept> h : Rezepte.von(be.getLevel(), be.art().id())) {
            long k = vielfaches(h.value(), ein);
            if (k > 0 && k <= Integer.MAX_VALUE && liefert(h.value(), k, d.getOutputs())) {
                return new Angebot(h.id(), (int) k);
            }
        }
        return null;
    }

    private static long vielfaches(Rezept r, Map<AEKey, Long> ein) {
        if (r.eingaben().size() + r.fluessigEin().size() != ein.size()) {
            return 0;
        }
        long k = 0;
        Set<AEKey> weg = new java.util.HashSet<>();
        for (Rezept.Menge m : r.fluessigEin()) {
            AEKey key = AEFluidKey.of(m.fluid());
            long da = ein.getOrDefault(key, 0L);
            if (da == 0 || da % m.menge() != 0 || k != 0 && da / m.menge() != k) {
                return 0;
            }
            k = da / m.menge();
            weg.add(key);
        }
        for (Rezept.Zutat z : r.eingaben()) {
            boolean gefunden = false;
            for (Map.Entry<AEKey, Long> e : ein.entrySet()) {
                if (e.getKey() instanceof AEItemKey i && !weg.contains(i) && z.zutat().test(i.toStack()) && e.getValue() % z.anzahl() == 0
                        && (k == 0 || e.getValue() / z.anzahl() == k)) {
                    k = e.getValue() / z.anzahl();
                    weg.add(i);
                    gefunden = true;
                    break;
                }
            }
            if (!gefunden) {
                return 0;
            }
        }
        return k;
    }

    private static boolean liefert(Rezept r, long k, List<GenericStack> soll) {
        for (GenericStack g : soll) {
            long da = 0;
            for (Rezept.Ausgabe a : r.ausgaben()) {
                if (a.sicher() && g.what() instanceof AEItemKey i && i.getItem() == a.item()) {
                    da += a.anzahl() * k;
                }
            }
            for (Rezept.Menge m : r.fluessigAus()) {
                if (g.what() instanceof AEFluidKey f && f.getFluid() == m.fluid()) {
                    da += m.menge() * k;
                }
            }
            if (da < g.amount()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public List<IPatternDetails> getAvailablePatterns() {
        return List.copyOf(angebote);
    }

    @Override
    public boolean pushPattern(IPatternDetails d, KeyCounter[] zutaten) {
        Angebot a = zuordnung.get(d.getDefinition());
        if (a == null || !verbunden() || isBusy()) {
            return false;
        }
        be.auftrag(a.rezept(), a.vielfaches());
        return true;
    }

    @Override
    public boolean isBusy() {
        return !be.hatPlatzFuerAuftrag();
    }

    // ------------------------------------------------------------ Pattern Provider daneben

    /** Am Netz nimmt die Maschine von einem Pattern Provider nur, was sie wirklich herstellt. Sonst landen Zutaten beim falschen Nachbarn. */
    @Override
    public boolean acceptsPlans() {
        return verbunden();
    }

    @Override
    public boolean pushPattern(IPatternDetails d, KeyCounter[] zutaten, Direction seite) {
        Angebot a = isBusy() ? null : zuordnen(d);
        if (a == null || !be.probenDa(Rezepte.finde(be.getLevel(), be.art().id(), a.rezept()).value())) {
            return false;
        }
        be.auftrag(a.rezept(), a.vielfaches());
        return true;
    }

    @Override
    public PatternContainerGroup getCraftingMachineInfo() {
        return new PatternContainerGroup(AEItemKey.of(be.getBlockState().getBlock()), be.getDisplayName(), List.of());
    }

    // ------------------------------------------------------------ Einstellungen

    public Musterart art() {
        return art;
    }

    public void art(Musterart a) {
        art = a;
        musterNeu();
    }

    public void buendel(int n) {
        buendel = Math.clamp(n, 1, 256);
        musterNeu();
    }

    public boolean angehakt(ResourceLocation id) {
        return angehakt.contains(id);
    }

    public void anhaken(ResourceLocation id, boolean an) {
        if (an ? angehakt.add(id) : angehakt.remove(id)) {
            musterNeu();
        }
    }

    public void vorrat(ResourceLocation id, int n) {
        if (n <= 0) {
            vorrat.remove(id);
        } else {
            vorrat.put(id, n);
        }
        be.setChanged();
    }

    public void einstellungen(CompoundTag t) {
        t.putInt("musterart", art.ordinal());
        t.putInt("buendel", buendel);
        ListTag l = new ListTag();
        angehakt.stream().sorted().forEach(r -> l.add(StringTag.valueOf(r.toString())));
        t.put("angehakt", l);
        CompoundTag v = new CompoundTag();
        vorrat.forEach((r, n) -> v.putInt(r.toString(), n));
        t.put("vorrat", v);
    }

    public void einstellen(CompoundTag t, boolean gleicheMaschine) {
        art = Musterart.values()[Math.floorMod(t.getInt("musterart"), 3)];
        buendel = Math.max(1, t.getInt("buendel"));
        if (gleicheMaschine) {
            angehakt.clear();
            for (Tag r : t.getList("angehakt", Tag.TAG_STRING)) {
                angehakt.add(ResourceLocation.parse(r.getAsString()));
            }
            vorrat.clear();
            CompoundTag v = t.getCompound("vorrat");
            v.getAllKeys().forEach(k -> vorrat.put(ResourceLocation.parse(k), v.getInt(k)));
        }
        musterNeu();
    }

    /** Name der Zutat als JSON, die dem Vorrat fehlt, sonst leer. */
    public String vorratFehlt() {
        return vorrat.isEmpty() || be.beschaeftigt() ? "" : vorratFehlt;
    }

    public void zustand(CompoundTag t) {
        einstellungen(t);
        t.putString("vorratFehlt", vorratFehlt());
        t.putBoolean("netz", verbunden());
        t.putInt("angebote", angebote.size());
        t.putInt("unbrauchbar", unbrauchbar);
    }

    public void speichern(CompoundTag t, HolderLookup.Provider p) {
        t.put("muster", muster.serializeNBT(p));
        if (knoten != null) {
            CompoundTag k = new CompoundTag();
            knoten.saveToNBT(k);
            t.put("knoten", k);
        } else if (knotenDaten != null) {
            t.put("knoten", knotenDaten);
        }
    }

    public void laden(CompoundTag t, HolderLookup.Provider p) {
        muster.deserializeNBT(p, t.getCompound("muster"));
        knotenDaten = t.contains("knoten") ? t.getCompound("knoten") : null;
    }
}
