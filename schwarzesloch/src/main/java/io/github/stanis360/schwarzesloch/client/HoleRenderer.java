package io.github.stanis360.schwarzesloch.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import io.github.stanis360.schwarzesloch.HoleConfig;
import io.github.stanis360.schwarzesloch.block.HoleBlockEntity;
import io.github.stanis360.schwarzesloch.item.ShadowData;
import io.github.stanis360.schwarzesloch.item.ShadowItem;
import io.github.stanis360.schwarzesloch.item.UpgradeType;
import io.github.stanis360.schwarzesloch.logic.HoleMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Zeichnet Loch, Scheibe, Lichtring, Strahlen und die kreisenden Mobs. Am Himmel stehen keine echten Blöcke. */
final class HoleRenderer implements BlockEntityRenderer<HoleBlockEntity> {
    private static final int VIEW_DISTANCE = 192;
    /** Radius und Höhe des Lochs je Stufe, dazwischen wird überblendet. */
    private static final float[] RADIUS = {0, 0.36f, 0.8f, 1.5f, 2.8f, 4.6f, 5.4f};
    private static final float[] HEIGHT = {1.2f, 1.9f, 3.2f, 5.6f, 9.5f, 15f, 17f};
    private static final Vec3 X = new Vec3(1, 0, 0);
    private static final Vec3 Z = new Vec3(0, 0, 1);
    private static final float SOCKET_TOP = 0.9f;
    private static final float TILT = 20;
    private static final int SEGMENTS = 64;
    private static final int FLASH_TICKS = 45;
    private static final int TRAIL_STEPS = 14;
    private static final float TRAIL_LENGTH = 0.16f;
    private static final int[] DEBRIS = {0xFF7F7F7F, 0xFF6A6A6A, 0xFF86603F, 0xFF9A9A9A, 0xFFFFB347, 0xFFFF7A2A};

    /** Nur ein Zugang zu den geschützten Bausteinen von Minecraft. */
    private static final class Types extends RenderType {
        /** Leuchtet ohne Licht und Schatten. */
        static final RenderType SOLID = create("schwarzesloch_solid", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 262144, false, false,
                CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setWriteMaskState(COLOR_DEPTH_WRITE).createCompositeState(false));
        /** Hellt nur auf und verdeckt nichts. */
        static final RenderType GLOW = create("schwarzesloch_glow", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 65536, false, true,
                CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setWriteMaskState(COLOR_WRITE)
                        .setTransparencyState(LIGHTNING_TRANSPARENCY).setCullState(NO_CULL).createCompositeState(false));

        private Types() {
            super("", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { });
        }
    }

    @Override
    public void render(HoleBlockEntity hole, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = hole.getLevel();
        float shown = hole.shownStage(partialTick);
        if (level == null || shown < 0.05f || !HoleConfig.SHOW_HOLE.get()) {
            return;
        }
        int stage = Mth.clamp((int) shown, 1, HoleMath.MAX_STAGE);
        // Nach einem Tag springt die Zeit für Kommazahlen sonst sichtbar.
        float time = level.getGameTime() % 24000 + partialTick;
        float radius = at(RADIUS, shown) * (1 + 0.012f * Mth.sin(time * 0.09f));
        Vec3 center = new Vec3(0.5, at(HEIGHT, shown) + Mth.sin(time * 0.04f) * 0.06f * stage, 0.5);

        VertexConsumer solid = buffers.getBuffer(Types.SOLID);
        HoleMesh mesh = HoleMesh.stage(stage);
        pose.pushPose();
        pose.translate(center.x, center.y, center.z);
        pose.pushPose();
        pose.scale(radius, radius, radius);
        mesh.drawSphere(pose.last(), solid);
        tilt(pose, time);
        mesh.drawDisk(pose, solid, time, 1 + hole.nearness() / 60f);
        pose.popPose();
        if (stage == HoleMath.MAX_STAGE) {
            pose.pushPose();
            tilt(pose, time);
            jetKnots(pose.last(), solid, radius, time);
            pose.popPose();
        }
        pose.popPose();
        if (hole.feeding()) {
            debris(pose.last(), solid, center, radius, time);
        }
        if (HoleConfig.SHOW_MOBS.get()) {
            mobs(hole, pose, buffers, center, radius, time, partialTick);
        }

        VertexConsumer glow = buffers.getBuffer(Types.GLOW);
        beam(pose.last(), glow, center.y - radius, time);
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(Vec3.atLowerCornerOf(hole.getBlockPos())).subtract(center);
        pose.pushPose();
        pose.translate(center.x, center.y, center.z);
        halo(pose.last(), glow, camera, radius);
        pose.pushPose();
        tilt(pose, time);
        diskGlow(pose.last(), glow, radius);
        if (stage == HoleMath.MAX_STAGE) {
            jets(pose.last(), glow, radius, Mth.clamp((shown - 5) * 4 + 0.4f, 0, 1));
        }
        pose.popPose();
        if (HoleConfig.SHOW_MOBS.get()) {
            trails(hole, pose, glow, radius, time, partialTick);
        }
        float flash = (level.getGameTime() - hole.flashTime() + partialTick) / FLASH_TICKS;
        if (flash >= 0 && flash < 1) {
            shockwave(pose.last(), glow, camera, radius, flash);
        }
        pose.popPose();
        if (hole.upgrades(UpgradeType.LENS) > 0) {
            lensRings(pose.last(), glow, HoleBlockEntity.lensRadius(hole.stage()), time);
        }
    }

