package io.github.stanis360.stadtimglas.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.stadtimglas.CityConfig;
import io.github.stanis360.stadtimglas.StadtImGlas;
import io.github.stanis360.stadtimglas.block.CityBlockEntity;
import io.github.stanis360.stadtimglas.client.CityMesh.Layer;
import io.github.stanis360.stadtimglas.client.CityMesh.Spot;
import io.github.stanis360.stadtimglas.logic.BuildingType;
import io.github.stanis360.stadtimglas.logic.CityGrid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Zeichnet die Stadt. Häuser und Straßen liegen fertig berechnet bereit, nur das Leben darin entsteht jedes Bild neu. */
final class CityRenderer implements BlockEntityRenderer<CityBlockEntity> {
    private static final RenderType SOLID = RenderType.entityCutout(StadtImGlas.id("textures/entity/city.png"));
    /** Schreibt keine Tiefe, sonst verdecken sich Kuppel und Spiegelung gegenseitig in Streifen. */
    private static final RenderType GLASS = RenderType.entityTranslucentEmissive(StadtImGlas.id("textures/entity/city.png"));
    /** Für Rauch und Wolken. */
    private static final RenderType SOFT = RenderType.entityTranslucentCull(StadtImGlas.id("textures/entity/city.png"));
    private static final int VIEW_DISTANCE = 128;
    private static final int[] CLOTHES = {0xFFE8703A, 0xFF3F7FD0, 0xFFD84848, 0xFF58A846, 0xFFE8C040, 0xFF8A5CC0, 0xFFE8E8E8, 0xFF40A8A0};
    private static final int[] HAIR = {0xFF4A2E1C, 0xFF2A2320, 0xFFC89048, 0xFF8A4A28};
    private static final int SKIN = 0xFFF0C09A;

    /** Fertige Bilder für einen Bauzustand der Stadt. */
    private record Look(int hash, CityMesh mesh, Map<Integer, CityMesh> sites) {}

    private final ItemRenderer items;

    CityRenderer(BlockEntityRendererProvider.Context context) {
        items = context.getItemRenderer();
    }

    private static Look look(CityBlockEntity city) {
        int hash = city.lookHash();
        if (city.clientMesh instanceof Look look && look.hash == hash) {
            return look;
        }
        int tier = city.tier();
        CityMesh mesh = new CityMesh();
        Architect architect = new Architect(mesh, tier);
        architect.ground();
        architect.townHall();
        architect.lamps();
        Map<Integer, CityMesh> sites = new HashMap<>();
        for (int lot : CityGrid.lots(tier)) {
            BuildingType type = city.building(lot);
            if (type != null && city.sites().containsKey(lot)) {
                CityMesh site = new CityMesh();
                new Architect(site, tier).lot(lot, type);
                site.bake();
                sites.put(lot, site);
            } else {
                architect.lot(lot, type);
            }
        }
        mesh.bake();
        Look look = new Look(hash, mesh, sites);
        city.clientMesh = look;
        return look;
    }

    @Override
    public void render(CityBlockEntity city, float partialTick, PoseStack pose, MultiBufferSource buffers, int unused, int overlay) {
        Level level = city.getLevel();
        if (level == null) {
            return;
        }
        Look look = look(city);
        BlockPos core = city.getBlockPos();
        float radius = (float) CityGrid.radius(city.tier());
        // Das Licht kommt von der Oberseite der Kuppel, dort steht nichts davor.
        int light = LevelRenderer.getLightColor(level, core.above());
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        float camX = (float) (camera.x - core.getX() - 0.5);
        float camY = (float) (camera.y - core.getY() - 1);
        float camZ = (float) (camera.z - core.getZ() - 0.5);
        float distance = Mth.sqrt(camX * camX + camY * camY + camZ * camZ) - radius;
        boolean near = distance < CityConfig.DETAIL_DISTANCE.get();
        float time = level.getGameTime() % 24000 + partialTick;
        float night = night(level, partialTick);

        pose.pushPose();
        pose.translate(0.5, 1, 0.5);
        PoseStack.Pose last = pose.last();
        VertexConsumer out = buffers.getBuffer(SOLID);
        draw(look.mesh, last, out, light, camX, camY, camZ, near, night, 1);
        look.sites.forEach((lot, mesh) -> {
            float progress = city.progress(lot, partialTick);
            draw(mesh, last, out, light, camX, camY, camZ, near, 0, Math.max(0.02f, progress));
            if (progress < 1) {
                site(pose, out, city.tier(), lot, progress, time, light);
            }
        });
        if (near && CityConfig.SHOW_LIFE.get()) {
            life(city, look.mesh, pose, buffers, radius, time, light, night);
        }
        ships(city, pose, buffers.getBuffer(SOLID), radius, time, light);
        if (near && CityConfig.SHOW_LIFE.get()) {
            VertexConsumer soft = buffers.getBuffer(SOFT);
            smoke(look.mesh.chimneys, pose.last(), soft, radius, time, light);
            if (city.tier() >= 3) {
                clouds(pose.last(), soft, city.tier(), radius, time, light, level.getRainLevel(partialTick), night);
            }
        }
        if (near && night > 0) {
            look.mesh.draw(pose.last(), buffers.getBuffer(GLASS), Layer.HALO, LightTexture.FULL_BRIGHT, camX, camY, camZ, 1, night);
        }
        GlassDome.draw(pose.last(), buffers.getBuffer(GLASS), radius, camX, camY, camZ, LightTexture.FULL_BRIGHT, night);
        pose.popPose();
    }

