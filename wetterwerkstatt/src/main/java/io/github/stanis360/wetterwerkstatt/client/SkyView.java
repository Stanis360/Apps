package io.github.stanis360.wetterwerkstatt.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.wetterwerkstatt.WeatherConfig;
import io.github.stanis360.wetterwerkstatt.logic.Weather;
import io.github.stanis360.wetterwerkstatt.net.MeteorPayload;
import io.github.stanis360.wetterwerkstatt.world.Meteors;
import io.github.stanis360.wetterwerkstatt.world.WeatherCell;
import io.github.stanis360.wetterwerkstatt.world.Weathers;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Zeichnet alles, was am Himmel über einem freigelassenen Wetter zu sehen ist. */
final class SkyView {
    private static final int CLOUD_SIZE = 4;
    private static final float CLOUD_THICKNESS = 3.2f;
    private static final int VIEW_DISTANCE = 260;
    private static final int FADE_IN = 50;
    private static final int FADE_OUT = 80;
    private static final int NEAR = 9;
    private static final float LONG_DAY = 240000;

    private SkyView() {}

    /** 0 bis 1: Jedes Wetter zieht auf und wieder ab. */
    static float strength(WeatherCell cell, ClientLevel level, float partialTick) {
        float now = level.getGameTime() - cell.start() + partialTick;
        float left = cell.end() - level.getGameTime() - partialTick;
        return Mth.clamp(Math.min(now / FADE_IN, left / FADE_OUT), 0, 1);
    }

