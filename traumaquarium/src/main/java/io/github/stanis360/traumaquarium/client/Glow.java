package io.github.stanis360.traumaquarium.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Weiches Licht: eine Scheibe, die zur Kamera zeigt und nach außen verblasst. */
final class Glow extends RenderType {
    private static final RenderType LIGHT = create("traumaquarium_light", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
            CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setWriteMaskState(COLOR_WRITE)
                    .setTransparencyState(LIGHTNING_TRANSPARENCY).setCullState(NO_CULL).createCompositeState(false));
    private static final int SLICES = 24;
    private static final int RINGS = 6;

    private Glow(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    static void spark(PoseStack pose, MultiBufferSource buffers, float radius, int rgb, float alpha) {
        Vector3f center = pose.last().pose().transformPosition(new Vector3f());
        pose.pushPose();
        pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 0, 1), center.negate().normalize()));
        VertexConsumer out = buffers.getBuffer(LIGHT);
        Matrix4f matrix = pose.last().pose();
        for (int s = 0; s < SLICES; s++) {
            double a = Math.PI * 2 * s / SLICES;
            double b = Math.PI * 2 * (s + 1) / SLICES;
            for (int r = 0; r < RINGS; r++) {
                float t0 = r / (float) RINGS;
                float t1 = (r + 1) / (float) RINGS;
                corner(out, matrix, a, t0, radius, rgb, alpha);
                corner(out, matrix, b, t0, radius, rgb, alpha);
                corner(out, matrix, b, t1, radius, rgb, alpha);
                corner(out, matrix, a, t1, radius, rgb, alpha);
            }
        }
        pose.popPose();
    }

    private static void corner(VertexConsumer out, Matrix4f matrix, double angle, float t, float radius, int rgb, float alpha) {
        int a = Math.round(255 * alpha * (1 - t) * (1 - t));
        out.addVertex(matrix, (float) Math.cos(angle) * t * radius, (float) Math.sin(angle) * t * radius, 0).setColor(a << 24 | rgb & 0xFFFFFF);
    }
}
