package io.github.stanis360.spiegelinsel.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.spiegelinsel.MirrorConfig;
import io.github.stanis360.spiegelinsel.block.MirrorBlockEntity;
import io.github.stanis360.spiegelinsel.logic.MirrorMath;
import io.github.stanis360.spiegelinsel.reverse.Kind;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

/** Zeichnet die Spiegelfläche und alles, was darunter hängt. Unten stehen keine echten Blöcke. */
final class MirrorRenderer implements BlockEntityRenderer<MirrorBlockEntity> {
    private static final int VIEW_DISTANCE = 256;
    private static final int MAX_CREATURES = 24;
    private static final int SEGMENTS = 72;
    private static final int KEEP_TICKS = 200;
    private static final int[] KIND_COLORS = {0xFFD48A, 0xC78BFF, 0x9FE0FF, 0xB8FFC9, 0xFF9A6B, 0xFFA8D8, 0x7FF6FF, 0xFFF3A8};
    private static final Map<MirrorBlockEntity, MirrorImage> IMAGES = new HashMap<>();
    private static final Set<MirrorBlockEntity> LATE = new LinkedHashSet<>();
    private static long ticks;

    static void clientTick() {
        ticks++;
        Level level = Minecraft.getInstance().level;
        IMAGES.entrySet().removeIf(entry -> {
            MirrorBlockEntity mirror = entry.getKey();
            if (mirror.isRemoved() || mirror.getLevel() != level || ticks - entry.getValue().lastUsed > KEEP_TICKS) {
                entry.getValue().close();
                return true;
            }
            return false;
        });
        if (!Minecraft.getInstance().isPaused()) {
            IMAGES.values().forEach(MirrorImage::tick);
        }
    }

    /** Neue Texturen liegen an anderen Stellen, darum alles neu bauen. */
    static void forgetAll() {
        IMAGES.values().forEach(MirrorImage::close);
        IMAGES.clear();
        LATE.clear();
    }

    @Override
    public void render(MirrorBlockEntity mirror, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = mirror.getLevel();
        if (level == null || mirror.plane() == MirrorBlockEntity.NO_PLANE || ShaderPacks.drawingShadows() || !MirrorConfig.SHOW_MIRROR.get()) {
            return;
        }
        MirrorImage image = IMAGES.computeIfAbsent(mirror, MirrorImage::new);
        image.lastUsed = ticks;
        boolean late = ShaderPacks.active();
        if (late) {
            LATE.add(mirror);
        } else {
            image.draw(pose, partialTick, time(level, partialTick));
        }
        if (MirrorConfig.SHOW_REFLECTIONS.get()) {
            creatures(mirror, level, MirrorMath.radius(mirror.tier()), pose, buffers, partialTick);
        }
        if (!late) {
            light(mirror, image, pose, buffers, partialTick, time(level, partialTick));
        }
    }

    /** Nach einem Tag springt die Zeit für Kommazahlen sonst sichtbar. */
    private static float time(Level level, float partialTick) {
        return level.getGameTime() % 24000 + partialTick;
    }

