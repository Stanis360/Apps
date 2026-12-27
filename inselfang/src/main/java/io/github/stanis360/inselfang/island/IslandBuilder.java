package io.github.stanis360.inselfang.island;

import io.github.stanis360.inselfang.ModContent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.AzaleaBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DeadBushBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.FungusBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.RootsBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Baut Inseln aus Art, Größe und Startzahl. Gelände und Pflanzen hängen nur von der Stelle ab, nicht von der Größe.
 * Darum passt eine gewachsene Insel nahtlos um die alte herum.
 */
final class IslandBuilder {
    /** Fundorte: Abstand, Winkel, Platz und ab welcher Größe. Die Plätze überschneiden sich nicht, und vorn beim Anker bleibt frei. */
    private static final double[][] SLOTS = {{0, 0, 3.6, 1}, {8.2, 76, 3.6, 3}, {9.2, 276, 5, 4}, {13.2, 9, 4.6, 5}, {18, 311, 5, 6}, {17.5, 130, 5, 6}};
    /** Hier steht auf der größten Insel das Wahrzeichen aus {@link Wonders}. */
    private static final int WONDER = 4;
    private static final int OCEAN_FLOOR = -6;

    private record Slot(int x, int y, int z, double radius, int landmark) {}

    private final Island island;
    private final IslandKind kind;
    private final int radius;
    private final Canvas c = new Canvas();
    private final List<Slot> slots = new ArrayList<>();
    private final List<IslandTemplate.Spawn> spawns = new ArrayList<>();

    private IslandBuilder(Island island) {
        this.island = island;
        kind = island.kind();
        radius = island.radius();
    }

    /** Anzahl der Fundorte, damit das Herz schon beim Fang einen festen Platz bekommt. */
    static int slotCount(int size) {
        int count = 0;
        for (double[] slot : SLOTS) {
            count += slot[3] <= size ? 1 : 0;
        }
        return count;
    }

    static IslandTemplate build(Island island, int heartSlot) {
        return new IslandBuilder(island).run(heartSlot);
    }

    private IslandTemplate run(int heartSlot) {
        RandomSource random = RandomSource.create(island.seed());
        for (int i = 0; i < SLOTS.length; i++) {
            double[] s = SLOTS[i];
            // Auch Plätze, die noch nicht dran sind, verbrauchen Zufall. Sonst ändern sich beim Wachsen die alten.
            int small = random.nextInt(2);
            boolean big = i == 2;
            double angle = Math.toRadians(s[1]);
            int x = (int) Math.round(Math.sin(angle) * s[0]);
            int z = (int) Math.round(Math.cos(angle) * s[0]);
            if (s[3] <= island.size()) {
                int y = kind == IslandKind.OCEAN ? OCEAN_FLOOR : (int) Math.round(hills(x, z));
                slots.add(new Slot(x, y, z, s[2], i == WONDER ? IslandTemplate.Site.NO_LANDMARK : big ? 2 : i % 2 == 1 && i < 4 ? 1 - slots.getFirst().landmark : small));
            }
        }
        terrain();
        for (int i = 0; i < slots.size(); i++) {
            Slot slot = slots.get(i);
            RandomSource detail = RandomSource.create(island.seed() * 31 + i);
            c.heartHere = i == Math.min(heartSlot, slots.size() - 1);
            c.bigLandmark = i == WONDER || kind.landmarks.get(slot.landmark).big();
            if (i == WONDER) {
                Wonders.build(kind, c, slot.x, slot.y, slot.z, detail);
            } else {
                kind.landmarks.get(slot.landmark).builder().build(c, slot.x, slot.y, slot.z, detail);
            }
            if (i == 0 && heartSlot == 0) {
                extraChest();
            }
        }
        plants();
        satellites();
        BlockPos anchor = anchor();
        seal();
        while (settle()) { }
        c.connect();
        animals();
        return new IslandTemplate(c.blocks, List.copyOf(c.chests), List.copyOf(spawns),
                slots.stream().map(s -> new IslandTemplate.Site(s.landmark, new BlockPos(s.x, s.y, s.z))).toList(), c.heart, anchor);
    }

    /** Liegt das Herz gleich in der Mitte, steht ein Fass daneben. So hat auch die kleinste Insel Beute. */
    private void extraChest() {
        BlockPos best = null;
        for (BlockPos pos : BlockPos.betweenClosed(c.heart.offset(-4, -3, -4), c.heart.offset(4, 1, 4))) {
            BlockState there = c.get(pos.getX(), pos.getY(), pos.getZ());
            boolean free = (there.isAir() || there.is(Blocks.WATER)) && !c.get(pos.getX(), pos.getY() + 1, pos.getZ()).canOcclude();
            double distance = pos.distSqr(c.heart);
            if (free && distance >= 4 && c.get(pos.getX(), pos.getY() - 1, pos.getZ()).canOcclude() && (best == null || distance < best.distSqr(c.heart))) {
                best = pos.immutable();
            }
        }
        if (best != null) {
            c.chest(best.getX(), best.getY(), best.getZ());
        }
    }

