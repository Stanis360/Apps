package io.github.stanis360.spiegelinsel.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.stanis360.spiegelinsel.MirrorConfig;
import io.github.stanis360.spiegelinsel.block.MirrorBlockEntity;
import io.github.stanis360.spiegelinsel.logic.MirrorMath;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * Das Spiegelbild der echten Insel. Es besteht aus Würfeln von 16 Blöcken, die nur neu gebaut werden,
 * wenn sich oben etwas geändert hat.
 */
final class MirrorImage {
    private static final int BELOW = 32;
    private static final int ABOVE = 64;
    /** So viele volle Würfel vergleicht ein Bild pro Tick mit der echten Welt. */
    private static final int CHECKS_PER_TICK = 5;
    private static final long BUILD_NANOS = 3_000_000;
    /** So schnell wächst das Bild aus der Spiegelfläche, in Blöcken pro Tick. */
    private static final float REVEAL_SPEED = 0.9f;
    private static final float FULLY_REVEALED = 220;

    private record Part(@Nullable VertexBuffer buffer, int hash) {}

    private final MirrorBlockEntity mirror;
    private final Map<SectionPos, Part> parts = new HashMap<>();
    private final Set<SectionPos> dirty = new LinkedHashSet<>();
    private int radius;
    private int cursor;
    private int plane = MirrorBlockEntity.NO_PLANE;
    private float reveal;
    private float lastReveal;
    long lastUsed;

    MirrorImage(MirrorBlockEntity mirror) {
        this.mirror = mirror;
    }

    // ---------------------------------------------------------------- Änderungen suchen

    void tick() {
        Level level = mirror.getLevel();
        if (level == null || mirror.plane() == MirrorBlockEntity.NO_PLANE) {
            return;
        }
        int wanted = Math.min(MirrorMath.radius(mirror.tier()), MirrorConfig.MAX_RADIUS.get());
        if (wanted != radius) {
            radius = wanted;
            cursor = 0;
            dirty.addAll(parts.keySet());
        }
        if (plane == MirrorBlockEntity.NO_PLANE) {
            reveal = 0;
        }
        plane = mirror.plane();
        lastReveal = reveal;
        reveal = Math.min(FULLY_REVEALED, reveal + REVEAL_SPEED);
        check(level);
    }

    private void check(Level level) {
        BlockPos core = mirror.getBlockPos();
        SectionPos from = SectionPos.of(core.offset(-radius, -BELOW, -radius));
        SectionPos to = SectionPos.of(core.offset(radius, ABOVE, radius));
        int width = to.x() - from.x() + 1;
        int height = to.y() - from.y() + 1;
        int total = width * height * (to.z() - from.z() + 1);
        int checked = 0;
        for (int i = 0; i < total && checked < CHECKS_PER_TICK; i++) {
            cursor = (cursor + 1) % total;
            SectionPos pos = SectionPos.of(from.x() + cursor % width, from.y() + cursor / width % height, from.z() + cursor / width / height);
            LevelChunkSection section = section(level, pos);
            Part old = parts.get(pos);
            if (section == null || section.hasOnlyAir()) {
                if (old != null) {
                    dirty.add(pos);
                }
                continue;
            }
            checked++;
            if (old == null || old.hash != hash(section, pos, core)) {
                dirty.add(pos);
                // An den Grenzen verdecken sich Nachbarn gegenseitig.
                for (Direction side : Direction.values()) {
                    SectionPos next = SectionPos.of(pos.x() + side.getStepX(), pos.y() + side.getStepY(), pos.z() + side.getStepZ());
                    if (parts.containsKey(next)) {
                        dirty.add(next);
                    }
                }
            }
        }
    }

