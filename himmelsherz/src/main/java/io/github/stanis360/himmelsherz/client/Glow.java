package io.github.stanis360.himmelsherz.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Weiches Licht: Scheiben, die immer zur Kamera zeigen und nach außen stufenlos verblassen. */
final class Glow {
    private static final int SLICES = 64;
    private static final int RINGS = 10;
    private static final float CLOSER = 0.3f;
    private static final DoubleUnaryOperator ROUND = angle -> 1;

    private Glow() {}

    static int argb(float alpha, int rgb) {
        return Mth.clamp(Math.round(alpha * 255), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    /** Lichthof um eine Kugel: am Rand der Kugel am stärksten, bei {@code outer} unsichtbar. */
    static void halo(PoseStack pose, MultiBufferSource buffers, RenderType type, float ball, float outer, int rgb, float alpha) {
        halo(pose, buffers, type, ball, outer, rgb, alpha, ROUND);
    }

    /** Wie oben, {@code reach} streckt den Lichthof je nach Winkel, zum Beispiel für die Strahlen der Sonne. */
    static void halo(PoseStack pose, MultiBufferSource buffers, RenderType type, float ball, float outer, int rgb, float alpha, DoubleUnaryOperator reach) {
        Vector3f center = pose.last().pose().transformPosition(new Vector3f());
        float distance = center.length();
        if (distance <= ball * 1.02f) {
            return;
        }
        // Aus der Nähe wirkt eine Kugel breiter als ihr Durchmesser, die Scheibe muss mitwachsen.
        float scale = ball <= 0 ? 1 : Math.min(3, distance / Mth.sqrt(distance * distance - ball * ball));
        pose.pushPose();
        faceCamera(pose, center);
        pose.scale(scale, scale, scale);
        VertexConsumer out = buffers.getBuffer(type);
        Matrix4f matrix = pose.last().pose();
        // Etwas unter dem Rand anfangen, die Kugel verdeckt den Überstand.
        float inner = ball * 0.9f;
        for (int s = 0; s < SLICES; s++) {
            double a = Math.PI * 2 * s / SLICES;
            double b = Math.PI * 2 * (s + 1) / SLICES;
            float outerA = inner + (outer - inner) * (float) reach.applyAsDouble(a);
            float outerB = inner + (outer - inner) * (float) reach.applyAsDouble(b % (Math.PI * 2));
            for (int r = 0; r < RINGS; r++) {
                float t0 = r / (float) RINGS;
                float t1 = (r + 1) / (float) RINGS;
                int c0 = argb(alpha * fade(t0), rgb);
                int c1 = argb(alpha * fade(t1), rgb);
                polar(out, matrix, a, Mth.lerp(t0, inner, outerA), c0);
                polar(out, matrix, b, Mth.lerp(t0, inner, outerB), c0);
                polar(out, matrix, b, Mth.lerp(t1, inner, outerB), c1);
                polar(out, matrix, a, Mth.lerp(t1, inner, outerA), c1);
            }
        }
        pose.popPose();
    }

    private static float fade(float t) {
        return (1 - t) * (1 - t) * (1 - 0.5f * t);
    }

    /** Leuchtender Punkt ohne Kugel darin. */
    static void spark(PoseStack pose, MultiBufferSource buffers, float radius, int rgb, float alpha) {
        halo(pose, buffers, GlowTypes.LIGHT, 0, radius, rgb, alpha);
    }

    /**
     * Zieht alles, was danach gezeichnet wird, näher an die Kamera und verkleinert es passend. Im Bild bleibt es gleich
     * groß, aber der Boden schneidet große Lichthöfe nicht mehr mit einer harten Kante ab.
     */
    static void pullCloser(PoseStack pose) {
        Vector3f center = pose.last().pose().transformPosition(new Vector3f());
        PoseStack.Pose last = pose.last();
        last.pose().setTranslation(center.mul(CLOSER));
        pose.scale(CLOSER, CLOSER, CLOSER);
    }

    /** Helligkeit für gezeichnete Körper: nachts dunkler, aber nie ganz schwarz. */
    static float daylight(Level level, float partialTick) {
        return level instanceof ClientLevel client ? 0.45f + 0.55f * client.getSkyDarken(partialTick) : 1;
    }

    /** Dünne Kugelschale, von der man nur den Rand sieht, wie eine Druckwelle. */
    static void bubble(PoseStack pose, MultiBufferSource buffers, float radius, float thickness, int rgb, float alpha) {
        Vector3f center = pose.last().pose().transformPosition(new Vector3f());
        if (center.length() < radius * pose.last().pose().getScale(new Vector3f()).x) {
            return;
        }
        pose.pushPose();
        faceCamera(pose, center);
        float inner = Math.max(0, radius - thickness);
        band(pose, buffers, GlowTypes.LIGHT, 0, inner, argb(alpha * 0.12f, rgb), argb(alpha * 0.2f, rgb), true);
        band(pose, buffers, GlowTypes.LIGHT, inner, radius, argb(alpha * 0.2f, rgb), argb(alpha, rgb), true);
        band(pose, buffers, GlowTypes.LIGHT, radius, radius + thickness * 0.25f, argb(alpha, rgb), rgb & 0xFFFFFF, true);
        pose.popPose();
    }

    /** Flacher Kreisring mit Farbverlauf, waagerecht oder in der Bildebene. */
    static void band(PoseStack pose, MultiBufferSource buffers, RenderType type, float inner, float outer, int innerColor, int outerColor, boolean upright) {
        VertexConsumer out = buffers.getBuffer(type);
        Matrix4f matrix = pose.last().pose();
        int parts = SLICES * 2;
        for (int i = 0; i < parts; i++) {
            double a = Math.PI * 2 * i / parts;
            double b = Math.PI * 2 * (i + 1) / parts;
            ring(out, matrix, a, inner, innerColor, upright);
            ring(out, matrix, b, inner, innerColor, upright);
            ring(out, matrix, b, outer, outerColor, upright);
            ring(out, matrix, a, outer, outerColor, upright);
        }
    }

    /** Linie, die ihre Breite immer der Kamera zeigt und in der Ferne nicht zu flimmern beginnt. */
    static void line(PoseStack pose, MultiBufferSource buffers, RenderType type, Vector3f from, Vector3f to, float width, int fromColor, int toColor) {
        Matrix4f matrix = pose.last().pose();
        Vector3f a = matrix.transformPosition(new Vector3f(from));
        Vector3f b = matrix.transformPosition(new Vector3f(to));
        Vector3f side = new Vector3f(b).sub(a).cross(new Vector3f(a).add(b));
        if (side.lengthSquared() < 1e-9f) {
            return;
        }
        side.normalize();
        Vector3f sideA = new Vector3f(side).mul(Math.max(width, a.length() * 0.003f) / 2);
        Vector3f sideB = side.mul(Math.max(width, b.length() * 0.003f) / 2);
        VertexConsumer out = buffers.getBuffer(type);
        out.addVertex(a.x - sideA.x, a.y - sideA.y, a.z - sideA.z).setColor(fromColor);
        out.addVertex(a.x + sideA.x, a.y + sideA.y, a.z + sideA.z).setColor(fromColor);
        out.addVertex(b.x + sideB.x, b.y + sideB.y, b.z + sideB.z).setColor(toColor);
        out.addVertex(b.x - sideB.x, b.y - sideB.y, b.z - sideB.z).setColor(toColor);
    }

    /** Waagerechte Umlaufbahn. Hinter {@code head} (Bogenmaß) leuchtet sie auf und verblasst dann, wie ein Schweif. */
    static void orbit(PoseStack pose, MultiBufferSource buffers, float radius, float width, int rgb, float base, double head) {
        int parts = 128;
        for (int i = 0; i < parts; i++) {
            double a = head + Math.PI * 2 * i / parts;
            double b = head + Math.PI * 2 * (i + 1) / parts;
            float tail = (float) Math.pow(1 - i / (double) parts, 4) * 0.6f;
            float next = (float) Math.pow(1 - (i + 1) / (double) parts, 4) * 0.6f;
            line(pose, buffers, GlowTypes.HAZE, new Vector3f((float) Math.cos(a) * radius, 0, (float) Math.sin(a) * radius),
                    new Vector3f((float) Math.cos(b) * radius, 0, (float) Math.sin(b) * radius), width,
                    argb(base + tail, rgb), argb(base + next, rgb));
        }
    }

    private static void faceCamera(PoseStack pose, Vector3f center) {
        pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 0, 1), new Vector3f(center).negate().normalize()));
    }

    private static void polar(VertexConsumer out, Matrix4f matrix, double angle, float radius, int color) {
        out.addVertex(matrix, (float) Math.cos(angle) * radius, (float) Math.sin(angle) * radius, 0).setColor(color);
    }

    private static void ring(VertexConsumer out, Matrix4f matrix, double angle, float radius, int color, boolean upright) {
        float x = (float) Math.cos(angle) * radius;
        float y = (float) Math.sin(angle) * radius;
        out.addVertex(matrix, x, upright ? y : 0, upright ? 0 : y).setColor(color);
    }
}
