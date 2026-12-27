package io.github.stanis360.sternweber.beast;

import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.logic.BeastKind;
import io.github.stanis360.sternweber.logic.BeastMath;
import io.github.stanis360.sternweber.logic.BeastRole;
import io.github.stanis360.sternweber.logic.StarColor;
import io.github.stanis360.sternweber.logic.StarMath;
import io.github.stanis360.sternweber.magic.Zap;
import io.github.stanis360.sternweber.net.FxPayload;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Bewacht seine Plätze. Monster zerfallen zu Sternenstaub, ohne Beute, damit nichts herumliegt. */
final class Lion extends Beast {
    private static final int PAUSE_TICKS = 10;

    @Nullable
    private LivingEntity prey;
    private int pause;
    private int calm;

    Lion() {
        super(BeastKind.LION);
    }

    @Override
    Gait gait() {
        return Gait.WALK;
    }

    @Override
    boolean chases() {
        return true;
    }

    @Override
    boolean fits(ServerLevel level, BlockPos pos, Direction side, BeastRole role) {
        return true;
    }

    private static boolean isPrey(LivingEntity entity) {
        return Zap.isEnemy(entity) && !entity.hasCustomName();
    }

    @Override
    Vec3 plan(ServerLevel level, LoomBlockEntity loom) {
        status = "waits";
        if (places().isEmpty()) {
            status = "no_places";
            return null;
        }
        int radius = BeastMath.guardRadius(level());
        Vec3 from = position() == null ? Vec3.atCenterOf(places().getFirst().pos()) : position();
        prey = null;
        for (Place place : places()) {
            if (!level.isLoaded(place.pos())) {
                continue;
            }
            LivingEntity near = level.getEntitiesOfClass(LivingEntity.class, new AABB(place.pos()).inflate(radius, Math.min(radius, 16), radius), Lion::isPrey)
                    .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(from))).orElse(null);
            if (near != null && (prey == null || near.distanceToSqr(from) < prey.distanceToSqr(from))) {
                prey = near;
            }
        }
        if (prey != null) {
            calm = 0;
            return prey.position();
        }
        // Ohne Monster dreht er noch eine Weile seine Runde von Platz zu Platz und geht dann an den Himmel.
        Place place = places().get(calm / 48 % places().size());
        return calm > 600 || !level.isLoaded(place.pos()) ? null : beside(level, place);
    }

    @Override
    boolean arrived(ServerLevel level, LoomBlockEntity loom) {
        if (prey == null) {
            return ++calm % 12 == 0;
        }
        if (!isPrey(prey) || position() == null) {
            return true;
        }
        if (prey.distanceToSqr(position()) > 4) {
            return true;
        }
        if (--pause > 0) {
            return false;
        }
        pause = PAUSE_TICKS;
        if (!pay(loom)) {
            return true;
        }
        Vec3 at = prey.position().add(0, prey.getBbHeight() * 0.5, 0);
        float damage = StarMath.zapDamage(level() + 2);
        FxPayload.send(level, FxPayload.Kind.NOVA, StarColor.GOLD, at, at.add(0, 0.2, 0), 10);
        level.playSound(null, prey.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.NEUTRAL, 0.8f, 0.7f);
        if (prey.getHealth() <= damage) {
            prey.discard();
            return true;
        }
        prey.hurt(level.damageSources().magic(), damage);
        return false;
    }
}
