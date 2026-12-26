package io.github.stanis360.schleimlabor.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.schleimlabor.Schleimlabor;
import io.github.stanis360.schleimlabor.logic.Species;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Zeichnet einen Schleim: außen durchsichtig, innen ein fester Kern oder das, woran er gerade arbeitet, dazu das Abzeichen seiner Art.
 * Die Textur hat vier Felder je Zeile: Haut, Gesicht, Kern und ein glattes Feld zum Einfärben.
 */
final class SlimeModel {
    private static final ResourceLocation TEXTURE = Schleimlabor.id("textures/entity/slimes.png");
    private static final int SKIN = 0;
    private static final int FACE = 1;
    private static final int CORE = 2;
    private static final int PLAIN = 3;
    private static final float ROWS = Species.values().length;

    private SlimeModel() {}

    /**
     * Der Ursprung liegt unter der Mitte des Schleims auf dem Boden, sein Gesicht zeigt nach Süden.
     *
     * @param size  Kantenlänge in Blöcken
     * @param beat  Zeit in Ticks, treibt das Wabbeln an
     * @param eager arbeitet gerade und hüpft deshalb
     */
    static void draw(PoseStack pose, MultiBufferSource buffers, Species species, float size, float beat, boolean eager, int light, ItemStack inside) {
        float wave = Mth.sin(beat * (eager ? 0.45f : 0.12f));
        float hop = eager ? Math.max(0, wave) * 0.16f : 0;
        float stretch = eager ? wave * 0.13f : wave * 0.04f;
        pose.pushPose();
        pose.translate(0, hop * size, 0);
        pose.scale(size * (1 - stretch * 0.5f), size * (1 + stretch), size * (1 - stretch * 0.5f));
        VertexConsumer solid = buffers.getBuffer(RenderType.entityCutout(TEXTURE));
        int row = species.ordinal();
        if (inside.isEmpty()) {
            box(pose.last(), solid, row, CORE, -1, light, -4.2f, 3, -4.2f, 4.2f, 11, 4.2f);
        } else {
            pose.pushPose();
            pose.translate(0, 0.46, -0.05);
            pose.mulPose(Axis.YP.rotationDegrees(beat * 3));
            pose.scale(0.62f, 0.62f, 0.62f);
            Minecraft mc = Minecraft.getInstance();
            mc.getItemRenderer().renderStatic(inside, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, mc.level, 0);
            pose.popPose();
            solid = buffers.getBuffer(RenderType.entityCutout(TEXTURE));
        }
        // Augen und Mund schweben knapp vor der Haut, damit sie nicht flimmern.
        face(pose.last(), solid, row, light);
        badge(pose, solid, species, row, light, beat);
        VertexConsumer skin = buffers.getBuffer(RenderType.entityTranslucentCull(TEXTURE));
        box(pose.last(), skin, row, SKIN, -1, light, -8, 0, -8, 8, 14, 8);
        pose.popPose();
    }

