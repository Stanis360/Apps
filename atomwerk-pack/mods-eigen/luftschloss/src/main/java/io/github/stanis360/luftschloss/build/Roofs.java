package io.github.stanis360.luftschloss.build;

import io.github.stanis360.luftschloss.plan.Mat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Schräge Dächer. Zuerst wird für jede Stelle eine Höhe in halben Blöcken berechnet, danach daraus Treppen und Stufen. */
final class Roofs {
    static final int NONE = -1;

    /** Höhenfeld mit Rand: Feld (x, z) liegt bei [x + pad][z + pad]. */
    static final class Field {
        final int w;
        final int d;
        final int pad;
        final int[][] height;
        /** Stirnseite eines Giebels, dort kommt die Zierkante hin. */
        final boolean[][] rim;

        Field(int w, int d, int pad) {
            this.w = w;
            this.d = d;
            this.pad = pad;
            height = new int[w + 2 * pad][d + 2 * pad];
            rim = new boolean[w + 2 * pad][d + 2 * pad];
            for (int[] row : height) {
                java.util.Arrays.fill(row, NONE);
            }
        }

        int get(int x, int z) {
            int i = x + pad;
            int j = z + pad;
            return i < 0 || j < 0 || i >= height.length || j >= height[0].length ? NONE : height[i][j];
        }

        boolean rim(int x, int z) {
            return get(x, z) != NONE && rim[x + pad][z + pad];
        }

        void raise(int x, int z, int value, boolean edge) {
            int i = x + pad;
            int j = z + pad;
            if (i >= 0 && j >= 0 && i < height.length && j < height[0].length && value > height[i][j]) {
                height[i][j] = value;
                rim[i][j] = edge;
            }
        }
    }

    record Rect(int x0, int z0, int x1, int z1, boolean alongX) {
        int width() {
            return x1 - x0 + 1;
        }

        int depth() {
            return z1 - z0 + 1;
        }
    }

    private Roofs() {}

    // ---------------------------------------------------------------- Höhenfelder

    /** Satteldächer über den Rechtecken, an Kreuzungen gewinnt das höhere. {@code pitch}: 1 flach, 2 normal, 4 steil. */
    static void gable(Field field, List<Rect> rects, int pitch, Area region, Area around) {
        for (Rect r : rects) {
            for (int x = r.x0 - 1; x <= r.x1 + 1; x++) {
                for (int z = r.z0 - 1; z <= r.z1 + 1; z++) {
                    if (!region.has(x, z) && !around.has(x, z)) {
                        continue;
                    }
                    int t = r.alongX ? Math.min(z - r.z0, r.z1 - z) + 1 : Math.min(x - r.x0, r.x1 - x) + 1;
                    boolean end = r.alongX ? x < r.x0 || x > r.x1 : z < r.z0 || z > r.z1;
                    field.raise(x, z, t * pitch, end);
                }
            }
        }
    }

