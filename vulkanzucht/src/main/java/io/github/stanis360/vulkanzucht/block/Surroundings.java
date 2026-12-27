package io.github.stanis360.vulkanzucht.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;

/** Sucht einen freien Platz für den Vulkan: wie weit die Insel reicht und wie tief sie hängt. */
final class Surroundings {
    private static final int MAX_EDGE = 80;
    /** So viele leere Blöcke hintereinander gelten als Ende der Insel. */
    private static final int GAP = 12;
    private static final int HALF_WIDTH = 6;
    private static final int CHUNKS = 2;
    private static final int MAX_DEPTH = 48;
    private static final ResourceLocation MIRROR = ResourceLocation.fromNamespaceAndPath("spiegelinsel", "mirror");

    private Surroundings() {}

    /** Letzter Block der Insel in dieser Richtung, gemessen vom Kern. */
    static int edge(ServerLevel level, BlockPos core, Direction side) {
        Direction across = side.getClockWise();
        int edge = 0;
        for (int d = 1; d <= MAX_EDGE && d - edge <= GAP; d++) {
            for (int w = -HALF_WIDTH; w <= HALF_WIDTH; w += 2) {
                int x = core.getX() + side.getStepX() * d + across.getStepX() * w;
                int z = core.getZ() + side.getStepZ() * d + across.getStepZ() * w;
                LevelChunk chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
                if (chunk != null && chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15) >= level.getMinBuildHeight()) {
                    edge = d;
                    break;
                }
            }
        }
        return edge;
    }

    /** Höhe, unter der auch das Spiegelbild einer Spiegelinsel zu Ende ist. */
    static int freeBelow(ServerLevel level, BlockPos core) {
        int lowest = core.getY();
        int highest = core.getY();
        int mirrorPlane = Integer.MAX_VALUE;
        int centerX = core.getX() >> 4;
        int centerZ = core.getZ() >> 4;
        for (int x = centerX - CHUNKS; x <= centerX + CHUNKS; x++) {
            for (int z = centerZ - CHUNKS; z <= centerZ + CHUNKS; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                lowest = Math.min(lowest, lowest(chunk, core.getY() - MAX_DEPTH, lowest));
                for (int i = 0; i < 256; i += 5) {
                    highest = Math.max(highest, chunk.getHeight(Heightmap.Types.WORLD_SURFACE, i & 15, i >> 4));
                }
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (MIRROR.equals(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()))) {
                        CompoundTag tag = be.getUpdateTag(level.registryAccess());
                        if (tag.contains("plane")) {
                            mirrorPlane = Math.min(mirrorPlane, tag.getInt("plane"));
                        }
                    }
                }
            }
        }
        // Solange der Spiegel noch sucht, steht dort eine unmögliche Höhe.
        boolean mirrored = mirrorPlane < lowest && mirrorPlane > core.getY() - 256;
        return mirrored ? Math.min(lowest, 2 * mirrorPlane - highest) : lowest;
    }

    private static int lowest(LevelChunk chunk, int from, int known) {
        int bottom = Math.max(chunk.getMinBuildHeight(), from);
        for (int index = chunk.getSectionIndex(bottom); index < chunk.getSectionsCount(); index++) {
            int baseY = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(index));
            if (baseY >= known) {
                break;
            }
            LevelChunkSection section = chunk.getSection(index);
            if (section.hasOnlyAir()) {
                continue;
            }
            for (int i = 0; i < 4096; i++) {
                int y = baseY + (i >> 8);
                if (y >= bottom && !section.getBlockState(i & 15, i >> 8, i >> 4 & 15).isAir()) {
                    return y;
                }
            }
        }
        return known;
    }
}
