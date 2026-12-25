package io.github.stanis360.traumaquarium.logic;

/** Korallen stärken alle Fische ihrer Farbe. Jede Farbe passt einmal ins Becken und wächst dort von selbst. */
public enum Coral {
    BLUE(0x4FA3FF), PINK(0xFF8FC0), PURPLE(0xC67BFF), RED(0xFF6A4A), YELLOW(0xFFD84A);

    public final int rgb;

    Coral(int rgb) {
        this.rgb = rgb;
    }

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
