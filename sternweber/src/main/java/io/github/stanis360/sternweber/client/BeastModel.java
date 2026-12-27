package io.github.stanis360.sternweber.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.sternweber.Sternweber;
import io.github.stanis360.sternweber.logic.BeastKind;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Körper eines Sternentiers aus Quadern, gemalt wie ein Stück Nachthimmel. Maße in Pixeln, Blick nach -z.
 * Die Bilder entstehen beim ersten Gebrauch aus Formeln, darum gibt es keine Dateien dazu.
 */
final class BeastModel {
    /** Was sich zusammen bewegt. */
    enum Part { BODY, HEAD, LEG_A, LEG_B, TAIL, WING_LEFT, WING_RIGHT }

    enum Skin { NIGHT, GOLD, PALE, LEATHER, WOOD }

    private static final int TEXTURE = 256;
    /** Je Fläche: Achse für u, Achse für v, Achse in die Tiefe. */
    private static final int[][] FACES = {{0, 1, 2}, {0, 1, 2}, {2, 1, 0}, {2, 1, 0}, {0, 2, 1}, {0, 2, 1}};
    private static final Map<BeastKind, BeastModel> ALL = new EnumMap<>(BeastKind.class);

    private record Box(Part part, Skin skin, float[] min, float[] max, Matrix4f turn, int[] u, int[] v) {}

    record Point(Part part, Vector3f at, float size) {}

    private static BeastModel gate;

    private final int rgb;
    private final int glint;
    private final Map<Part, Vector3f> pivots = new EnumMap<>(Part.class);
    private final List<Box> boxes = new ArrayList<>();
    private final List<Point> stars = new ArrayList<>();
    private final List<int[]> links = new ArrayList<>();
    private Part part = Part.BODY;
    private ResourceLocation texture;

    private BeastModel(int rgb, int glint) {
        this.rgb = rgb;
        this.glint = glint;
    }

    static BeastModel of(BeastKind kind) {
        return ALL.computeIfAbsent(kind, k -> {
            BeastModel model = switch (k) {
                case FOX -> fox();
                case OWL -> owl();
                case HARE -> hare();
                case WHALE -> whale();
                case LION -> lion();
                case SWAN -> swan();
            };
            model.paint(k.id());
            return model;
        });
    }

    /** Der Ring eines Sternentors besteht aus denselben Quadern. */
    static BeastModel gate() {
        if (gate == null) {
            BeastModel m = new BeastModel(0x6B5790, 40);
            for (int i = 0; i < 20; i++) {
                // Leicht verschieden tief, damit sich überlappende Flächen nicht flimmern.
                double depth = i % 5 == 0 ? 4.3 : 4 - i % 2 * 0.15;
                m.turned(i % 5 == 0 ? Skin.GOLD : Skin.WOOD, 0, 38, 0, 0, 0, i * 18, -6.6, -40 - i % 2 * 0.1, -depth, 6.6, -33, depth);
                if (i % 5 == 0) {
                    m.turned(Skin.GOLD, 0, 38, 0, 0, 0, i * 18, -3, -43, -5, 3, -32, 5);
                }
            }
            m.box(Skin.WOOD, -24, 0, -7, 24, 4, 7).box(Skin.GOLD, -20, 4, -6, 20, 5, 6);
            m.paint("gate");
            gate = m;
        }
        return gate;
    }

    int rgb() {
        return rgb;
    }

    List<Point> stars() {
        return stars;
    }

    List<int[]> links() {
        return links;
    }

    ResourceLocation texture() {
        return texture;
    }

    Vector3f pivot(Part of) {
        return pivots.getOrDefault(of, new Vector3f());
    }

    // ---- Bauen

    /** Alles danach gehört zu diesem Teil, das sich um diesen Punkt dreht. */
    private BeastModel part(Part next, double x, double y, double z) {
        part = next;
        pivots.put(next, new Vector3f((float) x, (float) y, (float) z));
        return this;
    }

    private BeastModel body() {
        part = Part.BODY;
        return this;
    }

    private BeastModel box(Skin skin, double x0, double y0, double z0, double x1, double y1, double z1) {
        return turned(skin, 0, 0, 0, 0, 0, 0, x0, y0, z0, x1, y1, z1);
    }

