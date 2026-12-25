package io.github.stanis360.ameisenstaat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.ameisenstaat.Ameisenstaat;
import io.github.stanis360.ameisenstaat.block.Cell;
import io.github.stanis360.ameisenstaat.block.NestBlockEntity;
import io.github.stanis360.ameisenstaat.logic.Queen;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Zeichnet das Innere der ganzen Wand auf einmal, vom Block der Königin aus. */
final class NestRenderer implements BlockEntityRenderer<NestBlockEntity> {
    private static final RenderType EARTH = RenderType.entityCutout(Ameisenstaat.id("textures/entity/nest.png"));
    private static final RenderType PANE = RenderType.entityTranslucentCull(Ameisenstaat.id("textures/entity/pane.png"));
    /** So hell ist es in den Gängen mindestens, sonst sieht man abends nichts mehr. */
    private static final int GLOW = 11;
    private static final float GLASS = 15.5f / 16;
    private static final int ANT_RANGE = 40;
    private static final int LOAD_RANGE = 14;

    static final class View {
        WallMesh mesh;
        int fingerprint;
        final AntSim sim = new AntSim();
        final Map<Integer, Integer> light = new HashMap<>();
        long lightTime;
    }

    static View view(NestBlockEntity nest) {
        View view = nest.view instanceof View known ? known : new View();
        nest.view = view;
        int fingerprint = WallMesh.fingerprint(nest);
        if (view.mesh == null || view.fingerprint != fingerprint) {
            view.mesh = new WallMesh(nest);
            view.fingerprint = fingerprint;
        }
        return view;
    }

