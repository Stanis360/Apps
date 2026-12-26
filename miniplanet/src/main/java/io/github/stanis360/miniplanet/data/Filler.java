package io.github.stanis360.miniplanet.data;

import io.github.stanis360.miniplanet.logic.PlanetShape;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Taubes Gestein. Hitze und Druck verändern auch das Aussehen, damit man dem Planeten die Einstellung ansieht. */
public final class Filler {
    private Filler() {}

    public static Block pick(PlanetShape.Cell cell, int radius, int heat, int pressure, RandomSource random) {
        double depth = radius - cell.distance();
        if (depth < 0.7) {
            return surface(cell, radius, heat, pressure, random);
        }
        if (cell.distance() < 1.8) {
            return heat >= 60 ? Blocks.MAGMA_BLOCK : Blocks.DEEPSLATE;
        }
        if (pressure >= 60) {
            return random.nextInt(4) == 0 ? Blocks.TUFF : Blocks.DEEPSLATE;
        }
        if (heat >= 75) {
            return random.nextInt(3) == 0 ? Blocks.BLACKSTONE : Blocks.NETHERRACK;
        }
        return switch (random.nextInt(12)) {
            case 0 -> Blocks.ANDESITE;
            case 1 -> Blocks.DIORITE;
            case 2 -> Blocks.GRANITE;
            default -> Blocks.STONE;
        };
    }

    /** Violette Wolkenbänder und Schneekappen, damit man den Mischplaneten schon von weitem erkennt. */
    public static Block pickMixed(PlanetShape.Cell cell, int radius, RandomSource random) {
        if (radius - cell.distance() >= 1.5) {
            return random.nextInt(4) == 0 ? Blocks.TUFF : Blocks.DEEPSLATE;
        }
        return Math.abs(cell.y()) >= radius - 1 ? Blocks.SNOW_BLOCK : mixedBand(cell.x(), cell.y(), cell.z());
    }

    /** Auch der gezeichnete Mischplanet im Sonnensystem nutzt diese Bänder. */
    public static Block mixedBand(int x, int y, int z) {
        double wave = y * 0.8 + 1.1 * Math.sin(Math.atan2(z, x) * 3);
        return switch (Math.floorMod((int) Math.round(wave), 4)) {
            case 0 -> Blocks.BLUE_TERRACOTTA;
            case 2 -> Blocks.MAGENTA_TERRACOTTA;
            default -> Blocks.PURPLE_TERRACOTTA;
        };
    }

    private static Block surface(PlanetShape.Cell cell, int radius, int heat, int pressure, RandomSource random) {
        boolean openSky = cell.y() > 0 && !PlanetShape.isInside(cell.x(), cell.y() + 1, cell.z(), radius);
        if (heat >= 85) {
            return random.nextInt(4) == 0 ? Blocks.MAGMA_BLOCK : Blocks.BLACKSTONE;
        }
        if (heat >= 65) {
            return random.nextInt(4) == 0 ? Blocks.BASALT : Blocks.NETHERRACK;
        }
        if (heat < 5) {
            return openSky ? Blocks.SNOW_BLOCK : random.nextInt(3) == 0 ? Blocks.PACKED_ICE : Blocks.STONE;
        }
        if (pressure >= 60 && random.nextInt(2) == 0) {
            return Blocks.DEEPSLATE;
        }
        if (heat >= 45) {
            return random.nextInt(3) == 0 ? Blocks.TERRACOTTA : Blocks.COARSE_DIRT;
        }
        return openSky ? Blocks.GRASS_BLOCK : Blocks.DIRT;
    }
}
