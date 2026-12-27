package io.github.stanis360.vulkanzucht.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.vulkanzucht.logic.Layer;
import io.github.stanis360.vulkanzucht.logic.VolcanoMath;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Der Berg aus echten Blocktexturen, einmal gebaut und dann nur noch gezeichnet. Null liegt am Fuß in der Mitte.
 * Jede Schicht ist als Band im Hang zu sehen. Es stehen keine echten Blöcke in der Welt.
 */
final class VolcanoMesh {
    private static final int EMPTY = Integer.MIN_VALUE;
    private static final float[] SHADE = {0.5f, 1, 0.8f, 0.8f, 0.6f, 0.6f};
    private static final float[] CORNER_SHADE = {0.45f, 0.65f, 0.82f, 1};
    /** Texturen je Schicht. Mehrfach genannte kommen häufiger vor. */
    private static final Map<Layer, String[]> PALETTE = new EnumMap<>(Layer.class);
    private static final String[] DEEP = {"basalt_side", "smooth_basalt", "blackstone", "blackstone", "deepslate", "tuff"};
    private static final String[] RIM = {"blackstone", "smooth_basalt", "blackstone", "magma"};
    private static final String[] COLD = {"obsidian", "blackstone", "smooth_basalt"};
    private static final List<String> GLOWING = List.of("magma", "glowstone", "shroomlight", "crying_obsidian");

    static {
        PALETTE.put(Layer.SLAG, new String[] {"tuff", "tuff", "cobbled_deepslate", "andesite"});
        PALETTE.put(Layer.BASALT, new String[] {"smooth_basalt", "basalt_side", "smooth_basalt", "basalt_top"});
        PALETTE.put(Layer.COPPER, new String[] {"copper_block", "raw_copper_block", "exposed_copper", "smooth_basalt", "copper_block"});
        PALETTE.put(Layer.IRON, new String[] {"raw_iron_block", "raw_iron_block", "tuff", "iron_block"});
        PALETTE.put(Layer.REDSTONE, new String[] {"redstone_block", "netherrack", "redstone_block", "blackstone", "red_nether_bricks"});
        PALETTE.put(Layer.QUARTZ, new String[] {"calcite", "quartz_block_side", "diorite", "calcite"});
        PALETTE.put(Layer.GOLD, new String[] {"gold_block", "raw_gold_block", "gilded_blackstone", "raw_gold_block"});
        PALETTE.put(Layer.OBSIDIAN, new String[] {"obsidian", "obsidian", "crying_obsidian", "obsidian", "blackstone"});
        PALETTE.put(Layer.DIAMOND, new String[] {"diamond_block", "deepslate_diamond_ore", "diamond_block", "deepslate"});
        PALETTE.put(Layer.STAR, new String[] {"glowstone", "end_stone", "shroomlight", "quartz_block_side", "end_stone"});
    }

    private record Quad(Direction side, float x, float y, float z, float[] corners, int[] colors, int[] blockLight, float[] uv) {}

    final int size;
    final double height;
    final double foot;
    final double crater;
    /** Höhe der Lava im Krater. */
    final double lavaLevel;
    private final int[][] top;
    private final int[][] bottom;
    private final boolean[][] lava;
    private final int[][] glow;
    private final int seed;
    private final List<Layer> layers;
    private final boolean cold;
    private final List<Quad> list = new ArrayList<>();
    private final Quad[] quads;
    private final Map<String, TextureAtlasSprite> sprites = new HashMap<>();

    VolcanoMesh(List<Layer> layers, boolean cold, int seed) {
        this.layers = List.copyOf(layers);
        this.cold = cold;
        this.seed = seed;
        int n = layers.size();
        height = VolcanoMath.height(n);
        foot = VolcanoMath.footRadius(n);
        crater = VolcanoMath.craterRadius(n);
        lavaLevel = Math.max(1, Math.round(height - 1.2 - crater * 0.25));
        size = (int) Math.ceil(foot * 1.3) + 3;
        int width = 2 * size + 1;
        top = new int[width][width];
        bottom = new int[width][width];
        lava = new boolean[width][width];
        glow = new int[width][width];
        shape();
        streams();
        spreadGlow();
        build();
        quads = list.toArray(Quad[]::new);
        list.clear();
    }

    // ---------------------------------------------------------------- Form

