package io.github.stanis360.sternengiesserei.block;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import org.jetbrains.annotations.Nullable;

/** Welche Wandblöcke gerade zu welchem Tiegel gehören, je Welt. */
public final class Crucibles {
    private static final Map<Level, Map<BlockPos, CrucibleBlockEntity>> LINKED = new ConcurrentHashMap<>();

    private Crucibles() {}

    @Nullable
    public static CrucibleBlockEntity at(Level level, BlockPos pos) {
        CrucibleBlockEntity crucible = LINKED.getOrDefault(level, Map.of()).get(pos);
        return crucible == null || crucible.isRemoved() ? null : crucible;
    }

    /** Ob dieser Block frei ist oder schon diesem Tiegel gehört. */
    static boolean free(CrucibleBlockEntity crucible, BlockPos pos) {
        CrucibleBlockEntity owner = at(crucible.getLevel(), pos);
        return owner == null || owner == crucible;
    }

    static void link(CrucibleBlockEntity crucible, BlockPos pos) {
        LINKED.computeIfAbsent(crucible.getLevel(), l -> new ConcurrentHashMap<>()).put(pos.immutable(), crucible);
    }

    static void unlink(CrucibleBlockEntity crucible, BlockPos pos) {
        Map<BlockPos, CrucibleBlockEntity> map = LINKED.get(crucible.getLevel());
        if (map != null) {
            map.remove(pos, crucible);
        }
    }

    /** Beim Verlassen einer Welt, damit sie nicht im Speicher hängen bleibt. */
    public static void forget(LevelAccessor level) {
        LINKED.remove(level);
    }
}
