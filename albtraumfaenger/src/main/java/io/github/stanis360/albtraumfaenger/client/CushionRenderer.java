package io.github.stanis360.albtraumfaenger.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.stanis360.albtraumfaenger.block.CushionBlockEntity;
import io.github.stanis360.albtraumfaenger.logic.Fear;
import io.github.stanis360.albtraumfaenger.logic.Nightmare;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

/** Der gezähmte Albtraum schwebt über seinem Kissen und schaut dem nächsten Spieler nach. */
final class CushionRenderer implements BlockEntityRenderer<CushionBlockEntity> {
    private static final float SIZE = 0.62f;
    private static final double WATCH_RANGE = 10;
    private static final int THREAD_PARTS = 24;

    @Override
    public void render(CushionBlockEntity cushion, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Nightmare nightmare = cushion.nightmare();
        Level level = cushion.getLevel();
        if (nightmare == null || level == null) {
            return;
        }
        BlockPos pos = cushion.getBlockPos();
        float time = level.getGameTime() % 240000 + partialTick + Math.floorMod(pos.hashCode(), 500);
        float yaw = time * 0.8f % 360;
        Player player = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, WATCH_RANGE, false);
        if (player != null) {
            double x = Mth.lerp(partialTick, player.xo, player.getX()) - pos.getX() - 0.5;
            double z = Mth.lerp(partialTick, player.zo, player.getZ()) - pos.getZ() - 0.5;
            yaw = (float) (Mth.atan2(x, z) * Mth.RAD_TO_DEG);
        }
        Pen pen = new Pen(pose, buffers, NightmareRenderer.dreamLight(light));
        if (nightmare.has(Fear.HEIGHT) && cushion.target() != null) {
            thread(pen, pos, cushion.target(), time);
        }
        pen.push();
        pen.move(0.5f, 0.92f + 0.05f * Mth.sin(time * 0.07f), 0.5f);
        pen.turnY(yaw);
        pen.turnZ(4 * Mth.sin(time * 0.05f));
        Creature.draw(pen, nightmare.fears(), Creature.Mood.TAME, time, SIZE);
        pen.pop();
    }

    /** Leuchtender Faden im Bogen zum Ziel, auf dem kleine Bündel wandern. Nur sichtbar, wenn man einen Traumfaden hält. */
    private static void thread(Pen pen, BlockPos from, BlockPos to, float time) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !(player.getMainHandItem().getItem() instanceof io.github.stanis360.albtraumfaenger.item.ThreadItem)) {
            return;
        }
        Vector3f end = new Vector3f(to.getX() - from.getX(), to.getY() - from.getY(), to.getZ() - from.getZ());
        Vector3f last = null;
        for (int i = 0; i <= THREAD_PARTS; i++) {
            Vector3f now = arc(end, i / (float) THREAD_PARTS);
            if (last != null) {
                pen.rod("thread", last, now, 0.04f, Pen.mix(0xE6DAFF, Fear.HEIGHT.color, 0.5f + 0.5f * Mth.sin(time * 0.2f - i * 0.6f)), true);
            }
            last = now;
        }
        for (int i = 0; i < 3; i++) {
            Vector3f at = arc(end, Mth.frac(time * 0.012f + i / 3f));
            pen.glow("eye", at.x, at.y, at.z, 0.16f, 0.16f, 0.16f, 0xFFFFFF);
            pen.halo(at.x, at.y, at.z, 0.5f, Fear.HEIGHT.color, 0.8f);
        }
    }

    private static Vector3f arc(Vector3f end, float t) {
        float lift = Math.min(6, end.length() * 0.18f) * Mth.sin(t * Mth.PI);
        return new Vector3f(0.5f + end.x * t, 1 + end.y * t + lift, 0.5f + end.z * t);
    }

    @Override
    public AABB getRenderBoundingBox(CushionBlockEntity cushion) {
        AABB box = new AABB(cushion.getBlockPos()).inflate(1);
        return cushion.target() == null ? box : box.minmax(new AABB(cushion.target())).inflate(0, 6, 0);
    }
}
