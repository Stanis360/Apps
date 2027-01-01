package io.github.stanis360.bunkerwerk.anlage;

import appeng.api.networking.GridHelper;
import appeng.api.networking.IGridNode;
import io.github.stanis360.bunkerwerk.Stufe;
import io.github.stanis360.bunkerwerk.item.AusbauItem;
import io.github.stanis360.bunkerwerk.maschine.Lager;
import io.github.stanis360.bunkerwerk.maschine.Strom;
import io.github.stanis360.bunkerwerk.maschine.Tanks;
import io.github.stanis360.bunkerwerk.me.WerksBE;
import io.github.stanis360.bunkerwerk.me.Werksnetz;
import io.github.stanis360.bunkerwerk.me.Zustand;
import io.github.stanis360.bunkerwerk.net.WerksMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/** Was alle elf Anlagen gemeinsam haben: Ausbaustufe, Strom, Fächer, Anschlüsse an der ganzen Hülle und der Weg ins Menü. */
public abstract class AnlagenBE extends WerksBE implements AusbauItem.Ausbaubar, WerksMenu.Faecher {
    private static final IItemHandler KEINE = new ItemStackHandler(0);

    private int stufe = 1;
    protected Zustand zustand = Zustand.BEREIT;
    private int nachlauf;
    /** FE je Tick, zuletzt. */
    protected long fluss;
    private boolean angeschlossen;

    protected AnlagenBE(BlockPos pos, BlockState state) {
        super(AnlagenRegister.typ(state), pos, state);
    }

    public AnlagenBlock art() {
        return (AnlagenBlock) getBlockState().getBlock();
    }

    public Direction vorn() {
        return getBlockState().getValue(AnlagenBlock.SEITE);
    }

    @Override
    public int stufe() {
        return stufe;
    }

    @Override
    public void stufe(int n) {
        stufe = Math.clamp(n, 1, Stufe.HOECHSTE);
        geaendert();
    }

