package io.github.stanis360.sternweber.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.sternweber.net.FxPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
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
            if (payload.kind() == FxPayload.Kind.NOVA) {
                // Kleine Ringe der Sternentiere kommen oft, die sprühen nur ein bisschen.
                sparks(payload, payload.ticks() < 8 ? 4 : 24, payload.ticks() < 8 ? 0.05 : 0.16, true);
            }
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
        RUNNING.removeIf(fx -> {
            boolean over = time - fx.born > fx.data.ticks();
            if (over && fx.data.kind() == FxPayload.Kind.STAR) {
                sparks(fx.data, 8, 0.05, false);
            }
            return over || time < fx.born;
        });
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        for (Fx fx : RUNNING) {
            float t = Math.min(1, (time - fx.born + now) / fx.data.ticks());
            switch (fx.data.kind()) {
                case BOLT -> bolt(pose.last(), buffers.getBuffer(Draw.GLOW), camera, fx, t);
                case STAR -> fallingStar(pose, buffers, camera, fx.data, t, time + now);
                case BEAM -> beam(pose.last(), buffers.getBuffer(Draw.GLOW), camera, fx.data, t);
                case NOVA -> nova(pose.last(), buffers.getBuffer(Draw.GLOW), camera, fx.data, t);
            }
        }
        pose.popPose();
        buffers.endBatch(Draw.GLOW);
        buffers.endBatch(Draw.SOLID);
    }

    private static void bolt(PoseStack.Pose pose, VertexConsumer out, Vec3 eye, Fx fx, float t) {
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
            Draw.ribbon(pose, out, from, to, eye, i == 1 ? 0.04 : 0.22, 0.22, SkyRenderer.glowColor(fx.data.color()), fade * 0.8f, fade * 0.8f);
            Draw.ribbon(pose, out, from, to, eye, i == 1 ? 0.01 : 0.07, 0.07, Draw.WHITE, fade, fade);
            from = to;
        }
    }

    /** Gerader Strahl, dessen Farbe von einem Stern des Zaubers zum nächsten wechselt. */
    private static void beam(PoseStack.Pose pose, VertexConsumer out, Vec3 eye, FxPayload data, float t) {
        int parts = 8;
        float fade = 1 - t * t;
        double width = 0.3 * (1 - 0.5 * t);
        for (int i = 0; i < parts; i++) {
            Vec3 a = data.from().lerp(data.to(), i / (double) parts);
            Vec3 b = data.from().lerp(data.to(), (i + 1) / (double) parts);
            int rgb = Draw.mix(SkyRenderer.glowColor(data.color()), SkyRenderer.glowColor(data.end()), i / (float) parts);
            // Direkt vor dem Auge wäre der Strahl sonst ein breiter Keil.
            double start = width * Math.clamp(a.distanceTo(eye) / 6 - 0.15, 0.02, 1);
            double end = width * Math.clamp(b.distanceTo(eye) / 6 - 0.15, 0.02, 1);
            Draw.ribbon(pose, out, a, b, eye, start, end, rgb, fade * 0.9f, fade * 0.9f);
            Draw.ribbon(pose, out, a, b, eye, start * 0.28, end * 0.28, Draw.WHITE, fade * 0.8f, fade * 0.8f);
        }
    }

    private static void fallingStar(PoseStack pose, MultiBufferSource buffers, Vec3 eye, FxPayload data, float t, float time) {
        float eased = t * t;
        Vec3 head = data.from().lerp(data.to(), eased);
        Vec3 tail = data.from().lerp(data.to(), Math.max(0, eased - 0.22));
        Vec3 middle = tail.lerp(head, 0.6);
        double distance = data.from().distanceTo(data.to());
        double width = Math.min(0.5, distance * 0.009) * (1.3 - 0.9 * t);
        VertexConsumer glow = buffers.getBuffer(Draw.GLOW);
        int rgb = SkyRenderer.glowColor(data.color());
        Draw.ribbon(pose.last(), glow, tail, head, eye, 0, width * 2.2, rgb, 0, 0.8f);
        Draw.ribbon(pose.last(), glow, middle, head, eye, 0, width * 0.7, Draw.WHITE, 0, 0.8f);
        pose.pushPose();
        pose.translate(head.x, head.y, head.z);
        Draw.halo(pose, glow, Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation(), (float) width * 4, rgb, 1);
        SkyRenderer.star(pose, buffers.getBuffer(Draw.SOLID), (float) width * 1.4f, data.color().rgb, time * 14);
        pose.popPose();
    }

    private static void nova(PoseStack.Pose pose, VertexConsumer out, Vec3 eye, FxPayload data, float t) {
        double radius = data.ticks() * 0.28 * (1 - (1 - t) * (1 - t));
        float fade = 1 - t;
        double height = 0.1 + data.ticks() * 0.012;
        int rgb = SkyRenderer.glowColor(data.color());
        for (int i = 0; i < RING_PARTS; i++) {
            Vec3 a = ring(data.to(), radius, i);
            Vec3 b = ring(data.to(), radius, i + 1);
            Draw.ribbon(pose, out, a, b, eye, height, height, rgb, fade * 0.8f, fade * 0.8f);
            Draw.ribbon(pose, out, a, b, eye, height * 0.2, height * 0.2, Draw.WHITE, fade * 0.7f, fade * 0.7f);
            // Ein Schleier aus Licht steigt vom Ring auf.
            veil(pose, out, a, b, height * 5 * fade, rgb, fade * 0.35f);
        }
    }

    private static void veil(PoseStack.Pose pose, VertexConsumer out, Vec3 a, Vec3 b, double height, int rgb, float alpha) {
        int bottom = Draw.argb(rgb, alpha);
        int top = Draw.argb(rgb, 0);
        Draw.vertex(pose, out, a.x, a.y, a.z, bottom);
        Draw.vertex(pose, out, b.x, b.y, b.z, bottom);
        Draw.vertex(pose, out, b.x, b.y + height, b.z, top);
        Draw.vertex(pose, out, a.x, a.y + height, a.z, top);
    }

    /** Funken, wo eine Sternschnuppe ankommt oder ein Zauber beginnt. */
    private static void sparks(FxPayload data, int count, double speed, boolean bright) {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        var dust = new DustParticleOptions(Vec3.fromRGB24(data.color().rgb).toVector3f(), 0.6f);
        Vec3 at = data.to();
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * (i + level.random.nextDouble()) / count;
            double x = Math.cos(angle) * speed;
            double z = Math.sin(angle) * speed;
            double up = (0.4 + level.random.nextDouble()) * speed;
            level.addParticle(dust, at.x + x * 3, at.y + 0.1 + up * 2, at.z + z * 3, x, up, z);
            if (bright && i % 3 == 0) {
                level.addParticle(ParticleTypes.END_ROD, at.x, at.y + 0.15, at.z, x, up, z);
            }
        }
    }

    private static Vec3 ring(Vec3 center, double radius, int part) {
        double angle = Math.PI * 2 * part / RING_PARTS;
        return center.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
    }
}
