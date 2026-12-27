package io.github.stanis360.sternweber.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.Sternweber;
import io.github.stanis360.sternweber.item.WandData;
import io.github.stanis360.sternweber.logic.OwnSpell;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.joml.Quaternionf;

/** Zeichnet den Stab in der Hand: der Schaft ist ein Modell, darüber schwebt ein Stern in der Farbe des gewählten Zaubers. */
final class WandRenderer extends BlockEntityWithoutLevelRenderer implements IClientItemExtensions {
    static final ModelResourceLocation STAFF = ModelResourceLocation.standalone(Sternweber.id("item/star_wand_staff"));
    private static final double STAR_Y = 18.6 / 16;

    WandRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public BlockEntityWithoutLevelRenderer getCustomRenderer() {
        return this;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        var staff = mc.getModelManager().getModel(STAFF);
        mc.getItemRenderer().renderModelLists(staff, stack, light, overlay, pose, buffers.getBuffer(ItemBlockRenderTypes.getRenderType(stack, true)));

        WandData data = stack.get(ModContent.WAND_DATA.get());
        WandData.Spell spell = data == null ? null : data.current();
        OwnSpell own = data == null ? null : data.currentOwn();
        int rgb = own != null ? SkyRenderer.glowColor(own.colors().getFirst()) : spell == null ? 0xFFD77A : SkyRenderer.glowColor(spell.starColor());
        float time = mc.level == null ? 0 : mc.level.getGameTime() % 24000 + mc.getTimer().getGameTimeDeltaPartialTick(true);
        pose.pushPose();
        pose.translate(0.5, STAR_Y + 0.02 * Math.sin(time * 0.1), 0.5);
        // Der Schein soll zur Kamera zeigen, also wird die bisherige Drehung zurückgenommen.
        Quaternionf facing = pose.last().pose().getUnnormalizedRotation(new Quaternionf()).conjugate();
        if (!context.firstPerson()) {
            facing.mul(mc.getEntityRenderDispatcher().cameraOrientation());
        }
        SkyRenderer.star(pose, buffers.getBuffer(Draw.SOLID), 0.09f, rgb, time * 2);
        pose.popPose();
        pose.pushPose();
        pose.translate(0.5, STAR_Y + 0.02 * Math.sin(time * 0.1), 0.5);
        Draw.halo(pose, buffers.getBuffer(Draw.GLOW), facing, 0.26f, rgb, 0.7f);
        pose.popPose();
    }
}
