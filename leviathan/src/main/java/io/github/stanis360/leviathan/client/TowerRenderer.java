package io.github.stanis360.leviathan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.leviathan.block.CraneEntity;
import io.github.stanis360.leviathan.block.TowerEntity;
import io.github.stanis360.leviathan.data.SpeciesOres;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Dreht den Turm zum Ziel und zeichnet Schuss, Kette und den Erzbrocken auf dem Rückweg. */
final class TowerRenderer implements BlockEntityRenderer<TowerEntity> {
    private static final Vec3 PIVOT = new Vec3(0.5, 1.3, 0.5);

    @Override
    public void render(TowerEntity tower, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = tower.getLevel();
        if (level == null) {
            return;
        }
        double time = level.getGameTime() + partialTick;
        int bright = LevelRenderer.getLightColor(level, tower.getBlockPos().above(2));
        Vec3 origin = Vec3.atLowerCornerOf(tower.getBlockPos());
        VertexConsumer metal = buffers.getBuffer(Metal.TYPE);
        double age = time - tower.shotTime();
        boolean flying = age >= 0 && age < TowerEntity.SHOT_TICKS;
        Vec3 aim = Vec3.atLowerCornerOf(tower.facing().getNormal()).add(0, -0.45, 0);
        Swimmers.Swimmer prey = null;
        CraneEntity crane = tower.cranePos() != null && level.getBlockEntity(tower.cranePos()) instanceof CraneEntity c ? c : null;
        if (crane != null && Swimmers.count(crane) > 0) {
            // Zwischen den Schüssen verfolgt der Turm schon das nächste Tier.
            int index = Math.floorMod(tower.shotTarget(), Swimmers.count(crane));
            prey = Swimmers.at(crane, index, flying ? tower.shotTime() + TowerEntity.SHOT_TICKS / 2.0 : time);
            aim = prey.position().subtract(origin).subtract(PIVOT);
        }
        pose.pushPose();
        pose.translate(PIVOT.x, PIVOT.y, PIVOT.z);
        pose.pushPose();
        Metal.aim(pose, aim);
        double recoil = flying && age < 6 ? (6 - age) * 0.04 : 0;
        pose.translate(0, 0, -recoil);
        launcher(pose, metal, tower.mark(), bright);
        if (!flying) {
            pose.translate(0, 0.12, 0.95);
            Metal.harpoon(pose, metal, bright);
        }
        pose.popPose();
        if (flying && prey != null) {
            double k = age / TowerEntity.SHOT_TICKS;
            double out = k < 0.5 ? Math.sqrt(k * 2) : 1 - Math.pow(k * 2 - 1, 1.4);
            Vec3 tip = aim.scale(out);
            int open = LightTexture.pack(LightTexture.block(bright), 15);
            Metal.chain(pose, metal, aim.normalize().scale(0.6), tip, k < 0.5 ? 0 : aim.length() * 0.05 * (1 - out), open);
            pose.pushPose();
            pose.translate(tip.x, tip.y, tip.z);
            Metal.aim(pose, aim);
            Metal.harpoon(pose, metal, open);
            List<SpeciesOres.Ore> ores = SpeciesOres.client(prey.species().bit());
            if (k > 0.5 && !ores.isEmpty()) {
                float size = 0.4f + tower.mark() * 0.12f;
                pose.scale(size, size, size);
                pose.mulPose(Axis.YP.rotationDegrees((float) (time * 9 % 360)));
                pose.translate(-0.5, -0.5, -0.5);
                Minecraft.getInstance().getBlockRenderer().renderSingleBlock(ores.get(tower.shotTarget() % ores.size()).block().defaultBlockState(),
                        pose, buffers, open, OverlayTexture.NO_OVERLAY);
            }
            pose.popPose();
        }
        pose.popPose();
    }

    private static void launcher(PoseStack pose, VertexConsumer out, int mark, int light) {
        PoseStack.Pose p = pose.last();
        int body = mark == 1 ? Metal.WOOD : mark == 2 ? Metal.STEEL : Metal.BRASS;
        Metal.box(p, out, body, 0.14f, 0.1f, 0.62f, 0, 0, 0.15f, light);
        Metal.box(p, out, Metal.STEEL, 0.05f, 0.05f, 0.6f, -0.13f, 0.12f, 0.2f, light);
        Metal.box(p, out, Metal.STEEL, 0.05f, 0.05f, 0.6f, 0.13f, 0.12f, 0.2f, light);
        // Bogenarme, bei höheren Stufen mehrere hintereinander
        for (int i = 0; i < Math.min(3, mark); i++) {
            for (int side = -1; side <= 1; side += 2) {
                pose.pushPose();
                pose.translate(side * 0.12, 0.05, 0.62 - i * 0.26);
                pose.mulPose(Axis.YP.rotationDegrees(side * 24));
                Metal.box(pose.last(), out, Metal.BRASS, 0.32f, 0.045f, 0.055f, side * 0.3f, 0, 0, light);
                pose.popPose();
            }
        }
        if (mark >= 3) {
            Metal.box(p, out, Metal.GLOW, 0.06f, 0.06f, 0.3f, 0, -0.13f, 0.15f, LightTexture.FULL_BRIGHT);
        }
        pose.pushPose();
        pose.translate(0, -0.02, -0.42);
        Metal.drum(pose, out, 0.13f, 0.2f, 0, light);
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(TowerEntity tower) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public AABB getRenderBoundingBox(TowerEntity tower) {
        return AABB.INFINITE;
    }
}
