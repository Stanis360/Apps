package io.github.stanis360.spiegelinsel.client;

import com.mojang.blaze3d.vertex.VertexConsumer;

/** Stellt Blockflächen auf den Kopf und tauscht dabei Licht und Schatten von oben und unten. Danach zeigen sie nach innen, darum gehen die vier Ecken in umgekehrter Reihenfolge weiter. */
final class FlippingConsumer implements VertexConsumer {
    private static final int CORNERS = 4;
    /** Minecraft malt Unterseiten halb so hell wie Oberseiten. Im Spiegel ist es umgekehrt. */
    private static final float NOW_TOP = 2;
    private static final float NOW_BOTTOM = 0.75f;

    private final VertexConsumer target;
    /** Oberkante des Blockstapels, an der gespiegelt wird, doppelt gezählt. */
    private final float mirror;
    private final float[][] position = new float[CORNERS][3];
    private final int[][] color = new int[CORNERS][4];
    private final float[][] uv = new float[CORNERS][2];
    private final int[][] light = new int[CORNERS][2];
    private final float[][] normal = new float[CORNERS][3];
    private int corner = -1;

    FlippingConsumer(VertexConsumer target, float mirror) {
        this.target = target;
        this.mirror = mirror;
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        if (corner == CORNERS - 1) {
            flush();
        }
        corner++;
        position[corner][0] = x;
        position[corner][1] = mirror - y;
        position[corner][2] = z;
        return this;
    }

    /** Nach der letzten Fläche aufrufen. */
    void flush() {
        if (corner == CORNERS - 1) {
            for (int i = CORNERS - 1; i >= 0; i--) {
                float shade = normal[i][1] > 0.9f ? NOW_TOP : normal[i][1] < -0.9f ? NOW_BOTTOM : 1;
                target.addVertex(position[i][0], position[i][1], position[i][2])
                        .setColor(brighten(color[i][0], shade), brighten(color[i][1], shade), brighten(color[i][2], shade), color[i][3])
                        .setUv(uv[i][0], uv[i][1])
                        .setUv2(light[i][0], light[i][1])
                        .setNormal(normal[i][0], normal[i][1], normal[i][2]);
            }
        }
        corner = -1;
    }

    private static int brighten(int value, float factor) {
        return Math.min(255, (int) (value * factor));
    }

    @Override
    public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        color[corner][0] = red;
        color[corner][1] = green;
        color[corner][2] = blue;
        color[corner][3] = alpha;
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        uv[corner][0] = u;
        uv[corner][1] = v;
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        light[corner][0] = u;
        light[corner][1] = v;
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        normal[corner][0] = x;
        normal[corner][1] = -y;
        normal[corner][2] = z;
        return this;
    }
}
