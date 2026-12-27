package io.github.stanis360.albtraumfaenger.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.stanis360.albtraumfaenger.DreamConfig;
import io.github.stanis360.albtraumfaenger.entity.NightmareEntity;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Während des Kampfes liegt ein Traumhimmel über der Insel: violetter Verlauf, Sterne und ein großer Mond. */
final class DreamSky {
    private static final float DISTANCE = 90;
    private static final int SLICES = 24;
    private static final int[] HEIGHTS = {-90, -25, -6, 8, 28, 55, 90};
    private static final int[] COLORS = {0x120A24, 0x2A1850, 0x7A3E8E, 0x8B4C9E, 0x4B3A8C, 0x2A2262, 0x150F38};
    private static final int FOG = 0x5A3884;
    private static final int STARS = 220;

    private DreamSky() {}

    private static float strength(float partialTick) {
        return DreamConfig.DREAM_SKY.get() ? DreamFight.sky(partialTick) : 0;
    }

    static void fog(ViewportEvent.ComputeFogColor event) {
        float t = strength((float) event.getPartialTick());
        if (t > 0) {
            event.setRed(Mth.lerp(t, event.getRed(), (FOG >> 16 & 255) / 255f));
            event.setGreen(Mth.lerp(t, event.getGreen(), (FOG >> 8 & 255) / 255f));
            event.setBlue(Mth.lerp(t, event.getBlue(), (FOG & 255) / 255f));
        }
    }

    static void draw(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY || ShaderPacks.active()) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float t = strength(partialTick);
        if (t <= 0) {
            return;
        }
        float time = (event.getRenderTick() + partialTick) % 100000;
        Matrix4f matrix = event.getModelViewMatrix();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        NightmareEntity nightmare = DreamFight.nightmare();
        int mood = nightmare == null || nightmare.fears().isEmpty() ? FOG : nightmare.fears().getFirst().color;
        dome(out, matrix, t, mood);
        stars(out, matrix, t, time);
        moon(out, matrix, t);
        BufferUploader.drawWithShader(out.buildOrThrow());
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void dome(BufferBuilder out, Matrix4f matrix, float t, int mood) {
        for (int row = 0; row + 1 < HEIGHTS.length; row++) {
            int low = Pen.argb(t, Pen.mix(COLORS[row], mood, 0.22f));
            int high = Pen.argb(t, Pen.mix(COLORS[row + 1], mood, 0.22f));
            for (int i = 0; i < SLICES; i++) {
                float a = 360f * i / SLICES;
                float b = 360f * (i + 1) / SLICES;
                corner(out, matrix, a, HEIGHTS[row], low);
                corner(out, matrix, b, HEIGHTS[row], low);
                corner(out, matrix, b, HEIGHTS[row + 1], high);
                corner(out, matrix, a, HEIGHTS[row + 1], high);
            }
        }
    }

    private static Vector3f direction(float yaw, float pitch) {
        float flat = Mth.cos(pitch * Mth.DEG_TO_RAD);
        return new Vector3f(Mth.cos(yaw * Mth.DEG_TO_RAD) * flat, Mth.sin(pitch * Mth.DEG_TO_RAD), Mth.sin(yaw * Mth.DEG_TO_RAD) * flat);
    }

    private static void corner(BufferBuilder out, Matrix4f matrix, float yaw, float pitch, int color) {
        Vector3f v = direction(yaw, pitch).mul(DISTANCE);
        out.addVertex(matrix, v.x, v.y, v.z).setColor(color);
    }

    private static void stars(BufferBuilder out, Matrix4f matrix, float t, float time) {
        RandomSource random = RandomSource.create(42);
        for (int i = 0; i < STARS; i++) {
            float yaw = random.nextFloat() * 360;
            float pitch = (float) Math.toDegrees(Math.asin(random.nextFloat() * 1.3f - 0.3f));
            float size = 0.12f + random.nextFloat() * random.nextFloat() * 0.6f;
            float twinkle = 0.55f + 0.45f * Mth.sin(time * (0.05f + random.nextFloat() * 0.1f) + i);
            int color = random.nextInt(4) == 0 ? 0xFFC9E8 : random.nextInt(3) == 0 ? 0xBFE8FF : 0xFFFFFF;
            square(out, matrix, yaw, pitch, size, Pen.argb(t * twinkle, color));
        }
    }

    /** Kleines Quadrat auf der Himmelskuppel. */
    private static void square(BufferBuilder out, Matrix4f matrix, float yaw, float pitch, float size, int color) {
        square(out, matrix, yaw, pitch, 0, 0, size, size, color);
    }

    private static void square(BufferBuilder out, Matrix4f matrix, float yaw, float pitch, float x, float y, float width, float height, int color) {
        Vector3f center = direction(yaw, pitch).mul(DISTANCE - 1);
        Vector3f right = direction(yaw + 90, 0);
        Vector3f up = direction(yaw, pitch + 90);
        for (int[] c : new int[][] {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}}) {
            Vector3f v = new Vector3f(center).fma(x + c[0] * width / 2, right).fma(y + c[1] * height / 2, up);
            out.addVertex(matrix, v.x, v.y, v.z).setColor(color);
        }
    }

    /** Mondsichel aus kantigen Stücken, mit weichem Hof. */
    private static void moon(BufferBuilder out, Matrix4f matrix, float t) {
        float yaw = -60;
        float pitch = 32;
        for (int i = 6; i > 0; i--) {
            square(out, matrix, yaw, pitch, 0, 0, 16 + i * 5, 16 + i * 5, Pen.argb(t * 0.035f, 0xFFE9C8));
        }
        int cells = 14;
        float cell = 1.3f;
        for (int x = 0; x < cells; x++) {
            for (int y = 0; y < cells; y++) {
                float dx = x - cells / 2f + 0.5f;
                float dy = y - cells / 2f + 0.5f;
                boolean full = dx * dx + dy * dy < 46;
                boolean shadow = (dx - 3.2f) * (dx - 3.2f) + (dy - 1.8f) * (dy - 1.8f) < 34;
                if (full && !shadow) {
                    int color = (x * 7 + y * 13) % 5 == 0 ? 0xF1DDB4 : 0xFFF1CF;
                    square(out, matrix, yaw, pitch, dx * cell, dy * cell, cell, cell, Pen.argb(t, color));
                }
            }
        }
    }
}
