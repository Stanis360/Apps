package io.github.stanis360.leerenwerk.leitwarte;

import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2LongOpenHashMap;

/**
 * Zählt in einer Maschine, was sie in der letzten Minute hergestellt hat. Schlüssel sind Item und Fluid. Gerechnet wird nur, wenn etwas fertig wird
 * oder jemand nachsieht, nie im Tick.
 */
public final class Zaehlwerk {
    /** Sechs volle Abschnitte zu zehn Sekunden, dazu der laufende. So ist die Zahl immer genau eine ganze Minute. */
    private static final int TAKT = 200;
    private static final int TEILE = 7;

    @SuppressWarnings("unchecked")
    private final Reference2IntOpenHashMap<Object>[] teile = new Reference2IntOpenHashMap[TEILE];
    private long abschnitt;

    public void dazu(Object was, int menge, long zeit) {
        if (menge == 0) {
            return;
        }
        weiter(zeit / TAKT);
        int i = (int) (abschnitt % TEILE);
        if (teile[i] == null) {
            teile[i] = new Reference2IntOpenHashMap<>(4);
        }
        teile[i].addTo(was, menge);
    }

    private void weiter(long jetzt) {
        if (jetzt == abschnitt) {
            return;
        }
        // Rückwärts gestellte Zeit räumt einfach alles aus.
        long schritte = jetzt < abschnitt ? TEILE : Math.min(TEILE, jetzt - abschnitt);
        for (long s = 0; s < schritte; s++) {
            Reference2IntOpenHashMap<Object> alt = teile[(int) ((jetzt - s) % TEILE)];
            if (alt != null) {
                alt.clear();
            }
        }
        abschnitt = jetzt;
    }

    /** Rechnet die letzte volle Minute zu {@code summe} dazu. */
    public void sammeln(Reference2LongOpenHashMap<Object> summe, long zeit) {
        weiter(zeit / TAKT);
        int laufend = (int) (abschnitt % TEILE);
        for (int i = 0; i < TEILE; i++) {
            if (i != laufend && teile[i] != null && !teile[i].isEmpty()) {
                teile[i].reference2IntEntrySet().fastForEach(e -> summe.addTo(e.getKey(), e.getIntValue()));
            }
        }
    }
}
