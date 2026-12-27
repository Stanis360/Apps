package io.github.stanis360.miniplanet.block;

public enum LaserTier {
    MK1(1 / 40.0, 60, 0xFFFF5A3C),
    MK2(1 / 12.0, 120, 0xFFFFA62B),
    MK3(1 / 4.0, 240, 0xFF4BE0FF),
    MK4(1.0, 480, 0xFFC86BFF);

    public final double blocksPerTick;
    public final int energyPerBlock;
    public final int color;

    LaserTier(double blocksPerTick, int energyPerBlock, int color) {
        this.blocksPerTick = blocksPerTick;
        this.energyPerBlock = energyPerBlock;
        this.color = color;
    }

    public String id() {
        return "laser_" + name().toLowerCase(java.util.Locale.ROOT);
    }
}
