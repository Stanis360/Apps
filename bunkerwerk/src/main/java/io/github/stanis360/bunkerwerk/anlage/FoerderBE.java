package io.github.stanis360.bunkerwerk.anlage;

import io.github.stanis360.bunkerwerk.Inhalt;
import io.github.stanis360.bunkerwerk.maschine.Lager;
import io.github.stanis360.bunkerwerk.maschine.Strom;
import io.github.stanis360.bunkerwerk.me.Zustand;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Holt Gegenstände aus der Tiefe: ein Fund je Sekunde und je Faktor der Ausbaustufe. */
public abstract class FoerderBE extends AnlagenBE {
    protected static final int TAKT = 20;
    public final Lager aus = new Lager(27, () -> 64 * faktor(), (i, s) -> false, this::setChanged);
    public final Strom strom = new Strom(() -> 200L * verbrauch(), this::setChanged);
    private final int fe;
    protected int takt;

    protected FoerderBE(BlockPos pos, BlockState state, int fe) {
        super(pos, state);
        this.fe = fe;
    }

    protected long verbrauch() {
        return (long) fe * faktor();
    }

    @Override
    protected Strom strom() {
        return strom;
    }

    @Override
    protected Lager lager() {
        return aus;
    }

    /** Woraus gerade gezogen wird. */
    public abstract List<Inhalt.Fund> funde();

    protected void gearbeitet() {}

    @Override
    protected Zustand schritt() {
        fluss = 0;
        if (verbunden() && level.getGameTime() % 10 == 0) {
            for (int i = 0; i < aus.getSlots(); i++) {
                if (!aus.getStackInSlot(i).isEmpty()) {
                    aus.setStackInSlot(i, insNetz(aus.getStackInSlot(i)));
                }
            }
        }
        if (!platz()) {
            return Zustand.VOLL;
        }
        if (!stromDa(verbrauch())) {
            return Zustand.KEIN_STROM;
        }
        strom.nehmen(verbrauch(), false);
        fluss = -verbrauch();
        gearbeitet();
        if (++takt >= TAKT) {
            takt = 0;
            int[] mal = ziehen(funde(), faktor());
            for (int i = 0; i < mal.length; i++) {
                if (mal[i] > 0) {
                    aus.verteilen(insNetz(new ItemStack(item(funde().get(i)), mal[i])), false);
                }
            }
        }
        return Zustand.LAEUFT;
    }

    /**
     * Es geht weiter, solange jede Sorte ein Fach hat oder bekommen kann und mindestens eine noch passt. Von Sorten, deren Fach voll ist, fällt der Überschuss
     * zurück in den Schacht. Sonst stünde der Bohrer, nur weil niemand den Feuerstein abholt.
     */
    private boolean platz() {
        boolean leer = false;
        for (int i = 0; i < aus.getSlots() && !leer; i++) {
            leer = aus.getStackInSlot(i).isEmpty();
        }
        if (leer) {
            return true;
        }
        boolean passt = false;
        for (Inhalt.Fund f : funde()) {
            Item was = item(f);
            boolean fach = false;
            for (int i = 0; i < aus.getSlots(); i++) {
                ItemStack s = aus.getStackInSlot(i);
                if (s.is(was)) {
                    fach = true;
                    passt |= s.getCount() < aus.fassung(s);
                }
            }
            if (!fach) {
                return false;
            }
        }
        return passt;
    }

    private int[] ziehen(List<Inhalt.Fund> f, int n) {
        double summe = f.stream().mapToDouble(Inhalt.Fund::gewicht).sum();
        int[] mal = new int[f.size()];
        for (int k = 0; k < n; k++) {
            double r = level.random.nextDouble() * summe;
            int i = 0;
            while (i < f.size() - 1 && (r -= f.get(i).gewicht()) >= 0) {
                i++;
            }
            mal[i]++;
        }
        return mal;
    }

    public static Item item(Inhalt.Fund f) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(f.item()));
    }

    @Override
    public double fortschritt() {
        return (double) takt / TAKT;
    }
}
