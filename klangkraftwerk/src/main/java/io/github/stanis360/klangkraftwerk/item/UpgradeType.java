package io.github.stanis360.klangkraftwerk.item;

/** Die Reihenfolge entspricht den Upgrade-Plätzen im Klangherz. */
public enum UpgradeType {
    HEART(1), POWER(8), ECHO(8), GROWTH(5), CONDUCTOR(1);

    public final int max;

    UpgradeType(int max) {
        this.max = max;
    }
}
