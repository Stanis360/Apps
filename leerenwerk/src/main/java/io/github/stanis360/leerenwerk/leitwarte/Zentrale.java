package io.github.stanis360.leerenwerk.leitwarte;

import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IInWorldGridNodeHost;
import io.github.stanis360.leerenwerk.anlage.AkkuBE;
import io.github.stanis360.leerenwerk.leitwarte.Meldend.Betrieb;
import io.github.stanis360.leerenwerk.leitwarte.Stand.Eintrag;
import io.github.stanis360.leerenwerk.leitwarte.Stand.Gruppe;
import io.github.stanis360.leerenwerk.leitwarte.Stand.Posten;
import io.github.stanis360.leerenwerk.leitwarte.Stand.Stoff;
import it.unimi.dsi.fastutil.objects.Reference2LongOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/** Sammelt für einen Bildschirm die Zahlen. Sie bleibt im Speicher, wenn der Bildschirm entladen wird, damit das Leittablett den letzten Stand zeigen kann. */
public final class Zentrale {
    public static final int UMKREIS = 64;
    /** Ein Punkt der Kurve gilt für fünf Sekunden, 60 Punkte sind fünf Minuten. */
    private static final int PUNKT = 100;
    private static final int PUNKTE = 60;
    private static final Map<GlobalPos, Zentrale> ALLE = new HashMap<>();

    /** Zählerstand einer Maschine bei der letzten Abfrage. */
    private static final class Vorher {
        private long erzeugt;
        private long verbraucht;
        private long zeit;
    }

    private static final class Summe {
        private int anzahl;
        private long erzeugt;
        private long verbraucht;
    }

    private final Map<Meldend, Vorher> vorher = new Reference2ObjectOpenHashMap<>();
    private final long[] erzeugtVerlauf = new long[PUNKTE];
    private final long[] verbrauchtVerlauf = new long[PUNKTE];
    private int punkte;
    /** Wann zuletzt die Stromzähler abgelesen wurden. */
    private long abgelesen = -1;
    private long punktSeit = -1;
    private long punktErzeugt;
    private long punktVerbraucht;
    private long speicherVorher;
    private int akkusVorher = -1;
    private double fuellt;
    private long offenBis = -1;
    private Stand stand = Stand.LEER;

    static Zentrale von(GlobalPos ort) {
        return ALLE.computeIfAbsent(ort, o -> new Zentrale());
    }

    @Nullable
    static Zentrale bekannte(GlobalPos ort) {
        return ALLE.get(ort);
    }

    static void vergessen(GlobalPos ort) {
        ALLE.remove(ort);
    }

    static void alleVergessen() {
        ALLE.clear();
    }

    public Stand stand() {
        return stand;
    }

    /** Solange das Menü offen ist, wird öfter abgefragt und die ganze Liste gebraucht. */
    public void offen(long zeit) {
        offenBis = zeit + 30;
    }

    boolean istOffen(long zeit) {
        return zeit <= offenBis;
    }

    /** Der Bildschirm wird entladen. Die Maschinen sollen nicht im Speicher hängen bleiben, der letzte Stand schon. */
    public void ruhen() {
        vorher.clear();
        abgelesen = -1;
        punktSeit = -1;
        punktErzeugt = 0;
        punktVerbraucht = 0;
        akkusVorher = -1;
    }

