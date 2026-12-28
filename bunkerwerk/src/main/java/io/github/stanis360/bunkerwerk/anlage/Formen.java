package io.github.stanis360.bunkerwerk.anlage;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Liest aus dem Modell einer Anlage, wo sie fest ist, auf vier Pixel genau. So läuft man nicht gegen Luft und trifft, was man sieht. */
final class Formen {
    private static final Map<String, VoxelShape> FERTIG = new ConcurrentHashMap<>();
    private static final Map<String, boolean[]> RASTER = new ConcurrentHashMap<>();
    /** Kantenlänge des Rasters über drei Blöcke. */
    private static final int N = 12;

    private Formen() {}

    static VoxelShape von(String id, Direction seite, Vec3i v) {
        return FERTIG.computeIfAbsent(id + seite.ordinal() + v.getX() + v.getY() + v.getZ(), k -> bauen(RASTER.computeIfAbsent(id, Formen::lesen), seite, v));
    }

    private static VoxelShape bauen(boolean[] r, Direction seite, Vec3i v) {
        if (r.length == 0) {
            return Shapes.block();
        }
        VoxelShape s = Shapes.empty();
        for (int y = 0; y < 4; y++) {
            for (int z = 0; z < 4; z++) {
                int von = -1;
                for (int x = 0; x <= 4; x++) {
                    boolean voll = x < 4 && r[gedreht(seite, (v.getX() + 1) * 4 + x, (v.getY() + 1) * 4 + y, (v.getZ() + 1) * 4 + z)];
                    if (voll && von < 0) {
                        von = x;
                    } else if (!voll && von >= 0) {
                        s = Shapes.joinUnoptimized(s, Shapes.box(von / 4.0, y / 4.0, z / 4.0, x / 4.0, (y + 1) / 4.0, (z + 1) / 4.0), BooleanOp.OR);
                        von = -1;
                    }
                }
            }
        }
        return s.optimize();
    }

    /** Von der Welt zurück ins Modell, in dem vorn Norden ist. */
    private static int gedreht(Direction seite, int x, int y, int z) {
        int mx = switch (seite) {
            case EAST -> z;
            case SOUTH -> N - 1 - x;
            case WEST -> N - 1 - z;
            default -> x;
        };
        int mz = switch (seite) {
            case EAST -> N - 1 - x;
            case SOUTH -> N - 1 - z;
            case WEST -> x;
            default -> z;
        };
        return (y * N + mz) * N + mx;
    }

    private static boolean[] lesen(String id) {
        try (var ein = Formen.class.getResourceAsStream("/assets/bunkerwerk/models/block/maschine/" + id + ".json")) {
            JsonObject o = ein == null ? new JsonObject() : JsonParser.parseReader(new InputStreamReader(ein, StandardCharsets.UTF_8)).getAsJsonObject();
            if (!o.has("elements")) {
                return new boolean[0];
            }
            boolean[] r = new boolean[N * N * N];
            for (JsonElement e : o.getAsJsonArray("elements")) {
                JsonArray a = e.getAsJsonObject().getAsJsonArray("from");
                JsonArray b = e.getAsJsonObject().getAsJsonArray("to");
                int[] von = new int[3];
                int[] bis = new int[3];
                for (int i = 0; i < 3; i++) {
                    // Eine Zelle zählt, wenn das Teil sie mindestens zur Hälfte füllt
                    von[i] = Math.clamp(Math.round((a.get(i).getAsFloat() + 16) / 4), 0, N);
                    bis[i] = Math.clamp(Math.round((b.get(i).getAsFloat() + 16) / 4), 0, N);
                }
                for (int y = von[1]; y < bis[1]; y++) {
                    for (int z = von[2]; z < bis[2]; z++) {
                        for (int x = von[0]; x < bis[0]; x++) {
                            r[(y * N + z) * N + x] = true;
                        }
                    }
                }
            }
            return r;
        } catch (Exception e) {
            throw new IllegalStateException("Kaputtes Modell der Anlage " + id, e);
        }
    }
}
