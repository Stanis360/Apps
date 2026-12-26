package io.github.stanis360.waldriese.block;

import io.github.stanis360.waldriese.WaldContent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.AzaleaBlock;
import net.minecraft.world.level.block.BambooSaplingBlock;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FungusBlock;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Was die Riesen anbauen können und wann es reif ist. */
public final class Plants {
    public enum Kind {
        /** Wächst aus einem Setzling. */
        TREE,
        /** Geht einzeln, mit vier Setzlingen im Quadrat wird der Baum dick. */
        TREE_OR_THICK,
        /** Wächst nur aus vier Setzlingen im Quadrat. */
        THICK,
        CROP,
        BUSH,
        /** Braucht freie Felder daneben: Kürbis, Melone, Kaktus. */
        SPACED,
        COLUMN;

        public boolean tree() {
            return this == TREE || this == TREE_OR_THICK || this == THICK;
        }
    }

    private static final int COLUMN_RIPE = 3;
    private static final int BAMBOO_RIPE = 6;
    /** So viele Zufallsticks bekommt eine Pflanze, die kein Knochenmehl annimmt. */
    private static final int PUSH_TICKS = 12;

    private Plants() {}

    @Nullable
    public static Kind kind(ItemStack stack) {
        return stack.getItem() instanceof BlockItem item ? kind(item.getBlock()) : null;
    }

    @Nullable
    private static Kind kind(Block block) {
        return switch (block) {
            case SaplingBlock sapling -> sapling.treeGrower.megaTree.isEmpty() ? Kind.TREE
                    : sapling.treeGrower.tree.isPresent() ? Kind.TREE_OR_THICK : Kind.THICK;
            case AzaleaBlock b -> Kind.TREE;
            case FungusBlock b -> Kind.TREE;
            case MushroomBlock b -> Kind.TREE;
            case CropBlock b -> Kind.CROP;
            case NetherWartBlock b -> Kind.CROP;
            case SweetBerryBushBlock b -> Kind.BUSH;
            case StemBlock b -> Kind.SPACED;
            case CactusBlock b -> Kind.SPACED;
            case SugarCaneBlock b -> Kind.COLUMN;
            case BambooStalkBlock b -> Kind.COLUMN;
            default -> null;
        };
    }

    /** Steht hier eine Pflanze, die nicht im Weg ist? */
    public static boolean isPlant(BlockState state) {
        Block block = state.getBlock();
        return kind(block) != null || block instanceof BambooSaplingBlock || block instanceof AttachedStemBlock;
    }

    public static BlockState planted(Item seed) {
        return seed == Items.BAMBOO ? Blocks.BAMBOO_SAPLING.defaultBlockState() : ((BlockItem) seed).getBlock().defaultBlockState();
    }

    static boolean isStem(BlockState state) {
        return state.getBlock() instanceof StemBlock || state.getBlock() instanceof AttachedStemBlock;
    }

    /** Hängt diese Frucht an einem Stängel? Von Hand hingelegte Kürbisse bleiben liegen. */
    static boolean isFruit(BlockGetter level, BlockPos pos) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState state = level.getBlockState(pos.relative(side));
            if (state.getBlock() instanceof AttachedStemBlock && state.getValue(AttachedStemBlock.FACING) == side.getOpposite()) {
                return true;
            }
        }
        return false;
    }

    private static int height(BlockGetter level, BlockPos pos, Block block) {
        int height = 1;
        while (height < 32 && level.getBlockState(pos.above(height)).is(block)) {
            height++;
        }
        return height;
    }

    static boolean isRipe(BlockGetter level, BlockPos pos, BlockState state) {
        return switch (state.getBlock()) {
            case CropBlock crop -> crop.isMaxAge(state);
            case NetherWartBlock b -> state.getValue(NetherWartBlock.AGE) == NetherWartBlock.MAX_AGE;
            case SweetBerryBushBlock b -> state.getValue(SweetBerryBushBlock.AGE) == SweetBerryBushBlock.MAX_AGE;
            case CactusBlock b -> height(level, pos, b) >= COLUMN_RIPE;
            case SugarCaneBlock b -> height(level, pos, b) >= COLUMN_RIPE;
            case BambooStalkBlock b -> height(level, pos, b) >= BAMBOO_RIPE;
            default -> isFruit(level, pos);
        };
    }

    /** Erntet, was hier reif ist. Büsche und Rohre bleiben stehen und wachsen nach. */
    static List<ItemStack> reap(ServerLevel level, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        if (block instanceof CactusBlock || block instanceof SugarCaneBlock || block instanceof BambooStalkBlock) {
            List<ItemStack> drops = new ArrayList<>();
            for (int i = height(level, pos, block) - 1; i > 0; i--) {
                drops.addAll(Block.getDrops(level.getBlockState(pos.above(i)), level, pos.above(i), null));
                level.setBlock(pos.above(i), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
            return drops;
        }
        List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, level, pos, null));
        if (level.getBlockState(pos.above()).getBlock() instanceof CropBlock) {
            // Hohe Pflanzen anderer Mods, etwa Mais: Die obere Hälfte soll nicht auf den Boden fallen.
            drops.addAll(Block.getDrops(level.getBlockState(pos.above()), level, pos.above(), null));
            level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        level.setBlock(pos, block instanceof SweetBerryBushBlock ? state.setValue(SweetBerryBushBlock.AGE, 1) : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        return drops;
    }

    /** Ein Wachstumsschub, etwa so stark wie Knochenmehl. */
    static void push(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        if (!isPlant(state)) {
            return;
        }
        if (block instanceof FungusBlock fungus) {
            if (fungus.isBonemealSuccess(level, level.random, pos, state)) {
                // Riesenpilze aus dem Nether wachsen nur auf Nezel, darum liegt hier kurz welches.
                level.setBlock(pos.below(), fungus.requiredBlock.defaultBlockState(), Block.UPDATE_KNOWN_SHAPE);
                fungus.performBonemeal(level, level.random, pos, state);
                level.setBlock(pos.below(), WaldContent.SOIL.get().defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            return;
        }
        if (block instanceof BonemealableBlock plant && plant.isValidBonemealTarget(level, pos, state)) {
            if (plant.isBonemealSuccess(level, level.random, pos, state)) {
                plant.performBonemeal(level, level.random, pos, state);
            }
            return;
        }
        BlockPos top = pos.above(block instanceof SugarCaneBlock || block instanceof CactusBlock ? height(level, pos, block) - 1 : 0);
        for (int i = 0; i < PUSH_TICKS; i++) {
            BlockState now = level.getBlockState(top);
            if (!now.is(block)) {
                break;
            }
            now.randomTick(level, top, level.random);
        }
    }
}