    /**
     * Einmal alles abfragen. Zum Netz gehört, was im selben ME-Netz hängt, dazu alles ohne Netz im Umkreis.
     *
     * @param verbunden ob das Netz Strom hat. Bildschirme allein bilden auch schon eines, aber das zählt nicht.
     */
    public Stand messen(Level level, BlockPos mitte, @Nullable IGrid netz, boolean verbunden, int umkreis, int signal) {
        long zeit = level.getGameTime();
        long seit = abgelesen < 0 ? 0 : zeit - abgelesen;
        // Kurz nacheinander, etwa beim Öffnen des Menüs, wäre eine Rate je Tick nur geraten. Dann gilt die letzte weiter.
        boolean ablesen = abgelesen < 0 || seit >= 10;
        boolean liste = istOffen(zeit);
        int[] zahl = new int[Betrieb.values().length];
        int[] akkuzahl = new int[1];
        long[] summe = new long[4];
        Map<Block, Summe> arten = new Reference2ObjectOpenHashMap<>();
        Map<Block, Map<String, int[]>> stehend = new Reference2ObjectOpenHashMap<>();
        Reference2LongOpenHashMap<Object> stoffe = new Reference2LongOpenHashMap<>();
        List<Eintrag> maschinen = new ArrayList<>();
        Verzeichnis.jede((be, m) -> {
            IGridNode knoten = ((IInWorldGridNodeHost) be).getGridNode(Direction.UP);
            IGrid seins = knoten == null ? null : knoten.getGrid();
            if (seins == null || seins != netz) {
                boolean nah = be.getLevel() == level && be.getBlockPos().distSqr(mitte) <= (double) umkreis * umkreis;
                // Was an einem fremden Netz hängt, gehört einer anderen Fabrik.
                if (!nah || verbunden && seins != null && seins.size() > 1 && knoten.isActive()) {
                    return;
                }
            }
            Betrieb betrieb = m.betrieb();
            zahl[betrieb.ordinal()]++;
            if (be instanceof AkkuBE a) {
                summe[2] += a.da();
                summe[3] += a.platz();
                akkuzahl[0]++;
            }
            Block block = be.getBlockState().getBlock();
            if (betrieb != Betrieb.SPEICHER) {
                if (ablesen) {
                    zaehlen(m, arten.computeIfAbsent(block, b -> new Summe()), summe, zeit);
                }
                m.zaehlwerk().sammeln(stoffe, zeit);
                if (betrieb == Betrieb.STEHT) {
                    stehend.computeIfAbsent(block, b -> new HashMap<>(4)).computeIfAbsent(m.grund(), g -> new int[1])[0]++;
                }
                if (liste) {
                    maschinen.add(new Eintrag(block, GlobalPos.of(be.getLevel().dimension(), be.getBlockPos()), betrieb, m.grund(), m.stufe()));
                }
            }
        });
        int akkus = akkuzahl[0];
        List<Posten> posten = stand.posten();
        long erzeugt = stand.strom().erzeugt();
        long verbraucht = stand.strom().verbraucht();
        if (ablesen) {
            abgelesen = zeit;
            vorher.values().removeIf(v -> v.zeit != zeit);
            long ticks = Math.max(1, seit);
            verlauf(summe[0], summe[1], zeit);
            // Ein neuer oder abgebauter Akku ist kein Zufluss.
            fuellt = akkus == akkusVorher && seit > 0 ? fuellt + ((summe[2] - speicherVorher) / (double) ticks - fuellt) * 0.5 : 0;
            akkusVorher = akkus;
            speicherVorher = summe[2];
            erzeugt = summe[0] / ticks;
            verbraucht = summe[1] / ticks;
            List<Posten> neu = new ArrayList<>();
            arten.forEach((b, s) -> neu.add(new Posten(b, s.anzahl, s.erzeugt / ticks, s.verbraucht / ticks)));
            neu.sort(Comparator.comparingLong((Posten p) -> -p.erzeugt() - p.verbraucht()).thenComparing(p -> p.block().getDescriptionId()));
            posten = neu;
        }
        List<Gruppe> gruppen = new ArrayList<>();
        stehend.forEach((b, g) -> g.forEach((grund, n) -> gruppen.add(new Gruppe(b, grund, n[0]))));
        gruppen.sort(Comparator.comparingInt((Gruppe g) -> -g.anzahl()).thenComparing(g -> g.block().getDescriptionId()).thenComparing(Gruppe::grund));
        List<Stoff> sorten = new ArrayList<>();
        stoffe.reference2LongEntrySet().fastForEach(e -> {
            if (e.getLongValue() > 0) {
                sorten.add(new Stoff(e.getKey(), e.getLongValue()));
            }
        });
        sorten.sort(Comparator.comparingDouble((Stoff s) -> -s.rang()));
        Stand.Strombild strom = new Stand.Strombild(erzeugt, verbraucht, summe[2], summe[3], Math.round(fuellt), akkus, kurve(erzeugtVerlauf, punktErzeugt, zeit),
                kurve(verbrauchtVerlauf, punktVerbraucht, zeit));
        stand = new Stand(zeit, verbunden, zahl[0], zahl[1], zahl[2], strom, gruppen, sorten, posten, maschinen, signal);
        return stand;
    }

    private void zaehlen(Meldend m, Summe art, long[] summe, long zeit) {
        long e = m.stromzaehler().erzeugt();
        long v = m.stromzaehler().verbraucht();
        Vorher alt = vorher.get(m);
        if (alt == null) {
            alt = new Vorher();
            vorher.put(m, alt);
        } else {
            art.erzeugt += e - alt.erzeugt;
            art.verbraucht += v - alt.verbraucht;
            summe[0] += e - alt.erzeugt;
            summe[1] += v - alt.verbraucht;
        }
        art.anzahl++;
        alt.erzeugt = e;
        alt.verbraucht = v;
        alt.zeit = zeit;
    }

    private void verlauf(long erzeugt, long verbraucht, long zeit) {
        if (punktSeit < 0) {
            punktSeit = zeit;
            return;
        }
        punktErzeugt += erzeugt;
        punktVerbraucht += verbraucht;
        long dauer = zeit - punktSeit;
        if (dauer >= PUNKT) {
            // Nach einer Pause, in der nichts geladen war, geht die Kurve einfach weiter.
            erzeugtVerlauf[punkte % PUNKTE] = punktErzeugt / dauer;
            verbrauchtVerlauf[punkte % PUNKTE] = punktVerbraucht / dauer;
            punkte++;
            punktSeit = zeit;
            punktErzeugt = 0;
            punktVerbraucht = 0;
        }
    }

    /** Älteste Werte zuerst, am Ende der angefangene Punkt. */
    private long[] kurve(long[] werte, long laufend, long zeit) {
        int n = Math.min(punkte, PUNKTE);
        long dauer = zeit - punktSeit;
        long[] aus = new long[dauer > 0 ? n + 1 : n];
        for (int i = 0; i < n; i++) {
            aus[i] = werte[(punkte - n + i) % PUNKTE];
        }
        if (dauer > 0) {
            aus[n] = laufend / dauer;
        }
        return aus;
    }
}
