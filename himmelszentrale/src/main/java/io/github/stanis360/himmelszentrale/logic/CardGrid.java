package io.github.stanis360.himmelszentrale.logic;

import org.jetbrains.annotations.Nullable;

/**
 * Teilt einen Bildschirm in Kacheln auf. {@code units} sind Bildpunkte je Block: Je weniger, desto größer die Schrift.
 */
public record CardGrid(int units, int columns, int rows, int width, int height, float cardWidth, float cardHeight) {
    public static final int HEADER = 17;
    public static final int GAP = 3;
    public static final int MIN_WIDTH = 128;
    public static final int MIN_HEIGHT = 30;
    private static final int MAX_HEIGHT = 44;
    private static final int[] UNITS = {32, 40, 48, 56, 64, 80, 96};

    public int perPage() {
        return columns * rows;
    }

    public int pages(int cards) {
        return Math.max(1, Math.ceilDiv(cards, perPage()));
    }

    public float x(int index) {
        return GAP + index % columns * (cardWidth + GAP);
    }

    public float y(int index) {
        return HEADER + index / columns * (cardHeight + GAP);
    }

    /**
     * Die größte Schrift, bei der alles auf eine Seite passt. Geht das nie, wird die kleinste genommen und geblättert.
     *
     * @return null, wenn der Bildschirm selbst für eine einzige Kachel zu schmal ist, also bei nur einer Tafel Breite
     */
    @Nullable
    public static CardGrid fit(int blocksWide, int blocksHigh, int cards) {
        CardGrid grid = null;
        for (int units : UNITS) {
            CardGrid next = of(units, blocksWide * units, blocksHigh * units, cards);
            if (next != null) {
                grid = next;
                if (grid.perPage() >= cards) {
                    break;
                }
            }
        }
        return grid;
    }

    private static CardGrid of(int units, int width, int height, int cards) {
        int columns = (width - GAP) / (MIN_WIDTH + GAP);
        int rows = (height - HEADER) / (MIN_HEIGHT + GAP);
        if (columns < 1 || rows < 1) {
            return null;
        }
        columns = Math.clamp(cards, 1, columns);
        rows = Math.clamp(Math.ceilDiv(Math.max(1, cards), columns), 1, rows);
        // Lieber breit und flach als eine lange Spalte neben leerer Fläche.
        float cardWidth = (width - GAP) / (float) columns - GAP;
        float cardHeight = Math.min(MAX_HEIGHT, (height - HEADER) / (float) rows - GAP);
        return new CardGrid(units, columns, rows, width, height, cardWidth, cardHeight);
    }
}
