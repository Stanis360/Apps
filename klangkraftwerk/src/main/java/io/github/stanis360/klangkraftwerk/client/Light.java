package io.github.stanis360.klangkraftwerk.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;

/**
 * Zeichnet Formen aus reinem Licht. Sie verdecken nichts und werfen keinen Schatten.
 * Der Shader der Blitze ist Absicht: Beim einfacheren für Farben zerfallen Verläufe mit Shader-Paketen in Dreiecke.
 */
final class Light extends RenderStateShard {
    /** Hellt auf, was dahinter liegt. Kräftig bei Nacht. */
    static final RenderType GLOW = type("klang_glow", LIGHTNING_TRANSPARENCY);
    /** Deckt ab, damit die Farbe auch vor hellem Himmel zu sehen ist. */
    static final RenderType VEIL = type("klang_veil", TRANSLUCENT_TRANSPARENCY);
    private static final int DISC_EDGES = 16;

    private Light() {
        super("klang_light", () -> {}, () -> {});
    }

    private static RenderType type(String name, TransparencyStateShard transparency) {
        return RenderType.create(name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 4096, false, false,
                RenderType.CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setTransparencyState(transparency)
                        .setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    }

    static void vertex(PoseStack.Pose pose, VertexConsumer out, double x, double y, double z, int argb) {
        out.addVertex(pose, (float) x, (float) y, (float) z).setColor(argb);
    }

    static void vertex(PoseStack.Pose pose, VertexConsumer out, Vec3 p, int argb) {
        vertex(pose, out, p.x, p.y, p.z, argb);
    }

    /** Band zwischen zwei Punkten, das immer zur Kamera zeigt und zum Rand hin ausläuft. */
    static void beam(PoseStack.Pose pose, VertexConsumer out, Vec3 a, Vec3 b, Vec3 camera, double width, int fromColor, int toColor) {
        Vec3 side = b.subtract(a).cross(camera.subtract(a)).normalize().scale(width);
        for (int sign = -1; sign <= 1; sign += 2) {
            Vec3 edge = side.scale(sign);
            vertex(pose, out, a, fromColor);
            vertex(pose, out, b, toColor);
            vertex(pose, out, b.add(edge), toColor & 0xFFFFFF);
            vertex(pose, out, a.add(edge), fromColor & 0xFFFFFF);
        }
    }

    /** Runder Lichtschein, der zur Kamera zeigt. */
    static void halo(PoseStack.Pose pose, VertexConsumer out, Vec3 center, Vec3 camera, double radius, int argb) {
        Vec3 view = camera.subtract(center).normalize();
        Vec3 right = view.cross(Math.abs(view.y) > 0.98 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = right.cross(view);
        Vec3 last = center.add(right.scale(radius));
        for (int i = 1; i <= DISC_EDGES; i++) {
            double angle = Math.PI * 2 * i / DISC_EDGES;
            Vec3 next = center.add(right.scale(Math.cos(angle) * radius)).add(up.scale(Math.sin(angle) * radius));
            vertex(pose, out, center, argb);
            vertex(pose, out, last, argb & 0xFFFFFF);
            vertex(pose, out, next, argb & 0xFFFFFF);
            vertex(pose, out, center, argb);
            last = next;
        }
    }

    /** Flacher Ring um die Mitte, außen scharf und innen auslaufend, wie eine Welle auf dem Wasser. */
    static void wave(PoseStack.Pose pose, VertexConsumer out, double y, double radius, double width, int argb) {
        int edges = 24 + (int) radius * 4;
        double inner = Math.max(0, radius - width);
        for (int i = 0; i < edges; i++) {
            double a = Math.PI * 2 * i / edges;
            double b = Math.PI * 2 * (i + 1) / edges;
            vertex(pose, out, Math.cos(a) * radius, y, Math.sin(a) * radius, argb);
            vertex(pose, out, Math.cos(b) * radius, y, Math.sin(b) * radius, argb);
            vertex(pose, out, Math.cos(b) * inner, y, Math.sin(b) * inner, argb & 0xFFFFFF);
            vertex(pose, out, Math.cos(a) * inner, y, Math.sin(a) * inner, argb & 0xFFFFFF);
        }
    }
}
