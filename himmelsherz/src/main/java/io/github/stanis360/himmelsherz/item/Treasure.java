package io.github.stanis360.himmelsherz.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Schutz für hingeworfene Gegenstände, in denen viele Stunden stecken: Nichts, Lava und Zeit können ihnen nichts anhaben. */
final class Treasure {
    private static final int BELOW_WORLD = 8;
    /** So alt macht {@link ItemEntity#makeFakeItem()} seine Kopien. Echte werden es nie, sie altern hier nicht. */
    private static final int SHOW_AGE = 5999;

    private Treasure() {}

    static void protect(ItemEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        if (entity.getAge() >= SHOW_AGE) {
            // Der Befehl /give wirft zur Zierde eine Kopie hin, die gleich wieder verschwinden soll.
            return;
        }
        entity.setInvulnerable(true);
        entity.setUnlimitedLifetime();
        if (entity.getY() > level.getMinBuildHeight() - BELOW_WORLD) {
            return;
        }
        Player player = level.getNearestPlayer(entity.getX(), entity.getY(), entity.getZ(), -1, p -> p.isAlive() && p.getY() > level.getMinBuildHeight());
        Vec3 target = player != null ? player.position().add(0, 1, 0) : Vec3.atBottomCenterOf(level.getSharedSpawnPos().above());
        entity.teleportTo(target.x, target.y, target.z);
        entity.setDeltaMovement(Vec3.ZERO);
        entity.setNoGravity(true);
    }
}
