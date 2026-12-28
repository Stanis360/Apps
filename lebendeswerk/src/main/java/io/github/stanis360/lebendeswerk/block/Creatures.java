package io.github.stanis360.lebendeswerk.block;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import org.jetbrains.annotations.Nullable;

/** Welcher Körperblock gerade zu welchem Werk gehört, je Welt. */
public final class Creatures {
    private static final Map<Level, Map<BlockPos, NestBlockEntity>> LINKED = new ConcurrentHashMap<>();

    private Creatures() {}

    @Nullable
    public static NestBlockEntity at(Level level, BlockPos pos) {
        NestBlockEntity nest = LINKED.getOrDefault(level, Map.of()).get(pos);
        return nest == null || nest.isRemoved() ? null : nest;
    }

    static void link(NestBlockEntity nest, BlockPos pos) {
        LINKED.computeIfAbsent(nest.getLevel(), l -> new ConcurrentHashMap<>()).put(pos.immutable(), nest);
    }

    static void unlink(NestBlockEntity nest, BlockPos pos) {
        Map<BlockPos, NestBlockEntity> map = LINKED.get(nest.getLevel());
        if (map != null) {
            map.remove(pos, nest);
        }
    }

    /** Beim Verlassen einer Welt, damit sie nicht im Speicher hängen bleibt. */
    public static void forget(LevelAccessor level) {
        LINKED.remove(level);
    }
}
