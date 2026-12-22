package io.github.stanis360.sternweber.logic;

/** Gefangene Sterne, die noch nicht am Himmel hängen. Drei gleiche verschmelzen von selbst zu einem größeren. */
public final class Pouch {
    private final int[][] counts = new int[StarColor.COUNT][StarMath.MAX_SIZE + 1];

    public int count(StarColor color, int size) {
        return size < 1 || size > StarMath.MAX_SIZE ? 0 : counts[color.ordinal()][size];
    }

    public void add(StarColor color, int size) {
        int[] row = counts[color.ordinal()];
        int s = Math.clamp(size, 1, StarMath.MAX_SIZE);
        row[s]++;
        while (s < StarMath.MAX_SIZE && row[s] >= StarMath.MERGE) {
            row[s] -= StarMath.MERGE;
            row[++s]++;
        }
    }

    public boolean take(StarColor color, int size) {
        if (count(color, size) == 0) {
            return false;
        }
        counts[color.ordinal()][size]--;
        return true;
    }

    /** Größe des größten Sterns dieser Farbe, 0 wenn keiner da ist. */
    public int best(StarColor color) {
        int size = StarMath.MAX_SIZE;
        while (size > 0 && counts[color.ordinal()][size] == 0) {
            size--;
        }
        return size;
    }

    public void clear() {
        for (int[] row : counts) {
            java.util.Arrays.fill(row, 0);
        }
    }

    public int[] toInts() {
        return java.util.Arrays.stream(counts).flatMapToInt(java.util.Arrays::stream).toArray();
    }

    public void load(int[] data) {
        clear();
        int width = StarMath.MAX_SIZE + 1;
        for (int i = 0; i < Math.min(data.length, StarColor.COUNT * width); i++) {
            counts[i / width][i % width] = Math.max(0, data[i]);
        }
    }

    /** Tauscht aufgehängte Sterne gegen größere derselben Farbe. Die alten kommen zurück und verschmelzen weiter. */
    public boolean upgrade(Sky sky) {
        boolean changed = false;
        for (Star star : java.util.List.copyOf(sky.stars())) {
            int best = best(star.color());
            if (best > star.size()) {
                take(star.color(), best);
                sky.put(star.withSize(best));
                add(star.color(), star.size());
                changed = true;
            }
        }
        return changed;
    }
}
