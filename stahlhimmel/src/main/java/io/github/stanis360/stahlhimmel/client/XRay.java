package io.github.stanis360.stahlhimmel.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.stanis360.stahlhimmel.ModContent;
import io.github.stanis360.stahlhimmel.cable.EndConfig.Mode;
import io.github.stanis360.stahlhimmel.cable.Lane;
import io.github.stanis360.stahlhimmel.cable.CableBlockEntity;
import io.github.stanis360.stahlhimmel.cable.CableItem;
import io.github.stanis360.stahlhimmel.cable.CableLook;
import io.github.stanis360.stahlhimmel.cable.CableLook.Box;
import io.github.stanis360.stahlhimmel.cable.CableLook.Part;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/** Mit Schraubenschlüssel oder Rohr in der Hand leuchten versteckte Rohre durch die Wand. */
final class XRay {
    private static final double RANGE = 24;

    private static BlockPos marked;
    private static long until;

    private XRay() {}

    /** Lässt eine Maschine eine Weile durch alle Wände leuchten, damit man sie findet. */
    static void mark(BlockPos pos) {
        marked = pos;
        until = System.currentTimeMillis() + 20_000;
    }

    private static boolean shows(ItemStack stack) {
        return stack.is(ModContent.WRENCHES) || stack.getItem() instanceof CableItem;
    }

    static void render(RenderLevelStageEvent event) {
        // Erst nach allem anderen, dann stören auch Shader nicht.
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        boolean cables = player != null && (shows(player.getMainHandItem()) || shows(player.getOffhandItem()));
        boolean mark = marked != null && System.currentTimeMillis() < until;
        if (player == null || !cables && !mark) {
            return;
        }
        Vec3 eye = event.getCamera().getPosition();
        Matrix4f view = event.getModelViewMatrix();
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        if (mark) {
            Matrix4f at = new Matrix4f(view).translate((float) (marked.getX() - eye.x), (float) (marked.getY() - eye.y), (float) (marked.getZ() - eye.z)).scale(1 / 16f);
            int alpha = 110 + (int) (70 * Math.sin(System.currentTimeMillis() / 200.0));
            box(out, at, new Box(-1, -1, -1, 17, 17, 17, Part.BODY, 0, Direction.UP, null, 0, 0), 0xFFB347, alpha);
            // Ein Lichtstrahl darüber, je weiter weg desto dicker, sonst übersieht man die Maschine aus der Ferne.
            float wide = (float) Math.clamp(marked.getCenter().distanceTo(eye) / 8, 1, 12);
            box(out, at, new Box(8 - wide, 17, 8 - wide, 8 + wide, 16 * 48, 8 + wide, Part.BODY, 0, Direction.DOWN, null, 0, 0), 0xFFB347, alpha / 2 + 40);
        }
        for (CableBlockEntity pipe : cables ? CableBlockEntity.SEEN : java.util.Set.<CableBlockEntity>of()) {
            BlockPos pos = pipe.getBlockPos();
            double far = Math.sqrt(pos.distToCenterSqr(eye));
            if (pipe.cover() == null || far > RANGE || pipe.getLevel() != player.level()) {
                continue;
            }
            float fade = (float) Math.clamp((RANGE - far) / 6, 0, 1);
            Matrix4f at = new Matrix4f(view).translate((float) (pos.getX() - eye.x), (float) (pos.getY() - eye.y), (float) (pos.getZ() - eye.z)).scale(1 / 16f);
            for (Box box : pipe.boxes()) {
                int rgb = box.part() != Part.LIGHT ? Lane.ALL[box.lane()].color : box.mode() == Mode.TAKE.ordinal() ? 0x66B2FF : box.mode() == Mode.PUT.ordinal() ? 0xFFA040 : 0x808080;
                box(out, at, box, rgb, (int) ((box.part() == Part.LIGHT ? 235 : 170) * fade));
            }
        }
        MeshData mesh = out.build();
        if (mesh == null) {
            return;
        }
        // Die Ansicht steckt schon in den Punkten, ein zweites Mal darf sie nicht dazukommen.
        var stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(mesh);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
        stack.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    private static void box(BufferBuilder out, Matrix4f at, Box b, int rgb, int alpha) {
        float[][] p = {{b.x0(), b.y0(), b.z0()}, {b.x1(), b.y0(), b.z0()}, {b.x0(), b.y1(), b.z0()}, {b.x1(), b.y1(), b.z0()},
                {b.x0(), b.y0(), b.z1()}, {b.x1(), b.y0(), b.z1()}, {b.x0(), b.y1(), b.z1()}, {b.x1(), b.y1(), b.z1()}};
        side(out, at, b, Direction.SOUTH, p, rgb, alpha, 0.85f, 4, 5, 7, 6);
        side(out, at, b, Direction.NORTH, p, rgb, alpha, 0.85f, 1, 0, 2, 3);
        side(out, at, b, Direction.EAST, p, rgb, alpha, 0.7f, 5, 1, 3, 7);
        side(out, at, b, Direction.WEST, p, rgb, alpha, 0.7f, 0, 4, 6, 2);
        side(out, at, b, Direction.UP, p, rgb, alpha, 1.1f, 6, 7, 3, 2);
        side(out, at, b, Direction.DOWN, p, rgb, alpha, 0.6f, 0, 1, 5, 4);
    }

    private static void side(BufferBuilder out, Matrix4f at, Box b, Direction d, float[][] p, int rgb, int alpha, float shade, int... corners) {
        if (CableLook.has(b.skip(), d)) {
            return;
        }
        int color = alpha << 24 | part(rgb >> 16, shade) << 16 | part(rgb >> 8, shade) << 8 | part(rgb, shade);
        for (int i : corners) {
            out.addVertex(at, p[i][0], p[i][1], p[i][2]).setColor(color);
        }
    }

    private static int part(int value, float shade) {
        return Math.min(255, (int) ((value & 255) * shade));
    }
}
