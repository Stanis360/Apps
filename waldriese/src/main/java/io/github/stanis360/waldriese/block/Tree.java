package io.github.stanis360.waldriese.block;

import io.github.stanis360.waldriese.WaldContent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** Ein ganzer Baum: Stamm mit allen Ästen und dem Laub, das daran hängt. */
final class Tree {
    private static final int MAX_LOGS = 1500;
    private static final int SPREAD = 14;
    /** Weiter weg vom Stamm hängt auch in Minecraft kein Laub. */
    private static final int LEAF_REACH = 7;

    final Map<BlockPos, BlockState> logs = new LinkedHashMap<>();
    final Map<BlockPos, BlockState> leaves = new LinkedHashMap<>();
    /** Gewachsenes Laub gefunden. Häuser haben keins, deshalb bleiben sie stehen. */
    boolean grown;

    private Tree() {}

    static Tree find(ServerLevel level, BlockPos base) {
        Tree tree = new Tree();
        Deque<BlockPos> open = new ArrayDeque<>();
        open.add(base);
        while (!open.isEmpty() && tree.logs.size() < MAX_LOGS) {
            BlockPos pos = open.poll();
            BlockState state = level.getBlockState(pos);
            if (tree.logs.containsKey(pos) || !state.is(WaldContent.TRUNK)) {
                continue;
            }
            tree.logs.put(pos, state);
            for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                if (near.getY() >= base.getY() && Math.abs(near.getX() - base.getX()) <= SPREAD && Math.abs(near.getZ() - base.getZ()) <= SPREAD
                        && !tree.logs.containsKey(near) && level.isLoaded(near)) {
                    open.add(near.immutable());
                }
            }
        }
        tree.findLeaves(level, base.getY());
        return tree;
    }

    private void findLeaves(ServerLevel level, int floor) {
        List<BlockPos> edge = new ArrayList<>(logs.keySet());
        Set<BlockPos> seen = new HashSet<>(edge);
        for (int step = 1; step <= LEAF_REACH && !edge.isEmpty(); step++) {
            List<BlockPos> next = new ArrayList<>();
            for (BlockPos pos : edge) {
                for (Direction side : Direction.values()) {
                    BlockPos near = pos.relative(side);
                    if (near.getY() < floor || !seen.add(near) || !level.isLoaded(near)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(near);
                    if (state.is(WaldContent.CANOPY) && belongs(state, step)) {
                        leaves.put(near, state);
                        next.add(near);
                    }
                }
            }
            edge = next;
        }
    }

    private boolean belongs(BlockState state, int step) {
        if (state.hasProperty(LeavesBlock.PERSISTENT)) {
            if (state.getValue(LeavesBlock.PERSISTENT)) {
                return false;
            }
            grown = true;
        }
        // Ist das Laub einem anderen Stamm näher, gehört es dem Nachbarbaum.
        return !state.hasProperty(BlockStateProperties.DISTANCE) || state.getValue(BlockStateProperties.DISTANCE) >= step;
    }

    /** Nimmt den Baum aus der Welt und gibt die Beute zurück. */
    List<ItemStack> fell(ServerLevel level, BlockPos base, boolean keepLeaves) {
        List<ItemStack> drops = new ArrayList<>();
        ItemStack axe = new ItemStack(Items.IRON_AXE);
        ItemStack shears = new ItemStack(Items.SHEARS);
        leaves.forEach((pos, state) -> drops.addAll(drops(level, pos, state, keepLeaves ? shears : ItemStack.EMPTY)));
        logs.forEach((pos, state) -> drops.addAll(drops(level, pos, state, axe)));
        for (BlockPos pos : leaves.keySet()) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        for (BlockPos pos : logs.keySet()) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        return drops;
    }

    private static List<ItemStack> drops(ServerLevel level, BlockPos pos, BlockState state, ItemStack tool) {
        return state.getDrops(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, pos.getCenter()).withParameter(LootContextParams.TOOL, tool));
    }

    /** Alle Blöcke, die man von außen sieht. */
    Map<BlockPos, BlockState> shell() {
        Map<BlockPos, BlockState> shell = new LinkedHashMap<>(logs);
        shell.putAll(leaves);
        Set<BlockPos> all = Set.copyOf(shell.keySet());
        shell.keySet().removeIf(pos -> {
            for (Direction side : Direction.values()) {
                if (!all.contains(pos.relative(side))) {
                    return false;
                }
            }
            return true;
        });
        return shell;
    }
}
