package io.github.stanis360.luftschloss.build;

import io.github.stanis360.luftschloss.plan.Clean;
import io.github.stanis360.luftschloss.plan.Finish;
import io.github.stanis360.luftschloss.plan.Lamp;
import io.github.stanis360.luftschloss.plan.Carving;
import io.github.stanis360.luftschloss.plan.Plan;
import io.github.stanis360.luftschloss.plan.Style;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Tauscht zum Schluss Lampen und Beton gegen die gewählten Blöcke. Form und Licht des Gebäudes ändern sich dabei nicht. */
final class Finisher {
    private static final List<Block> LAMPS = List.of(Blocks.SEA_LANTERN, Blocks.SHROOMLIGHT);

    private Finisher() {}

    static void apply(Canvas c, Palette p, Plan plan) {
        Finish finish = plan.finish();
        BlockState lamp = finish.lamp() == Lamp.CLASSIC ? null : 
                (finish.lamp() == Lamp.AUTO && plan.style() == Style.CLEANROOM && Lamp.CLEANROOM.exists() ? Lamp.CLEANROOM : finish.lamp()).state(plan.accent());
        Map<Finish.Part, Carving> patterns = new EnumMap<>(Finish.Part.class);
        for (Finish.Part part : Finish.Part.values()) {
            patterns.put(part, finish.resolve(part, plan.style(), plan.seed()));
        }
        Map<Block, DyeColor> colors = new HashMap<>();
        for (DyeColor color : DyeColor.values()) {
            colors.put(Palette.dyed(color, "concrete"), color);
        }
        // Wer selbst ein Betonmuster wählt, bekommt es auch anstelle der Reinraum-Blöcke
        Map<Block, DyeColor> clean = new HashMap<>();
        for (Clean part : Clean.values()) {
            if (part.concrete != null && part.exists()) {
                clean.put(part.block(), part.concrete);
            }
        }
        for (Long2ObjectMap.Entry<BlockState> entry : c.blocks.long2ObjectEntrySet()) {
            Block block = entry.getValue().getBlock();
            DyeColor color = colors.get(block);
            if (color != null) {
                entry.setValue(patterns.get(part(c, p, entry.getLongKey(), block)).block(color).defaultBlockState());
            } else if (clean.containsKey(block)) {
                Finish.Part part = part(c, p, entry.getLongKey(), block);
                if (finish.pattern(part) != Carving.AUTO) {
                    entry.setValue(patterns.get(part).block(clean.get(block)).defaultBlockState());
                }
            } else if (lamp != null && LAMPS.contains(block)) {
                entry.setValue(lamp);
            }
        }
    }

    private static Finish.Part part(Canvas c, Palette p, long cell, Block block) {
        if (walkable(c, cell)) {
            int around = 0;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                around += walkable(c, BlockPos.offset(cell, side)) ? 1 : 0;
            }
            // Mauerkronen und Balken haben höchstens zwei solche Nachbarn
            if (around >= 3) {
                return Finish.Part.FLOOR;
            }
        }
        return block != p.wall && (block == p.frame || block == p.accent) ? Finish.Part.FRAME : Finish.Part.WALL;
    }

    private static boolean walkable(Canvas c, long cell) {
        return full(c, cell) && !full(c, BlockPos.offset(cell, 0, 1, 0));
    }

    private static boolean full(Canvas c, long cell) {
        BlockState state = c.blocks.get(cell);
        return state != null && state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }
}
