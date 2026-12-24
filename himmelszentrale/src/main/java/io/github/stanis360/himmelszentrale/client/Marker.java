package io.github.stanis360.himmelszentrale.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/** Zeigt eine Anlage eine Weile lang durch alle Wände hindurch, bis man bei ihr steht. */
final class Marker {
    private static final long SHOW_MILLIS = 60_000;
    private static final double ARRIVED = 4;
    private static final int COLOR = 0xE7B75A;

    @Nullable
    private static GlobalPos target;
    private static Component name = Component.empty();
    private static long until;

    private Marker() {}

    static void set(GlobalPos pos, Component title) {
        target = pos;
        name = title;
        until = Util.getMillis() + SHOW_MILLIS;
    }

    static void clear() {
        target = null;
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (target == null || mc.player == null || mc.level == null) {
            return;
        }
        if (Util.getMillis() > until) {
            clear();
            return;
        }
        if (mc.level.dimension() != target.dimension()) {
            mc.player.displayClientMessage(Component.translatable("message.himmelszentrale.elsewhere", name, dimension(target)), true);
            return;
        }
        double distance = Math.sqrt(target.pos().distToCenterSqr(mc.player.position()));
        if (distance < ARRIVED) {
            clear();
            mc.player.displayClientMessage(Component.empty(), true);
            return;
        }
        mc.player.displayClientMessage(Component.translatable("message.himmelszentrale.distance", name, Math.round(distance)), true);
    }

    static Component dimension(GlobalPos pos) {
        var id = pos.dimension().location();
        return Component.translatableWithFallback("dimension." + id.toLanguageKey(), id.getPath().replace('_', ' '));
    }

    static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || target == null || mc.level == null || mc.level.dimension() != target.dimension()) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(target.pos().getX() - camera.x, target.pos().getY() - camera.y, target.pos().getZ() - camera.z);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = pose.last().pose();
        float pulse = 0.5f + 0.5f * (float) Math.sin(Util.getMillis() % 1600 / 1600.0 * Math.PI * 2);
        // Weit weg wird der Rahmen dicker, damit man ihn noch sieht.
        float thick = (float) Math.clamp(camera.distanceTo(Vec3.atCenterOf(target.pos())) * 0.004, 0.03, 0.4);
        float grow = 0.05f + 0.08f * pulse;
        frame(out, matrix, -grow, 1 + grow, thick, 0xE0000000 | COLOR);
        box(out, matrix, 0.5f - thick, 1.2f, 0.5f - thick, 0.5f + thick, 24, 0.5f + thick, 0x60000000 | COLOR, COLOR);
        BufferUploader.drawWithShader(out.buildOrThrow());
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        pose.popPose();
    }

    private static void frame(BufferBuilder out, Matrix4f m, float a, float b, float t, int color) {
        for (int i = 0; i < 4; i++) {
            float u = (i & 1) == 0 ? a : b;
            float v = (i & 2) == 0 ? a : b;
            box(out, m, a, u - t, v - t, b, u + t, v + t, color, color);
            box(out, m, u - t, a, v - t, u + t, b, v + t, color, color);
            box(out, m, u - t, v - t, a, u + t, v + t, b, color, color);
        }
    }

    private static void box(BufferBuilder out, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, int low, int high) {
        side(out, m, x0, z0, x1, z0, y0, y1, low, high);
        side(out, m, x1, z0, x1, z1, y0, y1, low, high);
        side(out, m, x1, z1, x0, z1, y0, y1, low, high);
        side(out, m, x0, z1, x0, z0, y0, y1, low, high);
    }

    private static void side(BufferBuilder out, Matrix4f m, float x0, float z0, float x1, float z1, float y0, float y1, int low, int high) {
        out.addVertex(m, x0, y0, z0).setColor(low);
        out.addVertex(m, x1, y0, z1).setColor(low);
        out.addVertex(m, x1, y1, z1).setColor(high);
        out.addVertex(m, x0, y1, z0).setColor(high);
    }
}
