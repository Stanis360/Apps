package io.github.stanis360.klangkraftwerk.client;

import io.github.stanis360.klangkraftwerk.Klangkraftwerk;
import io.github.stanis360.klangkraftwerk.block.CrystalBlock;
import io.github.stanis360.klangkraftwerk.block.CrystalBlockEntity;
import io.github.stanis360.klangkraftwerk.logic.KlangMath;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/** Eine Kristallgruppe auf ihrem Sockel. Sie wächst mit und leuchtet in der Farbe ihres Tons auf. */
final class CrystalRenderer implements BlockEntityRenderer<CrystalBlockEntity> {
    private static final int[] TINTS = {0xE4F6F8, 0xFFE3DE, 0x6C93FF, 0x74F2E6, 0xFFE79A};
    private static final List<RenderType> MATERIALS = IntStream.rangeClosed(1, KlangMath.MAX_TIER)
            .mapToObj(tier -> RenderType.entityTranslucent(Klangkraftwerk.id("textures/entity/crystal_" + tier + ".png"))).toList();
    /** So lange klingt ein Anschlag sichtbar nach. */
    private static final float FADE_TICKS = 13;
    private static final double SOCKET_TOP = 3 / 16.0;

    /** 1 beim Anschlag, dann schnell gegen 0. */
    static float ringing(CrystalBlockEntity crystal, long gameTime, float partialTick) {
        // Erst abziehen, dann runden: In alten Welten ist die Spielzeit für Kommazahlen zu groß.
        float age = gameTime - crystal.ringingSince() + partialTick;
        return age < 0 || age > FADE_TICKS * 6 ? 0 : (float) Math.exp(-age / FADE_TICKS);
    }

    @Override
    public void render(CrystalBlockEntity crystal, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = crystal.getLevel();
        if (level == null) {
            return;
        }
        float ringing = ringing(crystal, level.getGameTime(), partialTick);
        int tier = crystal.tier();
        int tint = TINTS[tier - 1];
        if (crystal.toneColor() >= 0) {
            tint = ToneColors.mix(tint, crystal.toneColor(), 0.38f + 0.5f * ringing);
        }
        int glow = LightTexture.pack(Math.max(LightTexture.block(light), 8 + (int) (7 * ringing)), LightTexture.sky(light));
        double size = Mth.lerp(crystal.growth(), 0.42, 1) * (1 + 0.04 * ringing);
        VertexConsumer out = buffers.getBuffer(MATERIALS.get(tier - 1));

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(crystal.getBlockState().getValue(CrystalBlock.FACING).getRotation());
        pose.translate(0, -0.5 + SOCKET_TOP - 0.03, 0);
        // Jeder Kristall steht etwas anders, sonst wirkt eine Reihe wie gestempelt.
        pose.mulPose(Axis.YP.rotationDegrees(hash(crystal.getBlockPos()) % 360));
        Solid.crystal(pose.last(), out, 0.135 * size, (0.66 + 0.03 * tier) * size, ToneColors.argb(tint, 0.94f), glow);
        int sides = 2 + tier;
        for (int i = 0; i < sides; i++) {
            double share = 0.42 + 0.22 * ((i * 7 + tier) % 3) / 2.0;
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(360f * i / sides));
            pose.translate(0.1, 0, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(-20 - 6 * (i % 3)));
            Solid.crystal(pose.last(), out, 0.082 * size, 0.72 * share * size + 0.08, ToneColors.argb(tint, 0.94f), glow);
            pose.popPose();
        }
        pose.popPose();
    }

    private static int hash(BlockPos pos) {
        return Math.floorMod(pos.getX() * 73 + pos.getY() * 151 + pos.getZ() * 211, 3600);
    }
}
