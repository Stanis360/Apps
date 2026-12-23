package io.github.stanis360.albtraumfaenger.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.stanis360.albtraumfaenger.ModContent;
import io.github.stanis360.albtraumfaenger.logic.Fear;
import io.github.stanis360.albtraumfaenger.logic.Nightmare;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Zeigt gezähmte Albträume auch im Inventar lebendig. */
final class TamedItemRenderer extends BlockEntityWithoutLevelRenderer {
    TamedItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Nightmare nightmare = stack.get(ModContent.NIGHTMARE.get());
        if (nightmare == null) {
            return;
        }
        boolean menu = context == ItemDisplayContext.GUI;
        Pen pen = new Pen(pose, buffers, menu ? LightTexture.FULL_BRIGHT : NightmareRenderer.dreamLight(light));
        pen.inMenu = menu;
        pen.push();
        pen.move(0.5f, menu ? 0.4f : 0.5f, 0.5f);
        if (menu) {
            pen.turnX(12);
            pen.turnY(-22);
        }
        // Flügel brauchen Platz, sonst ragen sie über das Fach hinaus.
        float size = (menu ? 0.6f : 0.5f) * (nightmare.has(Fear.HEIGHT) ? 0.72f : 1);
        Creature.draw(pen, nightmare.fears(), Creature.Mood.TAME, Util.getMillis() % 1_000_000 / 50f, size);
        pen.pop();
    }
}
