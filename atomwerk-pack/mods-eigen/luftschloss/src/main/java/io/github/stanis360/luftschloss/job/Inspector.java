package io.github.stanis360.luftschloss.job;

import io.github.stanis360.luftschloss.build.Model;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Läuft durch ein fertiges Gebäude und sucht Fehler. Nur für die Tests. */
public final class Inspector {
    private Inspector() {}

    static BlockState at(Model model, BlockPos pos) {
        return model.blocks.getOrDefault(pos.asLong(), Blocks.AIR.defaultBlockState());
    }

    /** Felder im Gebäude und auf dem Dach, auf denen nachts Monster entstehen könnten. */
    public static List<BlockPos> dark(Model model) {
        it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap light = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();
        Deque<BlockPos> open = new ArrayDeque<>();
        for (Model.Cell cell : model.buildOrder()) {
            int power = cell.state().getLightEmission();
            if (power > 0) {
                light.put(cell.pos().asLong(), power);
                open.add(cell.pos());
            }
        }
        while (!open.isEmpty()) {
            BlockPos pos = open.poll();
            int next = light.get(pos.asLong()) - 1;
            for (Direction side : Direction.values()) {
                BlockPos to = pos.relative(side);
                if (next > light.get(to.asLong()) && !at(model, to).isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) {
                    light.put(to.asLong(), next);
                    open.add(to);
                }
            }
        }
        List<BlockPos> dark = new ArrayList<>();
        for (Model.Cell cell : model.buildOrder()) {
            BlockState state = cell.state();
            BlockPos above = cell.pos().above();
            if (state.isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.UP) && state.canOcclude() && !(state.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock)
                    && at(model, above).isAir() && at(model, above.above()).isAir() && light.get(above.asLong()) == 0) {
                dark.add(above);
            }
        }
        return dark;
    }

    static boolean free(Model model, BlockPos pos) {
        BlockState state = at(model, pos);
        return state.getBlock() instanceof DoorBlock || state.getBlock() instanceof net.minecraft.world.level.block.TrapDoorBlock
                || state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).max(Direction.Axis.Y) < 0.1 || state.getBlock() instanceof LadderBlock;
    }

    static int highest(Model model) {
        return walk(model).stream().mapToInt(BlockPos::getY).max().orElse(0);
    }

    /** Alle Stellen, zu denen man von der Tür aus laufen und klettern kann. */
    public static Set<BlockPos> walk(Model model) {
        Deque<BlockPos> open = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        for (Model.Cell cell : model.buildOrder()) {
            if (cell.pos().getY() == 1 && cell.state().getBlock() instanceof DoorBlock) {
                open.add(cell.pos());
                seen.add(cell.pos());
            }
        }
        if (open.isEmpty()) { // offene Anlage ohne Tür
            for (int x = model.min.getX(); x <= model.max.getX(); x++) {
                BlockPos pos = new BlockPos(x, 1, model.max.getZ() - 1);
                if (free(model, pos) && !free(model, pos.below())) {
                    open.add(pos);
                    seen.add(pos);
                }
            }
        }
        while (!open.isEmpty()) {
            BlockPos pos = open.poll();
            List<BlockPos> next = new ArrayList<>();
            boolean ladder = at(model, pos).getBlock() instanceof LadderBlock;
            if (ladder) {
                next.add(pos.above());
                next.add(pos.below());
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos beside = pos.relative(side);
                next.add(beside);
                next.add(beside.below());
                // Eine Stufe hoch, wenn über dem Kopf Platz ist
                if (free(model, pos.above(2))) {
                    next.add(beside.above());
                }
            }
            for (BlockPos to : next) {
                boolean stand = !free(model, to.below()) || at(model, to).getBlock() instanceof LadderBlock || at(model, to.below()).getBlock() instanceof LadderBlock;
                if (!seen.contains(to) && model.blocks.containsKey(to.asLong()) && free(model, to) && free(model, to.above()) && stand) {
                    seen.add(to);
                    open.add(to);
                }
            }
        }
        return seen;
    }

    /** Prüft Stellplätze und Kabelkanäle einer Reinraum-Fabrik. Liefert alle Mängel. */
    public static List<String> cleanroom(Model model) {
        List<String> problems = new ArrayList<>();
        Set<BlockPos> ways = walk(model);
        for (Model.Pad pad : model.pads) {
            boolean hole = at(model, pad.pos().below()).isAir(); // das Loch der Bohrplattform
            boolean near = false;
            for (int x = -2; x < pad.width() + 2; x++) {
                for (int z = -2; z < pad.depth() + 2; z++) {
                    BlockPos foot = pad.pos().offset(x, 0, z);
                    boolean inside = x >= 0 && z >= 0 && x < pad.width() && z < pad.depth();
                    near |= !inside && ways.contains(foot);
                    if (inside && !hole && free(model, foot.below())) {
                        problems.add("Stellplatz ohne Boden bei " + foot.toShortString());
                    }
                    for (int y = 0; inside && y < pad.height(); y++) {
                        if (!at(model, foot.above(y)).isAir()) {
                            problems.add("Stellplatz verstellt bei " + foot.above(y).toShortString() + " mit " + at(model, foot.above(y)).getBlock());
                        }
                    }
                }
            }
            if (!near || pad.height() < 3) {
                problems.add("Stellplatz nicht erreichbar oder zu niedrig bei " + pad.pos().toShortString());
            }
        }
        Set<BlockPos> cables = new HashSet<>(model.cables);
        for (BlockPos cable : cables) {
            boolean covered = cables.contains(cable.above()) || !at(model, cable.above()).isAir();
            boolean open = cables.contains(cable.above()) || !(at(model, cable.above(2)).getBlock() instanceof net.minecraft.world.level.block.StairBlock);
            if (!at(model, cable).isAir() || !covered || !open || !cables.contains(cable.below()) && at(model, cable.below()).isAir()) {
                problems.add("Kabelkanal kaputt bei " + cable.toShortString());
            }
        }
        if (!cables.isEmpty()) {
            Deque<BlockPos> open = new ArrayDeque<>(List.of(cables.iterator().next()));
            Set<BlockPos> seen = new HashSet<>(open);
            while (!open.isEmpty()) {
                BlockPos pos = open.poll();
                for (Direction side : Direction.values()) {
                    if (cables.contains(pos.relative(side)) && seen.add(pos.relative(side))) {
                        open.add(pos.relative(side));
                    }
                }
            }
            if (seen.size() < cables.size()) {
                problems.add("Kabelkanal in Stücken: " + seen.size() + " von " + cables.size() + " Zellen hängen zusammen");
            }
        }
        return problems;
    }
}
