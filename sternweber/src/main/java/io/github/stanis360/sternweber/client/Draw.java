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
    static final RenderType SOLID = create("sternweber_solid", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
            CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setCullState(NO_CULL).createCompositeState(false));

    private static final Vector3f[][] CUBE = {
            face(0, 0, 0, 0, 0, 1, 1, 0, 1, 1, 0, 0), face(0, 1, 0, 1, 1, 0, 1, 1, 1, 0, 1, 1),
            face(0, 0, 0, 1, 0, 0, 1, 1, 0, 0, 1, 0), face(0, 0, 1, 0, 1, 1, 1, 1, 1, 1, 0, 1),
            face(0, 0, 0, 0, 1, 0, 0, 1, 1, 0, 0, 1), face(1, 0, 0, 1, 0, 1, 1, 1, 1, 1, 1, 0)};
    private static final float[] SHADE = {0.84f, 1, 0.96f, 0.96f, 0.9f, 0.9f};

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

    /** Stufiger Lichtschein in Kreuzform, immer zur Kamera gedreht. */
    static void halo(PoseStack pose, VertexConsumer out, Quaternionf camera, float size, int rgb, float alpha) {
        pose.pushPose();
        pose.mulPose(camera);
        PoseStack.Pose last = pose.last();
        flat(last, out, size, size, rgb, alpha * 0.16f);
        flat(last, out, size * 0.66f, size * 0.66f, rgb, alpha * 0.22f);
        flat(last, out, size * 1.45f, size * 0.3f, rgb, alpha * 0.2f);
        flat(last, out, size * 0.3f, size * 1.45f, rgb, alpha * 0.2f);
        pose.popPose();
    }

    private static void flat(PoseStack.Pose pose, VertexConsumer out, float w, float h, int rgb, float alpha) {
        int color = argb(rgb, alpha);
        vertex(pose, out, -w, -h, 0, color);
        vertex(pose, out, w, -h, 0, color);
        vertex(pose, out, w, h, 0, color);
        vertex(pose, out, -w, h, 0, color);
    }
}
