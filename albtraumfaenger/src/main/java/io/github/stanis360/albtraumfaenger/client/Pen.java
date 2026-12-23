package io.github.stanis360.albtraumfaenger.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.albtraumfaenger.Albtraumfaenger;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Zeichnet Quader, Fäden und weiches Licht. Alle Wesen und der Traumfänger bestehen daraus. */
final class Pen {
    private static final float[] SHADE = {0.55f, 1, 0.82f, 0.82f, 0.7f, 0.7f};
    private static final int[][] NORMALS = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
    private static final float[][] CORNERS = {
            {-1, -1, 1, -1, -1, -1, 1, -1, -1, 1, -1, 1}, {-1, 1, -1, -1, 1, 1, 1, 1, 1, 1, 1, -1},
            {1, 1, -1, 1, -1, -1, -1, -1, -1, -1, 1, -1}, {-1, 1, 1, -1, -1, 1, 1, -1, 1, 1, 1, 1},
            {-1, 1, -1, -1, -1, -1, -1, -1, 1, -1, 1, 1}, {1, 1, 1, 1, -1, 1, 1, -1, -1, 1, 1, -1}};
    /** Zum Vermeiden von Neuanlagen je Bild. Wird beim Neuladen der Texturen geleert. */
    private static final Map<String, TextureAtlasSprite> SPRITES = new HashMap<>();

    final PoseStack pose;
    final MultiBufferSource buffers;
    int light;
    /** Aufhellen nach einem Treffer, 0 bis 1. */
    float flash;
    /** Bildpunkte der Textur je Längeneinheit: 16 bei Blöcken, 1 wenn in Sechzehnteln gezeichnet wird. */
    float texels = 16;
    /** Im Menü gibt es keine Kamera, zu der sich ein Lichtfleck drehen müsste. */
    boolean inMenu;

    Pen(PoseStack pose, MultiBufferSource buffers, int light) {
        this.pose = pose;
        this.buffers = buffers;
        this.light = light;
    }

    static void forgetSprites() {
        SPRITES.clear();
    }

    static TextureAtlasSprite sprite(String name) {
        return SPRITES.computeIfAbsent(name, n -> Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(Albtraumfaenger.id("block/" + n)));
    }

    // ---------------------------------------------------------------- Quader

    /** Quader um einen Mittelpunkt, vom Licht der Welt beschienen. */
    void box(String texture, float x, float y, float z, float width, float height, float depth, int rgb) {
        cuboid(texture, x, y, z, width, height, depth, rgb, light, true);
    }

    /** Quader, der von selbst leuchtet. */
    void glow(String texture, float x, float y, float z, float width, float height, float depth, int rgb) {
        cuboid(texture, x, y, z, width, height, depth, rgb, LightTexture.FULL_BRIGHT, false);
    }

    private void cuboid(String texture, float x, float y, float z, float width, float height, float depth, int rgb, int packedLight, boolean shaded) {
        TextureAtlasSprite sprite = sprite(texture);
        VertexConsumer out = buffers.getBuffer(GlowTypes.BLOCKS);
        PoseStack.Pose last = pose.last();
        for (int side = 0; side < 6; side++) {
            float across = side < 4 ? width : depth;
            float down = side < 2 ? depth : height;
            float u1 = sprite.getU(Mth.clamp(across * texels, 1, 16) / 16);
            float v1 = sprite.getV(Mth.clamp(down * texels, 1, 16) / 16);
            int color = tint(rgb, shaded ? SHADE[side] : 1);
            float[] c = CORNERS[side];
            for (int i = 0; i < 4; i++) {
                VertexConsumer v = out.addVertex(last, x + c[i * 3] * width / 2, y + c[i * 3 + 1] * height / 2, z + c[i * 3 + 2] * depth / 2).setColor(color)
                        .setUv(i < 2 ? sprite.getU0() : u1, i == 0 || i == 3 ? sprite.getV0() : v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight);
                if (inMenu) {
                    // Im Menü kommt das Licht von vorn unten, denn dort steht die Höhe auf dem Kopf.
                    v.setNormal(0, -0.7f, 0.7f);
                } else if (shaded) {
                    v.setNormal(last, NORMALS[side][0], NORMALS[side][1], NORMALS[side][2]);
                } else {
                    // Nach oben gerichtet bekommt jede Seite das volle Licht.
                    v.setNormal(0, 1, 0);
                }
            }
        }
    }

