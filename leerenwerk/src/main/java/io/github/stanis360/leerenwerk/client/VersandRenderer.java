package io.github.stanis360.leerenwerk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.leerenwerk.versand.SternenherzBE;
import io.github.stanis360.leerenwerk.versand.VersandrampeBE;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/** Die Kiste auf der Versandrampe und der Stern im Sternenherz. */
final class VersandRenderer {
    private VersandRenderer() {}

    static final class Rampe extends AnlagenRenderer<VersandrampeBE> {
        private static final int FLUG = 34;
        private static final int HOCH = 40;

        @Override
        public void render(VersandrampeBE be, float teil, PoseStack p, MultiBufferSource puffer, int licht, int overlay) {
            float zeit = be.getLevel().getGameTime() % 100_000 + teil;
            float seit = be.getLevel().getGameTime() - be.startZeit + teil;
            boolean fliegt = be.startZeit > 0 && seit < FLUG;
            float y = fliegt ? HOCH * (seit / FLUG) * (seit / FLUG) * (seit / FLUG) : 0;
            p.pushPose();
            // Nach dem Flug wächst die nächste Kiste auf der Rampe nach.
            float gross = fliegt ? 1 : Mth.clamp((seit - FLUG) / 10, 0, 1);
            p.translate(0, y + (6 + 0.5f * Mth.sin(zeit * 0.08f)) / 16, 0);
            mitte(p, Axis.YP.rotationDegrees(zeit * 1.5f % 360 + (fliegt ? seit * seit * 0.6f : 0)));
            groesse(p, be.startZeit > 0 ? gross : 1);
            teil("versand_kiste", p, puffer, fliegt || aktiv(be) ? LightTexture.FULL_BRIGHT : lichtBei(be, be.getBlockPos().above()));
            p.popPose();
        }

        @Override
        public AABB getRenderBoundingBox(VersandrampeBE be) {
            return new AABB(be.getBlockPos()).expandTowards(0, HOCH, 0);
        }
    }

    static final class Herz extends AnlagenRenderer<SternenherzBE> {
        @Override
        public void render(SternenherzBE be, float teil, PoseStack p, MultiBufferSource puffer, int licht, int overlay) {
            float zeit = be.getLevel().getGameTime() % 100_000 + teil;
            for (int i = 0; i < 2; i++) {
                p.pushPose();
                p.translate(0, (2 + 0.6f * Mth.sin(zeit * 0.06f)) / 16, 0);
                mitte(p, Axis.YP.rotationDegrees(zeit * (i == 0 ? 2 : -3) % 360), Axis.XP.rotationDegrees(i == 0 ? 0 : 45), Axis.ZP.rotationDegrees(i == 0 ? 0 : 45));
                groesse(p, 1 + 0.08f * Mth.sin(zeit * 0.15f + i));
                teil("stern_kern", p, puffer, LightTexture.FULL_BRIGHT);
                p.popPose();
            }
        }

        @Override
        public AABB getRenderBoundingBox(SternenherzBE be) {
            return new AABB(be.getBlockPos()).inflate(0.5);
        }
    }
}
