package io.github.stanis360.traumaquarium.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.traumaquarium.ReefConfig;
import io.github.stanis360.traumaquarium.block.HeartBlockEntity;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Zeichnet das Leuchten der Perle und alles, was im Becken lebt. */
public final class HeartRenderer implements BlockEntityRenderer<HeartBlockEntity> {
    private static final Map<HeartBlockEntity, ReefView> VIEWS = new WeakHashMap<>();
    private static final int PEARL = 0xFFB3DC;
    private static final int PEARL_LIGHT = 9;

    static ReefView view(HeartBlockEntity heart) {
        return VIEWS.computeIfAbsent(heart, ReefView::new);
    }

    @Override
    public void render(HeartBlockEntity heart, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = heart.getLevel();
        if (level == null) {
            return;
        }
        float time = level.getGameTime() % 1_000_000 + partialTick;
        BlockPos origin = heart.getBlockPos();
        if (ReefConfig.SHOW_FISH.get()) {
            ReefView view = view(heart);
            view.update(level.getGameTime());
            int bright = brightness(level, view);
            VertexConsumer out = buffers.getBuffer(VoxelMesh.TYPE);
            for (ReefView.Colony colony : view.colonies()) {
                VoxelMesh mesh = VoxelMesh.of("coral_" + colony.coral().id());
                pose.pushPose();
                pose.translate(colony.at().x - origin.getX(), colony.at().y - origin.getY(), colony.at().z - origin.getZ());
                pose.scale(colony.size(), colony.size(), colony.size());
                pose.mulPose(Axis.YP.rotationDegrees(colony.turn()));
                pose.translate(0, mesh.height / 2, 0);
                mesh.draw(pose, out, bright, 0, false);
                pose.popPose();
            }
            for (ReefView.Swimmer fish : view.fish()) {
                Vec3 at = fish.before.lerp(fish.pos, partialTick);
                pose.pushPose();
                pose.translate(at.x - origin.getX(), at.y - origin.getY(), at.z - origin.getZ());
                pose.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, fish.yawBefore, fish.yaw)));
                pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTick, fish.pitchBefore, fish.pitch)));
                pose.scale(fish.scale, fish.scale, fish.scale);
                fish.mesh.draw(pose, out, bright, time + fish.phase, false);
                pose.popPose();
            }
        }
        if (heart.places() > 0 && !heart.asleep()) {
            float beat = 0.5f + 0.5f * Mth.sin(time * 0.08f);
            pose.pushPose();
            pose.translate(0.5, 0.42, 0.5);
            Glow.spark(pose, buffers, 0.75f + 0.15f * beat, PEARL, 0.35f + 0.2f * beat);
            pose.popPose();
        }
    }

    /** Wasser schluckt Licht. Damit die Farben auch am Boden leuchten, gilt im ganzen Becken das Licht darüber, nachts der Schein der Perle. */
    private static int brightness(Level level, ReefView view) {
        Vec3 middle = view.bounds().getCenter();
        BlockPos above = BlockPos.containing(middle.x, view.bounds().maxY + 0.5, middle.z);
        return LightTexture.pack(Math.max(PEARL_LIGHT, level.getBrightness(LightLayer.BLOCK, above)), level.getBrightness(LightLayer.SKY, above));
    }

    @Override
    public boolean shouldRenderOffScreen(HeartBlockEntity heart) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return ReefConfig.FISH_DISTANCE.get();
    }

    @Override
    public AABB getRenderBoundingBox(HeartBlockEntity heart) {
        return view(heart).bounds().inflate(1);
    }
}
