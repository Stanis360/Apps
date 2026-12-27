package io.github.stanis360.himmelszentrale.hub;

import io.github.stanis360.himmelszentrale.logic.MapLayout;
import io.github.stanis360.himmelszentrale.net.TerrainPayload;
import io.github.stanis360.himmelszentrale.screen.ScreenBlockEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Das Land rund um die großen Bildschirme, von oben gesehen und Chunk für Chunk gemalt. Gemalt wird nur, solange jemand
 * davor steht, und verschickt wird nur, was sich geändert hat.
 */
final class Terrain {
    /** So viele Chunks weit reicht die Karte in jede Richtung. */
    private static final int REACH = MapLayout.REACH >> 4;
    private static final int CHUNKS_PER_TICK = 3;
    private static final int TILES_PER_SECOND = 96;
    /** Durch so viele durchsichtige Blöcke schaut die Karte hindurch, zum Beispiel durch Glasdächer. */
    private static final int LOOK_THROUGH = 48;

    private record Place(ResourceKey<Level> level, long chunk) {}

    private static final class Tile {
        byte[] colors = new byte[TerrainPayload.SIZE];
        /** Zählt hoch, wenn sich etwas ändert. 0 heißt, hier war noch nie etwas zu sehen. */
        int version;
    }

    private final MinecraftServer server;
    private final Map<Place, Tile> tiles = new HashMap<>();
    private final Map<UUID, Map<Place, Integer>> sent = new HashMap<>();
    private final Queue<Place> queue = new ArrayDeque<>();

    Terrain(MinecraftServer server) {
        this.server = server;
    }

    void forget(ServerPlayer player) {
        sent.remove(player.getUUID());
    }

    /** Malt ein paar Chunks weiter, damit nie alles auf einmal kommt. */
    void tick() {
        for (int i = 0; i < CHUNKS_PER_TICK && !queue.isEmpty(); i++) {
            Place place = queue.remove();
            ServerLevel level = server.getLevel(place.level);
            LevelChunk chunk = level == null ? null : level.getChunkSource().getChunkNow(ChunkPos.getX(place.chunk), ChunkPos.getZ(place.chunk));
            if (chunk == null) {
                // Was gerade nicht geladen ist, bleibt so stehen, wie es zuletzt aussah.
                continue;
            }
            byte[] colors = paint(level, chunk);
            Tile tile = tiles.computeIfAbsent(place, k -> new Tile());
            if (!Arrays.equals(tile.colors, colors)) {
                tile.colors = colors;
                tile.version++;
            }
        }
    }

    /** Einmal pro Sekunde: schickt jedem, was ihm noch fehlt, und reiht die nächsten Chunks ein. */
    void publish(Collection<ScreenBlockEntity> screens) {
        sent.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        Set<Place> wanted = new LinkedHashSet<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Set<Place> seen = new LinkedHashSet<>();
            for (ScreenBlockEntity screen : screens) {
                if (MapLayout.isLarge(screen.width(), screen.height()) && Hub.sees(player, screen)) {
                    around(screen, seen);
                }
            }
            if (!seen.isEmpty()) {
                send(player, seen);
                wanted.addAll(seen);
            }
        }
        if (queue.isEmpty()) {
            queue.addAll(wanted);
        }
    }

    private static void around(ScreenBlockEntity screen, Set<Place> places) {
        ChunkPos center = new ChunkPos(screen.getBlockPos());
        ChunkPos.rangeClosed(center, REACH).forEach(chunk -> places.add(new Place(screen.getLevel().dimension(), chunk.toLong())));
    }

    private void send(ServerPlayer player, Set<Place> places) {
        Map<Place, Integer> has = sent.computeIfAbsent(player.getUUID(), k -> new HashMap<>());
        List<TerrainPayload.Tile> fresh = new ArrayList<>();
        for (Place place : places) {
            Tile tile = tiles.get(place);
            if (tile != null && tile.version != has.getOrDefault(place, 0) && place.level == player.level().dimension()) {
                has.put(place, tile.version);
                fresh.add(new TerrainPayload.Tile(place.chunk, tile.colors));
                if (fresh.size() >= TILES_PER_SECOND) {
                    break;
                }
            }
        }
        if (!fresh.isEmpty()) {
            PacketDistributor.sendToPlayer(player, new TerrainPayload(player.level().dimension(), fresh));
        }
    }

    /** Wie auf einer Landkarte: die Farbe vom obersten Block, heller am Nordhang und dunkler dahinter. */
    private static byte[] paint(ServerLevel level, LevelChunk chunk) {
        byte[] colors = new byte[TerrainPayload.SIZE];
        LevelChunk north = level.getChunkSource().getChunkNow(chunk.getPos().x, chunk.getPos().z - 1);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int bottom = level.getMinBuildHeight();
        for (int x = 0; x < 16; x++) {
            int before = north == null ? bottom : north.getHeight(Heightmap.Types.WORLD_SURFACE, x, 15);
            for (int z = 0; z < 16; z++) {
                int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                MapColor color = MapColor.NONE;
                int stop = Math.max(bottom, top - LOOK_THROUGH);
                for (int y = top; y >= stop && color == MapColor.NONE; y--) {
                    pos.set(chunk.getPos().getMinBlockX() + x, y, chunk.getPos().getMinBlockZ() + z);
                    color = chunk.getBlockState(pos).getMapColor(level, pos);
                }
                if (color != MapColor.NONE) {
                    MapColor.Brightness light = before < bottom || top == before ? MapColor.Brightness.NORMAL
                            : top > before ? MapColor.Brightness.HIGH : MapColor.Brightness.LOW;
                    colors[z << 4 | x] = color.getPackedId(light);
                }
                before = top;
            }
        }
        return colors;
    }
}
