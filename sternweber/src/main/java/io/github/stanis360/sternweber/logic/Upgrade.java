package io.github.stanis360.sternweber.logic;

import java.util.Locale;

/** Kräfte, die im Webstuhl mit Sternenlicht gekauft werden. */
public enum Upgrade {
    PLACES(60, 2.2, 34), SPEED(120, 2.6, 25), SIZE(5000, 16, 10), GLOW(150, 2.4, 40), POWER(250, 2.4, 30), RANGE(200, 4, 9);

    public static final int COUNT = values().length;

    private final double base;
    private final double growth;
    public final int max;

    Upgrade(double base, double growth, int max) {
        this.base = base;
        this.growth = growth;
        this.max = max;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public double cost(int level) {
        return Math.rint(base * Math.pow(growth, level));
    }
}
