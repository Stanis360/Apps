package io.github.stanis360.sternengiesserei.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.Sternengiesserei;
import io.github.stanis360.sternengiesserei.block.CasterBlockEntity;
import io.github.stanis360.sternengiesserei.logic.Metal;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;

/** Zeichnet flüssiges Metall und einfache Quader. Maße in Blöcken. */
final class Paint {
    static final ResourceLocation STILL = Sternengiesserei.id("block/molten_still");
    static final ResourceLocation FLOW = Sternengiesserei.id("block/molten_flow");
    /** Helle Adern, die über der Grundfarbe liegen und das Metall glühen lassen. */
    static final ResourceLocation VEINS = Sternengiesserei.id("block/molten_veins");
    static final ResourceLocation FLOW_VEINS = Sternengiesserei.id("block/molten_flow_veins");
    static final RenderType SOLID = RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS);
    static final RenderType GLOW = RenderType.entityTranslucentCull(InventoryMenu.BLOCK_ATLAS);
    static final int BRIGHT = LightTexture.FULL_BRIGHT;
    private static final float LIFT = 0.002f;

    private Paint() {}

    static TextureAtlasSprite sprite(ResourceLocation id) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);
    }

    static int color(Fluid fluid) {
        Metal metal = Content.metal(fluid);
        return 0xFF000000 | (metal != null ? metal.molten : IClientFluidTypeExtensions.of(fluid).getTintColor() & 0xFFFFFF);
    }

    static int mix(int a, int b, float t) {
        int alpha = (int) ((a >>> 24) * (1 - t) + (b >>> 24) * t);
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
        int g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
        int l = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return alpha << 24 | r << 16 | g << 8 | l;
    }

    static int fade(int color, float alpha) {
        return color & 0xFFFFFF | Math.clamp((int) ((color >>> 24) * alpha), 0, 255) << 24;
    }

    private static int veins(int color) {
        return mix(color, 0xFFFFFFF0, 0.6f);
    }

    static void vertex(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float u, float v, int color, int light, float nx, float ny, float nz) {
        out.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }

    /** Ein waagerechtes Stück Oberfläche. {@code turns} dreht die Fließrichtung in Vierteln. */
    private static void top(PoseStack.Pose pose, VertexConsumer out, TextureAtlasSprite s, int color, float x0, float z0, float x1, float z1, float y, int turns) {
        float[][] at = {{x0, z0}, {x0, z1}, {x1, z1}, {x1, z0}};
        for (float[] p : at) {
            float px = p[0] - (float) Math.floor(Math.min(x0, x1) + 1e-4);
            float pz = p[1] - (float) Math.floor(Math.min(z0, z1) + 1e-4);
            float u = switch (turns & 3) {
                case 0 -> px;
                case 1 -> pz;
                case 2 -> 1 - px;
                default -> 1 - pz;
            };
            float v = switch (turns & 3) {
                case 0 -> pz;
                case 1 -> 1 - px;
                case 2 -> 1 - pz;
                default -> px;
            };
            vertex(pose, out, p[0], y, p[1], s.getU(u), s.getV(v), color, BRIGHT, 0, 1, 0);
        }
    }

    /** Oberfläche eines Beckens, je Block eine Kachel. */
    static void surface(PoseStack.Pose pose, MultiBufferSource buffers, int color, float x0, float z0, float x1, float z1, float y) {
        surface(pose, buffers, color, x0, z0, x1, z1, y, -1);
    }

    /** {@code flow} von 0 bis 3 ist die Fließrichtung, -1 für stehendes Metall. */
    static void surface(PoseStack.Pose pose, MultiBufferSource buffers, int color, float x0, float z0, float x1, float z1, float y, int flow) {
        for (int pass = 0; pass < 2; pass++) {
            VertexConsumer out = buffers.getBuffer(pass == 0 ? SOLID : GLOW);
            TextureAtlasSprite s = sprite(flow < 0 ? pass == 0 ? STILL : VEINS : pass == 0 ? FLOW : FLOW_VEINS);
            int c = pass == 0 ? color : veins(color);
            for (float x = x0; x < x1 - 1e-4; x = next(x, x1)) {
                for (float z = z0; z < z1 - 1e-4; z = next(z, z1)) {
                    top(pose, out, s, c, x, z, next(x, x1), next(z, z1), y + pass * LIFT, Math.max(0, flow));
                }
            }
        }
    }

    private static float next(float at, float end) {
        return Math.min(end, (float) Math.floor(at + 1 + 1e-4));
    }

    /** Senkrechte Außenflächen einer Schicht, Kachel für Kachel. */
    static void sides(PoseStack.Pose pose, MultiBufferSource buffers, int color, float x0, float y0, float z0, float x1, float y1, float z1, boolean flowing) {
        for (int pass = 0; pass < 2; pass++) {
            VertexConsumer out = buffers.getBuffer(pass == 0 ? SOLID : GLOW);
            TextureAtlasSprite s = sprite(flowing ? pass == 0 ? FLOW : FLOW_VEINS : pass == 0 ? STILL : VEINS);
            int c = pass == 0 ? color : veins(color);
            float o = pass * LIFT;
            for (float y = y0; y < y1 - 1e-4; y = next(y, y1)) {
                float top = next(y, y1);
                float v1 = 1 - (y - (float) Math.floor(y + 1e-4));
                float v0 = v1 - (top - y);
                for (float x = x0; x < x1 - 1e-4; x = next(x, x1)) {
                    float end = next(x, x1);
                    float u0 = x - (float) Math.floor(x + 1e-4);
                    float u1 = u0 + end - x;
                    side(pose, out, s, c, x, z1 + o, end, z1 + o, y, top, u0, u1, v0, v1);
                    side(pose, out, s, c, end, z0 - o, x, z0 - o, y, top, u0, u1, v0, v1);
                }
                for (float z = z0; z < z1 - 1e-4; z = next(z, z1)) {
                    float end = next(z, z1);
                    float u0 = z - (float) Math.floor(z + 1e-4);
                    float u1 = u0 + end - z;
                    side(pose, out, s, c, x1 + o, end, x1 + o, z, y, top, u0, u1, v0, v1);
                    side(pose, out, s, c, x0 - o, z, x0 - o, end, y, top, u0, u1, v0, v1);
                }
            }
        }
    }

    private static void side(PoseStack.Pose pose, VertexConsumer out, TextureAtlasSprite s, int color, float xa, float za, float xb, float zb, float y0, float y1,
            float u0, float u1, float v0, float v1) {
        // Die Normale zeigt nach oben, damit das Leuchten nicht je Seite anders schattiert wird.
        vertex(pose, out, xa, y0, za, s.getU(u0), s.getV(v1), color, BRIGHT, 0, 1, 0);
        vertex(pose, out, xb, y0, zb, s.getU(u1), s.getV(v1), color, BRIGHT, 0, 1, 0);
        vertex(pose, out, xb, y1, zb, s.getU(u1), s.getV(v0), color, BRIGHT, 0, 1, 0);
        vertex(pose, out, xa, y1, za, s.getU(u0), s.getV(v0), color, BRIGHT, 0, 1, 0);
    }

    /** Ein Strahl, der von {@code top} nach unten bis {@code bottom} fällt. */
    static void stream(PoseStack.Pose pose, MultiBufferSource buffers, int color, float x, float z, float top, float bottom, float width) {
        float r = width / 2;
        sides(pose, buffers, color, x - r, bottom, z - r, x + r, top, z + r, true);
        surface(pose, buffers, color, x - r, z - r, x + r, z + r, top);
        surface(pose, buffers, color, x - r * 1.8f, z - r * 1.8f, x + r * 1.8f, z + r * 1.8f, bottom + 0.01f);
    }

    /** Wie hoch im Zielblock die Oberfläche liegt, auf die ein Strahl trifft. */
    static float landing(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(Content.CHANNEL)) {
            return 13.2f / 16;
        }
        if (state.is(Content.WHEEL)) {
            return 11 / 16f;
        }
        if (state.is(Content.BASIN) && level.getBlockEntity(pos) instanceof CasterBlockEntity caster) {
            return (3.2f + 7 * caster.shown) / 16;
        }
        return state.is(Content.TABLE) ? 10.4f / 16 : 1;
    }

    /** Quader aus einer Blocktextur, Maße in Pixeln, die Textur liegt pixelgenau. */
    static void box(PoseStack.Pose pose, VertexConsumer out, TextureAtlasSprite s, int color, int light, float x0, float y0, float z0, float x1, float y1, float z1) {
        float w = Math.min(1, (x1 - x0) / 16);
        float h = Math.min(1, (y1 - y0) / 16);
        float d = Math.min(1, (z1 - z0) / 16);
        float p = 1 / 16f;
        quad(pose, out, s, color, light, new float[] {x0 * p, y0 * p, z1 * p, x1 * p, y0 * p, z1 * p, x1 * p, y1 * p, z1 * p, x0 * p, y1 * p, z1 * p}, w, h, 0, 0, 1);
        quad(pose, out, s, color, light, new float[] {x1 * p, y0 * p, z0 * p, x0 * p, y0 * p, z0 * p, x0 * p, y1 * p, z0 * p, x1 * p, y1 * p, z0 * p}, w, h, 0, 0, -1);
        quad(pose, out, s, color, light, new float[] {x1 * p, y0 * p, z1 * p, x1 * p, y0 * p, z0 * p, x1 * p, y1 * p, z0 * p, x1 * p, y1 * p, z1 * p}, d, h, 1, 0, 0);
        quad(pose, out, s, color, light, new float[] {x0 * p, y0 * p, z0 * p, x0 * p, y0 * p, z1 * p, x0 * p, y1 * p, z1 * p, x0 * p, y1 * p, z0 * p}, d, h, -1, 0, 0);
        quad(pose, out, s, color, light, new float[] {x0 * p, y1 * p, z1 * p, x1 * p, y1 * p, z1 * p, x1 * p, y1 * p, z0 * p, x0 * p, y1 * p, z0 * p}, w, d, 0, 1, 0);
        quad(pose, out, s, color, light, new float[] {x0 * p, y0 * p, z0 * p, x1 * p, y0 * p, z0 * p, x1 * p, y0 * p, z1 * p, x0 * p, y0 * p, z1 * p}, w, d, 0, -1, 0);
    }

    static void quad(PoseStack.Pose pose, VertexConsumer out, TextureAtlasSprite s, int color, int light, float[] p, float u, float v, float nx, float ny, float nz) {
        for (int i = 0; i < 4; i++) {
            vertex(pose, out, p[i * 3], p[i * 3 + 1], p[i * 3 + 2], s.getU(i == 1 || i == 2 ? u : 0), s.getV(i < 2 ? v : 0), color, light, nx, ny, nz);
        }
    }

    /** Eine liegende, ganze Textur von oben gesehen. */
    static void plate(PoseStack.Pose pose, VertexConsumer out, TextureAtlasSprite s, int color, int light, float x, float z, float half, float y) {
        quad(pose, out, s, color, light, new float[] {x - half, y, z + half, x + half, y, z + half, x + half, y, z - half, x - half, y, z - half}, 1, 1, 0, 1, 0);
    }
}
