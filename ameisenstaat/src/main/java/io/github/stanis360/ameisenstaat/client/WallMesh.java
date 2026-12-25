package io.github.stanis360.ameisenstaat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.ameisenstaat.block.Cell;
import io.github.stanis360.ameisenstaat.block.NestBlockEntity;
import io.github.stanis360.ameisenstaat.logic.AntMath;
import io.github.stanis360.ameisenstaat.logic.Chamber;
import java.util.Arrays;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Das Innere der Glaswand als fertige Flächen: Erde mit echt ausgehöhlten Gängen und Kammern samt Einrichtung.
 * Maße sind Pixel, also Sechzehntel eines Blocks. x läuft von vorne gesehen nach rechts, z zum Betrachter hin.
 */
final class WallMesh {
    static final int CELL = 16;
    /** Rückwand der Höhlen und Vorderseite der Erde. */
    static final float BACK = 3;
    /** So weit liegen die Höhlenwände in der Erde, damit sie nicht mit den Leisten des Rahmens flimmern. */
    private static final float HIDE = 0.03f;
    static final float FRONT = 12.5f;
    /** Mitte und halbe Größe der ovalen Kammern. */
    static final float ROOM_X = 8;
    static final float ROOM_Y = 7.8f;
    static final float ROOM_RX = 6.9f;
    static final float ROOM_RY = 5.4f;
    static final int FLOOR = 3;

    private static final int FLOATS = 20;
    private static final int TILE = 32;
    private static final float ATLAS = 128;
    private static final int[][] SOIL = {{0, 0}, {32, 0}, {64, 0}, {96, 0}, {0, 32}};
    private static final int[] BACKDROP = {32, 32};
    private static final int[] PLAIN = {64, 32};

    private final int left;
    private final int bottom;
    private final int width;
    private final int height;
    private final boolean[] glass;
    private final boolean[] carved;
    private float[] data = new float[FLOATS * 256];
    private int[] colors = new int[256 * 4];
    private boolean[] glowing = new boolean[256];
    private int[] owner = new int[256];
    private int size;
    private int cellNow;
    private boolean glow;

    WallMesh(NestBlockEntity nest) {
        left = nest.left();
        bottom = nest.bottom();
        int columns = nest.right() - left + 1;
        int rows = nest.top() - bottom + 1;
        width = columns * CELL;
        height = rows * CELL;
        glass = new boolean[columns * rows];
        carved = new boolean[width * height];
        for (int key : nest.linked()) {
            glass[(Cell.keyY(key) - bottom) * columns + Cell.keyX(key) - left] = true;
        }
        for (int key : nest.linked()) {
            carve(nest, Cell.keyX(key), Cell.keyY(key));
        }
        for (int key : nest.linked()) {
            int x = Cell.keyX(key);
            int y = Cell.keyY(key);
            cellNow = key;
            earth(x, y, rows == 1 ? 1 : Math.clamp((nest.top() - y) * 5L / Math.max(4, rows), 0, 4));
            Cell cell = nest.cell(key);
            if (x == 0 && y == 0) {
                Rooms.furnish(this, Chamber.QUEEN, nest.level(), x, y, key);
            } else if (cell != null && cell.open()) {
                Rooms.furnish(this, cell.chamber, cell.level(), x, y, key);
            }
        }
    }

    // ---------------------------------------------------------------- Höhlen

    static boolean isOpen(NestBlockEntity nest, int x, int y) {
        if (x == 0 && y == 0) {
            return true;
        }
        Cell cell = nest.cell(Cell.key(x, y));
        return cell != null && cell.open() && nest.linked().contains(Cell.key(x, y));
    }