    private static void badge(PoseStack pose, VertexConsumer out, Species species, int row, int light, float beat) {
        PoseStack.Pose p = pose.last();
        switch (species) {
            case WATER -> {
                float y = 16.5f + Mth.sin(beat * 0.1f) * 0.8f;
                box(p, out, row, PLAIN, 0xFF7CC4FF, light, -1.5f, y, -1.5f, 1.5f, y + 3, 1.5f);
                box(p, out, row, PLAIN, 0xFFC4E6FF, light, -0.7f, y + 3, -0.7f, 0.7f, y + 4.6f, 0.7f);
            }
            case TREE -> {
                box(p, out, row, PLAIN, 0xFF7A5230, light, -1, 14, -1, 1, 18, 1);
                box(p, out, row, PLAIN, 0xFF4F9E3C, light, 1, 16, -1.5f, 6, 17, 1.5f);
                box(p, out, row, PLAIN, 0xFF67BD4E, light, -5, 17.5f, -1.5f, -1, 18.5f, 1.5f);
            }
            case STONE -> {
                box(p, out, row, PLAIN, 0xFF7D8388, light, -6, 14, -4, 0, 17, 2);
                box(p, out, row, PLAIN, 0xFF9BA1A6, light, 0.5f, 14, -1, 5, 16, 5);
                box(p, out, row, PLAIN, 0xFF676C71, light, 1, 14, -6, 4, 15.5f, -2);
            }
            case MEADOW -> {
                box(p, out, row, PLAIN, 0xFF3F8F2E, light, -0.5f, 14, -0.5f, 0.5f, 17.5f, 0.5f);
                for (int i = 0; i < 4; i++) {
                    float x = (i & 1) == 0 ? -2.6f : 0.6f;
                    float z = (i & 2) == 0 ? -2.6f : 0.6f;
                    box(p, out, row, PLAIN, 0xFFFFF4FA, light, x, 17.5f, z, x + 2, 18.5f, z + 2);
                }
                box(p, out, row, PLAIN, 0xFFFFD23E, light, -1.2f, 17.7f, -1.2f, 1.2f, 19.2f, 1.2f);
            }
            case EMBER -> {
                float flicker = Mth.sin(beat * 0.6f) * 0.7f;
                box(p, out, row, PLAIN, 0xFFFF6A1A, 0xF000F0, -3, 14, -3, 3, 17, 3);
                box(p, out, row, PLAIN, 0xFFFFA62B, 0xF000F0, -2 + flicker * 0.4f, 17, -2, 2 + flicker * 0.4f, 19.5f + flicker, 2);
                box(p, out, row, PLAIN, 0xFFFFF0A0, 0xF000F0, -1, 19 + flicker, -1, 1, 21.5f + flicker * 1.5f, 1);
            }
            case PRESS -> {
                // Eine Presse, die im Takt auf den Kopf drückt.
                float y = 15.5f + Math.max(0, Mth.sin(beat * 0.3f)) * 2.5f;
                box(p, out, row, PLAIN, 0xFF5A6379, light, -6, y, -6, 6, y + 2, 6);
                box(p, out, row, PLAIN, 0xFF8C97B3, light, -3.5f, y + 2, -3.5f, 3.5f, y + 3.5f, 3.5f);
                box(p, out, row, PLAIN, 0xFFE0A83A, light, -1.2f, y + 3.5f, -1.2f, 1.2f, y + 6, 1.2f);
            }
            case MIXER -> {
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(beat * 9));
                PoseStack.Pose spun = pose.last();
                box(spun, out, row, PLAIN, 0xFFC9CEDB, light, -0.6f, 14, -0.6f, 0.6f, 21, 0.6f);
                box(spun, out, row, PLAIN, 0xFFEDEFF6, light, -4, 14.6f, -0.6f, 4, 15.8f, 0.6f);
                box(spun, out, row, PLAIN, 0xFFEDEFF6, light, -4, 17.6f, -0.6f, 4, 18.6f, 0.6f);
                box(spun, out, row, PLAIN, 0xFFDADDE8, light, -4, 15.8f, -0.6f, -3, 17.6f, 0.6f);
                box(spun, out, row, PLAIN, 0xFFDADDE8, light, 3, 15.8f, -0.6f, 4, 17.6f, 0.6f);
                pose.popPose();
            }
            case FROST -> {
                box(p, out, row, PLAIN, 0xFFDDF6FF, light, -1.3f, 14, -1.3f, 1.3f, 21, 1.3f);
                box(p, out, row, PLAIN, 0xFFB5E8FF, light, -5, 14, -1, -3, 18, 1);
                box(p, out, row, PLAIN, 0xFFB5E8FF, light, 3, 14, -2, 5, 17, 0);
                box(p, out, row, PLAIN, 0xFFC9F0FF, light, -1, 14, 3, 1, 16.5f, 5);
            }
            case GARDENER -> {
                // Strohhut
                box(p, out, row, PLAIN, 0xFFE2C069, light, -8.5f, 14, -8.5f, 8.5f, 15, 8.5f);
                box(p, out, row, PLAIN, 0xFFC94B3B, light, -4.6f, 15, -4.6f, 4.6f, 16.2f, 4.6f);
                box(p, out, row, PLAIN, 0xFFEED083, light, -4.5f, 16.2f, -4.5f, 4.5f, 19, 4.5f);
            }
            case SAW -> {
                pose.pushPose();
                pose.translate(0, 15 / 16f, 0);
                pose.mulPose(Axis.XP.rotationDegrees(beat * 14));
                PoseStack.Pose spun = pose.last();
                box(spun, out, row, PLAIN, 0xFFD3D8DE, light, -0.6f, -5, -5, 0.6f, 5, 5);
                pose.mulPose(Axis.XP.rotationDegrees(45));
                box(pose.last(), out, row, PLAIN, 0xFFB4BAC2, light, -0.5f, -5, -5, 0.5f, 5, 5);
                box(pose.last(), out, row, PLAIN, 0xFF6B4A2B, light, -1.1f, -1.5f, -1.5f, 1.1f, 1.5f, 1.5f);
                pose.popPose();
            }
            case DYE -> {
                // Baskenmütze mit Farbklecksen
                box(p, out, row, PLAIN, 0xFFB6322F, light, -6.5f, 14, -6, 5.5f, 16.5f, 6);
                box(p, out, row, PLAIN, 0xFF8E2422, light, -1, 16.5f, -1, 0.6f, 18.5f, 0.6f);
                box(p, out, row, PLAIN, 0xFFFFD23E, light, -5, 16.2f, 1, -2, 16.8f, 4);
                box(p, out, row, PLAIN, 0xFF4FB3FF, light, 1.5f, 16.2f, -4, 4.5f, 16.8f, -1);
                box(p, out, row, PLAIN, 0xFF6BDC5B, light, 1.5f, 16.2f, 2, 3.5f, 16.8f, 4.5f);
            }
            case BREW -> {
                box(p, out, row, PLAIN, 0xFF34285E, light, -7.5f, 14, -7.5f, 7.5f, 15.2f, 7.5f);
                box(p, out, row, PLAIN, 0xFFE0A83A, light, -4.6f, 15.2f, -4.6f, 4.6f, 16.4f, 4.6f);
                box(p, out, row, PLAIN, 0xFF42346F, light, -4.2f, 16.4f, -4.2f, 4.2f, 19, 4.2f);
                box(p, out, row, PLAIN, 0xFF42346F, light, -2.4f, 19, -2.8f, 2.6f, 21.5f, 2.2f);
                box(p, out, row, PLAIN, 0xFF52418A, light, -0.4f, 21.5f, -2.2f, 2.6f, 23.5f, 0.6f);
            }
            case MOUNTAIN -> {
                box(p, out, row, PLAIN, 0xFF6A7470, light, -6, 14, -6, 6, 16.5f, 6);
                box(p, out, row, PLAIN, 0xFF7C8783, light, -4, 16.5f, -4, 4.4f, 19, 4);
                box(p, out, row, PLAIN, 0xFFF4F8FA, light, -2.2f, 19, -2.2f, 2.2f, 21.3f, 2.2f);
            }
            case KING -> {
                int gold = 0xFFFFC52E;
                box(p, out, row, PLAIN, gold, light, -5.5f, 14, -5.5f, 5.5f, 16.5f, -4.3f);
                box(p, out, row, PLAIN, gold, light, -5.5f, 14, 4.3f, 5.5f, 16.5f, 5.5f);
                box(p, out, row, PLAIN, gold, light, -5.5f, 14, -4.3f, -4.3f, 16.5f, 4.3f);
                box(p, out, row, PLAIN, gold, light, 4.3f, 14, -4.3f, 5.5f, 16.5f, 4.3f);
                for (int i = 0; i < 4; i++) {
                    float x = (i & 1) == 0 ? -5.5f : 3.7f;
                    float z = (i & 2) == 0 ? -5.5f : 3.7f;
                    box(p, out, row, PLAIN, 0xFFFFDC6E, light, x, 16.5f, z, x + 1.8f, 19.5f, z + 1.8f);
                }
                box(p, out, row, PLAIN, 0xFFE0405E, light, -1, 14.6f, 5.4f, 1, 16.2f, 6);
                box(p, out, row, PLAIN, 0xFFFFDC6E, light, -1, 16.5f, 4.2f, 1, 20, 5.6f);
            }
        }
    }

    private static void face(PoseStack.Pose pose, VertexConsumer out, int row, int light) {
        float z = 8.25f / 16;
        quad(pose, out, row, FACE, -1, light, new float[] {-0.5f, 0, z, 0.5f, 0, z, 0.5f, 0.875f, z, -0.5f, 0.875f, z}, 0, 0, 1, 16, 14);
    }

    private static void box(PoseStack.Pose pose, VertexConsumer out, int row, int tile, int color, int light, float x0, float y0, float z0, float x1, float y1, float z1) {
        float w = x1 - x0;
        float h = y1 - y0;
        float d = z1 - z0;
        float s = 1 / 16f;
        x0 *= s;
        y0 *= s;
        z0 *= s;
        x1 *= s;
        y1 *= s;
        z1 *= s;
        quad(pose, out, row, tile, color, light, new float[] {x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1}, 0, 0, 1, w, h);
        quad(pose, out, row, tile, color, light, new float[] {x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0}, 0, 0, -1, w, h);
        quad(pose, out, row, tile, color, light, new float[] {x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1}, 1, 0, 0, d, h);
        quad(pose, out, row, tile, color, light, new float[] {x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0}, -1, 0, 0, d, h);
        quad(pose, out, row, tile, color, light, new float[] {x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0}, 0, 1, 0, w, d);
        quad(pose, out, row, tile, color, light, new float[] {x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1}, 0, -1, 0, w, d);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer out, int row, int tile, int color, int light, float[] c, float nx, float ny, float nz, float w, float h) {
        float inset = 0.0004f;
        float u0 = tile / 4f + inset;
        float u1 = tile / 4f + Math.min(16, w) / 64 - inset;
        float v1 = (row + 1) / ROWS - inset;
        float v0 = (row + 1 - Math.min(16, h) / 16) / ROWS + inset;
        vertex(pose, out, c, 0, color, light, u0, v1, nx, ny, nz);
        vertex(pose, out, c, 3, color, light, u1, v1, nx, ny, nz);
        vertex(pose, out, c, 6, color, light, u1, v0, nx, ny, nz);
        vertex(pose, out, c, 9, color, light, u0, v0, nx, ny, nz);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, float[] c, int at, int color, int light, float u, float v, float nx, float ny, float nz) {
        out.addVertex(pose, c[at], c[at + 1], c[at + 2]).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
