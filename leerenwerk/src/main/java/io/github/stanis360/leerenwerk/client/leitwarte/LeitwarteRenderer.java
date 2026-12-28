package io.github.stanis360.leerenwerk.client.leitwarte;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.leerenwerk.leitwarte.LeitwarteBE;
import io.github.stanis360.leerenwerk.leitwarte.LeitwarteBlock;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Zeichnet das Bild. Das macht nur das Stück oben links, für alle anderen mit. */
final class LeitwarteRenderer implements BlockEntityRenderer<LeitwarteBE> {
    /** So breit ist der Rahmen, in Blöcken. */
    private static final float RAHMEN = 1.5f / 16;
    private static final float GLAS = -0.5f + LeitwarteBlock.DICKE / 16f + 0.004f;

    @Override
    public void render(LeitwarteBE be, float teil, PoseStack pose, MultiBufferSource puffer, int licht, int overlay) {
        if (!be.steuert() || be.getLevel() == null) {
            return;
        }
        int breit = be.breite();
        int hoch = be.hoehe();
        // Kleine Bildschirme zeigen wenig, dafür groß.
        int punkte = breit == 1 || hoch == 1 ? 48 : hoch == 2 ? 80 : 64;
        Direction vorne = be.getBlockState().getValue(LeitwarteBlock.FACING);
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-vorne.toYRot()));
        pose.translate(-0.5f + RAHMEN, 0.5f - RAHMEN, GLAS);
        pose.scale(1f / punkte, -1f / punkte, 1f / punkte);
        float w = (breit - 2 * RAHMEN) * punkte;
        float h = (hoch - 2 * RAHMEN) * punkte;
        Leinwand l = new Leinwand.Welt(pose, puffer, be.getLevel(), punkte);
        if (be.anzeige.zeit() < 0) {
            l.mitte("…", w / 2, h / 2 - 4, 1, Palette.GLAS.leise());
        } else {
            new Tafelbild(l, Palette.GLAS, be.anzeige).malen(0, 0, w, h, breit, hoch);
        }
        pose.popPose();
    }

    @Override
    public int getViewDistance() {
        return LeitwarteBE.SICHT;
    }

    @Override
    public boolean shouldRender(LeitwarteBE be, Vec3 auge) {
        if (!be.steuert()) {
            return false;
        }
        // Von hinten ist nichts zu sehen, das spart die ganze Schrift.
        Direction vorne = be.getBlockState().getValue(LeitwarteBlock.FACING);
        Vec3 weg = auge.subtract(Vec3.atCenterOf(be.getBlockPos()));
        return weg.x * vorne.getStepX() + weg.z * vorne.getStepZ() > -0.5 && getRenderBoundingBox(be).distanceToSqr(auge) < LeitwarteBE.SICHT * LeitwarteBE.SICHT;
    }

    @Override
    public boolean shouldRenderOffScreen(LeitwarteBE be) {
        return be.breite() * be.hoehe() > 1;
    }

    @Override
    public AABB getRenderBoundingBox(LeitwarteBE be) {
        BlockPos p = be.getBlockPos();
        if (!be.steuert()) {
            return new AABB(p);
        }
        Direction rechts = be.getBlockState().getValue(LeitwarteBlock.FACING).getCounterClockWise();
        return AABB.encapsulatingFullBlocks(p, p.relative(rechts, be.breite() - 1).below(be.hoehe() - 1));
    }
}
