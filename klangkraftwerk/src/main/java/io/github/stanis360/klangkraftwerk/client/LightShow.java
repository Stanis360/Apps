package io.github.stanis360.klangkraftwerk.client;

import io.github.stanis360.klangkraftwerk.KlangConfig;
import io.github.stanis360.klangkraftwerk.block.CrystalBlock;
import io.github.stanis360.klangkraftwerk.block.CrystalBlockEntity;
import io.github.stanis360.klangkraftwerk.block.HeartBlockEntity;
import io.github.stanis360.klangkraftwerk.logic.Harmony;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Alles, was aus Licht besteht: Saiten zwischen den Kristallen, Klangwellen, ab Stufe 3 ein Kranz aus Lichtbalken,
 * ab Stufe 4 Himmelsleuchten und ab Stufe 5 der Klang als Figur am Himmel. Gezeichnet wird erst nach den Wolken,
 * weil die sonst alles übermalen, was selbst keine Tiefe hinterlässt.
 */
final class LightShow {
    private static final Vec3 CENTER = new Vec3(0, HeartRenderer.CORE_HEIGHT, 0);
    private static final int STRING_PARTS = 18;
    private static final int LIGHT_BARS = 72;
    private static final double BARS_HEIGHT = 4.6;
    private static final double BARS_RADIUS = 3;
    private static final int CURTAIN_PARTS = 96;

    /** Alle Herzen, die in diesem Bild zu sehen sind. Shader zeichnen für die Schatten jeden Block zweimal, daher ein Set. */
    private static final Set<HeartBlockEntity> QUEUE = new LinkedHashSet<>();

    record Voice(Vec3 tip, int tone, float ringing) {}

    private LightShow() {}

    static void queue(HeartBlockEntity heart) {
        QUEUE.add(heart);
    }

