package io.github.stanis360.sternweber.logic;

/** Ein Stern am Himmel auf dem Raster der Himmelskarte. */
public record Star(int x, int y, StarColor color, int size, boolean enabled) {
    public Star withSize(int newSize) {
        return new Star(x, y, color, newSize, enabled);
    }

    public Star withEnabled(boolean value) {
        return new Star(x, y, color, size, value);
    }

    public int cell() {
        return y * Sky.WIDTH + x;
    }
}
