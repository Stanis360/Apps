package io.github.stanis360.himmelsherz.client;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.himmelsherz.Himmelsherz;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.SequencedMap;
import java.util.function.BiConsumer;
import net.minecraft.Util;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Zeichnet Licht und Dunst erst nach den Wolken. Beide schreiben keine Tiefe, deshalb würden Wolken sonst über den
 * Stern gemalt, auch wenn sie weit dahinter liegen. Feste Teile kommen sofort dran, sie verdecken die Wolken richtig.
 */
@EventBusSubscriber(modid = Himmelsherz.ID, value = Dist.CLIENT)
final class LateGlow {
    private record Scene(PoseStack.Pose pose, BiConsumer<PoseStack, MultiBufferSource> drawing) {}

    private static final List<Scene> WAITING = new ArrayList<>();
    private static final MultiBufferSource.BufferSource BUFFERS = MultiBufferSource.immediateWithBuffers(
            Util.<SequencedMap<RenderType, ByteBufferBuilder>>make(new LinkedHashMap<>(), map -> {
                map.put(GlowTypes.HAZE, new ByteBufferBuilder(GlowTypes.HAZE.bufferSize()));
                map.put(GlowTypes.LIGHT, new ByteBufferBuilder(GlowTypes.LIGHT.bufferSize()));
            }), new ByteBufferBuilder(256));

    private static boolean later;

    private LateGlow() {}

    /** Ob gerade nur Licht gezeichnet wird. Feste Dinge wie Gegenstände können dann übersprungen werden. */
    static boolean onlyLight() {
        return later;
    }

    static void draw(PoseStack pose, MultiBufferSource buffers, BiConsumer<PoseStack, MultiBufferSource> drawing) {
        drawing.accept(pose, type -> late(type) ? Nothing.INSTANCE : buffers.getBuffer(type));
        WAITING.add(new Scene(pose.last().copy(), drawing));
    }

    private static boolean late(RenderType type) {
        return type == GlowTypes.HAZE || type == GlowTypes.LIGHT;
    }

    @SubscribeEvent
    static void stage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            // Shader zeichnen vorher schon einmal für die Schatten, das zählt nicht.
            WAITING.clear();
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_WEATHER && !WAITING.isEmpty()) {
            later = true;
            for (Scene scene : WAITING) {
                PoseStack pose = new PoseStack();
                pose.last().pose().set(scene.pose.pose());
                pose.last().normal().set(scene.pose.normal());
                scene.drawing.accept(pose, type -> late(type) ? BUFFERS.getBuffer(type) : Nothing.INSTANCE);
            }
            later = false;
            WAITING.clear();
            BUFFERS.endBatch();
        }
    }

    /** Verschluckt, was in diesem Durchgang nicht gezeichnet werden soll. */
    private enum Nothing implements VertexConsumer {
        INSTANCE;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }
}