    static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || level == null) {
            return;
        }
        List<WeatherCell> cells = Weathers.all(level);
        List<MeteorPayload.Shown> meteors = MeteorPayload.shown();
        if (cells.isEmpty() && meteors.isEmpty()) {
            return;
        }
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Vec3 camera = event.getCamera().getPosition();
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float time = level.getGameTime() % (long) LONG_DAY + partialTick;
        for (WeatherCell cell : cells) {
            if (cell.distanceSqr(camera.x, camera.z) > Mth.square(VIEW_DISTANCE + cell.radius())) {
                continue;
            }
            float t = strength(cell, level, partialTick);
            if (t <= 0) {
                continue;
            }
            Vec3 origin = Vec3.atBottomCenterOf(cell.center());
            PoseStack pose = new PoseStack();
            pose.translate(origin.x - camera.x, origin.y - camera.y, origin.z - camera.z);
            cell(cell, level, pose.last(), buffers, camera.subtract(origin), time, t, partialTick);
        }
        WeatherCell here = Weathers.at(cells, camera.x, camera.z);
        if (here != null) {
            near(here, level, buffers, camera, time, strength(here, level, partialTick));
        }
        meteors.removeIf(m -> level.getGameTime() - m.born() > Meteors.FALL_TICKS + 8 || level.getGameTime() < m.born());
        for (MeteorPayload.Shown meteor : meteors) {
            meteor(meteor.meteor(), camera, buffers, level.getGameTime() - meteor.born() + partialTick);
        }
        buffers.endBatch(SkyTypes.CLOUD);
        for (Look.Fall fall : Look.Fall.values()) {
            buffers.endBatch(SkyTypes.FALLING.apply(fall.texture));
        }
        buffers.endBatch(SkyTypes.HAZE);
        buffers.endBatch(SkyTypes.LIGHT);
    }

    private static void cell(WeatherCell cell, ClientLevel level, PoseStack.Pose pose, MultiBufferSource buffers, Vec3 camera, float time, float t, float partialTick) {
        Weather weather = cell.weather();
        Look look = Look.of(weather);
        float height = WeatherConfig.CLOUD_HEIGHT.get();
        int light = LevelRenderer.getLightColor(level, cell.center().above((int) height));
        float day = Mth.clamp((level.getSkyDarken(partialTick) - 0.2f) / 0.8f, 0, 1);
        clouds(cell, look, pose, buffers.getBuffer(SkyTypes.CLOUD), height, light, time, t, camera);
        if (look.fall() != null) {
            curtains(cell, look, pose, buffers.getBuffer(SkyTypes.FALLING.apply(look.fall().texture)), height, light, time, t, camera);
        }
        VertexConsumer haze = buffers.getBuffer(SkyTypes.HAZE);
        if (weather == Weather.SUN || weather == Weather.GOLD) {
            rays(cell, pose, haze, height, time, t * (0.1f + 0.12f * day), weather == Weather.SUN ? 0xFFE9A8 : 0xFFD35C);
        }
        if (weather == Weather.RAINBOW || weather == Weather.GOLD) {
            rainbow(cell, pose, haze, t * (weather == Weather.GOLD ? 0.32f : 0.55f) * (0.35f + 0.65f * day), camera);
        }
        // Am hellen Tag bliebe reines Licht unsichtbar, dann trägt die deckende Farbe.
        if (weather == Weather.AURORA) {
            ribbons(cell, pose, buffers, height, time, t, day, 0x46FF9E, 0x7A5CFF, 0x3AD6FF);
        } else if (weather == Weather.METEOR) {
            ribbons(cell, pose, buffers, height + 10, time, t * 0.6f, day, 0x5A78FF, 0xB45CFF, 0xFF9A6A);
            streaks(cell, pose, buffers.getBuffer(SkyTypes.LIGHT), height, time, t, 0x9FB8FF);
            // Der Speicher kennt immer nur eine offene Sorte, deshalb kommt die deckende Lage erst danach.
            streaks(cell, pose, buffers.getBuffer(SkyTypes.HAZE), height, time, t * day, 0xBFCBFF);
        } else if (weather == Weather.SOLAR) {
            ribbons(cell, pose, buffers, height + 4, time * 1.8f, t, day, 0xFF4A6A, 0xFFB04A, 0xFF5CC8);
        }
        if (weather.contains(Weather.WIND)) {
            gusts(cell, pose, buffers.getBuffer(SkyTypes.HAZE), time, t);
        }
    }

    // ---------------------------------------------------------------- Wolken

    private static float noise(int x, int z, int seed) {
        int h = x * 374761393 + z * 668265263 + seed * 1274126177;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 65535f;
    }

    /** Weiches Rauschen, damit die Wolken Klumpen bilden und nicht krümeln. */
    private static float smooth(float x, float z, int seed) {
        int x0 = Mth.floor(x);
        int z0 = Mth.floor(z);
        float fx = (float) Mth.smoothstep(x - x0);
        float fz = (float) Mth.smoothstep(z - z0);
        return Mth.lerp(fz, Mth.lerp(fx, noise(x0, z0, seed), noise(x0 + 1, z0, seed)), Mth.lerp(fx, noise(x0, z0 + 1, seed), noise(x0 + 1, z0 + 1, seed)));
    }

    /** Wie viele Schichten hier übereinander liegen, 0 heißt freier Himmel. */
    private static int layers(int x, int z, int shift, float reach, float cover, int seed) {
        float distance = Mth.sqrt(x * x + z * z) / reach;
        if (distance > 1) {
            return 0;
        }
        float value = smooth((x + shift) / 3.6f, z / 3.6f, seed) * 0.75f + smooth((x + shift) / 1.4f, z / 1.4f, seed + 7) * 0.25f;
        float wanted = cover * 1.15f * (1 - 0.35f * distance * distance * distance);
        return value > wanted ? 0 : value > wanted * 0.55f || distance > 0.85f ? 1 : 2;
    }

    private static void clouds(WeatherCell cell, Look look, PoseStack.Pose pose, VertexConsumer out, float height, int light, float time, float t, Vec3 camera) {
        float reach = cell.radius() / (float) CLOUD_SIZE;
        int cells = Mth.ceil(reach);
        float drift = time * look.drift() / CLOUD_SIZE;
        int shift = Mth.floor(drift);
        float offset = (drift - shift) * CLOUD_SIZE;
        int seed = cell.id() * 31;
        float cover = look.cover() * t;
        for (int x = -cells; x <= cells; x++) {
            for (int z = -cells; z <= cells; z++) {
                int here = layers(x, z, shift, reach, cover, seed);
                if (here == 0) {
                    continue;
                }
                float x0 = x * CLOUD_SIZE - offset;
                float z0 = z * CLOUD_SIZE;
                float y0 = height;
                float y1 = y0 + CLOUD_THICKNESS * here;
                boolean[] open = {layers(x - 1, z, shift, reach, cover, seed) < here, layers(x + 1, z, shift, reach, cover, seed) < here,
                        layers(x, z - 1, shift, reach, cover, seed) < here, layers(x, z + 1, shift, reach, cover, seed) < here};
                cloudBox(pose, out, x0, y0, z0, y1, open, look, light, camera);
            }
        }
    }

    private static void cloudBox(PoseStack.Pose pose, VertexConsumer out, float x0, float y0, float z0, float y1, boolean[] open, Look look, int light, Vec3 camera) {
        float x1 = x0 + CLOUD_SIZE;
        float z1 = z0 + CLOUD_SIZE;
        int alpha = 0xE6000000;
        int bottom = alpha | look.shade();
        int side = alpha | mix(look.cloud(), look.shade(), 0.4f);
        int top = alpha | look.cloud();
        if (camera.y < y0) {
            quad(pose, out, light, bottom, bottom, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        }
        if (camera.y > y1) {
            quad(pose, out, light, top, top, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        }
        if (open[0] && camera.x < x0) {
            quad(pose, out, light, bottom, side, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        }
        if (open[1] && camera.x > x1) {
            quad(pose, out, light, bottom, side, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
        }
        if (open[2] && camera.z < z0) {
            quad(pose, out, light, bottom, side, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        }
        if (open[3] && camera.z > z1) {
            quad(pose, out, light, bottom, side, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        }
    }

    /** Die ersten beiden Ecken bekommen die erste Farbe, die anderen die zweite. */
    private static void quad(PoseStack.Pose pose, VertexConsumer out, int light, int low, int high, float... c) {
        for (int i = 0; i < 4; i++) {
            // Die Normale zeigt immer nach oben, sonst wären Seiten je nach Himmelsrichtung verschieden hell.
            out.addVertex(pose, c[i * 3], c[i * 3 + 1], c[i * 3 + 2]).setColor(i < 2 ? low : high).setUv(i == 0 || i == 3 ? 0 : 1, i < 2 ? 1 : 0)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
        }
    }

    static int mix(int a, int b, float t) {
        int red = Math.round(Mth.lerp(t, a >> 16 & 255, b >> 16 & 255));
        int green = Math.round(Mth.lerp(t, a >> 8 & 255, b >> 8 & 255));
        int blue = Math.round(Mth.lerp(t, a & 255, b & 255));
        return red << 16 | green << 8 | blue;
    }

    static int argb(float alpha, int rgb) {
        return Mth.clamp(Math.round(alpha * 255), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    // ---------------------------------------------------------------- Niederschlag

    /** Schleier, die man von weitem unter den Wolken sieht. */
    private static void curtains(WeatherCell cell, Look look, PoseStack.Pose pose, VertexConsumer out, float height, int light, float time, float t, Vec3 camera) {
        RandomSource random = RandomSource.create(cell.id());
        int count = (int) (cell.radius() * 2.2f * look.dense() * WeatherConfig.PRECIPITATION.get());
        int lit = look.fall().glowing ? LightTexture.FULL_BRIGHT : light;
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = cell.radius() * 0.92 * Math.sqrt(random.nextDouble());
            float x = (float) (Math.cos(angle) * distance);
            float z = (float) (Math.sin(angle) * distance);
            float phase = random.nextFloat();
            float speed = look.fall().speed * (0.8f + 0.4f * random.nextFloat());
            float dx = (float) (x - camera.x);
            float dz = (float) (z - camera.z);
            float away = Mth.sqrt(dx * dx + dz * dz);
            if (away < NEAR) {
                continue;
            }
            float sx = -dz / away * 1.6f;
            float sz = dx / away * 1.6f;
            float alpha = 0.55f * t * Math.min(1, (away - NEAR) / 8);
            float bottom = Math.max(-8, height - 44);
            float lean = look.slant() * (height - bottom);
            float v = -time * speed + phase;
            float length = (height - bottom) / 12;
            int color = argb(alpha, look.fall().tint);
            int clear = argb(0, look.fall().tint);
            falling(pose, out, x - sx + lean, height, z - sz, 0, v, color, lit);
            falling(pose, out, x + sx + lean, height, z + sz, 1, v, color, lit);
            falling(pose, out, x + sx, bottom, z + sz, 1, v + length, clear, lit);
            falling(pose, out, x - sx, bottom, z - sz, 0, v + length, clear, lit);
        }
    }

    private static void falling(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float u, float v, int color, int light) {
        out.addVertex(pose, x, y, z).setUv(u, v).setColor(color).setLight(light);
    }

    /** Niederschlag rund um den Betrachter. Unter Dächern bleibt es trocken. */
    private static void near(WeatherCell cell, ClientLevel level, MultiBufferSource buffers, Vec3 camera, float time, float t) {
        Look look = Look.of(cell.weather());
        double dense = look.dense() * WeatherConfig.PRECIPITATION.get();
        if (look.fall() == null || dense <= 0 || t <= 0) {
            return;
        }
        VertexConsumer out = buffers.getBuffer(SkyTypes.FALLING.apply(look.fall().texture));
        PoseStack.Pose pose = new PoseStack().last();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int cx = Mth.floor(camera.x);
        int cz = Mth.floor(camera.z);
        float ceiling = cell.center().getY() + WeatherConfig.CLOUD_HEIGHT.get();
        for (int x = cx - NEAR; x <= cx + NEAR; x++) {
            for (int z = cz - NEAR; z <= cz + NEAR; z++) {
                float roll = noise(x, z, 5);
                if (roll > dense || !cell.covers(x + 0.5, z + 0.5)) {
                    continue;
                }
                int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                float bottom = Math.max(ground, (float) camera.y - 10);
                float top = Math.min(ceiling, Math.max(bottom, (float) camera.y + 10));
                if (top <= bottom) {
                    continue;
                }
                float dx = (float) (x + 0.5 - camera.x);
                float dz = (float) (z + 0.5 - camera.z);
                float away = Math.max(0.1f, Mth.sqrt(dx * dx + dz * dz));
                float sx = -dz / away * 0.5f;
                float sz = dx / away * 0.5f;
                float alpha = t * 0.85f * Mth.clamp(1.15f - away / NEAR, 0, 1) * Mth.clamp(away - 0.6f, 0, 1);
                int light = look.fall().glowing ? LightTexture.FULL_BRIGHT
                        : LevelRenderer.getLightColor(level, pos.set(x, Mth.floor(Math.max(bottom, Math.min(top, camera.y))), z));
                float phase = noise(x, z, 9);
                float speed = look.fall().speed * (0.8f + 0.4f * noise(x, z, 11)) * 2;
                float v0 = -time * speed + phase;
                int color = argb(alpha, look.fall().tint);
                float lean = look.slant() * (top - bottom);
                float low = (float) (bottom - camera.y);
                float high = (float) (top - camera.y);
                float vTop = v0 - high / 8;
                float vLow = v0 - low / 8;
                float wobble = look.fall() == Look.Fall.SNOW ? 0.25f * Mth.sin(time * 0.02f + phase * 9) : 0;
                falling(pose, out, dx - sx + lean, high, dz - sz, wobble, vTop, color, light);
                falling(pose, out, dx + sx + lean, high, dz + sz, wobble + 1, vTop, color, light);
                falling(pose, out, dx + sx, low, dz + sz, wobble + 1, vLow, color, light);
                falling(pose, out, dx - sx, low, dz - sz, wobble, vLow, color, light);
            }
        }
    }

    // ---------------------------------------------------------------- Licht am Himmel

    private static void point(PoseStack.Pose pose, VertexConsumer out, double x, double y, double z, int color) {
        out.addVertex(pose, (float) x, (float) y, (float) z).setColor(color);
    }

    /** Sonnenstrahlen, die schräg durch die Wolkenlücken fallen. */
    private static void rays(WeatherCell cell, PoseStack.Pose pose, VertexConsumer out, float height, float time, float alpha, int color) {
        RandomSource random = RandomSource.create(cell.id() * 7L);
        int count = 6 + cell.radius() / 4;
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = cell.radius() * 0.8 * Math.sqrt(random.nextDouble());
            double x = Math.cos(angle) * distance;
            double z = Math.sin(angle) * distance;
            double width = 0.8 + random.nextDouble() * 2;
            float pulse = 0.55f + 0.45f * Mth.sin(time * (0.008f + random.nextFloat() * 0.01f) + i * 2);
            int top = argb(alpha * pulse, color);
            int bottom = argb(0, color);
            double lean = height * 0.35;
            for (int side = 0; side < 2; side++) {
                double wx = side == 0 ? width : 0;
                double wz = side == 0 ? 0 : width;
                point(pose, out, x + lean - wx, height, z - wz, top);
                point(pose, out, x + lean + wx, height, z + wz, top);
                point(pose, out, x + wx * 1.8, -4, z + wz * 1.8, bottom);
                point(pose, out, x - wx * 1.8, -4, z - wz * 1.8, bottom);
            }
        }
    }

    private static final int[] RAINBOW = {0xFF4B4B, 0xFF9A3C, 0xFFE34F, 0x5BE36A, 0x46B8FF, 0x5B6BFF, 0xB45CFF};

    /** Der Bogen steht immer quer zum Betrachter, wie ein echter. */
    private static void rainbow(WeatherCell cell, PoseStack.Pose pose, VertexConsumer out, float alpha, Vec3 camera) {
        double length = Math.max(0.01, Math.sqrt(camera.x * camera.x + camera.z * camera.z));
        // Steht man in der Mitte, liegt er im Norden.
        boolean inside = length < 6;
        double nx = inside ? 0 : camera.x / length;
        double nz = inside ? 1 : camera.z / length;
        double radius = cell.radius() * 0.95;
        double back = -cell.radius() * 0.35;
        int parts = 48;
        double band = Math.max(0.5, radius * 0.028);
        for (int c = 0; c < RAINBOW.length; c++) {
            double r0 = radius - c * band;
            double r1 = r0 - band;
            int outer = c == 0 ? RAINBOW[0] : RAINBOW[c - 1];
            for (int i = 0; i < parts; i++) {
                double a = Math.PI * i / parts;
                double b = Math.PI * (i + 1) / parts;
                float fa = alpha * (float) Math.pow(Math.sin(a), 0.5) * (c == 0 || c == RAINBOW.length - 1 ? 0.6f : 1);
                float fb = alpha * (float) Math.pow(Math.sin(b), 0.5) * (c == 0 || c == RAINBOW.length - 1 ? 0.6f : 1);
                int high = mix(outer, RAINBOW[c], 0.5f);
                int low = c + 1 < RAINBOW.length ? mix(RAINBOW[c], RAINBOW[c + 1], 0.5f) : RAINBOW[c];
                arc(pose, out, a, r0, nx, nz, back, argb(c == 0 ? 0 : fa, high));
                arc(pose, out, b, r0, nx, nz, back, argb(c == 0 ? 0 : fb, high));
                arc(pose, out, b, r1, nx, nz, back, argb(c == RAINBOW.length - 1 ? 0 : fb, low));
                arc(pose, out, a, r1, nx, nz, back, argb(c == RAINBOW.length - 1 ? 0 : fa, low));
            }
        }
    }

    private static void arc(PoseStack.Pose pose, VertexConsumer out, double angle, double r, double nx, double nz, double back, int color) {
        double side = Math.cos(angle) * r;
        point(pose, out, -nz * side + nx * back, Math.sin(angle) * r * 0.82 - 3, nx * side + nz * back, color);
    }

    /** Wehende Bänder: unten hell, nach oben verblassend. */
    private static void ribbons(WeatherCell cell, PoseStack.Pose pose, MultiBufferSource buffers, float height, float time, float t, float day, int... colors) {
        int parts = 90;
        float reach = cell.radius() * 1.15f;
        for (int r = 0; r < colors.length; r++) {
            for (int pass = 0; pass < 2; pass++) {
                float alpha = t * (pass == 0 ? 0.16f + 0.5f * day : 0.6f * (1 - 0.8f * day));
                VertexConsumer out = buffers.getBuffer(pass == 0 ? SkyTypes.HAZE : SkyTypes.LIGHT);
                float lane = (r - (colors.length - 1) / 2f) * reach * 0.5f;
                int low = colors[r];
                int high = colors[(r + 1) % colors.length];
                for (int i = 0; i < parts; i++) {
                    ribbon(pose, out, i / (float) parts, (i + 1) / (float) parts, reach, lane, height, time + r * 400, alpha, low, high);
                }
            }
        }
    }

    private static void ribbon(PoseStack.Pose pose, VertexConsumer out, float a, float b, float reach, float lane, float height, float time, float alpha, int low, int high) {
        float[][] p = {ribbonPoint(a, reach, lane, time), ribbonPoint(b, reach, lane, time)};
        float tall = 13;
        float base = height - 3;
        for (int step = 0; step < 3; step++) {
            // Saum, helles Band, langer Schweif nach oben.
            float y0 = step == 0 ? -1.2f : step == 1 ? 0 : 3.5f;
            float y1 = step == 0 ? 0 : step == 1 ? 3.5f : tall;
            float f0 = step == 0 ? 0 : step == 1 ? 1 : 0.55f;
            float f1 = step == 0 ? 1 : step == 1 ? 0.55f : 0;
            int c0 = step == 2 ? mix(low, high, 0.35f) : low;
            int c1 = step == 0 ? low : step == 1 ? mix(low, high, 0.35f) : high;
            point(pose, out, p[0][0], base + p[0][2] + y0, p[0][1], argb(alpha * f0 * p[0][3], c0));
            point(pose, out, p[1][0], base + p[1][2] + y0, p[1][1], argb(alpha * f0 * p[1][3], c0));
            point(pose, out, p[1][0], base + p[1][2] + y1 * p[1][4], p[1][1], argb(alpha * f1 * p[1][3], c1));
            point(pose, out, p[0][0], base + p[0][2] + y1 * p[0][4], p[0][1], argb(alpha * f1 * p[0][3], c1));
        }
    }

    /** x, z, Höhe, Helligkeit und Länge des Schweifs. */
    private static float[] ribbonPoint(float s, float reach, float lane, float time) {
        float along = (s * 2 - 1) * reach;
        float bend = Mth.sin(s * 7 + time * 0.012f) * reach * 0.14f + Mth.sin(s * 17 - time * 0.021f) * reach * 0.045f;
        float light = Mth.sin(s * Mth.PI) * (0.55f + 0.3f * Mth.sin(s * 23 + time * 0.05f) + 0.15f * Mth.sin(s * 61 - time * 0.09f));
        return new float[] {along, lane + bend, 2 * Mth.sin(s * 5 - time * 0.009f), Math.max(0, light), 0.7f + 0.3f * Mth.sin(s * 31 + time * 0.03f)};
    }

    /** Kleine Sternschnuppen weit oben, nur Zierde. */
    private static void streaks(WeatherCell cell, PoseStack.Pose pose, VertexConsumer out, float height, float time, float t, int tail) {
        int count = 5 + cell.radius() / 8;
        for (int i = 0; i < count; i++) {
            float period = 34 + 23 * noise(i, 0, 3);
            float shifted = time + i * 17.3f;
            int round = Mth.floor(shifted / period);
            float f = shifted / period - round;
            if (f > 0.45f) {
                continue;
            }
            float progress = f / 0.45f;
            double x = (noise(i, round, 1) * 2 - 1) * cell.radius() * 1.2;
            double z = (noise(i, round, 2) * 2 - 1) * cell.radius() * 1.2;
            double y = height + 16 + noise(i, round, 4) * 16;
            double dx = 22;
            double dy = -9;
            double dz = 8;
            float alpha = t * Mth.sin(progress * Mth.PI);
            trail(pose, out, x + dx * progress, y + dy * progress, z + dz * progress, dx * 0.4, dy * 0.4, dz * 0.4, 0.14, argb(alpha, 0xFFEFCC), argb(0, tail));
        }
    }

    /** Schweif hinter einem Punkt, der sich mit (dx, dy, dz) bewegt. Zur Kamera gedreht. */
    private static void trail(PoseStack.Pose pose, VertexConsumer out, double x, double y, double z, double dx, double dy, double dz, double width, int head, int tail) {
        Matrix4f matrix = pose.pose();
        Vector3f a = matrix.transformPosition(new Vector3f((float) x, (float) y, (float) z));
        Vector3f b = matrix.transformPosition(new Vector3f((float) (x - dx), (float) (y - dy), (float) (z - dz)));
        Vector3f side = new Vector3f(b).sub(a).cross(new Vector3f(a).add(b));
        if (side.lengthSquared() < 1e-6f) {
            return;
        }
        side.normalize((float) Math.max(width, a.length() * 0.0022));
        out.addVertex(a.x - side.x, a.y - side.y, a.z - side.z).setColor(head);
        out.addVertex(a.x + side.x, a.y + side.y, a.z + side.z).setColor(head);
        out.addVertex(b.x, b.y, b.z).setColor(tail);
        out.addVertex(b.x, b.y, b.z).setColor(tail);
    }

    /** Helle Striche, die mit dem Wind vorbeiziehen. */
    private static void gusts(WeatherCell cell, PoseStack.Pose pose, VertexConsumer out, float time, float t) {
        int count = 10 + cell.radius() / 2;
        for (int i = 0; i < count; i++) {
            float period = 46 + 40 * noise(i, 0, 21);
            float shifted = time + i * 13.7f;
            int round = Mth.floor(shifted / period);
            float f = shifted / period - round;
            double z = (noise(i, round, 22) * 2 - 1) * cell.radius();
            double width = Math.sqrt(Math.max(0, cell.radius() * cell.radius() - z * z));
            double x = width - f * 2 * width;
            double y = 1 + noise(i, round, 23) * 20;
            float alpha = 0.34f * t * Mth.sin(f * Mth.PI);
            double previousX = x;
            double previousY = y;
            for (int s = 1; s <= 8; s++) {
                double nextX = x + s * 0.9;
                double nextY = y + 0.35 * Math.sin(nextX * 0.45 + i);
                float fade = 1 - s / 9f;
                strip(pose, out, previousX, previousY, nextX, nextY, z, 0.035, argb(alpha * Math.min(1, fade + 0.11f), 0xFFFFFF), argb(alpha * fade, 0xFFFFFF));
                previousX = nextX;
                previousY = nextY;
            }
        }
    }

    private static void strip(PoseStack.Pose pose, VertexConsumer out, double x0, double y0, double x1, double y1, double z, double half, int a, int b) {
        point(pose, out, x0, y0 - half, z, a);
        point(pose, out, x0, y0 + half, z, a);
        point(pose, out, x1, y1 + half, z, b);
        point(pose, out, x1, y1 - half, z, b);
        point(pose, out, x0, y0, z - half, a);
        point(pose, out, x0, y0, z + half, a);
        point(pose, out, x1, y1, z + half, b);
        point(pose, out, x1, y1, z - half, b);
    }

    /** Eine Sternschnuppe, die wirklich landet. */
    private static void meteor(MeteorPayload meteor, Vec3 camera, MultiBufferSource buffers, float age) {
        float f = age / Meteors.FALL_TICKS;
        PoseStack stack = new PoseStack();
        stack.translate(meteor.target().x - camera.x, meteor.target().y - camera.y, meteor.target().z - camera.z);
        PoseStack.Pose pose = stack.last();
        double angle = meteor.angle() * Math.PI * 2;
        double dx = Math.cos(angle) * -18;
        double dz = Math.sin(angle) * -18;
        double dy = -46;
        if (f < 1) {
            double back = f - 1;
            double x = dx * back;
            double y = dy * back;
            double z = dz * back;
            VertexConsumer haze = buffers.getBuffer(SkyTypes.HAZE);
            trail(pose, haze, x, y, z, dx * 0.24, dy * 0.24, dz * 0.24, 0.5, argb(0.75f, 0xFF7A2E), argb(0, 0xFF4A1E));
            trail(pose, haze, x, y, z, dx * 0.15, dy * 0.15, dz * 0.15, 0.26, argb(1, 0xFFF1C8), argb(0, 0xFFC45A));
            glow(pose, buffers.getBuffer(SkyTypes.LIGHT), x, y, z, 1.6f, argb(0.8f, 0xFFB45A));
        } else {
            float fade = Math.max(0, 1 - (age - Meteors.FALL_TICKS) / 8);
            glow(pose, buffers.getBuffer(SkyTypes.LIGHT), 0, 0.4, 0, 1.5f + 3 * (1 - fade), argb(fade, 0xFFB45A));
        }
    }

    /** Weiche Lichtscheibe, zur Kamera gedreht. */
    private static void glow(PoseStack.Pose pose, VertexConsumer out, double x, double y, double z, float radius, int color) {
        Vector3f center = pose.pose().transformPosition(new Vector3f((float) x, (float) y, (float) z));
        Vector3f right = new Vector3f(center).cross(0, 1, 0);
        if (right.lengthSquared() < 1e-6f) {
            return;
        }
        right.normalize();
        Vector3f up = new Vector3f(right).cross(center).normalize();
        int parts = 16;
        for (int i = 0; i < parts; i++) {
            float a = Mth.TWO_PI * i / parts;
            float b = Mth.TWO_PI * (i + 1) / parts;
            out.addVertex(center.x, center.y, center.z).setColor(color);
            rim(out, center, right, up, a, radius, color);
            rim(out, center, right, up, b, radius, color);
            out.addVertex(center.x, center.y, center.z).setColor(color);
        }
    }

    private static void rim(VertexConsumer out, Vector3f center, Vector3f right, Vector3f up, float angle, float radius, int color) {
        float c = Mth.cos(angle) * radius;
        float s = Mth.sin(angle) * radius;
        out.addVertex(center.x + right.x * c + up.x * s, center.y + right.y * c + up.y * s, center.z + right.z * c + up.z * s).setColor(color & 0xFFFFFF);
    }

    // ---------------------------------------------------------------- Teilchen

    /** Kleine Teilchen rund um den Spieler, einmal pro Tick. */
    static void particles(ClientLevel level, Vec3 eye) {
        WeatherCell cell = Weathers.at(Weathers.all(level), eye.x, eye.z);
        if (cell == null) {
            return;
        }
        RandomSource random = level.random;
        Weather weather = cell.weather();
        double x = eye.x + (random.nextDouble() - 0.5) * 24;
        double z = eye.z + (random.nextDouble() - 0.5) * 24;
        double y = eye.y - 3 + random.nextDouble() * 9;
        if (!cell.covers(x, z) || !level.canSeeSky(BlockPos.containing(x, y, z))) {
            return;
        }
        if (weather.contains(Weather.GHOST) && random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.SOUL, x, y, z, 0, 0.02, 0);
        } else if (weather == Weather.RAINBOW && random.nextInt(3) == 0 || weather == Weather.GOLD && random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.WAX_ON, x, y, z, 0, 0, 0);
        } else if (weather == Weather.SUN && random.nextInt(5) == 0) {
            level.addParticle(ParticleTypes.WAX_ON, x, y, z, 0, 0.2, 0);
        } else if (weather == Weather.SOLAR && random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y, z, 0, 0.1, 0);
        }
        // Regen soll man auch hören und auf dem Boden sehen.
        if (weather.contains(Weather.RAIN) && Look.of(weather).fall() == Look.Fall.RAIN) {
            for (int i = 0; i < 4; i++) {
                int px = Mth.floor(eye.x) + random.nextInt(17) - 8;
                int pz = Mth.floor(eye.z) + random.nextInt(17) - 8;
                BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(px, 0, pz));
                if (cell.covers(px, pz) && Math.abs(ground.getY() - eye.y) < 10) {
                    level.addParticle(ParticleTypes.RAIN, px + random.nextDouble(), ground.getY() + 0.05, pz + random.nextDouble(), 0, 0, 0);
                    if (random.nextInt(24) == 0) {
                        level.playLocalSound(ground, net.minecraft.sounds.SoundEvents.WEATHER_RAIN, net.minecraft.sounds.SoundSource.WEATHER, 0.15f, 1, false);
                    }
                }
            }
        }
    }
}
