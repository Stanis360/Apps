package io.github.stanis360.leerenwerk.anlage;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** Der Heliostat hat kein Menü, ein Klick sagt, welcher Turm ihn benutzt. */
public final class HeliostatBlock extends AnlagenBlock {
    public HeliostatBlock(Properties p) {
        super(HeliostatBE::new, p);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> typ) {
        return null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof HeliostatBE be) {
            BlockPos t = be.turm();
            Component text = !be.himmel() ? Component.translatable("leerenwerk.heliostat.himmel") : t == null ? Component.translatable("leerenwerk.heliostat.frei")
                    : Component.translatable("leerenwerk.heliostat.turm", t.getX(), t.getY(), t.getZ(), (int) Math.round(Math.sqrt(t.distSqr(pos))));
            player.displayClientMessage(text, true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return false;
    }
}
