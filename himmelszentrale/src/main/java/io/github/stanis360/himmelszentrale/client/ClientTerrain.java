package io.github.stanis360.himmelszentrale.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.stanis360.himmelszentrale.Himmelszentrale;
import io.github.stanis360.himmelszentrale.logic.MapLayout;
import io.github.stanis360.himmelszentrale.net.TerrainPayload;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.MapColor;

/** Die Karte auf der Spielerseite: alle Stücke vom Server und je Bildschirm ein fertiges Bild daraus. */
public final class ClientTerrain {
    private static final long UNUSED_MILLIS = 20_000;
    /** So viele Bildpunkte hoch ist die Felskante unter der Insel. */
    private static final int CLIFF = 2;
    private static final int ROCK = 0xFF3E3744;
    private static final int NIGHT = 0xFF101B3A;

    private static final Map<ResourceKey<Level>, Map<Long, byte[]>> TILES = new HashMap<>();
    private static final Map<GlobalPos, Picture> PICTURES = new HashMap<>();
    private static int version;
    private static int nextName;

    private static final class Picture {
        final ResourceLocation name = Himmelszentrale.id("map/" + nextName++);
        MapLayout.Area area;
        int version = -1;
        long used;
    }

    private ClientTerrain() {}

    public static void receive(TerrainPayload payload) {
        Map<Long, byte[]> level = TILES.computeIfAbsent(payload.level(), k -> new HashMap<>());
        payload.tiles().forEach(tile -> level.put(tile.chunk(), tile.colors()));
        version++;
    }

    static void clear() {
        TILES.clear();
        PICTURES.values().forEach(picture -> Minecraft.getInstance().getTextureManager().release(picture.name));
        PICTURES.clear();
    }

    /** Das Bild für diesen Bildschirm. Neu gemalt wird es nur, wenn sich das Land oder der Ausschnitt geändert hat. */
    static ResourceLocation picture(Level level, BlockPos screen, MapLayout.Area area) {
        long now = Util.getMillis();
        PICTURES.values().removeIf(old -> {
            boolean unused = now - old.used > UNUSED_MILLIS;
            if (unused) {
                Minecraft.getInstance().getTextureManager().release(old.name);
            }
            return unused;
        });
        Picture picture = PICTURES.computeIfAbsent(GlobalPos.of(level.dimension(), screen.immutable()), k -> {
            Picture made = new Picture();
            made.used = now;
            return made;
        });
        picture.used = now;
        if (picture.version != version || !area.equals(picture.area)) {
            picture.version = version;
            picture.area = area;
            // Registrieren ersetzt das alte Bild und gibt es frei.
            Minecraft.getInstance().getTextureManager().register(picture.name, new DynamicTexture(paint(level.dimension(), area)));
        }
        return picture.name;
    }

    private static NativeImage paint(ResourceKey<Level> level, MapLayout.Area area) {
        Map<Long, byte[]> tiles = TILES.getOrDefault(level, Map.of());
        NativeImage image = new NativeImage(area.width(), area.depth(), true);
        for (int x = 0; x < area.width(); x++) {
            int sinceLand = CLIFF + 1;
            for (int z = -CLIFF; z < area.depth(); z++) {
                int color = color(tiles, area.x() + x, area.z() + z);
                sinceLand = color != 0 ? 0 : sinceLand + 1;
                if (z >= 0 && sinceLand <= CLIFF) {
                    // Etwas dunkler und kühler als am Tag, damit die Anlagen darauf leuchten.
                    int argb = color == 0 ? ROCK : Style.mix(color, NIGHT, 0.32f);
                    image.setPixelRGBA(x, z, swap(argb));
                }
            }
        }
        return image;
    }

    private static int color(Map<Long, byte[]> tiles, int x, int z) {
        byte[] tile = tiles.get(ChunkPos.asLong(x >> 4, z >> 4));
        int packed = tile == null ? 0 : tile[(z & 15) << 4 | x & 15];
        return packed == 0 ? 0 : swap(MapColor.getColorFromPackedId(packed));
    }

    /** Bilder im Speicher haben Rot und Blau vertauscht. */
    private static int swap(int color) {
        return color & 0xFF00FF00 | (color & 0xFF) << 16 | color >> 16 & 0xFF;
    }
}
