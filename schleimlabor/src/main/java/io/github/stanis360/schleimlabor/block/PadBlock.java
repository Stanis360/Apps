package io.github.stanis360.schleimlabor.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Das Sprungkissen wirft alles nach oben und fängt jeden Sturz auf. */
public final class PadBlock extends Block {
    public static final IntegerProperty POWER = IntegerProperty.create("power", 1, 5);
    private static final MapCodec<PadBlock> CODEC = simpleCodec(PadBlock::new);
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 6, 16);
    /** Anfangstempo für rund 3, 6, 10, 16 und 24 Blöcke Höhe. */
    private static final double[] LIFT = {0.75, 1.05, 1.4, 1.85, 2.35};

    public PadBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(POWER, 2));
    }

    @Override
    protected MapCodec<PadBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWER);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return !level.getBlockState(pos.below()).isAir();
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return side == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            BlockState next = state.cycle(POWER);
            level.setBlock(pos, next, UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.BLOCKS, 1, 0.8f + next.getValue(POWER) * 0.15f);
            player.displayClientMessage(Component.translatable("message.schleimlabor.pad", next.getValue(POWER)), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float distance) {
        entity.causeFallDamage(distance, 0, level.damageSources().fall());
    }

    @Override
    public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
        if (entity.isSuppressingBounce()) {
            super.updateEntityAfterFallOn(level, entity);
        } else {
            launch(level.getBlockState(entity.blockPosition()), entity);
        }
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!entity.isSteppingCarefully() && !entity.isSuppressingBounce()) {
            launch(state, entity);
            level.playSound(entity instanceof Player player ? player : null, pos, SoundEvents.SLIME_JUMP, SoundSource.BLOCKS, 0.6f, 1.2f);
        }
        super.stepOn(level, pos, state, entity);
    }

    private static void launch(BlockState state, Entity entity) {
        Vec3 motion = entity.getDeltaMovement();
        int power = state.hasProperty(POWER) ? state.getValue(POWER) : 2;
        entity.setDeltaMovement(motion.x, LIFT[power - 1], motion.z);
        entity.resetFallDistance();
    }
}