    private static float at(float[] table, float stage) {
        int index = Math.min((int) stage, table.length - 2);
        return Mth.lerp(stage - index, table[index], table[index + 1]);
    }

    /** Die Scheibe steht schräg und taumelt ganz langsam. */
    private static void tilt(PoseStack pose, float time) {
        pose.mulPose(Axis.YP.rotationDegrees(time * 0.06f));
        pose.mulPose(Axis.ZP.rotationDegrees(TILT));
    }

    /** Brocken steigen in einer Spirale vom Sockel ins Loch und glühen oben. */
    private static void debris(PoseStack.Pose pose, VertexConsumer out, Vec3 center, float radius, float time) {
        int count = 10 + (int) (center.y * 3);
        float top = (float) center.y;
        for (int i = 0; i < count; i++) {
            float f = Mth.frac(i / (float) count + time * 0.012f);
            float swing = (0.12f + radius * 0.35f) * Mth.sin(f * Mth.PI);
            float angle = f * 9 + i * 2.4f + time * 0.03f;
            int color = f > 0.7f ? DEBRIS[4 + i % 2] : DEBRIS[i % 4];
            float size = (0.1f + 0.05f * (i % 3) + radius * 0.04f) * (1 - f * 0.5f);
            HoleMesh.cube(pose, out, center.x + Mth.cos(angle) * swing, Mth.lerp(f, SOCKET_TOP, top), center.z + Mth.sin(angle) * swing, size, color);
        }
    }

    private static float phase(HoleBlockEntity hole, int orbit, float partialTick) {
        long gameTime = hole.getLevel() == null ? 0 : hole.getLevel().getGameTime();
        return ((gameTime + HoleBlockEntity.phaseOffset(orbit)) % HoleMath.CYCLE_TICKS + partialTick) / HoleMath.CYCLE_TICKS;
    }

    private static float orbitDistance(float phase, float radius) {
        return Mth.lerp((float) Math.pow(phase, 2.2), radius * 3.1f + 0.5f, radius * 0.7f);
    }

    /** Dreht sich nach innen immer schneller. */
    private static float orbitAngle(int orbit, float phase) {
        return orbit * 2.4f - Mth.TWO_PI * (1.1f * phase + 1.6f * phase * phase * phase);
    }

    /** Jede Bahn liegt anders schräg, damit die Mobs nicht in der Scheibe verschwinden. */
    private static void orbitPlane(PoseStack pose, int orbit, float time) {
        pose.mulPose(Axis.YP.rotationDegrees(orbit * 137 + time * 0.1f));
        pose.mulPose(Axis.ZP.rotationDegrees(orbit % 2 == 0 ? 28 + orbit * 3 : -20 - orbit * 3));
    }

