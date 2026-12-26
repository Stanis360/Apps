package io.github.stanis360.lebendeswerkzeug.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.lebendeswerkzeug.LebendesWerkzeug;
import io.github.stanis360.lebendeswerkzeug.offshoot.Kind;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Zeichnet das Werkzeug und seine Ableger aus Quadern. Maße in Pixeln um die Mitte, y zeigt nach oben. */
final class Critter {
    static final ResourceLocation SKIN = LebendesWerkzeug.id("textures/entity/skin.png");
    static final RenderType TYPE = RenderType.entityCutoutNoCull(SKIN);
    static final int PICKAXE = 0;
    static final int AXE = 1;
    static final int SHOVEL = 2;
    static final int SWORD = 3;
    private static final int WHITE = 0xFFF6EFE2;
    private static final int DARK = 0xFF16121C;

    /** Farben je Stufe: Metall, Wurzel, Leuchten, Iris. */
    private static final int[][] COLORS = {
            {0xFFE07A4C, 0xFF7E5439, 0xFFFFC777, 0xFF35B08F},
            {0xFFD9DEE6, 0xFF6E5546, 0xFF8FE3FF, 0xFF3D94DE},
            {0xFF7E9CEB, 0xFF4A5488, 0xFFF4F8FF, 0xFFF0B62E},
            {0xFFEC7FD2, 0xFF4E3780, 0xFFFFE3A0, 0xFFFF8A34},
            {0xFF54408C, 0xFF2A2347, 0xFF76FFE6, 0xFF22D8C0}};

    /** Kopfteile je Form: Mitte x, y, dann Breite, Höhe, Tiefe und Drehung. Gleich viele je Form, damit sie ineinander übergehen. */
    static final float[][][] FORMS = {
            {{0, 7.6f, 5.4f, 5, 4.2f, 0}, {-4.2f, 7.7f, 4, 3.6f, 3, 8}, {-7.3f, 6.5f, 4, 2.8f, 2.4f, 30}, {-9.7f, 4.3f, 3.6f, 1.7f, 1.6f, 54},
                    {4.2f, 7.7f, 4, 3.6f, 3, -8}, {7.3f, 6.5f, 4, 2.8f, 2.4f, -30}, {9.7f, 4.3f, 3.6f, 1.7f, 1.6f, -54}, {0, 10.5f, 3, 1.2f, 2.4f, 0}, {0, 4.5f, 3.6f, 1.4f, 3.4f, 0}},
            {{0, 7, 5.2f, 5, 4.2f, 0}, {-3.8f, 7, 3.4f, 5.4f, 2.8f, 0}, {-6.3f, 7, 2.6f, 8.4f, 2, 0}, {-8.1f, 7, 1.4f, 11, 1, 0},
                    {3.6f, 7.2f, 2.8f, 3.2f, 2.6f, 0}, {5.6f, 7.2f, 1.8f, 2.2f, 1.8f, 0}, {7, 7.2f, 1.4f, 1.2f, 1, 0}, {0, 9.9f, 3, 1.2f, 2.4f, 0}, {0, 4, 3.6f, 1.4f, 3.4f, 0}},
            {{0, 5, 5, 4.8f, 4, 0}, {-2, 9.4f, 4, 4.6f, 1.6f, 0}, {-1.9f, 12.6f, 3.6f, 2.6f, 1.4f, 0}, {-1.1f, 14.4f, 2.2f, 1.6f, 1.2f, 0},
                    {2, 9.4f, 4, 4.6f, 1.6f, 0}, {1.9f, 12.6f, 3.6f, 2.6f, 1.4f, 0}, {1.1f, 14.4f, 2.2f, 1.6f, 1.2f, 0}, {0, 10, 1.6f, 6, 2.4f, 0}, {0, 2.1f, 5.6f, 1.4f, 2.6f, 0}},
            {{0, 3.6f, 5, 4.8f, 4, 0}, {-1.1f, 8.6f, 2.2f, 6, 1.4f, 0}, {-1, 13, 2, 4.4f, 1.2f, 0}, {-.6f, 16.4f, 1.2f, 3, 1, 0},
                    {1.1f, 8.6f, 2.2f, 6, 1.4f, 0}, {1, 13, 2, 4.4f, 1.2f, 0}, {.6f, 16.4f, 1.2f, 3, 1, 0}, {0, 10.6f, 1, 9, 2, 0}, {0, .8f, 9.6f, 1.6f, 2.8f, 0}}};

    private final PoseStack pose;
    private final VertexConsumer out;
    private final int light;
    private final int[] colors;

    Critter(PoseStack pose, VertexConsumer out, int light, int stage) {
        this.pose = pose;
        this.out = out;
        this.light = light;
        colors = COLORS[Math.clamp(stage, 1, COLORS.length) - 1];
    }

