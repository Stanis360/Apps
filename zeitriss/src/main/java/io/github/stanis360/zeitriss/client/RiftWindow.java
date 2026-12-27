package io.github.stanis360.zeitriss.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import io.github.stanis360.zeitriss.RiftConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Das Fenster in die Vergangenheit. Für jeden Riss wird erst die Landschaft in ein eigenes Bild gezeichnet, mit
 * demselben Blick wie die echte Welt, und dann durch die Öffnung gezeigt. Darum verschiebt sie sich beim Gehen richtig.
 */
final class RiftWindow {
    /** Was ein Riss in diesem Bild braucht. {@code blocks} sind Block-Nummern, die gerade herausfliegen. */
    record Sight(String epoch, int tint, Vec3 center, Direction facing, float radius, float open, float unrest, float flash, float time, boolean flowing, int[] blocks) {}

    private static final int MAX_WINDOWS = 6;
    private static final float REACH = 1.7f;
    private static final List<Sight> SIGHTS = new ArrayList<>();
    @Nullable
    static ShaderInstance pastShader;
    @Nullable
    static ShaderInstance riftShader;
    @Nullable
    private static RenderTarget past;

    private RiftWindow() {}

    static void add(Sight sight) {
        SIGHTS.add(sight);
    }

    static void onStage(RenderLevelStageEvent event) {
        // Shaderpakete verschlucken fremde Zeichenprogramme, darum kommt der Riss dort erst ins fertige Bild.
        RenderLevelStageEvent.Stage wanted = ShaderPacks.active() ? RenderLevelStageEvent.Stage.AFTER_LEVEL : RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES;
        if (event.getStage() != wanted || SIGHTS.isEmpty()) {
            return;
        }
        Vec3 eye = event.getCamera().getPosition();
        SIGHTS.sort((a, b) -> Double.compare(b.center.distanceToSqr(eye), a.center.distanceToSqr(eye)));
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && pastShader != null && riftShader != null) {
            for (int i = Math.max(0, SIGHTS.size() - MAX_WINDOWS); i < SIGHTS.size(); i++) {
                draw(SIGHTS.get(i), level, eye, event.getModelViewMatrix(), event.getProjectionMatrix());
            }
        }
        SIGHTS.clear();
    }

    private static void draw(Sight sight, ClientLevel level, Vec3 eye, Matrix4f view, Matrix4f projection) {
        Vec3 offset = sight.center.subtract(eye);
        Vec3 front = Vec3.atLowerCornerOf(sight.facing.getNormal());
        // Von hinten sieht man dieselbe Welt, sie dreht sich mit.
        boolean behind = offset.dot(front) > 0;
        Quaternionf turn = Axis.YP.rotationDegrees(-sight.facing.toYRot() + (behind ? 180 : 0));
        Matrix4f here = new Matrix4f(view).translate((float) offset.x, (float) offset.y, (float) offset.z).rotate(turn);
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (RiftConfig.SHOW_PAST.get() && sight.open > 0.04f) {
            RenderTarget target = target(main);
            // Ohne Schreibrecht würde die Tiefe beim Leeren stehen bleiben. Shaderpakete lassen es ausgeschaltet zurück.
            RenderSystem.depthMask(true);
            target.setClearColor(0, 0, 0, 1);
            target.clear(Minecraft.ON_OSX);
            target.bindWrite(true);
            PastMesh mesh = PastMesh.get(sight.epoch, level);
            sky(mesh.mood, new Matrix4f(view).setTranslation(0, 0, 0).rotate(turn), projection, sight.time);
            float scale = sight.radius / 7.5f;
            Matrix4f land = new Matrix4f(here).scale(scale).translate(-0.5f, -6.2f, 0);
            land(mesh, land, projection, sight);
            main.bindWrite(true);
            RenderSystem.setShaderTexture(0, target.getColorTextureId());
        } else {
            main.bindWrite(true);
            RenderSystem.setShaderTexture(0, net.minecraft.client.renderer.texture.MissingTextureAtlasSprite.getTexture().getId());
        }
        disk(sight, here, projection, main);
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
    }

    private static RenderTarget target(RenderTarget main) {
        if (past == null) {
            past = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
        } else if (past.width != main.width || past.height != main.height) {
            past.resize(main.width, main.height, Minecraft.ON_OSX);
        }
        return past;
    }

    // ---------------------------------------------------------------- Himmel

    private static void sky(PastScene.Mood mood, Matrix4f view, Matrix4f projection, float time) {
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int rows = 14;
        int columns = 20;
        for (int row = 0; row < rows; row++) {
            float low = -1 + 2f * row / rows;
            float high = -1 + 2f * (row + 1) / rows;
            for (int column = 0; column < columns; column++) {
                float a = Mth.TWO_PI * column / columns;
                float b = Mth.TWO_PI * (column + 1) / columns;
                dome(out, a, low, mood);
                dome(out, b, low, mood);
                dome(out, b, high, mood);
                dome(out, a, high, mood);
            }
        }
        flush(out, view, projection, GameRenderer.getPositionColorShader());
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < mood.stars(); i++) {
            float a = Mth.frac(i * 0.754877f) * Mth.TWO_PI;
            float h = -0.35f + 1.3f * Mth.frac(i * 0.569840f);
            float twinkle = 0.55f + 0.45f * Mth.sin(time * 0.05f + i * 2.4f);
            float size = 0.004f + 0.009f * Mth.frac(i * 0.381f);
            square(out, a, h, size, i % 5 == 0 ? mood.lamp() : 0xFFFFFF, twinkle);
        }
        if (mood.stars() > 0) {
            // Nebelschleier aus großen, blassen Quadraten
            for (int i = 0; i < 150; i++) {
                float t = i / 150f;
                float a = Mth.PI * (0.55f + 0.95f * t) + 0.25f * Mth.sin(i * 12.9f);
                float h = 0.15f + 0.5f * Mth.sin(t * 4.2f) * 0.6f + 0.16f * Mth.sin(i * 7.7f);
                square(out, a, h, 0.03f + 0.05f * Mth.frac(i * 0.618f), i % 3 == 0 ? mood.lamp() : mood.horizon(), 0.13f);
            }
        }
        if (mood.sunSize() > 0) {
            float a = -Mth.HALF_PI + mood.sunX();
            for (int halo = 5; halo >= 1; halo--) {
                square(out, a, mood.sunY(), mood.sunSize() * (1 + halo * 0.24f), mood.sun(), 0.07f);
            }
            square(out, a, mood.sunY(), mood.sunSize(), mood.sun(), 1);
        }
        MeshData data = out.build();
        if (data != null) {
            flush(data, view, projection, GameRenderer.getPositionColorShader());
        }
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private static void dome(BufferBuilder out, float angle, float height, PastScene.Mood mood) {
        float wide = Mth.sqrt(Math.max(0, 1 - height * height));
        int color = height >= 0 ? RiftTypes.mix(mood.horizon(), mood.zenith(), Math.pow(Math.min(1, height * 1.25), 0.75))
                : RiftTypes.mix(mood.horizon(), mood.below(), Math.min(1, -height * 4));
        out.addVertex(Mth.cos(angle) * wide * 20, height * 20, Mth.sin(angle) * wide * 20).setColor(0xFF000000 | color);
    }

    /** Quadrat am Himmel in Richtung {@code angle} und Höhe {@code height}. */
    private static void square(BufferBuilder out, float angle, float height, float size, int rgb, float alpha) {
        Vector3f at = new Vector3f(Mth.cos(angle), height, Mth.sin(angle)).normalize();
        Vector3f side = new Vector3f(-Mth.sin(angle), 0, Mth.cos(angle)).mul(size);
        Vector3f up = new Vector3f(at).cross(side).normalize().mul(size);
        int color = RiftTypes.color(rgb, alpha);
        for (int i = 0; i < 4; i++) {
            float s = i == 1 || i == 2 ? 1 : -1;
            float t = i >= 2 ? 1 : -1;
            out.addVertex((at.x + side.x * s + up.x * t) * 18, (at.y + side.y * s + up.y * t) * 18, (at.z + side.z * s + up.z * t) * 18).setColor(color);
        }
    }

    // ---------------------------------------------------------------- Landschaft

    private static void land(PastMesh mesh, Matrix4f view, Matrix4f projection, Sight sight) {
        ShaderInstance shader = pastShader;
        PastScene.Mood mood = mesh.mood;
        if (shader == null) {
            return;
        }
        rgb(shader, "Haze", mood.horizon());
        rgb(shader, "SkyLight", mood.light());
        rgb(shader, "Lamp", mood.lamp());
        shader.safeGetUniform("HazeStart").set(mood.fogStart());
        shader.safeGetUniform("HazeEnd").set(mood.fogEnd());
        shader.safeGetUniform("Loose").set(0f);
        Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS).setFilter(false, true);
        RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        if (mesh.solid != null) {
            mesh.solid.bind();
            mesh.solid.drawWithShader(view, projection, shader);
        }
        if (sight.flowing) {
            shader.safeGetUniform("Loose").set(1f);
            loose(view, projection, sight, shader);
            shader.safeGetUniform("Loose").set(0f);
        }
        if (mesh.translucent != null) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            mesh.translucent.bind();
            mesh.translucent.drawWithShader(view, projection, shader);
            RenderSystem.disableBlend();
        }
        VertexBuffer.unbind();
    }

    private static void rgb(ShaderInstance shader, String name, int color) {
        shader.safeGetUniform(name).set((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f);
    }

    /** Blöcke lösen sich aus der Landschaft und trudeln auf den Riss zu. */
    private static void loose(Matrix4f view, Matrix4f projection, Sight sight, ShaderInstance shader) {
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, PastMesh.FORMAT);
        PoseStack pose = new PoseStack();
        int count = 22;
        for (int i = 0; i < count; i++) {
            BlockState state = block(sight.blocks, i);
            if (state == null) {
                continue;
            }
            float t = Mth.frac(sight.time * 0.0045f * (1 + 0.6f * sight.unrest) + i * 0.6180f);
            float a = i * 2.399f;
            float far = 6 + 34 * (1 - t) * (0.5f + 0.5f * Mth.frac(i * 0.37f));
            float wide = (2 + 15 * Mth.frac(i * 0.731f)) * (1 - t * t * 0.75f);
            float swirl = a + t * t * 3.5f;
            pose.pushPose();
            pose.translate(0.5f + Mth.cos(swirl) * wide, 6.2f + Mth.sin(swirl) * wide * 0.6f + (1 - t) * 1.5f, -far * (1 - t * 0.85f));
            pose.mulPose(new Quaternionf().rotationXYZ(sight.time * 0.03f + i, sight.time * 0.02f + i * 2, 0));
            float size = Math.min(1, t * 8) * 1.05f;
            pose.scale(size, size, size);
            pose.translate(-0.5f, -0.5f, -0.5f);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, pose, type -> out, LightTexture.pack(4, 15), OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        MeshData data = out.build();
        if (data != null) {
            flush(data, view, projection, shader);
        }
    }

    @Nullable
    static BlockState block(int[] blocks, int index) {
        int id = blocks.length == 0 ? -1 : blocks[index % blocks.length];
        BlockState state = id < 0 ? null : BuiltInRegistries.BLOCK.byId(id).defaultBlockState();
        return state == null || state.getRenderShape() != RenderShape.MODEL ? null : state;
    }

    // ---------------------------------------------------------------- Öffnung

    private static void disk(Sight sight, Matrix4f view, Matrix4f projection, RenderTarget main) {
        ShaderInstance shader = riftShader;
        if (shader == null) {
            return;
        }
        rgb(shader, "Tint", sight.tint);
        shader.safeGetUniform("Size").set((float) main.width, (float) main.height);
        shader.safeGetUniform("Time").set(sight.time / 20);
        shader.safeGetUniform("Open").set(sight.open);
        shader.safeGetUniform("Unrest").set(sight.unrest);
        shader.safeGetUniform("Flash").set(sight.flash);
        shader.safeGetUniform("Cells").set(sight.radius * 16);
        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        shader.safeGetUniform("Pass").set(0f);
        quad(sight.radius, view, projection, shader);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.depthMask(false);
        shader.safeGetUniform("Pass").set(1f);
        quad(sight.radius, view, projection, shader);
    }

    private static void quad(float radius, Matrix4f view, Matrix4f projection, ShaderInstance shader) {
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        float size = radius * REACH;
        out.addVertex(-size, -size, 0).setUv(-REACH, -REACH);
        out.addVertex(size, -size, 0).setUv(REACH, -REACH);
        out.addVertex(size, size, 0).setUv(REACH, REACH);
        out.addVertex(-size, size, 0).setUv(-REACH, REACH);
        flush(out, view, projection, shader);
    }

    private static void flush(BufferBuilder out, Matrix4f view, Matrix4f projection, @Nullable ShaderInstance shader) {
        flush(out.buildOrThrow(), view, projection, shader);
    }

    private static void flush(MeshData data, Matrix4f view, Matrix4f projection, @Nullable ShaderInstance shader) {
        if (shader == null) {
            data.close();
            return;
        }
        VertexBuffer buffer = data.drawState().format().getImmediateDrawVertexBuffer();
        BufferUploader.invalidate();
        buffer.bind();
        buffer.upload(data);
        buffer.drawWithShader(view, projection, shader);
        VertexBuffer.unbind();
        BufferUploader.invalidate();
    }
}
