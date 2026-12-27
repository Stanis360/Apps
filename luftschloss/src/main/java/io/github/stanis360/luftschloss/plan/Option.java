package io.github.stanis360.luftschloss.plan;

public enum Option {
    FURNITURE, GARDEN, ISLAND, TOWER, CHIMNEY, BALCONY, CELLAR;

    public int bit() {
        return 1 << ordinal();
    }
}
