package io.github.stanis360.vulkanzucht.item;

/** Die Reihenfolge entspricht den Upgrade-Plätzen im Kern. */
public enum UpgradeType {
    HEART(1), HEAT(8), BELLOWS(8), SAVING(5), SELF_FEEDING(1);

    public final int max;

    UpgradeType(int max) {
        this.max = max;
    }
}
