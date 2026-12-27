package io.github.stanis360.sternweber.magic;

import io.github.stanis360.sternweber.Config;
import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.Sternweber;
import io.github.stanis360.sternweber.logic.StarColor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

/** Lässt für eine Farbe die Zeit in einem Umkreis schneller laufen. Merkt sich die Ziele, damit nicht ständig gesucht wird. */
public final class Accelerator {
    private static final TagKey<Block> GROWS = TagKey.create(Registries.BLOCK, Sternweber.id("grows"));
    private static final TagKey<Block> CRYSTALS = TagKey.create(Registries.BLOCK, Sternweber.id("crystals"));
    private static final TagKey<Block> NOT_ACCELERATED = TagKey.create(Registries.BLOCK, Sternweber.id("not_accelerated"));
    private static final int HEIGHT = 16;
    private static final int RESCAN_RUNS = 8;
    /** Mehr Rechenzeit nimmt sich eine Sanduhr pro Aufruf nicht, dafür wird sie bei sehr vielen Maschinen langsamer. */
    private static final long BUDGET_NANOS = 3_000_000;

    private final StarColor color;
    private final BlockPos center;
    private final int range;
    private List<BlockPos> targets = List.of();
    private final List<BlockPos> found = new ArrayList<>();
    private int nextLayer = -HEIGHT;
    private int runs;
    private int nextTarget;
    private double pending;

    public Accelerator(StarColor color, BlockPos center, int range) {
        this.color = color;
        this.center = center;
        this.range = range;
    }

    public boolean fits(StarColor otherColor, int otherRange) {
        return color == otherColor && range == otherRange;
    }

    /** Sucht alle Ziele auf einmal, für den Stab. */
    public Accelerator scanAll(ServerLevel level) {
        if (usesBlocks()) {
            do {
                scanLayer(level);
            } while (nextLayer != -HEIGHT);
        } else {
            scanMachines(level);
        }
        return this;
    }

    private boolean usesBlocks() {
        return color == StarColor.GREEN || color == StarColor.WHITE;
    }

    public int targets() {
        return targets.size();
    }

    /** @param extra zusätzliche Ticks pro Tick, @param ticks so viele Ticks sind seit dem letzten Aufruf vergangen */
    public void run(ServerLevel level, double extra, int ticks) {
        if (color == StarColor.BLUE) {
            ageAnimals(level, (int) Math.ceil(extra * 4 * ticks));
            return;
        }
        if (usesBlocks()) {
            scanLayer(level);
            growBlocks(level, extra * 8 * ticks * 3 / 4096);
            return;
        }
        if (runs++ % RESCAN_RUNS == 0) {
            scanMachines(level);
        }
        pending += Math.min(extra, Config.MAX_EXTRA_TICKS.get()) * ticks;
        int whole = (int) pending;
        pending -= whole;
        tickMachines(level, whole);
    }

    private void ageAnimals(ServerLevel level, int amount) {
        for (AgeableMob mob : level.getEntitiesOfClass(AgeableMob.class, new AABB(center).inflate(range, HEIGHT, range))) {
            if (mob.getAge() < 0) {
                mob.setAge(Math.min(0, mob.getAge() + amount));
            } else if (mob.getAge() > 0) {
                mob.setAge(Math.max(0, mob.getAge() - amount));
            }
        }
        targets = List.of();
    }

    private void growBlocks(ServerLevel level, double chance) {
        TagKey<Block> tag = color == StarColor.GREEN ? GROWS : CRYSTALS;
        for (BlockPos pos : targets) {
            int times = (int) chance + (level.random.nextDouble() < chance % 1 ? 1 : 0);
            for (int i = 0; i < Math.min(times, 8) && level.isLoaded(pos); i++) {
                BlockState state = level.getBlockState(pos);
                if (state.is(tag) && state.isRandomlyTicking()) {
                    state.randomTick(level, pos, level.random);
                }
            }
        }
    }

    private void scanLayer(ServerLevel level) {
        TagKey<Block> tag = color == StarColor.GREEN ? GROWS : CRYSTALS;
        int y = center.getY() + nextLayer;
        if (!level.isOutsideBuildHeight(y)) {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int x = center.getX() - range; x <= center.getX() + range; x++) {
                for (int z = center.getZ() - range; z <= center.getZ() + range; z++) {
                    LevelChunk chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
                    if (chunk != null && chunk.getBlockState(pos.set(x, y, z)).is(tag)) {
                        found.add(pos.immutable());
                    }
                }
            }
        }
        if (++nextLayer > HEIGHT) {
            nextLayer = -HEIGHT;
            targets = List.copyOf(found);
            found.clear();
        }
    }

    private void scanMachines(ServerLevel level) {
        List<BlockPos> result = new ArrayList<>();
        for (int cx = SectionPos.blockToSectionCoord(center.getX() - range); cx <= SectionPos.blockToSectionCoord(center.getX() + range); cx++) {
            for (int cz = SectionPos.blockToSectionCoord(center.getZ() - range); cz <= SectionPos.blockToSectionCoord(center.getZ() + range); cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity machine : chunk.getBlockEntities().values()) {
                    BlockPos pos = machine.getBlockPos();
                    if (Math.abs(pos.getX() - center.getX()) <= range && Math.abs(pos.getZ() - center.getZ()) <= range
                            && Math.abs(pos.getY() - center.getY()) <= HEIGHT && wants(machine)) {
                        result.add(pos.immutable());
                    }
                }
            }
        }
        targets = result;
    }

    private static boolean isAllowed(BlockEntity machine) {
        BlockState state = machine.getBlockState();
        return machine.getType() != ModContent.LOOM_ENTITY.get() && !state.is(NOT_ACCELERATED) && state.hasBlockEntity();
    }

    /** Ob ein einzelner Block schneller laufen kann, für den Hasen. */
    public static boolean canSpeedUp(ServerLevel level, BlockEntity machine) {
        return isAllowed(machine) && machine.getBlockState().getTicker(level, machine.getType()) != null;
    }

    public static void speedUp(ServerLevel level, BlockPos pos, int times) {
        BlockEntity machine = level.getBlockEntity(pos);
        if (machine != null && isAllowed(machine)) {
            tickMachine(level, pos, machine, times);
        }
    }

    private boolean wants(BlockEntity machine) {
        if (!isAllowed(machine)) {
            return false;
        }
        return switch (color) {
            case RED -> machine instanceof AbstractFurnaceBlockEntity;
            case VIOLET -> machine instanceof SpawnerBlockEntity;
            default -> true;
        };
    }

    private void tickMachines(ServerLevel level, int times) {
        long end = System.nanoTime() + BUDGET_NANOS;
        for (int i = 0; i < targets.size() && System.nanoTime() < end; i++) {
            BlockPos pos = targets.get(nextTarget++ % targets.size());
            BlockEntity machine = level.isLoaded(pos) ? level.getBlockEntity(pos) : null;
            if (machine != null && wants(machine)) {
                tickMachine(level, pos, machine, times);
            }
        }
        nextTarget = targets.isEmpty() ? 0 : nextTarget % targets.size();
    }

    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity> void tickMachine(ServerLevel level, BlockPos pos, T machine, int times) {
        for (int i = 0; i < times && !machine.isRemoved(); i++) {
            BlockEntityTicker<T> ticker = machine.getBlockState().getTicker(level, (BlockEntityType<T>) machine.getType());
            if (ticker == null) {
                return;
            }
            ticker.tick(level, pos, machine.getBlockState(), machine);
        }
    }
}
