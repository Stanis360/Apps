package io.github.stanis360.luftschloss.build;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.block.state.properties.WallSide;

/** Zeichenbrett für Gebäude: einfache Formen, Bäume und Verbindungen. Luft wird mitgespeichert, sie räumt später den Platz frei. */
final class Canvas {
    static final BlockState AIR = Blocks.AIR.defaultBlockState();

    final Long2ObjectOpenHashMap<BlockState> blocks = new Long2ObjectOpenHashMap<>();
    /** Freie Stellplätze für Maschinen. */
    final List<Model.Pad> pads = new ArrayList<>();
    /** Luftzellen der Kabelkanäle unter den Gittern. */
    final LongOpenHashSet cables = new LongOpenHashSet();

    BlockState get(int x, int y, int z) {
        return blocks.getOrDefault(BlockPos.asLong(x, y, z), AIR);
    }

    boolean empty(int x, int y, int z) {
        return get(x, y, z).isAir();
    }

    void set(int x, int y, int z, BlockState state) {
        long key = BlockPos.asLong(x, y, z);
        BlockState old = blocks.get(key);
        boolean wet = old != null && (old.is(Blocks.WATER) || old.hasProperty(BlockStateProperties.WATERLOGGED) && old.getValue(BlockStateProperties.WATERLOGGED));
        if (state.hasProperty(BlockStateProperties.WATERLOGGED)) {
            state = state.setValue(BlockStateProperties.WATERLOGGED, wet);
        }
        blocks.put(key, state);
    }

    void set(int x, int y, int z, Block block) {
        set(x, y, z, block.defaultBlockState());
    }

    /** Setzt nur, wo noch nichts ist. */
    void soft(int x, int y, int z, BlockState state) {
        if (empty(x, y, z)) {
            set(x, y, z, state);
        }
    }

    void clear(int x0, int y0, int z0, int x1, int y1, int z1) {
        fill(x0, y0, z0, x1, y1, z1, AIR);
    }

