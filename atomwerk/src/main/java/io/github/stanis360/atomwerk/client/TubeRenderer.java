package io.github.stanis360.atomwerk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.atomwerk.Element;
import io.github.stanis360.atomwerk.ring.TubeEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;

/** Die Atome im Rohr. Ein Atom behält beim Übergang ins nächste Rohr seine Farbe. */
final class TubeRenderer implements BlockEntityRenderer<TubeEntity> {
    private static final int ATOMS = 2;
    private static final float TICKS = 14;

    @Override
    public void render(TubeEntity tube, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        byte[] mix = tube.mix();
        if (mix.length == 0) {
            return;
        }
        double time = tube.moving() ? (tube.getLevel().getGameTime() % 120_000 + partial) / TICKS : 0.25;
        VertexConsumer out = buffers.getBuffer(Draw.WHITE);
        for (int k = 0; k < ATOMS; k++) {
            double u = time + k / (double) ATOMS;
            int step = (int) Math.floor(u);
            float at = (float) (u - step);
            int side = at < 0.5F ? tube.from() : tube.to();
            float far = Math.abs(at - 0.5F);
            float x = 0.5F;
            float y = 0.5F;
            float z = 0.5F;
            if (side >= 0) {
                Direction d = Direction.from3DDataValue(side);
                x += d.getStepX() * far;
                y += d.getStepY() * far;
                z += d.getStepZ() * far;
            }
            int which = (step - tube.place()) * ATOMS + k;
            Element e = Element.ALL[mix[Math.floorMod(which, mix.length)]];
            float sway = (Math.floorMod(which * 7, 5) - 2) * 0.018F;
            Draw.cube(out, pose.last(), x + sway, y + sway * 0.7F, z - sway, e.number > 20 ? 0.085F : 0.065F, e.color, LightTexture.FULL_BRIGHT);
        }
    }

    @Override
    public int getViewDistance() {
        return 40;
    }
}
