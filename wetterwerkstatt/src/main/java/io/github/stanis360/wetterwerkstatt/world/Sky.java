package io.github.stanis360.wetterwerkstatt.world;

import io.github.stanis360.wetterwerkstatt.ModContent;
import io.github.stanis360.wetterwerkstatt.logic.Weather;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;

/** Was gerade wirklich vom Himmel kommt, freigelassen oder vom Spiel. */
public final class Sky {
    public record Catch(Weather weather, boolean live) {}

    private Sky() {}

    /** Grundsorten, die gerade über dieser Stelle liegen. Unter freiem Himmel ohne Regen ist die Liste leer. */
    private static List<Weather> falling(Level level, BlockPos pos) {
        WeatherCell cell = Weathers.at(level, pos);
        if (cell != null) {
            return cell.weather().basics();
        }
        if (!level.isRaining()) {
            return List.of();
        }
        Biome.Precipitation kind = level.getBiome(pos).value().getPrecipitationAt(pos);
        if (kind == Biome.Precipitation.NONE) {
            return List.of();
        }
        if (level.isThundering()) {
            return List.of(Weather.THUNDER);
        }
        return List.of(kind == Biome.Precipitation.SNOW ? Weather.SNOW : Weather.RAIN);
    }

    /** Was ein Fänger hier fängt. {@code turn} wechselt bei Mischungen zwischen den Grundsorten. */
    @Nullable
    public static Catch catchable(Level level, BlockPos pos, int turn) {
        if (!level.canSeeSky(pos.above()) || !level.dimensionType().hasSkyLight()) {
            return null;
        }
        List<Weather> falling = falling(level, pos);
        Weather floor = floor(level.getBlockState(pos.below()));
        if (floor != null) {
            // Auf Eis gefriert auch gewöhnlicher Regen.
            boolean live = falling.contains(floor) || floor == Weather.SNOW && falling.contains(Weather.RAIN);
            return new Catch(floor, live);
        }
        if (!falling.isEmpty()) {
            return new Catch(falling.get(Math.floorMod(turn, falling.size())), true);
        }
        return new Catch(level.isDay() ? Weather.SUN : Weather.WIND, false);
    }

    @Nullable
    private static Weather floor(BlockState below) {
        if (below.getFluidState().is(FluidTags.WATER)) {
            return Weather.RAIN;
        }
        for (Weather weather : Weather.BASICS) {
            if (below.is(ModContent.FLOORS.get(weather))) {
                return weather;
            }
        }
        return null;
    }

    /** Wirkt dieses Wetter gerade auf Dinge, die hier offen liegen? */
    public static boolean touches(Level level, BlockPos pos, Weather weather) {
        WeatherCell cell = Weathers.at(level, pos);
        if (cell != null) {
            return cell.weather().contains(weather);
        }
        List<Weather> falling = falling(level, pos);
        return falling.contains(weather) || weather == Weather.RAIN && falling.contains(Weather.THUNDER)
                || weather == Weather.SUN && falling.isEmpty() && level.isDay();
    }
}