    private void carve(NestBlockEntity nest, int cx, int cy) {
        int key = Cell.key(cx, cy);
        boolean queen = cx == 0 && cy == 0;
        Cell cell = nest.cell(key);
        if (!queen && (cell == null || cell.dug() <= 0)) {
            return;
        }
        boolean room = queen || cell.chamber != Chamber.TUNNEL;
        double dug = queen ? 1 : cell.dug();
        boolean[] doors = {isOpen(nest, cx, cy + 1), isOpen(nest, cx, cy - 1), isOpen(nest, cx - 1, cy), isOpen(nest, cx + 1, cy)};
        for (int py = 0; py < CELL; py++) {
            for (int px = 0; px < CELL; px++) {
                float x = px + 0.5f;
                float y = py + 0.5f;
                double rough = wobble(cx * CELL + px, cy * CELL + py) * 0.12;
                boolean open;
                if (room) {
                    double dx = (x - ROOM_X) / ROOM_RX;
                    double dy = (y - ROOM_Y) / ROOM_RY;
                    open = dx * dx * Math.abs(dx) + dy * dy * Math.abs(dy) < 1 + rough && py >= FLOOR;
                } else {
                    open = Math.hypot(x - 8, y - 8) < 2.6 + rough * 4;
                }
                open |= doors[0] && y > 8 && Math.abs(x - 8 - bend(cx, y)) < 1.9 + rough * 2;
                open |= doors[1] && y < 8 && Math.abs(x - 8 - bend(cx, y)) < 1.9 + rough * 2;
                open |= doors[2] && x < 8 && Math.abs(y - 8 - bend(cy, x)) < 1.9 + rough * 2;
                open |= doors[3] && x > 8 && Math.abs(y - 8 - bend(cy, x)) < 1.9 + rough * 2;
                if (open && dug < 1) {
                    // Gegraben wird von den fertigen Gängen aus.
                    double nearest = 99;
                    nearest = doors[0] ? Math.min(nearest, Math.hypot(x - 8, y - 16)) : nearest;
                    nearest = doors[1] ? Math.min(nearest, Math.hypot(x - 8, y)) : nearest;
                    nearest = doors[2] ? Math.min(nearest, Math.hypot(x, y - 8)) : nearest;
                    nearest = doors[3] ? Math.min(nearest, Math.hypot(x - 16, y - 8)) : nearest;
                    open = nearest < dug * 17;
                }
                if (open) {
                    carved[((cy - bottom) * CELL + py) * width + (cx - left) * CELL + px] = true;
                }
            }
        }
    }

    /** Gänge sind nicht schnurgerade, treffen sich an den Zellgrenzen aber genau in der Mitte. */
    static float bend(int seed, float along) {
        return Mth.sin(along / CELL * Mth.TWO_PI + seed * 2.4f) * Mth.sin(along / CELL * Mth.PI) * 1.3f;
    }