    static int glow(int stage) {
        return COLORS[Math.clamp(stage, 1, COLORS.length) - 1][2];
    }

    static int metal(int stage) {
        return COLORS[Math.clamp(stage, 1, COLORS.length) - 1][0];
    }

    private void box(int tile, int color, int light, float x, float y, float z, float w, float h, float d) {
        Boxes.box(pose.last(), out, tile, color, light, x - w / 2, y - h / 2, z - d / 2, x + w / 2, y + h / 2, z + d / 2);
    }

    private void turned(int tile, int color, int light, float x, float y, float z, float w, float h, float d, float angle) {
        pose.pushPose();
        pose.translate(x / 16, y / 16, z / 16);
        pose.mulPose(Axis.ZP.rotationDegrees(angle));
        box(tile, color, light, 0, 0, 0, w, h, d);
        pose.popPose();
    }

    /** Ein Auge auf der Vorderseite (z = 0, Blick nach +z). {@code open} von 0 bis 1. */
    private void eye(float size, float lookX, float lookY, float open) {
        float w = size;
        float h = size * 0.94f;
        box(Boxes.PLAIN, DARK, light, 0, 0, 0, w + 0.7f, h + 0.7f, 0.3f);
        box(Boxes.PLAIN, WHITE, bright(0.5f), 0, 0, 0.12f, w, h, 0.3f);
        float ix = lookX * w * 0.24f;
        float iy = lookY * h * 0.2f;
        box(Boxes.PLAIN, colors[3], bright(0.8f), ix, iy, 0.24f, w * 0.56f, h * 0.64f, 0.3f);
        box(Boxes.PLAIN, DARK, light, ix, iy, 0.34f, w * 0.26f, h * 0.44f, 0.3f);
        box(Boxes.PLAIN, 0xFFFFFFFF, LightTexture.FULL_BRIGHT, ix + w * 0.12f, iy + h * 0.17f, 0.42f, w * 0.16f, h * 0.16f, 0.3f);
        if (open < 0.99f) {
            float lid = h * (1 - open);
            box(Boxes.METAL, Boxes.shade(colors[0], 0.82f), light, 0, h / 2 - lid / 2, 0.52f, w + 0.1f, lid, 0.3f);
        }
    }

    /** Helligkeit, die auch im Dunkeln nie ganz verschwindet. */
    private int bright(float least) {
        int block = Math.max(LightTexture.block(light), (int) (15 * least));
        return LightTexture.pack(block, LightTexture.sky(light));
    }

    static float blink(float time, int seed) {
        float t = (time + seed * 37) % 97;
        return t < 6 ? Math.abs(t - 3) / 3 : 1;
    }

