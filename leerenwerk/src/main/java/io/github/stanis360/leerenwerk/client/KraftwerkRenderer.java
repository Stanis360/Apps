package io.github.stanis360.leerenwerk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.leerenwerk.kraftwerk.ErdwaermeBE;
import io.github.stanis360.leerenwerk.kraftwerk.LeerenkraftwerkBE;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/** Sonde und Dampfrad, Wirbel und Magnetring. */
final class KraftwerkRenderer {
    private KraftwerkRenderer() {}

    static final class Erdwaerme extends AnlagenRenderer<ErdwaermeBE> {
        private static final int SICHTBAR = 24;

        @Override
        public void render(ErdwaermeBE be, float teil, PoseStack p, MultiBufferSource puffer, int licht, int overlay) {
            float dt = drehen(be, teil, aktiv(be) ? 4 + 18 * be.gezeigteWaerme : 0);
            be.weg += (be.gezeigteTiefe - be.weg) * Math.min(1, dt * 0.15f);
            p.pushPose();
            mitte(p, blick(be));
            p.pushPose();
            // Das Rad liegt über dem Kessel, seine Mitte 0,6 Einheiten vor der Blockmitte.
            p.translate(0, 6.4f / 16, -0.6f / 16);
            mitte(p, Axis.YP.rotationDegrees(be.winkel));
            teil("dampfrad", p, puffer, lichtBei(be, be.getBlockPos().above()));
            p.popPose();
            // Unter der sichtbaren Grenze hängt die Sonde einfach weiter, man sieht sie dort nicht mehr.
            float unten = Math.min(be.weg, SICHTBAR);
            for (float y = -unten; y < 0; y++) {
                stueck("sonde_rohr", be, p, puffer, Math.min(y, -0.75f));
            }
            stueck("sonde_kopf", be, p, puffer, -unten - 0.75f);
            p.popPose();
        }

        private static void stueck(String name, ErdwaermeBE be, PoseStack p, MultiBufferSource puffer, float y) {
            p.pushPose();
            p.translate(0, y, 0);
            teil(name, p, puffer, lichtBei(be, be.getBlockPos().above(Math.min(-1, Mth.floor(y)))));
            p.popPose();
        }

        @Override
        public AABB getRenderBoundingBox(ErdwaermeBE be) {
            return new AABB(be.getBlockPos()).expandTowards(0, -SICHTBAR - 2, 0).expandTowards(0, 1, 0);
        }
    }

    static final class Leere extends AnlagenRenderer<LeerenkraftwerkBE> {
        private static final int LAGEN = 4;

        @Override
        public void render(LeerenkraftwerkBE be, float teil, PoseStack p, MultiBufferSource puffer, int licht, int overlay) {
            drehen(be, teil, aktiv(be) ? 5 + 14 * be.gezeigt : 0.4f);
            float zeit = be.getLevel().getGameTime() % 100_000 + teil;
            // Vier Scheiben, nach unten kleiner und schneller: ein Trichter. Voll hell, wenn er arbeitet.
            int hell = aktiv(be) ? LightTexture.FULL_BRIGHT : LightTexture.pack(5, licht >> 20);
            for (int i = 0; i < LAGEN; i++) {
                float f = 0.78f - 0.16f * i;
                p.pushPose();
                p.translate(0, (8.4f - 1.5f * i - 8) / 16, 0);
                mitte(p, Axis.YP.rotationDegrees(-be.winkel * (1 + i) + 40 * i));
                p.translate(0.5, 0, 0.5);
                p.scale(f, 1, f);
                p.translate(-0.5, 0, -0.5);
                teil("leeren_wirbel", p, puffer, hell);
                p.popPose();
            }
            p.pushPose();
            p.translate(0, (4.4f + (aktiv(be) ? 0.35f * Mth.sin(zeit * 0.12f) : 0)) / 16, 0);
            mitte(p, Axis.YP.rotationDegrees(be.winkel));
            teil("leeren_ring", p, puffer, lichtBei(be, be.getBlockPos().above()));
            p.popPose();
        }

        @Override
        public AABB getRenderBoundingBox(LeerenkraftwerkBE be) {
            return new AABB(be.getBlockPos()).expandTowards(0, 0.3, 0);
        }

        @Override
        public int getViewDistance() {
            return 64;
        }
    }
}
