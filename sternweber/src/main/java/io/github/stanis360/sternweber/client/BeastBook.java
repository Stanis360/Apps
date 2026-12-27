package io.github.stanis360.sternweber.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.beast.Beast;
import io.github.stanis360.sternweber.beast.Place;
import io.github.stanis360.sternweber.item.WandData;
import io.github.stanis360.sternweber.logic.StarColor;
import io.github.stanis360.sternweber.net.BeastsPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;

/** Was der Server zuletzt über die Sternentiere geschickt hat. */
public final class BeastBook {
    private static List<Beast> beasts = List.of();
    private static List<Integer> stars = List.of();
    private static double light;

    private BeastBook() {}

    public static void update(BeastsPayload payload, HolderLookup.Provider registries) {
        List<Beast> all = new ArrayList<>();
        for (Tag tag : payload.beasts().getList("beasts", Tag.TAG_COMPOUND)) {
            all.add(Beast.load((CompoundTag) tag, registries));
        }
        beasts = all;
        stars = payload.stars();
        light = payload.light();
    }

    static void clear() {
        beasts = List.of();
        stars = List.of();
    }

    static List<Beast> beasts() {
        return beasts;
    }

    @Nullable
    static Beast get(int id) {
        return beasts.stream().filter(beast -> beast.id() == id).findAny().orElse(null);
    }

    /** Größter freier Stern dieser Farbe, 0 wenn keiner da ist. */
    static int star(StarColor color) {
        return color.ordinal() < stars.size() ? stars.get(color.ordinal()) : 0;
    }

    static double light() {
        return light;
    }

    /** Das Tier, dem der Spieler gerade seine Plätze zeigt. */
    @Nullable
    static Beast guided() {
        Minecraft mc = Minecraft.getInstance();
        WandData data = mc.player == null ? null : mc.player.getMainHandItem().get(ModContent.WAND_DATA.get());
        return data == null || data.guide() < 0 ? null : get(data.guide());
    }

    /** Leuchtende Rahmen um die Plätze des gewählten Tiers, auch durch Wände zu sehen. */
    static void renderPlaces(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        Beast beast = event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES ? guided() : null;
        if (beast == null || mc.level == null) {
            return;
        }
        Vec3 eye = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(Draw.THROUGH);
        float pulse = 0.75f + 0.25f * (float) Math.sin((mc.level.getGameTime() % 24000 + event.getPartialTick().getGameTimeDeltaPartialTick(true)) * 0.15);
        pose.pushPose();
        pose.translate(-eye.x, -eye.y, -eye.z);
        for (Place place : beast.places()) {
            if (!place.at().dimension().equals(mc.level.dimension())) {
                continue;
            }
            var shape = mc.level.getBlockState(place.pos()).getShape(mc.level, place.pos());
            AABB box = (shape.isEmpty() ? new AABB(place.pos()) : shape.bounds().move(place.pos())).inflate(0.02);
            edges(pose.last(), out, box, eye, place.role().rgb, pulse);
        }
        pose.popPose();
        buffers.endBatch(Draw.THROUGH);
    }

    private static void edges(PoseStack.Pose pose, VertexConsumer out, AABB box, Vec3 eye, int rgb, float alpha) {
        double[][] c = {{box.minX, box.maxX}, {box.minY, box.maxY}, {box.minZ, box.maxZ}};
        double width = Math.clamp(eye.distanceTo(box.getCenter()) * 0.006, 0.02, 0.25);
        for (int axis = 0; axis < 3; axis++) {
            for (int i = 0; i < 4; i++) {
                double[] from = new double[3];
                double[] to = new double[3];
                for (int k = 0, bit = 0; k < 3; k++) {
                    from[k] = k == axis ? c[k][0] : c[k][i >> bit & 1];
                    to[k] = k == axis ? c[k][1] : c[k][i >> bit & 1];
                    bit += k == axis ? 0 : 1;
                }
                Vec3 a = new Vec3(from[0], from[1], from[2]);
                Vec3 b = new Vec3(to[0], to[1], to[2]);
                Draw.ribbon(pose, out, a, b, eye, width * 3, width * 3, rgb, alpha * 0.5f, alpha * 0.5f);
                Draw.ribbon(pose, out, a, b, eye, width, width, Draw.mix(rgb, Draw.WHITE, 0.4f), alpha, alpha);
            }
        }
    }
}
