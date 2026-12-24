package io.github.stanis360.beutegolem.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.beutegolem.Beutegolem;
import io.github.stanis360.beutegolem.block.GateBlock;
import io.github.stanis360.beutegolem.block.GateBlockEntity;
import io.github.stanis360.beutegolem.data.Area;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

/** Der schwebende Steinring und der Blick hindurch in das Gebiet, in dem der Golem gerade kämpft. */
final class GateRenderer implements BlockEntityRenderer<GateBlockEntity> {
    private static final int STONES = 16;
    private static final int SEGMENTS = 32;
    private static final float RING = 1.72f;
    private static final float DISC = 1.52f;
    private static final float CENTER = 2.12f;
    private static final float STONE = 0.46f;
    private static final RenderType SWIRL = RenderType.entityTranslucentEmissive(Beutegolem.id("textures/gate/swirl.png"));
    private static final Block[] SLEEPING = {Blocks.STONE_BRICKS, Blocks.COBBLESTONE, Blocks.CRACKED_STONE_BRICKS};
    private static final Block[][] STYLES = {
            {Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.MOSSY_COBBLESTONE, Blocks.CHISELED_STONE_BRICKS},
            {Blocks.RED_NETHER_BRICKS, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.NETHER_BRICKS, Blocks.GILDED_BLACKSTONE},
            {Blocks.END_STONE_BRICKS, Blocks.PURPUR_BLOCK, Blocks.END_STONE_BRICKS, Blocks.PURPUR_PILLAR}};
    private static final int[] COLORS = {0x9BE58A, 0xFF8A3C, 0xC79BFF};

    static int color(Area.World world) {
        return COLORS[world.ordinal()];
    }

    @Override
    public void render(GateBlockEntity gate, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (gate.getLevel() == null) {
            return;
        }
        float time = gate.getLevel().getGameTime() % 24000 + partialTick;
        boolean away = gate.phase() == GateBlockEntity.Phase.AWAY;
        Area.Active area = away || gate.phase() == GateBlockEntity.Phase.LEAVING ? gate.area(gate.tripArea()) : null;
        if (area == null && gate.hasGolem()) {
            area = gate.chosenArea();
        }
        pose.pushPose();
        pose.translate(0.5f, CENTER, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(-gate.getBlockState().getValue(GateBlock.FACING).toYRot()));
        ring(gate, area, time, pose, buffers, light, overlay);
        if (area != null) {
            boolean behind = isBehind(gate);
            if (behind) {
                pose.mulPose(Axis.YP.rotationDegrees(180));
            }
            Scene scene = away ? Scene.of(gate) : null;
            float distance = scene == null ? 0 : scene.distance(partialTick);
            // Leuchtende Flächen schreiben keine Tiefe, Shader malen sonst die Wolken darüber. Die feste Scheibe dahinter verhindert das.
            pose.pushPose();
            pose.translate(0, 0, -0.02f);
            window(RenderType.entityCutoutNoCull(area.picture()), away ? 255 : 120, distance, time, pose, buffers);
            pose.popPose();
            window(RenderType.entityTranslucentEmissive(area.picture()), away ? 255 : 120, distance, time, pose, buffers);
            if (scene != null) {
                pose.pushPose();
                pose.translate(0, -1.08f, 0.03f);
                pose.scale(0.5f, 0.5f, 0.06f);
                scene.draw(pose, buffers, partialTick, LightTexture.FULL_BRIGHT);
                pose.popPose();
            }
            swirl(color(area.area().world()), away ? 0.55f : 0.9f, time, pose, buffers);
        }
        pose.popPose();
    }

    private static boolean isBehind(GateBlockEntity gate) {
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(gate.getBlockPos().getCenter());
        return eye.dot(Vec3.atLowerCornerOf(gate.getBlockState().getValue(GateBlock.FACING).getNormal())) < 0;
    }

    private static void ring(GateBlockEntity gate, @Nullable Area.Active area, float time, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Block[] blocks = area == null ? SLEEPING : STYLES[area.area().world().ordinal()];
        float spin = gate.phase() == GateBlockEntity.Phase.AWAY ? time * 0.6f : 0;
        for (int i = 0; i < STONES; i++) {
            float angle = 360f * i / STONES + spin;
            float drift = gate.hasGolem() ? Mth.sin(time * 0.05f + i * 1.7f) * 0.035f : 0;
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(angle));
            pose.translate(0, RING + drift, 0);
            float size = STONE * (i % 4 == 0 ? 1.22f : 0.95f + 0.07f * (i % 3));
            pose.scale(size, size, size);
            pose.translate(-0.5f, -0.5f, -0.5f);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(blocks[(i * 7 + i / 3) % blocks.length].defaultBlockState(), pose, buffers,
                    light, overlay, ModelData.EMPTY, null);
            pose.popPose();
        }
    }

    /** Runder Ausschnitt aus dem Bild des Gebiets, der am Rand leicht wabert. */
    private static void window(RenderType type, int brightness, float distance, float time, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer out = buffers.getBuffer(type);
        PoseStack.Pose last = pose.last();
        float shift = distance / 170f;
        for (int i = 0; i < SEGMENTS; i += 2) {
            // Immer zwei Tortenstücke bilden ein Viereck.
            vertex(out, last, 0, 0, shift, time, brightness);
            for (int k = 0; k < 3; k++) {
                float angle = Mth.TWO_PI * (i + k) / SEGMENTS;
                vertex(out, last, Mth.cos(angle) * DISC, Mth.sin(angle) * DISC, shift, time, brightness);
            }
        }
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float x, float y, float shift, float time, int brightness) {
        float wave = Mth.sin(time * 0.09f + x * 3 + y * 2) * 0.012f;
        float u = 0.5f + x / DISC * 0.27f + shift + wave;
        float v = 0.5f - y / DISC * 0.46f + wave;
        out.addVertex(pose, x, y, 0).setColor(brightness, brightness, brightness, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 0, 1);
    }

    private static void swirl(int color, float alpha, float time, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer out = buffers.getBuffer(SWIRL);
        for (int layer = 0; layer < 2; layer++) {
            pose.pushPose();
            pose.translate(0, 0, 0.13f + layer * 0.02f);
            pose.mulPose(Axis.ZP.rotationDegrees(time * (layer == 0 ? 1.6f : -0.9f)));
            PoseStack.Pose last = pose.last();
            float r = DISC * (layer == 0 ? 1.02f : 0.98f);
            int a = (int) (255 * alpha * (layer == 0 ? 1 : 0.6f));
            for (int k = 0; k < 4; k++) {
                float x = k == 0 || k == 3 ? -1 : 1;
                float y = k < 2 ? -1 : 1;
                out.addVertex(last, x * r, y * r, 0).setColor(color >> 16 & 255, color >> 8 & 255, color & 255, a).setUv((x + 1) / 2, (1 - y) / 2)
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0, 0, 1);
            }
            pose.popPose();
        }
    }

    @Override
    public AABB getRenderBoundingBox(GateBlockEntity gate) {
        return new AABB(gate.getBlockPos()).inflate(1.8, 0, 1.8).expandTowards(0, 3.4, 0);
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
