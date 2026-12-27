package io.github.stanis360.leviathan.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.stanis360.leviathan.Leviathan;
import io.github.stanis360.leviathan.body.Body;
import io.github.stanis360.leviathan.body.Mat;
import io.github.stanis360.leviathan.body.Part;
import io.github.stanis360.leviathan.body.Species;
import io.github.stanis360.leviathan.data.SpeciesOres;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/** Ein Leviathan als fertiges Netz auf der Grafikkarte, aus echten Blockmodellen. Jedes bewegliche Teil liegt einzeln vor. */
final class CreatureMesh implements AutoCloseable {
    /** So viele Zwischenstände gibt es beim Abernten. */
    private static final int STAGES = 12;
    private static final int CACHE_SIZE = 160;
    private static final ResourceLocation WHITE = Leviathan.id("textures/misc/white.png");

    private record Key(Species species, int lineage, int stage) {}

    private static final Map<Key, CreatureMesh> CACHE = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, CreatureMesh> eldest) {
            if (size() > CACHE_SIZE) {
                eldest.getValue().close();
                return true;
            }
            return false;
        }
    };
    /** Höchstens zwei neue Netze pro Bild, sonst ruckelt es, wenn viele auf einmal auftauchen. */
    private static int builtThisFrame;

    private final Body body;
    /** Zuerst nach Zeichenart, dann nach Teil. Fehlende Teile sind {@code null}. */
    private final Map<RenderType, VertexBuffer[]> layers = new LinkedHashMap<>();

    private CreatureMesh(Species species, int lineage, int stage, ClientLevel level) {
        body = species.body();
        build(species, SpeciesOres.client(lineage), stage, level);
    }

    static void nextFrame() {
        builtThisFrame = 0;
    }

    static void clear() {
        CACHE.values().forEach(CreatureMesh::close);
        CACHE.clear();
    }

    /** Liefert null, wenn in diesem Bild schon zu viele andere Netze gebaut wurden. */
    @Nullable
    static CreatureMesh get(Species species, int lineage, float load) {
        int stage = Math.clamp((int) Math.ceil(load * STAGES), 0, STAGES);
        Key key = new Key(species, lineage | species.bit(), stage);
        CreatureMesh mesh = CACHE.get(key);
        ClientLevel level = Minecraft.getInstance().level;
        if (mesh == null && level != null && builtThisFrame < 2) {
            builtThisFrame++;
            mesh = new CreatureMesh(species, key.lineage, stage, level);
            CACHE.put(key, mesh);
        }
        if (mesh == null) {
            // Bis das richtige Netz fertig ist, hilft ein benachbarter Stand.
            for (int near = 1; near <= 2 && mesh == null; near++) {
                mesh = CACHE.get(new Key(species, key.lineage, stage + near));
            }
        }
        return mesh;
    }

    // ---------------------------------------------------------------- Aufbau

    /** Tut so, als schwebte das Teil im Freien unter der Sonne. */
    private record Sample(Long2ObjectMap<BlockState> blocks, ClientLevel level, Biome biome) implements BlockAndTintGetter {
        @Override
        public float getShade(Direction direction, boolean shade) {
            return level.getShade(direction, shade);
        }

        @Override
        public LevelLightEngine getLightEngine() {
            return level.getLightEngine();
        }

        /** Ein wenig Eigenlicht, damit man sie auch nachts in der Tiefe erkennt. */
        @Override
        public int getBrightness(LightLayer layer, BlockPos pos) {
            return layer == LightLayer.SKY ? 15 : 5;
        }

        @Override
        public int getRawBrightness(BlockPos pos, int darkening) {
            return 15;
        }

        @Override
        public int getBlockTint(BlockPos pos, ColorResolver resolver) {
            return resolver.getColor(biome, pos.getX(), pos.getZ());
        }

        @Nullable
        @Override
        public BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return blocks.getOrDefault(pos.asLong(), Blocks.AIR.defaultBlockState());
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return getBlockState(pos).getFluidState();
        }

        @Override
        public int getHeight() {
            return level.getHeight();
        }

        @Override
        public int getMinBuildHeight() {
            return level.getMinBuildHeight();
        }
    }

    private static final class Layer {
        final ByteBufferBuilder bytes = new ByteBufferBuilder(1 << 14);
        final BufferBuilder builder = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
    }

    private void build(Species species, List<SpeciesOres.Ore> ores, int stage, ClientLevel level) {
        Biome biome = level.getBiome(Minecraft.getInstance().gameRenderer.getMainCamera().getBlockPosition()).value();
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        RandomSource random = RandomSource.create();
        PoseStack pose = new PoseStack();
        double total = ores.stream().mapToDouble(SpeciesOres.Ore::weight).sum();
        int visible = (int) Math.ceil(body.nodeCount * stage / (double) STAGES);
        for (int i = 0; i < body.parts.size(); i++) {
            Part part = body.parts.get(i);
            Long2ObjectOpenHashMap<BlockState> blocks = new Long2ObjectOpenHashMap<>();
            for (Map.Entry<Integer, Mat> voxel : part.voxels.entrySet()) {
                int p = voxel.getKey();
                blocks.put(BlockPos.asLong(Part.x(p), Part.y(p), Part.z(p)), Look.of(species, voxel.getValue(), p * 7 + (p >> 8) * 13));
            }
            for (Part.Node node : part.nodes) {
                if (node.order() < visible && !ores.isEmpty()) {
                    blocks.put(BlockPos.asLong(node.x(), node.y(), node.z()), ore(ores, total, node.order()));
                }
            }
            Sample sample = new Sample(blocks, level, biome);
            Map<RenderType, Layer> building = new LinkedHashMap<>();
            BlockPos.MutableBlockPos near = new BlockPos.MutableBlockPos();
            for (Long2ObjectMap.Entry<BlockState> entry : blocks.long2ObjectEntrySet()) {
                BlockPos pos = BlockPos.of(entry.getLongKey());
                BlockState state = entry.getValue();
                if (state.getRenderShape() != RenderShape.MODEL || hidden(sample, pos, near)) {
                    continue;
                }
                BakedModel model = dispatcher.getBlockModel(state);
                random.setSeed(state.getSeed(pos));
                pose.pushPose();
                pose.translate(pos.getX() - 0.5, pos.getY() - 0.5, pos.getZ() - 0.5);
                for (RenderType type : model.getRenderTypes(state, random, ModelData.EMPTY)) {
                    random.setSeed(state.getSeed(pos));
                    dispatcher.renderBatched(state, pos, sample, pose, building.computeIfAbsent(type, t -> new Layer()).builder, true, random, ModelData.EMPTY, type);
                }
                pose.popPose();
            }
            int index = i;
            building.forEach((type, layer) -> {
                MeshData data = layer.builder.build();
                if (data != null) {
                    VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
                    buffer.bind();
                    buffer.upload(data);
                    layers.computeIfAbsent(type, t -> new VertexBuffer[body.parts.size()])[index] = buffer;
                }
                layer.bytes.close();
            });
        }
        VertexBuffer.unbind();
    }

    /** Verteilt die Erze gleichmäßig nach ihrem Gewicht, bei jedem Tier derselben Art gleich. */
    private static BlockState ore(List<SpeciesOres.Ore> ores, double total, int order) {
        double roll = (order * 0.6180339887 + 0.31) % 1 * total;
        for (SpeciesOres.Ore ore : ores) {
            roll -= ore.weight();
            if (roll < 0) {
                return ore.block().defaultBlockState();
            }
        }
        return ores.getLast().block().defaultBlockState();
    }

    private static boolean hidden(Sample sample, BlockPos pos, BlockPos.MutableBlockPos near) {
        for (Direction side : Direction.values()) {
            if (!sample.getBlockState(near.setWithOffset(pos, side)).canOcclude()) {
                return false;
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- Zeichnen

    /** Zeichnet sofort. Der Ursprung ist die Körpermitte, ein Würfel ist eine Einheit groß. */
    void draw(PoseStack pose, float swim, boolean bright) {
        Matrix4f base = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose.last().pose());
        Matrix4f[] moves = Motion.of(body, swim);
        Matrix4f matrix = new Matrix4f();
        layers.forEach((type, buffers) -> {
            type.setupRenderState();
            if (bright) {
                // Im Menü soll es auch nachts hell sein.
                RenderSystem.setShaderTexture(2, WHITE);
            }
            for (int i = 0; i < buffers.length; i++) {
                if (buffers[i] != null) {
                    buffers[i].bind();
                    buffers[i].drawWithShader(base.mul(moves[i], matrix), RenderSystem.getProjectionMatrix(), Objects.requireNonNull(RenderSystem.getShader()));
                }
            }
            type.clearRenderState();
        });
        VertexBuffer.unbind();
    }

    @Override
    public void close() {
        for (VertexBuffer[] buffers : layers.values()) {
            for (VertexBuffer buffer : buffers) {
                if (buffer != null) {
                    buffer.close();
                }
            }
        }
        layers.clear();
    }
}