    /** Flaches Bild mit durchsichtigem Hintergrund, von beiden Seiten zu sehen. */
    void card(String texture, float x, float y, float width, float height, int rgb) {
        TextureAtlasSprite sprite = sprite(texture);
        VertexConsumer out = buffers.getBuffer(GlowTypes.BLOCKS);
        PoseStack.Pose last = pose.last();
        float[][] corners = {{x, y + height, sprite.getU0(), sprite.getV0()}, {x, y, sprite.getU0(), sprite.getV1()},
                {x + width, y, sprite.getU1(), sprite.getV1()}, {x + width, y + height, sprite.getU1(), sprite.getV0()}};
        for (float[] c : corners) {
            out.addVertex(last, c[0], c[1], 0).setColor(tint(rgb, 1)).setUv(c[2], c[3]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                    .setNormal(0, inMenu ? -0.7f : 1, inMenu ? 0.7f : 0);
        }
    }

    /** Stab von a nach b mit quadratischem Querschnitt. */
    void rod(String texture, Vector3f a, Vector3f b, float width, int rgb, boolean glowing) {
        Vector3f way = new Vector3f(b).sub(a);
        float length = way.length();
        if (length < 1e-4f) {
            return;
        }
        pose.pushPose();
        pose.translate((a.x + b.x) / 2, (a.y + b.y) / 2, (a.z + b.z) / 2);
        pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), way.normalize()));
        if (glowing) {
            glow(texture, 0, 0, 0, width, length, width, rgb);
        } else {
            box(texture, 0, 0, 0, width, length, width, rgb);
        }
        pose.popPose();
    }

    private int tint(int rgb, float shade) {
        int color = flash > 0 ? mix(rgb, 0xFFFFFF, flash) : rgb;
        return 0xFF000000 | (int) ((color >> 16 & 255) * shade) << 16 | (int) ((color >> 8 & 255) * shade) << 8 | (int) ((color & 255) * shade);
    }

    static int mix(int a, int b, float t) {
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            result |= (int) Mth.lerp(Mth.clamp(t, 0, 1), a >> shift & 255, b >> shift & 255) << shift;
        }
        return result;
    }

    // ---------------------------------------------------------------- Bewegen

    void push() {
        pose.pushPose();
    }

    void pop() {
        pose.popPose();
    }

    void move(float x, float y, float z) {
        pose.translate(x, y, z);
    }

    void turnX(float degrees) {
        pose.mulPose(Axis.XP.rotationDegrees(degrees));
    }

    void turnY(float degrees) {
        pose.mulPose(Axis.YP.rotationDegrees(degrees));
    }

    void turnZ(float degrees) {
        pose.mulPose(Axis.ZP.rotationDegrees(degrees));
    }

    // ---------------------------------------------------------------- Licht

    static int argb(float alpha, int rgb) {
        return Mth.clamp(Math.round(alpha * 255), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    /** Weicher Lichtfleck, der immer zur Kamera zeigt. */
    void halo(float x, float y, float z, float radius, int rgb, float alpha) {
        pose.pushPose();
        pose.translate(x, y, z);
        Vector3f center = pose.last().pose().transformPosition(new Vector3f());
        if (center.lengthSquared() > 1e-4f) {
            // Die Drehung der Umgebung aufheben, damit die Scheibe wirklich zur Kamera zeigt.
            Matrix4f matrix = pose.last().pose();
            float scale = matrix.getScale(new Vector3f()).x;
            matrix.identity().translation(center);
            if (!inMenu) {
                matrix.rotate(new Quaternionf().rotationTo(new Vector3f(0, 0, 1), new Vector3f(center).negate().normalize()));
            }
            matrix.scale(scale);
            disc(GlowTypes.LIGHT, radius, radius < 1 ? 16 : 32, radius < 1 ? 4 : 8, rgb, alpha);
        }
        pose.popPose();
    }

    private void disc(RenderType type, float radius, int slices, int rings, int rgb, float alpha) {
        VertexConsumer out = buffers.getBuffer(type);
        Matrix4f matrix = pose.last().pose();
        for (int s = 0; s < slices; s++) {
            double a = Math.PI * 2 * s / slices;
            double b = Math.PI * 2 * (s + 1) / slices;
            for (int r = 0; r < rings; r++) {
                float t0 = r / (float) rings;
                float t1 = (r + 1) / (float) rings;
                int c0 = argb(alpha * fade(t0), rgb);
                int c1 = argb(alpha * fade(t1), rgb);
                polar(out, matrix, a, t0 * radius, c0);
                polar(out, matrix, b, t0 * radius, c0);
                polar(out, matrix, b, t1 * radius, c1);
                polar(out, matrix, a, t1 * radius, c1);
            }
        }
    }

    /** Durchscheinende Scheibe in der Bildebene, innen und außen mit eigener Farbe. */
    void pane(float z, float radius, int inner, int outer) {
        VertexConsumer out = buffers.getBuffer(GlowTypes.HAZE);
        Matrix4f matrix = pose.last().pose();
        int parts = 48;
        for (int i = 0; i < parts; i++) {
            double a = Math.PI * 2 * i / parts;
            double b = Math.PI * 2 * (i + 1) / parts;
            out.addVertex(matrix, 0, 0, z).setColor(inner);
            out.addVertex(matrix, 0, 0, z).setColor(inner);
            out.addVertex(matrix, (float) Math.cos(b) * radius, (float) Math.sin(b) * radius, z).setColor(outer);
            out.addVertex(matrix, (float) Math.cos(a) * radius, (float) Math.sin(a) * radius, z).setColor(outer);
        }
    }

    private static float fade(float t) {
        return (1 - t) * (1 - t) * (1 - 0.5f * t);
    }

    private static void polar(VertexConsumer out, Matrix4f matrix, double angle, float radius, int color) {
        out.addVertex(matrix, (float) Math.cos(angle) * radius, (float) Math.sin(angle) * radius, 0).setColor(color);
    }

    /** Waagerechter Kreisring mit Farbverlauf. */
    void band(RenderType type, float y, float inner, float outer, int innerColor, int outerColor) {
        VertexConsumer out = buffers.getBuffer(type);
        Matrix4f matrix = pose.last().pose();
        int parts = 72;
        for (int i = 0; i < parts; i++) {
            double a = Math.PI * 2 * i / parts;
            double b = Math.PI * 2 * (i + 1) / parts;
            flat(out, matrix, a, inner, y, innerColor);
            flat(out, matrix, b, inner, y, innerColor);
            flat(out, matrix, b, outer, y, outerColor);
            flat(out, matrix, a, outer, y, outerColor);
        }
    }

    /** Aufrechte Wand entlang eines Kreises, unten und oben mit eigener Farbe. */
    void wall(RenderType type, float radius, float bottom, float top, int low, int high) {
        VertexConsumer out = buffers.getBuffer(type);
        Matrix4f matrix = pose.last().pose();
        int parts = 72;
        for (int i = 0; i < parts; i++) {
            double a = Math.PI * 2 * i / parts;
            double b = Math.PI * 2 * (i + 1) / parts;
            flat(out, matrix, a, radius, bottom, low);
            flat(out, matrix, b, radius, bottom, low);
            flat(out, matrix, b, radius, top, high);
            flat(out, matrix, a, radius, top, high);
        }
    }

    private static void flat(VertexConsumer out, Matrix4f matrix, double angle, float radius, float y, int color) {
        out.addVertex(matrix, (float) Math.cos(angle) * radius, y, (float) Math.sin(angle) * radius).setColor(color);
    }
}