    @Override
    public void render(NestBlockEntity nest, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = nest.getLevel();
        if (level == null) {
            return;
        }
        View view = view(nest);
        long time = level.getGameTime();
        if (time / 10 != view.lightTime) {
            view.lightTime = time / 10;
            view.light.clear();
        }
        Direction facing = nest.facing();
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        pose.pushPose();
        pose.translate(0.5f, 0, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        pose.translate(-0.5f, 0, -0.5f);
        // Kamera im Raster der Wand
        Vec3 d = eye.subtract(Vec3.atBottomCenterOf(nest.getBlockPos()));
        Vector3f local = d.toVector3f().rotateY((float) Math.toRadians(facing.toYRot())).add(0.5f, 0, 0.5f);
        WallMesh.Light lights = key -> view.light.computeIfAbsent(key, k -> {
            int outside = LevelRenderer.getLightColor(level, nest.posOf(k).relative(facing));
            return LightTexture.pack(Math.max(GLOW, LightTexture.block(outside)), LightTexture.sky(outside));
        });
        view.mesh.draw(pose.last(), buffers.getBuffer(EARTH), lights, local.x, local.y, local.z);
        // Von hinten sieht man nur Holz, da muss sich niemand bewegen.
        if (local.z > 0.2f) {
            float x = Math.clamp(local.x, nest.left(), nest.right() + 1);
            float y = Math.clamp(local.y, nest.bottom(), nest.top() + 1);
            double distance = local.distance(x, y, 0.8f);
            if (distance < ANT_RANGE) {
                view.sim.update(nest, time);
                ants(nest, view, partialTick, pose, buffers, lights, distance);
            }
            glass(nest, pose.last(), buffers.getBuffer(PANE), lights);
        }
        pose.popPose();
    }

    private static void glass(NestBlockEntity nest, PoseStack.Pose pose, VertexConsumer out, WallMesh.Light lights) {
        for (int key : nest.linked()) {
            int x = Cell.keyX(key);
            int y = Cell.keyY(key);
            int light = lights.at(key);
            for (int i = 0; i < 4; i++) {
                int u = i == 1 || i == 2 ? 1 : 0;
                int v = i / 2;
                out.addVertex(pose, x + u, y + v, GLASS).setColor(0xFFFFFFFF).setUv(u, 1 - v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                        .setNormal(pose, 0, 0, 1);
            }
        }
    }

    private static void ants(NestBlockEntity nest, View view, float partialTick, PoseStack pose, MultiBufferSource buffers, WallMesh.Light lights, double distance) {
        Queen queen = nest.queen();
        int body = AntModel.body(queen);
        int belly = AntModel.belly(queen);
        VertexConsumer out = buffers.getBuffer(EARTH);
        for (AntSim.Ant ant : view.sim.ants) {
            float x = Mth.lerp(partialTick, ant.oldX, ant.x);
            float y = Mth.lerp(partialTick, ant.oldY, ant.y);
            place(pose, x, y, angle(ant, partialTick), 0.62f * ant.size, WallMesh.FRONT - 5);
            AntModel.ant(pose.last(), out, lights.at(ant.cell), body, belly, Mth.lerp(partialTick, ant.oldWalked, ant.walked), 0);
            pose.popPose();
        }
        if (queen != null && nest.flightSeconds() == 0) {
            queen(nest, queen, pose, out, lights, partialTick);
        }
        if (distance > LOAD_RANGE) {
            return;
        }
        var items = Minecraft.getInstance().getItemRenderer();
        for (AntSim.Ant ant : view.sim.ants) {
            if (!ant.load.isEmpty()) {
                float x = Mth.lerp(partialTick, ant.oldX, ant.x);
                float y = Mth.lerp(partialTick, ant.oldY, ant.y);
                float angle = angle(ant, partialTick);
                pose.pushPose();
                pose.translate((x + Mth.cos(angle) * 1.1f) / 16, (y + Mth.sin(angle) * 1.1f) / 16, (WallMesh.FRONT - 3.4f) / 16);
                pose.scale(0.13f, 0.13f, 0.06f);
                items.renderStatic(ant.load, ItemDisplayContext.GUI, lights.at(ant.cell), OverlayTexture.NO_OVERLAY, pose, buffers, nest.getLevel(), 0);
                pose.popPose();
            }
        }
    }

    private static float angle(AntSim.Ant ant, float partialTick) {
        return ant.oldAngle + (ant.angle - ant.oldAngle) * partialTick;
    }

    private static void place(PoseStack pose, float x, float y, float angle, float size, float z) {
        pose.pushPose();
        pose.translate(x / 16, y / 16, z / 16);
        pose.mulPose(Axis.ZP.rotation(angle));
        pose.scale(size / 16, size / 16, size / 16);
    }

    private static void queen(NestBlockEntity nest, Queen queen, PoseStack pose, VertexConsumer out, WallMesh.Light lights, float partialTick) {
        float time = nest.getLevel().getGameTime() % 24000 + partialTick;
        float swell = 0.55f + 0.12f * Mth.sin(time * 0.08f) + nest.level() * 0.08f;
        // Sie liegt schräg auf ihrem Lager und schaut den Betrachter an.
        place(pose, 9.2f, 7.4f, 0.12f + 0.05f * Mth.sin(time * 0.05f), 1.75f, WallMesh.FRONT - 4.5f);
        int light = lights.at(Cell.key(0, 0));
        AntModel.queen(pose.last(), out, light, AntModel.body(queen), AntModel.belly(queen), Mth.sin(time * 0.06f) * 0.6f, swell);
        if (queen.empress()) {
            AntModel.crown(pose.last(), out, light);
        }
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(NestBlockEntity nest) {
        BlockPos a = nest.posOf(Cell.key(nest.left(), nest.bottom()));
        BlockPos b = nest.posOf(Cell.key(nest.right(), nest.top()));
        return AABB.encapsulatingFullBlocks(a, b);
    }

    @Override
    public boolean shouldRenderOffScreen(NestBlockEntity nest) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 80;
    }

    @Override
    public boolean shouldRender(NestBlockEntity nest, Vec3 camera) {
        return Vec3.atCenterOf(nest.getBlockPos()).closerThan(camera, getViewDistance() + nest.linked().size());
    }
}
