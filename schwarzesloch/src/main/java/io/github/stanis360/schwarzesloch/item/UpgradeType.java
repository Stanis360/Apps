package io.github.stanis360.schwarzesloch.item;

/** Die Reihenfolge entspricht den Upgrade-Plätzen im Sockel. */
public enum UpgradeType {
    RING(1), PULL(8), LOOTING(5), LUCK(8), SAVING(5), LENS(4), TWIN(4);

    public final int max;

    UpgradeType(int max) {
        this.max = max;
    }
}
