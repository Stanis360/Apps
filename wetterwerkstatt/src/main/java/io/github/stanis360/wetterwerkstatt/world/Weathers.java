package io.github.stanis360.wetterwerkstatt.world;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Fragt auf beiden Seiten, welches freigelassene Wetter an einer Stelle gilt. Es ist immer höchstens eines. */
public final class Weathers {
    /** Vom Server geschickt, nur auf der Spielerseite gefüllt. */
    private static volatile List<WeatherCell> shown = List.of();

    private Weathers() {}

    public static List<WeatherCell> all(Level level) {
        return level instanceof ServerLevel server ? WeatherMap.of(server).cells() : level.isClientSide ? shown : List.of();
    }

    public static void show(List<WeatherCell> cells) {
        shown = List.copyOf(cells);
    }

    @Nullable
    public static WeatherCell at(Level level, BlockPos pos) {
        return at(all(level), pos.getX() + 0.5, pos.getZ() + 0.5);
    }

    /** Überschneiden sich zwei Wetter, gilt das mit der näheren Mitte. */
    @Nullable
    public static WeatherCell at(List<WeatherCell> cells, double x, double z) {
        WeatherCell best = null;
        double nearest = Double.MAX_VALUE;
        for (WeatherCell cell : cells) {
            double distance = cell.distanceSqr(x, z);
            if (distance < nearest && cell.covers(x, z)) {
                nearest = distance;
                best = cell;
            }
        }
        return best;
    }
}
