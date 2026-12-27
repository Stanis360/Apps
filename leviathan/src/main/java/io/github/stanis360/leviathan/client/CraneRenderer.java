package io.github.stanis360.leviathan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.leviathan.block.CraneEntity;
import io.github.stanis360.leviathan.block.CraneEntity.Phase;
import io.github.stanis360.leviathan.body.Body;
import io.github.stanis360.leviathan.entity.LeviathanEntity;
import io.github.stanis360.leviathan.logic.LevMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Zeichnet Ausleger, Trommel, Kette und die wilden Leviathane darunter. */
final class CraneRenderer implements BlockEntityRenderer<CraneEntity> {
    /** Weiter weg sieht man die wilden Tiere ohnehin kaum. */
    private static final double WILD_DISTANCE = 128;

    @Override
    public void render(CraneEntity crane, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = crane.getLevel();
        if (level == null) {
            return;
        }
        BlockPos home = crane.getBlockPos();
        double time = level.getGameTime() + partialTick;
        int bright = LevelRenderer.getLightColor(level, home.above(2));
        VertexConsumer metal = buffers.getBuffer(Metal.TYPE);
        Vec3 origin = Vec3.atLowerCornerOf(home);
        double length = crane.armLength();
        Vec3 tip = crane.tip(length).subtract(origin);
        frame(crane, partialTick, pose, metal, tip, bright);
        rigging(crane, partialTick, pose, buffers, metal, origin, tip, time, bright);
        if (Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(Vec3.atCenterOf(home)) < WILD_DISTANCE) {
            wild(crane, pose, origin, time);
        }
    }