    /** Mit Shaderpaket kommt das Spiegelbild erst ins fertige Bild, vorher würde das Paket es verschlucken. */
    static void afterLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || LATE.isEmpty()) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        Vec3 eye = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix().mul(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        Minecraft.getInstance().getMainRenderTarget().bindWrite(false);
        for (MirrorBlockEntity mirror : LATE) {
            MirrorImage image = IMAGES.get(mirror);
            if (image == null || mirror.getLevel() == null || mirror.plane() == MirrorBlockEntity.NO_PLANE) {
                continue;
            }
            BlockPos core = mirror.getBlockPos();
            float time = time(mirror.getLevel(), partialTick);
            PoseStack pose = new PoseStack();
            pose.translate(core.getX() - eye.x, core.getY() - eye.y, core.getZ() - eye.z);
            image.draw(pose, partialTick, time);
            light(mirror, image, pose, buffers, partialTick, time);
        }
        LATE.clear();
        buffers.endBatch(MirrorShader.VEIL);
        buffers.endBatch(MirrorShader.GLOW);
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    private static void light(MirrorBlockEntity mirror, MirrorImage image, PoseStack pose, MultiBufferSource buffers, float partialTick, float time) {
        float radius = MirrorMath.radius(mirror.tier());
        float surface = mirror.plane() - mirror.getBlockPos().getY();
        float open = Mth.clamp(image.reveal(partialTick) / 12, 0, 1);
        float width = (radius + 2.5f) * open;
        VertexConsumer veil = buffers.getBuffer(MirrorShader.VEIL);
        disk(pose.last(), veil, surface, width, 0x9FEFFF, 34, 10);
        rings(pose.last(), veil, surface, width, time);
        sparkles(pose.last(), veil, surface, width, time);
        VertexConsumer glow = buffers.getBuffer(MirrorShader.GLOW);
        machines(mirror, pose.last(), glow, time);
    }

    // ---------------------------------------------------------------- Spiegelfläche

    private static void disk(PoseStack.Pose pose, VertexConsumer out, float y, float radius, int rgb, int inner, int outer) {
        for (int i = 0; i < SEGMENTS; i++) {
            float a = Mth.TWO_PI * i / SEGMENTS;
            float b = Mth.TWO_PI * (i + 1) / SEGMENTS;
            out.addVertex(pose, 0.5f, y, 0.5f).setColor(inner << 24 | rgb);
            out.addVertex(pose, 0.5f, y, 0.5f).setColor(inner << 24 | rgb);
            out.addVertex(pose, 0.5f + Mth.cos(b) * radius, y, 0.5f + Mth.sin(b) * radius).setColor(outer << 24 | rgb);
            out.addVertex(pose, 0.5f + Mth.cos(a) * radius, y, 0.5f + Mth.sin(a) * radius).setColor(outer << 24 | rgb);
        }
    }

    private static void rings(PoseStack.Pose pose, VertexConsumer out, float y, float radius, float time) {
        ring(pose, out, y, radius, 0.22f, 0xF4FFFF, 235);
        ring(pose, out, y, radius * 0.86f + 0.25f * Mth.sin(time * 0.03f), 0.12f, 0xE0FFFF, 190);
        ring(pose, out, y, radius * 1.13f + 0.3f * Mth.sin(time * 0.022f + 2), 0.12f, 0xE0F4FF, 150);
        // Wellen laufen vom Kern nach außen.
        for (int i = 0; i < 3; i++) {
            float f = Mth.frac(time / 160 + i / 3f);
            ring(pose, out, y, radius * f, 0.08f + 0.1f * f, 0xC8FAFF, (int) (170 * Mth.sin(f * Mth.PI)));
        }
    }

    private static void ring(PoseStack.Pose pose, VertexConsumer out, float y, float radius, float width, int rgb, int alpha) {
        int color = alpha << 24 | rgb;
        // Große Spiegel sieht man von weiter weg.
        width *= 0.8f + radius / 25;
        for (int i = 0; i < SEGMENTS; i++) {
            float a = Mth.TWO_PI * i / SEGMENTS;
            float b = Mth.TWO_PI * (i + 1) / SEGMENTS;
            float in = Math.max(0, radius - width);
            float outside = radius + width;
            out.addVertex(pose, 0.5f + Mth.cos(a) * in, y + 0.01f, 0.5f + Mth.sin(a) * in).setColor(color);
            out.addVertex(pose, 0.5f + Mth.cos(b) * in, y + 0.01f, 0.5f + Mth.sin(b) * in).setColor(color);
            out.addVertex(pose, 0.5f + Mth.cos(b) * outside, y + 0.01f, 0.5f + Mth.sin(b) * outside).setColor(color);
            out.addVertex(pose, 0.5f + Mth.cos(a) * outside, y + 0.01f, 0.5f + Mth.sin(a) * outside).setColor(color);
        }
    }

    /** Kleine Splitter sinken von oben durch die Fläche und werden dabei violett. */
    private static void sparkles(PoseStack.Pose pose, VertexConsumer out, float y, float radius, float time) {
        int count = 24 + (int) (radius * 1.6f);
        for (int i = 0; i < count; i++) {
            float f = Mth.frac(i * 0.618f + time * (0.0011f + 0.0006f * (i % 3)));
            float angle = i * 2.4f + time * 0.002f;
            float distance = radius * (0.35f + 0.75f * Mth.frac(i * 0.37f));
            float height = 6 - 12 * f;
            int alpha = (int) (230 * Mth.sin(f * Mth.PI));
            int rgb = i % 4 == 0 ? 0xFFFFFF : height > 0 ? 0xBFFBFF : 0xB79BFF;
            cube(pose, out, 0.5f + Mth.cos(angle) * distance, y + height, 0.5f + Mth.sin(angle) * distance, 0.07f + 0.05f * (i % 3), alpha << 24 | rgb);
        }
    }

    // ---------------------------------------------------------------- Maschinen und Wesen

    /** Über jeder arbeitenden Maschine im Spiegelbild steht ein Lichtfaden zur Spiegelfläche. */
    private static void machines(MirrorBlockEntity mirror, PoseStack.Pose pose, VertexConsumer out, float time) {
        BlockPos core = mirror.getBlockPos();
        float surface = mirror.plane() - core.getY();
        for (Kind kind : Kind.values()) {
            if (!mirror.active(kind)) {
                continue;
            }
            int rgb = KIND_COLORS[kind.ordinal()];
            List<BlockPos> positions = mirror.machinePositions(kind);
            for (int i = 0; i < positions.size(); i++) {
                BlockPos pos = positions.get(i);
                float x = pos.getX() - core.getX() + 0.5f;
                float z = pos.getZ() - core.getZ() + 0.5f;
                float y = 2 * surface - (pos.getY() - core.getY()) - 0.5f;
                float pulse = 0.5f + 0.5f * Mth.sin(time * 0.12f + i * 1.7f);
                cube(pose, out, x, y, z, 0.56f + 0.05f * pulse, (int) (50 + 70 * pulse) << 24 | rgb);
                // Hinter der Maschine nach unten ins Freie, dort ist der Faden gut zu sehen.
                thread(pose, out, x, z, y - 0.5f, y - 3.5f, 0.05f + 0.04f * pulse, rgb);
                float drop = Mth.frac(time * 0.02f + i * 0.31f);
                cube(pose, out, x, y - 0.6f - drop * 3, z, 0.13f * (1 - drop) + 0.04f, (int) (220 * (1 - drop)) << 24 | rgb);
            }
        }
    }

    private static void thread(PoseStack.Pose pose, VertexConsumer out, float x, float z, float from, float to, float width, int rgb) {
        int near = 120 << 24 | rgb;
        out.addVertex(pose, x - width, from, z).setColor(near);
        out.addVertex(pose, x + width, from, z).setColor(near);
        out.addVertex(pose, x + width, to, z).setColor(rgb);
        out.addVertex(pose, x - width, to, z).setColor(rgb);
        out.addVertex(pose, x, from, z - width).setColor(near);
        out.addVertex(pose, x, from, z + width).setColor(near);
        out.addVertex(pose, x, to, z + width).setColor(rgb);
        out.addVertex(pose, x, to, z - width).setColor(rgb);
    }

    private static void creatures(MirrorBlockEntity mirror, Level level, float radius, PoseStack pose, MultiBufferSource buffers, float partialTick) {
        BlockPos core = mirror.getBlockPos();
        Vec3 center = Vec3.atCenterOf(core);
        AABB area = new AABB(center.x - radius, mirror.plane(), center.z - radius, center.x + radius, core.getY() + 64, center.z + radius);
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        MultiBufferSource tinted = new TintingBuffers(buffers);
        int drawn = 0;
        dispatcher.setRenderShadow(false);
        for (LivingEntity creature : level.getEntitiesOfClass(LivingEntity.class, area, e -> !e.isSpectator() && !e.isInvisible())) {
            if (++drawn > MAX_CREATURES) {
                break;
            }
            Vec3 at = creature.getPosition(partialTick);
            float yaw = Mth.lerp(partialTick, creature.yBodyRotO, creature.yBodyRot) * Mth.DEG_TO_RAD;
            pose.pushPose();
            pose.translate(at.x - core.getX(), 2.0 * mirror.plane() - at.y - core.getY(), at.z - core.getZ());
            // Eine halbe Drehung um die Blickrichtung stellt auf den Kopf und lässt das Gesicht vorn.
            pose.mulPose(Axis.of(new Vector3f(-Mth.sin(yaw), 0, Mth.cos(yaw))).rotationDegrees(180));
            dispatcher.render(creature, 0, 0, 0, creature.getViewYRot(partialTick), partialTick, pose, tinted, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
        dispatcher.setRenderShadow(true);
    }

    private static void cube(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float half, int color) {
        for (int axis = 0; axis < 3; axis++) {
            for (int sign = -1; sign <= 1; sign += 2) {
                for (int corner = 0; corner < 4; corner++) {
                    float a = corner == 1 || corner == 2 ? half : -half;
                    float b = corner >= 2 ? half : -half;
                    float s = sign * half;
                    out.addVertex(pose, x + (axis == 0 ? s : a), y + (axis == 1 ? s : axis == 0 ? a : b), z + (axis == 2 ? s : b)).setColor(color);
                }
            }
        }
    }

    // ---------------------------------------------------------------- Sichtbarkeit

    @Override
    public boolean shouldRenderOffScreen(MirrorBlockEntity mirror) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public AABB getRenderBoundingBox(MirrorBlockEntity mirror) {
        double radius = MirrorMath.radius(mirror.tier()) * 1.2 + 4;
        BlockPos pos = mirror.getBlockPos();
        int plane = mirror.plane() == MirrorBlockEntity.NO_PLANE ? pos.getY() : mirror.plane();
        return new AABB(pos.getX() - radius, 2.0 * plane - pos.getY() - 65, pos.getZ() - radius, pos.getX() + radius, pos.getY() + 1, pos.getZ() + radius);
    }
}
