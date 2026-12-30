package io.github.stanis360.stahlhimmel.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.Stahlhimmel;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/** Die beweglichen Teile aller Maschinen aus shapes.json. Die Datei schreibt tools/modelle/export.cjs. */
final class Shapes3D implements ResourceManagerReloadListener {
    static final Shapes3D INSTANCE = new Shapes3D();
    private final Map<Kind, Shape> shapes = new EnumMap<>(Kind.class);

    /** Ein Viereck: zwölf Koordinaten, die Richtung seiner Fläche, Farbe und ob es leuchtet. */
    record Quad(float[] at, float nx, float ny, float nz) {}

    static final class Group {
        final ResourceLocation texture;
        final int color;
        final boolean glows;
        final List<Quad> quads = new ArrayList<>();
        @Nullable
        private TextureAtlasSprite sprite;

        Group(String key) {
            String[] parts = key.split("\\|");
            texture = ResourceLocation.parse(parts[0]);
            color = 0xFF000000 | Integer.parseInt(parts[1].substring(1), 16);
            glows = parts[2].equals("1");
        }

        TextureAtlasSprite sprite() {
            if (sprite == null) {
                sprite = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(texture);
            }
            return sprite;
        }
    }

    record Part(String mode, Vector3f pivot, Vector3f axis, float speed, float amount, float phase, float tilt, int slot, List<Group> groups) {}

    /** in und out: wo Items zu sehen sind, als x, y, z und Größe. belt: halbe Länge, Höhe und Größe auf dem Band. */
    record Shape(float height, @Nullable float[] in, @Nullable float[] out, @Nullable float[] belt, List<Part> parts) {}

    @Nullable
    Shape of(Kind kind) {
        return shapes.get(kind);
    }

    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        shapes.clear();
        try (Reader in = manager.openAsReader(Stahlhimmel.id("shapes.json"))) {
            JsonObject all = JsonParser.parseReader(in).getAsJsonObject();
            for (Kind kind : Kind.values()) {
                JsonObject o = all.getAsJsonObject(kind.id());
                List<Part> parts = new ArrayList<>();
                for (JsonElement e : o.getAsJsonArray("parts")) {
                    parts.add(part(e.getAsJsonObject()));
                }
                shapes.put(kind, new Shape(o.get("height").getAsFloat(), floats(o.get("in")), floats(o.get("out")), floats(o.get("belt")), parts));
            }
        } catch (IOException e) {
            throw new IllegalStateException("shapes.json fehlt", e);
        }
    }

    private static Part part(JsonObject o) {
        List<Group> groups = new ArrayList<>();
        for (var entry : o.getAsJsonObject("quads").entrySet()) {
            Group group = new Group(entry.getKey());
            float[] all = floats(entry.getValue());
            for (int i = 0; i < all.length; i += 12) {
                float[] at = new float[12];
                for (int k = 0; k < 12; k++) {
                    at[k] = all[i + k] / 2000;
                }
                Vector3f normal = new Vector3f(at[3] - at[0], at[4] - at[1], at[5] - at[2]).cross(at[9] - at[0], at[10] - at[1], at[11] - at[2]);
                if (normal.lengthSquared() > 0) {
                    normal.normalize();
                }
                group.quads.add(new Quad(at, normal.x, normal.y, normal.z));
            }
            groups.add(group);
        }
        return new Part(o.get("mode").getAsString(), vector(o.get("pivot")), vector(o.get("axis")), number(o, "speed"), number(o, "amount"), number(o, "phase"), number(o, "tilt"),
                (int) number(o, "slot"), groups);
    }

    private static float number(JsonObject o, String name) {
        return o.has(name) && o.get(name).isJsonPrimitive() ? o.get(name).getAsFloat() : 0;
    }

    private static Vector3f vector(JsonElement e) {
        float[] v = floats(e);
        return new Vector3f(v[0], v[1], v[2]);
    }

    @Nullable
    private static float[] floats(@Nullable JsonElement e) {
        if (e == null || !e.isJsonArray()) {
            return null;
        }
        JsonArray array = e.getAsJsonArray();
        float[] out = new float[array.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = array.get(i).getAsFloat();
        }
        return out;
    }
}
