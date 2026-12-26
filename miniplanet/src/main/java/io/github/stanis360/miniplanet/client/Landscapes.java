package io.github.stanis360.miniplanet.client;

import io.github.stanis360.miniplanet.block.AnchorBlockEntity;
import io.github.stanis360.miniplanet.data.Filler;
import io.github.stanis360.miniplanet.item.MoonType;
import io.github.stanis360.miniplanet.item.PlanetData;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Oberflächen der gezeichneten Himmelskörper: Meere, Risse, Krater und Polkappen statt zufälliger Punkte. */
final class Landscapes {
    enum Climate { ICE, EARTH, DEEP, DESERT, LAVA, MIXED }

    private static final int RADIUS = 5;
    private static final double SHIMMER_TICKS = 900;
    private static final Block[] GEMS = {Blocks.RAW_COPPER_BLOCK, Blocks.RAW_GOLD_BLOCK, Blocks.EMERALD_BLOCK, Blocks.DIAMOND_BLOCK,
            Blocks.LAPIS_BLOCK, Blocks.AMETHYST_BLOCK, Blocks.REDSTONE_BLOCK, Blocks.RAW_IRON_BLOCK};
    private static final Map<MoonType, VoxelBall.Mesh> MOONS = new EnumMap<>(MoonType.class);
    private static final Map<Climate, VoxelBall.Mesh> PLANETS = new EnumMap<>(Climate.class);
    private static VoxelBall.Mesh sun;

    private Landscapes() {}

    static VoxelBall.Mesh moon(MoonType type) {
        return MOONS.computeIfAbsent(type, t -> VoxelBall.build(RADIUS, (x, y, z) -> moonBlock(t, x, y, z)));
    }

    static VoxelBall.Mesh planet(Climate climate) {
        return PLANETS.computeIfAbsent(climate, c -> VoxelBall.build(RADIUS, (x, y, z) -> planetBlock(c, x, y, z)));
    }

    static VoxelBall.Mesh sun() {
        if (sun == null) {
            sun = VoxelBall.build(7, (x, y, z) -> {
                double spots = noise(x * 0.3, y * 0.3, z * 0.3, 5);
                return spots > 0.7 ? Blocks.MAGMA_BLOCK : spots > 0.5 ? Blocks.SHROOMLIGHT : Blocks.OCHRE_FROGLIGHT;
            });
        }
        return sun;
    }

    static Climate climate(PlanetData planet) {
        return planet.mixed() ? Climate.MIXED : climate(planet.heat(), planet.pressure());
    }

    static Climate climate(AnchorBlockEntity anchor) {
        return anchor.isGrownMixed() ? Climate.MIXED : climate(anchor.grownHeat(), anchor.grownPressure());
    }

    /** Der Dunst des Mischplaneten wandert langsam durch alle Farben. */
    static int shimmer(double time) {
        return Mth.hsvToRgb((float) (time / SHIMMER_TICKS % 1), 0.5f, 1) & 0xFFFFFF;
    }

    static Climate climate(double heat, double pressure) {
        if (heat >= 70) {
            return Climate.LAVA;
        }
        if (heat >= 40) {
            return Climate.DESERT;
        }
        if (heat < 10) {
            return Climate.ICE;
        }
        return pressure >= 60 ? Climate.DEEP : Climate.EARTH;
    }

    private static Block moonBlock(MoonType type, int x, int y, int z) {
        double n = noise(x * 0.35, y * 0.35, z * 0.35, 11 + type.ordinal());
        double vein = Math.abs(noise(x * 0.3, y * 0.3, z * 0.3, 21 + type.ordinal()) - 0.5);
        return switch (type) {
            case ICE -> Math.abs(y) >= RADIUS - 1 ? Blocks.SNOW_BLOCK : vein < 0.04 ? Blocks.BLUE_ICE : n > 0.55 ? Blocks.SNOW_BLOCK : Blocks.PACKED_ICE;
            case EMBER -> vein < 0.05 ? Blocks.MAGMA_BLOCK : n > 0.55 ? Blocks.BLACKSTONE : Blocks.NETHERRACK;
            case MOSS -> vein < 0.03 ? Blocks.COARSE_DIRT : n > 0.6 ? Blocks.LIME_TERRACOTTA : Blocks.MOSS_BLOCK;
            case CRYSTAL -> vein < 0.035 ? Blocks.CRYING_OBSIDIAN : n > 0.58 ? Blocks.PURPUR_BLOCK : Blocks.AMETHYST_BLOCK;
        };
    }

