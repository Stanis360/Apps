package io.github.stanis360.luftschloss.build;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Stellt Möbel an die Wände und einen Tisch oder Teppich in die Mitte. Wege, Türen und Treppen bleiben frei. */
final class Interior {
    private Interior() {}

    static void furnish(Shell s, int f, List<Shell.Cell> room) {
        if (room.size() < 6) {
            return;
        }
        RandomSource random = s.random;
        Canvas c = s.c;
        Set<Shell.Cell> busy = new HashSet<>(s.reserved.get(f));
        int y = f * s.fh + 1;
        List<Shell.Cell> walls = new ArrayList<>();
        for (Shell.Cell cell : room) {
            if (!busy.contains(cell) && wall(s, cell, f) != null && c.empty(cell.x(), y, cell.z())) {
                walls.add(cell);
            }
        }
        for (int i = walls.size() - 1; i > 0; i--) {
            Collections.swap(walls, i, random.nextInt(i + 1));
        }
        int budget = Math.max(3, room.size() / 7);
        if (f > 0) {
            int beds = Math.min(4, 1 + room.size() / 45);
            for (Shell.Cell cell : walls) {
                if (beds == 0) {
                    break;
                }
                beds -= bed(s, cell, f, y, busy) ? 1 : 0;
            }
        }
        Block[] set = f == 0
                ? new Block[] {Blocks.CRAFTING_TABLE, Blocks.FURNACE, Blocks.SMOKER, Blocks.BARREL, Blocks.WATER_CAULDRON, Blocks.BARREL, Blocks.BOOKSHELF, Blocks.CARTOGRAPHY_TABLE, Blocks.LOOM}
                : new Block[] {Blocks.BOOKSHELF, Blocks.BARREL, Blocks.CHISELED_BOOKSHELF, Blocks.BOOKSHELF, Blocks.LOOM, Blocks.BARREL, Blocks.JUKEBOX};
        int next = 0;
        for (Shell.Cell cell : walls) {
            if (budget == 0) {
                break;
            }
            if (busy.contains(cell)) {
                continue;
            }
            Direction back = wall(s, cell, f);
            Block block = set[next++ % set.length];
            // Hohe Möbel nicht vor Fenster stellen
            boolean window = c.get(cell.x() + back.getStepX(), y + 1, cell.z() + back.getStepZ()).is(s.p.pane);
            if (block == Blocks.BOOKSHELF && !window && c.empty(cell.x(), y + 1, cell.z())) {
                c.set(cell.x(), y + 1, cell.z(), Blocks.BOOKSHELF);
            } else if (!window && random.nextInt(3) == 0 && c.empty(cell.x(), y + 1, cell.z())) {
                c.set(cell.x(), y + 1, cell.z(), random.nextBoolean() ? Blocks.POTTED_FERN : Blocks.POTTED_AZALEA);
            }
            BlockState state = facing(block.defaultBlockState(), back.getOpposite());
            if (state.hasProperty(BlockStateProperties.LEVEL_CAULDRON)) {
                state = state.setValue(BlockStateProperties.LEVEL_CAULDRON, 3);
                c.set(cell.x(), y + 1, cell.z(), Canvas.AIR);
            }
            c.set(cell.x(), y, cell.z(), state);
            busy.add(cell);
            budget--;
        }
        middle(s, f, y, room, busy);
    }

    private static Direction wall(Shell s, Shell.Cell cell, int f) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (s.edge(cell.x() + side.getStepX(), cell.z() + side.getStepZ(), f)) {
                return side;
            }
        }
        return null;
    }

    private static BlockState facing(BlockState state, Direction out) {
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return state.setValue(BlockStateProperties.HORIZONTAL_FACING, out);
        }
        return state.hasProperty(BlockStateProperties.FACING) ? state.setValue(BlockStateProperties.FACING, out) : state;
    }

    private static boolean bed(Shell s, Shell.Cell head, int f, int y, Set<Shell.Cell> busy) {
        Direction back = wall(s, head, f);
        Shell.Cell foot = new Shell.Cell(head.x() - back.getStepX(), head.z() - back.getStepZ());
        Shell.Cell step = new Shell.Cell(foot.x() - back.getStepX(), foot.z() - back.getStepZ());
        if (busy.contains(head) || busy.contains(foot) || !s.inside(foot.x(), foot.z(), f) || !s.inside(step.x(), step.z(), f)
                || !s.c.empty(head.x(), y, head.z()) || !s.c.empty(foot.x(), y, foot.z())) {
            return false;
        }
        Block bed = s.p.hasAccent ? Palette.dyed(s.p.color, "bed")
                : s.p.modern ? Blocks.WHITE_BED : Blocks.RED_BED;
        BlockState state = bed.defaultBlockState().setValue(BedBlock.FACING, back);
        s.c.set(head.x(), y, head.z(), state.setValue(BedBlock.PART, BedPart.HEAD));
        s.c.set(foot.x(), y, foot.z(), state.setValue(BedBlock.PART, BedPart.FOOT));
        busy.add(head);
        busy.add(foot);
        busy.add(step);
        return true;
    }

    /** Tisch mit Stühlen im Erdgeschoss, sonst ein Teppich. */
    private static void middle(Shell s, int f, int y, List<Shell.Cell> room, Set<Shell.Cell> busy) {
        for (int size = 2; size >= 1; size--) {
            for (Shell.Cell cell : room) {
                boolean free = true;
                for (int a = -size - 1; a <= size + 1 && free; a++) {
                    for (int b = -2; b <= 2 && free; b++) {
                        Shell.Cell near = new Shell.Cell(cell.x() + a, cell.z() + b);
                        free = s.inside(near.x(), near.z(), f) && !busy.contains(near) && s.c.empty(near.x(), y, near.z());
                    }
                }
                if (!free) {
                    continue;
                }
                for (int a = -size; a <= size; a++) {
                    for (int b = -1; b <= 1; b++) {
                        boolean table = f == 0 && b == 0 && Math.abs(a) < size;
                        s.c.set(cell.x() + a, y, cell.z() + b, table ? Canvas.slab(s.p.trim.slab(), true) : s.p.carpet.defaultBlockState());
                        if (f == 0 && b != 0 && Math.abs(a) < size) {
                            s.c.set(cell.x() + a, y, cell.z() + b, Canvas.stairs(s.p.trim.stairs(), b > 0 ? Direction.SOUTH : Direction.NORTH));
                        }
                    }
                }
                if (f == 0) {
                    s.c.set(cell.x(), y + 1, cell.z(), Blocks.POTTED_CORNFLOWER);
                }
                return;
            }
        }
    }
}
