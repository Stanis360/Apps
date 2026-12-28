package io.github.stanis360.leerenwerk.client.leitwarte;

import io.github.stanis360.leerenwerk.client.Farben;

/** Das Menü ist hell wie alle anderen, der Bildschirm in der Welt leuchtet auf dunklem Glas. */
record Palette(int karte, int kante, int spur, int text, int leise, int blau, int gruen, int orange, int rot) {
    static final Palette HELL = new Palette(Farben.PLATTE_HELL, Farben.FUGE, Farben.VERTIEFT, Farben.TEXT, Farben.LEISE, Farben.BLAU, Farben.GRUEN, Farben.ORANGE, Farben.ROT);
    static final Palette GLAS = new Palette(0xFF1A2E3B, 0xFF2F4C5D, 0xFF0B161E, 0xFFEFF9FD, 0xFF9DBCCA, 0xFF35C4F5, 0xFF4BDD8C, 0xFFFFA83D, 0xFFFF6A61);

    static int mischen(int a, int b, float anteil) {
        return net.minecraft.util.FastColor.ARGB32.lerp(anteil, a, b);
    }
}
