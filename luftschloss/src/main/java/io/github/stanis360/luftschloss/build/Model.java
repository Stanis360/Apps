package io.github.stanis360.luftschloss.build;

import io.github.stanis360.luftschloss.plan.Lamp;
import io.github.stanis360.luftschloss.plan.Carving;
import io.github.stanis360.luftschloss.plan.Plan;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Fertiges Gebäude. Der Ursprung ist die Mitte auf Höhe des Sockels, die Vorderseite zeigt nach Süden. */
public final class Model {
    public record Cell(BlockPos pos, BlockState state) {}

    /** Freier Stellplatz: untere Ecke in der Luft über dem Boden, Breite, Tiefe und freie Höhe. */
    public record Pad(BlockPos pos, int width, int depth, int height) {}

    private static final List<Block> LEAVES = List.of(Blocks.OAK_LEAVES, Blocks.BIRCH_LEAVES, Blocks.SPRUCE_LEAVES, Blocks.JUNGLE_LEAVES, Blocks.ACACIA_LEAVES,
            Blocks.DARK_OAK_LEAVES, Blocks.CHERRY_LEAVES, Blocks.MANGROVE_LEAVES, Blocks.AZALEA_LEAVES, Blocks.FLOWERING_AZALEA_LEAVES);
    private static final int CACHE_SIZE = 12;
    private static final Map<Plan, Model> CACHE = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Plan, Model> eldest) {
            return size() > CACHE_SIZE;
        }
    };

    public final Long2ObjectMap<BlockState> blocks;
    public final BlockPos min;
    public final BlockPos max;
    /** Anzahl ohne Luft. */
    public final int solid;
    /** Nur bei Reinraum-Fabriken gefüllt. */
    public final List<Pad> pads;
    /** Luftzellen der Kabelkanäle, über jeder liegt ein Gitter. */
    public final List<BlockPos> cables;
    private List<Cell> order;
    private Map<Item, Integer> materials;

    Model(Long2ObjectMap<BlockState> blocks, List<Pad> pads, List<BlockPos> cables) {
        this.pads = List.copyOf(pads);
        this.cables = List.copyOf(cables);
        this.blocks = blocks;
        BlockPos.MutableBlockPos low = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos high = new BlockPos.MutableBlockPos();
        int count = 0;
        for (Long2ObjectMap.Entry<BlockState> entry : blocks.long2ObjectEntrySet()) {
            if (entry.getValue().isAir()) {
                continue;
            }
            count++;
            int x = BlockPos.getX(entry.getLongKey());
            int y = BlockPos.getY(entry.getLongKey());
            int z = BlockPos.getZ(entry.getLongKey());
            low.set(Math.min(low.getX(), x), Math.min(low.getY(), y), Math.min(low.getZ(), z));
            high.set(Math.max(high.getX(), x), Math.max(high.getY(), y), Math.max(high.getZ(), z));
        }
        min = low.immutable();
        max = high.immutable();
        solid = count;
    }

    public static Model of(Plan plan) {
        synchronized (CACHE) {
            Model cached = CACHE.get(plan);
            if (cached == null) {
                cached = Generator.build(plan);
                CACHE.put(plan, cached);
            }
            return cached;
        }
    }

    /** Baureihenfolge: erst feste Blöcke von unten, dann alles, was Halt braucht, zuletzt Flüssigkeiten. */
    public synchronized List<Cell> buildOrder() {
        if (order == null) {
            List<Cell> cells = new ArrayList<>(blocks.size());
            blocks.long2ObjectEntrySet().forEach(e -> cells.add(new Cell(BlockPos.of(e.getLongKey()), e.getValue())));
            cells.sort(Comparator.<Cell>comparingInt(c -> phase(c.state)).thenComparingInt(c -> c.pos.getY())
                    .thenComparingInt(c -> c.pos.getX() * c.pos.getX() + c.pos.getZ() * c.pos.getZ()).thenComparingLong(c -> c.pos.asLong()));
            order = List.copyOf(cells);
        }
        return order;
    }

    /** Erst beim ersten Bauen gelesen, dann sind die Blöcke aller Mods da. */
    private static final class Lights {
        static final List<Block> ALL = Arrays.stream(Lamp.values()).filter(Lamp::exists)
                .flatMap(lamp -> IntStream.range(lamp.colored ? 0 : Plan.NO_ACCENT, lamp.colored ? 16 : 0).mapToObj(lamp::state))
                .map(BlockState::getBlock).distinct().toList();
    }

    /** Gemeißelter Beton kostet gewöhnlichen Beton der gleichen Farbe, das Meißeln übernimmt die Baustelle. Schon gemeißelter zählt genauso. */
    public static List<Block> carved(BlockState state) {
        Block plain = Carving.plain(state.getBlock());
        return plain == null ? List.of() : Carving.carved(plain);
    }

    /** Womit ein Block bezahlt wird, wenn Material verlangt ist. Luft heißt kostenlos. */
    public static Item material(BlockState state) {
        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER
                || state.hasProperty(BlockStateProperties.BED_PART) && state.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD) {
            return Items.AIR;
        }
        if (state.is(Blocks.FARMLAND) || state.is(Blocks.DIRT_PATH)) {
            return Items.DIRT;
        }
        if (state.getBlock() instanceof FlowerPotBlock) {
            return Items.FLOWER_POT;
        }
        Block plain = Carving.plain(state.getBlock());
        if (plain != null) {
            return plain.asItem();
        }
        return state.is(Blocks.WATER_CAULDRON) ? Items.CAULDRON : state.getBlock().asItem();
    }

    /** Was statt des gewünschten Blocks genommen wird, wenn er fehlt. */
    public static List<Block> substitutes(BlockState state) {
        Block block = state.getBlock();
        List<Block> lights = Lights.ALL;
        if (lights.contains(block)) {
            return lights;
        }
        if (block instanceof LeavesBlock) {
            return LEAVES;
        }
        return block == Blocks.GRASS_BLOCK ? List.of(Blocks.DIRT) : List.of();
    }

    /** Gebrauchte Blöcke, die häufigsten zuerst. */
    public synchronized Map<Item, Integer> materials() {
        if (materials == null) {
            Map<Item, Integer> counted = new LinkedHashMap<>();
            blocks.values().forEach(state -> {
                Item item = material(state);
                if (item != Items.AIR) {
                    counted.merge(item, 1, Integer::sum);
                }
            });
            Map<Item, Integer> sorted = new LinkedHashMap<>();
            counted.entrySet().stream().sorted(Map.Entry.<Item, Integer>comparingByValue().reversed()
                    .thenComparing(e -> e.getKey().getDescriptionId())).forEach(e -> sorted.put(e.getKey(), e.getValue()));
            materials = sorted;
        }
        return materials;
    }

    private static int phase(BlockState state) {
        if (state.isAir()) {
            return 0;
        }
        if (state.getBlock() instanceof LiquidBlock) {
            return 3;
        }
        return state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) ? 1 : 2;
    }

    @SuppressWarnings("deprecation")
    public static BlockState turn(BlockState state, Rotation rotation) {
        return state.rotate(rotation);
    }
}
