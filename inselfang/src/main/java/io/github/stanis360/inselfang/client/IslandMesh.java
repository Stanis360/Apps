package io.github.stanis360.inselfang.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.stanis360.inselfang.Inselfang;
import io.github.stanis360.inselfang.island.Island;
import io.github.stanis360.inselfang.island.IslandTemplate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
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

/** Eine ganze Insel als fertiges Netz auf der Grafikkarte, mit denselben Blockmodellen wie in der Welt. */
final class IslandMesh implements AutoCloseable {
    private record Key(Island island, Direction front) {}

    private static final int CACHE_SIZE = 64;
    private static final ResourceLocation WHITE = Inselfang.id("textures/misc/white.png");
    private static final Map<Key, IslandMesh> CACHE = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, IslandMesh> eldest) {
            if (size() > CACHE_SIZE) {
                eldest.getValue().close();
                return true;
            }
            return false;
        }
    };
    /** Höchstens ein neues Netz pro Bild, sonst ruckelt es, wenn viele Inseln auf einmal auftauchen. */
    private static long lastBuildFrame = -1;
    private static long frame;

    private final Map<RenderType, VertexBuffer> layers = new LinkedHashMap<>();
    final IslandTemplate template;

    private IslandMesh(IslandTemplate template, ClientLevel level) {
        this.template = template;
        build(new Sample(template, level, level.getBiome(Minecraft.getInstance().gameRenderer.getMainCamera().getBlockPosition()).value()));
    }

    static void nextFrame() {
        frame++;
    }

    static void clear() {
        CACHE.values().forEach(IslandMesh::close);
        CACHE.clear();
    }

    /** Liefert null, wenn in diesem Bild schon ein anderes Netz gebaut wurde. */
    @Nullable
    static IslandMesh get(Island island, Direction front) {
        Key key = new Key(new Island(island.kind(), island.size(), io.github.stanis360.inselfang.logic.Rarity.COMMON, island.seed()), front);
        IslandMesh mesh = CACHE.get(key);
        ClientLevel level = Minecraft.getInstance().level;
        if (mesh == null && level != null && lastBuildFrame != frame) {
            lastBuildFrame = frame;
            mesh = new IslandMesh(IslandTemplate.of(island, island.heartSlot(), front), level);
            CACHE.put(key, mesh);
        }
        return mesh;
    }

    // ---------------------------------------------------------------- Aufbau

    /** Tut so, als stünde die Insel im Freien unter der Sonne. */
    private record Sample(IslandTemplate template, ClientLevel level, Biome biome) implements BlockAndTintGetter {
        @Override
        public float getShade(Direction direction, boolean shade) {
            return level.getShade(direction, shade);
        }

        @Override
        public LevelLightEngine getLightEngine() {
            return level.getLightEngine();
        }

        @Override
        public int getBrightness(LightLayer layer, BlockPos pos) {
            return layer == LightLayer.SKY ? 15 : 0;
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
            return template.blocks.getOrDefault(pos.asLong(), Blocks.AIR.defaultBlockState());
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

    /** Flüssigkeiten zeichnen sich nur innerhalb eines 16er-Würfels, das gleicht diese Hülle aus. */
    private record Shifted(VertexConsumer out, float x, float y, float z) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float vx, float vy, float vz) {
            out.addVertex(vx + x, vy + y, vz + z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            out.setColor(r, g, b, a);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            out.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            out.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            out.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            out.setNormal(x, y, z);
            return this;
        }
    }

    private static final class Layer {
        final ByteBufferBuilder bytes = new ByteBufferBuilder(1 << 16);
        final BufferBuilder builder = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
    }

    private void build(Sample sample) {
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        Map<RenderType, Layer> building = new LinkedHashMap<>();
        RandomSource random = RandomSource.create();
        PoseStack pose = new PoseStack();
        BlockPos.MutableBlockPos near = new BlockPos.MutableBlockPos();
        for (IslandTemplate.Cell cell : template.buildOrder()) {
            BlockPos pos = cell.pos();
            BlockState state = cell.state();
            if (hidden(sample, pos, near)) {
                continue;
            }
            FluidState fluid = state.getFluidState();
            if (!fluid.isEmpty()) {
                Layer layer = building.computeIfAbsent(ItemBlockRenderTypes.getRenderLayer(fluid), t -> new Layer());
                dispatcher.renderLiquid(pos, sample, new Shifted(layer.builder, pos.getX() - (pos.getX() & 15), pos.getY() - (pos.getY() & 15), pos.getZ() - (pos.getZ() & 15)), state, fluid);
            }
            if (state.getRenderShape() == RenderShape.MODEL) {
                BakedModel model = dispatcher.getBlockModel(state);
                random.setSeed(state.getSeed(pos));
                pose.pushPose();
                pose.translate(pos.getX(), pos.getY(), pos.getZ());
                for (RenderType type : model.getRenderTypes(state, random, ModelData.EMPTY)) {
                    Layer layer = building.computeIfAbsent(type, t -> new Layer());
                    random.setSeed(state.getSeed(pos));
                    dispatcher.renderBatched(state, pos, sample, pose, layer.builder, true, random, ModelData.EMPTY, type);
                }
                pose.popPose();
            }
        }
        List<RenderType> order = new ArrayList<>(building.keySet());
        order.sort(java.util.Comparator.comparing(t -> t == RenderType.translucent()));
        for (RenderType type : order) {
            Layer layer = building.get(type);
            MeshData data = layer.builder.build();
            if (data != null) {
                VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
                buffer.bind();
                buffer.upload(data);
                layers.put(type, buffer);
            }
            layer.bytes.close();
        }
        VertexBuffer.unbind();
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

    /** Zeichnet sofort. Der Ursprung ist die Mitte des mittleren Rasenblocks. */
    void draw(PoseStack pose, boolean bright) {
        Matrix4f matrix = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose.last().pose()).translate(-0.5f, -0.5f, -0.5f);
        layers.forEach((type, buffer) -> {
            type.setupRenderState();
            if (bright) {
                // Im Menü soll es auch nachts hell sein.
                RenderSystem.setShaderTexture(2, WHITE);
            }
            buffer.bind();
            buffer.drawWithShader(matrix, RenderSystem.getProjectionMatrix(), Objects.requireNonNull(RenderSystem.getShader()));
            type.clearRenderState();
        });
        VertexBuffer.unbind();
    }

    @Override
    public void close() {
        layers.values().forEach(VertexBuffer::close);
        layers.clear();
    }
}
