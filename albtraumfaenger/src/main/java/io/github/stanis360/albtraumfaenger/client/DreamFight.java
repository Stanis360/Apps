package io.github.stanis360.albtraumfaenger.client;

import io.github.stanis360.albtraumfaenger.entity.NightmareEntity;
import io.github.stanis360.albtraumfaenger.entity.OmenEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Was der eigene Kampf gerade für Bild und Bewegung bedeutet. Wird einmal je Tick aufgefrischt. */
final class DreamFight {
    /** So stark zieht das Maul. Rennen reicht, um zu entkommen, Gehen gerade so. */
    private static final double PULL = 0.045;
    private static final double PULL_RANGE = 14;
    private static final double SEARCH = 64;
    private static final int SCARE_TICKS = 24;

    @Nullable
    private static NightmareEntity nightmare;
    @Nullable
    private static OmenEntity omen;
    private static float sky;
    private static float lastSky;
    private static int courage;
    private static int scare;

    private DreamFight() {}

    static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.isPaused()) {
            if (player == null) {
                nightmare = null;
                omen = null;
                sky = lastSky = 0;
            }
            return;
        }
        NightmareEntity found = null;
        OmenEntity sign = null;
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof NightmareEntity candidate && candidate.isDreamer(player) && candidate.distanceTo(player) < SEARCH
                    && (candidate.state() == NightmareEntity.State.AWAKE || candidate.state() == NightmareEntity.State.BEATEN)) {
                found = candidate;
            } else if (entity instanceof OmenEntity candidate && candidate.isTarget(player)) {
                sign = candidate;
                if (candidate.kind() == OmenEntity.Kind.MAW) {
                    pull(player, candidate);
                }
            }
        }
        nightmare = found;
        omen = sign;
        boolean fighting = found != null && found.state() == NightmareEntity.State.AWAKE;
        lastSky = sky;
        sky = Mth.clamp(sky + (fighting ? 0.04f : -0.025f), 0, 1);
        scare = Math.max(0, scare - 1);
        if (fighting) {
            if (found.courage() < courage) {
                scare = SCARE_TICKS;
            }
            courage = found.courage();
        } else {
            courage = 0;
        }
    }

    private static void pull(LocalPlayer player, OmenEntity maw) {
        Vec3 way = maw.position().subtract(player.position()).multiply(1, 0, 1);
        double distance = way.length();
        if (distance > 0.3 && distance < PULL_RANGE && maw.tickCount > 8 && !player.isSpectator()) {
            player.setDeltaMovement(player.getDeltaMovement().add(way.scale(PULL * (player.onGround() ? 1 : 0.35) / distance)));
        }
    }

    @Nullable
    static NightmareEntity nightmare() {
        return nightmare;
    }

    @Nullable
    static OmenEntity omen() {
        return omen;
    }

    static float sky(float partialTick) {
        float t = Mth.lerp(partialTick, lastSky, sky);
        return t * t * (3 - 2 * t);
    }

    static float scare(float partialTick) {
        return Math.max(0, scare - partialTick) / SCARE_TICKS;
    }
}