    /** Dichtet Teiche ab, die bis an den Rand reichen. */
    private void seal() {
        for (long key : c.blocks.keySet().toLongArray()) {
            if (c.blocks.get(key).getFluidState().isEmpty()) {
                continue;
            }
            for (Direction direction : Direction.values()) {
                BlockPos pos = BlockPos.of(key).relative(direction);
                if (direction != Direction.UP && c.empty(pos.getX(), pos.getY(), pos.getZ())) {
                    c.set(pos.getX(), pos.getY(), pos.getZ(), kind == IslandKind.OCEAN ? Blocks.SANDSTONE.defaultBlockState()
                            : soil(pos.getX(), pos.getY(), pos.getZ(), c.empty(pos.getX(), pos.getY() + 1, pos.getZ()) && direction != Direction.DOWN ? 0 : 1, 6, 0.5));
                }
            }
        }
    }

    /** Räumt weg, was im Spiel bei der ersten Berührung abfallen würde. Meldet, ob sich etwas geändert hat. */
    private boolean settle() {
        boolean changed = false;
        for (long key : c.blocks.keySet().toLongArray()) {
            BlockState state = c.blocks.get(key);
            int x = BlockPos.getX(key);
            int y = BlockPos.getY(key);
            int z = BlockPos.getZ(key);
            if (state == null) {
                continue;
            }
            BlockState below = c.get(x, y - 1, z);
            BlockState above = c.get(x, y + 1, z);
            if (state.is(Blocks.FARMLAND) || state.is(Blocks.DIRT_PATH)) {
                if (above.isSolid()) {
                    c.set(x, y, z, Blocks.DIRT);
                    changed = true;
                }
                continue;
            }
            if (state.getBlock() instanceof LanternBlock && state.getValue(LanternBlock.HANGING) && above.getBlock() instanceof SlabBlock
                    && above.getValue(SlabBlock.TYPE) == SlabType.TOP) {
                c.set(x, y + 1, z, above.setValue(SlabBlock.TYPE, SlabType.DOUBLE));
                continue;
            }
            if (!holds(state, below, above, x, y, z)) {
                c.set(x, y, z, Canvas.AIR);
                changed = true;
            }
        }
        return changed;
    }

