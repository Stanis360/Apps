package io.github.stanis360.schleimlabor.block;

import io.github.stanis360.schleimlabor.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Lässt Pflanzen wachsen, für den Gärtnerschleim und den Dünger in der Hand. */
public final class Gardening {
    private Gardening() {}

    /** Geht einmal reihum über das Feld und lässt bis zu {@code wanted} Pflanzen wachsen. Beginnt jedes Mal woanders, damit alle drankommen. */
    public static int sweep(ServerLevel level, BlockPos center, int reach, int wanted) {
        int width = 2 * reach + 1;
        int columns = width * width;
        int start = level.random.nextInt(columns);
        int done = 0;
        for (int i = 0; i < columns && done < wanted; i++) {
            int column = (start + i) % columns;
            for (int y = 2; y >= -3; y--) {
                BlockPos pos = center.offset(column % width - reach, y, column / width - reach);
                if (level.isLoaded(pos) && grow(level, pos)) {
                    done++;
                    break;
                }
            }
        }
        return done;
    }

    public static boolean grow(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.is(Content.NOT_FERTILIZED)) {
            return false;
        }
        if (state.getBlock() instanceof BonemealableBlock plant) {
            if (!plant.isValidBonemealTarget(level, pos, state)) {
                return false;
            }
            if (plant.isBonemealSuccess(level, level.random, pos, state)) {
                plant.performBonemeal(level, level.random, pos, state);
            }
        } else if (state.is(Content.HURRIED)) {
            for (int i = 0; i < 8 && level.getBlockState(pos).is(state.getBlock()); i++) {
                level.getBlockState(pos).randomTick(level, pos, level.random);
            }
        } else {
            return false;
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 2, 0.3, 0.2, 0.3, 0);
        return true;
    }
}
