package io.github.stanis360.bunkerwerk.me;

import appeng.api.networking.IGrid;
import io.github.stanis360.bunkerwerk.maschine.Strom;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;

/** Was vom Werk an einem ME-Netz hängt. Der Strom aller Akkus dort gehört allen. Die Liste ist höchstens eine Sekunde alt. */
public final class Werksnetz {
    /** Ein Gerät, das Strom für das ganze Netz aufhebt. */
    public interface Stromlager {
        Strom strom();
    }

    private static final Map<IGrid, Werksnetz> ALLE = new WeakHashMap<>();
    private final List<WerksBE> geraete = new ArrayList<>();
    private final List<Strom> lager = new ArrayList<>();
    private long gelesen = Long.MIN_VALUE;
    private int groesse;

    private Werksnetz() {}

    static Werksnetz von(IGrid g) {
        Werksnetz w = ALLE.computeIfAbsent(g, k -> new Werksnetz());
        ServerLevel l = g.getPivot() == null ? null : g.getPivot().getLevel();
        long jetzt = l == null ? 0 : l.getServer().getTickCount();
        if (jetzt - w.gelesen >= 20 || jetzt < w.gelesen || w.groesse != g.size()) {
            w.gelesen = jetzt;
            w.groesse = g.size();
            w.geraete.clear();
            w.lager.clear();
            for (Class<?> c : g.getMachineClasses()) {
                if (WerksBE.class.isAssignableFrom(c)) {
                    for (Object o : g.getMachines(c)) {
                        w.geraete.add((WerksBE) o);
                        if (o instanceof Stromlager s) {
                            w.lager.add(s.strom());
                        }
                    }
                }
            }
        }
        return w;
    }

    /** Beim Ende des Servers, sonst hielte die Liste die ganze Welt im Speicher fest. */
    public static void vergessen() {
        ALLE.clear();
    }

    public List<WerksBE> geraete() {
        return geraete;
    }

    public long strom() {
        return lager.stream().mapToLong(Strom::menge).sum();
    }

    public long fassung() {
        return lager.stream().mapToLong(Strom::fassung).sum();
    }

    public long holen(long n) {
        long da = 0;
        for (Strom s : lager) {
            if (da >= n) {
                break;
            }
            da += s.nehmen(n - da, false);
        }
        return da;
    }

    /** Sagt, wie viel noch hineinging. */
    public long laden(long n) {
        long weg = 0;
        for (Strom s : lager) {
            if (weg >= n) {
                break;
            }
            weg += s.laden(n - weg, false);
        }
        return weg;
    }
}
