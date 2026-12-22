package io.github.stanis360.sternweber.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.sternweber.logic.StarColor;
import io.github.stanis360.sternweber.net.FxPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Kurze Effekte in der Welt: Strahlen, Sternschnuppen und Lichtringe. */
public final class SkyFx {
    private static final int LIMIT = 200;
    private static final int RING_PARTS = 40;
    private static final List<Fx> RUNNING = new ArrayList<>();

    private record Fx(FxPayload data, long born, long seed) {}

    private SkyFx() {}

    public static void add(FxPayload payload) {
        var level = Minecraft.getInstance().level;
        if (level != null && RUNNING.size() < LIMIT) {
            RUNNING.add(new Fx(payload, level.getGameTime(), level.random.nextLong()));
        }
    }

    static void clear() {
        RUNNING.clear();
    }

    static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || RUNNING.isEmpty() || mc.level == null) {
            return;
        }
        float now = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        long time = mc.level.getGameTime();
        RUNNING.removeIf(fx -> time - fx.born > fx.data.ticks() || time < fx.born);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        for (Fx fx : RUNNING) {
            float t = Math.min(1, (time - fx.born + now) / fx.data.ticks());
            switch (fx.data.kind()) {
                case BOLT -> bolt(pose.last(), buffers.getBuffer(Draw.GLOW), fx, t);
                case STAR -> fallingStar(pose, buffers, fx.data, t, time + now);
                case NOVA -> nova(pose.last(), buffers.getBuffer(Draw.GLOW), fx.data, t);
            }
        }
        pose.popPose();
        buffers.endBatch(Draw.GLOW);
        buffers.endBatch(Draw.SOLID);
    }

    private static void bolt(PoseStack.Pose pose, VertexConsumer out, Fx fx, float t) {
        Random random = new Random(fx.seed);
        Vec3 from = fx.data.from();
        Vec3 end = fx.data.to();
        int steps = Math.clamp((int) (from.distanceTo(end) / 1.8), 3, 40);
        float fade = 1 - t * t;
        for (int i = 1; i <= steps; i++) {
            Vec3 to = fx.data.from().lerp(end, i / (double) steps);
            if (i < steps) {
                to = to.add((random.nextDouble() - 0.5) * 0.9, (random.nextDouble() - 0.5) * 0.9, (random.nextDouble() - 0.5) * 0.9);
            }
            Draw.beam(pose, out, from, to, i == 1 ? 0.02 : 0.09, 0.09, fx.data.color().rgb, fade * 0.55f, fade * 0.55f);
            Draw.beam(pose, out, from, to, i == 1 ? 0.005 : 0.03, 0.03, Draw.WHITE, fade, fade);
            from = to;
        }
    }

    private static void fallingStar(PoseStack pose, MultiBufferSource buffers, FxPayload data, float t, float time) {
        float eased = t * t;
        Vec3 head = data.from().lerp(data.to(), eased);
        Vec3 tail = data.from().lerp(data.to(), Math.max(0, eased - 0.22));
        Vec3 middle = tail.lerp(head, 0.6);
        double distance = data.from().distanceTo(data.to());
        double width = Math.min(0.5, distance * 0.009) * (1.3 - 0.9 * t);
        VertexConsumer glow = buffers.getBuffer(Draw.GLOW);
        Draw.beam(pose.last(), glow, tail, head, 0, width * 1.2, data.color().rgb, 0, 0.6f);
        Draw.beam(pose.last(), glow, middle, head, 0, width * 0.7, Draw.WHITE, 0, 0.9f);
        pose.pushPose();
        pose.translate(head.x, head.y, head.z);
        Draw.halo(pose, glow, Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation(), (float) width * 4, data.color().rgb, 1.2f);
        SkyRenderer.star(pose, buffers.getBuffer(Draw.SOLID), (float) width * 1.4f, data.color().rgb, time * 14);
        pose.popPose();
    }

    private static void nova(PoseStack.Pose pose, VertexConsumer out, FxPayload data, float t) {
        double radius = data.ticks() * 0.28 * (1 - (1 - t) * (1 - t));
        float fade = 1 - t;
        double height = 0.02 + data.ticks() * 0.003;
        int rgb = data.color() == StarColor.WHITE ? 0xBFD8FF : data.color().rgb;
        for (int i = 0; i < RING_PARTS; i++) {
            Vec3 a = ring(data.to(), radius, i);
            Vec3 b = ring(data.to(), radius, i + 1);
            Draw.beam(pose, out, a, b, height, height, rgb, fade * 0.5f, fade * 0.5f);
            Draw.beam(pose, out, a, b, height * 0.35, height * 0.35, Draw.WHITE, fade * 0.8f, fade * 0.8f);
        }
    }

    private static Vec3 ring(Vec3 center, double radius, int part) {
        double angle = Math.PI * 2 * part / RING_PARTS;
        return center.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
    }
}
