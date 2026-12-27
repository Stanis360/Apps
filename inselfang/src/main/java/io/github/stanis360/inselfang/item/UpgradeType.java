package io.github.stanis360.inselfang.item;

/** Reihenfolge ist zugleich die Reihenfolge der Plätze in der Winde. */
public enum UpgradeType {
    DRUM(1), MOTOR(16), LENS(4), HARVEST(8), HOOKS(8), AUTOPILOT(1);

    public final int max;

    UpgradeType(int max) {
        this.max = max;
    }
}
