package io.github.stanis360.leerenwerk.leitwarte;

import io.github.stanis360.leerenwerk.maschine.Strom;

/** Eine Maschine oder Anlage, die der Leitwarte Auskunft gibt. Sie trägt sich beim Laden ins {@link Verzeichnis} ein. */
public interface Meldend {
    enum Betrieb {
        LAEUFT, WARTET, STEHT,
        /** Akkus und Tanks arbeiten nicht und zählen darum nicht mit. */
        SPEICHER
    }

    Betrieb betrieb();

    /** Schlüssel des Textes, der den Zustand erklärt. */
    String grund();

    int stufe();

    Strom stromzaehler();

    Zaehlwerk zaehlwerk();
}
