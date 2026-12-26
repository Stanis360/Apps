package io.github.stanis360.wolkenweide.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.wolkenweide.PastureConfig;
import io.github.stanis360.wolkenweide.block.AnchorBlockEntity;
import io.github.stanis360.wolkenweide.item.AnimalItem;
import io.github.stanis360.wolkenweide.logic.PastureMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Zeichnet die Wolke, das Seil und alles, was daran hinauf und herunter wandert. */
final class AnchorRenderer implements BlockEntityRenderer<AnchorBlockEntity> {
    private static final int ANIMAL_RANGE = 72;
    private static final int LOAD_RANGE = 64;
    private static final float ROPE = 0.055f;

    static boolean bringsAnimal(AnchorBlockEntity.Load load) {
        return load.up() && load.stack().getItem() instanceof AnimalItem;
    }

    @Override
    public void render(AnchorBlockEntity anchor, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = anchor.getLevel();
        if (level == null) {
            return;
        }
        long now = level.getGameTime();
        PastureView view = PastureView.of(anchor);
        view.update(now);
        float time = now % 1_000_000 + partialTick + Math.floorMod(anchor.getBlockPos().asLong() * 37, 500);
        Vector3f cloud = new Vector3f(0.5f + anchor.shiftX() + 0.3f * Mth.sin(time * 0.013f), anchor.height() + 0.22f * Mth.sin(time * 0.021f),
                0.5f + anchor.shiftZ() + 0.3f * Mth.cos(time * 0.011f));
        BlockPos above = anchor.getBlockPos().offset(anchor.shiftX(), anchor.height() + 1, anchor.shiftZ());
        int high = LevelRenderer.getLightColor(level, above);
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        BlockPos home = anchor.getBlockPos();
        double distance = camera.distanceTo(new Vec3(home.getX() + cloud.x, home.getY() + cloud.y, home.getZ() + cloud.z));

        pose.pushPose();
        pose.translate(cloud.x, cloud.y, cloud.z);
        view.draw(pose, buffers, high, partialTick, time, PastureConfig.SHOW_ANIMALS.get() && distance < ANIMAL_RANGE);
        pose.popPose();

        Vector3f from = new Vector3f(0.5f, 0.62f, 0.5f);
        Vector3f to = new Vector3f(cloud.x, cloud.y + view.mesh().bottom + 0.3f, cloud.z);
        VertexConsumer out = buffers.getBuffer(Boxes.TYPE);
        // Unten gilt das Licht am Anker, oben das an der Wolke.
        rope(pose.last(), out, from, to, light, high, time);
        float length = from.distance(to);
        int travel = travel(length);
        anchor.loads.removeIf(load -> now - load.start() > travel || now < load.start());
        if (camera.distanceTo(Vec3.atCenterOf(home)) < LOAD_RANGE) {
            for (AnchorBlockEntity.Load load : anchor.loads) {
                float t = Mth.clamp((now - load.start() + partialTick) / travel, 0, 1);
                t = load.up() ? t : 1 - t;
                Vector3f at = along(from, to, t, time);
                float swing = Mth.sin(time * 0.15f + load.start()) * 12;
                pose.pushPose();
                pose.translate(at.x, at.y, at.z);
                pose.mulPose(Axis.YP.rotationDegrees(time * 3));
                pose.mulPose(Axis.ZP.rotationDegrees(swing));
                VertexConsumer knots = buffers.getBuffer(Boxes.TYPE);
                Boxes.box(pose.last(), knots, 0x8A6A3E, t < 0.5f ? light : high, -0.08f, -0.05f, -0.08f, 0.08f, 0.1f, 0.08f);
                boolean animal = load.stack().getItem() instanceof AnimalItem;
                float size = animal ? 1.5f : 0.7f;
                pose.translate(0, animal ? -0.7f : -0.36f, 0);
                pose.scale(size, size, size);
                Minecraft.getInstance().getItemRenderer().renderStatic(load.stack(), animal ? ItemDisplayContext.NONE : ItemDisplayContext.FIXED,
                        Math.max(t < 0.5f ? light : high, LightTexture.pack(4, 0)), OverlayTexture.NO_OVERLAY, pose, buffers, level, 0);
                pose.popPose();
            }
        }
    }

    static int travel(float length) {
        return 24 + (int) (length * 2.2f);
    }

    /** Ein Punkt am Seil, 0 am Anker, 1 an der Wolke. Schräg gespannt hängt es etwas durch. */
    private static Vector3f along(Vector3f from, Vector3f to, float t, float time) {
        float flat = Mth.sqrt(Mth.square(to.x - from.x) + Mth.square(to.z - from.z));
        float belly = 4 * t * (1 - t);
        Vector3f p = new Vector3f(from).lerp(to, t);
        p.y -= belly * flat * 0.12f;
        p.x += belly * 0.1f * Mth.sin(time * 0.05f + t * 4);
        p.z += belly * 0.1f * Mth.cos(time * 0.043f + t * 4);
        return p;
    }

    private static void rope(PoseStack.Pose pose, VertexConsumer out, Vector3f from, Vector3f to, int low, int high, float time) {
        int parts = Mth.clamp((int) (from.distance(to) * 3), 6, 180);
        Vector3f last = along(from, to, 0, time);
        for (int i = 1; i <= parts; i++) {
            float t = i / (float) parts;
            Vector3f next = along(from, to, t, time);
            int color = 0xFF000000 | (i % 2 == 0 ? 0xD9B878 : 0xB08B4E);
            int light = LightTexture.pack((int) Mth.lerp(t, LightTexture.block(low), LightTexture.block(high)), (int) Mth.lerp(t, LightTexture.sky(low), LightTexture.sky(high)));
            Vector3f[] a = ring(last);
            Vector3f[] b = ring(next);
            Boxes.quad(pose, out, color, light, a[0], a[1], b[1], b[0], 0, 0, -1);
            Boxes.quad(pose, out, color, light, a[1], a[2], b[2], b[1], 1, 0, 0);
            Boxes.quad(pose, out, color, light, a[2], a[3], b[3], b[2], 0, 0, 1);
            Boxes.quad(pose, out, color, light, a[3], a[0], b[0], b[3], -1, 0, 0);
            last = next;
        }
    }

    private static Vector3f[] ring(Vector3f p) {
        return new Vector3f[] {new Vector3f(p).add(-ROPE, 0, -ROPE), new Vector3f(p).add(ROPE, 0, -ROPE), new Vector3f(p).add(ROPE, 0, ROPE), new Vector3f(p).add(-ROPE, 0, ROPE)};
    }

    @Override
    public boolean shouldRenderOffScreen(AnchorBlockEntity anchor) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return PastureConfig.DISTANCE.get();
    }

    @Override
    public AABB getRenderBoundingBox(AnchorBlockEntity anchor) {
        float wide = PastureMath.radius(anchor.tier()) + 3;
        AABB cloud = new AABB(anchor.getBlockPos().offset(anchor.shiftX(), anchor.height(), anchor.shiftZ())).inflate(wide, wide * 0.6 + 1, wide);
        return cloud.minmax(new AABB(anchor.getBlockPos()));
    }
}
