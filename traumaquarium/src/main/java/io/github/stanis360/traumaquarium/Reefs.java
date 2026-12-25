package io.github.stanis360.traumaquarium;

import io.github.stanis360.traumaquarium.block.HeartBlockEntity;
import io.github.stanis360.traumaquarium.logic.Species;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/** Kennt alle geladenen Riffherzen und beantwortet die Frage, welcher Bonus an einer Stelle gilt. */
public final class Reefs {
    private static final Map<Level, Set<HeartBlockEntity>> HEARTS = new ConcurrentHashMap<>();

    private Reefs() {}

    public static void add(HeartBlockEntity heart) {
        if (heart.getLevel() != null) {
            HEARTS.computeIfAbsent(heart.getLevel(), l -> ConcurrentHashMap.newKeySet()).add(heart);
        }
    }

    public static void remove(HeartBlockEntity heart) {
        Set<HeartBlockEntity> hearts = heart.getLevel() == null ? null : HEARTS.get(heart.getLevel());
        if (hearts != null) {
            hearts.remove(heart);
        }
    }

    public static void forget(Level level) {
        HEARTS.remove(level);
    }

    public static Collection<HeartBlockEntity> in(Level level) {
        return HEARTS.getOrDefault(level, Set.of());
    }

    /** Stärkster Bonus dieser Art an dieser Stelle, 0 ohne Riff. */
    public static double bonus(@Nullable Level level, BlockPos pos, Species species) {
        if (level == null || HEARTS.isEmpty()) {
            return 0;
        }
        double best = 0;
        for (HeartBlockEntity heart : in(level)) {
            if (heart.effect(species) > best && heart.covers(pos)) {
                best = heart.effect(species);
            }
        }
        return best;
    }

    // ---------------------------------------------------------------- Für die Eingriffe in andere Mods

    /** Multipliziert einen Einstellwert einer anderen Mod mit dem Bonus. */
    public static Object more(Object machine, Object value, Species species) {
        double bonus = machine instanceof BlockEntity be ? bonus(be.getLevel(), be.getBlockPos(), species) : 0;
        return bonus > 0 && value instanceof Double number ? (Object) (number * (1 + bonus)) : value;
    }

    /** Teilt einen Verbrauch durch den Bonus des Sparseepferds. */
    public static Object less(Object machine, Object value) {
        double bonus = machine instanceof BlockEntity be ? bonus(be.getLevel(), be.getBlockPos(), Species.SPARSEEPFERD) : 0;
        return bonus > 0 && value instanceof Double number ? (Object) (number / (1 + bonus)) : value;
    }
}