    /** Walmdach über beliebigem Grundriss: Höhe ist der Abstand zum Rand. */
    static void hip(Field field, int pitch, int cap, Area region, Area around, Area higher) {
        int n = field.height.length;
        int m = field.height[0].length;
        int[][] dist = new int[n][m];
        int far = n + m;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < m; j++) {
                int x = i - field.pad;
                int z = j - field.pad;
                dist[i][j] = region.has(x, z) || higher.has(x, z) ? far : 0;
            }
        }
        for (boolean changed = true; changed; ) {
            changed = false;
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < m; j++) {
                    if (dist[i][j] == 0) {
                        continue;
                    }
                    int best = far;
                    for (int a = -1; a <= 1; a++) {
                        for (int b = -1; b <= 1; b++) {
                            boolean inside = i + a >= 0 && j + b >= 0 && i + a < n && j + b < m;
                            best = Math.min(best, inside ? dist[i + a][j + b] + 1 : 1);
                        }
                    }
                    if (best < dist[i][j]) {
                        dist[i][j] = best;
                        changed = true;
                    }
                }
            }
        }
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < m; j++) {
                int x = i - field.pad;
                int z = j - field.pad;
                if (region.has(x, z) || around.has(x, z)) {
                    field.raise(x, z, Math.min(dist[i][j], cap) * pitch, dist[i][j] == 0);
                }
            }
        }
    }

    interface Area {
        boolean has(int x, int z);
    }

    // ---------------------------------------------------------------- Zerlegen

    /** Zerlegt eine Fläche in große Rechtecke. Flügel laufen bis zur Mitte des Hauses, an das sie stoßen. */
    static List<Rect> split(int w, int d, Area region) {
        boolean[][] open = new boolean[w][d];
        int left = 0;
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                open[x][z] = region.has(x, z);
                left += open[x][z] ? 1 : 0;
            }
        }
        List<Rect> raw = new ArrayList<>();
        List<Rect> done = new ArrayList<>();
        while (left > 0) {
            Rect best = largest(open, w, d);
            for (int x = best.x0; x <= best.x1; x++) {
                for (int z = best.z0; z <= best.z1; z++) {
                    open[x][z] = false;
                    left--;
                }
            }
            Rect grown = best;
            for (Rect other : raw) {
                boolean overX = best.x0 <= other.x1 && best.x1 >= other.x0;
                boolean overZ = best.z0 <= other.z1 && best.z1 >= other.z0;
                if (overX && best.z0 == other.z1 + 1) {
                    grown = new Rect(best.x0, (other.z0 + other.z1) / 2, best.x1, best.z1, false);
                } else if (overX && best.z1 == other.z0 - 1) {
                    grown = new Rect(best.x0, best.z0, best.x1, (other.z0 + other.z1 + 1) / 2, false);
                } else if (overZ && best.x0 == other.x1 + 1) {
                    grown = new Rect((other.x0 + other.x1) / 2, best.z0, best.x1, best.z1, true);
                } else if (overZ && best.x1 == other.x0 - 1) {
                    grown = new Rect(best.x0, best.z0, (other.x0 + other.x1 + 1) / 2, best.z1, true);
                } else {
                    continue;
                }
                break;
            }
            raw.add(best);
            done.add(grown);
        }
        return done;
    }

    private static Rect largest(boolean[][] open, int w, int d) {
        int[] height = new int[w];
        Rect best = null;
        int size = 0;
        for (int z = 0; z < d; z++) {
            for (int x = 0; x < w; x++) {
                height[x] = open[x][z] ? height[x] + 1 : 0;
            }
            for (int x0 = 0; x0 < w; x0++) {
                int low = Integer.MAX_VALUE;
                for (int x1 = x0; x1 < w && height[x1] > 0; x1++) {
                    low = Math.min(low, height[x1]);
                    if (low * (x1 - x0 + 1) > size) {
                        size = low * (x1 - x0 + 1);
                        best = new Rect(x0, z - low + 1, x1, z, x1 - x0 + 1 >= low);
                    }
                }
            }
        }
        return best;
    }

    // ---------------------------------------------------------------- Bauen

    /** Setzt das Dach. {@code glass} ersetzt Treppen durch ganze Blöcke, weil es keine Glastreppen gibt. */
    static void build(Canvas c, Field field, int ox, int y0, int oz, Mat roof, Mat trim, BlockState glass) {
        for (int i = 0; i < field.height.length; i++) {
            for (int j = 0; j < field.height[0].length; j++) {
                int u = field.height[i][j];
                if (u == NONE) {
                    continue;
                }
                int x = i - field.pad;
                int z = j - field.pad;
                boolean rim = field.rim[i][j];
                Mat mat = rim ? trim : roof;
                int lowest = u;
                Direction up = null;
                Direction down = null;
                int top = u;
                int bottom = u;
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    int v = field.get(x + side.getStepX(), z + side.getStepZ());
                    if (v == NONE) {
                        continue;
                    }
                    lowest = Math.min(lowest, v);
                    if (v > top) {
                        top = v;
                        up = side;
                    }
                    if (v < bottom) {
                        bottom = v;
                        down = side;
                    }
                }
                int y = y0 + Math.floorDiv(u, 2);
                int bx = ox + x;
                int bz = oz + z;
                if (!c.empty(bx, y, bz) && u <= 1) {
                    continue;
                }
                if (glass != null) {
                    for (int fy = y0 + Math.floorDiv(lowest, 2) + 1; fy <= y; fy++) {
                        c.set(bx, fy, bz, rim ? trim.full().defaultBlockState() : glass);
                    }
                    c.set(bx, y, bz, rim ? trim.full().defaultBlockState() : glass);
                    continue;
                }
                for (int fy = y0 + Math.floorDiv(lowest, 2) + 1; fy < y; fy++) {
                    c.set(bx, fy, bz, mat.full());
                }
                boolean steps = (u & 1) == 0 && (up != null && top - u >= 2 || up == null && down != null && u - bottom >= 2);
                if (!steps) {
                    c.set(bx, y, bz, Canvas.slab(mat.slab(), (u & 1) != 0));
                    continue;
                }
                Direction face = up != null ? up : down.getOpposite();
                boolean ridge = up == null && field.get(bx - ox + face.getStepX(), z + face.getStepZ()) < u;
                if (ridge) {
                    c.set(bx, y, bz, Canvas.slab(mat.slab(), false));
                } else {
                    c.set(bx, y, bz, Canvas.stairs(mat.stairs(), face));
                    // Umgedrehte Treppe darunter macht die Giebelkante kräftig
                    if (rim && u > 0 && c.empty(bx, y - 1, bz)) {
                        c.set(bx, y - 1, bz, Canvas.stairsDown(mat.stairs(), face.getOpposite()));
                    }
                }
            }
        }
    }
}
