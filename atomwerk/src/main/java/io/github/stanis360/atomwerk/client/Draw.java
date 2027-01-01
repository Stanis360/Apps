package io.github.stanis360.atomwerk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.atomwerk.Atomwerk;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;

/** Kleine Würfel und Schrift an Blockseiten. */
final class Draw {
    static final RenderType WHITE = RenderType.entityCutoutNoCull(Atomwerk.id("textures/entity/weiss.png"));

    private Draw() {}

    static void cube(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z, float r, int color, int light) {
        box(out, pose, x - r, y - r, z - r, x + r, y + r, z + r, color, light);
    }

    static void box(VertexConsumer out, PoseStack.Pose pose, float x0, float y0, float z0, float x1, float y1, float z1, int color, int light) {
        side(out, pose, color, light, 0, 1, 0, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        side(out, pose, color, light, 0, -1, 0, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
        side(out, pose, color, light, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        side(out, pose, color, light, 0, 0, -1, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        side(out, pose, color, light, 1, 0, 0, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
        side(out, pose, color, light, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
    }

    /** Kugel aus flachen Stücken, rundum gleich hell, als würde sie selbst leuchten. */
    static void ball(VertexConsumer out, PoseStack.Pose pose, float r, int color) {
        int rows = 12;
        int columns = 20;
        for (int i = 0; i < rows; i++) {
            float y0 = r * (float) -Math.cos(Math.PI * i / rows);
            float y1 = r * (float) -Math.cos(Math.PI * (i + 1) / rows);
            float r0 = r * (float) Math.sin(Math.PI * i / rows);
            float r1 = r * (float) Math.sin(Math.PI * (i + 1) / rows);
            for (int j = 0; j < columns; j++) {
                float c0 = (float) Math.cos(2 * Math.PI * j / columns);
                float s0 = (float) Math.sin(2 * Math.PI * j / columns);
                float c1 = (float) Math.cos(2 * Math.PI * (j + 1) / columns);
                float s1 = (float) Math.sin(2 * Math.PI * (j + 1) / columns);
                int shade = net.minecraft.util.FastColor.ARGB32.lerp((i + j) % 2 * 0.07F, color, 0xFFFFFF);
                side(out, pose, shade, LightTexture.FULL_BRIGHT, 0, 1, 0, c0 * r0, y0, s0 * r0, c0 * r1, y1, s0 * r1, c1 * r1, y1, s1 * r1, c1 * r0, y0, s1 * r0);
            }
        }
    }

    private static void side(VertexConsumer out, PoseStack.Pose pose, int color, int light, float nx, float ny, float nz, float... p) {
        for (int i = 0; i < 12; i += 3) {
            out.addVertex(pose, p[i], p[i + 1], p[i + 2]).setColor(0xFF000000 | color).setUv(i > 3 ? 1 : 0, i == 3 || i == 6 ? 1 : 0)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        }
    }

    /** Dreht so, dass +z zur Seite zeigt. Der Nullpunkt liegt in der Blockmitte. */
    static void face(PoseStack pose, Direction side) {
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-side.toYRot()));
    }

    static void text(PoseStack pose, MultiBufferSource buffers, String text, float y, float z, float size, int color) {
        Font font = Minecraft.getInstance().font;
        pose.pushPose();
        pose.translate(0, y, z);
        float s = size / 8;
        pose.scale(s, -s, s);
        font.drawInBatch(text, -font.width(text) / 2F + 0.5F, -3.5F, 0xFF000000 | color, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}
