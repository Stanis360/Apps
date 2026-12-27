package io.github.stanis360.spiegelinsel.block;

import io.github.stanis360.spiegelinsel.logic.MirrorMath;
import io.github.stanis360.spiegelinsel.reverse.Kind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** Sucht nach und nach die Maschinen auf der Insel und ihren tiefsten Punkt, pro Tick nur einen Chunk. */
final class IslandScan {
    static final int BELOW = 32;
    static final int ABOVE = 64;

    private final BlockPos core;
    private final int radius;
    private final int limit;
    private final List<List<BlockPos>> found = new ArrayList<>();
    private int lowest;
    private int step;

    IslandScan(BlockPos core, int tier) {
        this.core = core;
        radius = MirrorMath.radius(tier);
        limit = MirrorMath.machineLimit(tier);
        lowest = core.getY();
        for (int i = 0; i < Kind.COUNT; i++) {
            found.add(new ArrayList<>());
        }
    }

    static boolean inside(BlockPos core, int radius, int x, int z) {
        int dx = x - core.getX();
        int dz = z - core.getZ();
        return dx * dx + dz * dz <= (radius + 0.5) * (radius + 0.5);
    }

    /** Untersucht den nächsten Chunk. Wahr, wenn alles durch ist. */
    boolean advance(ServerLevel level) {
        int minX = SectionPos.blockToSectionCoord(core.getX() - radius);
        int minZ = SectionPos.blockToSectionCoord(core.getZ() - radius);
        int width = SectionPos.blockToSectionCoord(core.getX() + radius) - minX + 1;
        int depth = SectionPos.blockToSectionCoord(core.getZ() + radius) - minZ + 1;
        LevelChunk chunk = level.getChunkSource().getChunkNow(minX + step % width, minZ + step / width);
        if (chunk != null) {
            scan(chunk);
        }
        return ++step >= width * depth;
    }

    private void scan(LevelChunk chunk) {
        int bottom = Math.max(chunk.getMinBuildHeight(), core.getY() - BELOW);
        int top = Math.min(chunk.getMaxBuildHeight() - 1, core.getY() + ABOVE);
        for (int index = chunk.getSectionIndex(bottom); index <= chunk.getSectionIndex(top); index++) {
            LevelChunkSection section = chunk.getSection(index);
            if (section.hasOnlyAir()) {
                continue;
            }
            int baseY = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(index));
            boolean machines = section.maybeHas(IslandScan::isMachine);
            if (!machines && baseY >= lowest) {
                continue;
            }
            for (int i = 0; i < 4096; i++) {
                int y = baseY + (i >> 8);
                if (y < bottom || y > top) {
                    continue;
                }
                BlockState state = section.getBlockState(i & 15, i >> 8, i >> 4 & 15);
                int x = chunk.getPos().getMinBlockX() + (i & 15);
                int z = chunk.getPos().getMinBlockZ() + (i >> 4 & 15);
                if (state.isAir() || !inside(core, radius, x, z)) {
                    continue;
                }
                lowest = Math.min(lowest, y);
                if (machines) {
                    note(state, new BlockPos(x, y, z));
                }
            }
        }
    }

    private static boolean isMachine(BlockState state) {
        for (Kind kind : Kind.values()) {
            if (state.is(kind.blocks)) {
                return true;
            }
        }
        return false;
    }

    private void note(BlockState state, BlockPos pos) {
        for (Kind kind : Kind.values()) {
            List<BlockPos> list = found.get(kind.ordinal());
            if (list.size() < limit && state.is(kind.blocks)) {
                list.add(pos);
            }
        }
    }

    List<List<BlockPos>> machines() {
        return found;
    }

    int lowest() {
        return lowest;
    }
}
