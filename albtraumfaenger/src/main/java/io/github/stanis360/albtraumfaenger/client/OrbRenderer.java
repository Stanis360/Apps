package io.github.stanis360.albtraumfaenger.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.stanis360.albtraumfaenger.entity.OrbEntity;
import io.github.stanis360.albtraumfaenger.logic.Fear;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Ein Schatten mit eigenem kleinen Gesicht. Zurückgeschlagen leuchtet er hell. */
final class OrbRenderer extends EntityRenderer<OrbEntity> {
    OrbRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(OrbEntity orb, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Fear fear = orb.fear();
        float time = orb.tickCount + partialTick;
        float grow = Math.min(1, time / 10);
        boolean bright = orb.returned();
        int core = bright ? 0xFFFFFF : Pen.mix(fear.color, 0x0B0712, 0.72f);
        int rim = bright ? 0xFFF3B0 : fear.glow;
        Pen pen = new Pen(pose, buffers, LightTexture.FULL_BRIGHT);
        pen.push();
        pen.move(0, orb.getBbHeight() / 2, 0);
        pen.pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pen.push();
        pen.turnZ(time * (bright ? 30 : 5));
        float size = 0.42f * grow * (1 + 0.06f * Mth.sin(time * 0.4f));
        pen.glow("skin", 0, 0, 0, size, size, size, core);
        pen.turnZ(45);
        pen.glow("skin", 0, 0, 0, size * 0.98f, size * 0.98f, size * 0.7f, core);
        for (int i = 0; i < 6; i++) {
            pen.push();
            pen.turnZ(i * 60);
            pen.glow("plain", 0, size * (0.78f + 0.12f * Mth.sin(time * 0.5f + i)), 0, 0.09f * grow, 0.13f * grow, 0.09f * grow, rim);
            pen.pop();
        }
        pen.pop();
        if (!bright) {
            // Augen schauen immer den Spieler an.
            pen.glow("plain", -0.09f * grow, 0.03f, size * 0.62f, 0.08f * grow, 0.11f * grow, 0.02f, fear.glow);
            pen.glow("plain", 0.09f * grow, 0.03f, size * 0.62f, 0.08f * grow, 0.11f * grow, 0.02f, fear.glow);
        }
        pen.halo(0, 0, 0, (bright ? 1.3f : 0.95f) * grow, rim, bright ? 0.9f : 0.55f);
        pen.pop();
    }

    @Override
    public ResourceLocation getTextureLocation(OrbEntity orb) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