    private static void mobs(HoleBlockEntity hole, PoseStack pose, MultiBufferSource buffers, Vec3 center, float radius, float time, float partialTick) {
        float size = 0.35f + radius * 0.4f;
        for (int i = 0; i < HoleMath.MAX_ORBITS; i++) {
            ShadowData shadow = ShadowItem.data(hole.items().getStackInSlot(i));
            if (shadow == null || !hole.active(i)) {
                continue;
            }
            float p = phase(hole, i, partialTick);
            float stretch = 1 + 3 * Mth.square(Mth.clamp((p - 0.6f) / 0.4f, 0, 1));
            float grow = size * Mth.clamp(p * 12, 0, 1);
            pose.pushPose();
            pose.translate(center.x, center.y, center.z);
            orbitPlane(pose, i, time);
            // Danach zeigt die x-Achse vom Loch weg, daran zieht die Gezeitenkraft den Mob in die Länge.
            pose.mulPose(Axis.YP.rotation(-orbitAngle(i, p)));
            pose.translate(orbitDistance(p, radius), 0, 0);
            pose.scale(grow * stretch, grow / Mth.sqrt(stretch), grow / Mth.sqrt(stretch));
            pose.mulPose(Axis.ZP.rotationDegrees(70 * Mth.clamp((p - 0.45f) * 3, 0, 1)));
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.translate(0, -0.5f, 0);
            MobPreview.draw(shadow.mob(), pose, buffers, partialTick, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
    }

    /** Leuchtspur hinter jedem Mob. */
    private static void trails(HoleBlockEntity hole, PoseStack pose, VertexConsumer out, float radius, float time, float partialTick) {
        for (int i = 0; i < HoleMath.MAX_ORBITS; i++) {
            if (!hole.active(i)) {
                continue;
            }
            float p = phase(hole, i, partialTick);
            float width = (0.05f + radius * 0.06f) * Mth.clamp(p * 6, 0, 1);
            int rgb = i % 2 == 0 ? 0xFFA046 : 0xB070FF;
            pose.pushPose();
            orbitPlane(pose, i, time);
            for (int step = 0; step < TRAIL_STEPS; step++) {
                float from = p - step * TRAIL_LENGTH / TRAIL_STEPS;
                float to = p - (step + 1) * TRAIL_LENGTH / TRAIL_STEPS;
                if (to < 0) {
                    break;
                }
                float fadeFrom = 1 - step / (float) TRAIL_STEPS;
                float fadeTo = 1 - (step + 1f) / TRAIL_STEPS;
                for (int plane = 0; plane < 2; plane++) {
                    trailEdge(pose.last(), out, i, from, radius, width * fadeFrom, plane, color(rgb, 0.75f * fadeFrom), false);
                    trailEdge(pose.last(), out, i, to, radius, width * fadeTo, plane, color(rgb, 0.75f * fadeTo), true);
                }
            }
            pose.popPose();
        }
    }

    private static void trailEdge(PoseStack.Pose pose, VertexConsumer out, int orbit, float phase, float radius, float width, int plane, int color, boolean flip) {
        float angle = orbitAngle(orbit, phase);
        float distance = orbitDistance(phase, radius);
        for (int side = -1; side <= 1; side += 2) {
            float offset = flip ? -side * width : side * width;
            float reach = distance + (plane == 0 ? offset : 0);
            out.addVertex(pose, Mth.cos(angle) * reach, plane == 0 ? 0 : offset, Mth.sin(angle) * reach).setColor(color);
        }
    }

    /** Die Scheibe leuchtet über ihre Würfel hinaus. */
    private static void diskGlow(PoseStack.Pose pose, VertexConsumer out, float radius) {
        annulus(pose, out, X, Z, radius, radius * 1.7f, color(0xFFF0C0, 0.75f), color(0xFFB04A, 0.45f));
        annulus(pose, out, X, Z, radius * 1.7f, radius * 3.3f, color(0xFFB04A, 0.45f), color(0xE0401E, 0));
    }

    // ---------------------------------------------------------------- Licht

    private static int color(int rgb, float alpha) {
        return (int) (Mth.clamp(alpha, 0, 1) * 255) << 24 | rgb;
    }

    /** Ring um die Mitte in der Ebene von {@code u} und {@code v}, die Farbe läuft von innen nach außen. */
    private static void annulus(PoseStack.Pose pose, VertexConsumer out, Vec3 u, Vec3 v, float inner, float outer, int innerColor, int outerColor) {
        for (int i = 0; i < SEGMENTS; i++) {
            float a = Mth.TWO_PI * i / SEGMENTS;
            float b = Mth.TWO_PI * (i + 1) / SEGMENTS;
            vertex(pose, out, u, v, a, inner, innerColor);
            vertex(pose, out, u, v, a, outer, outerColor);
            vertex(pose, out, u, v, b, outer, outerColor);
            vertex(pose, out, u, v, b, inner, innerColor);
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, Vec3 u, Vec3 v, float angle, float radius, int color) {
        float x = Mth.cos(angle) * radius;
        float y = Mth.sin(angle) * radius;
        out.addVertex(pose, (float) (u.x * x + v.x * y), (float) (u.y * x + v.y * y), (float) (u.z * x + v.z * y)).setColor(color);
    }

    /** Lichtring, der immer zum Spieler zeigt, so wie das Loch das Licht der Scheibe um sich herum biegt. */
    private static void halo(PoseStack.Pose pose, VertexConsumer out, Vec3 camera, float radius) {
        double distance = camera.length();
        if (distance < radius * 1.05) {
            return;
        }
        Vec3 to = camera.scale(1 / distance);
        Vec3 u = to.cross(Math.abs(to.y) > 0.98 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 v = u.cross(to);
        // Aus der Nähe wirkt eine Kugel größer als ihr Radius.
        float edge = radius * (float) (distance / Math.sqrt(distance * distance - radius * radius));
        annulus(pose, out, u, v, edge * 0.99f, edge * 1.05f, color(0xFFFFFF, 1), color(0xFFF2C8, 1));
        annulus(pose, out, u, v, edge * 1.05f, edge * 1.16f, color(0xFFE7A8, 0.95f), color(0xFFA83C, 0.45f));
        annulus(pose, out, u, v, edge * 1.16f, edge * 1.55f, color(0xFF9A34, 0.45f), color(0xFF5A1E, 0));
        annulus(pose, out, u, v, edge * 1.05f, edge * 3.4f, color(0xB0509A, 0.28f), color(0x5A2A9A, 0));
    }

    /** Zwei Strahlen aus den Polen des Quasars. */
    private static void jets(PoseStack.Pose pose, VertexConsumer out, float radius, float strength) {
        for (int side = -1; side <= 1; side += 2) {
            // Unten kürzer, damit der Strahl nicht durch die Insel sticht.
            float length = side < 0 ? 0.68f : 1;
            cone(pose, out, side, radius * 0.75f, radius * 4.8f * length, radius * 0.06f, radius * 0.22f, color(0xFFFFFF, 0.8f * strength), color(0x8FB8FF, 0));
            cone(pose, out, side, radius * 0.75f, radius * 4.5f * length, radius * 0.14f, radius * 0.45f, color(0x9CCBFF, 0.45f * strength), color(0x5A8CFF, 0));
            cone(pose, out, side, radius * 0.75f, radius * 4.0f * length, radius * 0.24f, radius * 0.75f, color(0x6F8CFF, 0.22f * strength), color(0x5A5AFF, 0));
        }
    }

    private static void cone(PoseStack.Pose pose, VertexConsumer out, int side, float from, float to, float fromRadius, float toRadius, int fromColor, int toColor) {
        int parts = 16;
        for (int i = 0; i < parts; i++) {
            float a = Mth.TWO_PI * i / parts;
            float b = Mth.TWO_PI * (i + 1) / parts;
            out.addVertex(pose, Mth.cos(a) * fromRadius, side * from, Mth.sin(a) * fromRadius).setColor(fromColor);
            out.addVertex(pose, Mth.cos(a) * toRadius, side * to, Mth.sin(a) * toRadius).setColor(toColor);
            out.addVertex(pose, Mth.cos(b) * toRadius, side * to, Mth.sin(b) * toRadius).setColor(toColor);
            out.addVertex(pose, Mth.cos(b) * fromRadius, side * from, Mth.sin(b) * fromRadius).setColor(fromColor);
        }
    }

    private static void jetKnots(PoseStack.Pose pose, VertexConsumer out, float radius, float time) {
        int count = 26;
        for (int i = 0; i < count; i++) {
            float f = Mth.frac(i / (float) count + time * 0.02f);
            float y = radius * (i % 2 == 0 ? 0.9f + 3.4f * f : -0.9f - 2 * f);
            float swing = radius * (0.08f + 0.3f * f);
            float angle = i * 2.4f + time * 0.15f;
            HoleMesh.cube(pose, out, Mth.cos(angle) * swing, y, Mth.sin(angle) * swing, radius * 0.11f * (1 - f), i % 3 == 0 ? 0xFFFFFFFF : 0xFF9CCBFF);
        }
    }

    /** Haltestrahl zwischen Sockel und Loch. */
    private static void beam(PoseStack.Pose pose, VertexConsumer out, double top, float time) {
        if (top <= SOCKET_TOP) {
            return;
        }
        float pulse = 0.4f + 0.1f * Mth.sin(time * 0.2f);
        for (float width : new float[] {0.05f, 0.13f}) {
            int color = color(width < 0.1f ? 0xE8C8FF : 0x9A4BFF, pulse);
            for (int i = 0; i < 2; i++) {
                float x = i == 0 ? width : 0;
                float z = i == 0 ? 0 : width;
                out.addVertex(pose, 0.5f - x, SOCKET_TOP, 0.5f - z).setColor(color);
                out.addVertex(pose, 0.5f + x, SOCKET_TOP, 0.5f + z).setColor(color);
                out.addVertex(pose, 0.5f + x, (float) top, 0.5f + z).setColor(color);
                out.addVertex(pose, 0.5f - x, (float) top, 0.5f - z).setColor(color);
            }
        }
    }

    /** Zwei Schatten sind zusammengestoßen. */
    private static void shockwave(PoseStack.Pose pose, VertexConsumer out, Vec3 camera, float radius, float f) {
        float reach = radius * (1 + 6 * (float) Math.sqrt(f)) + 2 * f;
        float alpha = (1 - f) * 0.9f;
        annulus(pose, out, X, Z, reach * 0.75f, reach, color(0x9A4BFF, 0), color(0xF0D8FF, alpha));
        annulus(pose, out, X, Z, reach, reach * 1.08f, color(0xF0D8FF, alpha), color(0x9A4BFF, 0));
        Vec3 to = camera.normalize();
        Vec3 u = to.cross(new Vec3(0, 1, 0.01)).normalize();
        annulus(pose, out, u, u.cross(to), radius, radius * (2 + 3 * f), color(0xFFFFFF, alpha * (1 - f)), color(0xC08CFF, 0));
    }

    /** Leuchtende Kreise am Boden zeigen, wie weit die Zeitlinse reicht. */
    private static void lensRings(PoseStack.Pose pose, VertexConsumer out, int reach, float time) {
        PoseStack ground = new PoseStack();
        ground.last().pose().set(pose.pose());
        ground.translate(0.5, 0.03, 0.5);
        float pulse = 0.5f + 0.2f * Mth.sin(time * 0.08f);
        annulus(ground.last(), out, X, Z, reach - 0.12f, reach, color(0xFFB347, 0), color(0xFFB347, pulse));
        annulus(ground.last(), out, X, Z, reach, reach + 0.12f, color(0xFFB347, pulse), color(0xFFB347, 0));
        float inner = 1 + (1 - Mth.frac(time * 0.01f)) * (reach - 1);
        annulus(ground.last(), out, X, Z, inner - 0.1f, inner + 0.1f, color(0xFFD98A, 0), color(0xFFD98A, pulse * 0.6f));
    }

    @Override
    public boolean shouldRenderOffScreen(HoleBlockEntity hole) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public AABB getRenderBoundingBox(HoleBlockEntity hole) {
        int stage = Math.max(1, hole.stage());
        double reach = RADIUS[stage + 1] * 4 + 1;
        return new AABB(hole.getBlockPos()).inflate(Math.max(reach, 9)).expandTowards(0, HEIGHT[stage + 1] + reach, 0);
    }
}