    private boolean holds(BlockState state, BlockState below, BlockState above, int x, int y, int z) {
        Block block = state.getBlock();
        if (block instanceof LanternBlock) {
            return state.getValue(LanternBlock.HANGING) ? !above.isAir() : !below.isAir() && !below.is(Blocks.SCULK_VEIN);
        }
        if (block instanceof SnowLayerBlock) {
            return below.canOcclude() && !below.is(BlockTags.SNOW_LAYER_CANNOT_SURVIVE_ON) && !(below.getBlock() instanceof StairBlock)
                    || below.getBlock() instanceof LeavesBlock;
        }
        if (state.is(Blocks.CACTUS)) {
            return below.is(Blocks.CACTUS) || below.is(BlockTags.SAND);
        }
        if (block instanceof FungusBlock) {
            return below.is(BlockTags.NYLIUM);
        }
        if (state.is(Blocks.BAMBOO)) {
            return below.is(Blocks.BAMBOO) || below.is(BlockTags.BAMBOO_PLANTABLE_ON);
        }
        if (block instanceof VineBlock) {
            BlockState up = above.getBlock() instanceof VineBlock ? above : Canvas.AIR;
            return Direction.Plane.HORIZONTAL.stream().filter(d -> state.getValue(VineBlock.getPropertyForFace(d))).allMatch(d -> {
                BlockState wall = c.get(x + d.getStepX(), y, z + d.getStepZ());
                return wall.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) || !up.isAir() && up.getValue(VineBlock.getPropertyForFace(d));
            });
        }
        boolean upper = state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER;
        if (block instanceof DoublePlantBlock && upper) {
            return below.is(block);
        }
        boolean plant = block instanceof TallGrassBlock || block instanceof FlowerBlock || block instanceof DoublePlantBlock || block instanceof PinkPetalsBlock
                || block instanceof RootsBlock || block instanceof AzaleaBlock || block instanceof DeadBushBlock;
        if (!plant || !state.getFluidState().isEmpty()) {
            return true;
        }
        return below.is(BlockTags.DIRT) || below.is(Blocks.FARMLAND)
                || block instanceof RootsBlock && (below.is(BlockTags.NYLIUM) || below.is(Blocks.SOUL_SOIL))
                || block instanceof AzaleaBlock && below.is(Blocks.CLAY)
                || block instanceof DeadBushBlock && below.is(BlockTags.DEAD_BUSH_MAY_PLACE_ON);
    }

    // ---------------------------------------------------------------- Zufall je Stelle

    private float dice(int x, int z, int salt) {
        long h = island.seed() * 0x9E3779B97F4A7C15L ^ x * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L ^ salt * 0x27D4EB2F165667C5L;
        h ^= h >>> 32;
        h *= 0xD6E8FEB86659FD93L;
        h ^= h >>> 32;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    private double noise(double x, double z, int salt) {
        int ix = Mth.floor(x);
        int iz = Mth.floor(z);
        double fx = Mth.smoothstep(x - ix);
        double fz = Mth.smoothstep(z - iz);
        return Mth.lerp2(fx, fz, dice(ix, iz, salt), dice(ix + 1, iz, salt), dice(ix, iz + 1, salt), dice(ix + 1, iz + 1, salt));
    }

    private double hills(double x, double z) {
        double strength = switch (kind) {
            case SNOW, JUNGLE, CAVE -> 4;
            case MESA, NETHER -> 3;
            case VILLAGE, OCEAN, END -> 1;
            default -> 2.4;
        };
        return noise(x / 7.5 + 100, z / 7.5 + 100, 1) * strength;
    }

    /** 0 am Rand, 1 in der Mitte, negativ außerhalb. */
    private double inside(int x, int z) {
        double angle = Math.atan2(z, x);
        double wobble = noise(Math.cos(angle) * 2.2 + 50, Math.sin(angle) * 2.2 + 50, 2) * 0.36 + noise(x / 2.6 + 30, z / 2.6 + 30, 3) * 0.12;
        return 1 - Math.sqrt(x * x + z * z) / (radius * (0.82 + wobble));
    }

    private boolean reserved(int x, int z, double extra) {
        for (Slot slot : slots) {
            if (Math.hypot(x - slot.x, z - slot.z) <= slot.radius + extra) {
                return true;
            }
        }
        return false;
    }

    /** Die Türen der Fundorte zeigen zur Winde, davor steht kein Baum. */
    private boolean entrance(int x, int z) {
        for (Slot slot : slots) {
            if (Math.abs(x - slot.x) <= 3 && z < slot.z && z > slot.z - slot.radius - 5) {
                return true;
            }
        }
        return false;
    }

    /** Höhe des Bodens. Rund um Fundorte wird das Gelände eben. */
    private int ground(int x, int z, double inside) {
        double y = hills(x, z) * Math.min(1, inside * 3.5);
        for (Slot slot : slots) {
            double d = Math.hypot(x - slot.x, z - slot.z) - slot.radius;
            if (d < 2.5 && kind != IslandKind.OCEAN) {
                y = Mth.lerp(Mth.clamp(d / 2.5, 0, 1), slot.y, y);
            }
        }
        return (int) Math.round(y);
    }

    // ---------------------------------------------------------------- Gelände

    private void terrain() {
        int reach = (int) (radius * 1.3) + 1;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double inside = inside(x, z);
                boolean landmark = reserved(x, z, 0);
                if (inside <= 0 && !(landmark && inside > -0.35)) {
                    continue;
                }
                double in = Math.max(inside, 0.04);
                int top = ground(x, z, in);
                int depth = depth(x, z, in);
                if (kind == IslandKind.OCEAN) {
                    ocean(x, z, in, depth);
                    continue;
                }
                for (int y = top; y >= top - depth; y--) {
                    c.set(x, y, z, soil(x, y, z, top - y, depth, in));
                }
                underside(x, top - depth - 1, z);
            }
        }
    }

    /** Der Fels läuft nach außen dünn aus und hängt in mehreren Zapfen tief herab. */
    private int depth(int x, int z, double in) {
        double jag = noise(x / 2.2 + 70, z / 2.2 + 70, 4);
        double spires = noise(x / 5.5 + 170, z / 5.5 + 170, 21);
        return (int) Math.round(Math.pow(in, 0.95) * radius * (0.55 + jag * 0.4 + spires * spires * 1.1) + 1 + dice(x, z, 5) * 1.6);
    }

    private void ocean(int x, int z, double in, int depth) {
        // Am Rand steht ein Wall. Nur Fundorte dürfen ihn unterbrechen, dort dichtet seal() ab.
        boolean rim = in < Math.max(0.16, 1.9 / radius) && !reserved(x, z, 0);
        int floor = rim ? 0 : Math.max(OCEAN_FLOOR, (int) Math.round(-1.5 - (in - 0.16) * radius * 1.1));
        for (Slot slot : slots) {
            if (Math.hypot(x - slot.x, z - slot.z) <= slot.radius) {
                floor = OCEAN_FLOOR;
            }
        }
        int bottom = Math.min(floor - 2, -depth - 1);
        if (!rim) {
            // Nachbarn können tiefer liegen, der Boden muss trotzdem dicht sein.
            bottom = Math.min(bottom, OCEAN_FLOOR - 2);
        } else {
            bottom = Math.min(bottom, -4);
        }
        for (int y = floor; y >= bottom; y--) {
            int d = floor - y;
            c.set(x, y, z, d == 0 ? pick(x, z, 6, Blocks.SAND, Blocks.SAND, Blocks.SAND, rim ? Blocks.SAND : Blocks.GRAVEL)
                    : d < 2 ? Blocks.SANDSTONE.defaultBlockState()
                    : y > -depth * 0.6 ? pick(x, y * 31 + z, 7, Blocks.PRISMARINE, Blocks.STONE, Blocks.STONE) : pick(x, y * 31 + z, 7, Blocks.STONE, Blocks.DEEPSLATE, Blocks.DARK_PRISMARINE));
        }
        for (int y = floor + 1; y < 0; y++) {
            c.set(x, y, z, Blocks.WATER);
        }
        underside(x, bottom - 1, z);
    }

    private BlockState pick(int x, int z, int salt, Block... options) {
        return options[(int) (dice(x, z, salt) * options.length)].defaultBlockState();
    }

    private BlockState soil(int x, int y, int z, int depth, int total, double in) {
        int mix = z + y * 131;
        double ore = dice(x, mix, 8);
        return switch (kind) {
            case MEADOW, VILLAGE -> depth == 0 ? Blocks.GRASS_BLOCK.defaultBlockState() : depth < 3 ? Blocks.DIRT.defaultBlockState()
                    : ore < 0.03 ? Blocks.COAL_ORE.defaultBlockState() : ore < 0.05 ? Blocks.COPPER_ORE.defaultBlockState()
                    : pick(x, mix, 9, Blocks.STONE, Blocks.STONE, Blocks.STONE, Blocks.ANDESITE, Blocks.COBBLESTONE);
            case DESERT -> depth < 2 && total >= 3 ? Blocks.SAND.defaultBlockState() : depth < total * 0.55 || total < 3 ? Blocks.SANDSTONE.defaultBlockState()
                    : ore < 0.015 ? Blocks.GOLD_ORE.defaultBlockState() : pick(x, mix, 9, Blocks.SANDSTONE, Blocks.STONE, Blocks.STONE, Blocks.GRANITE);
            case SNOW -> depth == 0 ? Blocks.SNOW_BLOCK.defaultBlockState() : depth < 3 ? pick(x, mix, 9, Blocks.SNOW_BLOCK, Blocks.DIRT)
                    : ore < 0.04 ? Blocks.LAPIS_ORE.defaultBlockState() : pick(x, mix, 9, Blocks.STONE, Blocks.STONE, Blocks.PACKED_ICE, Blocks.DIORITE);
            case JUNGLE -> depth == 0 ? noise(x / 4.0, z / 4.0, 10) > 0.68 ? Blocks.PODZOL.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState()
                    : depth < 3 ? pick(x, mix, 9, Blocks.DIRT, Blocks.ROOTED_DIRT, Blocks.MUD) : pick(x, mix, 9, Blocks.STONE, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE, Blocks.STONE);
            case MUSHROOM -> depth == 0 ? Blocks.MYCELIUM.defaultBlockState() : depth < 3 ? Blocks.DIRT.defaultBlockState()
                    : ore < 0.03 ? Blocks.REDSTONE_ORE.defaultBlockState() : pick(x, mix, 9, Blocks.STONE, Blocks.STONE, Blocks.GRANITE, Blocks.TUFF);
            case CHERRY -> depth == 0 ? Blocks.GRASS_BLOCK.defaultBlockState() : depth < 3 ? Blocks.DIRT.defaultBlockState()
                    : ore < 0.008 ? Blocks.EMERALD_ORE.defaultBlockState() : pick(x, mix, 9, Blocks.STONE, Blocks.STONE, Blocks.CALCITE, Blocks.DIORITE);
            case CAVE -> depth == 0 ? Blocks.MOSS_BLOCK.defaultBlockState() : depth < 2 ? pick(x, mix, 9, Blocks.CLAY, Blocks.MOSS_BLOCK)
                    : ore < 0.05 ? Blocks.AMETHYST_BLOCK.defaultBlockState() : pick(x, mix, 9, Blocks.DRIPSTONE_BLOCK, Blocks.TUFF, Blocks.DEEPSLATE, Blocks.CALCITE);
            case NETHER -> {
                boolean warped = noise(x / 9.0 + 20, z / 9.0 + 20, 11) > 0.56;
                yield depth == 0 ? (noise(x / 3.0, z / 3.0, 12) > 0.78 ? Blocks.SOUL_SAND : warped ? Blocks.WARPED_NYLIUM : Blocks.CRIMSON_NYLIUM).defaultBlockState()
                        : ore < 0.05 ? Blocks.NETHER_QUARTZ_ORE.defaultBlockState() : ore < 0.07 ? Blocks.NETHER_GOLD_ORE.defaultBlockState()
                        : depth > total * 0.6 ? pick(x, mix, 9, Blocks.BLACKSTONE, Blocks.NETHERRACK, Blocks.BASALT, Blocks.MAGMA_BLOCK) : Blocks.NETHERRACK.defaultBlockState();
            }
            case MESA -> depth == 0 ? total >= 3 ? Blocks.RED_SAND.defaultBlockState() : Blocks.RED_SANDSTONE.defaultBlockState()
                    : ore < 0.015 ? Blocks.GOLD_ORE.defaultBlockState() : band(y);
            case END -> dice(x, mix, 9) < 0.015 && depth > 2 ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.END_STONE.defaultBlockState();
            case DEEP -> depth == 0 && noise(x / 3.5, z / 3.5, 12) > 0.45 ? Blocks.SCULK.defaultBlockState()
                    : ore < 0.002 ? Blocks.DEEPSLATE_DIAMOND_ORE.defaultBlockState() : ore < 0.03 ? Blocks.DEEPSLATE_REDSTONE_ORE.defaultBlockState()
                    : pick(x, mix, 9, Blocks.DEEPSLATE, Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE, Blocks.TUFF);
            case SKY -> depth == 0 ? ModContent.SKY_GRASS.get().defaultBlockState()
                    : depth > total * 0.55 || in < 0.12 ? ModContent.CLOUD.get().defaultBlockState()
                    : ore < 0.05 ? ModContent.SKY_CRYSTAL.get().defaultBlockState() : pick(x, mix, 9, Blocks.CALCITE, Blocks.DIORITE, Blocks.CALCITE);
            case OCEAN -> Blocks.STONE.defaultBlockState();
        };
    }

    static BlockState band(int y) {
        return (switch (Math.floorMod(y, 9)) {
            case 0, 5 -> Blocks.ORANGE_TERRACOTTA;
            case 1 -> Blocks.YELLOW_TERRACOTTA;
            case 3 -> Blocks.WHITE_TERRACOTTA;
            case 4, 8 -> Blocks.RED_TERRACOTTA;
            case 6 -> Blocks.BROWN_TERRACOTTA;
            default -> Blocks.TERRACOTTA;
        }).defaultBlockState();
    }

    /** Was von unten herabhängt. */
    private void underside(int x, int y, int z) {
        float roll = dice(x, z, 13);
        // Ohne Licht wäre die Unterseite großer Inseln schwarz.
        if (roll > (y < -12 ? 0.6 : 0.9) && y < -4) {
            switch (kind) {
                case END -> c.soft(x, y, z, Blocks.END_ROD.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN));
                case MUSHROOM -> c.soft(x, y, z, Blocks.SHROOMLIGHT.defaultBlockState());
                case JUNGLE, CAVE, NETHER, OCEAN -> { }
                default -> c.soft(x, y, z, Blocks.GLOW_LICHEN.defaultBlockState().setValue(BlockStateProperties.UP, true));
            }
        }
        switch (kind) {
            case MEADOW, CHERRY, VILLAGE -> {
                if (roll < 0.05 && c.get(x, y + 1, z).is(Blocks.DIRT)) {
                    c.soft(x, y, z, Blocks.HANGING_ROOTS.defaultBlockState());
                }
            }
            case SNOW -> {
                if (roll < 0.1) {
                    c.soft(x, y, z, Blocks.PACKED_ICE.defaultBlockState());
                    if (roll < 0.05) {
                        c.soft(x, y - 1, z, Blocks.PACKED_ICE.defaultBlockState());
                    }
                }
            }
            case JUNGLE, CAVE -> {
                if (roll < 0.13) {
                    int length = 1 + (int) (roll * 60) % 5;
                    for (int i = 0; i < length; i++) {
                        BlockState vine = (i == length - 1 ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT).defaultBlockState()
                                .setValue(BlockStateProperties.BERRIES, (i + (int) (roll * 1000)) % 2 == 0);
                        c.soft(x, y - i, z, vine);
                    }
                } else if (roll < 0.18 && kind == IslandKind.CAVE) {
                    c.soft(x, y, z, Blocks.AMETHYST_BLOCK.defaultBlockState());
                }
            }
            case NETHER -> {
                if (roll < 0.05) {
                    c.soft(x, y, z, Blocks.GLOWSTONE.defaultBlockState());
                    if (roll < 0.03) {
                        c.soft(x, y - 1, z, Blocks.GLOWSTONE.defaultBlockState());
                    }
                } else if (roll < 0.09) {
                    c.soft(x, y, z, Blocks.SHROOMLIGHT.defaultBlockState());
                }
            }
            case OCEAN -> {
                if (roll < 0.05) {
                    c.soft(x, y, z, Blocks.SEA_LANTERN.defaultBlockState());
                }
            }
            case DEEP -> {
                if (roll < 0.06) {
                    c.soft(x, y, z, Blocks.SCULK.defaultBlockState());
                }
            }
            case SKY -> {
                if (roll < 0.12) {
                    c.soft(x, y, z, (roll < 0.04 ? ModContent.SKY_CRYSTAL : ModContent.CLOUD).get().defaultBlockState());
                    if (roll < 0.02) {
                        c.soft(x, y - 1, z, ModContent.SKY_CRYSTAL.get().defaultBlockState());
                    }
                }
            }
            default -> { }
        }
    }

    /** Ab Größe 4 treiben kleine Brocken neben der Insel mit. Zur Winde hin bleibt der Weg frei. */
    private void satellites() {
        for (int i = 0; i < island.size() - 2 && island.size() >= 4; i++) {
            RandomSource random = RandomSource.create(island.seed() * 131 + i);
            double angle = Math.toRadians(65 + (230.0 * i + random.nextInt(60)) / (island.size() - 2));
            double size = 2.2 + random.nextDouble() * (island.size() - 3) * 0.7;
            double far = radius * 1.22 + size + 2 + random.nextDouble() * 3;
            int cx = (int) Math.round(Math.sin(angle) * far);
            int cz = (int) Math.round(-Math.cos(angle) * far);
            int top = random.nextInt(10) - 6;
            for (int x = cx - 6; x <= cx + 6; x++) {
                for (int z = cz - 6; z <= cz + 6; z++) {
                    double in = 1 - Math.hypot(x - cx, z - cz) / (size * (0.8 + noise(x / 1.8 + 200, z / 1.8 + 200, 22) * 0.5));
                    if (in <= 0) {
                        continue;
                    }
                    int depth = (int) Math.round(Math.sqrt(in) * size * 1.7 + dice(x, z, 23) * 2.5 * in);
                    for (int y = top; y >= top - depth; y--) {
                        c.soft(x, y, z, kind == IslandKind.OCEAN ? (y == top && depth > 0 ? Blocks.SAND : y > top - 3 ? Blocks.SANDSTONE : Blocks.PRISMARINE).defaultBlockState()
                                : soil(x, y, z, top - y, depth, 1));
                    }
                    underside(x, top - depth - 1, z);
                }
            }
            for (int x = cx - 3; x <= cx + 3; x++) {
                for (int z = cz - 3; z <= cz + 3; z++) {
                    boolean middle = x == cx && z == cz;
                    if (c.get(x, top, z).canOcclude() && c.empty(x, top + 1, z)) {
                        if (kind != IslandKind.OCEAN) {
                            plant(x, top, z, dice(x, z, 17), middle, 1, RandomSource.create(Mth.getSeed(x, 78, z) ^ island.seed()));
                        } else if (middle) {
                            c.palm(x, top, z, 5, random);
                        }
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- Pflanzen

    private int top(int x, int z) {
        int y = 8;
        while (y > -12 && !c.get(x, y, z).canOcclude()) {
            y--;
        }
        return y;
    }

    private void plants() {
        for (int x = -radius - 4; x <= radius + 4; x++) {
            for (int z = -radius - 4; z <= radius + 4; z++) {
                double in = inside(x, z);
                if (in <= 0.03 || reserved(x, z, 0.3)) {
                    continue;
                }
                int y = kind == IslandKind.OCEAN ? top(x, z) : ground(x, z, Math.max(in, 0.04));
                if (!c.empty(x, y + 1, z) && kind != IslandKind.OCEAN) {
                    continue;
                }
                // Bäume im Raster, damit sie nicht ineinander wachsen.
                int cell = kind == IslandKind.JUNGLE || kind == IslandKind.SNOW ? 5 : kind == IslandKind.CHERRY ? 7 : 6;
                int cx = Math.floorDiv(x, cell);
                int cz = Math.floorDiv(z, cell);
                boolean tree = Math.floorMod(x, cell) == (int) (dice(cx, cz, 14) * (cell - 2)) + 1
                        && Math.floorMod(z, cell) == (int) (dice(cx, cz, 15) * (cell - 2)) + 1
                        && dice(cx, cz, 16) < 0.72 && !reserved(x, z, 2.2) && !entrance(x, z) && in * radius > 1.6 && Math.hypot(x, z + radius) > 4;
                plant(x, y, z, dice(x, z, 17), tree, in, RandomSource.create(Mth.getSeed(x, 77, z) ^ island.seed()));
            }
        }
    }

    private void flower(int x, int y, int z, Block block) {
        c.soft(x, y + 1, z, block.defaultBlockState());
    }

    private void plant(int x, int y, int z, float roll, boolean tree, double in, RandomSource random) {
        switch (kind) {
            case MEADOW -> {
                if (tree) {
                    boolean birch = random.nextBoolean();
                    c.tree(x, y, z, 4 + random.nextInt(2), birch ? Blocks.BIRCH_LOG : Blocks.OAK_LOG, birch ? Blocks.BIRCH_LEAVES : Blocks.OAK_LEAVES, random);
                } else if (roll < 0.32) {
                    flower(x, y, z, Blocks.SHORT_GRASS);
                } else if (roll < 0.42) {
                    flower(x, y, z, List.of(Blocks.DANDELION, Blocks.POPPY, Blocks.CORNFLOWER, Blocks.OXEYE_DAISY, Blocks.AZURE_BLUET).get(random.nextInt(5)));
                } else if (roll < 0.435) {
                    c.tallPlant(x, y + 1, z, Blocks.SUNFLOWER);
                }
            }
            case VILLAGE -> {
                if (tree) {
                    c.tree(x, y, z, 4 + random.nextInt(2), Blocks.OAK_LOG, Blocks.OAK_LEAVES, random);
                } else if (roll < 0.2) {
                    flower(x, y, z, Blocks.SHORT_GRASS);
                } else if (roll < 0.24) {
                    flower(x, y, z, random.nextBoolean() ? Blocks.PUMPKIN : Blocks.HAY_BLOCK);
                } else if (noise(x / 3.0, z / 3.0, 20) > 0.72) {
                    c.set(x, y, z, Blocks.DIRT_PATH);
                }
            }
            case DESERT -> {
                if (tree && random.nextInt(3) > 0) {
                    int height = 2 + random.nextInt(3);
                    if (free(x, y + 1, z)) {
                        c.fill(x, y + 1, z, x, y + height, z, Blocks.CACTUS);
                    }
                } else if (tree) {
                    c.palm(x, y, z, 5 + random.nextInt(2), random);
                } else if (roll < 0.05) {
                    flower(x, y, z, Blocks.DEAD_BUSH);
                }
            }
            case SNOW -> {
                if (tree) {
                    c.pine(x, y, z, 6 + random.nextInt(4), random);
                } else if (roll < 0.35) {
                    flower(x, y, z, Blocks.SNOW);
                } else if (roll < 0.38) {
                    c.set(x, y, z, Blocks.PACKED_ICE);
                }
            }
            case JUNGLE -> {
                if (tree) {
                    int height = 5 + random.nextInt(5);
                    c.tree(x, y, z, height, Blocks.JUNGLE_LOG, Blocks.JUNGLE_LEAVES, random);
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        for (int i = 2; i < height - 1; i++) {
                            if (random.nextInt(3) > 0) {
                                c.soft(x + side.getStepX(), y + i, z + side.getStepZ(), Canvas.vine(side.getOpposite()));
                            }
                        }
                    }
                } else if (roll < 0.25) {
                    flower(x, y, z, random.nextBoolean() ? Blocks.FERN : Blocks.SHORT_GRASS);
                } else if (roll < 0.3) {
                    c.tallPlant(x, y + 1, z, Blocks.LARGE_FERN);
                } else if (roll < 0.33) {
                    flower(x, y, z, Blocks.MELON);
                } else if (roll < 0.38) {
                    int height = 4 + random.nextInt(5);
                    for (int i = 1; i <= height; i++) {
                        c.soft(x, y + i, z, Blocks.BAMBOO.defaultBlockState().setValue(BlockStateProperties.BAMBOO_LEAVES,
                                i > height - 2 ? net.minecraft.world.level.block.state.properties.BambooLeaves.LARGE
                                        : i > height - 3 ? net.minecraft.world.level.block.state.properties.BambooLeaves.SMALL
                                        : net.minecraft.world.level.block.state.properties.BambooLeaves.NONE));
                    }
                }
            }
            case MUSHROOM -> {
                if (tree) {
                    boolean red = random.nextBoolean();
                    c.mushroom(x, y, z, 4 + random.nextInt(3), red ? 2 : 3, red);
                } else if (roll < 0.08) {
                    flower(x, y, z, random.nextBoolean() ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM);
                }
            }
            case CHERRY -> {
                if (tree) {
                    c.cherry(x, y, z, 4 + random.nextInt(2), random);
                } else if (roll < 0.34) {
                    c.soft(x, y + 1, z, Blocks.PINK_PETALS.defaultBlockState().setValue(BlockStateProperties.FLOWER_AMOUNT, 1 + random.nextInt(4))
                            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random)));
                } else if (roll < 0.45) {
                    flower(x, y, z, Blocks.SHORT_GRASS);
                } else if (roll < 0.47) {
                    flower(x, y, z, Blocks.PINK_TULIP);
                }
            }
            case OCEAN -> {
                if (y >= 0) {
                    if (tree) {
                        c.palm(x, y, z, 5 + random.nextInt(2), random);
                    } else if (roll < 0.04) {
                        flower(x, y, z, Blocks.DEAD_BUSH);
                    }
                } else if (y < -2 && c.get(x, y + 1, z).is(Blocks.WATER)) {
                    if (roll < 0.14) {
                        int height = Math.min(-y - 2, 1 + random.nextInt(5));
                        for (int i = 1; i <= height; i++) {
                            c.set(x, y + i, z, i == height ? Blocks.KELP : Blocks.KELP_PLANT);
                        }
                    } else if (roll < 0.4) {
                        c.set(x, y + 1, z, Blocks.SEAGRASS);
                    } else if (roll < 0.5) {
                        MoreLandmarks.coral(c, x, y, z, random);
                    } else if (roll < 0.52) {
                        c.set(x, y + 1, z, Blocks.SEA_PICKLE.defaultBlockState().setValue(BlockStateProperties.PICKLES, 1 + random.nextInt(4)));
                    }
                }
            }
            case CAVE -> {
                if (tree) {
                    MoreLandmarks.azalea(c, x, y, z, random);
                } else if (roll < 0.22) {
                    flower(x, y, z, Blocks.MOSS_CARPET);
                } else if (roll < 0.28) {
                    flower(x, y, z, random.nextBoolean() ? Blocks.AZALEA : Blocks.FLOWERING_AZALEA);
                } else if (roll < 0.33) {
                    c.set(x, y, z, Blocks.AMETHYST_BLOCK);
                    c.soft(x, y + 1, z, Blocks.AMETHYST_CLUSTER.defaultBlockState());
                } else if (roll < 0.36) {
                    c.set(x, y, z, Blocks.DRIPSTONE_BLOCK);
                    MoreLandmarks.spike(c, x, y + 1, z, 1 + random.nextInt(3));
                }
            }
            case NETHER -> {
                boolean warped = c.get(x, y, z).is(Blocks.WARPED_NYLIUM);
                if (tree) {
                    MoreLandmarks.fungus(c, x, y, z, 5 + random.nextInt(4), warped, random);
                } else if (c.get(x, y, z).is(Blocks.SOUL_SAND)) {
                    if (roll < 0.3) {
                        c.soft(x, y + 1, z, Blocks.NETHER_WART.defaultBlockState().setValue(BlockStateProperties.AGE_3, 3));
                    }
                } else if (roll < 0.25) {
                    flower(x, y, z, warped ? Blocks.WARPED_ROOTS : Blocks.CRIMSON_ROOTS);
                } else if (roll < 0.28) {
                    flower(x, y, z, warped ? Blocks.WARPED_FUNGUS : Blocks.CRIMSON_FUNGUS);
                } else if (roll < 0.32) {
                    c.set(x, y, z, Blocks.MAGMA_BLOCK);
                }
            }
            case MESA -> {
                if (tree && random.nextInt(3) > 0) {
                    int height = 3 + random.nextInt(5);
                    for (int i = 1; i <= height; i++) {
                        c.soft(x, y + i, z, band(y + i));
                        if (i < height * 0.6) {
                            Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                            c.soft(x + side.getStepX(), y + i, z + side.getStepZ(), band(y + i));
                        }
                    }
                } else if (roll < 0.06) {
                    flower(x, y, z, Blocks.DEAD_BUSH);
                } else if (roll < 0.075 && free(x, y + 1, z)) {
                    c.fill(x, y + 1, z, x, y + 2, z, Blocks.CACTUS);
                }
            }
            case END -> {
                if (tree) {
                    MoreLandmarks.chorus(c, x, y, z, random);
                }
            }
            case DEEP -> {
                boolean sculk = c.get(x, y, z).is(Blocks.SCULK);
                if (tree) {
                    int height = 2 + random.nextInt(5);
                    c.fill(x, y + 1, z, x, y + height, z, Blocks.POLISHED_BASALT);
                    c.soft(x, y + height + 1, z, Canvas.slab(Blocks.DEEPSLATE_TILE_SLAB, false));
                    c.soft(x, y + 1, z + 1, Blocks.SOUL_LANTERN.defaultBlockState());
                } else if (sculk && roll < 0.05) {
                    c.set(x, y, z, Blocks.SCULK_CATALYST);
                } else if (sculk && roll < 0.1) {
                    flower(x, y, z, Blocks.SCULK_SENSOR);
                } else if (roll < 0.13) {
                    c.soft(x, y + 1, z, Blocks.SCULK_VEIN.defaultBlockState().setValue(BlockStateProperties.DOWN, true));
                }
            }
            case SKY -> {
                if (tree) {
                    c.fill(x, y + 1, z, x, y + 5, z, Blocks.STRIPPED_BIRCH_LOG);
                    c.blob(x, y + 6, z, 2.7, 1.8, ModContent.CLOUD.get().defaultBlockState(), random);
                } else if (roll < 0.05) {
                    c.set(x, y, z, ModContent.SKY_CRYSTAL.get());
                } else if (roll < 0.3) {
                    flower(x, y, z, List.of(Blocks.SHORT_GRASS, Blocks.SHORT_GRASS, Blocks.WHITE_TULIP, Blocks.BLUE_ORCHID, Blocks.ALLIUM).get(random.nextInt(5)));
                }
            }
        }
    }

    /** Kakteen brauchen freie Nachbarn, sonst zerbrechen sie später. */
    private boolean free(int x, int y, int z) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (int i = 0; i < 4; i++) {
                if (!c.empty(x + side.getStepX(), y + i, z + side.getStepZ())) {
                    return false;
                }
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- Anker und Tiere

    /** Die Kette greift vorne am Rand. */
    private BlockPos anchor() {
        for (int z = -radius - 5; z < 0; z++) {
            int y = kind == IslandKind.OCEAN ? 0 : ground(0, z, Math.max(inside(0, z), 0.04));
            if (inside(0, z) > 0.03 && !c.empty(0, y, z)) {
                c.clear(-1, y + 1, z - 1, 1, y + 4, z + 1);
                BlockPos pos = new BlockPos(0, y + 1, z);
                c.set(0, y, z, support());
                c.set(0, y + 1, z, ModContent.ANCHOR.get());
                return pos;
            }
        }
        return new BlockPos(0, 1, -radius);
    }

    private Block support() {
        return switch (kind) {
            case DESERT, OCEAN -> Blocks.CUT_SANDSTONE;
            case MESA -> Blocks.CUT_RED_SANDSTONE;
            case NETHER -> Blocks.POLISHED_BLACKSTONE;
            case END -> Blocks.END_STONE_BRICKS;
            case DEEP -> Blocks.POLISHED_DEEPSLATE;
            case SKY -> Blocks.QUARTZ_BRICKS;
            default -> Blocks.STONE_BRICKS;
        };
    }

    private void animals() {
        RandomSource random = RandomSource.create(island.seed() ^ 0x5EED);
        int herd = kind.animals.isEmpty() ? 0 : 2 + island.size();
        EntityType<?> main = kind.animals.isEmpty() ? null : kind.animals.get(random.nextInt(kind.animals.size()));
        for (int i = 0; i < herd; i++) {
            // Mindestens zwei gleiche, damit man sie vermehren kann.
            spawn(i < 2 ? main : kind.animals.get(random.nextInt(kind.animals.size())), false, random);
        }
        if (!kind.guards.isEmpty()) {
            for (int i = 1; i < island.size(); i++) {
                spawn(kind.guards.get(random.nextInt(kind.guards.size())), true, random);
            }
        }
    }

    private void spawn(EntityType<?> type, boolean guard, RandomSource random) {
        boolean swims = type == EntityType.TROPICAL_FISH || type == EntityType.COD || type == EntityType.SQUID || type == EntityType.DROWNED
                || type == EntityType.AXOLOTL || type == EntityType.GLOW_SQUID;
        for (int attempt = 0; attempt < 80; attempt++) {
            int x = random.nextInt(radius * 2 + 1) - radius;
            int z = random.nextInt(radius * 2 + 1) - radius;
            for (int y = 9; y > -10; y--) {
                BlockState floor = c.get(x, y, z);
                boolean fits = swims ? c.get(x, y + 1, z).is(Blocks.WATER) && c.get(x, y + 2, z).is(Blocks.WATER)
                        : c.empty(x, y + 1, z) && c.empty(x, y + 2, z) && c.empty(x + 1, y + 1, z) && c.empty(x, y + 1, z + 1)
                                && !floor.is(Blocks.MAGMA_BLOCK) && !floor.is(Blocks.CACTUS);
                if (floor.canOcclude() && fits) {
                    spawns.add(new IslandTemplate.Spawn(type, new BlockPos(x, y + 1, z), guard));
                    return;
                }
            }
        }
    }
}
