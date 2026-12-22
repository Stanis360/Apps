package io.github.stanis360.miniplanet.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.miniplanet.logic.PlanetShape;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.state.BlockState;

/** Gezeichnete Himmelskörper: Kugeln aus Blöcken und leuchtende Hüllen. */
final class Shapes3D {
    private static final int MAX_BALL = 5;
    private static final List<List<PlanetShape.Cell>> SURFACES = new ArrayList<>();
    private static final int GLOW_SLICES = 32;
    private static final int GLOW_STACKS = 18;

    static {
        for (int r = 0; r <= MAX_BALL; r++) {
            List<PlanetShape.Cell> surface = new ArrayList<>();
            for (int i = 0; i < PlanetShape.count(r); i++) {
                PlanetShape.Cell c = PlanetShape.cell(i);
                boolean hidden = PlanetShape.isInside(Math.abs(c.x()) + 1, c.y(), c.z(), r)
                        && PlanetShape.isInside(c.x(), Math.abs(c.y()) + 1, c.z(), r)
                        && PlanetShape.isInside(c.x(), c.y(), Math.abs(c.z()) + 1, r);
                if (!hidden) {
                    surface.add(c);
                }
            }
            SURFACES.add(List.copyOf(surface));
        }
    }

    private Shapes3D() {}

    /** Kugel aus echten Blockmodellen um den aktuellen Ursprung, {@code blockSize} ist die Kantenlänge eines Blocks. */
    static void blockBall(PoseStack pose, MultiBufferSource buffers, int radius, float blockSize, Function<PlanetShape.Cell, BlockState> blocks) {
        BlockRenderDispatcher renderer = Minecraft.getInstance().getBlockRenderer();
        pose.pushPose();
        pose.scale(blockSize, blockSize, blockSize);
        for (PlanetShape.Cell c : SURFACES.get(Math.min(radius, MAX_BALL))) {
            pose.pushPose();
            pose.translate(c.x() - 0.5, c.y() - 0.5, c.z() - 0.5);
            renderer.renderSingleBlock(blocks.apply(c), pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    net.neoforged.neoforge.client.model.data.ModelData.EMPTY, null);
            pose.popPose();
        }
        pose.popPose();
    }

    static void block(PoseStack pose, MultiBufferSource buffers, BlockState state, float size) {
        pose.pushPose();
        pose.scale(size, size, size);
        pose.translate(-0.5, -0.5, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, pose, buffers, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, net.neoforged.neoforge.client.model.data.ModelData.EMPTY, null);
        pose.popPose();
    }

    /** Durchscheinende, leuchtende Kugel. */
    static void glow(PoseStack pose, MultiBufferSource buffers, float radius, int argb) {
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        PoseStack.Pose last = pose.last();
        for (int stack = 0; stack < GLOW_STACKS; stack++) {
            double t0 = Math.PI * stack / GLOW_STACKS;
            double t1 = Math.PI * (stack + 1) / GLOW_STACKS;
            for (int slice = 0; slice < GLOW_SLICES; slice++) {
                double p0 = Math.PI * 2 * slice / GLOW_SLICES;
                double p1 = Math.PI * 2 * (slice + 1) / GLOW_SLICES;
                vertex(out, last, radius, t0, p0, argb);
                vertex(out, last, radius, t0, p1, argb);
                vertex(out, last, radius, t1, p1, argb);
                vertex(out, last, radius, t1, p0, argb);
            }
        }
    }

    /** Mehrere Hüllen ineinander, damit der Rand weich ausläuft statt hart abzubrechen. */
    static void softGlow(PoseStack pose, MultiBufferSource buffers, float inner, float outer, int rgb, float alpha, int layers) {
        for (int i = 0; i < layers; i++) {
            float t = i / (float) (layers - 1);
            int a = Math.clamp(Math.round(255 * alpha * (1 - 0.8f * t) / layers * 1.8f), 0, 255);
            glow(pose, buffers, inner + (outer - inner) * t * t, a << 24 | rgb);
        }
    }

    /** Dünner leuchtender Kreis in der waagerechten Ebene. */
    static void orbitLine(PoseStack pose, MultiBufferSource buffers, float radius, float width, int argb) {
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        PoseStack.Pose last = pose.last();
        int parts = 96;
        for (int i = 0; i < parts; i++) {
            double a = Math.PI * 2 * i / parts;
            double b = Math.PI * 2 * (i + 1) / parts;
            flat(out, last, radius, a, argb);
            flat(out, last, radius, b, argb);
            flat(out, last, radius + width, b, argb);
            flat(out, last, radius + width, a, argb);
        }
    }

    private static void flat(VertexConsumer out, PoseStack.Pose pose, float r, double angle, int argb) {
        out.addVertex(pose, (float) Math.cos(angle) * r, 0, (float) Math.sin(angle) * r).setColor(argb);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float r, double theta, double phi, int argb) {
        out.addVertex(pose, (float) (Math.sin(theta) * Math.cos(phi)) * r, (float) Math.cos(theta) * r,
                (float) (Math.sin(theta) * Math.sin(phi)) * r).setColor(argb);
    }
}