    static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || QUEUE.isEmpty()) {
            return;
        }
        ClientLevel level = Minecraft.getInstance().level;
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        Vec3 camera = event.getCamera().getPosition();
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (HeartBlockEntity heart : QUEUE) {
            if (level == null || heart.getLevel() != level) {
                continue;
            }
            Vec3 origin = Vec3.atBottomCenterOf(heart.getBlockPos());
            PoseStack pose = new PoseStack();
            pose.translate(origin.x - camera.x, origin.y - camera.y, origin.z - camera.z);
            draw(heart, level, pose.last(), buffers, camera.subtract(origin), partialTick);
        }
        QUEUE.clear();
        buffers.endBatch(Light.VEIL);
        buffers.endBatch(Light.GLOW);
    }

    private static void draw(HeartBlockEntity heart, ClientLevel level, PoseStack.Pose pose, MultiBufferSource buffers, Vec3 camera, float partialTick) {
        Score score = Score.at(heart, level.getGameTime());
        if (score == null) {
            return;
        }
        float time = level.getGameTime() % 24000 + partialTick;
        float beat = score.barStart() + partialTick;
        int stage = heart.stage();
        int color = HeartRenderer.heartColor(score, partialTick);
        List<Voice> voices = voices(level, heart, score, partialTick);
        float[] loudness = loudness(voices);
        boolean strings = KlangConfig.SHOW_STRINGS.get();
        boolean sky = KlangConfig.SHOW_SKY.get();
        // Vor hellem Himmel wird aufgehelltes Licht nur weiß. Am Tag trägt deshalb die deckende Farbe.
        float day = Mth.clamp((level.getSkyDarken(partialTick) - 0.2f) / 0.8f, 0, 1);

        VertexConsumer veil = buffers.getBuffer(Light.VEIL);
        if (strings) {
            strings(pose, veil, voices, score.tones().length, camera, time, 0.05, 0.55f + 0.3f * day);
        }
        if (sky && stage >= 3) {
            lightBars(pose, veil, loudness, time, stage, 0.6f + 0.35f * day);
        }
        if (sky && stage >= 4) {
            curtain(pose, veil, score, time, stage, 0.34f + 0.3f * day);
        }
        if (sky && stage >= 5) {
            skyChord(pose, veil, loudness, score, camera, time, color, 0.9f * day);
        }
        VertexConsumer glow = buffers.getBuffer(Light.GLOW);
        Light.halo(pose, glow, CENTER, camera, 1.1 + 0.12 * stage + 0.25 * pulse(beat), ToneColors.argb(color, 0.5f));
        if (strings) {
            strings(pose, glow, voices, score.tones().length, camera, time, 0.13, 0.5f);
            waves(pose, glow, beat, color, stage);
            for (Voice voice : voices) {
                Light.halo(pose, glow, voice.tip, camera, 0.35 + 0.5 * voice.ringing,
                        ToneColors.argb(ToneColors.of(voice.tone), 0.12f + 0.5f * voice.ringing));
            }
        }
        if (sky && stage >= 3) {
            lightBars(pose, glow, loudness, time, stage, 0.45f - 0.3f * day);
        }
        if (sky && stage >= 4) {
            curtain(pose, glow, score, time, stage, 0.3f - 0.22f * day);
        }
        if (sky && stage >= 5) {
            skyChord(pose, glow, loudness, score, camera, time, color, 1 - 0.7f * day);
        }
    }

    private static float pulse(float beat) {
        return (float) Math.exp(-beat / 12);
    }

    // ---------------------------------------------------------------- Saiten und Wellen

    static List<Voice> voices(Level level, HeartBlockEntity heart, Score score, float partialTick) {
        List<Voice> voices = new ArrayList<>();
        BlockPos origin = heart.getBlockPos();
        for (int i = 0; i < heart.crystals().size(); i++) {
            BlockPos pos = heart.crystals().get(i);
            if (level.getBlockEntity(pos) instanceof CrystalBlockEntity crystal) {
                Vec3 up = Vec3.atLowerCornerOf(crystal.getBlockState().getValue(CrystalBlock.FACING).getNormal());
                Vec3 tip = Vec3.atLowerCornerOf(pos.subtract(origin)).add(0, 0.5, 0).add(up.scale(0.05 + 0.25 * crystal.growth()));
                voices.add(new Voice(tip, score.tone(i), CrystalRenderer.ringing(crystal, level.getGameTime(), partialTick)));
            }
        }
        return voices;
    }

    /** Wie laut jeder der zwölf Töne gerade klingt. */
    static float[] loudness(List<Voice> voices) {
        float[] loudness = new float[Harmony.TONES];
        for (Voice voice : voices) {
            loudness[voice.tone] = Math.max(loudness[voice.tone], 0.15f + 0.85f * voice.ringing);
        }
        return loudness;
    }

    /** Saiten verbinden gleiche Töne. So malt jeder Klang einen anderen Stern auf den Boden. */
    private static void strings(PoseStack.Pose pose, VertexConsumer out, List<Voice> voices, int tones, Vec3 camera, float time,
                                double width, float strength) {
        int count = voices.size();
        for (int i = 0; i < count; i++) {
            Voice voice = voices.get(i);
            int next = i + tones < count ? i + tones : i % tones;
            int color = ToneColors.of(voice.tone);
            if (next != i) {
                string(pose, out, voice.tip, voices.get(next).tip, camera, voice, color, time, width, strength);
            }
            string(pose, out, CENTER, voice.tip, camera, voice, color, time, width * 0.7, strength * 0.6f);
        }
    }

    /** Eine schwingende Saite. Je höher der Ton, desto mehr Bäuche hat die Welle. */
    private static void string(PoseStack.Pose pose, VertexConsumer out, Vec3 from, Vec3 to, Vec3 camera, Voice voice, int color,
                               float time, double width, float strength) {
        double swing = (0.02 + 0.2 * voice.ringing) * Math.cos(time * 1.9 + voice.tone);
        int bellies = 1 + voice.tone / 3;
        int argb = ToneColors.argb(ToneColors.mix(color, 0xFFFFFF, 0.45f * voice.ringing), strength * (0.3f + 0.7f * voice.ringing));
        Vec3 last = from;
        for (int part = 1; part <= STRING_PARTS; part++) {
            double t = part / (double) STRING_PARTS;
            Vec3 point = from.lerp(to, t).add(0, Math.sin(t * Math.PI * bellies) * swing, 0);
            Light.beam(pose, out, last, point, camera, width, argb, argb);
            last = point;
        }
    }

    private static void waves(PoseStack.Pose pose, VertexConsumer out, float beat, int color, int stage) {
        for (int i = 0; i < 2; i++) {
            float age = (beat - i * 7) / 30;
            if (age > 0 && age < 1) {
                double radius = 0.8 + (HeartBlockEntity.RANGE + stage) * (1 - (1 - age) * (1 - age));
                Light.wave(pose, out, 0.12 + i * 0.05, radius, 0.5 + 1.3 * age, ToneColors.argb(color, (1 - age) * (0.5f - 0.2f * i)));
            }
        }
    }

    // ---------------------------------------------------------------- Himmel

    /** Kranz aus Lichtbalken, der wie die Anzeige einer Musikanlage ausschlägt. */
    private static void lightBars(PoseStack.Pose pose, VertexConsumer out, float[] loudness, float time, int stage, float strength) {
        double size = 1 + 0.35 * (stage - 3);
        for (int i = 0; i < LIGHT_BARS; i++) {
            float place = i * Harmony.TONES / (float) LIGHT_BARS;
            int tone = (int) place;
            float within = place - tone;
            float level = Mth.lerp(within, loudness[tone], loudness[(tone + 1) % Harmony.TONES]);
            double ripple = 0.75 + 0.25 * Math.sin(time * 0.35 + i * 1.7) * Math.cos(time * 0.13 + i);
            double height = (0.07 + 1.05 * level * ripple) * size;
            int color = ToneColors.mix(ToneColors.of(tone), ToneColors.of(tone + 1), within);
            double angle = Math.PI * 2 * i / LIGHT_BARS + time * 0.004;
            double width = Math.PI / LIGHT_BARS * 0.62;
            double x0 = Math.cos(angle - width) * BARS_RADIUS * size;
            double z0 = Math.sin(angle - width) * BARS_RADIUS * size;
            double x1 = Math.cos(angle + width) * BARS_RADIUS * size;
            double z1 = Math.sin(angle + width) * BARS_RADIUS * size;
            int middle = ToneColors.argb(color, strength * (0.45f + 0.55f * level));
            int edge = ToneColors.argb(color, strength * 0.12f);
            for (int sign = -1; sign <= 1; sign += 2) {
                double y = BARS_HEIGHT + sign * height;
                Light.vertex(pose, out, x0, BARS_HEIGHT, z0, middle);
                Light.vertex(pose, out, x1, BARS_HEIGHT, z1, middle);
                Light.vertex(pose, out, x1, y, z1, edge);
                Light.vertex(pose, out, x0, y, z0, edge);
            }
        }
    }

    /** Himmelsleuchten in den Farben des Klangs, wie ein Vorhang um die Insel. */
    private static void curtain(PoseStack.Pose pose, VertexConsumer out, Score score, float time, int stage, float strength) {
        for (int layer = 0; layer < stage - 2; layer++) {
            double lastX = 0;
            double lastZ = 0;
            double lastY = 0;
            int lastColor = 0;
            float lastAlpha = 0;
            for (int i = 0; i <= CURTAIN_PARTS; i++) {
                double around = Math.PI * 2 * i / CURTAIN_PARTS;
                double fold = Math.sin(around * 5 + time * 0.013 + layer * 2) * 0.7 + Math.sin(around * 11 - time * 0.021) * 0.3;
                double radius = 7.2 + layer * 2.6 + fold;
                double angle = around + time * 0.0016 * (layer % 2 == 0 ? 1 : -1);
                double x = Math.cos(angle) * radius;
                double z = Math.sin(angle) * radius;
                double y = 7.5 + layer * 1.7 + Math.sin(around * 3 + time * 0.017 + layer) * 0.8;
                float place = i * score.tones().length / (float) CURTAIN_PARTS;
                int color = ToneColors.mix(ToneColors.of(score.tone((int) place)), ToneColors.of(score.tone((int) place + 1)), place % 1);
                float alpha = strength * (0.55f + 0.45f * (float) Math.sin(around * 7 + time * 0.03 + layer));
                if (i > 0) {
                    int from = ToneColors.argb(lastColor, lastAlpha);
                    int to = ToneColors.argb(color, alpha);
                    double height = 3.4 + layer * 0.5;
                    Light.vertex(pose, out, lastX, lastY, lastZ, from);
                    Light.vertex(pose, out, x, y, z, to);
                    Light.vertex(pose, out, x, y + height, z, to & 0xFFFFFF);
                    Light.vertex(pose, out, lastX, lastY + height, lastZ, from & 0xFFFFFF);
                    Light.vertex(pose, out, lastX, lastY, lastZ, from);
                    Light.vertex(pose, out, x, y, z, to);
                    Light.vertex(pose, out, x, y - 0.5, z, to & 0xFFFFFF);
                    Light.vertex(pose, out, lastX, lastY - 0.5, lastZ, from & 0xFFFFFF);
                }
                lastX = x;
                lastZ = z;
                lastY = y;
                lastColor = color;
                lastAlpha = alpha;
            }
        }
    }

    /** Der Klang noch einmal als riesige Figur am Himmel, dazu ein Lichtstrahl aus dem Herz. */
    private static void skyChord(PoseStack.Pose pose, VertexConsumer out, float[] loudness, Score score, Vec3 camera, float time, int color,
                                 float strength) {
        Vec3 hub = new Vec3(0, HeartRenderer.SKY_HEIGHT, 0);
        int[] tones = score.tones();
        for (int i = 0; i < tones.length; i++) {
            Vec3 here = HeartRenderer.spherePosition(tones[i], time);
            float loud = loudness[tones[i]];
            int from = ToneColors.argb(ToneColors.of(tones[i]), strength * (0.35f + 0.6f * loud));
            for (int j = i + 1; j < tones.length; j++) {
                Light.beam(pose, out, here, HeartRenderer.spherePosition(tones[j], time), camera, 0.13, from,
                        ToneColors.argb(ToneColors.of(tones[j]), strength * (0.35f + 0.6f * loudness[tones[j]])));
            }
            Light.beam(pose, out, here, hub, camera, 0.18, from, ToneColors.argb(color, strength * 0.5f));
            Light.halo(pose, out, here, camera, 1.5 + 1.3 * loud, ToneColors.argb(ToneColors.of(tones[i]), strength * (0.3f + 0.4f * loud)));
        }
        for (int tone = 0; tone < Harmony.TONES; tone++) {
            Light.beam(pose, out, HeartRenderer.spherePosition(tone, time), HeartRenderer.spherePosition(tone + 1, time), camera, 0.07,
                    ToneColors.argb(ToneColors.of(tone), strength * 0.4f), ToneColors.argb(ToneColors.of(tone + 1), strength * 0.4f));
        }
        Light.halo(pose, out, hub, camera, 2.4, ToneColors.argb(color, strength * 0.6f));
        Light.beam(pose, out, CENTER, hub, camera, 0.45, ToneColors.argb(color, strength * 0.45f), ToneColors.argb(color, strength * 0.45f));
        Light.beam(pose, out, CENTER, hub, camera, 0.12, ToneColors.argb(0xFFFFFF, strength * 0.75f), ToneColors.argb(0xFFFFFF, strength * 0.75f));
        Light.beam(pose, out, hub, hub.add(0, 45, 0), camera, 0.6, ToneColors.argb(color, strength * 0.5f), color);
    }
}
