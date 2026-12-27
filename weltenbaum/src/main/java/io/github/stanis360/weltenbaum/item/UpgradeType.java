package io.github.stanis360.weltenbaum.item;

/** Die ersten vier gehören ins Wurzelherz, die letzten beiden in den Erntekorb, jeweils in dieser Reihenfolge. */
public enum UpgradeType {
    RING(1), FERTILIZER(8), SWEETNESS(8), ROOTS(5), FIREFLIES(8), PRESS(1);

    public static final int HEART_COUNT = 4;

    public final int max;

    UpgradeType(int max) {
        this.max = max;
    }
}