    private void shape() {
        for (int[] row : top) {
            Arrays.fill(row, EMPTY);
        }
        for (int x = -size; x <= size; x++) {
            for (int z = -size; z <= size; z++) {
                double angle = Math.atan2(z, x);
                double ridge = 1 + 0.10 * Math.sin(3 * angle + seed % 7) + 0.07 * Math.sin(5 * angle + seed % 11) + 0.05 * Math.sin(11 * angle + seed % 5)
                        + 0.10 * (noise(x * 0.22, z * 0.22, 1) - 0.5);
                double distance = Math.hypot(x, z);
                // Der Krater bleibt rund, die Hänge werden nach außen immer zerklüfteter.
                double outward = Mth.clamp((distance - crater) / Math.max(1, foot - crater), 0, 1);
                double d = distance / Mth.lerp(outward, 1, ridge);
                if (d > foot) {
                    continue;
                }
                int i = x + size;
                int j = z + size;
                if (d <= crater) {
                    top[i][j] = (int) lavaLevel;
                    lava[i][j] = true;
                } else {
                    double f = 1 - Math.pow((d - crater) / (foot - crater), 1 / 1.55);
                    double rough = (noise(x * 0.45, z * 0.45, 2) - 0.5) * 2.2 * Math.min(1, outward * 3);
                    top[i][j] = (int) Math.max(1, Math.round(f * height + rough));
                }
                double under = 1 - Math.pow(d / foot, 1.7);
                double spikes = hash(x, z, 3) < 0.05 ? 1 + 4 * hash(x, z, 4) * under : 0;
                bottom[i][j] = -(int) Math.round(foot * 0.62 * under + 2.6 * noise(x * 0.3, z * 0.3, 5) + spikes);
            }
        }
    }

    /** Lavaströme laufen vom Kraterrand über den Hang bis zur Kante. */
    private void streams() {
        int count = 1 + layers.size() / 4;
        double start = seed % 17;
        for (int s = 0; s < count; s++) {
            double angle = start + Math.PI * 2 * s / count + (hash(s, 7, 6) - 0.5) * 0.5;
            double bend = (hash(s, 9, 6) - 0.5) * 0.9;
            // Nicht jeder Strom schafft es bis ganz nach unten.
            double reach = s % 3 == 2 ? 0.65 : 1.4;
            for (double t = 0; t < reach; t += 0.25 / foot) {
                double r = Mth.lerp(t, crater, foot);
                double a = angle + bend * t + Math.sin(t * 9 + s * 2) * 0.10;
                double x = Math.cos(a) * r;
                double z = Math.sin(a) * r;
                carve((int) Math.round(x), (int) Math.round(z));
                if (layers.size() >= 8 && t < reach * 0.6) {
                    carve((int) Math.round(x + 0.7), (int) Math.round(z + 0.3));
                }
            }
        }
    }

    private void carve(int x, int z) {
        int i = x + size;
        int j = z + size;
        if (i < 0 || j < 0 || i >= top.length || j >= top.length || top[i][j] == EMPTY || lava[i][j]) {
            return;
        }
        lava[i][j] = true;
        top[i][j] = Math.max(1, Math.min(top[i][j] - 1, (int) lavaLevel));
    }

    /** Lava beleuchtet die Umgebung, wie echte es auch täte. */
    private void spreadGlow() {
        ArrayDeque<int[]> open = new ArrayDeque<>();
        for (int i = 0; i < top.length; i++) {
            for (int j = 0; j < top.length; j++) {
                if (lava[i][j] && !cold) {
                    glow[i][j] = 15;
                    open.add(new int[] {i, j});
                }
            }
        }
        while (!open.isEmpty()) {
            int[] at = open.poll();
            for (int side = 0; side < 4; side++) {
                int i = at[0] + (side == 0 ? 1 : side == 1 ? -1 : 0);
                int j = at[1] + (side == 2 ? 1 : side == 3 ? -1 : 0);
                if (solidColumn(i, j)) {
                    int next = glow[at[0]][at[1]] - 1 - Math.min(3, Math.abs(top[i][j] - top[at[0]][at[1]]) / 2);
                    if (next > glow[i][j]) {
                        glow[i][j] = next;
                        open.add(new int[] {i, j});
                    }
                }
            }
        }
    }

    private boolean solidColumn(int i, int j) {
        return i >= 0 && j >= 0 && i < top.length && j < top.length && top[i][j] != EMPTY;
    }

    private boolean solid(int i, int y, int j) {
        return solidColumn(i, j) && y < top[i][j] && y >= bottom[i][j];
    }

    // ---------------------------------------------------------------- Flächen

    private void build() {
        for (int i = 0; i < top.length; i++) {
            for (int j = 0; j < top.length; j++) {
                if (top[i][j] == EMPTY) {
                    continue;
                }
                int upper = top[i][j] - 1;
                for (int y = bottom[i][j]; y <= upper; y++) {
                    for (Direction side : Direction.values()) {
                        if (!solid(i + side.getStepX(), y + side.getStepY(), j + side.getStepZ())) {
                            boolean liquid = lava[i][j] && y == upper || lava[i][j] && y > 0 && side.getAxis().isHorizontal();
                            face(i, y, j, side, liquid);
                        }
                    }
                }
                if (lava[i][j] && !cold && atEdge(i, j)) {
                    fall(i, j);
                }
            }
        }
    }

