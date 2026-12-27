package io.github.stanis360.klangkraftwerk.client;

import io.github.stanis360.klangkraftwerk.KlangConfig;
import io.github.stanis360.klangkraftwerk.Klangkraftwerk;
import io.github.stanis360.klangkraftwerk.block.HeartBlockEntity;
import io.github.stanis360.klangkraftwerk.logic.Harmony;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Das schwebende Herz mit seinen Ringen und auf der höchsten Stufe zwölf Klangsphären. Alles aus Licht macht {@link LightShow}. */
final class HeartRenderer implements BlockEntityRenderer<HeartBlockEntity> {
    private static final RenderType CORE = RenderType.entityTranslucent(Klangkraftwerk.id("textures/entity/core.png"));
    private static final RenderType BRASS = RenderType.entityCutoutNoCull(Klangkraftwerk.id("textures/entity/brass.png"));
    private static final RenderType SPHERE = RenderType.entityCutoutNoCull(Klangkraftwerk.id("textures/entity/sphere.png"));
    private static final int VIEW_DISTANCE = 160;
    static final double CORE_HEIGHT = 1.75;
    static final double SKY_HEIGHT = 13;
    private static final double SKY_RADIUS = 9;

    @Override
    public void render(HeartBlockEntity heart, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = heart.getLevel();
        if (level == null) {
            return;
        }
        // Nach einem Tag springt die Zeit für Kommazahlen sonst sichtbar.
        float time = level.getGameTime() % 24000 + partialTick;
        Score score = Score.at(heart, level.getGameTime());
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        heart(heart, score, pose, buffers, time, heartColor(score, partialTick), light);
        if (score != null) {
            if (heart.stage() >= 5 && KlangConfig.SHOW_SKY.get()) {
                spheres(pose, buffers.getBuffer(SPHERE), LightShow.loudness(LightShow.voices(level, heart, score, partialTick)), time);
            }
            LightShow.queue(heart);
        }
        pose.popPose();
    }

    static int heartColor(Score score, float partialTick) {
        if (score == null) {
            return 0x9AA4C8;
        }
        int step = score.barStart() * score.tones().length / HeartBlockEntity.BAR_TICKS;
        float within = (score.barStart() + partialTick) * score.tones().length / HeartBlockEntity.BAR_TICKS - step;
        return ToneColors.mix(ToneColors.of(score.tone(step)), ToneColors.of(score.tone(step + 1)), within);
    }

    // ---------------------------------------------------------------- Herz

    private static void heart(HeartBlockEntity heart, Score score, PoseStack pose, MultiBufferSource buffers, float time, int color, int light) {
        int tier = heart.tier();
        boolean playing = score != null;
        float speed = playing ? 1 : 0.15f;
        int bright = LightTexture.pack(playing ? 15 : 7, LightTexture.sky(light));
        int metal = LightTexture.pack(Math.max(LightTexture.block(light), 10), LightTexture.sky(light));

        pose.pushPose();
        pose.translate(0, CORE_HEIGHT + Math.sin(time * 0.06) * 0.04, 0);
        for (int ring = 0; ring < tier; ring++) {
            pose.pushPose();
            float turn = time * speed * (1.6f - ring * 0.22f) * (ring % 2 == 0 ? 1 : -1);
            pose.mulPose(Axis.YP.rotationDegrees(ring * 37 + turn * 0.6f));
            pose.mulPose(Axis.XP.rotationDegrees(ring == tier - 1 ? 14 : 30 + ring * 41 + turn));
            double radius = 0.52 + ring * 0.17;
            Solid.hoop(pose.last(), buffers.getBuffer(BRASS), radius, 0.028, 0xFFFFFFFF, metal);
            if (ring == tier - 1) {
                toneGems(pose, buffers.getBuffer(CORE), score, radius);
            }
            pose.popPose();
        }
        pose.mulPose(Axis.YP.rotationDegrees(time * 1.4f * speed));
        Solid.core(pose.last(), buffers.getBuffer(CORE), 0.2 + 0.015 * tier, 0.4 + 0.02 * tier, ToneColors.argb(ToneColors.mix(color, 0xFFFFFF, 0.25f), 1), bright);
        pose.popPose();
    }

    /** Zwölf Steine auf dem äußeren Ring. Die Töne des laufenden Takts leuchten. */
    private static void toneGems(PoseStack pose, VertexConsumer out, Score score, double radius) {
        for (int tone = 0; tone < Harmony.TONES; tone++) {
            boolean lit = false;
            for (int i = 0; score != null && i < score.tones().length; i++) {
                lit |= score.tones()[i] == tone;
            }
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-30 * tone));
            pose.translate(radius - 0.014, 0, 0);
            int color = lit ? ToneColors.of(tone) : ToneColors.mix(ToneColors.of(tone), 0x20222E, 0.7f);
            Solid.core(pose.last(), out, lit ? 0.06 : 0.042, lit ? 0.12 : 0.07, ToneColors.argb(color, 1), LightTexture.pack(lit ? 15 : 7, 15));
            pose.popPose();
        }
    }

    static Vec3 spherePosition(int tone, float time) {
        double angle = Math.PI * 2 * tone / Harmony.TONES + time * Math.PI * 2 / 2400;
        return new Vec3(Math.cos(angle) * SKY_RADIUS, SKY_HEIGHT + Math.sin(angle * 2 + time * 0.02) * 0.35, Math.sin(angle) * SKY_RADIUS);
    }

    private static void spheres(PoseStack pose, VertexConsumer out, float[] loudness, float time) {
        for (int tone = 0; tone < Harmony.TONES; tone++) {
            float loud = loudness[tone];
            int color = ToneColors.mix(0x3A3F5C, ToneColors.of(tone), loud > 0 ? 0.75f + 0.25f * loud : 0.25f);
            Solid.sphere(pose.last(), out, spherePosition(tone, time), 0.55 + 0.4 * loud, ToneColors.argb(color, 1), LightTexture.FULL_BRIGHT);
        }
    }

    @Override
    public boolean shouldRenderOffScreen(HeartBlockEntity heart) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public AABB getRenderBoundingBox(HeartBlockEntity heart) {
        AABB near = new AABB(heart.getBlockPos()).inflate(HeartBlockEntity.RANGE + 6);
        return heart.stage() >= 4 ? near.expandTowards(0, 50, 0) : near;
    }
}
