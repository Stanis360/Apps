package io.github.stanis360.bunkerwerk.zentrale;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class KommandopultBlock extends ZentralenBlock {
    public KommandopultBlock(Properties p) {
        super(p);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
        return new KommandopultBE(pos, s);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
        if (p instanceof ServerPlayer sp && l.getBlockEntity(pos) instanceof KommandopultBE be) {
            be.oeffnen(sp);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    @Override
    protected void onRemove(BlockState s, Level l, BlockPos pos, BlockState neu, boolean m) {
        if (!s.is(neu.getBlock()) && l.getBlockEntity(pos) instanceof KommandopultBE be) {
            be.vorrat.abbrechen();
        }
        super.onRemove(s, l, pos, neu, m);
    }
}
