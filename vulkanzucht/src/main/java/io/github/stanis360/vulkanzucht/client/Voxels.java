package io.github.stanis360.vulkanzucht.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/** Einzelne Würfel für Rauch, Glut und Bomben. */
final class Voxels {
    private static final float[] SHADE = {0.55f, 1, 0.8f, 0.8f, 0.68f, 0.68f};
    private static final int[][] NORMALS = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
    private static final float[][] CORNERS = {
            {-1, -1, 1, -1, -1, -1, 1, -1, -1, 1, -1, 1}, {-1, 1, -1, -1, 1, 1, 1, 1, 1, 1, 1, -1},
            {1, 1, -1, 1, -1, -1, -1, -1, -1, -1, 1, -1}, {-1, 1, 1, -1, -1, 1, 1, -1, 1, 1, 1, 1},
            {-1, 1, -1, -1, -1, -1, -1, -1, 1, -1, 1, 1}, {1, 1, 1, 1, -1, 1, 1, -1, -1, 1, 1, -1}};

    private Voxels() {}

    /** @param shaded falsch bei allem, was von selbst leuchtet */
    static void cube(PoseStack.Pose pose, VertexConsumer out, TextureAtlasSprite sprite, double x, double y, double z, double half, int rgb, int light, boolean shaded) {
        if (half <= 0.01) {
            return;
        }
        float u0 = sprite.getU0();
        float u1 = sprite.getU(Math.min(1, 16f / sprite.contents().width()));
        float v0 = sprite.getV0();
        float v1 = sprite.getV1();
        for (int side = 0; side < 6; side++) {
            int color = shaded ? shade(rgb, SHADE[side]) : 0xFF000000 | rgb;
            float[] c = CORNERS[side];
            for (int i = 0; i < 4; i++) {
                out.addVertex(pose, (float) (x + c[i * 3] * half), (float) (y + c[i * 3 + 1] * half), (float) (z + c[i * 3 + 2] * half)).setColor(color)
                        .setUv(i < 2 ? u0 : u1, i == 0 || i == 3 ? v0 : v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                        .setNormal(pose, NORMALS[side][0], NORMALS[side][1], NORMALS[side][2]);
            }
        }
    }

    static int shade(int rgb, float factor) {
        return 0xFF000000 | (int) ((rgb >> 16 & 255) * factor) << 16 | (int) ((rgb >> 8 & 255) * factor) << 8 | (int) ((rgb & 255) * factor);
    }

    static int mix(int a, int b, float t) {
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            result |= (int) ((a >> shift & 255) * (1 - t) + (b >> shift & 255) * t) << shift;
        }
        return result;
    }
}