    void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    set(x, y, z, state);
                }
            }
        }
    }

    void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        fill(x0, y0, z0, x1, y1, z1, block.defaultBlockState());
    }

    /** Vier Wände ohne Boden und Decke. */
    void walls(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        fill(x0, y0, z0, x1, y1, z0, block);
        fill(x0, y0, z1, x1, y1, z1, block);
        fill(x0, y0, z0, x0, y1, z1, block);
        fill(x1, y0, z0, x1, y1, z1, block);
    }

    void posts(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        fill(x0, y0, z0, x0, y1, z0, block);
        fill(x1, y0, z0, x1, y1, z0, block);
        fill(x0, y0, z1, x0, y1, z1, block);
        fill(x1, y0, z1, x1, y1, z1, block);
    }

    void disc(int x, int y, int z, double radius, BlockState state) {
        int r = (int) Math.ceil(radius);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz <= radius * radius) {
                    set(x + dx, y, z + dz, state);
                }
            }
        }
    }

    void ring(int x, int y, int z, double radius, BlockState state) {
        int r = (int) Math.ceil(radius);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= radius && d > radius - 1.1) {
                    set(x + dx, y, z + dz, state);
                }
            }
        }
    }

    /** Fundament bis in den Boden, damit an Kanten nichts in der Luft hängt. */
    void foundation(int x0, int y, int z0, int x1, int z1, Block block) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                set(x, y, z, block);
                for (int d = 1; d < 5 && empty(x, y - d, z); d++) {
                    set(x, y - d, z, block);
                }
            }
        }
    }

    // ---------------------------------------------------------------- Bausteine

    static BlockState leaves(Block block) {
        return block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true).setValue(LeavesBlock.DISTANCE, 7);
    }

    static BlockState log(Block block, Direction.Axis axis) {
        return block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    static BlockState stairs(Block block, Direction facing) {
        return block.defaultBlockState().setValue(StairBlock.FACING, facing);
    }

    static BlockState stairsDown(Block block, Direction facing) {
        return stairs(block, facing).setValue(StairBlock.HALF, Half.TOP);
    }

    static BlockState slab(Block block, boolean top) {
        return block.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    static BlockState hanging(Block lantern) {
        return lantern.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    static BlockState vine(Direction side) {
        return Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(side), true);
    }

    void door(int x, int y, int z, Block block, Direction facing) {
        BlockState lower = block.defaultBlockState().setValue(DoorBlock.FACING, facing);
        set(x, y, z, lower);
        set(x, y + 1, z, lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    void tallPlant(int x, int y, int z, Block block) {
        if (empty(x, y, z) && empty(x, y + 1, z)) {
            set(x, y, z, block);
            set(x, y + 1, z, block.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
        }
    }

    /** Gleiche Regel wie im Spiel: Treppen an Ecken bekommen die Eckform. */
    private StairsShape shape(int x, int y, int z, BlockState state) {
        Direction facing = state.getValue(StairBlock.FACING);
        BlockState front = get(x + facing.getStepX(), y, z + facing.getStepZ());
        if (sameHalf(front, state)) {
            Direction other = front.getValue(StairBlock.FACING);
            if (other.getAxis() != facing.getAxis() && free(x, y, z, state, other.getOpposite())) {
                return other == facing.getCounterClockWise() ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT;
            }
        }
        BlockState back = get(x - facing.getStepX(), y, z - facing.getStepZ());
        if (sameHalf(back, state)) {
            Direction other = back.getValue(StairBlock.FACING);
            if (other.getAxis() != facing.getAxis() && free(x, y, z, state, other)) {
                return other == facing.getCounterClockWise() ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;
            }
        }
        return StairsShape.STRAIGHT;
    }

    private static boolean sameHalf(BlockState other, BlockState state) {
        return other.getBlock() instanceof StairBlock && other.getValue(StairBlock.HALF) == state.getValue(StairBlock.HALF);
    }

    private boolean free(int x, int y, int z, BlockState state, Direction side) {
        BlockState other = get(x + side.getStepX(), y, z + side.getStepZ());
        return !sameHalf(other, state) || other.getValue(StairBlock.FACING) != state.getValue(StairBlock.FACING);
    }

    /** Verbindet Zäune, Scheiben und Mauern, weil beim Setzen keine Nachbarn benachrichtigt werden. */
    void connect() {
        for (long key : blocks.keySet().toLongArray()) {
            BlockState state = blocks.get(key);
            if (state.getBlock() instanceof StairBlock) {
                blocks.put(key, state.setValue(StairBlock.SHAPE, shape(BlockPos.getX(key), BlockPos.getY(key), BlockPos.getZ(key), state)));
                continue;
            }
            if (!(state.getBlock() instanceof CrossCollisionBlock) && !(state.getBlock() instanceof WallBlock)) {
                continue;
            }
            int x = BlockPos.getX(key);
            int y = BlockPos.getY(key);
            int z = BlockPos.getZ(key);
            boolean straight = true;
            int links = 0;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockState other = get(x + side.getStepX(), y, z + side.getStepZ());
                boolean link = joins(state, other);
                links += link ? 1 : 0;
                straight &= link == joins(state, get(x - side.getStepX(), y, z - side.getStepZ()));
                state = switch (side) {
                    case NORTH -> link(state, BlockStateProperties.NORTH, BlockStateProperties.NORTH_WALL, link);
                    case EAST -> link(state, BlockStateProperties.EAST, BlockStateProperties.EAST_WALL, link);
                    case SOUTH -> link(state, BlockStateProperties.SOUTH, BlockStateProperties.SOUTH_WALL, link);
                    default -> link(state, BlockStateProperties.WEST, BlockStateProperties.WEST_WALL, link);
                };
            }
            if (state.hasProperty(BlockStateProperties.UP) && state.getBlock() instanceof WallBlock) {
                state = state.setValue(BlockStateProperties.UP, !(straight && links == 2) || !get(x, y + 1, z).isAir());
            }
            blocks.put(key, state);
        }
    }

    private static BlockState link(BlockState state, net.minecraft.world.level.block.state.properties.BooleanProperty flag,
                                   net.minecraft.world.level.block.state.properties.EnumProperty<WallSide> wall, boolean on) {
        if (state.hasProperty(flag)) {
            return state.setValue(flag, on);
        }
        return state.hasProperty(wall) ? state.setValue(wall, on ? WallSide.LOW : WallSide.NONE) : state;
    }

    private static boolean joins(BlockState self, BlockState other) {
        if (other.getBlock() instanceof LiquidBlock || other.isAir()) {
            return false;
        }
        boolean sameFamily = other.getBlock() instanceof CrossCollisionBlock && self.getBlock() instanceof CrossCollisionBlock
                || other.getBlock() instanceof WallBlock && self.getBlock() instanceof WallBlock;
        return sameFamily || !(other.getBlock() instanceof LeavesBlock)
                && other.isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    // ---------------------------------------------------------------- Bäume

    void blob(double x, double y, double z, double rx, double ry, BlockState leaf, RandomSource random) {
        for (int dx = (int) -Math.ceil(rx); dx <= Math.ceil(rx); dx++) {
            for (int dy = (int) -Math.ceil(ry); dy <= Math.ceil(ry); dy++) {
                for (int dz = (int) -Math.ceil(rx); dz <= Math.ceil(rx); dz++) {
                    double d = (dx * dx + dz * dz) / (rx * rx) + dy * dy / (ry * ry);
                    if (d < 0.8 || d < 1.1 && random.nextFloat() < 0.6f) {
                        soft((int) x + dx, (int) y + dy, (int) z + dz, leaf);
                    }
                }
            }
        }
    }

    void tree(int x, int y, int z, int height, Block log, Block leaf, RandomSource random) {
        fill(x, y + 1, z, x, y + height, z, log);
        blob(x, y + height, z, 2.4, 2.2, leaves(leaf), random);
    }

    void pine(int x, int y, int z, int height, RandomSource random) {
        fill(x, y + 1, z, x, y + height, z, Blocks.SPRUCE_LOG);
        BlockState leaf = leaves(Blocks.SPRUCE_LEAVES);
        soft(x, y + height + 1, z, leaf);
        for (int i = 0; i < height - 1; i++) {
            int width = i % 2 == 0 ? Math.min(3, 1 + i / 3) : Math.min(2, i / 3);
            int py = y + height - i;
            for (int dx = -width; dx <= width; dx++) {
                for (int dz = -width; dz <= width; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) <= width + (width > 1 ? 1 : 0)) {
                        soft(x + dx, py, z + dz, leaf);
                    }
                }
            }
        }
        for (long key : blocks.keySet().toLongArray()) {
            int kx = BlockPos.getX(key);
            int kz = BlockPos.getZ(key);
            int ky = BlockPos.getY(key);
            if (Math.abs(kx - x) <= 3 && Math.abs(kz - z) <= 3 && ky > y && blocks.get(key).is(Blocks.SPRUCE_LEAVES)) {
                soft(kx, ky + 1, kz, Blocks.SNOW.defaultBlockState());
            }
        }
    }

    void cherry(int x, int y, int z, int height, RandomSource random) {
        fill(x, y + 1, z, x, y + height, z, Blocks.CHERRY_LOG);
        BlockState leaf = leaves(Blocks.CHERRY_LEAVES);
        Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        for (Direction dir : new Direction[] {side, side.getOpposite()}) {
            int bx = x + dir.getStepX();
            int bz = z + dir.getStepZ();
            set(bx, y + height - 1, bz, log(Blocks.CHERRY_LOG, dir.getAxis()));
            set(bx + dir.getStepX(), y + height, bz + dir.getStepZ(), Blocks.CHERRY_LOG);
            blob(bx + dir.getStepX(), y + height + 1, bz + dir.getStepZ(), 2.6, 1.7, leaf, random);
        }
        blob(x, y + height + 2, z, 2.8, 1.7, leaf, random);
    }
}
