package io.github.stanis360.luftschloss.build;

import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Rechnet das Blocklicht nach und setzt bündige Lampen, wo sonst Monster entstehen könnten. Nachbarn außerhalb des Gebäudes zählen nicht. */
final class Lighting {
    private static final Direction[] SIDES = Direction.values();

    private final Canvas c;
    private final Long2ByteOpenHashMap light = new Long2ByteOpenHashMap();
    private final LongArrayFIFOQueue open = new LongArrayFIFOQueue();

    private int x0 = Integer.MAX_VALUE;
    private int x1 = Integer.MIN_VALUE;
    private int z0 = Integer.MAX_VALUE;
    private int z1 = Integer.MIN_VALUE;
    private int y0 = Integer.MAX_VALUE;
    private int y1 = Integer.MIN_VALUE;

    private Lighting(Canvas c) {
        this.c = c;
        for (long cell : c.blocks.keySet()) {
            x0 = Math.min(x0, BlockPos.getX(cell) - 1);
            x1 = Math.max(x1, BlockPos.getX(cell) + 1);
            y0 = Math.min(y0, BlockPos.getY(cell) - 1);
            y1 = Math.max(y1, BlockPos.getY(cell) + 1);
            z0 = Math.min(z0, BlockPos.getZ(cell) - 1);
            z1 = Math.max(z1, BlockPos.getZ(cell) + 1);
        }
    }

    private boolean near(long cell) {
        int x = BlockPos.getX(cell);
        int y = BlockPos.getY(cell);
        int z = BlockPos.getZ(cell);
        return x >= x0 && x <= x1 && y >= y0 && y <= y1 && z >= z0 && z <= z1;
    }

    static void fix(Canvas c, Block lamp) {
        Lighting lighting = new Lighting(c);
        long[] cells = c.blocks.keySet().toLongArray();
        Arrays.sort(cells);
        for (long cell : cells) {
            lighting.source(cell, c.blocks.get(cell).getLightEmission());
        }
        lighting.spread();
        for (long cell : cells) {
            if (lighting.dark(cell)) {
                c.blocks.put(cell, lamp.defaultBlockState());
                lighting.source(cell, 15);
                lighting.spread();
            }
        }
    }

    private void source(long cell, int power) {
        if (power > light.get(cell)) {
            light.put(cell, (byte) power);
            open.enqueue(cell);
        }
    }

    private void spread() {
        while (!open.isEmpty()) {
            long cell = open.dequeueLong();
            int next = light.get(cell) - 1;
            for (Direction side : SIDES) {
                long to = BlockPos.offset(cell, side);
                if (next <= light.get(to)) {
                    continue;
                }
                BlockState state = c.blocks.get(to);
                if ((state == null ? near(to) : !state.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO))) {
                    light.put(to, (byte) next);
                    open.enqueue(to);
                }
            }
        }
    }

    private boolean dark(long cell) {
        long above = BlockPos.offset(cell, 0, 1, 0);
        BlockState state = c.blocks.get(cell);
        return light.get(above) == 0 && state.canOcclude() && !(state.getBlock() instanceof LeavesBlock) && !(state.getBlock() instanceof StairBlock)
                && empty(above) && empty(BlockPos.offset(cell, 0, 2, 0)) && state.isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.UP);
    }

    private boolean empty(long cell) {
        BlockState state = c.blocks.get(cell);
        return state == null || state.isAir();
    }
}
