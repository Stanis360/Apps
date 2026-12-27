package io.github.stanis360.himmelszentrale.logic;

import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * Teilt einen großen Bildschirm in Karte und Liste auf. {@code units} sind Bildpunkte je Block wie bei {@link CardGrid}.
 *
 * @param mapWidth Breite der Karte, rechts daneben beginnt nach {@link #GAP} die Liste
 */
public record MapLayout(int units, float width, float height, float mapWidth, float mapHeight) {
    /** So viele Blöcke weit vom Bildschirm darf eine Anlage höchstens stehen, damit sie auf der Karte ist. */
    public static final int REACH = 128;
    public static final int GAP = 4;
    public static final int TOP = 19;
    public static final int SIDE = 150;
    public static final int CARD = 40;
    /** Halbe Größe der Bilder auf der Karte. Was dich braucht, ist größer. */
    public static final int ICON = 10;
    public static final int BIG_ICON = 13;

    private static final int MIN_WIDTH = 320;
    private static final int MIN_HEIGHT = 160;
    private static final int[] UNITS = {40, 48, 56, 64, 80};
    /** So viel Platz braucht jedes Bild im Schnitt, damit die Insel dazwischen noch zu sehen ist. */
    private static final int ROOM = 2000;
    private static final int STEPS = 200;

    public static boolean isLarge(int blocksWide, int blocksHigh) {
        int most = UNITS[UNITS.length - 1];
        return blocksWide * most >= MIN_WIDTH && blocksHigh * most >= MIN_HEIGHT;
    }

    /** Die größte Schrift, bei der alle Bilder Platz haben. {@code null}, wenn der Bildschirm für eine Karte zu klein ist. */
    @Nullable
    public static MapLayout fit(int blocksWide, int blocksHigh, int stations) {
        MapLayout best = null;
        for (int units : UNITS) {
            float width = blocksWide * units;
            float height = blocksHigh * units;
            if (width >= MIN_WIDTH && height >= MIN_HEIGHT) {
                best = new MapLayout(units, width, height, width - SIDE - 3 * GAP, height - TOP - GAP);
                if (best.mapWidth * best.mapHeight >= (float) stations * ROOM) {
                    break;
                }
            }
        }
        return best;
    }

    public float sideX() {
        return width - SIDE - GAP;
    }

    /** Wie viele Kacheln neben der Karte untereinander passen, wenn darunter noch Platz für die Übersicht bleiben soll. */
    public int cards(int overview) {
        return Math.max(1, (int) ((mapHeight - overview + GAP) / (CARD + GAP)));
    }

    /**
     * Der Ausschnitt der Welt auf der Karte: alle Anlagen mit etwas Rand, im Seitenverhältnis der Karte.
     *
     * @param scale Bildpunkte je Block in der Welt
     */
    public record Area(int x, int z, int width, int depth, float scale) {}

    /** @param places je Anlage X und Z */
    public Area area(List<int[]> places) {
        int margin = 14;
        int west = places.stream().mapToInt(p -> p[0]).min().orElse(0) - margin;
        int east = places.stream().mapToInt(p -> p[0]).max().orElse(0) + margin;
        int north = places.stream().mapToInt(p -> p[1]).min().orElse(0) - margin;
        int south = places.stream().mapToInt(p -> p[1]).max().orElse(0) + margin;
        float scale = Math.min(mapWidth / Math.max(east - west, 48), mapHeight / Math.max(south - north, 32));
        int wide = (int) (mapWidth / scale);
        int deep = (int) (mapHeight / scale);
        return new Area(Math.floorDiv(west + east - wide, 2), Math.floorDiv(north + south - deep, 2), wide, deep, scale);
    }

    /** Schiebt Bilder auseinander, die sich verdecken würden, und hält sie auf der Karte. */
    public void spread(float[] x, float[] y, float[] radius) {
        for (int step = 0; step < STEPS; step++) {
            boolean moved = false;
            for (int a = 0; a < x.length; a++) {
                for (int b = a + 1; b < x.length; b++) {
                    float dx = x[b] - x[a];
                    float dy = y[b] - y[a];
                    float space = radius[a] + radius[b] + 1;
                    float overlapX = space - Math.abs(dx);
                    float overlapY = space - Math.abs(dy);
                    if (overlapX <= 0 || overlapY <= 0) {
                        continue;
                    }
                    moved = true;
                    // Auf dem kürzeren Weg auseinander. Stehen beide genau übereinander, entscheidet die Reihenfolge.
                    if (overlapX <= overlapY) {
                        float push = Math.copySign(overlapX / 2 + 0.05f, dx);
                        x[a] -= push;
                        x[b] += push;
                    } else {
                        float push = Math.copySign(overlapY / 2 + 0.05f, dy);
                        y[a] -= push;
                        y[b] += push;
                    }
                }
            }
            for (int i = 0; i < x.length; i++) {
                x[i] = Math.clamp(x[i], radius[i] + 1, mapWidth - radius[i] - 1);
                y[i] = Math.clamp(y[i], radius[i] + 1, mapHeight - radius[i] - 1);
            }
            if (!moved) {
                return;
            }
        }
    }
}
