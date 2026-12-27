package io.github.stanis360.sternweber.magic;

import java.util.List;
import java.util.stream.StreamSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.CommonHooks;

/** Blöcke abbauen und Pflanzen ernten, mit denselben Regeln wie von Hand. */
final class Harvest {
    /** Ab dieser Stufe baut Gold auch ab, was Netherit braucht. */
    private static final int NETHERITE_LEVEL = 8;

    private Harvest() {}

    static ItemStack tool(int spellLevel) {
        return new ItemStack(spellLevel >= NETHERITE_LEVEL ? Items.NETHERITE_PICKAXE : Items.DIAMOND_PICKAXE);
    }

    static boolean canBreak(ServerLevel level, BlockPos pos, int spellLevel) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getBlock() instanceof LiquidBlock || state.getDestroySpeed(level, pos) < 0 || state.hasBlockEntity()) {
            return false;
        }
        return !state.requiresCorrectToolForDrops()
                || !state.is(spellLevel >= NETHERITE_LEVEL ? BlockTags.INCORRECT_FOR_NETHERITE_TOOL : BlockTags.INCORRECT_FOR_DIAMOND_TOOL);
    }

    /** Baut ab und gibt die Beute zurück, null wenn eine andere Mod es verbietet, etwa ein geschützter Chunk. */
    static List<ItemStack> breakBlock(ServerLevel level, ServerPlayer player, BlockPos pos, int spellLevel) {
        BlockState state = level.getBlockState(pos);
        if (CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, pos, state).isCanceled()) {
            return null;
        }
        ItemStack tool = tool(spellLevel);
        List<ItemStack> drops = Block.getDrops(state, level, pos, null, player, tool);
        int experience = state.getExpDrop(level, pos, null, player, tool);
        level.levelEvent(2001, pos, Block.getId(state));
        level.setBlock(pos, state.getFluidState().createLegacyBlock(), Block.UPDATE_ALL);
        if (experience > 0) {
            state.getBlock().popExperience(level, pos, experience);
        }
        return drops;
    }

    /** Reife Feldfrüchte und die oberen Teile von Zuckerrohr, Kaktus und Bambus. */
    static boolean isRipe(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        if (block instanceof CropBlock crop) {
            return crop.isMaxAge(state);
        }
        if (block instanceof NetherWartBlock) {
            return state.getValue(NetherWartBlock.AGE) == NetherWartBlock.MAX_AGE;
        }
        if (block instanceof CocoaBlock) {
            return state.getValue(CocoaBlock.AGE) == CocoaBlock.MAX_AGE;
        }
        if (block instanceof SweetBerryBushBlock) {
            return state.getValue(SweetBerryBushBlock.AGE) == SweetBerryBushBlock.MAX_AGE;
        }
        if (block instanceof SugarCaneBlock || block instanceof CactusBlock || block instanceof BambooStalkBlock) {
            return level.getBlockState(pos.below()).is(block);
        }
        return block == Blocks.MELON || block == Blocks.PUMPKIN;
    }

    /** Der frisch gesäte Zustand einer geernteten Pflanze, null wenn es nichts zu säen gibt. */
    static BlockState replanted(BlockState ripe) {
        Block block = ripe.getBlock();
        if (block instanceof CropBlock crop) {
            return crop.getStateForAge(0);
        }
        if (block instanceof NetherWartBlock) {
            return ripe.setValue(NetherWartBlock.AGE, 0);
        }
        if (block instanceof CocoaBlock) {
            return ripe.setValue(CocoaBlock.AGE, 0);
        }
        if (block instanceof SweetBerryBushBlock) {
            return ripe.setValue(SweetBerryBushBlock.AGE, 0);
        }
        return null;
    }

    /** Nimmt den Samen für eine Pflanze aus der Beute. */
    static boolean takeSeed(ServerLevel level, BlockPos pos, BlockState plant, List<ItemStack> loot) {
        ItemStack seed = plant.getBlock().getCloneItemStack(level, pos, plant);
        for (ItemStack stack : loot) {
            if (!stack.isEmpty() && ItemStack.isSameItem(stack, seed)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    /** Ein voller, schlichter Block, aus dem man eine Brücke bauen kann. */
    static boolean isBuildingBlock(ServerLevel level, ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem item)) {
            return false;
        }
        BlockState state = item.getBlock().defaultBlockState();
        return !state.hasBlockEntity() && state.isCollisionShapeFullBlock(level, BlockPos.ZERO)
                && !(item.getBlock() instanceof FallingBlock);
    }

    /** Kreis aus Blöcken um eine Mitte, von knapp darunter bis etwas darüber. */
    static Iterable<BlockPos> disc(BlockPos center, int radius) {
        return StreamSupport.stream(BlockPos.betweenClosed(center.offset(-radius, -2, -radius), center.offset(radius, 2, radius)).spliterator(), false)
                .filter(p -> {
                    int dx = p.getX() - center.getX();
                    int dz = p.getZ() - center.getZ();
                    return dx * dx + dz * dz <= radius * radius + 1;
                }).map(BlockPos::immutable).toList();
    }
}