    private static void frame(CraneEntity crane, float partialTick, PoseStack pose, VertexConsumer metal, Vec3 tip, int light) {
        // Im gedrehten Raum zeigt der Ausleger nach +z.
        double reach = Math.hypot(tip.x - 0.5, tip.z - 0.5);
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-crane.facing().toYRot()));
        float wide = 0.3f;
        Vec3[] base = {new Vec3(-wide, 1.25, -0.1), new Vec3(wide, 1.25, -0.1)};
        Vec3[] end = {new Vec3(-0.12, tip.y + 0.05, reach), new Vec3(0.12, tip.y + 0.05, reach)};
        for (int i = 0; i < 2; i++) {
            Metal.beam(pose, metal, Metal.WOOD, base[i], end[i], 0.09f, light);
            // Mast und Abspannung nach hinten
            Metal.beam(pose, metal, Metal.WOOD, new Vec3(i == 0 ? -wide : wide, 1.2, -0.25), new Vec3(i == 0 ? -0.16 : 0.16, 2.9, -0.35), 0.075f, light);
        }
        int struts = Math.max(2, (int) (reach / 0.9));
        for (int i = 1; i <= struts; i++) {
            double k = (i - 0.4) / struts;
            Metal.beam(pose, metal, Metal.STEEL, base[0].lerp(end[0], k), base[1].lerp(end[1], k), 0.045f, light);
        }
        Metal.box(pose.last(), metal, Metal.BRASS, 0.24f, 0.07f, 0.07f, 0, 2.9f, -0.35f, light);
        Vec3 top = new Vec3(0, 2.95, -0.35);
        Metal.beam(pose, metal, Metal.LINK, top, new Vec3(0, tip.y + 0.12, reach), 0.03f, light);
        Metal.beam(pose, metal, Metal.LINK, top, new Vec3(0, 0.4, -0.45), 0.03f, light);
        // Rolle an der Spitze
        pose.pushPose();
        pose.translate(0, tip.y, reach);
        Metal.drum(pose, metal, 0.06f, 0.2f, (float) crane.drum(partialTick) * 1.6f, light);
        Metal.box(pose.last(), metal, Metal.STEEL, 0.22f, 0.05f, 0.05f, 0, 0, 0, light);
        pose.popPose();
        // Laterne neben der Rolle
        Metal.box(pose.last(), metal, Metal.STEEL, 0.02f, 0.12f, 0.02f, 0.24f, (float) tip.y - 0.12f, (float) reach - 0.1f, light);
        Metal.box(pose.last(), metal, Metal.GLOW, 0.075f, 0.09f, 0.075f, 0.24f, (float) tip.y - 0.3f, (float) reach - 0.1f, LightTexture.FULL_BRIGHT);
        Metal.box(pose.last(), metal, Metal.STEEL, 0.09f, 0.02f, 0.09f, 0.24f, (float) tip.y - 0.2f, (float) reach - 0.1f, light);
        pose.pushPose();
        pose.translate(0, 0.86, 0);
        Metal.drum(pose, metal, 0.24f, 0.32f, (float) crane.drum(partialTick), light);
        Metal.box(pose.last(), metal, Metal.STEEL, 0.44f, 0.05f, 0.05f, 0, 0, 0, light);
        pose.mulPose(Axis.XP.rotationDegrees((float) crane.drum(partialTick) % 360));
        Metal.box(pose.last(), metal, Metal.STEEL, 0.03f, 0.05f, 0.2f, 0.46f, 0, 0.12f, light);
        Metal.box(pose.last(), metal, Metal.WOOD, 0.08f, 0.04f, 0.04f, 0.54f, 0, 0.28f, light);
        pose.popPose();
        // Kette von der Trommel über den Ausleger zur Rolle
        Metal.chain(pose, metal, new Vec3(0, 1.08, 0.2), new Vec3(0, tip.y + 0.16, reach - 0.05), 0, light);
        pose.popPose();
    }

    private static void rigging(CraneEntity crane, float partialTick, PoseStack pose, MultiBufferSource buffers, VertexConsumer metal,
                                Vec3 origin, Vec3 tip, double time, int bright) {
        int open = LightTexture.pack(LightTexture.block(bright), 15);
        LeviathanEntity body = crane.shownBody();
        Vec3 start = tip.add(0, -0.18, 0);
        if (body != null && crane.prey() != null && crane.phase().ordinal() >= Phase.BITE.ordinal()) {
            Body shape = body.species().body();
            Vec3 middle = body.getPosition(partialTick).subtract(origin);
            double v = body.voxel();
            // Zwei Gurte um den Bauch halten den Fang, die Kette teilt sich darüber.
            double height = (shape.top + 2) * v + 0.5;
            Vec3 knot = middle.add(0, Math.min(height, Math.max(0.4, start.y - middle.y - 0.3)), 0);
            Metal.chain(pose, metal, start, knot, 0, open);
            double apart = Math.min(shape.length() * 0.16, 10) * v;
            for (int i = -1; i <= 1; i += 2) {
                Vec3 along = LeviathanEntity.turn(body.getYRot(), 0, 0, i * apart);
                for (int side = -1; side <= 1; side += 2) {
                    Vec3 across = LeviathanEntity.turn(body.getYRot(), side * (shape.halfWidth + 0.4) * v, 0, 0);
                    Metal.beam(pose, metal, Metal.LEATHER, knot, middle.add(along).add(across), 0.05f, open);
                }
                strap(pose, metal, middle.add(along), body.getYRot(), (float) ((shape.halfWidth + 0.4) * v), (float) ((-shape.bottom + 0.4) * v), open);
            }
            Metal.knot(pose, metal, knot, open);
            return;
        }
        // Leerer Haken mit Köder
        double down = 0.7 + crane.lowered(partialTick) * LevMath.depth(crane.target().zone);
        double jerk = crane.phase() == Phase.BITE ? Math.sin(time * 1.9) * 0.35 : 0;
        Vec3 sway = new Vec3(Math.sin(time * 0.04) * 0.012 * down, jerk, Math.cos(time * 0.033) * 0.012 * down);
        Vec3 hook = start.add(sway).add(0, -down, 0);
        Metal.chain(pose, metal, start, hook, 0, open);
        hook(pose, metal, hook, open);
        ItemStack bait = crane.items().getStackInSlot(CraneEntity.BAIT_SLOT + crane.target().taste.ordinal());
        if (!bait.isEmpty()) {
            pose.pushPose();
            pose.translate(hook.x, hook.y - 0.62, hook.z);
            pose.mulPose(Axis.YP.rotationDegrees((float) (time * 2 % 360)));
            pose.scale(0.8f, 0.8f, 0.8f);
            Minecraft.getInstance().getItemRenderer().renderStatic(bait, ItemDisplayContext.GROUND, open, OverlayTexture.NO_OVERLAY, pose, buffers, crane.getLevel(), 0);
            pose.popPose();
        }
    }

    private static void strap(PoseStack pose, VertexConsumer out, Vec3 at, float yaw, float wide, float deep, int light) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        // Halbes Achteck unter dem Bauch
        double[][] points = {{-wide, 0}, {-wide * 0.98, -deep * 0.45}, {-wide * 0.6, -deep * 0.92}, {0, -deep * 1.03}, {wide * 0.6, -deep * 0.92}, {wide * 0.98, -deep * 0.45}, {wide, 0}};
        for (int i = 0; i + 1 < points.length; i++) {
            Metal.beam(pose, out, Metal.LEATHER, new Vec3(points[i][0], points[i][1], 0), new Vec3(points[i + 1][0], points[i + 1][1], 0), 0.07f, light);
        }
        pose.popPose();
    }

    private static void hook(PoseStack pose, VertexConsumer out, Vec3 at, int light) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        Metal.box(pose.last(), out, Metal.BRASS, 0.11f, 0.11f, 0.11f, 0, -0.08f, 0, light);
        Metal.box(pose.last(), out, Metal.TIP, 0.05f, 0.22f, 0.05f, 0, -0.36f, 0, light);
        for (int i = 0; i < 3; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(i * 120));
            Metal.box(pose.last(), out, Metal.TIP, 0.045f, 0.045f, 0.16f, 0, -0.56f, 0.14f, light);
            Metal.box(pose.last(), out, Metal.TIP, 0.04f, 0.13f, 0.04f, 0, -0.44f, 0.29f, light);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void wild(CraneEntity crane, PoseStack pose, Vec3 origin, double time) {
        int count = Swimmers.count(crane);
        for (int i = 0; i < count; i++) {
            if (i == 0 && crane.phase().ordinal() >= Phase.BITE.ordinal()) {
                continue;
            }
            Swimmers.Swimmer s = Swimmers.at(crane, i, time);
            CreatureMesh mesh = CreatureMesh.get(s.species(), 0, 1);
            if (mesh == null) {
                continue;
            }
            float voxel = (float) s.species().scale * s.size();
            pose.pushPose();
            pose.translate(s.position().x - origin.x, s.position().y - origin.y, s.position().z - origin.z);
            pose.mulPose(Axis.YP.rotationDegrees(-s.yaw()));
            pose.mulPose(Axis.ZP.rotationDegrees(s.roll()));
            pose.scale(voxel, voxel, voxel);
            mesh.draw(pose, s.swim(), false);
            pose.popPose();
        }
    }

    @Override
    public boolean shouldRenderOffScreen(CraneEntity crane) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 192;
    }

    @Override
    public AABB getRenderBoundingBox(CraneEntity crane) {
        return AABB.INFINITE;
    }
}
