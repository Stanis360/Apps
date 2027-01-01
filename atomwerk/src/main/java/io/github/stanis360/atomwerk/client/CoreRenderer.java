package io.github.stanis360.atomwerk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.atomwerk.Content;
import io.github.stanis360.atomwerk.Element;
import io.github.stanis360.atomwerk.hall.CoreEntity;
import io.github.stanis360.atomwerk.hall.CoreEntity.Phase;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.FastColor;
import net.minecraft.world.phys.AABB;

/** Teilchen auf der Kreisbahn, der Countdown, der Knall und danach eine kleine Galaxie. */
final class CoreRenderer implements BlockEntityRenderer<CoreEntity> {
    private static final float RADIUS = 6.03F;
    private static final int STARS = 420;

    @Override
    public void render(CoreEntity core, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float time = core.getLevel().getGameTime() % 72_000 + partial;
        float age = core.getLevel().getGameTime() - core.since + partial;
        VertexConsumer out = buffers.getBuffer(Draw.WHITE);
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        Phase phase = core.phase();
        if (phase == Phase.BUILD) {
            for (BlockPos p : CoreEntity.CIRCLE) {
                if (!core.getLevel().getBlockState(core.getBlockPos().offset(p)).is(Content.MAGNET.get())) {
                    float r = 0.16F + 0.03F * (float) Math.sin(time * 0.15);
                    Draw.cube(out, pose.last(), p.getX(), 0.4F, p.getZ(), r, 0x26BEB4, LightTexture.FULL_BRIGHT);
                }
            }
        } else {
            float run = phase == Phase.COUNTDOWN ? age * 2 + age * age * 0.05F : time * (phase == Phase.LOAD ? 1.5F : 3);
            particles(out, pose, core, run, phase == Phase.LOAD ? 42 : 126);
        }
        pose.translate(0, 2, 0);
        if (phase == Phase.BORN) {
            galaxy(out, pose, time, age);
        } else {
            float charge = phase == Phase.BUILD ? 0 : phase == Phase.LOAD ? 0.35F * core.energy() / CoreEntity.ENERGY : 0.35F;
            float r = 0.12F + charge;
            if (phase == Phase.COUNTDOWN) {
                // Erst wächst die Kugel, dann fällt sie in sich zusammen.
                r = age < CoreEntity.COUNTDOWN - 40 ? 0.47F + age * 0.006F : Math.max(0.05F, 1.67F - (age - CoreEntity.COUNTDOWN + 40) * 0.042F);
            }
            ball(out, pose, r, time * (phase == Phase.COUNTDOWN ? 12 : 2), phase == Phase.BUILD ? 0x3A4A58 : FastColor.ARGB32.lerp(charge / 0.35F, 0x2A6E78, 0xF4FFFF));
        }
        pose.popPose();
    }

    private static void particles(VertexConsumer out, PoseStack pose, CoreEntity core, float run, int count) {
        for (int i = 0; i < count; i++) {
            Element e = Element.ALL[i % Element.COUNT];
            boolean other = i / Element.COUNT % 2 == 1;
            double a = Math.toRadians(360.0 * i / count + (other ? -run : run));
            Draw.cube(out, pose.last(), (float) Math.cos(a) * RADIUS, other ? 0.82F : 0.94F, (float) Math.sin(a) * RADIUS, 0.075F, e.color, LightTexture.FULL_BRIGHT);
        }
    }

    /** Drei ineinander gedrehte Würfel sehen aus der Ferne wie eine Kugel aus. */
    private static void ball(VertexConsumer out, PoseStack pose, float r, float angle, int color) {
        pose.pushPose();
        for (int i = 0; i < 3; i++) {
            pose.mulPose(Axis.YP.rotationDegrees(angle + 30 * i));
            pose.mulPose(Axis.XP.rotationDegrees(45 + angle * 0.3F));
            Draw.cube(out, pose.last(), 0, 0, 0, r, FastColor.ARGB32.lerp(i * 0.12F, color, 0xFFFFFF), LightTexture.FULL_BRIGHT);
        }
        pose.popPose();
    }

    private static void galaxy(VertexConsumer out, PoseStack pose, float time, float age) {
        float burst = (float) Math.clamp(age / 50, 0, 1);
        // Beim Knall fliegt alles weit hinaus und sammelt sich dann zur Scheibe.
        float spread = age < 0 || age > 120 ? 1 : burst < 1 ? 1 + 4 * burst : 1 + 4 * (float) Math.clamp(1 - (age - 50) / 70, 0, 1);
        pose.pushPose();
        pose.translate(0, 0.6, 0);
        pose.mulPose(Axis.XP.rotationDegrees(18));
        ball(out, pose, age >= 0 && age < 50 ? 0.3F + 2.4F * (float) Math.sin(burst * Math.PI) : 0.3F, time * 2, 0xFFF6D8);
        for (int i = 0; i < STARS; i++) {
            double far = Math.sqrt((i + 1.0) / STARS);
            double noise = (i * 7919 % 101) / 101.0 - 0.5;
            double a = i % 3 * Math.PI * 2 / 3 + far * 5.2 + noise * 0.9 * (1.2 - far) - time * 0.012 / (0.35 + far);
            float r = (float) (0.35 + far * 2.6) * spread;
            float high = (float) (((i * 104_729 % 97) / 97.0 - 0.5) * 0.5 * (1.1 - far)) * spread * (spread > 1 ? 3 : 1);
            int color = FastColor.ARGB32.lerp((float) Math.clamp(0.75 - far, 0, 1), Element.ALL[i % Element.COUNT] == Element.C ? 0x7BA8FF : Element.ALL[i % Element.COUNT].color, 0xFFF6D8);
            Draw.cube(out, pose.last(), (float) Math.cos(a) * r, high, (float) Math.sin(a) * r, 0.018F + (i * 31 % 7) * 0.005F, color, LightTexture.FULL_BRIGHT);
        }
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(CoreEntity core) {
        return new AABB(core.getBlockPos()).inflate(16);
    }

    @Override
    public boolean shouldRenderOffScreen(CoreEntity core) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
