package io.github.stanis360.atomwerk.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/** Lässt eine Maschine eine Weile durch alle Wände leuchten, damit man sie findet. */
final class Beacon {
    private static BlockPos marked;
    private static long until;

    private Beacon() {}

    static void mark(BlockPos pos) {
        marked = pos;
        until = System.currentTimeMillis() + 20_000;
    }

    static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || marked == null || System.currentTimeMillis() > until) {
            return;
        }
        var eye = event.getCamera().getPosition();
        Matrix4f at = new Matrix4f(event.getModelViewMatrix()).translate((float) (marked.getX() - eye.x), (float) (marked.getY() - eye.y), (float) (marked.getZ() - eye.z));
        int alpha = 110 + (int) (70 * Math.sin(System.currentTimeMillis() / 200.0));
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        box(out, at, -0.06F, -0.06F, -0.06F, 1.06F, 1.06F, 1.06F, alpha << 24 | 0x26BEB4);
        // Ein Strahl darüber, je weiter weg desto dicker, sonst übersieht man die Maschine aus der Ferne.
        float wide = (float) Math.clamp(marked.getCenter().distanceTo(eye) / 130, 0.06, 0.75);
        box(out, at, 0.5F - wide, 1.06F, 0.5F - wide, 0.5F + wide, 48, 0.5F + wide, alpha / 2 + 40 << 24 | 0x26BEB4);
        // Die Ansicht steckt schon in den Punkten, ein zweites Mal darf sie nicht dazukommen.
        var stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(out.buildOrThrow());
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
        stack.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    private static void box(BufferBuilder out, Matrix4f at, float x0, float y0, float z0, float x1, float y1, float z1, int color) {
        float[][] p = {{x0, y0, z0}, {x1, y0, z0}, {x0, y1, z0}, {x1, y1, z0}, {x0, y0, z1}, {x1, y0, z1}, {x0, y1, z1}, {x1, y1, z1}};
        int[][] sides = {{4, 5, 7, 6}, {1, 0, 2, 3}, {5, 1, 3, 7}, {0, 4, 6, 2}, {6, 7, 3, 2}, {0, 1, 5, 4}};
        for (int[] side : sides) {
            for (int i : side) {
                out.addVertex(at, p[i][0], p[i][1], p[i][2]).setColor(color);
            }
        }
    }
}
