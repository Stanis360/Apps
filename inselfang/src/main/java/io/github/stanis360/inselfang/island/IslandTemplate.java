package io.github.stanis360.inselfang.island;

import io.github.stanis360.inselfang.ModContent;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.EmptyBlockGetter;

/** Fertiger Bauplan einer Insel. Der Ursprung ist die Mitte auf Höhe des Rasens, alle Stellen sind relativ dazu. */
public final class IslandTemplate {
    public record Cell(BlockPos pos, BlockState state) {}

    /** {@code big} entscheidet über die Beute. */
    public record Chest(BlockPos pos, boolean big) {}

    public record Spawn(EntityType<?> type, BlockPos pos, boolean guard) {}

    /** {@code landmark} zählt für das Logbuch, das Wahrzeichen der größten Inseln steht dort nicht. */
    public record Site(int landmark, BlockPos pos) {
        public static final int NO_LANDMARK = -1;
    }

    private record Key(IslandKind kind, int size, long seed, int heartSlot, Direction front) {}

    private static final int CACHE_SIZE = 48;
    private static final Map<Key, IslandTemplate> CACHE = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, IslandTemplate> eldest) {
            return size() > CACHE_SIZE;
        }
    };

    public final Long2ObjectMap<BlockState> blocks;
    public final List<Chest> chests;
    public final List<Spawn> spawns;
    public final List<Site> sites;
    public final BlockPos heart;
    public final BlockPos anchor;
    public final int minY;
    public final int maxY;
    private List<Cell> order;
    private Map<Item, Long> materials;

    IslandTemplate(Long2ObjectMap<BlockState> blocks, List<Chest> chests, List<Spawn> spawns, List<Site> sites, BlockPos heart, BlockPos anchor) {
        this.blocks = blocks;
        this.chests = chests;
        this.spawns = spawns;
        this.sites = sites;
        this.heart = heart;
        this.anchor = anchor;
        int low = 0;
        int high = 0;
        for (long key : blocks.keySet()) {
            low = Math.min(low, BlockPos.getY(key));
            high = Math.max(high, BlockPos.getY(key));
        }
        minY = low;
        maxY = high;
    }

    /** {@code front} ist die Seite, die zur Winde zeigt. */
    public static IslandTemplate of(Island island, int heartSlot, Direction front) {
        Key key = new Key(island.kind(), island.size(), island.seed(), heartSlot, front);
        synchronized (CACHE) {
            IslandTemplate cached = CACHE.get(key);
            if (cached == null) {
                Rotation rotation = switch (front) {
                    case EAST -> Rotation.CLOCKWISE_90;
                    case SOUTH -> Rotation.CLOCKWISE_180;
                    case WEST -> Rotation.COUNTERCLOCKWISE_90;
                    default -> Rotation.NONE;
                };
                cached = IslandBuilder.build(island, heartSlot).rotated(rotation);
                CACHE.put(key, cached);
            }
            return cached;
        }
    }

    private IslandTemplate rotated(Rotation rotation) {
        if (rotation == Rotation.NONE) {
            return this;
        }
        Long2ObjectMap<BlockState> turned = new Long2ObjectOpenHashMap<>(blocks.size());
        blocks.long2ObjectEntrySet().forEach(e -> turned.put(BlockPos.of(e.getLongKey()).rotate(rotation).asLong(), turn(e.getValue(), rotation)));
        return new IslandTemplate(turned,
                chests.stream().map(c -> new Chest(c.pos.rotate(rotation), c.big)).toList(),
                spawns.stream().map(s -> new Spawn(s.type, s.pos.rotate(rotation), s.guard)).toList(),
                sites.stream().map(s -> new Site(s.landmark, s.pos.rotate(rotation))).toList(),
                heart.rotate(rotation), anchor.rotate(rotation));
    }

    @SuppressWarnings("deprecation")
    private static BlockState turn(BlockState state, Rotation rotation) {
        return state.rotate(rotation);
    }

    /** Baureihenfolge: erst feste Blöcke von unten, dann alles, was Halt braucht, zuletzt Flüssigkeiten. */
    public synchronized List<Cell> buildOrder() {
        if (order == null) {
            List<Cell> cells = new ArrayList<>(blocks.size());
            blocks.long2ObjectEntrySet().forEach(e -> cells.add(new Cell(BlockPos.of(e.getLongKey()), e.getValue())));
            cells.sort(Comparator.<Cell>comparingInt(c -> phase(c.state)).thenComparingInt(c -> c.pos.getY())
                    .thenComparingInt(c -> c.pos.distManhattan(anchor)));
            order = cells;
        }
        return order;
    }

    /** Anzahl der Fundorte einer Größe. */
    public static int slots(int size) {
        return IslandBuilder.slotCount(size);
    }

    /** Was ein Block beim Zerlegen ergibt. Luft, wenn nichts übrig bleibt. */
    public static Item material(BlockState state) {
        if (state.is(ModContent.HEART.get()) || state.is(ModContent.ANCHOR.get()) || state.is(Blocks.BARREL)
                || state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER
                || state.hasProperty(BlockStateProperties.BED_PART) && state.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD) {
            return Items.AIR;
        }
        return state.getBlock().asItem();
    }

    /** Alle Blöcke der Insel nach Sorte gezählt. */
    public synchronized Map<Item, Long> materials() {
        if (materials == null) {
            Map<Item, Long> counted = new LinkedHashMap<>();
            blocks.values().forEach(state -> {
                Item item = material(state);
                if (item != Items.AIR) {
                    counted.merge(item, 1L, Long::sum);
                }
            });
            materials = counted;
        }
        return materials;
    }

    private static int phase(BlockState state) {
        if (state.getBlock() instanceof LiquidBlock) {
            return 2;
        }
        return state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) ? 0 : 1;
    }
}
