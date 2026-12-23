package io.github.stanis360.zeitriss.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

/** Eine Landschaft der Vergangenheit als fertiges Netz auf der Grafikkarte, gezeichnet mit den normalen Blockmodellen. */
final class PastMesh implements AutoCloseable {
    /** Gleicher Aufbau wie bei normalen Blöcken, aber ein eigenes Format. Das von Minecraft bauen Shaderpakete heimlich um. */
    static final VertexFormat FORMAT = VertexFormat.builder().add("Position", VertexFormatElement.POSITION).add("Color", VertexFormatElement.COLOR)
            .add("UV0", VertexFormatElement.UV0).add("UV2", VertexFormatElement.UV2).add("Normal", VertexFormatElement.NORMAL).padding(1).build();

    private static final Map<String, PastMesh> CACHE = new HashMap<>();

    final PastScene.Mood mood;
    @Nullable
    VertexBuffer solid;
    @Nullable
    VertexBuffer translucent;

    static PastMesh get(String name, ClientLevel level) {
        return CACHE.computeIfAbsent(name, n -> new PastMesh(new PastScene(n), level));
    }

    /** Neue Texturen liegen an anderen Stellen, darum alles neu bauen. */
    static void clear() {
        CACHE.values().forEach(PastMesh::close);
        CACHE.clear();
    }

    private PastMesh(PastScene scene, ClientLevel level) {
        mood = scene.mood;
        build(scene, new Sample(scene, light(scene), level, level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.FOREST)));
    }

    /** Breitet das Licht leuchtender Blöcke aus, damit Lava und Kristalle ihre Umgebung anstrahlen. */
    private static Long2IntOpenHashMap light(PastScene scene) {
        Long2IntOpenHashMap light = new Long2IntOpenHashMap();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        scene.blocks.forEach((pos, state) -> {
            @SuppressWarnings("deprecation")
            int emitted = state.getLightEmission();
            if (emitted > 1) {
                light.put((long) pos, emitted);
                queue.enqueue((long) pos);
            }
        });
        while (!queue.isEmpty()) {
            long pos = queue.dequeueLong();
            int next = light.get(pos) - 1;
            for (Direction side : Direction.values()) {
                long near = BlockPos.offset(pos, side);
                BlockState state = scene.blocks.get(near);
                if (next > 0 && light.get(near) < next && (state == null || !state.canOcclude())) {
                    light.put(near, next);
                    queue.enqueue(near);
                }
            }
        }
        return light;
    }

    private record Sample(PastScene scene, Long2IntOpenHashMap light, ClientLevel level, Biome biome) implements BlockAndTintGetter {
        @Override
        public float getShade(Direction direction, boolean shade) {
            return !shade ? 1 : switch (direction) {
                case DOWN -> 0.5f;
                case UP -> 1;
                case NORTH, SOUTH -> 0.8f;
                default -> 0.64f;
            };
        }

        @Override
        public LevelLightEngine getLightEngine() {
            return level.getLightEngine();
        }

        @Override
        public int getBrightness(LightLayer layer, BlockPos pos) {
            return layer == LightLayer.SKY ? 15 : light.get(pos.asLong());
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
            return scene.blocks.getOrDefault(pos.asLong(), Blocks.AIR.defaultBlockState());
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
        public VertexConsumer setNormal(float nx, float ny, float nz) {
            out.setNormal(nx, ny, nz);
            return this;
        }
    }

    private void build(PastScene scene, Sample sample) {
        try (ByteBufferBuilder solidBytes = new ByteBufferBuilder(1 << 21); ByteBufferBuilder clearBytes = new ByteBufferBuilder(1 << 18)) {
            BufferBuilder solidOut = new BufferBuilder(solidBytes, VertexFormat.Mode.QUADS, FORMAT);
            BufferBuilder clearOut = new BufferBuilder(clearBytes, VertexFormat.Mode.QUADS, FORMAT);
            BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
            RandomSource random = RandomSource.create();
            PoseStack pose = new PoseStack();
            scene.blocks.forEach((packed, state) -> {
                BlockPos pos = BlockPos.of(packed);
                if (state.getBlock() instanceof LiquidBlock) {
                    VertexConsumer out = state.is(Blocks.LAVA) ? solidOut : clearOut;
                    dispatcher.renderLiquid(pos, sample, new Shifted(out, pos.getX() - (pos.getX() & 15), pos.getY() - (pos.getY() & 15), pos.getZ() - (pos.getZ() & 15)),
                            state, state.getFluidState());
                }
                if (state.getRenderShape() != RenderShape.MODEL) {
                    return;
                }
                BakedModel model = dispatcher.getBlockModel(state);
                pose.pushPose();
                pose.translate(pos.getX(), pos.getY(), pos.getZ());
                random.setSeed(state.getSeed(pos));
                for (RenderType type : model.getRenderTypes(state, random, ModelData.EMPTY)) {
                    random.setSeed(state.getSeed(pos));
                    dispatcher.renderBatched(state, pos, sample, pose, type == RenderType.translucent() ? clearOut : solidOut, true, random, ModelData.EMPTY, type);
                }
                pose.popPose();
            });
            solid = upload(solidOut.build());
            translucent = upload(clearOut.build());
        }
        VertexBuffer.unbind();
    }

    @Nullable
    private static VertexBuffer upload(@Nullable MeshData data) {
        if (data == null) {
            return null;
        }
        VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
        buffer.bind();
        buffer.upload(data);
        return buffer;
    }

    @Override
    public void close() {
        if (solid != null) {
            solid.close();
        }
        if (translucent != null) {
            translucent.close();
        }
    }
}
