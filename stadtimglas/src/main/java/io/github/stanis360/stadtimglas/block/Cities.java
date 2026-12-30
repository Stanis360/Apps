package io.github.stanis360.stadtimglas.block;

import io.github.stanis360.stadtimglas.logic.CityGrid;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import org.jetbrains.annotations.Nullable;

/** Alle geladenen Städte je Welt. Darüber finden Kuppelteile ihren Kern und Märkte ihre Nachbarn. */
public final class Cities {
    private static final Map<Level, Set<CityBlockEntity>> LOADED = new ConcurrentHashMap<>();

    private Cities() {}

    static void add(CityBlockEntity city) {
        LOADED.computeIfAbsent(city.getLevel(), l -> ConcurrentHashMap.newKeySet()).add(city);
    }

    /** Beim Verlassen einer Welt, damit sie nicht im Speicher hängen bleibt. */
    public static void forget(LevelAccessor level) {
        LOADED.remove(level);
    }

    static void remove(CityBlockEntity city) {
        if (city.getLevel() != null) {
            LOADED.computeIfPresent(city.getLevel(), (level, set) -> {
                set.remove(city);
                return set.isEmpty() ? null : set;
            });
        }
    }

    /** Die Stadt, zu der dieser Block gehört. */
    @Nullable
    public static CityBlockEntity at(Level level, BlockPos pos) {
        for (CityBlockEntity city : LOADED.getOrDefault(level, Set.of())) {
            BlockPos core = city.getBlockPos();
            int x = pos.getX() - core.getX();
            int y = pos.getY() - core.getY();
            int z = pos.getZ() - core.getZ();
            int reach = CityGrid.reach(city.tier());
            if (Math.abs(x) <= reach && Math.abs(z) <= reach && y >= 0 && DomeShape.fill(city.tier(), x, y, z) > 0) {
                return city;
            }
        }
        return null;
    }

    public static List<CityBlockEntity> near(CityBlockEntity center, int range) {
        List<CityBlockEntity> found = new ArrayList<>();
        for (CityBlockEntity city : LOADED.getOrDefault(center.getLevel(), Set.of())) {
            if (city != center && city.getBlockPos().closerThan(center.getBlockPos(), range)) {
                found.add(city);
            }
        }
        return found;
    }
}
