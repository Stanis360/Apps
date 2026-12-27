package io.github.stanis360.miniplanet.item;

/** Die Reihenfolge entspricht den vier Upgrade-Plätzen im Anker. */
public enum UpgradeType {
    CORE(1), GROWTH(8), RICHNESS(8), DENSITY(5);

    public final int max;

    UpgradeType(int max) {
        this.max = max;
    }
}
