package io.github.stanis360.sternweber.beast;

import io.github.stanis360.sternweber.Config;
import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.logic.BeastKind;
import io.github.stanis360.sternweber.logic.BeastMath;
import io.github.stanis360.sternweber.logic.BeastRole;
import io.github.stanis360.sternweber.magic.Accelerator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Hüpft von Maschine zu Maschine. Die, auf der er sitzt, läuft viel schneller. */
final class Hare extends Beast {
    private static final int SIT_TICKS = 40;
    /** Er sitzt immer nur auf einer Maschine, darum darf er mehr als eine Sanduhr. */
    private static final int CAP_FACTOR = 3;

    @Nullable
    private Place target;
    private int next;
    private int sitting;

    Hare() {
        super(BeastKind.HARE);
    }

    @Override
    Gait gait() {
        return Gait.HOP;
    }

    @Override
    boolean fits(ServerLevel level, BlockPos pos, Direction side, BeastRole role) {
        BlockEntity machine = level.getBlockEntity(pos);
        return machine != null && Accelerator.canSpeedUp(level, machine);
    }

    private static boolean busy(ServerLevel level, BlockPos pos) {
        BlockEntity machine = level.getBlockEntity(pos);
        return machine != null && Accelerator.canSpeedUp(level, machine)
                && machine.getBlockState().getOptionalValue(BlockStateProperties.LIT).orElse(true);
    }

    @Override
    Vec3 plan(ServerLevel level, LoomBlockEntity loom) {
        List<Place> all = places();
        status = all.isEmpty() ? "no_places" : "waits";
        for (int i = 0; i < all.size(); i++) {
            Place place = all.get((next + i) % all.size());
            ServerLevel there = place.level(level.getServer());
            if (there != null && busy(there, place.pos())) {
                next = (next + i) % all.size() + 1;
                target = place;
                sitting = 0;
                return onTop(there, place);
            }
        }
        return null;
    }

    @Override
    boolean arrived(ServerLevel level, LoomBlockEntity loom) {
        if (target == null || !level.isLoaded(target.pos()) || !busy(level, target.pos())) {
            return true;
        }
        if (sitting == 0) {
            if (!pay(loom)) {
                return true;
            }
            sparkle(level, onTop(level, target));
        }
        Accelerator.speedUp(level, target.pos(), Math.min(BeastMath.hareTicks(level()), Config.MAX_EXTRA_TICKS.get() * CAP_FACTOR));
        // Mit nur einem Platz bleibt er einfach sitzen.
        if (++sitting >= SIT_TICKS) {
            sitting = 0;
            return places().size() > 1;
        }
        return false;
    }
}
