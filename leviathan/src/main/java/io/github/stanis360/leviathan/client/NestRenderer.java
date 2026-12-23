package io.github.stanis360.leviathan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.leviathan.ModContent;
import io.github.stanis360.leviathan.block.NestEntity;
import io.github.stanis360.leviathan.body.Body;
import io.github.stanis360.leviathan.body.Species;
import io.github.stanis360.leviathan.data.Creature;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Das Ei im Nest. Die Eltern kreisen als Miniaturen darum. */
final class NestRenderer implements BlockEntityRenderer<NestEntity> {
    /** Schichten des Eis: halbe Breite und Höhe. */
    private static final float[][] EGG = {{0.13f, 0.05f}, {0.19f, 0.1f}, {0.215f, 0.16f}, {0.18f, 0.1f}, {0.13f, 0.07f}, {0.07f, 0.04f}};

    @Override
    public void render(NestEntity nest, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = nest.getLevel();
        if (level == null) {
            return;
        }
        double time = level.getGameTime() + partialTick;
        Creature first = nest.parent(NestEntity.FIRST_SLOT);
        Creature second = nest.parent(NestEntity.SECOND_SLOT);
        if (first != null) {
            circle(first, pose, time, 0, 1.15);
        }
        if (second != null) {
            circle(second, pose, time, Math.PI, 1.55);
        }
        Creature child = nest.child();
        if (child != null) {
            // Das Jungtier schwebt über der Schale.
            pose.pushPose();
            pose.translate(0.5, 1.0 + Math.sin(time * 0.07) * 0.06, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees((float) (time * 1.5 % 360)));
            draw(child.species(), child.lineage(), pose, 1.0f, (float) time * 0.16f);
            pose.popPose();
        } else if (first != null && second != null) {
            egg(nest, first.species(), second.species(), pose, buffers, time, LevelRenderer.getLightColor(level, nest.getBlockPos().above()));
        }
    }

    private static void egg(NestEntity nest, Species a, Species b, PoseStack pose, MultiBufferSource buffers, double time, int light) {
        float ripe = (float) nest.progress();
        BlockState shell = ModContent.SKIN.get("scales_" + a.skin).get().defaultBlockState();
        BlockState band = ModContent.SKIN.get("scales_" + b.skin).get().defaultBlockState();
        BlockState glow = ModContent.SKIN.get("glow_" + a.glow).get().defaultBlockState();
        pose.pushPose();
        pose.translate(0.5, 0.3, 0.5);
        // Je reifer, desto größer und unruhiger.
        float size = 0.75f + ripe * 0.55f;
        pose.scale(size, size, size);
        pose.mulPose(Axis.ZP.rotationDegrees((float) Math.sin(time * 0.5) * ripe * ripe * 7));
        float y = 0;
        for (int i = 0; i < EGG.length; i++) {
            float half = EGG[i][0];
            float high = EGG[i][1];
            boolean lit = i == 3 && ripe > 0.25f;
            pose.pushPose();
            pose.translate(-half, y, -half);
            pose.scale(half * 2, high, half * 2);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(lit ? glow : i % 2 == 0 ? shell : band, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
            y += high;
        }
        pose.popPose();
    }

    private static void circle(Creature creature, PoseStack pose, double time, double offset, double radius) {
        double angle = time * 0.022 + offset;
        pose.pushPose();
        pose.translate(0.5 + Math.cos(angle) * radius, 1.45 + Math.sin(time * 0.05 + offset) * 0.15, 0.5 + Math.sin(angle) * radius);
        pose.mulPose(Axis.YP.rotation((float) -Math.atan2(Math.sin(angle), Math.cos(angle))));
        draw(creature.species(), creature.lineage(), pose, 1.1f, (float) (time * 0.16 + offset));
        pose.popPose();
    }

    /** Zeichnet das Tier so verkleinert, dass es {@code length} Blöcke lang ist. */
    static void draw(Species species, int lineage, PoseStack pose, float length, float swim) {
        CreatureMesh mesh = CreatureMesh.get(species, lineage, 1);
        if (mesh != null) {
            Body body = species.body();
            float scale = length / Math.max(Math.max(body.length(), Mth.lerp(0.5f, body.length(), body.span * 2)), body.top - body.low);
            pose.scale(scale, scale, scale);
            mesh.draw(pose, swim, false);
        }
    }

    @Override
    public AABB getRenderBoundingBox(NestEntity nest) {
        return new AABB(nest.getBlockPos()).inflate(3);
    }
}
