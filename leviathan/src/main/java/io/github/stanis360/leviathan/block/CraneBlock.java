package io.github.stanis360.leviathan.block;

import io.github.stanis360.leviathan.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;

public final class CraneBlock extends MachineBlock {
    public CraneBlock(Properties properties) {
        super(properties, ModContent.CRANE_ENTITY, Shapes.or(Block.box(0, 0, 0, 16, 5, 16), Block.box(2, 5, 2, 14, 22, 14)));
    }

    /** Zappelt der Köder, ist ein Klick der Anschlag. Sonst öffnet sich das Menü. */
    @Override
    protected void use(MachineEntity machine, Player player) {
        CraneEntity crane = (CraneEntity) machine;
        if (crane.phase() == CraneEntity.Phase.BITE || player.isSecondaryUseActive() && crane.phase() == CraneEntity.Phase.IDLE) {
            crane.act();
        } else {
            super.use(machine, player);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock()) && level.getBlockEntity(pos) instanceof CraneEntity crane) {
            crane.letGo();
        }
        super.onRemove(state, level, pos, now, moved);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level.getBlockEntity(pos) instanceof CraneEntity crane) {
            crane.letGo();
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}
