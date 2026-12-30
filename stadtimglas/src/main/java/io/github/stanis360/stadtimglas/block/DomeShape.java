package io.github.stanis360.stadtimglas.block;

import io.github.stanis360.stadtimglas.ModContent;
import io.github.stanis360.stadtimglas.logic.CityGrid;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Welche Blöcke eine Kuppel belegt. Gezeichnet wird sie woanders, hier geht es nur um das Anfassen. */
public final class DomeShape {
    public record Part(BlockPos offset, int fill) {}

    private static final List<List<Part>> PARTS = new ArrayList<>();

    static {
        for (int tier = 1; tier <= CityGrid.MAX_TIER; tier++) {
            List<Part> parts = new ArrayList<>();
            int reach = CityGrid.reach(tier);
            for (int y = 0; y <= reach + 2; y++) {
                for (int x = -reach; x <= reach; x++) {
                    for (int z = -reach; z <= reach; z++) {
                        int fill = fill(tier, x, y, z);
                        if (fill > 0 && (x != 0 || y != 0 || z != 0)) {
                            parts.add(new Part(new BlockPos(x, y, z), fill));
                        }
                    }
                }
            }
            PARTS.add(List.copyOf(parts));
        }
    }

    private DomeShape() {}

    /** Füllhöhe eines Blocks in Sechzehnteln, 0 außerhalb der Kuppel. */
    static int fill(int tier, int x, int y, int z) {
        double height = CityGrid.domeHeight(tier, x, z);
        if (height < 0) {
            return 0;
        }
        return y == 0 ? 16 : (int) Math.clamp(Math.round((height - (y - 1)) * 16), 0, 16);
    }

    public static List<Part> parts(int tier) {
        return PARTS.get(tier - 1);
    }

    /** Der erste Block, der im Weg ist, oder null, wenn alles frei ist. */
    @Nullable
    public static BlockPos obstacle(LevelReader level, BlockPos core, int tier) {
        CityBlockEntity own = level instanceof Level l ? Cities.at(l, core) : null;
        for (Part part : parts(tier)) {
            BlockPos pos = core.offset(part.offset());
            BlockState state = level.getBlockState(pos);
            boolean mine = state.is(ModContent.PART.get()) && own != null && Cities.at(own.getLevel(), pos) == own;
            if (level.isOutsideBuildHeight(pos) || !mine && !state.canBeReplaced()) {
                return pos;
            }
        }
        return null;
    }

    static void build(Level level, BlockPos core, int tier) {
        for (Part part : parts(tier)) {
            level.setBlock(core.offset(part.offset()),
                    ModContent.PART.get().defaultBlockState().setValue(PartBlock.FILL, part.fill()), Block.UPDATE_ALL);
        }
    }

    static void clear(Level level, BlockPos core, int tier) {
        for (Part part : parts(tier)) {
            BlockPos pos = core.offset(part.offset());
            if (level.getBlockState(pos).is(ModContent.PART.get())) {
                level.removeBlock(pos, false);
            }
        }
    }
}
