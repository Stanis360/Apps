package io.github.stanis360.traumaquarium.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.traumaquarium.Traumaquarium;
import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Eine Figur aus Voxeln, erzeugt von {@code tools/tiere.py}. Ihre Bewegung entsteht erst beim Zeichnen. */
public final class VoxelMesh {
    public static final RenderType TYPE = RenderType.entityCutoutNoCull(Traumaquarium.id("textures/entity/white.png"));
    private static final Map<String, VoxelMesh> CACHE = new HashMap<>();
    /** Je Richtung: die Achse der Fläche und die beiden Achsen, in denen sie liegt. */
    private static final int[][] AXES = {{0, 2, 1}, {0, 2, 1}, {1, 0, 2}, {1, 0, 2}, {2, 0, 1}, {2, 0, 1}};

    public enum Swim { NONE, TAIL, FLAP, PULSE, HOVER, WALK, WHALE }

    /** Vier Ecken je Fläche, in Blöcken, Mitte der Figur im Nullpunkt. */
    private final float[] corners;
    private final int[] colors;
    private final boolean[] glow;
    private final byte[] sides;
    private final Swim swim;
    private final float wave;
    public final float length;
    public final float height;
    public final float width;

    private VoxelMesh(JsonObject json) {
        JsonArray size = json.getAsJsonArray("size");
        float scale = GsonHelper.getAsFloat(json, "scale", 1) / 16;
        float[] center = new float[3];
        for (int i = 0; i < 3; i++) {
            center[i] = size.get(i).getAsFloat() / 2;
        }
        length = center[0] * 2 * scale;
        height = center[1] * 2 * scale;
        width = center[2] * 2 * scale;
        swim = Swim.valueOf(GsonHelper.getAsString(json, "swim", "none").toUpperCase(java.util.Locale.ROOT));
        wave = GsonHelper.getAsFloat(json, "wave", 1);
        JsonArray palette = json.getAsJsonArray("palette");
        boolean[] glowing = new boolean[palette.size()];
        json.getAsJsonArray("glow").forEach(i -> glowing[i.getAsInt()] = true);
        JsonArray quads = json.getAsJsonArray("quads");
        int count = quads.size() / 7;
        corners = new float[count * 12];
        colors = new int[count];
        glow = new boolean[count];
        sides = new byte[count];
        for (int q = 0; q < count; q++) {
            int side = quads.get(q * 7).getAsInt();
            int color = quads.get(q * 7 + 6).getAsInt();
            sides[q] = (byte) side;
            colors[q] = 0xFF000000 | Integer.parseInt(palette.get(color).getAsString(), 16);
            glow[q] = glowing[color];
            for (int c = 0; c < 4; c++) {
                float[] p = {quads.get(q * 7 + 1).getAsInt(), quads.get(q * 7 + 2).getAsInt(), quads.get(q * 7 + 3).getAsInt()};
                p[AXES[side][1]] += c == 1 || c == 2 ? quads.get(q * 7 + 4).getAsInt() : 0;
                p[AXES[side][2]] += c >= 2 ? quads.get(q * 7 + 5).getAsInt() : 0;
                for (int i = 0; i < 3; i++) {
                    corners[q * 12 + c * 3 + i] = (p[i] - center[i]) * scale;
                }
            }
        }
    }

    public static VoxelMesh of(String name) {
        return CACHE.computeIfAbsent(name, n -> {
            try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(Traumaquarium.id("voxel/" + n + ".json"))) {
                return new VoxelMesh(GsonHelper.parse(reader));
            } catch (IOException e) {
                throw new IllegalStateException("Figur fehlt: " + n, e);
            }
        });
    }

    public static void reload(ResourceManager manager) {
        CACHE.clear();
    }

    /** {@code time} in Ticks, {@code dim} überzieht die Figur mit Schwarz (für unentdeckte Arten). */
    public void draw(PoseStack pose, VertexConsumer out, int light, float time, boolean dim) {
        Matrix4f matrix = pose.last().pose();
        Vector3f p = new Vector3f();
        Vector3f[] normals = new Vector3f[6];
        for (int i = 0; i < 6; i++) {
            Vector3f n = new Vector3f();
            n.setComponent(AXES[i][0], i % 2 == 0 ? 1 : -1);
            normals[i] = pose.last().transformNormal(n, new Vector3f());
        }
        int bright = LightTexture.pack(15, LightTexture.sky(light));
        for (int q = 0; q < colors.length; q++) {
            int color = dim ? 0xFF10182A : colors[q];
            int shine = glow[q] && !dim ? bright : light;
            Vector3f normal = normals[sides[q]];
            for (int c = 0; c < 4; c++) {
                int i = q * 12 + c * 3;
                p.set(corners[i], corners[i + 1], corners[i + 2]);
                bend(p, time);
                matrix.transformPosition(p);
                out.addVertex(p.x, p.y, p.z, color, c == 1 || c == 2 ? 1 : 0, c >= 2 ? 1 : 0, OverlayTexture.NO_OVERLAY, shine, normal.x, normal.y, normal.z);
            }
        }
    }

    private void bend(Vector3f p, float time) {
        switch (swim) {
            case TAIL -> {
                float t = (length / 2 - p.x) / length;
                p.z += length * 0.13f * t * t * Mth.sin(time * 0.45f - t * 3.5f * wave) * (wave > 1 ? 1.6f : 1);
            }
            case WHALE -> {
                float t = (length / 2 - p.x) / length;
                p.y += length * 0.1f * t * t * Mth.sin(time * 0.12f - t * 2.5f);
            }
            case FLAP -> {
                float t = Math.abs(p.z) / (width / 2);
                p.y += width * 0.16f * t * Math.max(t, 0.25f) * Mth.sin(time * 0.16f - t * 1.3f);
            }
            case PULSE -> {
                float t = (height / 2 - p.y) / height;
                float grow = 1 + (0.06f + 0.16f * t) * Mth.sin(time * 0.2f - t * 2.6f);
                p.x *= grow;
                p.z *= grow;
            }
            case HOVER -> p.x += height * 0.05f * Mth.sin(time * 0.1f + p.y * 3) * (0.5f - p.y / height);
            case WALK -> {
                float t = Math.abs(p.z) / (width / 2);
                if (t > 0.62f && p.x < length * 0.15f) {
                    p.y += 0.05f * Mth.sin(time * 0.6f + p.x * 12 + (p.z > 0 ? 3 : 0));
                }
            }
            default -> { }
        }
    }
}
