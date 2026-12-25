package io.github.stanis360.traumaquarium.logic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.function.Predicate;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/** Sucht das Becken rund um ein Riffherz. Jede Form ist erlaubt, solange das Wasser nicht herausläuft. */
public final class Tank {
    public static final int RADIUS = 14;
    public static final int MAX_CELLS = 3000;

    /** {@code leak} ist gesetzt, wenn schon auf Höhe des Herzens Wasser auslaufen würde. */
    public record Shape(List<BlockPos> cells, @Nullable BlockPos leak) {}

    private Tank() {}

    public static boolean isWater(BlockState state) {
        return state.getFluidState().isSourceOfType(Fluids.WATER);
    }

    private static boolean open(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || !state.getFluidState().isEmpty() || state.canBeReplaced();
    }

    /** Alles Wasser, das mit dem Herzen zusammenhängt. */
    public static List<BlockPos> water(Level level, BlockPos heart) {
        return isWater(level.getBlockState(heart)) ? flood(level, heart, false, pos -> isWater(level.getBlockState(pos))).cells : List.of();
    }

    /** Der Raum, den Wasser vom Herzen aus füllen kann, ohne irgendwo überzulaufen. */
    public static Shape room(Level level, BlockPos heart) {
        return flood(level, heart, true, pos -> open(level, pos));
    }

    /**
     * Füllt wie echtes Wasser von unten nach oben. Mit {@code spills} gilt nur, was bis zur Höhe unter dem ersten Überlaufen steht,
     * sonst zählt einfach alles im Umkreis.
     */
    private static Shape flood(Level level, BlockPos heart, boolean spills, Predicate<BlockPos> passable) {
        PriorityQueue<BlockPos> queue = new PriorityQueue<>(Comparator.comparingInt(BlockPos::getY));
        LongOpenHashSet seen = new LongOpenHashSet();
        List<BlockPos> cells = new ArrayList<>();
        queue.add(heart);
        seen.add(heart.asLong());
        int height = Integer.MIN_VALUE;
        int below = 0;
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            if (pos.getY() > height) {
                height = pos.getY();
                below = cells.size();
            }
            boolean outside = outside(heart, pos) || !level.isLoaded(pos);
            if (!spills && outside) {
                continue;
            }
            if (!spills && cells.size() >= MAX_CELLS) {
                break;
            }
            if (outside || cells.size() >= MAX_CELLS) {
                return new Shape(new ArrayList<>(cells.subList(0, below)), below == 0 ? pos : null);
            }
            cells.add(pos);
            for (Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);
                if (!seen.contains(next.asLong()) && passable.test(next)) {
                    seen.add(next.asLong());
                    queue.add(next);
                }
            }
        }
        return new Shape(cells, null);
    }

    private static boolean outside(BlockPos heart, BlockPos pos) {
        return Math.abs(pos.getX() - heart.getX()) > RADIUS || Math.abs(pos.getZ() - heart.getZ()) > RADIUS
                || pos.getY() < heart.getY() - RADIUS || pos.getY() > heart.getY() + 2 * RADIUS;
    }

    /** Setzt Wasser, ohne dass es gleich losfließt. */
    public static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
}
