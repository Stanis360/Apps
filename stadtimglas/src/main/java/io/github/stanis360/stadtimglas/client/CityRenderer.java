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
                sites.put(lot, site);
            } else {
                architect.lot(lot, type);
            }
        }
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
        GlassDome.draw(pose.last(), buffers.getBuffer(GLASS), radius, camX, camY, camZ, LightTexture.FULL_BRIGHT, night);
        pose.popPose();
    }

    private static void draw(CityMesh mesh, PoseStack.Pose pose, VertexConsumer out, int light, float camX, float camY, float camZ,
                             boolean near, float night, float scaleY) {
        mesh.draw(pose, out, Layer.MAIN, light, camX, camY, camZ, scaleY);
        mesh.draw(pose, out, Layer.GLOW, LightTexture.FULL_BRIGHT, camX, camY, camZ, scaleY);
        if (near) {
            mesh.draw(pose, out, Layer.DETAIL, light, camX, camY, camZ, scaleY);
        }
        if (night > 0) {
            int glow = LightTexture.pack(15, Math.max(LightTexture.sky(light), (int) (15 * night)));
            mesh.draw(pose, out, Layer.WINDOWS, glow, camX, camY, camZ, scaleY);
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
        smoke(mesh.chimneys, pose.last(), out, radius, time, light);
        mills(mesh.mills, pose, out, time, light);
        if (city.poweredShare() > 0) {
            sparks(mesh.sparks, pose.last(), out, time);
        }
        if (tier >= 3) {
            tram(pose, out, radius, time, light, night);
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
            int puffs = big ? 5 : 3;
            for (int i = 0; i < puffs; i++) {
                float age = (time * (big ? 0.012f : 0.009f) + i / (float) puffs + hash(c, 10) % 100 / 100f) % 1;
                float size = (big ? 0.055f : 0.03f) * Mth.sin((float) Math.PI * Math.min(1, age * 0.9f + 0.1f)) + 0.006f;
                float x = spot.x() + age * age * 0.12f + Mth.sin(age * 9 + c) * 0.012f;
                float y = spot.y() + age * (big ? 0.42f : 0.22f);
                float z = spot.z() + Mth.cos(age * 7 + c) * 0.012f;
                if (x * x + y * y + z * z > (radius - 0.12f) * (radius - 0.12f)) {
                    continue;
                }
                int shade = big ? (int) (110 + age * 90) : (int) (190 + age * 40);
                cube(pose, out, Architect.PLAIN, 0xFF000000 | shade << 16 | shade << 8 | shade, x, y, z, size, size, size, light);
            }
        }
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
