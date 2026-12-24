package io.github.stanis360.himmelszentrale.logic;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Fasst einzelne Bildschirme an einer Wand zu möglichst großen Rechtecken zusammen. */
public final class Tiling {
    public static final int MAX_WIDTH = 16;
    public static final int MAX_HEIGHT = 9;

    /** Zelle an der Wand, {@code x} nach rechts und {@code y} nach unten. */
    public record Cell(int x, int y) {}

    /** {@code x} und {@code y} sind die Ecke oben links. */
    public record Rect(int x, int y, int width, int height) {
        public int area() {
            return width * height;
        }
    }

    private Tiling() {}

    public static List<Rect> tile(Set<Cell> cells) {
        Set<Cell> left = new HashSet<>(cells);
        List<Rect> result = new ArrayList<>();
        while (!left.isEmpty()) {
            Rect best = null;
            for (Cell cell : left) {
                Rect rect = largestAt(left, cell);
                if (best == null || rect.area() > best.area()
                        || rect.area() == best.area() && (rect.y < best.y || rect.y == best.y && rect.x < best.x)) {
                    best = rect;
                }
            }
            for (int y = best.y; y < best.y + best.height; y++) {
                for (int x = best.x; x < best.x + best.width; x++) {
                    left.remove(new Cell(x, y));
                }
            }
            result.add(best);
        }
        return result;
    }

    private static Rect largestAt(Set<Cell> cells, Cell corner) {
        Rect best = new Rect(corner.x, corner.y, 1, 1);
        int width = MAX_WIDTH;
        for (int height = 1; height <= MAX_HEIGHT; height++) {
            int row = 0;
            while (row < width && cells.contains(new Cell(corner.x + row, corner.y + height - 1))) {
                row++;
            }
            if (row == 0) {
                break;
            }
            width = row;
            if (width * height > best.area()) {
                best = new Rect(corner.x, corner.y, width, height);
            }
        }
        return best;
    }
}
