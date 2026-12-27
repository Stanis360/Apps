package io.github.stanis360.sternweber.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Einfache Formen aus farbigen Flächen, ohne Texturen. */
final class Draw extends RenderType {
    static final int WHITE = 0xFFFFFF;

    /** Leuchtet auf, was dahinter liegt. */
    static final RenderType GLOW = create("sternweber_glow", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, true,
            CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(LIGHTNING_TRANSPARENCY).setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    /** Schreibt auch die Tiefe, sonst zeichnet Minecraft Wolken davor, die eigentlich dahinter liegen. */
    static final RenderType CLOTH = create("sternweber_cloth", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, true,
            CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                    .createCompositeState(false));
    /** Wie GLOW, aber auch hinter Blöcken zu sehen. */
    static final RenderType THROUGH = create("sternweber_through", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, true,
            CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(LIGHTNING_TRANSPARENCY).setCullState(NO_CULL)
                    .setDepthTestState(NO_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    static final RenderType SOLID = create("sternweber_solid", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
            CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setCullState(NO_CULL).createCompositeState(false));

    private static final Vector3f[][] CUBE = {
            face(0, 0, 0, 0, 0, 1, 1, 0, 1, 1, 0, 0), face(0, 1, 0, 1, 1, 0, 1, 1, 1, 0, 1, 1),
            face(0, 0, 0, 1, 0, 0, 1, 1, 0, 0, 1, 0), face(0, 0, 1, 0, 1, 1, 1, 1, 1, 1, 0, 1),
            face(0, 0, 0, 0, 1, 0, 0, 1, 1, 0, 0, 1), face(1, 0, 0, 1, 0, 1, 1, 1, 1, 1, 1, 0)};
    private static final float[] SHADE = {0.84f, 1, 0.96f, 0.96f, 0.9f, 0.9f};

    private static final int DISC_PARTS = 16;
    private static final float[][] CIRCLE = new float[DISC_PARTS][];

    static {
        for (int i = 0; i < DISC_PARTS; i++) {
            CIRCLE[i] = new float[] {Mth.cos(Mth.TWO_PI * i / DISC_PARTS), Mth.sin(Mth.TWO_PI * i / DISC_PARTS)};
        }
    }

    private Draw() {
        super("sternweber", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { });
    }

    private static Vector3f[] face(float... c) {
        return new Vector3f[] {new Vector3f(c[0], c[1], c[2]), new Vector3f(c[3], c[4], c[5]), new Vector3f(c[6], c[7], c[8]), new Vector3f(c[9], c[10], c[11])};
    }

    static int argb(int rgb, float alpha) {
        return (int) (Mth.clamp(alpha, 0, 1) * 255) << 24 | rgb & 0xFFFFFF;
    }

    static int mix(int a, int b, float t) {
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            result |= (int) Mth.lerp(t, (a >> shift) & 255, (b >> shift) & 255) << shift;
        }
        return result;
    }

    static void vertex(PoseStack.Pose pose, VertexConsumer out, double x, double y, double z, int argb) {
        out.addVertex(pose, (float) x, (float) y, (float) z).setColor(argb);
    }

    /** Quader mit der Mitte im Ursprung der Pose. */
    static void box(PoseStack.Pose pose, VertexConsumer out, float w, float h, float d, int rgb, float alpha, boolean shaded) {
        for (int i = 0; i < CUBE.length; i++) {
            int color = argb(shaded ? mix(0, rgb, SHADE[i]) : rgb, alpha);
            for (Vector3f p : CUBE[i]) {
                vertex(pose, out, (p.x - 0.5f) * w, (p.y - 0.5f) * h, (p.z - 0.5f) * d, color);
            }
        }
    }

    /** Vier Flächen um eine Strecke, an beiden Enden verschieden dick und durchsichtig. */
    static void beam(PoseStack.Pose pose, VertexConsumer out, Vec3 a, Vec3 b, double widthA, double widthB, int rgb, float alphaA, float alphaB) {
        Vec3 along = b.subtract(a);
        if (along.lengthSqr() < 1e-8) {
            return;
        }
        along = along.normalize();
        Vec3 side = along.cross(Math.abs(along.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 other = along.cross(side);
        int colorA = argb(rgb, alphaA);
        int colorB = argb(rgb, alphaB);
        for (int i = 0; i < 4; i++) {
            Vec3 c = corner(side, other, i);
            Vec3 d = corner(side, other, i + 1);
            vertex(pose, out, a.x + c.x * widthA, a.y + c.y * widthA, a.z + c.z * widthA, colorA);
            vertex(pose, out, b.x + c.x * widthB, b.y + c.y * widthB, b.z + c.z * widthB, colorB);
            vertex(pose, out, b.x + d.x * widthB, b.y + d.y * widthB, b.z + d.z * widthB, colorB);
            vertex(pose, out, a.x + d.x * widthA, a.y + d.y * widthA, a.z + d.z * widthA, colorA);
        }
    }

    private static Vec3 corner(Vec3 side, Vec3 other, int i) {
        return switch (i & 3) {
            case 0 -> side.add(other);
            case 1 -> side.subtract(other);
            case 2 -> side.scale(-1).subtract(other);
            default -> other.subtract(side);
        };
    }

    /** Band aus Licht, das immer zur Kamera zeigt: in der Mitte hell, zu den Rändern hin weich. */
    static void ribbon(PoseStack.Pose pose, VertexConsumer out, Vec3 a, Vec3 b, Vec3 eye, double widthA, double widthB, int rgb, float alphaA, float alphaB) {
        Vec3 side = b.subtract(a).cross(eye.subtract(a));
        if (side.lengthSqr() < 1e-10) {
            return;
        }
        side = side.normalize();
        int colorA = argb(rgb, alphaA);
        int colorB = argb(rgb, alphaB);
        int edge = argb(rgb, 0);
        for (int sign = -1; sign <= 1; sign += 2) {
            Vec3 outA = a.add(side.scale(widthA * sign));
            Vec3 outB = b.add(side.scale(widthB * sign));
            vertex(pose, out, a.x, a.y, a.z, colorA);
            vertex(pose, out, b.x, b.y, b.z, colorB);
            vertex(pose, out, outB.x, outB.y, outB.z, edge);
            vertex(pose, out, outA.x, outA.y, outA.z, edge);
        }
    }

    /** Weicher, runder Lichtschein mit vier feinen Strahlen, immer zur Kamera gedreht. */
    static void halo(PoseStack pose, VertexConsumer out, Quaternionf camera, float size, int rgb, float alpha) {
        pose.pushPose();
        pose.mulPose(camera);
        PoseStack.Pose last = pose.last();
        disc(last, out, size * 1.25f, rgb, alpha * 0.45f);
        disc(last, out, size * 0.6f, rgb, alpha * 0.5f);
        ray(last, out, size * 2.1f, size * 0.09f, rgb, alpha * 0.7f);
        ray(last, out, size * 0.09f, size * 2.1f, rgb, alpha * 0.7f);
        pose.popPose();
    }

    /** Zwei Ringe statt einem, damit das Licht zum Rand hin immer langsamer abnimmt. */
    private static void disc(PoseStack.Pose pose, VertexConsumer out, float radius, int rgb, float alpha) {
        int center = argb(rgb, alpha);
        int middle = argb(rgb, alpha * 0.3f);
        int edge = argb(rgb, 0);
        for (int i = 0; i < DISC_PARTS; i += 2) {
            float[] a = CIRCLE[i];
            float[] b = CIRCLE[i + 1];
            float[] c = CIRCLE[(i + 2) % DISC_PARTS];
            float inner = radius * 0.45f;
            vertex(pose, out, 0, 0, 0, center);
            vertex(pose, out, a[0] * inner, a[1] * inner, 0, middle);
            vertex(pose, out, b[0] * inner, b[1] * inner, 0, middle);
            vertex(pose, out, c[0] * inner, c[1] * inner, 0, middle);
            band(pose, out, a, b, inner, radius, middle, edge);
            band(pose, out, b, c, inner, radius, middle, edge);
        }
    }

    private static void band(PoseStack.Pose pose, VertexConsumer out, float[] a, float[] b, float inner, float outer, int colorInner, int colorOuter) {
        vertex(pose, out, a[0] * inner, a[1] * inner, 0, colorInner);
        vertex(pose, out, a[0] * outer, a[1] * outer, 0, colorOuter);
        vertex(pose, out, b[0] * outer, b[1] * outer, 0, colorOuter);
        vertex(pose, out, b[0] * inner, b[1] * inner, 0, colorInner);
    }

    /** Raute, die nach außen spitz zuläuft und verblasst. */
    private static void ray(PoseStack.Pose pose, VertexConsumer out, float w, float h, int rgb, float alpha) {
        int center = argb(rgb, alpha);
        int edge = argb(rgb, 0);
        for (int x = -1; x <= 1; x += 2) {
            for (int y = -1; y <= 1; y += 2) {
                vertex(pose, out, 0, 0, 0, center);
                vertex(pose, out, w * x, 0, 0, edge);
                vertex(pose, out, 0, h * y, 0, edge);
                vertex(pose, out, 0, 0, 0, center);
            }
        }
    }
}
