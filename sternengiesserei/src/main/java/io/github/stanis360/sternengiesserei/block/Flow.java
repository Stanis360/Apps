package io.github.stanis360.sternengiesserei.block;

import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.logic.FoundryMath;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import org.jetbrains.annotations.Nullable;

/**
 * Verteilt flüssiges Metall. In den Rinnen selbst bleibt nie etwas stehen: Wer gießt, sucht sich den Weg bis zu den Formen und füllt sie direkt.
 * Die Rinnen auf dem Weg zeigen das Metall nur an.
 */
public final class Flow {
    /** So weit fällt ein Strahl höchstens nach unten. */
    static final int DROP = 6;
    private static final int MAX_CHANNELS = 128;

    private record Sink(IFluidHandler tank, BlockPos channel, int drop) {}

    private Flow() {}

    /** Sucht senkrecht nach unten den ersten Block, der etwas auffangen kann. Null, wenn dort nichts ist. */
    @Nullable
    static BlockPos below(Level level, BlockPos from) {
        for (int i = 1; i <= DROP; i++) {
            BlockPos pos = from.below(i);
            if (!level.isLoaded(pos)) {
                return null;
            }
            if (!level.getBlockState(pos).isAir()) {
                return level.getBlockState(pos).is(Content.CHANNEL) || level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP) != null ? pos : null;
            }
        }
        return null;
    }

    /** Gießt in den Block an {@code target}. Gibt zurück, wie viel dort ankam. */
    static int pour(Level level, BlockPos target, FluidStack fluid, boolean simulate) {
        if (fluid.isEmpty()) {
            return 0;
        }
        if (level.getBlockEntity(target) instanceof ChannelBlockEntity) {
            return spread(level, target, fluid, simulate);
        }
        IFluidHandler tank = level.getCapability(Capabilities.FluidHandler.BLOCK, target, Direction.UP);
        return tank == null ? 0 : tank.fill(fluid, simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE);
    }

    private static int spread(Level level, BlockPos start, FluidStack fluid, boolean simulate) {
        Map<BlockPos, BlockPos> from = new HashMap<>();
        Deque<BlockPos> open = new ArrayDeque<>();
        List<Sink> sinks = new ArrayList<>();
        if (!usable(level, start, fluid)) {
            return 0;
        }
        from.put(start, start);
        open.add(start);
        while (!open.isEmpty() && from.size() < MAX_CHANNELS) {
            BlockPos pos = open.poll();
            BlockPos below = below(level, pos);
            if (below != null) {
                if (level.getBlockState(below).is(Content.CHANNEL)) {
                    if (!from.containsKey(below) && usable(level, below, fluid)) {
                        from.put(below, pos);
                        open.add(below);
                    }
                } else {
                    IFluidHandler tank = level.getCapability(Capabilities.FluidHandler.BLOCK, below, Direction.UP);
                    if (tank != null) {
                        sinks.add(new Sink(tank, pos, pos.getY() - below.getY()));
                    }
                }
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos next = pos.relative(side);
                if (level.getBlockState(next).is(Content.CHANNEL)) {
                    if (!from.containsKey(next) && usable(level, next, fluid)) {
                        from.put(next, pos);
                        open.add(next);
                    }
                } else if (level.isLoaded(next) && level.getBlockEntity(next) instanceof FlowTarget) {
                    IFluidHandler tank = level.getCapability(Capabilities.FluidHandler.BLOCK, next, side.getOpposite());
                    if (tank != null) {
                        sinks.add(new Sink(tank, pos, 0));
                    }
                }
            }
        }
        int[] room = sinks.stream().mapToInt(sink -> sink.tank.fill(fluid, FluidAction.SIMULATE)).toArray();
        int[] share = FoundryMath.share(fluid.getAmount(), room);
        int poured = 0;
        for (int i = 0; i < share.length; i++) {
            if (share[i] == 0) {
                continue;
            }
            if (simulate) {
                poured += share[i];
                continue;
            }
            Sink sink = sinks.get(i);
            int done = sink.tank.fill(fluid.copyWithAmount(share[i]), FluidAction.EXECUTE);
            poured += done;
            if (done > 0) {
                show(level, from, sink, fluid);
            }
        }
        return poured;
    }

    /** Eine Rinne, in der gerade etwas anderes fließt, muss erst leerlaufen. */
    private static boolean usable(Level level, BlockPos pos, FluidStack fluid) {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof ChannelBlockEntity channel && channel.accepts(fluid.getFluid());
    }

    private static void show(Level level, Map<BlockPos, BlockPos> from, Sink sink, FluidStack fluid) {
        BlockPos pos = sink.channel;
        int drop = sink.drop;
        while (true) {
            BlockPos before = from.get(pos);
            Direction in = before.getY() == pos.getY() && !before.equals(pos)
                    ? Direction.fromDelta(pos.getX() - before.getX(), 0, pos.getZ() - before.getZ()) : null;
            if (level.getBlockEntity(pos) instanceof ChannelBlockEntity channel) {
                channel.flow(fluid.getFluid(), in, drop);
            }
            if (before.equals(pos)) {
                return;
            }
            drop = before.getY() - pos.getY();
            pos = before;
        }
    }
}
