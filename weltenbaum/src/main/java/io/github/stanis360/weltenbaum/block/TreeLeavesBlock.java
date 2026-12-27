package io.github.stanis360.weltenbaum.block;

import io.github.stanis360.weltenbaum.ModContent;
import io.github.stanis360.weltenbaum.logic.Sort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Laub einer Sorte. Verrottet nie, deshalb taugt es auch zum Bauen. */
public final class TreeLeavesBlock extends Block implements TreePart {
    public final Sort sort;

    public TreeLeavesBlock(Sort sort, Properties properties) {
        super(properties);
        this.sort = sort;
        registerDefaultState(defaultBlockState().setValue(NATURAL, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NATURAL);
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    /** Zwölf Kronen übereinander würden die Insel sonst in Dunkelheit tauchen. */
    @Override
    protected int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        return 0;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    /** Hellere Ecken, damit die Kronen auch von weitem leuchten statt grau zu wirken. */
    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 0.75f;
    }

    /** Einzelne Blätter segeln unter der Krone herab. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(18) == 0 && isDusk(level) && level.getBlockState(pos.relative(Direction.getRandom(random))).isAir()) {
            level.addParticle(glimmer(sort.color), pos.getX() - 0.6 + random.nextDouble() * 2.2, pos.getY() - 1 + random.nextDouble() * 1.6,
                    pos.getZ() - 0.6 + random.nextDouble() * 2.2, 0, 0, 0);
        }
        if (random.nextInt(24) == 0) {
            BlockPos below = pos.below();
            if (level.getBlockState(below).isAir()) {
                level.addParticle(petal(sort), pos.getX() + random.nextDouble(), pos.getY() - 0.05, pos.getZ() + random.nextDouble(), 0, 0, 0);
            }
        }
    }

    /** Client-Welten kennen {@code isNight} nicht zuverlässig, die Tageszeit schon. */
    public static boolean isDusk(Level level) {
        long time = Math.floorMod(level.getDayTime(), 24000L);
        return time > 12600 && time < 23400;
    }

    public static ColorParticleOption glimmer(int color) {
        return ColorParticleOption.create(ModContent.GLIMMER.get(), 0xFF000000 | color);
    }

    public static ColorParticleOption petal(Sort sort) {
        return ColorParticleOption.create(ModContent.PETAL.get(), 0xFF000000 | sort.color);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return TreePart.use(state, level, pos, player);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return TreePart.useItem(stack, state, level, pos, player, hand);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        TreePart.onPlayerBreak(level, pos, state);
        return super.playerWillDestroy(level, pos, state, player);
    }
}
