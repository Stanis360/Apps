package io.github.stanis360.spiegelinsel.item;

/** Die Reihenfolge entspricht den Upgrade-Plätzen im Spiegelkern. */
public enum UpgradeType {
    FRAME(1), POLISH(5), TEMPO(8), GLEAM(8), SAVING(5), TWIN(4);

    public final int max;

    UpgradeType(int max) {
        this.max = max;
    }
}