    @Nullable
    private static LevelChunkSection section(Level level, SectionPos pos) {
        if (pos.y() < level.getMinSection() || pos.y() >= level.getMaxSection()) {
            return null;
        }
        LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x(), pos.z());
        return chunk == null ? null : chunk.getSection(level.getSectionIndexFromSectionY(pos.y()));
    }

    private boolean inside(BlockPos core, int x, int z) {
        int dx = x - core.getX();
        int dz = z - core.getZ();
        return dx * dx + dz * dz <= (radius + 0.5) * (radius + 0.5);
    }

    private int hash(LevelChunkSection section, SectionPos pos, BlockPos core) {
        int hash = radius;
        for (int i = 0; i < 4096; i++) {
            if (inside(core, pos.minBlockX() + (i & 15), pos.minBlockZ() + (i >> 4 & 15))) {
                hash = hash * 31 + System.identityHashCode(section.getBlockState(i & 15, i >> 8, i >> 4 & 15));
            }
        }
        return hash;
    }

    // ---------------------------------------------------------------- Bauen

    private void build(Level level) {
        long end = System.nanoTime() + BUILD_NANOS;
        Iterator<SectionPos> next = dirty.iterator();
        while (next.hasNext() && System.nanoTime() < end) {
            SectionPos pos = next.next();
            next.remove();
            Part old = parts.remove(pos);
            if (old != null && old.buffer != null) {
                old.buffer.close();
            }
            LevelChunkSection section = section(level, pos);
            if (section != null && !section.hasOnlyAir()) {
                parts.put(pos, new Part(mesh(level, section, pos), hash(section, pos, mirror.getBlockPos())));
            }
        }
    }

    @Nullable
    private VertexBuffer mesh(Level level, LevelChunkSection section, SectionPos origin) {
        try (ByteBufferBuilder memory = new ByteBufferBuilder(262144)) {
            BufferBuilder builder = new BufferBuilder(memory, VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
            FlippingConsumer out = new FlippingConsumer(builder, 16);
            BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
            RandomSource random = RandomSource.create();
            PoseStack pose = new PoseStack();
            for (int i = 0; i < 4096; i++) {
                BlockState state = section.getBlockState(i & 15, i >> 8, i >> 4 & 15);
                BlockPos pos = origin.origin().offset(i & 15, i >> 8, i >> 4 & 15);
                if (state.isAir() || !inside(mirror.getBlockPos(), pos.getX(), pos.getZ())) {
                    continue;
                }
                FluidState fluid = state.getFluidState();
                if (!fluid.isEmpty()) {
                    blocks.renderLiquid(pos, level, out, state, fluid);
                }
                pose.pushPose();
                pose.translate(i & 15, i >> 8, i >> 4 & 15);
                if (state.getRenderShape() == RenderShape.MODEL) {
                    BakedModel model = blocks.getBlockModel(state);
                    ModelData data = model.getModelData(level, pos, state, level.getModelData(pos));
                    random.setSeed(state.getSeed(pos));
                    for (RenderType type : model.getRenderTypes(state, random, data)) {
                        random.setSeed(state.getSeed(pos));
                        blocks.renderBatched(state, pos, level, pose, out, true, random, data, type);
                    }
                } else if (state.getRenderShape() == RenderShape.ENTITYBLOCK_ANIMATED) {
                    box(level, state, pos, pose.last(), out, blocks.getBlockModel(state).getParticleIcon(ModelData.EMPTY));
                }
                pose.popPose();
            }
            out.flush();
            MeshData data = builder.build();
            if (data == null) {
                return null;
            }
            VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
            buffer.bind();
            buffer.upload(data);
            VertexBuffer.unbind();
            return buffer;
        }
    }

    /** Kisten und andere bewegliche Blöcke haben kein festes Modell. Im Spiegel reicht ein Kasten in ihrer Form. */
    private static void box(Level level, BlockState state, BlockPos pos, PoseStack.Pose pose, FlippingConsumer out, TextureAtlasSprite sprite) {
        VoxelShape shape = state.getShape(level, pos);
        if (shape.isEmpty()) {
            return;
        }
        AABB b = shape.bounds();
        int light = LevelRenderer.getLightColor(level, pos);
        for (Direction side : Direction.values()) {
            float shade = level.getShade(side, true);
            int tone = 0xFF000000 | (int) (255 * shade) * 0x010101;
            for (int corner = 0; corner < 4; corner++) {
                float[] c = corner(b, side, corner);
                boolean flat = side.getAxis() == Direction.Axis.Y;
                float u = side.getAxis() == Direction.Axis.X ? c[2] : c[0];
                float v = flat ? c[2] : 1 - c[1];
                out.addVertex(pose, c[0], c[1], c[2]).setColor(tone).setUv(sprite.getU(u), sprite.getV(v)).setLight(light)
                        .setNormal(side.getStepX(), side.getStepY(), side.getStepZ());
            }
        }
    }

    private static float[] corner(AABB b, Direction side, int corner) {
        boolean first = corner == 1 || corner == 2;
        boolean second = corner >= 2;
        float x0 = (float) b.minX;
        float x1 = (float) b.maxX;
        float y0 = (float) b.minY;
        float y1 = (float) b.maxY;
        float z0 = (float) b.minZ;
        float z1 = (float) b.maxZ;
        return switch (side) {
            case UP -> new float[] {second ? x1 : x0, y1, first ? z1 : z0};
            case DOWN -> new float[] {first ? x1 : x0, y0, second ? z1 : z0};
            case NORTH -> new float[] {second ? x1 : x0, first ? y1 : y0, z0};
            case SOUTH -> new float[] {first ? x1 : x0, second ? y1 : y0, z1};
            case WEST -> new float[] {x0, second ? y1 : y0, first ? z1 : z0};
            case EAST -> new float[] {x1, first ? y1 : y0, second ? z1 : z0};
        };
    }

    // ---------------------------------------------------------------- Zeichnen

    float reveal(float partialTick) {
        return lastReveal + (reveal - lastReveal) * partialTick;
    }

    /** @param pose Ursprung am Kern */
    void draw(PoseStack pose, float partialTick, float time) {
        Level level = mirror.getLevel();
        ShaderInstance shader = MirrorShader.island();
        if (level == null || shader == null || plane == MirrorBlockEntity.NO_PLANE) {
            return;
        }
        build(level);
        BlockPos core = mirror.getBlockPos();
        MirrorShader.ISLAND.setupRenderState();
        shader.safeGetUniform("Reveal").set(reveal(partialTick));
        shader.safeGetUniform("Time").set(time);
        Matrix4f view = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose.last().pose());
        for (Map.Entry<SectionPos, Part> entry : parts.entrySet()) {
            VertexBuffer buffer = entry.getValue().buffer;
            if (buffer == null) {
                continue;
            }
            SectionPos pos = entry.getKey();
            // Der Würfel ist in sich schon gespiegelt, seine alte Oberkante liegt jetzt unten.
            float bottom = 2f * plane - pos.minBlockY() - 16;
            shader.safeGetUniform("PlaneY").set(plane - bottom);
            Matrix4f place = new Matrix4f(view).translate(pos.minBlockX() - core.getX(), bottom - core.getY(), pos.minBlockZ() - core.getZ());
            buffer.bind();
            buffer.drawWithShader(place, RenderSystem.getProjectionMatrix(), shader);
        }
        VertexBuffer.unbind();
        MirrorShader.ISLAND.clearRenderState();
    }

    void close() {
        parts.values().forEach(part -> {
            if (part.buffer != null) {
                part.buffer.close();
            }
        });
        parts.clear();
    }
}
