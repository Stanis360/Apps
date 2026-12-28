package io.github.stanis360.lebendeswerkzeug.tool;

import io.github.stanis360.lebendeswerkzeug.Content;
import io.github.stanis360.lebendeswerkzeug.logic.Talent;
import io.github.stanis360.lebendeswerkzeug.logic.Trait;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

/** Flächen, Adern und ganze Bäume. Große Aufträge laufen über mehrere Ticks, damit nichts ruckelt. */
public final class Digging {
    private static final int PER_TICK = 48;
    private static final int LEAF_LIMIT = 3000;

    private static final class Job {
        final ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        /** Wo nach dem Fällen wieder ein Setzling stehen soll. */
        final List<BlockPos> stumps = new ArrayList<>();
        ItemStack sapling = ItemStack.EMPTY;
        Level level;
    }

    private static final Map<ServerPlayer, Job> JOBS = new WeakHashMap<>();
    @Nullable
    private static Job running;

    private Digging() {}

    /** Zu welchem Talent ein Block gehört. */
    @Nullable
    public static Talent talent(BlockState state) {
        if (state.is(Tags.Blocks.ORES)) {
            return Talent.ORE;
        }
        if (state.is(BlockTags.LOGS)) {
            return Talent.WOOD;
        }
        if (isRipe(state)) {
            return Talent.HARVEST;
        }
        if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
            return Talent.EARTH;
        }
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE) ? Talent.STONE : null;
    }

    public static boolean isRipe(BlockState state) {
        return switch (state.getBlock()) {
            case CropBlock crop -> crop.isMaxAge(state);
            case NetherWartBlock wart -> state.getValue(NetherWartBlock.AGE) == NetherWartBlock.MAX_AGE;
            case CocoaBlock cocoa -> state.getValue(CocoaBlock.AGE) == CocoaBlock.MAX_AGE;
            default -> false;
        };
    }

    public static void onBreak(BlockEvent.BreakEvent event) {
        if (running != null || !(event.getPlayer() instanceof ServerPlayer player) || player instanceof FakePlayer || player.isCreative()) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        BlockState state = event.getState();
        // Beim Schleichen bleibt es bei einem Block.
        if (!Life.is(held) || player.isShiftKeyDown() || state.is(Content.NEVER_WIDE) || !held.isCorrectToolForDrops(state)) {
            return;
        }
        Life life = Life.of(held);
        Job job = new Job();
        job.level = player.level();
        BlockPos center = event.getPos();
        Talent talent = talent(state);
        if (talent == Talent.ORE && life.reach(Talent.ORE) > 0) {
            job.todo.addAll(connected(job.level, center, life.reach(Talent.ORE), other -> other.is(state.getBlock())));
        } else if (talent == Talent.WOOD && life.reach(Talent.WOOD) > 0) {
            tree(job, center, life);
        } else if (talent == Talent.EARTH) {
            area(job, player, held, life, center, state, life.reach(Talent.EARTH), BlockTags.MINEABLE_WITH_SHOVEL);
        } else if (talent == Talent.STONE || talent == Talent.ORE) {
            area(job, player, held, life, center, state, life.reach(Talent.STONE), BlockTags.MINEABLE_WITH_PICKAXE);
        }
        job.todo.remove(center);
        if (!job.todo.isEmpty() || !job.stumps.isEmpty()) {
            Job old = JOBS.get(player);
            if (old != null && old.level == job.level && old.todo.size() < 20_000) {
                old.todo.addAll(job.todo);
                old.stumps.addAll(job.stumps);
            } else {
                JOBS.put(player, job);
            }
        }
    }

    public static void tick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && JOBS.containsKey(player)) {
            Job job = JOBS.get(player);
            if (!Life.is(player.getMainHandItem()) || job.level != player.level() || !player.isAlive()) {
                JOBS.remove(player);
                return;
            }
            work(player, job);
            if (job.todo.isEmpty()) {
                JOBS.remove(player);
                replant(job);
            }
        }
    }

    private static void work(ServerPlayer player, Job job) {
        running = job;
        try {
            for (int i = 0; i < PER_TICK && !job.todo.isEmpty(); i++) {
                BlockPos pos = job.todo.poll();
                if (!job.level.isLoaded(pos) || job.level.getBlockState(pos).isAir()) {
                    i--;
                    continue;
                }
                player.gameMode.destroyBlock(pos);
            }
        } finally {
            running = null;
        }
    }

    // ---------------------------------------------------------------- Was mitkommt

    private static void area(Job job, ServerPlayer player, ItemStack held, Life life, BlockPos center, BlockState state, int radius,
            net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> kind) {
        if (radius <= 0) {
            return;
        }
        if (life.uses(Trait.WIDE)) {
            radius++;
        }
        HitResult hit = player.pick(player.blockInteractionRange() + 1, 1, false);
        Direction face = hit instanceof BlockHitResult block && block.getType() == HitResult.Type.BLOCK && block.getBlockPos().equals(center) ? block.getDirection()
                : Direction.getNearest(player.getLookAngle()).getOpposite();
        int depth = life.uses(Trait.TUNNEL) ? 5 : 1;
        float hardness = state.getDestroySpeed(job.level, center);
        List<BlockPos> found = new ArrayList<>();
        for (int d = 0; d < depth; d++) {
            for (int a = -radius; a <= radius; a++) {
                for (int b = -radius; b <= radius; b++) {
                    BlockPos at = center.relative(face.getOpposite(), d);
                    BlockPos pos = switch (face.getAxis()) {
                        case X -> at.offset(0, a, b);
                        case Y -> at.offset(a, 0, b);
                        case Z -> at.offset(a, b, 0);
                    };
                    BlockState other = job.level.getBlockState(pos);
                    float speed = other.getDestroySpeed(job.level, pos);
                    // Maschinen und deutlich Härteres bleiben stehen.
                    if (!other.isAir() && !other.hasBlockEntity() && other.is(kind) && !other.is(Content.NEVER_WIDE) && speed >= 0 && speed <= hardness + 2
                            && held.isCorrectToolForDrops(other)) {
                        found.add(pos);
                    }
                }
            }
        }
        found.sort(Comparator.comparingDouble(pos -> pos.distSqr(center)));
        job.todo.addAll(found);
    }

    private static List<BlockPos> connected(Level level, BlockPos start, int limit, Predicate<BlockState> same) {
        List<BlockPos> found = new ArrayList<>(List.of(start));
        Set<BlockPos> seen = new HashSet<>(found);
        for (int i = 0; i < found.size() && found.size() < limit; i++) {
            for (BlockPos near : BlockPos.betweenClosed(found.get(i).offset(-1, -1, -1), found.get(i).offset(1, 1, 1))) {
                if (found.size() < limit && !seen.contains(near)) {
                    BlockPos pos = near.immutable();
                    seen.add(pos);
                    BlockState state = level.getBlockState(pos);
                    if (!state.hasBlockEntity() && !state.is(Content.NEVER_WIDE) && same.test(state)) {
                        found.add(pos);
                    }
                }
            }
        }
        return found;
    }

    private static boolean isLeaf(BlockState state) {
        return state.is(BlockTags.LEAVES) && !(state.hasProperty(LeavesBlock.PERSISTENT) && state.getValue(LeavesBlock.PERSISTENT))
                || state.is(BlockTags.WART_BLOCKS) || state.is(net.minecraft.world.level.block.Blocks.SHROOMLIGHT);
    }

    private static void tree(Job job, BlockPos start, Life life) {
        List<BlockPos> logs = connected(job.level, start, life.reach(Talent.WOOD), state -> state.is(BlockTags.LOGS));
        Set<BlockPos> leaves = new java.util.LinkedHashSet<>();
        for (BlockPos log : logs) {
            for (BlockPos near : BlockPos.betweenClosed(log.offset(-1, 0, -1), log.offset(1, 1, 1))) {
                if (isLeaf(job.level.getBlockState(near))) {
                    leaves.add(near.immutable());
                }
            }
        }
        // Ohne echte Blätter ist es kein Baum, sondern vermutlich ein Haus.
        if (leaves.size() < 3) {
            return;
        }
        job.todo.addAll(logs);
        int level = life.level(Talent.WOOD);
        if (level >= 2) {
            List<BlockPos> crown = new ArrayList<>(leaves);
            Set<BlockPos> trunk = new HashSet<>(logs);
            for (int i = 0; i < crown.size() && crown.size() < LEAF_LIMIT; i++) {
                BlockPos leaf = crown.get(i);
                for (Direction side : Direction.values()) {
                    BlockPos next = leaf.relative(side);
                    if (!leaves.contains(next) && isLeaf(job.level.getBlockState(next)) && closeTo(next, trunk, logs)) {
                        leaves.add(next);
                        crown.add(next);
                    }
                }
            }
            job.todo.addAll(crown);
        }
        if (level >= 3) {
            for (BlockPos log : logs) {
                if (job.level.getBlockState(log.below()).is(BlockTags.DIRT)) {
                    job.stumps.add(log);
                }
            }
        }
    }

    /** Blätter gehören nur zum Baum, wenn ein Stamm nah ist. Der Nachbarbaum behält seine. */
    private static boolean closeTo(BlockPos leaf, Set<BlockPos> trunk, List<BlockPos> logs) {
        if (logs.size() > 200) {
            for (BlockPos near : BlockPos.withinManhattan(leaf, 4, 4, 4)) {
                if (trunk.contains(near)) {
                    return true;
                }
            }
            return false;
        }
        for (BlockPos log : logs) {
            if (log.distManhattan(leaf) <= 5) {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- Nachpflanzen

    static void keepSapling(ServerPlayer player, List<ItemStack> drops) {
        if (running == null || running.stumps.isEmpty() || running.sapling.getCount() >= running.stumps.size()) {
            return;
        }
        for (ItemStack stack : drops) {
            if (stack.is(ItemTags.SAPLINGS) && (running.sapling.isEmpty() || ItemStack.isSameItem(running.sapling, stack))) {
                int count = Math.min(stack.getCount(), running.stumps.size() - running.sapling.getCount());
                running.sapling = stack.copyWithCount(running.sapling.getCount() + count);
                stack.shrink(count);
            }
        }
    }

    private static void replant(Job job) {
        if (!(job.sapling.getItem() instanceof BlockItem item)) {
            return;
        }
        BlockState state = item.getBlock().defaultBlockState();
        for (BlockPos stump : job.stumps) {
            if (!job.sapling.isEmpty() && job.level.getBlockState(stump).canBeReplaced() && state.canSurvive(job.level, stump)) {
                job.level.setBlockAndUpdate(stump, state);
                job.sapling.shrink(1);
            }
        }
        if (!job.sapling.isEmpty()) {
            net.minecraft.world.level.block.Block.popResource(job.level, job.stumps.getFirst(), job.sapling);
        }
    }
}