    /**
     * @param head  Kopfteile wie in {@link #FORMS}
     * @param time  Ticks, für Atmen, Blinzeln und Wackeln
     * @param sated 0 hungrig bis 1 satt, ein hungriges Werkzeug lässt das Lid hängen
     */
    void tool(float[][] head, float time, int stage, int buds, float sated, float lookX, float lookY) {
        float breath = 1 + 0.025f * Mth.sin(time * 0.12f);
        float sway = Mth.sin(time * 0.09f);
        int metal = colors[0];
        int root = colors[1];
        int glow = colors[2];
        // Griff aus verdrehten Wurzeln
        box(Boxes.ROOT, Boxes.shade(root, 1.15f), light, 0, -11.2f, 0, 3.4f, 2.2f, 3.4f);
        turned(Boxes.ROOT, root, light, 0.2f, -8.6f, 0, 2.6f, 3.8f, 2.6f, 5 + sway);
        turned(Boxes.ROOT, Boxes.shade(root, 1.12f), light, 0.3f, -5.3f, 0, 2.3f, 3.8f, 2.3f, -6 - sway);
        turned(Boxes.ROOT, root, light, -0.2f, -2, 0, 2.4f, 3.8f, 2.4f, 5 + sway);
        float neck = head[8][1];
        float from = -0.6f;
        if (neck > from) {
            box(Boxes.ROOT, Boxes.shade(root, 1.12f), light, 0, (from + neck) / 2, 0, 2.5f, neck - from + 0.6f, 2.5f);
        }
        if (stage >= 3) {
            for (int i = 0; i < 3; i++) {
                turned(Boxes.GLOW, glow, LightTexture.FULL_BRIGHT, 0, -8.6f + i * 3.3f, 0, 2.9f, 0.5f, 2.9f, 18 * (i % 2 * 2 - 1));
            }
        }
        for (int i = 0; i < Math.min(4, buds); i++) {
            float side = i % 2 * 2 - 1;
            float y = -8.4f + i * 2.5f;
            float puls = 1 + 0.08f * Mth.sin(time * 0.2f + i * 2);
            box(Boxes.METAL, Boxes.mix(metal, glow, 0.35f), light, side * 2.3f, y, 0, 2.1f * puls, 2.1f * puls, 2.1f * puls);
            box(Boxes.PLAIN, DARK, light, side * 2.4f, y + 0.1f, 1.05f, 0.7f, 0.7f * blink(time, i + 3) + 0.05f, 0.3f);
            box(Boxes.PLAIN, DARK, light, side * 2.4f, y + 0.1f, -1.05f, 0.7f, 0.7f * blink(time, i + 3) + 0.05f, 0.3f);
        }
        // Kopf
        for (int i = 1; i < head.length; i++) {
            float[] p = head[i];
            boolean tip = i == 3 || i == 6;
            boolean inner = i == 7 || i == 8;
            int color = tip ? Boxes.mix(metal, glow, 0.55f) : inner ? Boxes.mix(root, metal, 0.35f) : Boxes.shade(metal, i % 3 == 1 ? 0.94f : 1.02f);
            turned(i == 8 ? Boxes.ROOT : Boxes.METAL, color, tip && stage >= 3 ? LightTexture.FULL_BRIGHT : light, p[0], p[1], 0, p[2], p[3], p[4], p[5]);
        }
        float[] core = head[0];
        pose.pushPose();
        pose.translate(core[0] / 16, core[1] / 16, 0);
        pose.scale(breath, breath, breath);
        box(Boxes.METAL, metal, light, 0, 0, 0, core[2], core[3], core[4]);
        if (stage >= 2) {
            for (int side = -1; side <= 1; side += 2) {
                turned(Boxes.METAL, Boxes.shade(metal, 1.08f), light, side * 2.1f, core[3] / 2 + 0.7f, 0, 1, 1.8f, 1.6f, -side * 14 - side * sway * 3);
            }
        }
        if (stage >= 4) {
            for (int side = -1; side <= 1; side += 2) {
                for (int z = -1; z <= 1; z += 2) {
                    turned(Boxes.TOOTH, WHITE, light, side * 1.6f, -core[3] / 2 - 0.4f, z * (core[4] / 2 - 0.3f), 0.8f, 1.4f, 0.6f, 0);
                }
            }
        }
        float open = blink(time, 0) * (sated <= 0 ? 0.42f : sated < 0.15f ? 0.7f : 1);
        for (int side = 0; side < 2; side++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180 * side));
            pose.translate(0, 0, (core[4] / 2 + 0.1f) / 16);
            eye(3.7f, side == 0 ? lookX : -lookX, lookY, open);
            pose.popPose();
        }
        pose.popPose();
        if (stage >= 5) {
            // Splitter kreisen um den Kopf.
            for (int i = 0; i < 5; i++) {
                float a = time * 0.05f + i * Mth.TWO_PI / 5;
                pose.pushPose();
                pose.translate(Mth.cos(a) * 6.5f / 16, (core[1] + 1.5f * Mth.sin(a * 2 + i)) / 16, Mth.sin(a) * 5f / 16);
                pose.mulPose(Axis.YP.rotation(-a));
                pose.mulPose(Axis.ZP.rotationDegrees(45));
                box(Boxes.GLOW, glow, LightTexture.FULL_BRIGHT, 0, 0, 0, 1, 1, 1);
                pose.popPose();
            }
        }
    }

    /** Ein Ableger, Blick nach -z, der Rücken klebt bei z = 8. {@code bite} läuft beim Arbeiten von 1 auf 0. */
    void offshoot(Kind kind, float time, int stage, float bite, float lookX, float lookY) {
        int metal = colors[0];
        int root = colors[1];
        int glow = colors[2];
        float breath = 0.25f * Mth.sin(time * 0.1f);
        float push = bite * 1.6f;
        // Fuß und Hals
        box(Boxes.ROOT, root, light, 0, 0, 7, 9, 9, 2);
        for (int i = 0; i < 4; i++) {
            float a = Mth.HALF_PI * i + Mth.HALF_PI / 2;
            box(Boxes.ROOT, Boxes.shade(root, 1.15f), light, Mth.cos(a) * 5.4f, Mth.sin(a) * 5.4f, 7.2f, 3.4f, 3.4f, 1.6f);
        }
        box(Boxes.ROOT, Boxes.shade(root, 1.1f), light, 0, 0, 5, 5.2f, 5.2f, 3);
        box(Boxes.GLOW, stage >= 3 ? glow : Boxes.shade(root, 0.8f), stage >= 3 ? LightTexture.FULL_BRIGHT : light, 0, 0, 4.4f, 5.8f, 5.8f, 0.8f);
        pose.pushPose();
        pose.translate(0, 0, -push / 16);
        switch (kind) {
            case NIBBLER -> {
                float gape = 16 + 6 * Mth.sin(time * 0.1f) - 16 * bite + (bite > 0 ? 14 * Mth.sin(bite * Mth.PI) : 0);
                box(Boxes.METAL, metal, light, 0, 0, 2, 9 + breath, 8 + breath, 4.4f);
                for (int half = -1; half <= 1; half += 2) {
                    pose.pushPose();
                    pose.translate(0, half * 0.6f / 16, 1f / 16);
                    pose.mulPose(Axis.XP.rotationDegrees(half * Math.max(2, gape)));
                    box(Boxes.METAL, half > 0 ? metal : Boxes.shade(metal, 0.88f), light, 0, half * 2.2f, -4, 9.6f, 3.4f, 7.4f);
                    box(Boxes.GUM, 0xFFB8485C, light, 0, half * 0.45f, -3.7f, 8.2f, 0.5f, 6.4f);
                    for (int i = 0; i < 4; i++) {
                        box(Boxes.TOOTH, WHITE, light, -3.3f + i * 2.2f, half * 0.1f, -7.2f, 1.2f, 1.5f, 0.9f);
                    }
                    for (int side = -1; side <= 1; side += 2) {
                        box(Boxes.TOOTH, WHITE, light, side * 4.3f, half * 0.1f, -4.4f, 0.8f, 1.3f, 1.2f);
                        if (half > 0) {
                            pose.pushPose();
                            pose.translate(side * 2.6f / 16, 4.6f / 16, -1.8f / 16);
                            box(Boxes.METAL, Boxes.shade(metal, 1.06f), light, 0, 0, 0, 3.8f, 3, 3.6f);
                            pose.mulPose(Axis.YP.rotationDegrees(180));
                            pose.translate(0, 0.2f / 16, 1.8f / 16);
                            eye(2.5f, lookX, lookY, blink(time, 1));
                            pose.popPose();
                        }
                    }
                    pose.popPose();
                }
            }
            case SETTER -> {
                body(metal, breath, time, lookX, lookY);
                for (int side = -1; side <= 1; side += 2) {
                    pose.pushPose();
                    pose.translate(side * 5.2f / 16, -0.5f / 16, 1f / 16);
                    pose.mulPose(Axis.YP.rotationDegrees(side * (10 - 24 * bite)));
                    box(Boxes.ROOT, root, light, 0, 0, -1.6f, 1.8f, 1.8f, 4.6f);
                    box(Boxes.METAL, Boxes.mix(metal, glow, 0.3f), light, -side * 0.3f, 0, -5.2f, 2.2f, 4.4f, 3.2f);
                    for (int f = -1; f <= 1; f++) {
                        box(Boxes.METAL, metal, light, -side * 0.8f, f * 1.6f, -7.2f, 1.2f, 1.1f, 1.8f);
                    }
                    pose.popPose();
                }
            }
            case TAPPER -> {
                body(metal, breath, time, lookX, lookY);
                float reach = bite * 2.2f;
                // Ein langer Finger auf der Stirn
                box(Boxes.ROOT, root, light, 0, 5.2f, 1, 3, 2.4f, 3);
                turnedX(Boxes.ROOT, Boxes.shade(root, 1.15f), 0, 6.2f, -1.4f, 1.9f, 1.9f, 4.6f, 8 * Mth.sin(time * 0.08f) * (1 - bite));
                box(Boxes.METAL, metal, light, 0, 5.8f, -4.4f - reach / 2, 1.8f, 1.8f, 3.6f + reach);
                box(Boxes.GLOW, glow, LightTexture.FULL_BRIGHT, 0, 5.7f, -6.6f - reach, 1.4f, 1.4f, 1.2f);
            }
        }
        pose.popPose();
    }

    private void turnedX(int tile, int color, float x, float y, float z, float w, float h, float d, float angle) {
        pose.pushPose();
        pose.translate(x / 16, y / 16, z / 16);
        pose.mulPose(Axis.XP.rotationDegrees(angle));
        box(tile, color, light, 0, 0, 0, w, h, d);
        pose.popPose();
    }

    private void body(int metal, float breath, float time, float lookX, float lookY) {
        box(Boxes.METAL, metal, light, 0, 0, 1, 8.4f + breath, 8.4f + breath, 6);
        box(Boxes.METAL, Boxes.shade(metal, 1.05f), light, 0, 0, 1, 6.6f, 9.6f + breath, 4.6f);
        box(Boxes.METAL, Boxes.shade(metal, 0.95f), light, 0, 0, 1, 9.6f + breath, 6.6f, 4.6f);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.translate(0, 0, 2.1f / 16);
        eye(5.4f, lookX, lookY, blink(time, 2));
        pose.popPose();
    }
}
