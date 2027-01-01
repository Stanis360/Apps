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
