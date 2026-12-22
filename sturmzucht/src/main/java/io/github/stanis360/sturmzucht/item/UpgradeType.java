package io.github.stanis360.sturmzucht.item;

/** Die Reihenfolge entspricht den Upgrade-Plätzen im Kessel. */
public enum UpgradeType {
    HEART(1), POWER(8), SPEED(8), SAVING(5), COIL(1);

    public final int max;

    UpgradeType(int max) {
        this.max = max;
    }
}
