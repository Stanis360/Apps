package io.github.stanis360.spiegelinsel.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/** Färbt gespiegelte Wesen in kühles Violett. */
record TintingBuffers(MultiBufferSource buffers) implements MultiBufferSource {
    private static final float RED = 0.66f;
    private static final float GREEN = 0.74f;

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return new Tinted(buffers.getBuffer(type));
    }

    private record Tinted(VertexConsumer target) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            target.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            target.setColor((int) (red * RED), (int) (green * GREEN), blue, alpha);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            target.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            target.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            target.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            target.setNormal(x, y, z);
            return this;
        }
    }
}
