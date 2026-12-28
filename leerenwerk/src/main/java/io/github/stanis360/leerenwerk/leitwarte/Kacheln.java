package io.github.stanis360.leerenwerk.leitwarte;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Fasst einzelne Bildschirme an einer Wand zu möglichst großen Rechtecken zusammen. */
final class Kacheln {
    static final int BREIT = 8;
    static final int HOCH = 5;

    /** Platz an der Wand, x nach rechts und y nach unten. */
    record Platz(int x, int y) {}

    /** x und y sind die Ecke oben links. */
    record Rechteck(int x, int y, int breite, int hoehe) {
        int flaeche() {
            return breite * hoehe;
        }
    }

    private Kacheln() {}

    static List<Rechteck> teilen(Set<Platz> alle) {
        Set<Platz> uebrig = new HashSet<>(alle);
        List<Rechteck> aus = new ArrayList<>();
        while (!uebrig.isEmpty()) {
            Rechteck bestes = null;
            for (Platz p : uebrig) {
                Rechteck r = groesstes(uebrig, p);
                if (bestes == null || r.flaeche() > bestes.flaeche() || r.flaeche() == bestes.flaeche() && (r.y < bestes.y || r.y == bestes.y && r.x < bestes.x)) {
                    bestes = r;
                }
            }
            for (int y = 0; y < bestes.hoehe; y++) {
                for (int x = 0; x < bestes.breite; x++) {
                    uebrig.remove(new Platz(bestes.x + x, bestes.y + y));
                }
            }
            aus.add(bestes);
        }
        return aus;
    }

    private static Rechteck groesstes(Set<Platz> da, Platz ecke) {
        Rechteck bestes = new Rechteck(ecke.x, ecke.y, 1, 1);
        int breite = BREIT;
        for (int hoehe = 1; hoehe <= HOCH; hoehe++) {
            int reihe = 0;
            while (reihe < breite && da.contains(new Platz(ecke.x + reihe, ecke.y + hoehe - 1))) {
                reihe++;
            }
            if (reihe == 0) {
                break;
            }
            breite = reihe;
            if (breite * hoehe > bestes.flaeche()) {
                bestes = new Rechteck(ecke.x, ecke.y, breite, hoehe);
            }
        }
        return bestes;
    }
}
