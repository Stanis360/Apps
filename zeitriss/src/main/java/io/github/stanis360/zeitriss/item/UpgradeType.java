package io.github.stanis360.zeitriss.item;

/** Jede Art hat im Anker ihren eigenen Platz, in dieser Reihenfolge. */
public enum UpgradeType {
    FRAME(1), CLOCKWORK(1), PULL(8), DEPTH(5), FORTUNE(5), NET(3), CATCHER(3);

    public final int max;

    UpgradeType(int max) {
        this.max = max;
    }
}
