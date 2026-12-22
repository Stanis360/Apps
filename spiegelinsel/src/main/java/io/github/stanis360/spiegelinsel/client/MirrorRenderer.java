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
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Zeichnet die Spiegelfläche und alles, was darunter hängt. Unten stehen keine echten Blöcke. */
final class MirrorRenderer implements BlockEntityRenderer<MirrorBlockEntity> {
    private static final int VIEW_DISTANCE = 256;
    private static final int MAX_CREATURES = 24;
    private static final int HALO_SEGMENTS = 12;
    private static final int KEEP_TICKS = 200;
    private static final int[] KIND_COLORS = {0xFFD48A, 0xC78BFF, 0x9FE0FF, 0xB8FFC9, 0xFF9A6B, 0xFFA8D8, 0x7FF6FF, 0xFFF3A8};
    private static final Map<MirrorBlockEntity, MirrorImage> IMAGES = new HashMap<>();
    private static final Set<MirrorBlockEntity> LATE = new LinkedHashSet<>();
    private static final Set<MirrorBlockEntity> LATE_CORES = new LinkedHashSet<>();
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
        LATE_CORES.clear();
    }

    @Override
    public void render(MirrorBlockEntity mirror, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = mirror.getLevel();
        if (level != null && !ShaderPacks.drawingShadows()) {
            if (ShaderPacks.active()) {
                LATE_CORES.add(mirror);
            } else {
                crystals(pose, buffers.getBuffer(MirrorShader.VEIL), time(level, partialTick));
            }
        }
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
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || LATE_CORES.isEmpty()) {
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
        for (MirrorBlockEntity mirror : LATE_CORES) {
            if (mirror.getLevel() != null) {
                BlockPos core = mirror.getBlockPos();
                PoseStack pose = new PoseStack();
                pose.translate(core.getX() - eye.x, core.getY() - eye.y, core.getZ() - eye.z);
                crystals(pose, buffers.getBuffer(MirrorShader.VEIL), time(mirror.getLevel(), partialTick));
            }
        }
        LATE.clear();
        LATE_CORES.clear();
        buffers.endBatch(MirrorShader.SURFACE);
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
        surface(pose.last(), buffers.getBuffer(MirrorShader.SURFACE), surface, width, open);
        VertexConsumer veil = buffers.getBuffer(MirrorShader.VEIL);
        sparkles(pose.last(), veil, surface, width, time);
        VertexConsumer glow = buffers.getBuffer(MirrorShader.GLOW);
        machines(mirror, pose.last(), glow, time);
    }

    // ---------------------------------------------------------------- Spiegelfläche

    private static void surface(PoseStack.Pose pose, VertexConsumer out, float y, float radius, float open) {
        int color = (int) (255 * open) << 24 | Math.round(radius * 2) << 16;
        float reach = radius * 1.35f;
        for (int corner = 0; corner < 4; corner++) {
            float x = corner == 1 || corner == 2 ? reach : -reach;
            float z = corner >= 2 ? reach : -reach;
            out.addVertex(pose, 0.5f + x, y, 0.5f + z).setUv(x, z).setColor(color);
        }
    }

    /** Im Kern drehen sich zwei Kristalle gegeneinander, oben Gold, unten sein Gegenteil. */
    private static void crystals(PoseStack pose, VertexConsumer out, float time) {
        float bob = 0.015f * Mth.sin(time * 0.06f);
        crystal(pose.last(), out, 0.5f, 0.67f + bob, 0.5f, 0.13f, 0.12f, time * 0.04f, 0xFFD67A, 255);
        crystal(pose.last(), out, 0.5f, 0.33f - bob, 0.5f, 0.13f, 0.12f, -time * 0.04f, 0xB48CFF, 255);
        // Kleine Splitter kreisen um den Kern, oben andersherum als unten.
        for (int i = 0; i < 6; i++) {
            boolean top = i % 2 == 0;
            float angle = (top ? time : -time) * 0.025f + Mth.TWO_PI * i / 6;
            float y = (top ? 0.68f : 0.32f) + 0.07f * Mth.sin(time * 0.05f + i * 2);
            crystal(pose.last(), out, 0.5f + 0.66f * Mth.cos(angle), y, 0.5f + 0.66f * Mth.sin(angle), 0.025f, 0.06f, time * 0.1f + i, top ? 0x8FF5EA : 0xC9A0FF, 230);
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
            float size = 0.05f + 0.03f * (i % 3);
            crystal(pose, out, 0.5f + Mth.cos(angle) * distance, y + height, 0.5f + Mth.sin(angle) * distance, size, size * 2.4f, time * 0.05f + i, rgb, alpha);
        }
    }

    // ---------------------------------------------------------------- Maschinen und Wesen

    /** Über jeder arbeitenden Maschine im Spiegelbild steht ein Lichtfaden zur Spiegelfläche. */
    private static void machines(MirrorBlockEntity mirror, PoseStack.Pose pose, VertexConsumer out, float time) {
        BlockPos core = mirror.getBlockPos();
        float surface = mirror.plane() - core.getY();
        Quaternionf camera = Minecraft.getInstance().gameRenderer.getMainCamera().rotation();
        Vector3f right = camera.transform(new Vector3f(1, 0, 0));
        Vector3f up = camera.transform(new Vector3f(0, 1, 0));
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
                halo(pose, out, x, y, z, right, up, 1.05f + 0.15f * pulse, rgb, 45 + (int) (40 * pulse));
                // Hinter der Maschine nach unten ins Freie, dort ist der Faden gut zu sehen.
                thread(pose, out, x, z, y - 0.5f, y - 3.5f, 0.05f + 0.04f * pulse, rgb);
                float drop = Mth.frac(time * 0.02f + i * 0.31f);
                crystal(pose, out, x, y - 0.6f - drop * 3, z, 0.09f, 0.2f, time * 0.1f + i, rgb, (int) (240 * (1 - drop)));
            }
        }
    }

    /** Weicher Lichtfleck, der immer zur Kamera zeigt. */
    private static void halo(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, Vector3f right, Vector3f up, float size, int rgb, int alpha) {
        for (int i = 0; i < HALO_SEGMENTS; i++) {
            float a = Mth.TWO_PI * i / HALO_SEGMENTS;
            float b = Mth.TWO_PI * (i + 1) / HALO_SEGMENTS;
            out.addVertex(pose, x, y, z).setColor(alpha << 24 | rgb);
            out.addVertex(pose, x, y, z).setColor(alpha << 24 | rgb);
            haloEdge(pose, out, x, y, z, right, up, Mth.cos(b) * size, Mth.sin(b) * size, rgb);
            haloEdge(pose, out, x, y, z, right, up, Mth.cos(a) * size, Mth.sin(a) * size, rgb);
        }
    }

    private static void haloEdge(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, Vector3f right, Vector3f up, float a, float b, int rgb) {
        out.addVertex(pose, x + right.x * a + up.x * b, y + right.y * a + up.y * b, z + right.z * a + up.z * b).setColor(rgb);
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

    /** Doppelpyramide mit vier Kanten. Jede Seite ist verschieden hell, dadurch funkelt sie beim Drehen. */
    private static void crystal(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float width, float height, float turn, int rgb, int alpha) {
        for (int side = 0; side < 4; side++) {
            float a = turn + Mth.HALF_PI * side;
            float b = a + Mth.HALF_PI;
            float facing = 0.5f + 0.5f * Mth.sin(a + 0.8f);
            for (int half = -1; half <= 1; half += 2) {
                int color = alpha << 24 | shade(rgb, facing * 0.7f + (half > 0 ? 0.3f : 0));
                out.addVertex(pose, x, y + half * height, z).setColor(color);
                out.addVertex(pose, x, y + half * height, z).setColor(color);
                out.addVertex(pose, x + Mth.cos(a) * width, y, z + Mth.sin(a) * width).setColor(color);
                out.addVertex(pose, x + Mth.cos(b) * width, y, z + Mth.sin(b) * width).setColor(color);
            }
        }
    }

    /** Von abgedunkelt (0) bis fast weiß (1). */
    private static int shade(int rgb, float light) {
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            float value = rgb >> shift & 255;
            value = light < 0.5f ? value * (0.6f + 0.8f * light) : value + (255 - value) * (light - 0.5f) * 1.5f;
            result |= Mth.clamp((int) value, 0, 255) << shift;
        }
        return result;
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
