package io.github.stanis360.leviathan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.leviathan.block.DockEntity;
import io.github.stanis360.leviathan.body.Body;
import io.github.stanis360.leviathan.entity.LeviathanEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Lose Kette vom Poller zum Halsband. */
final class DockRenderer implements BlockEntityRenderer<DockEntity> {
    @Override
    public void render(DockEntity dock, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = dock.getLevel();
        LeviathanEntity body = dock.shownBody();
        if (level == null || body == null || body.isVehicle()) {
            return;
        }
        Body shape = body.species().body();
        Vec3 origin = Vec3.atLowerCornerOf(dock.getBlockPos());
        Vec3 start = new Vec3(0.5, 0.86, 0.5);
        Vec3 middle = body.getPosition(partialTick).subtract(origin);
        // An der Flanke, die dem Poller am nächsten liegt.
        double v = body.voxel();
        Vec3 left = middle.add(LeviathanEntity.turn(body.getYRot(), shape.halfWidth * 0.85 * v, shape.top * 0.35 * v, 0));
        Vec3 right = middle.add(LeviathanEntity.turn(body.getYRot(), -shape.halfWidth * 0.85 * v, shape.top * 0.35 * v, 0));
        Vec3 end = left.distanceToSqr(start) < right.distanceToSqr(start) ? left : right;
        if (end.distanceTo(start) > 60) {
            return;
        }
        int bright = LightTexture.pack(LightTexture.block(LevelRenderer.getLightColor(level, dock.getBlockPos().above())), 15);
        VertexConsumer metal = buffers.getBuffer(Metal.TYPE);
        Metal.chain(pose, metal, start, end, Math.min(1.2, end.distanceTo(start) * 0.12), bright);
        Metal.knot(pose, metal, end, bright);
    }

    @Override
    public boolean shouldRenderOffScreen(DockEntity dock) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public AABB getRenderBoundingBox(DockEntity dock) {
        return AABB.INFINITE;
    }
}
