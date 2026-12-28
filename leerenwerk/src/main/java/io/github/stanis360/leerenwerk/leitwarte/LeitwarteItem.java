package io.github.stanis360.leerenwerk.leitwarte;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Klickt man mit einem Bildschirm auf einen fertigen, wächst der zur angeklickten Seite hin weiter. */
final class LeitwarteItem extends BlockItem {
    LeitwarteItem(Block block, Properties p) {
        super(block, p);
    }

    @Nullable
    @Override
    public BlockPlaceContext updatePlacementContext(BlockPlaceContext ctx) {
        Level level = ctx.getLevel();
        Direction seite = ctx.getClickedFace();
        BlockPos geklickt = ctx.replacingClickedOnBlock() ? ctx.getClickedPos() : ctx.getClickedPos().relative(seite.getOpposite());
        BlockState s = level.getBlockState(geklickt);
        if (!s.is(getBlock()) || s.getValue(LeitwarteBlock.FACING) != seite) {
            return ctx;
        }
        Direction rechts = Verbund.rechts(seite);
        Vec3 stelle = ctx.getClickLocation().subtract(Vec3.atCenterOf(geklickt));
        double quer = stelle.x * rechts.getStepX() + stelle.z * rechts.getStepZ();
        Direction hin = Math.abs(quer) > Math.abs(stelle.y) ? quer > 0 ? rechts : rechts.getOpposite() : stelle.y > 0 ? Direction.UP : Direction.DOWN;
        BlockPos frei = geklickt;
        for (int i = 0; i < Kacheln.BREIT; i++) {
            frei = frei.relative(hin);
            BlockState dort = level.getBlockState(frei);
            if (!dort.is(getBlock()) || dort.getValue(LeitwarteBlock.FACING) != seite) {
                // Zeigt auf den Bildschirm daneben, damit der neue dieselbe Richtung übernimmt.
                BlockPlaceContext neu = BlockPlaceContext.at(ctx, frei, hin);
                return neu.canPlace() && neu.getClickedPos().equals(frei) ? neu : null;
            }
        }
        return null;
    }
}
