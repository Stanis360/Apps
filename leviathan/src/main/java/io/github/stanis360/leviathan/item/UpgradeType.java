package io.github.stanis360.leviathan.item;

public enum UpgradeType {
    CHAIN(1), MOTOR(8), LURE(4), HOOKS(8), CLAW(8), PILOT(1), CHARM(3), BRUSH(8), FEEDER(4);

    public final int max;

    UpgradeType(int max) {
        this.max = max;
    }
}