    private static double wobble(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 255) / 127.5 - 1;
    }

    private boolean isCarved(int x, int y) {
        return x >= 0 && y >= 0 && x < width && y < height && carved[y * width + x];
    }

    /** Ob hier zu Glas gehörender Raum ist, der nicht ausgehöhlt wurde. */
    private boolean isEarth(int x, int y) {
        return x >= 0 && y >= 0 && x < width && y < height && glass[y / CELL * (width / CELL) + x / CELL] && !carved[y * width + x];
    }

    private void earth(int cx, int cy, int layer) {
        int x0 = (cx - left) * CELL;
        int y0 = (cy - bottom) * CELL;
        int[] soil = SOIL[layer];
        boolean any = false;
        // Vorderseite, gleiche Zeilen werden zusammengefasst.
        boolean[] done = new boolean[CELL * CELL];
        for (int y = 0; y < CELL; y++) {
            for (int x = 0; x < CELL; x++) {
                if (isCarved(x0 + x, y0 + y)) {
                    any = true;
                    continue;
                }
                if (done[y * CELL + x]) {
                    continue;
                }
                int w = 1;
                while (x + w < CELL && !done[y * CELL + x + w] && !isCarved(x0 + x + w, y0 + y)) {
                    w++;
                }
                int h = 1;
                grow:
                while (y + h < CELL) {
                    for (int i = 0; i < w; i++) {
                        if (done[(y + h) * CELL + x + i] || isCarved(x0 + x + i, y0 + y + h)) {
                            break grow;
                        }
                    }
                    h++;
                }
                for (int j = 0; j < h; j++) {
                    Arrays.fill(done, (y + j) * CELL + x, (y + j) * CELL + x + w, true);
                }
                face(soil, x0 + x, y0 + y, x0 + x + w, y0 + y + h, FRONT, 0xFFFFFFFF);
            }
        }
        if (!any) {
            return;
        }
        face(BACKDROP, x0, y0, x0 + CELL, y0 + CELL, BACK, tint(layer));
        // Wände der Höhlen, nach hinten dunkler.
        for (int y = 0; y < CELL; y++) {
            for (int x = 0; x < CELL; x++) {
                int px = x0 + x;
                int py = y0 + y;
                if (!isCarved(px, py)) {
                    continue;
                }
                if (isEarth(px, py - 1)) {
                    side(soil, px, py - HIDE, px + 1, py - HIDE, 1.05f);
                }
                if (isEarth(px, py + 1)) {
                    side(soil, px + 1, py + 1 + HIDE, px, py + 1 + HIDE, 0.8f);
                }
                if (isEarth(px - 1, py)) {
                    side(soil, px - HIDE, py + 1, px - HIDE, py, 0.92f);
                }
                if (isEarth(px + 1, py)) {
                    side(soil, px + 1 + HIDE, py, px + 1 + HIDE, py + 1, 0.92f);
                }
            }
        }
    }

    private static int tint(int layer) {
        return new int[] {0xFFC9A078, 0xFFC0916A, 0xFFB48668, 0xFFA58C7C, 0xFFB07E68}[layer];
    }

    private void face(int[] tile, float x0, float y0, float x1, float y1, float z, int color) {
        float u = tile[0] + Mth.positiveModulo(x0 + left * CELL, TILE);
        float v = tile[1] + TILE - Mth.positiveModulo(y0 + bottom * CELL, TILE);
        quad(u, v, u + x1 - x0, v - (y1 - y0), color, color, x0, y0, z, x1, y0, z, x1, y1, z, x0, y1, z);
    }

    /** Ein Pixel breite Fläche von der Rückwand bis zur Vorderseite entlang der Kante a nach b. */
    private void side(int[] tile, float ax, float ay, float bx, float by, float light) {
        float u = tile[0] + Mth.positiveModulo(ax + ay * 3, TILE - 1);
        float v = tile[1] + Mth.positiveModulo(ay * 5 + ax, TILE - 10);
        int front = shade(0xFFFFFFFF, light);
        int back = shade(0xFFFFFFFF, light * 0.62f);
        // Reihenfolge so, dass die Fläche in die Höhle zeigt. a, b hinten, dann b, a vorne.
        quad(u, v + FRONT - BACK, u + 1, v, front, back, ax, ay, FRONT, bx, by, FRONT, bx, by, BACK, ax, ay, BACK);
    }

    static int shade(int color, float f) {
        return color & 0xFF000000 | Math.min(255, (int) ((color >> 16 & 255) * f)) << 16 | Math.min(255, (int) ((color >> 8 & 255) * f)) << 8
                | Math.min(255, (int) ((color & 255) * f));
    }

    // ---------------------------------------------------------------- Kästen für die Einrichtung

    WallMesh glow(boolean on) {
        glow = on;
        return this;
    }

    /** Kasten in einer Zelle, Maße in Pixeln innerhalb dieser Zelle. */
    void box(int cx, int cy, int color, double x0, double y0, double z0, double x1, double y1, double z1) {
        float ox = (cx - left) * CELL;
        float oy = (cy - bottom) * CELL;
        float ax = ox + (float) x0;
        float bx = ox + (float) x1;
        float ay = oy + (float) y0;
        float by = oy + (float) y1;
        float az = (float) z0;
        float bz = (float) z1;
        int c = 0xFF000000 | color;
        float u = PLAIN[0] + Mth.positiveModulo(ax * 3, TILE - 12);
        float v = PLAIN[1] + Mth.positiveModulo(ay * 3, TILE - 12);
        float w = bx - ax;
        float h = by - ay;
        float d = bz - az;
        quad(u, v + h, u + w, v, c, c, ax, ay, bz, bx, ay, bz, bx, by, bz, ax, by, bz);
        quad(u, v + d, u + w, v, c, c, ax, by, bz, bx, by, bz, bx, by, az, ax, by, az);
        quad(u, v + h, u + d, v, c, c, bx, ay, bz, bx, ay, az, bx, by, az, bx, by, bz);
        quad(u, v + h, u + d, v, c, c, ax, ay, az, ax, ay, bz, ax, by, bz, ax, by, az);
        quad(u, v + d, u + w, v, c, c, ax, ay, az, bx, ay, az, bx, ay, bz, ax, ay, bz);
    }

    /** Ecken gegen den Uhrzeigersinn von außen. {@code first} färbt die ersten beiden Ecken, {@code second} die anderen. */
    private void quad(float u0, float v0, float u1, float v1, int first, int second, float... c) {
        if (size == glowing.length) {
            data = Arrays.copyOf(data, data.length * 2);
            colors = Arrays.copyOf(colors, colors.length * 2);
            glowing = Arrays.copyOf(glowing, glowing.length * 2);
            owner = Arrays.copyOf(owner, owner.length * 2);
        }
        int i = size * FLOATS;
        for (int k = 0; k < 12; k++) {
            float offset = k % 3 == 0 ? left * CELL : k % 3 == 1 ? bottom * CELL : 0;
            data[i + k] = (c[k] + offset) / 16f;
        }
        Vector3f n = new Vector3f(c[3] - c[0], c[4] - c[1], c[5] - c[2]).cross(c[9] - c[0], c[10] - c[1], c[11] - c[2]).normalize();
        data[i + 12] = n.x;
        data[i + 13] = n.y;
        data[i + 14] = n.z;
        data[i + 15] = u0 / ATLAS;
        data[i + 16] = v0 / ATLAS;
        data[i + 17] = u1 / ATLAS;
        data[i + 18] = v1 / ATLAS;
        colors[size * 4] = first;
        colors[size * 4 + 1] = first;
        colors[size * 4 + 2] = second;
        colors[size * 4 + 3] = second;
        glowing[size] = glow;
        owner[size] = cellNow;
        size++;
    }

    int size() {
        return size;
    }

    interface Light {
        int at(int cell);
    }

    /** Zeichnet nur, was zur Kamera zeigt. Die Kamera steht in Blöcken im selben Raster wie die Wand. */
    void draw(PoseStack.Pose pose, VertexConsumer out, Light lights, float camX, float camY, float camZ) {
        Matrix4f m = pose.pose();
        Vector3f normal = new Vector3f();
        int lastCell = Integer.MIN_VALUE;
        int light = 0;
        for (int q = 0, i = 0; q < size; q++, i += FLOATS) {
            float nx = data[i + 12];
            float ny = data[i + 13];
            float nz = data[i + 14];
            if (nx * (camX - data[i]) + ny * (camY - data[i + 1]) + nz * (camZ - data[i + 2]) <= 0) {
                continue;
            }
            if (owner[q] != lastCell) {
                lastCell = owner[q];
                light = lights.at(lastCell);
            }
            int shine = glowing[q] ? LightTexture.FULL_BRIGHT : light;
            pose.transformNormal(nx, ny, nz, normal);
            for (int v = 0; v < 4; v++) {
                float x = data[i + v * 3];
                float y = data[i + v * 3 + 1];
                float z = data[i + v * 3 + 2];
                out.addVertex(m.m00() * x + m.m10() * y + m.m20() * z + m.m30(), m.m01() * x + m.m11() * y + m.m21() * z + m.m31(),
                        m.m02() * x + m.m12() * y + m.m22() * z + m.m32(), colors[q * 4 + v], data[i + (v == 0 || v == 3 ? 15 : 17)],
                        data[i + (v < 2 ? 16 : 18)], OverlayTexture.NO_OVERLAY, shine, normal.x, normal.y, normal.z);
            }
        }
    }

    /** Woran man erkennt, dass die Wand neu gebaut werden muss. */
    static int fingerprint(NestBlockEntity nest) {
        int hash = nest.linked().hashCode() * 31 + nest.level();
        for (Cell cell : nest.cells()) {
            int dug = cell.open() ? 20 : (int) (cell.dug() * 12);
            hash = hash * 31 + cell.key() * 7 + cell.chamber.ordinal() * AntMath.MAX_LEVEL + cell.level() + dug * 1009;
        }
        return hash;
    }
}
