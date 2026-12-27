package io.github.stanis360.leviathan.client;

import io.github.stanis360.leviathan.LevConfig;
import io.github.stanis360.leviathan.block.CraneEntity;
import io.github.stanis360.leviathan.body.Species;
import io.github.stanis360.leviathan.logic.LevMath;
import io.github.stanis360.leviathan.logic.Taste;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Wilde Leviathane unter einem Kran. Sie sind nur gezeichnet, ihre Bahnen hängen allein von der Zeit ab. */
final class Swimmers {
    record Swimmer(Species species, Vec3 position, float yaw, float roll, float size, float swim) {}

    private Swimmers() {}

    static int count(CraneEntity crane) {
        return Math.max(LevConfig.WILD.get(), crane.phase() == CraneEntity.Phase.WAITING ? 1 : 0);
    }

    private static float random(long seed, int salt) {
        long h = (seed ^ salt * 0x9E3779B97F4A7C15L) * 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        h *= 0x94D049BB133111EBL;
        return (h >>> 40) / (float) (1 << 24);
    }

    /** Position in der Welt. Nummer 0 kreist neugierig um den Köder, die anderen ziehen weitere Bahnen. */
    static Swimmer at(CraneEntity crane, int index, double time) {
        long seed = crane.getBlockPos().asLong() * 31 + index * 977L;
        int zone = crane.target().zone;
        Species species = index == 0 ? crane.target() : Species.of(zone, Taste.values()[Math.floorMod((int) (random(seed, 1) * 97), 3)]);
        double length = species.body().length() * species.scale;
        float size = 0.8f + random(seed, 2) * 0.35f;
        double near = 2.5 + length * 0.42;
        double radius = index == 0 ? near : near + 5 + random(seed, 3) * (18 + zone * 5);
        double pace = (0.055 + 0.03 * random(seed, 4)) * (random(seed, 5) < 0.5 ? 1 : -1);
        double angle = random(seed, 6) * Math.PI * 2 + time * pace / Math.sqrt(radius);
        double oval = 0.7 + 0.5 * random(seed, 7);
        double depth = LevMath.depth(zone) + (index == 0 ? 1.5 : (random(seed, 8) - 0.35) * (10 + zone * 3)) + Math.sin(time * 0.012 + index * 2) * 1.6;
        Vec3 hub = crane.tip(3);
        Vec3 position = new Vec3(hub.x + Math.cos(angle) * radius, hub.y - depth, hub.z + Math.sin(angle) * radius * oval);
        double turn = Math.signum(pace);
        double dx = -Math.sin(angle) * turn;
        double dz = Math.cos(angle) * oval * turn;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float swim = (float) (time * 0.17 / (0.75 + 0.035 * length) + index * 1.7);
        return new Swimmer(species, position, yaw, (float) (turn * Mth.clamp(60 / radius, 2, 14)), size, swim);
    }
}