    /** Um einen Punkt gedreht, die Maße gelten ab diesem Punkt. */
    private BeastModel turned(Skin skin, double px, double py, double pz, double rx, double ry, double rz,
                              double x0, double y0, double z0, double x1, double y1, double z1) {
        Matrix4f turn = new Matrix4f().translate((float) px, (float) py, (float) pz)
                .rotateY((float) Math.toRadians(ry)).rotateX((float) Math.toRadians(rx)).rotateZ((float) Math.toRadians(rz));
        boxes.add(new Box(part, skin, new float[] {(float) x0, (float) y0, (float) z0}, new float[] {(float) x1, (float) y1, (float) z1}, turn, new int[6], new int[6]));
        return this;
    }

    private BeastModel star(double x, double y, double z, double size) {
        stars.add(new Point(part, new Vector3f((float) x, (float) y, (float) z), (float) size));
        return this;
    }

    private BeastModel link(int... pairs) {
        for (int i = 0; i < pairs.length; i += 2) {
            links.add(new int[] {pairs[i], pairs[i + 1]});
        }
        return this;
    }

    // ---- Malen

    private void paint(String name) {
        NativeImage image = new NativeImage(TEXTURE, TEXTURE, true);
        int x = 0;
        int y = 0;
        int row = 0;
        int seed = 0;
        for (Box box : boxes) {
            seed++;
            for (int f = 0; f < 6; f++) {
                int w = pixels(box, FACES[f][0]);
                int h = pixels(box, FACES[f][1]);
                if (x + w > TEXTURE) {
                    x = 0;
                    y += row;
                    row = 0;
                }
                box.u[f] = x;
                box.v[f] = y;
                for (int u = 0; u < w; u++) {
                    for (int v = 0; v < h; v++) {
                        int c = color(box.skin, f, u, v, w, h, seed);
                        image.setPixelRGBA(x + u, y + v, 0xFF000000 | (c & 255) << 16 | c & 0xFF00 | c >> 16 & 255);
                    }
                }
                x += w;
                row = Math.max(row, h);
            }
        }
        texture = Sternweber.id("beast/" + name);
        Minecraft.getInstance().getTextureManager().register(texture, new DynamicTexture(image));
    }

    private static int pixels(Box box, int axis) {
        return Math.max(1, Math.round(box.max[axis] - box.min[axis]));
    }

    private static int hash(int a, int b, int c) {
        int h = a * 374761393 + b * 668265263 + c * 1442695041;
        h = (h ^ h >>> 13) * 1274126177;
        return (h ^ h >>> 16) & 0x7FFFFFFF;
    }

    private int color(Skin skin, int f, int u, int v, int w, int h, int seed) {
        int n = hash(u + seed * 31, v + f * 57, seed);
        return switch (skin) {
            case GOLD -> new int[] {0xE9C069, 0xD6A64B, 0xF4D68C, 0xC08F3A}[(u + v) / 2 + (n % 5 == 0 ? 1 : 0) & 3];
            case WOOD -> {
                int c = new int[] {0x3F3155, 0x3A2C50, 0x4C3C66, 0x35284A, 0x45365E}[(v / 2 + n % 3) % 5];
                yield v == 0 ? Draw.mix(c, rgb, 0.4f) : v == h - 1 ? Draw.mix(c, 0, 0.3f) : c;
            }
            case LEATHER -> new int[] {0x8A5A34, 0x7A4E2C, 0x9A6840}[n % 3];
            case PALE -> Draw.mix(Draw.mix(rgb, Draw.WHITE, 0.55f), 0x9DB0E0, n % 10 / 22f);
            case NIGHT -> {
                double wave = Math.sin(u * 0.45 + seed * 1.3 + f) + Math.cos(v * 0.38 + seed * 0.7);
                int c = Draw.mix(0x0E1338, 0x27307A, (float) (0.38 + wave * 0.17 + n % 7 * 0.03));
                c = Draw.mix(c, rgb, (float) Math.max(0.1, 0.24 + wave * 0.13));
                boolean edge = u == 0 || v == 0 || u == w - 1 || v == h - 1;
                yield edge ? Draw.mix(c, rgb, 0.18f) : n % glint == 0 ? Draw.mix(c, Draw.WHITE, 0.6f) : c;
            }
        };
    }

    // ---- Zeichnen

