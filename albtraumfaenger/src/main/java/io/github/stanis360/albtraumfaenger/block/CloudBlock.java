package io.github.stanis360.albtraumfaenger.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Traumwolke: fängt jeden Sturz auf und federt ein wenig. */
public final class CloudBlock extends Block {
    private static final double BOUNCE = 0.6;

    public CloudBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float distance) {
        entity.causeFallDamage(distance, 0, level.damageSources().fall());
    }

    @Override
    public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
        if (entity.isSuppressingBounce() || entity.getDeltaMovement().y > -0.3) {
            super.updateEntityAfterFallOn(level, entity);
        } else {
            entity.setDeltaMovement(entity.getDeltaMovement().multiply(1, -BOUNCE, 1));
        }
    }
}