    private boolean atEdge(int i, int j) {
        return !solidColumn(i + 1, j) || !solidColumn(i - 1, j) || !solidColumn(i, j + 1) || !solidColumn(i, j - 1);
    }

    /** An der Kante fällt die Lava ins Nichts. */
    private void fall(int i, int j) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int x = i + side.getStepX();
            int z = j + side.getStepZ();
            if (solidColumn(x, z)) {
                continue;
            }
            int length = 7 + (int) (hash(i, j, 8) * (6 + layers.size() * 0.6));
            for (int k = 0; k < length; k++) {
                float width = 1 - 0.75f * k / length;
                int y = top[i][j] - 1 - k;
                for (Direction face : Direction.Plane.HORIZONTAL) {
                    box(x - size, y, z - size, width, face, Sprites.lavaFlow());
                }
            }
            return;
        }
    }

    private void box(float x, float y, float z, float width, Direction face, TextureAtlasSprite sprite) {
        float inset = (1 - width) / 2;
        float[] corners = corners(face);
        for (int c = 0; c < 4; c++) {
            corners[c * 3] = inset + corners[c * 3] * width;
            corners[c * 3 + 2] = inset + corners[c * 3 + 2] * width;
        }
        int[] colors = {-1, -1, -1, -1};
        int[] light = {15, 15, 15, 15};
        list.add(new Quad(face, x - 0.5f, y, z - 0.5f, corners, colors, light, uv(sprite, face, true)));
    }

    private void face(int i, int y, int j, Direction side, boolean liquid) {
        String name = liquid ? cold ? pick(COLD, i, y, j) : null : rock(i, y, j);
        TextureAtlasSprite sprite = name == null ? side == Direction.UP ? Sprites.lavaStill() : Sprites.lavaFlow() : sprites.computeIfAbsent(name, Sprites::get);
        boolean bright = name == null || GLOWING.contains(name) && !cold;
        float[] corners = corners(side);
        int[] colors = new int[4];
        int[] light = new int[4];
        for (int c = 0; c < 4; c++) {
            float shade = bright ? 1 : SHADE[side.ordinal()] * CORNER_SHADE[openness(i, y, j, side, corners, c)];
            int value = (int) (255 * shade);
            colors[c] = 0xFF000000 | value << 16 | value << 8 | value;
            light[c] = bright ? 15 : y < 0 ? Math.max(0, glow[i][j] - 2 + y * 2) : Math.max(0, glow[i][j] - Math.max(0, top[i][j] - 1 - y));
        }
        list.add(new Quad(side, i - size - 0.5f, y, j - size - 0.5f, corners, colors, light, uv(sprite, side, name == null)));
    }

    /** Wie frei die Ecke liegt, 0 bis 3. Dieselbe Regel nutzt das Spiel für weiche Schatten. */
    private int openness(int i, int y, int j, Direction side, float[] corners, int c) {
        int x0 = i + side.getStepX();
        int y0 = y + side.getStepY();
        int z0 = j + side.getStepZ();
        int dx = side.getAxis() == Direction.Axis.X ? 0 : corners[c * 3] > 0.5f ? 1 : -1;
        int dy = side.getAxis() == Direction.Axis.Y ? 0 : corners[c * 3 + 1] > 0.5f ? 1 : -1;
        int dz = side.getAxis() == Direction.Axis.Z ? 0 : corners[c * 3 + 2] > 0.5f ? 1 : -1;
        boolean a = dx == 0 ? solid(x0, y0 + dy, z0) : solid(x0 + dx, y0, z0);
        boolean b = dz == 0 ? solid(x0, y0 + dy, z0) : solid(x0, y0, z0 + dz);
        if (a && b) {
            return 0;
        }
        return 3 - (a ? 1 : 0) - (b ? 1 : 0) - (solid(x0 + dx, y0 + dy, z0 + dz) ? 1 : 0);
    }

    private String rock(int i, int y, int j) {
        if (y < 0) {
            // Im Sockel ziehen sich glühende Adern durch das Gestein.
            double vein = Math.abs(noise(i * 0.16 + y * 0.1, j * 0.16 - y * 0.13, 9) - 0.5);
            return vein < 0.022 ? cold ? "blackstone" : "magma" : pick(DEEP, i, y, j);
        }
        double distance = Math.hypot(i - size, j - size);
        if (y >= height - 2 && distance < crater + 2.2 || nearLava(i, j) && hash(i * 31 + y, j, 10) < 0.35) {
            String rim = pick(RIM, i, y, j);
            return cold && rim.equals("magma") ? "blackstone" : rim;
        }
        if (layers.isEmpty()) {
            return pick(PALETTE.get(Layer.SLAG), i, y, j);
        }
        double wobble = (noise(i * 0.18, j * 0.18, 11) - 0.5) * 1.6;
        int band = Mth.clamp((int) ((y + 0.5 + wobble) / height * layers.size()), 0, layers.size() - 1);
        return pick(PALETTE.get(layers.get(band)), i, y, j);
    }

    private boolean nearLava(int i, int j) {
        return glow[i][j] == 14;
    }

    private String pick(String[] options, int i, int y, int j) {
        return options[(int) (hash(i * 7 + y * 131, j * 13 - y * 17, 12) * options.length)];
    }

    /** Die vier Ecken einer Würfelseite, von außen gesehen gegen den Uhrzeigersinn. */
    private static float[] corners(Direction side) {
        return switch (side) {
            case DOWN -> new float[] {0, 0, 1, 0, 0, 0, 1, 0, 0, 1, 0, 1};
            case UP -> new float[] {0, 1, 0, 0, 1, 1, 1, 1, 1, 1, 1, 0};
            case NORTH -> new float[] {1, 1, 0, 1, 0, 0, 0, 0, 0, 0, 1, 0};
            case SOUTH -> new float[] {0, 1, 1, 0, 0, 1, 1, 0, 1, 1, 1, 1};
            case WEST -> new float[] {0, 1, 0, 0, 0, 0, 0, 0, 1, 0, 1, 1};
            case EAST -> new float[] {1, 1, 1, 1, 0, 1, 1, 0, 0, 1, 1, 0};
        };
    }

    private static float[] uv(TextureAtlasSprite sprite, Direction side, boolean flowing) {
        // Die fließende Lava ist doppelt so breit gezeichnet wie ein Block.
        float max = flowing && side != Direction.UP ? 0.5f : 1;
        float u0 = sprite.getU(0);
        float u1 = sprite.getU(max);
        float v0 = sprite.getV(0);
        float v1 = sprite.getV(max);
        return new float[] {u0, v0, u0, v1, u1, v1, u1, v0};
    }

    // ---------------------------------------------------------------- Zeichnen

    /**
     * @param eye Blickpunkt, gemessen vom Fuß des Berges und in seinem Maßstab
     * @param extraLight zusätzliches Leuchten kurz vor und während eines Ausbruchs
     */
    void draw(PoseStack.Pose pose, VertexConsumer out, Vector3f eye, int skyLight, int extraLight) {
        Vector3f at = new Vector3f();
        for (Quad quad : quads) {
            float[] c = quad.corners;
            Direction side = quad.side;
            // Was vom Spieler weg zeigt, sieht er nicht.
            float facing = side.getStepX() * (eye.x - quad.x - c[0]) + side.getStepY() * (eye.y - quad.y - c[1]) + side.getStepZ() * (eye.z - quad.z - c[2]);
            if (facing <= 0) {
                continue;
            }
            for (int i = 0; i < 4; i++) {
                pose.pose().transformPosition(quad.x + c[i * 3], quad.y + c[i * 3 + 1], quad.z + c[i * 3 + 2], at);
                int block = quad.blockLight[i];
                int light = LightTexture.pack(block > 0 ? Math.min(15, block + extraLight) : 0, skyLight);
                out.addVertex(at.x, at.y, at.z, quad.colors[i], quad.uv[i * 2], quad.uv[i * 2 + 1], OverlayTexture.NO_OVERLAY, light,
                        side.getStepX(), side.getStepY(), side.getStepZ());
            }
        }
    }

    int quadCount() {
        return quads.length;
    }

    // ---------------------------------------------------------------- Zufall, der immer gleich ausfällt

    private double hash(int x, int z, int salt) {
        long h = x * 73428767L ^ z * 912931L ^ salt * 42317861L ^ seed * 19349663L;
        h = (h ^ h >>> 13) * 1274126177L;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (double) 0x1000000;
    }

    private double noise(double x, double z, int salt) {
        int x0 = Mth.floor(x);
        int z0 = Mth.floor(z);
        double fx = Mth.smoothstep(x - x0);
        double fz = Mth.smoothstep(z - z0);
        return Mth.lerp2(fx, fz, hash(x0, z0, salt), hash(x0 + 1, z0, salt), hash(x0, z0 + 1, salt), hash(x0 + 1, z0 + 1, salt));
    }
}