    private static void draw(CityMesh mesh, PoseStack.Pose pose, VertexConsumer out, int light, float camX, float camY, float camZ,
                             boolean near, float night, float scaleY) {
        mesh.draw(pose, out, Layer.MAIN, light, camX, camY, camZ, scaleY, 1);
        mesh.draw(pose, out, Layer.GLOW, LightTexture.FULL_BRIGHT, camX, camY, camZ, scaleY, 1);
        if (near) {
            mesh.draw(pose, out, Layer.DETAIL, light, camX, camY, camZ, scaleY, 1);
        }
        if (night > 0) {
            int glow = LightTexture.pack(15, Math.max(LightTexture.sky(light), (int) (15 * night)));
            mesh.draw(pose, out, Layer.WINDOWS, glow, camX, camY, camZ, scaleY, 1);
        }
    }

    /** 0 am Tag, 1 in der Nacht. */
    private static float night(Level level, float partialTick) {
        if (!level.dimensionType().hasSkyLight()) {
            return 1;
        }
        return Mth.clamp(0.75f - Mth.cos(level.getTimeOfDay(partialTick) * Mth.TWO_PI) * 2, 0, 1);
    }

    // ---------------------------------------------------------------- Bewegung

    private static void cube(PoseStack.Pose pose, VertexConsumer out, int tile, int color, float x, float y, float z, float w, float h, float d, int light) {
        float x0 = x - w / 2;
        float x1 = x + w / 2;
        float y1 = y + h;
        float z0 = z - d / 2;
        float z1 = z + d / 2;
        face(pose, out, tile, color, light, 0, 0, 1, x0, y, z1, x1, y, z1, x1, y1, z1, x0, y1, z1);
        face(pose, out, tile, color, light, 0, 0, -1, x1, y, z0, x0, y, z0, x0, y1, z0, x1, y1, z0);
        face(pose, out, tile, color, light, 1, 0, 0, x1, y, z1, x1, y, z0, x1, y1, z0, x1, y1, z1);
        face(pose, out, tile, color, light, -1, 0, 0, x0, y, z0, x0, y, z1, x0, y1, z1, x0, y1, z0);
        face(pose, out, tile, color, light, 0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        face(pose, out, tile, color, light, 0, -1, 0, x0, y, z0, x1, y, z0, x1, y, z1, x0, y, z1);
    }

    private static void face(PoseStack.Pose pose, VertexConsumer out, int tile, int color, int light, float nx, float ny, float nz, float... c) {
        for (int i = 0; i < 4; i++) {
            float u = (tile % 8 + (i == 0 || i == 3 ? 0.02f : 0.98f)) / 8;
            float v = (tile / 8 + (i < 2 ? 0.98f : 0.02f)) / 8;
            out.addVertex(pose, c[i * 3], c[i * 3 + 1], c[i * 3 + 2]).setColor(color).setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        }
    }

    /** Weicher Klotz für Rauch und Wolken: überall gleich hell beleuchtet, nur unten etwas dunkler. */
    private static void puff(PoseStack.Pose pose, VertexConsumer out, int color, float x, float y, float z, float w, float h, float d, int light) {
        float x0 = x - w / 2;
        float x1 = x + w / 2;
        float y1 = y + h;
        float z0 = z - d / 2;
        float z1 = z + d / 2;
        int side = color & 0xFF000000 | (int) ((color >> 16 & 255) * 0.95f) << 16 | (int) ((color >> 8 & 255) * 0.96f) << 8 | (int) ((color & 255) * 0.98f);
        int below = color & 0xFF000000 | (int) ((color >> 16 & 255) * 0.86f) << 16 | (int) ((color >> 8 & 255) * 0.89f) << 8 | (int) ((color & 255) * 0.94f);
        face(pose, out, Architect.PLAIN, side, light, 0, 1, 0, x0, y, z1, x1, y, z1, x1, y1, z1, x0, y1, z1);
        face(pose, out, Architect.PLAIN, side, light, 0, 1, 0, x1, y, z0, x0, y, z0, x0, y1, z0, x1, y1, z0);
        face(pose, out, Architect.PLAIN, side, light, 0, 1, 0, x1, y, z1, x1, y, z0, x1, y1, z0, x1, y1, z1);
        face(pose, out, Architect.PLAIN, side, light, 0, 1, 0, x0, y, z0, x0, y, z1, x0, y1, z1, x0, y1, z0);
        face(pose, out, Architect.PLAIN, color, light, 0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        face(pose, out, Architect.PLAIN, below, light, 0, 1, 0, x0, y, z0, x1, y, z0, x1, y, z1, x0, y, z1);
    }

    private static int hash(int i, int salt) {
        int h = (i * 0x9E3779B1) ^ (salt * 0x85EBCA6B);
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        return (h ^ h >>> 13) & 0x7FFFFFFF;
    }

    /** Gerüst und Kran, solange gebaut wird. */
    private static void site(PoseStack pose, VertexConsumer out, int tier, int lot, float progress, float time, int light) {
        float half = (float) CityGrid.cell(tier) / 2 - 0.03f;
        float top = (float) Math.min(CityGrid.headroom(tier, lot) - 0.02, 0.35 + progress * 0.3);
        pose.pushPose();
        pose.translate(CityGrid.center(tier, CityGrid.column(lot)), 0, CityGrid.center(tier, CityGrid.row(lot)));
        PoseStack.Pose p = pose.last();
        for (float y = 0.012f; y < top - 0.05f; y += 0.2f) {
            float y1 = Math.min(top, y + 0.2f);
            face(p, out, Architect.SCAFFOLD, -1, light, 0, 0, 1, -half, y, half, half, y, half, half, y1, half, -half, y1, half);
            face(p, out, Architect.SCAFFOLD, -1, light, 0, 0, -1, half, y, -half, -half, y, -half, -half, y1, -half, half, y1, -half);
            face(p, out, Architect.SCAFFOLD, -1, light, 1, 0, 0, half, y, half, half, y, -half, half, y1, -half, half, y1, half);
            face(p, out, Architect.SCAFFOLD, -1, light, -1, 0, 0, -half, y, -half, -half, y, half, -half, y1, half, -half, y1, -half);
        }
        cube(p, out, Architect.PLAIN, 0xFFF2B93A, -half, 0, -half, 0.03f, top + 0.05f, 0.03f, light);
        pose.translate(-half, top + 0.05, -half);
        pose.mulPose(Axis.YP.rotation(-0.78f + Mth.sin(time * 0.05f) * 0.6f));
        p = pose.last();
        cube(p, out, Architect.PLAIN, 0xFFF2B93A, 0.12f, 0, 0, 0.36f, 0.022f, 0.022f, light);
        float rope = 0.08f + 0.05f * Mth.sin(time * 0.11f);
        cube(p, out, Architect.PLAIN, 0xFF333333, 0.24f, -rope, 0, 0.006f, rope, 0.006f, light);
        cube(p, out, Architect.CRATE, -1, 0.24f, -rope - 0.05f, 0, 0.05f, 0.05f, 0.05f, light);
        pose.popPose();
    }

    private void life(CityBlockEntity city, CityMesh mesh, PoseStack pose, MultiBufferSource buffers, float radius, float time, int light, float night) {
        int tier = city.tier();
        VertexConsumer out = buffers.getBuffer(SOLID);
        mills(mesh.mills, pose, out, time, light);
        if (city.poweredShare() > 0) {
            sparks(mesh.sparks, pose.last(), out, time);
        }
        if (tier >= 3) {
            tram(pose, out, radius, time, light, night);
            for (int i = 0; i < tier * 3 - 5; i++) {
                car(pose, out, tier, i, time, light, night);
            }
        }
        float rain = city.getLevel().getRainLevel(1);
        if (rain > 0.1f) {
            snow(pose.last(), out, tier, radius, time, light, rain);
        } else if (night < 0.5f) {
            birds(pose, out, tier, radius, time, light);
        }
        if (night > 0.3f) {
            fireflies(pose.last(), out, tier, radius, time);
        }
        if (city.joyful()) {
            fireworks(pose.last(), out, tier, radius, time);
        }
        // Nachts sind weniger Leute unterwegs.
        int walkers = (int) (Math.min(city.population(), 8 + tier * 14) * (1 - 0.6 * night));
        for (int i = 0; i < walkers; i++) {
            walker(pose, out, tier, i, time, light);
        }
        List<ItemStack> goods = city.goods();
        int carts = goods.isEmpty() ? 0 : Math.min(goods.size() * tier, 10);
        for (int i = 0; i < carts; i++) {
            cart(pose, buffers, tier, i, goods.get(i % goods.size()), time, light, city.getLevel());
        }
    }

    /** Setzt die Pose auf einen Punkt einer Straße. Wer hier läuft, pendelt zwischen den beiden Enden. */
    private static void onStreet(PoseStack pose, int tier, int seed, float time, float speed, float side) {
        int lines = tier + (tier == 5 ? 0 : 1);
        int line = hash(seed, 1) % Math.max(1, (lines + 1) / 2) * 2;
        double at = CityGrid.center(tier, line) + CityGrid.cell(tier) / 2 + CityGrid.ROAD / 2;
        double r = CityGrid.radius(tier) - 0.26;
        if (at > r - 0.15) {
            at = CityGrid.cell(tier) / 2 + CityGrid.ROAD / 2;
        }
        double half = Math.sqrt(r * r - at * at);
        double way = (time * speed + hash(seed, 2) % 1000 / 1000.0 * half * 4) % (half * 4);
        boolean back = way > half * 2;
        double along = back ? half * 3 - way : way - half;
        double across = (hash(seed, 3) % 2 == 0 ? at : -at) + (back ? -side : side);
        boolean turned = hash(seed, 4) % 2 == 0;
        pose.translate(turned ? across : along, 0.008, turned ? along : across);
        float yaw = turned ? (back ? 180 : 0) : (back ? 270 : 90);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
    }

    private static void walker(PoseStack pose, VertexConsumer out, int tier, int i, float time, int light) {
        float speed = 0.006f + hash(i, 5) % 100 * 0.00005f;
        pose.pushPose();
        onStreet(pose, tier, i, time, speed, 0.045f + hash(i, 6) % 3 * 0.008f);
        float step = Mth.sin(time * 0.6f + i);
        PoseStack.Pose p = pose.last();
        int clothes = CLOTHES[hash(i, 7) % CLOTHES.length];
        float hop = Math.abs(step) * 0.006f;
        cube(p, out, Architect.PLAIN, 0xFF35406A, -0.009f, 0, step * 0.012f, 0.015f, 0.04f, 0.018f, light);
        cube(p, out, Architect.PLAIN, 0xFF35406A, 0.009f, 0, -step * 0.012f, 0.015f, 0.04f, 0.018f, light);
        cube(p, out, Architect.PLAIN, clothes, 0, 0.038f + hop, 0, 0.042f, 0.045f, 0.026f, light);
        cube(p, out, Architect.PLAIN, SKIN, 0, 0.083f + hop, 0, 0.034f, 0.024f, 0.034f, light);
        cube(p, out, Architect.PLAIN, HAIR[hash(i, 8) % HAIR.length], 0, 0.105f + hop, -0.002f, 0.037f, 0.013f, 0.037f, light);
        pose.popPose();
    }

    /** Karren mit der Ware, die gerade hergestellt wird. */
    private void cart(PoseStack pose, MultiBufferSource buffers, int tier, int i, ItemStack good, float time, int light, Level level) {
        pose.pushPose();
        onStreet(pose, tier, 1000 + i, time, 0.0085f, 0.032f);
        PoseStack.Pose p = pose.last();
        VertexConsumer out = buffers.getBuffer(SOLID);
        cube(p, out, Architect.OAK, -1, 0, 0.03f, 0, 0.075f, 0.022f, 0.12f, light);
        for (int w = 0; w < 4; w++) {
            cube(p, out, Architect.LOG, -1, w % 2 == 0 ? -0.042f : 0.042f, 0, w < 2 ? -0.04f : 0.04f, 0.012f, 0.036f, 0.036f, light);
        }
        // Der Karrenzieher
        cube(p, out, Architect.PLAIN, 0xFF35406A, 0, 0, 0.11f, 0.034f, 0.04f, 0.02f, light);
        cube(p, out, Architect.PLAIN, CLOTHES[i % CLOTHES.length], 0, 0.038f, 0.11f, 0.042f, 0.045f, 0.026f, light);
        cube(p, out, Architect.PLAIN, SKIN, 0, 0.083f, 0.11f, 0.034f, 0.03f, 0.034f, light);
        pose.translate(0, 0.055 + 0.055, 0);
        pose.scale(0.12f, 0.12f, 0.12f);
        items.renderStatic(good, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, level, 0);
        pose.popPose();
    }

    private static void smoke(List<Spot> chimneys, PoseStack.Pose pose, VertexConsumer out, float radius, float time, int light) {
        for (int c = 0; c < chimneys.size(); c++) {
            Spot spot = chimneys.get(c);
            boolean big = spot.kind() == 1;
            if (!big && hash(c, 9) % 3 != 0) {
                continue;
            }
            int puffs = big ? 9 : 5;
            for (int i = 0; i < puffs; i++) {
                float age = (time * (big ? 0.012f : 0.009f) + i / (float) puffs + hash(c, 10) % 100 / 100f) % 1;
                // Der Rauch quillt auf und wird dabei dünner.
                float size = (big ? 0.035f : 0.02f) + (big ? 0.075f : 0.04f) * age;
                int alpha = (int) (200 * Math.min(1, age * 8) * (1 - age) * (big ? 1 : 0.7f));
                float x = spot.x() + age * age * 0.12f + Mth.sin(age * 9 + c) * 0.012f;
                float y = spot.y() + age * (big ? 0.42f : 0.22f);
                float z = spot.z() + Mth.cos(age * 7 + c) * 0.012f;
                if (x * x + y * y + z * z > (radius - 0.12f) * (radius - 0.12f)) {
                    continue;
                }
                int shade = big ? (int) (95 + age * 110) : (int) (205 + age * 40);
                puff(pose, out, alpha << 24 | shade << 16 | shade << 8 | shade, x, y, z, size, size, size, light);
            }
        }
    }

    /** Ein paar flache Wolken ziehen oben unter dem Glas. */
    private static void clouds(PoseStack.Pose pose, VertexConsumer out, int tier, float radius, float time, int light, float rain, float night) {
        int clouds = tier * 2 - 2;
        int gray = (int) (255 - rain * 70 - night * 110);
        for (int c = 0; c < clouds; c++) {
            float y = radius * (0.74f + hash(c, 31) % 100 * 0.0013f);
            float r = Mth.sqrt(radius * radius - y * y) * (0.35f + hash(c, 32) % 100 * 0.0035f);
            float angle = time * 0.0009f * (1 + hash(c, 33) % 3 * 0.3f) + c * Mth.TWO_PI / clouds;
            float x = Mth.cos(angle) * r;
            float z = Mth.sin(angle) * r;
            float s = 0.08f + 0.04f * tier;
            for (int i = 0; i < 4; i++) {
                float w = s * (1.7f - i * 0.25f + hash(c * 7 + i, 34) % 100 * 0.006f);
                float dx = i == 0 ? 0 : (hash(c * 7 + i, 35) % 100 / 50f - 1) * s * 1.2f;
                float dz = i == 0 ? 0 : (hash(c * 7 + i, 36) % 100 / 50f - 1) * s * 0.7f;
                puff(pose, out, 0xD0000000 | gray << 16 | gray << 8 | Math.min(255, gray + 6),
                        x + dx, y + (i == 0 ? 0 : 0.004f * i + s * 0.12f * (i % 2)), z + dz, w, s * (i == 0 ? 0.4f : 0.5f), w * 0.7f, light);
            }
        }
    }

    /** Regnet es draußen, schneit es unter dem Glas. */
    private static void snow(PoseStack.Pose pose, VertexConsumer out, int tier, float radius, float time, int light, float rain) {
        int flakes = (int) (90 * tier * rain);
        for (int i = 0; i < flakes; i++) {
            float angle = hash(i, 41) % 6283 / 1000f;
            float r = radius * 0.95f * Mth.sqrt(hash(i, 42) % 1000 / 1000f);
            float top = Mth.sqrt(radius * radius - r * r) * 0.97f;
            float fall = (time * (0.010f + hash(i, 43) % 10 * 0.0006f) / Math.max(0.3f, top) + hash(i, 44) % 1000 / 1000f) % 1;
            float size = 0.011f + hash(i, 45) % 3 * 0.004f;
            cube(pose, out, Architect.PLAIN, -1, Mth.cos(angle) * r * 0.97f + Mth.sin(time * 0.05f + i) * 0.03f, top * (1 - fall),
                    Mth.sin(angle) * r * 0.97f + Mth.cos(time * 0.04f + i) * 0.03f, size, size, size, light);
        }
    }

    /** Ein kleiner Vogelschwarm kreist um das Rathaus. */
    private static void birds(PoseStack pose, VertexConsumer out, int tier, float radius, float time, int light) {
        for (int i = 0; i < 3 + tier; i++) {
            float r = radius * 0.48f + (i % 3 - 1) * 0.1f;
            float angle = -time * 0.013f / (0.5f + r * 0.3f) - (i + 1) / 2 * 0.11f / r;
            float y = radius * 0.66f + Mth.sin(time * 0.03f + i * 0.8f) * 0.05f + i % 2 * 0.05f;
            pose.pushPose();
            pose.translate(Mth.cos(angle) * r, y, Mth.sin(angle) * r);
            pose.mulPose(Axis.YP.rotation(-angle));
            cube(pose.last(), out, Architect.PLAIN, 0xFFF4F4F4, 0, 0, 0, 0.014f, 0.012f, 0.045f, light);
            float flap = Mth.sin(time * 0.55f + i * 1.7f) * 0.7f;
            for (int side = -1; side <= 1; side += 2) {
                pose.pushPose();
                pose.mulPose(Axis.ZP.rotation(side * flap));
                cube(pose.last(), out, Architect.PLAIN, 0xFFD8DCE4, side * 0.028f, 0.006f, 0, 0.046f, 0.004f, 0.022f, light);
                pose.popPose();
            }
            pose.popPose();
        }
    }

    private static void fireflies(PoseStack.Pose pose, VertexConsumer out, int tier, float radius, float time) {
        for (int i = 0; i < 12 * tier; i++) {
            float blink = Mth.sin(time * 0.05f + hash(i, 51) % 628 / 100f);
            if (blink < 0.1f) {
                continue;
            }
            float angle = hash(i, 52) % 6283 / 1000f + Mth.sin(time * 0.006f + i) * 0.08f;
            float r = radius * (0.62f + hash(i, 53) % 100 * 0.0028f);
            float size = 0.012f * blink + 0.002f;
            cube(pose, out, Architect.PLAIN, 0xFFE4FF7A, Mth.cos(angle) * r, 0.1f + hash(i, 54) % 100 * 0.0018f + Mth.sin(time * 0.02f + i * 2) * 0.04f,
                    Mth.sin(angle) * r, size, size, size, LightTexture.FULL_BRIGHT);
        }
    }

    /** Nach einem erfüllten Wunsch feiern die Leute. */
    private static void fireworks(PoseStack.Pose pose, VertexConsumer out, int tier, float radius, float time) {
        int length = 60;
        for (int rocket = 0; rocket < 1 + tier; rocket++) {
            float clock = time + rocket * 23;
            int shot = (int) (clock / length);
            float age = clock % length / length;
            int seed = shot * 13 + rocket;
            float angle = hash(seed, 61) % 6283 / 1000f;
            float r = radius * 0.45f * (hash(seed, 62) % 100 / 100f);
            float x = Mth.cos(angle) * r;
            float z = Mth.sin(angle) * r;
            float top = radius * (0.6f + hash(seed, 63) % 100 * 0.0016f);
            int color = CLOTHES[hash(seed, 64) % 6];
            if (age < 0.35f) {
                float y = top * Mth.sin(age / 0.35f * Mth.HALF_PI);
                for (int i = 0; i < 4; i++) {
                    cube(pose, out, Architect.PLAIN, i == 0 ? 0xFFFFFFFF : 0xFFFFC860, x, y - i * 0.04f, z, 0.018f - i * 0.003f, 0.03f, 0.018f - i * 0.003f, LightTexture.FULL_BRIGHT);
                }
                continue;
            }
            float burst = (age - 0.35f) / 0.65f;
            float spread = radius * 0.2f * (1 - (1 - burst) * (1 - burst) * (1 - burst));
            float size = (0.022f + tier * 0.007f) * (1 - burst * burst);
            for (int i = 0; i < 42; i++) {
                float up = 1 - 2 * (i + 0.5f) / 42;
                float flat = Mth.sqrt(1 - up * up);
                float around = i * 2.39996f;
                for (int trail = 0; trail < 2; trail++) {
                    float s = spread * (1 - trail * 0.2f);
                    cube(pose, out, Architect.PLAIN, trail == 0 ? color : 0xFFFFF0C0, x + Mth.cos(around) * flat * s, top + up * s - burst * burst * 0.12f,
                            z + Mth.sin(around) * flat * s, size * (1 - trail * 0.45f), size * (1 - trail * 0.45f), size * (1 - trail * 0.45f), LightTexture.FULL_BRIGHT);
                }
            }
        }
    }

    private static void car(PoseStack pose, VertexConsumer out, int tier, int i, float time, int light, float night) {
        pose.pushPose();
        onStreet(pose, tier, 2000 + i, time, 0.018f + hash(i, 71) % 5 * 0.0015f, 0.032f);
        PoseStack.Pose p = pose.last();
        int paint = CLOTHES[hash(i, 72) % CLOTHES.length];
        for (int w = 0; w < 4; w++) {
            cube(p, out, Architect.PLAIN, 0xFF24262C, w % 2 == 0 ? -0.022f : 0.022f, 0, w < 2 ? -0.03f : 0.03f, 0.01f, 0.018f, 0.02f, light);
        }
        cube(p, out, Architect.PLAIN, paint, 0, 0.009f, 0, 0.048f, 0.02f, 0.105f, light);
        cube(p, out, Architect.PLAIN, 0xFFB4D4E4, 0, 0.029f, -0.006f, 0.04f, 0.015f, 0.056f, light);
        cube(p, out, Architect.PLAIN, paint, 0, 0.044f, -0.006f, 0.042f, 0.005f, 0.05f, light);
        int lamp = night > 0.2f ? LightTexture.FULL_BRIGHT : light;
        for (int side = -1; side <= 1; side += 2) {
            cube(p, out, Architect.PLAIN, 0xFFFFF4C8, side * 0.016f, 0.015f, 0.053f, 0.01f, 0.008f, 0.004f, lamp);
            cube(p, out, Architect.PLAIN, 0xFFE83A30, side * 0.016f, 0.015f, -0.053f, 0.01f, 0.008f, 0.004f, lamp);
        }
        pose.popPose();
    }

    private static void mills(List<Spot> mills, PoseStack pose, VertexConsumer out, float time, int light) {
        for (Spot mill : mills) {
            pose.pushPose();
            pose.translate(mill.x(), mill.y(), mill.z());
            pose.mulPose(Axis.YP.rotationDegrees(mill.kind() * -90));
            pose.mulPose(Axis.ZP.rotation(time * 0.05f));
            cube(pose.last(), out, Architect.LOG, -1, 0, -0.015f, 0, 0.03f, 0.03f, 0.03f, light);
            for (int i = 0; i < 4; i++) {
                cube(pose.last(), out, Architect.LOG, -1, 0, 0, 0.012f, 0.012f, 0.19f, 0.008f, light);
                cube(pose.last(), out, Architect.PLAIN, 0xFFF7F0E0, 0.02f, 0.04f, 0.012f, 0.045f, 0.145f, 0.005f, light);
                pose.mulPose(Axis.ZP.rotationDegrees(90));
            }
            pose.popPose();
        }
    }

    /** Kleine Blitze zwischen den Spulen des Kraftwerks. */
    private static void sparks(List<Spot> tips, PoseStack.Pose pose, VertexConsumer out, float time) {
        int beat = (int) (time / 2);
        for (int i = 0; i + 1 < tips.size(); i += 2) {
            if (hash(beat / 3, i + 20) % 3 != 0) {
                continue;
            }
            Spot a = tips.get(i);
            Spot b = tips.get(i + 1);
            for (int s = 1; s < 10; s++) {
                float f = s / 10f;
                float jitter = (hash(beat * 11 + s, i) % 100 / 100f - 0.5f) * 0.06f;
                cube(pose, out, Architect.CYAN, -1, Mth.lerp(f, a.x(), b.x()), a.y() + jitter, Mth.lerp(f, a.z(), b.z()) + jitter * 0.5f,
                        0.022f, 0.016f, 0.022f, LightTexture.FULL_BRIGHT);
            }
        }
    }

    /** Eine kleine Bahn fährt am Rand im Kreis. */
    private static void tram(PoseStack pose, VertexConsumer out, float radius, float time, int light, float night) {
        float r = radius - 0.15f;
        for (int train = 0; train < 2; train++) {
            for (int car = 0; car < 3; car++) {
                float angle = time * 0.018f / r + train * Mth.PI - car * 0.21f / r;
                pose.pushPose();
                pose.translate(Mth.cos(angle) * r, 0.012, Mth.sin(angle) * r);
                pose.mulPose(Axis.YP.rotation(-angle));
                PoseStack.Pose p = pose.last();
                int body = train == 0 ? 0xFFD2433A : 0xFF3A78C8;
                cube(p, out, Architect.METAL, -1, 0, 0, 0, 0.07f, 0.02f, 0.17f, light);
                cube(p, out, Architect.PLAIN, body, 0, 0.02f, 0, 0.085f, 0.035f, 0.185f, light);
                cube(p, out, Architect.PLAIN, night > 0.2f ? 0xFFFFE6A0 : 0xFFBFE0F0, 0, 0.055f, 0, 0.08f, 0.03f, 0.175f,
                        night > 0.2f ? LightTexture.FULL_BRIGHT : light);
                cube(p, out, Architect.PLAIN, 0xFFF4F0E6, 0, 0.085f, 0, 0.09f, 0.014f, 0.19f, light);
                pose.popPose();
            }
        }
    }

    /** Luftschiffe pendeln zwischen Städten, die miteinander handeln. */
    private static void ships(CityBlockEntity city, PoseStack pose, VertexConsumer out, float radius, float time, int light) {
        BlockPos from = city.getBlockPos();
        int n = 0;
        for (BlockPos to : city.partners()) {
            float dx = to.getX() - from.getX();
            float dy = to.getY() - from.getY();
            float dz = to.getZ() - from.getZ();
            float length = Math.max(1, Mth.sqrt(dx * dx + dz * dz));
            float f = (time * 0.05f / length + n++ * 0.37f) % 2;
            boolean back = f > 1;
            float t = back ? 2 - f : f;
            float side = back ? 0.7f : -0.7f;
            pose.pushPose();
            pose.translate(dx * t - dz / length * side, radius + 0.7 + dy * t + Mth.sin(t * Mth.PI) * 2 + Mth.sin(time * 0.06f) * 0.05,
                    dz * t + dx / length * side);
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(dx, dz) + (back ? Mth.PI : 0)));
            PoseStack.Pose p = pose.last();
            cube(p, out, Architect.RED_AWNING, -1, 0, 0.22f, 0, 0.36f, 0.34f, 0.8f, light);
            cube(p, out, Architect.RED_AWNING, -1, 0, 0.28f, 0, 0.26f, 0.22f, 1.02f, light);
            cube(p, out, Architect.RED_AWNING, -1, 0, 0.17f, 0, 0.24f, 0.44f, 0.6f, light);
            cube(p, out, Architect.OAK, -1, 0, 0, 0, 0.16f, 0.11f, 0.38f, light);
            cube(p, out, Architect.CRATE, -1, 0, 0.1f, -0.08f, 0.09f, 0.07f, 0.09f, light);
            cube(p, out, Architect.BRASS, -1, 0, 0.36f, -0.52f, 0.02f, 0.26f, 0.16f, light);
            cube(p, out, Architect.BRASS, -1, 0, 0.37f, -0.52f, 0.3f, 0.02f, 0.16f, light);
            pose.popPose();
        }
    }

    // ---------------------------------------------------------------- Sichtbarkeit

    @Override
    public boolean shouldRenderOffScreen(CityBlockEntity city) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public AABB getRenderBoundingBox(CityBlockEntity city) {
        double r = CityGrid.radius(city.tier());
        Vec3 c = city.getBlockPos().getCenter();
        AABB box = new AABB(c.x - r, c.y - 0.5, c.z - r, c.x + r, c.y + r + 1, c.z + r);
        for (BlockPos partner : city.partners()) {
            box = box.minmax(new AABB(partner).inflate(1).expandTowards(0, r + 4, 0));
        }
        return box;
    }
}
