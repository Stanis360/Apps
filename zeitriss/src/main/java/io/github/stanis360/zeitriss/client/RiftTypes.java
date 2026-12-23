package io.github.stanis360.zeitriss.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;

/** Leuchtende Formen ohne Textur. Die Klasse erbt nur, um an die geschützten Bausteine von Minecraft zu kommen. */
final class RiftTypes extends RenderType {
    /** Hellt nur auf und verdeckt nichts. */
    static final RenderType GLOW = create("zeitriss_glow", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 65536, false, true,
            CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setWriteMaskState(COLOR_WRITE)
                    .setTransparencyState(LIGHTNING_TRANSPARENCY).setCullState(NO_CULL).createCompositeState(false));
    /** Leuchtet ohne Licht und Schatten. */
    static final RenderType SOLID = create("zeitriss_solid", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 16384, false, false,
            CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setWriteMaskState(COLOR_DEPTH_WRITE).setCullState(NO_CULL).createCompositeState(false));

    private RiftTypes() {
        super("", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { });
    }

    static void cube(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float half, int color) {
        for (int axis = 0; axis < 3; axis++) {
            for (int sign = -1; sign <= 1; sign += 2) {
                for (int corner = 0; corner < 4; corner++) {
                    float a = corner == 1 || corner == 2 ? half : -half;
                    float b = corner >= 2 ? half : -half;
                    float s = sign * half;
                    out.addVertex(pose, x + (axis == 0 ? s : a), y + (axis == 1 ? s : axis == 0 ? a : b), z + (axis == 2 ? s : b)).setColor(color);
                }
            }
        }
    }

    /** Balken mit rechteckigem Querschnitt, an beiden Enden mit eigener Farbe. */
    static void beam(PoseStack.Pose pose, VertexConsumer out, Vec3 from, Vec3 to, double width, int start, int end) {
        Vec3 along = to.subtract(from).normalize();
        Vec3 side = along.cross(Math.abs(along.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize().scale(width);
        Vec3 up = along.cross(side).normalize().scale(width);
        Vec3[] corners = {side.add(up), side.subtract(up), side.scale(-1).subtract(up), up.subtract(side)};
        for (int i = 0; i < 4; i++) {
            Vec3 a = corners[i];
            Vec3 b = corners[(i + 1) % 4];
            point(pose, out, from.add(a), start);
            point(pose, out, from.add(b), start);
            point(pose, out, to.add(b), end);
            point(pose, out, to.add(a), end);
        }
    }

    static void point(PoseStack.Pose pose, VertexConsumer out, Vec3 at, int color) {
        out.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(color);
    }

    static int color(int rgb, double alpha) {
        return (int) (Math.clamp(alpha, 0, 1) * 255) << 24 | rgb & 0xFFFFFF;
    }

    static int mix(int a, int b, double t) {
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            double v = (a >> shift & 255) * (1 - t) + (b >> shift & 255) * t;
            result |= (int) Math.clamp(v, 0, 255) << shift;
        }
        return result;
    }
}