    /** @param turns Stellung jedes Teils */
    void draw(PoseStack.Pose pose, VertexConsumer out, Map<Part, Matrix4f> turns) {
        for (Box box : boxes) {
            Matrix4f all = new Matrix4f(turns.get(box.part)).mul(box.turn);
            for (int f = 0; f < 6; f++) {
                int[] axes = FACES[f];
                boolean far = f % 2 == 1;
                float[] normal = new float[3];
                normal[axes[2]] = far ? 1 : -1;
                Vector3f n = all.transformDirection(new Vector3f(normal[0], normal[1], normal[2])).normalize();
                for (int k = 0; k < 4; k++) {
                    int cu = k == 1 || k == 2 ? 1 : 0;
                    int cv = k >= 2 ? 1 : 0;
                    float[] c = new float[3];
                    c[axes[0]] = cu == 0 ? box.min[axes[0]] : box.max[axes[0]];
                    c[axes[1]] = cv == 0 ? box.min[axes[1]] : box.max[axes[1]];
                    c[axes[2]] = far ? box.max[axes[2]] : box.min[axes[2]];
                    Vector3f p = all.transformPosition(new Vector3f(c[0], c[1], c[2]));
                    out.addVertex(pose, p.x, p.y, p.z).setColor(-1)
                            .setUv((box.u[f] + cu * pixels(box, axes[0])) / (float) TEXTURE, (box.v[f] + cv * pixels(box, axes[1])) / (float) TEXTURE)
                            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, n.x, n.y, n.z);
                }
            }
        }
    }

    Vec3 star(int index, Map<Part, Matrix4f> turns) {
        Point point = stars.get(index);
        Vector3f p = turns.get(point.part).transformPosition(new Vector3f(point.at));
        return new Vec3(p.x, p.y, p.z);
    }

    // ---- Die sechs Tiere

    private static BeastModel fox() {
        BeastModel m = new BeastModel(0xFF8A48, 23);
        m.box(Skin.NIGHT, -3, 6, -6, 3, 12, 7).box(Skin.NIGHT, -3.4, 6.5, -7, 3.4, 12.6, -2)
                .box(Skin.LEATHER, -4.6, 6, -1.5, -3, 11, 4).box(Skin.LEATHER, 3, 6, -1.5, 4.6, 11, 4)
                .box(Skin.GOLD, -4.8, 9, 0.4, -3, 10.2, 2).box(Skin.GOLD, 3, 9, 0.4, 4.8, 10.2, 2).box(Skin.LEATHER, -3.2, 12, 0.2, 3.2, 12.7, 2.4);
        m.part(Part.LEG_A, 0, 6.5, 0).box(Skin.NIGHT, -2.8, 0, -6, -0.8, 6.5, -4).box(Skin.NIGHT, 0.8, 0, 4.5, 2.8, 6.5, 6.5);
        m.part(Part.LEG_B, 0, 6.5, 0).box(Skin.NIGHT, 0.8, 0, -6, 2.8, 6.5, -4).box(Skin.NIGHT, -2.8, 0, 4.5, -0.8, 6.5, 6.5);
        m.part(Part.HEAD, 0, 12, -6).box(Skin.NIGHT, -4, 10.5, -12.5, 4, 16.5, -6.5).box(Skin.PALE, -1.5, 10.5, -16, 1.5, 13, -12.5)
                .box(Skin.GOLD, -0.6, 12.4, -16.5, 0.6, 13.4, -15.5).box(Skin.NIGHT, -4, 16.5, -9.5, -1.5, 20, -8).box(Skin.NIGHT, 1.5, 16.5, -9.5, 4, 20, -8)
                .box(Skin.PALE, -4.1, 10.4, -12.6, -1.5, 12.4, -10).box(Skin.PALE, 1.5, 10.4, -12.6, 4.1, 12.4, -10)
                .star(-2.6, 14.2, -12.9, 0.7).star(2.6, 14.2, -12.9, 0.7);
        m.body().star(0, 13.4, -3, 1.2).star(0, 13.6, 6, 1.1);
        m.part(Part.TAIL, 0, 10, 6.5).turned(Skin.NIGHT, 0, 10, 6.5, -32, 0, 0, -2.6, -2.6, 0, 2.6, 2.6, 9)
                .turned(Skin.PALE, 0, 10, 6.5, -32, 0, 0, -2, -2, 9, 2, 2, 13).star(0, 17.4, 18, 1.5);
        m.part(Part.HEAD, 0, 12, -6).star(-3.2, 20.6, -8.7, 0.9).star(3.2, 20.6, -8.7, 0.9);
        return m.link(5, 2, 6, 2, 2, 3, 3, 4);
    }

    private static BeastModel owl() {
        BeastModel m = new BeastModel(0xB47CFF, 23);
        m.box(Skin.NIGHT, -3.5, 1.5, -3, 3.5, 10, 3).box(Skin.PALE, -1.8, 3, -3.3, 1.8, 8, -2.8).box(Skin.NIGHT, -2, 0, 1.5, 2, 2.2, 6)
                .box(Skin.GOLD, -2.4, 0, -2.4, -0.8, 1.6, -0.4).box(Skin.GOLD, 0.8, 0, -2.4, 2.4, 1.6, -0.4);
        m.part(Part.HEAD, 0, 9.5, 0).box(Skin.NIGHT, -4.2, 9.5, -3.6, 4.2, 16, 3.6)
                .turned(Skin.NIGHT, -3.4, 15.5, -1.5, 0, 0, 18, -1.2, 0, -1, 1.2, 3.2, 1).turned(Skin.NIGHT, 3.4, 15.5, -1.5, 0, 0, -18, -1.2, 0, -1, 1.2, 3.2, 1)
                .box(Skin.PALE, -3.8, 11, -3.9, -0.5, 15, -3.5).box(Skin.PALE, 0.5, 11, -3.9, 3.8, 15, -3.5).box(Skin.GOLD, -0.7, 10.6, -4.8, 0.7, 12.4, -3.6)
                .star(-2.1, 13, -4.3, 0.75).star(2.1, 13, -4.3, 0.75);
        m.body().star(0, 5.5, -3.8, 0.5);
        m.part(Part.WING_LEFT, -3.5, 9.5, 0).box(Skin.NIGHT, -12.5, 8.6, -2.5, -3.5, 10, 3).box(Skin.NIGHT, -16.5, 8.7, -1.5, -12.5, 9.8, 3)
                .star(-17, 9.3, 0.6, 1.2).star(-9, 10.2, -1, 0.7);
        m.part(Part.WING_RIGHT, 3.5, 9.5, 0).box(Skin.NIGHT, 3.5, 8.6, -2.5, 12.5, 10, 3).box(Skin.NIGHT, 12.5, 8.7, -1.5, 16.5, 9.8, 3)
                .star(17, 9.3, 0.6, 1.2).star(9, 10.2, -1, 0.7);
        return m.link(2, 4, 4, 3, 2, 6, 6, 5);
    }

    private static BeastModel hare() {
        BeastModel m = new BeastModel(0x5CE08A, 23);
        m.box(Skin.NIGHT, -3, 2.5, -3.5, 3, 9, 4.5).box(Skin.PALE, -1.4, 4, 4.3, 1.4, 6.8, 6.6);
        m.part(Part.LEG_A, 0, 4, 2.5).box(Skin.NIGHT, -3.8, 0, 0, -1.5, 5.5, 5).box(Skin.NIGHT, 1.5, 0, 0, 3.8, 5.5, 5)
                .box(Skin.NIGHT, -3.8, 0, -2.5, -1.8, 1.4, 1).box(Skin.NIGHT, 1.8, 0, -2.5, 3.8, 1.4, 1);
        m.part(Part.LEG_B, 0, 5, -3.5).box(Skin.NIGHT, -2.2, 0, -4.5, -0.6, 5, -2.8).box(Skin.NIGHT, 0.6, 0, -4.5, 2.2, 5, -2.8);
        m.part(Part.HEAD, 0, 9, -3.5).box(Skin.NIGHT, -2.8, 8.5, -7.5, 2.8, 13.6, -2.2).box(Skin.PALE, -1.2, 8.6, -8.1, 1.2, 10.6, -7.3)
                .turned(Skin.NIGHT, -1.6, 13.4, -4, 8, 0, 8, -1, 0, -0.7, 1, 8, 0.7).turned(Skin.NIGHT, 1.6, 13.4, -4, 8, 0, -8, -1, 0, -0.7, 1, 8, 0.7)
                .turned(Skin.PALE, -1.6, 13.4, -4, 8, 0, 8, -0.5, 1, -0.9, 0.5, 7, -0.6).turned(Skin.PALE, 1.6, 13.4, -4, 8, 0, -8, -0.5, 1, -0.9, 0.5, 7, -0.6)
                .star(-1.7, 11.6, -7.9, 0.7).star(1.7, 11.6, -7.9, 0.7);
        m.body().star(0, 10, -1, 1).star(0, 8.2, 5.4, 1.1);
        m.part(Part.HEAD, 0, 9, -3.5).star(-2.9, 22, -2.8, 1).star(2.9, 22, -2.8, 1);
        return m.link(4, 2, 5, 2, 2, 3);
    }

    private static BeastModel whale() {
        BeastModel m = new BeastModel(0x58B4FF, 46);
        m.box(Skin.NIGHT, -7, -4, -34, 7, 6, -26).box(Skin.NIGHT, -9, -6, -28, 9, 8, -10).box(Skin.NIGHT, -10, -7, -12, 10, 9, 6)
                .box(Skin.NIGHT, -8, -5, 4, 8, 7, 16)
                .box(Skin.PALE, -6.4, -5, -34.5, 6.4, -3, -26).box(Skin.PALE, -8, -7.2, -28, 8, -5.8, -10).box(Skin.PALE, -8.5, -8.2, -12, 8.5, -6.8, 5)
                .turned(Skin.NIGHT, 0, 8, 8, -24, 0, 0, -0.8, 0, -2, 0.8, 5, 4)
                .box(Skin.PALE, -9.3, -0.6, -25, -8.9, 1.4, -23).box(Skin.PALE, 8.9, -0.6, -25, 9.3, 1.4, -23);
        for (int side = -1; side <= 1; side += 2) {
            m.body().star(side * 9.8, 0.4, -24, 1).star(side * 9.8, 5.5, -16, 1.6).star(side * 10.8, 2, -3, 2).star(side * 8.8, 4.5, 10, 1.6);
            m.part(Part.TAIL, 0, 1, 14).star(side * 6.2, 2, 21, 1.4).star(side * 16, 2.2, 40, 1.8);
            m.part(side < 0 ? Part.WING_LEFT : Part.WING_RIGHT, side * 9, -4, -12).star(side * 25, -11.4, -7, 1.6);
        }
        m.part(Part.TAIL, 0, 1, 14).box(Skin.NIGHT, -5.5, -2.5, 14, 5.5, 5.5, 26).box(Skin.NIGHT, -3, -0.5, 24, 3, 4, 36)
                .turned(Skin.NIGHT, -2, 2, 33, 0, -22, 0, -15, -0.8, -1, 0, 1, 7).turned(Skin.NIGHT, 2, 2, 33, 0, 22, 0, 0, -0.8, -1, 15, 1, 7);
        m.part(Part.WING_LEFT, -9, -4, -12).turned(Skin.NIGHT, -9, -4, -14, 0, 24, 24, -17, -0.8, -4, 0, 1, 4);
        m.part(Part.WING_RIGHT, 9, -4, -12).turned(Skin.NIGHT, 9, -4, -14, 0, -24, -24, 0, -0.8, -4, 17, 1, 4);
        for (int o = 0; o <= 7; o += 7) {
            m.link(o, o + 1, o + 1, o + 2, o + 2, o + 3, o + 3, o + 4, o + 4, o + 5, o + 2, o + 6);
        }
        return m;
    }

    private static BeastModel lion() {
        BeastModel m = new BeastModel(0xFFC23C, 23);
        m.box(Skin.NIGHT, -3.6, 7, -6, 3.6, 13.5, 8).box(Skin.NIGHT, -4.2, 7, -7, 4.2, 14.5, -1).box(Skin.PALE, -2.4, 6.7, -5, 2.4, 7.2, 7);
        m.part(Part.LEG_A, 0, 7.5, 0).box(Skin.NIGHT, -3.8, 0, -6.5, -1.2, 7.5, -3.8).box(Skin.NIGHT, 1.2, 0, 5, 3.8, 7.5, 7.7)
                .box(Skin.PALE, -4, 0, -7, -1, 1.4, -3.7).box(Skin.PALE, 1, 0, 4.5, 4, 1.4, 7.8);
        m.part(Part.LEG_B, 0, 7.5, 0).box(Skin.NIGHT, 1.2, 0, -6.5, 3.8, 7.5, -3.8).box(Skin.NIGHT, -3.8, 0, 5, -1.2, 7.5, 7.7)
                .box(Skin.PALE, 1, 0, -7, 4, 1.4, -3.7).box(Skin.PALE, -4, 0, 4.5, -1, 1.4, 7.8);
        m.part(Part.HEAD, 0, 14, -6).box(Skin.NIGHT, -3.8, 10.5, -13, 3.8, 17.5, -7).box(Skin.PALE, -2, 10.8, -15.4, 2, 13.6, -13)
                .box(Skin.GOLD, -0.9, 12.8, -15.8, 0.9, 13.8, -14.8)
                .box(Skin.NIGHT, -4.6, 16.8, -10.5, -2.2, 19.2, -9).box(Skin.NIGHT, 2.2, 16.8, -10.5, 4.6, 19.2, -9)
                .star(-2.1, 14.8, -13.4, 0.75).star(2.1, 14.8, -13.4, 0.75);
        // Die Mähne ist ein Strahlenkranz wie eine kleine Sonne: innen dicht, außen acht Zacken mit einem Stern.
        for (int i = 0; i < 8; i++) {
            m.turned(Skin.GOLD, 0, 14, -8.6, 0, 0, i * 45, -2.9, 3.4, -1.6, 2.9, 6.6, 1.2);
            m.turned(Skin.GOLD, 0, 14, -7.4, 0, 0, i * 45 + 22.5, -1.4, 5, -1, 1.4, 9, 1);
            double angle = Math.toRadians(i * 45 + 22.5);
            m.star(-Math.sin(angle) * 9.4, 14 + Math.cos(angle) * 9.4, -7.4, 0.8);
        }
        m.part(Part.TAIL, 0, 12.5, 8).turned(Skin.NIGHT, 0, 12.5, 8, 35, 0, 0, -0.8, -0.8, 0, 0.8, 0.8, 9)
                .turned(Skin.GOLD, 0, 12.5, 8, 35, 0, 0, -1.6, -1.6, 8.6, 1.6, 1.6, 12).star(0, 5.4, 18.4, 1.2);
        m.body().star(0, 14.6, -1, 1).star(0, 14.2, 7.4, 1);
        for (int i = 0; i < 8; i++) {
            m.link(2 + i, 2 + (i + 1) % 8);
        }
        return m.link(11, 12, 12, 10);
    }

    private static BeastModel swan() {
        BeastModel m = new BeastModel(0xBFD4FF, 19);
        m.box(Skin.PALE, -3.4, 1.5, -6, 3.4, 7, 6).box(Skin.PALE, -2.6, 0.6, -4.5, 2.6, 1.5, 4.5).box(Skin.PALE, -2.6, 3, -7.4, 2.6, 7, -6);
        m.part(Part.TAIL, 0, 5, 6).turned(Skin.PALE, 0, 4.5, 5.5, -28, 0, 0, -2.4, -1, 0, 2.4, 1, 5).turned(Skin.NIGHT, 0, 4.5, 5.5, -28, 0, 0, -1.6, -0.7, 5, 1.6, 0.7, 7)
                .star(0, 8.6, 11.4, 1.1);
        m.part(Part.HEAD, 0, 6, -6).turned(Skin.PALE, 0, 5, -6, 14, 0, 0, -1.3, 0, -1.3, 1.3, 7, 1.3).box(Skin.PALE, -1.2, 11, -5.6, 1.2, 17, -3.2)
                .box(Skin.PALE, -1.7, 16.2, -8.6, 1.7, 19.6, -3.4).box(Skin.NIGHT, -1.75, 16.8, -9.2, 1.75, 18.4, -7.4).box(Skin.GOLD, -1, 16.4, -12, 1, 17.6, -9.2)
                .star(-1.9, 18.2, -7, 0.5).star(1.9, 18.2, -7, 0.5).star(0, 21.2, -5.6, 1.1);
        m.body().star(0, 7.6, -4, 0.9).star(0, 7.6, 4, 0.9);
        for (int side = -1; side <= 1; side += 2) {
            double inner = side * 3.4;
            m.part(side < 0 ? Part.WING_LEFT : Part.WING_RIGHT, inner, 6, 0)
                    .box(Skin.PALE, Math.min(inner, side * 12), 5.4, -4.5, Math.max(inner, side * 12), 6.7, 4.5)
                    .box(Skin.PALE, Math.min(side * 12, side * 18), 5.5, -3.8, Math.max(side * 12, side * 18), 6.6, 3)
                    .box(Skin.NIGHT, Math.min(side * 18, side * 22), 5.6, -3, Math.max(side * 18, side * 22), 6.5, 1.4)
                    .box(Skin.NIGHT, Math.min(side * 4.5, side * 16), 5.55, 3, Math.max(side * 4.5, side * 16), 6.4, 6)
                    .star(side * 12, 7.2, -2, 0.8).star(side * 22.4, 6.2, -1, 1.2);
        }
        return m.link(3, 4, 4, 5, 5, 0, 4, 6, 6, 7, 4, 8, 8, 9);
    }
}
