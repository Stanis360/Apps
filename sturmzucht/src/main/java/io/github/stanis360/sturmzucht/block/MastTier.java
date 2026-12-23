package io.github.stanis360.sturmzucht.block;

/** Bessere Masten halten stärkere Blitze aus und sind schneller wieder bereit. */
public enum MastTier {
    MK1(20_000, 40), MK2(500_000, 30), MK3(20_000_000, 20), MK4(200_000_000, 10);

    /** So viel Strom fängt der Mast höchstens pro Blitz, der Rest verpufft. */
    public final int maxPerStrike;
    public final int cooldownTicks;

    MastTier(int maxPerStrike, int cooldownTicks) {
        this.maxPerStrike = maxPerStrike;
        this.cooldownTicks = cooldownTicks;
    }

    public String id() {
        return "mast_" + name().toLowerCase(java.util.Locale.ROOT);
    }
}
