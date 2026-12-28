package io.github.stanis360.leerenwerk.client.leitwarte;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/** Zeigt Maschinen eine Weile lang durch alle Wände hindurch. */
final class Markierung {
    private static final long DAUER = 15_000;
    private static final int FARBE = 0x35C4F5;

    private record Ziel(GlobalPos ort, long bis) {}

    private static final List<Ziel> ZIELE = new ArrayList<>();

    private Markierung() {}

    static void setzen(GlobalPos ort, Component name) {
        ZIELE.removeIf(z -> z.ort.equals(ort));
        ZIELE.add(new Ziel(ort, Util.getMillis() + DAUER));
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(mc.player.level().dimension() == ort.dimension()
                    ? Tafelbild.t("markiert", name, Math.round(Math.sqrt(ort.pos().distToCenterSqr(mc.player.position()))))
                    : Tafelbild.t("andereswo", name, welt(ort)), true);
        }
    }

    static Component welt(GlobalPos ort) {
        var id = ort.dimension().location();
        return Component.translatableWithFallback("dimension." + id.toLanguageKey(), id.getPath().replace('_', ' '));
    }

    static void leeren() {
        ZIELE.clear();
    }

    static void zeichnen(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || ZIELE.isEmpty() || mc.level == null) {
            return;
        }
        long jetzt = Util.getMillis();
        ZIELE.removeIf(z -> jetzt > z.bis);
        List<Ziel> hier = ZIELE.stream().filter(z -> z.ort.dimension() == mc.level.dimension()).toList();
        if (hier.isEmpty()) {
            return;
        }
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        Vec3 auge = e.getCamera().getPosition();
        PoseStack pose = e.getPoseStack();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float puls = 0.5f + 0.5f * (float) Math.sin(jetzt % 1600 / 1600.0 * Math.PI * 2);
        for (Ziel z : hier) {
            pose.pushPose();
            pose.translate(z.ort.pos().getX() - auge.x, z.ort.pos().getY() - auge.y, z.ort.pos().getZ() - auge.z);
            Matrix4f m = pose.last().pose();
            // Weit weg wird der Rahmen dicker, damit man ihn noch sieht.
            float dick = (float) Math.clamp(auge.distanceTo(Vec3.atCenterOf(z.ort.pos())) * 0.003, 0.02, 0.3);
            float a = -0.03f - 0.06f * puls;
            quader(b, m, a, a, a, 1 - a, 1 - a, 1 - a, (int) (0x20 + 0x28 * puls) << 24 | FARBE);
            rahmen(b, m, a, 1 - a, dick, 0xF0000000 | FARBE);
            pose.popPose();
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    private static void rahmen(BufferBuilder b, Matrix4f m, float a, float e, float d, int farbe) {
        for (int i = 0; i < 4; i++) {
            float u = (i & 1) == 0 ? a : e;
            float v = (i & 2) == 0 ? a : e;
            quader(b, m, a, u - d, v - d, e, u + d, v + d, farbe);
            quader(b, m, u - d, a, v - d, u + d, e, v + d, farbe);
            quader(b, m, u - d, v - d, a, u + d, v + d, e, farbe);
        }
    }

    private static void quader(BufferBuilder b, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, int farbe) {
        float[][] ecken = {{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}};
        for (int i : new int[] {0, 1, 2, 3, 4, 5, 6, 7, 0, 1, 5, 4, 3, 2, 6, 7, 0, 3, 7, 4, 1, 2, 6, 5}) {
            b.addVertex(m, ecken[i][0], ecken[i][1], ecken[i][2]).setColor(farbe);
        }
    }
}
