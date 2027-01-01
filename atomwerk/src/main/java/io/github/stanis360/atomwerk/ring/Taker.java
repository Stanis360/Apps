package io.github.stanis360.atomwerk.ring;

import io.github.stanis360.atomwerk.Element;

/** Holt Atome aus dem Ring. */
public interface Taker {
    /** Wie viele Atome gerade noch hineinpassen. 0 heißt: wird nicht gebraucht und darf zurücklaufen. */
    int wants(Element element);

    /** Ob das Element hier noch fehlt, auch wenn im Ring gerade keins ist. Danach richten sich Luftsammler und Solepumpe. */
    default boolean misses(Element element) {
        return wants(element) > 0;
    }

    void take(Element element, int amount);
}