    /** 1, 4, 16, 64, 256. */
    public int faktor() {
        return Stufe.gleichzeitig(stufe);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!level.isClientSide && art().gross) {
            // Füllblöcke im Nachbarchunk haben bis jetzt ins Leere gezeigt
            BlockPos.betweenClosed(worldPosition.offset(-1, -1, -1), worldPosition.offset(1, 1, 1)).forEach(level::invalidateCapabilities);
        }
    }

    // ------------------------------------------------------------ Was Unterklassen haben können

    @Nullable
    protected Strom strom() {
        return null;
    }

    @Nullable
    protected Tanks tanks() {
        return null;
    }

    /** Alle Fächer im Menü, Client und Server gleich viele. */
    @Nullable
    protected Lager lager() {
        return null;
    }

    /** Ein Tick Arbeit. Läuft nur, wenn eingeschaltet. */
    protected abstract Zustand schritt();

    /** Was von außen zugänglich ist. */
    @Nullable
    public IItemHandler items() {
        return lager();
    }

    @Nullable
    public IFluidHandler fluide() {
        return tanks();
    }

    /** Wie {@link #fluide}, aber der Eimer in der Hand darf mehr. */
    public IFluidHandler vonHand() {
        return fluide();
    }

    @Nullable
    public IEnergyStorage energie() {
        return strom() == null ? null : strom().einlass;
    }

    // ------------------------------------------------------------ Arbeit

    @Override
    public void arbeiten() {
        if (knoten().isReady() && (!angeschlossen || (level.getGameTime() + worldPosition.hashCode()) % 100 == 0)) {
            angeschlossen = true;
            anschliessen();
        }
        Zustand neu = eingeschaltet() ? schritt() : ruhen();
        if (neu != zustand) {
            zustand = neu;
            setChanged();
        }
        nachlauf = zeigtLauf(neu) ? 10 : Math.max(0, nachlauf - 1);
        boolean an = nachlauf > 0;
        if (getBlockState().getValue(AnlagenBlock.AN) != an) {
            level.setBlock(worldPosition, getBlockState().setValue(AnlagenBlock.AN, an), Block.UPDATE_CLIENTS);
        }
    }

    protected boolean zeigtLauf(Zustand z) {
        return z == Zustand.LAEUFT;
    }

    /** Ausgeschaltet. */
    protected Zustand ruhen() {
        fluss = 0;
        return Zustand.AUS;
    }

    /** Füllt den eigenen Speicher aus den Akkus im ME-Netz, wenn er halb leer ist oder für den nächsten Schritt nicht reicht. */
    protected boolean stromDa(long braucht) {
        Strom s = strom();
        if (s.menge() < Math.max(braucht, s.fassung() / 2)) {
            Werksnetz w = werk();
            if (w != null) {
                s.laden(w.holen(s.platz()), false);
            }
        }
        return s.menge() >= braucht;
    }

    // ------------------------------------------------------------ ME-Anschluss an der ganzen Hülle

    /**
     * Ein Kabel sucht nur, wenn es selbst gesetzt wird oder sich ändert. War es vor der Anlage da, stellen wir die Verbindung her.
     * Umgekehrt findet jedes Kabel über den Füllblock den Kern ({@link #vonAussen}).
     */
    private void anschliessen() {
        if (!art().gross) {
            return;
        }
        IGridNode wir = knoten().getNode();
        for (Direction d : Direction.values()) {
            for (BlockPos p : flaeche(d)) {
                BlockPos nachbar = p.relative(d);
                if (!level.isLoaded(nachbar)) {
                    continue;
                }
                IGridNode n = GridHelper.getExposedNode(level, nachbar, d.getOpposite());
                if (n != null && n != wir && passt(wir, n) && wir.getConnections().stream().noneMatch(v -> v.getOtherSide(wir) == n)) {
                    appeng.me.GridConnection.create(wir, n, d);
                }
            }
        }
    }

    private static boolean passt(IGridNode a, IGridNode b) {
        var keine = appeng.api.util.AEColor.TRANSPARENT;
        return a.getGridColor() == keine || b.getGridColor() == keine || a.getGridColor() == b.getGridColor();
    }

    /** Die neun Außenblöcke auf einer Seite. */
    public List<BlockPos> flaeche(Direction d) {
        if (!art().gross) {
            return List.of(worldPosition);
        }
        List<BlockPos> l = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-1, -1, -1), worldPosition.offset(1, 1, 1))) {
            if (p.subtract(worldPosition).get(d.getAxis()) == d.getAxisDirection().getStep()) {
                l.add(p.immutable());
            }
        }
        return l;
    }

    /** Der Knoten, wie ihn ein Kabel an diesem Füllblock sieht. Nach innen zeigt er nichts, sonst würde sich die Anlage mit sich selbst verbinden. */
    @Nullable
    IGridNode vonAussen(BlockPos teil, @Nullable Direction seite) {
        return seite != null && teil.subtract(worldPosition).get(seite.getAxis()) == seite.getAxisDirection().getStep() ? knoten().getNode() : null;
    }

    // ------------------------------------------------------------ Auskunft

    @Override
    public Zustand zustand() {
        return zustand;
    }

    @Override
    public long leistung() {
        return fluss;
    }

    @Override
    public Component meldung() {
        return zustand.text();
    }

    /** Hilft beim Aufbau von {@link #menueDaten}. */
    protected final class Anzeige {
        private final CompoundTag t;
        private final ListTag balken = new ListTag();
        private final ListTag zeilen = new ListTag();
        private final ListTag knoepfe = new ListTag();

        Anzeige(CompoundTag t) {
            this.t = t;
            t.put("balken", balken);
            t.put("zeilen", zeilen);
            t.put("knoepfe", knoepfe);
        }

        private String json(Component c) {
            return Component.Serializer.toJson(c, level.registryAccess());
        }

        Anzeige balken(Component text, long wert, long max, int farbe) {
            CompoundTag b = new CompoundTag();
            b.putString("text", json(text));
            b.putLong("wert", wert);
            b.putLong("max", Math.max(1, max));
            b.putInt("farbe", farbe);
            balken.add(b);
            return this;
        }

        Anzeige strom(Strom s) {
            return balken(Component.translatable("text.bunkerwerk.strom_von", Zahl.kurz(s.menge()), Zahl.kurz(s.fassung())), s.menge(), s.fassung(), 0xE2382C);
        }

        Anzeige fluid(FluidStack f, long fassung) {
            int farbe = 0x4A6FE0;
            for (var x : io.github.stanis360.bunkerwerk.Inhalt.FLUIDE) {
                if (io.github.stanis360.bunkerwerk.Register.FLUID.get(x.id()).get() == f.getFluid()) {
                    farbe = x.farbe();
                }
            }
            Component name = f.isEmpty() ? Component.translatable("text.bunkerwerk.leer") : f.getHoverName();
            return balken(Component.translatable("text.bunkerwerk.fluid_von", name, Zahl.eimer(f.getAmount()), Zahl.eimer(fassung)), f.getAmount(), fassung, farbe);
        }

        Anzeige zeile(String schluessel, Object... werte) {
            zeilen.add(net.minecraft.nbt.StringTag.valueOf(json(Component.translatable("text.bunkerwerk." + schluessel, werte))));
            return this;
        }

        Anzeige knopf(String was, Component text, boolean an) {
            return knopf(was, text, an, null);
        }

        Anzeige knopf(String was, Component text, boolean an, @Nullable Component hilfe) {
            CompoundTag k = new CompoundTag();
            k.putString("was", was);
            k.putString("text", json(text));
            k.putBoolean("an", an);
            if (hilfe != null) {
                k.putString("hilfe", json(hilfe));
            }
            knoepfe.add(k);
            return this;
        }
    }

    protected abstract void anzeigen(Anzeige a);

    @Override
    public void menueDaten(CompoundTag t) {
        super.menueDaten(t);
        t.putLong("leistung", leistung());
        anzeigen(new Anzeige(t));
    }

    // ------------------------------------------------------------ Fächer im Menü

    @Override
    public IItemHandler faecher() {
        return lager() == null ? KEINE : lager();
    }

    @Override
    public int fachX(int i) {
        int n = Math.min(9, faecher().getSlots() - i / 9 * 9);
        return WerksMenu.INVENTAR_X + (9 - n) * 9 + i % 9 * 18;
    }

    @Override
    public int fachY(int i) {
        return 116 - 18 * ((faecher().getSlots() - 1) / 9 - i / 9);
    }

    /** Was beim Abbau herausfällt, außer der Anlage selbst. */
    public List<ItemStack> inhalt() {
        List<ItemStack> l = new ArrayList<>();
        if (lager() != null) {
            for (int i = 0; i < lager().getSlots(); i++) {
                if (!lager().getStackInSlot(i).isEmpty()) {
                    l.add(lager().getStackInSlot(i));
                }
            }
        }
        return l;
    }

    // ------------------------------------------------------------ Speichern

    /** Was die Anlage beim Abbau im Item behält, zugleich Teil des Spielstands. Leere Werte weglassen, sonst stapeln sich neue nicht mit abgebauten. */
    protected void behalten(CompoundTag t, HolderLookup.Provider p) {
        if (strom() != null && strom().menge() > 0) {
            t.putLong("strom", strom().menge());
        }
        if (tanks() != null) {
            for (int i = 0; i < tanks().getTanks(); i++) {
                if (!tanks().getFluidInTank(i).isEmpty()) {
                    t.put("tanks", tanks().speichern(p));
                }
            }
        }
    }

    protected void zurueck(CompoundTag t, HolderLookup.Provider p) {
        if (strom() != null) {
            strom().setzen(t.getLong("strom"));
        }
        if (tanks() != null) {
            tanks().laden(t.getList("tanks", Tag.TAG_COMPOUND), p);
        }
    }

    final CompoundTag einpacken(HolderLookup.Provider p) {
        CompoundTag t = new CompoundTag();
        behalten(t, p);
        return t;
    }

    final void auspacken(CompoundTag t, HolderLookup.Provider p) {
        zurueck(t, p);
        geaendert();
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.putInt("stufe", stufe);
        behalten(t, p);
        if (lager() != null) {
            t.put("lager", lager().speichern(p));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        stufe = Math.clamp(t.getInt("stufe"), 1, Stufe.HOECHSTE);
        if (t.getBoolean("kurz")) {
            kurzLesen(t, p);
            return;
        }
        zurueck(t, p);
        if (lager() != null) {
            lager().laden(t.getList("lager", Tag.TAG_COMPOUND), p);
        }
    }

    /** Was der Client zum Zeichnen braucht. */
    protected void kurzSchreiben(CompoundTag t, HolderLookup.Provider p) {}

    protected void kurzLesen(CompoundTag t, HolderLookup.Provider p) {}

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider p) {
        CompoundTag t = super.getUpdateTag(p);
        t.putInt("stufe", stufe);
        t.putBoolean("kurz", true);
        kurzSchreiben(t, p);
        return t;
    }
}