    private static Block planetBlock(Climate climate, int x, int y, int z) {
        double n = noise(x * 0.32, y * 0.32, z * 0.32, 31 + climate.ordinal());
        double vein = Math.abs(noise(x * 0.3, y * 0.3, z * 0.3, 41 + climate.ordinal()) - 0.5);
        boolean pole = Math.abs(y) >= RADIUS;
        return switch (climate) {
            case ICE -> vein < 0.05 ? Blocks.BLUE_ICE : n > 0.45 || pole ? Blocks.SNOW_BLOCK : Blocks.PACKED_ICE;
            case EARTH -> pole ? Blocks.SNOW_BLOCK : n > 0.54 ? Blocks.MOSS_BLOCK : n > 0.49 ? Blocks.SAND : Blocks.BLUE_CONCRETE_POWDER;
            case DEEP -> vein < 0.04 ? Blocks.DIAMOND_BLOCK : n > 0.55 ? Blocks.TUFF : Blocks.DEEPSLATE;
            // Streifen entlang der Breitengrade wie bei einem Gasriesen.
            case DESERT -> switch (Math.floorMod((int) Math.round(y + n * 2), 4)) {
                case 0 -> Blocks.ORANGE_TERRACOTTA;
                case 1 -> Blocks.SMOOTH_SANDSTONE;
                case 2 -> Blocks.WHITE_TERRACOTTA;
                default -> Blocks.TERRACOTTA;
            };
            case LAVA -> vein < 0.055 ? Blocks.MAGMA_BLOCK : n > 0.55 ? Blocks.NETHERRACK : Blocks.BLACKSTONE;
            // Adern aus allen Erzen ziehen sich durch die violetten Bänder.
            case MIXED -> {
                double swirl = Math.atan2(z, x) / (2 * Math.PI) + y * 0.09 + n * 0.8;
                yield vein < 0.085 ? GEMS[Math.floorMod((int) Math.floor(swirl * GEMS.length), GEMS.length)]
                        : pole ? Blocks.SNOW_BLOCK : Filler.mixedBand(x, y, z);
            }
        };
    }

    /** Weiches Rauschen von 0 bis 1. */
    static double noise(double x, double y, double z, int seed) {
        int x0 = Mth.floor(x);
        int y0 = Mth.floor(y);
        int z0 = Mth.floor(z);
        double fx = Mth.smoothstep(x - x0);
        double fy = Mth.smoothstep(y - y0);
        double fz = Mth.smoothstep(z - z0);
        return Mth.lerp3(fx, fy, fz,
                corner(x0, y0, z0, seed), corner(x0 + 1, y0, z0, seed), corner(x0, y0 + 1, z0, seed), corner(x0 + 1, y0 + 1, z0, seed),
                corner(x0, y0, z0 + 1, seed), corner(x0 + 1, y0, z0 + 1, seed), corner(x0, y0 + 1, z0 + 1, seed), corner(x0 + 1, y0 + 1, z0 + 1, seed));
    }

    private static double corner(int x, int y, int z, int seed) {
        int h = x * 73856093 ^ y * 19349663 ^ z * 83492791 ^ seed * 0x9E3779B9;
        h = (h ^ h >>> 15) * 0x2C1B3C6D;
        h = (h ^ h >>> 12) * 0x297A2D39;
        return (h >>> 8 & 0xFFFF) / 65535.0;
    }
}
