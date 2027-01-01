package io.github.stanis360.lebendeswerkzeug.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.lebendeswerkzeug.Content;
import io.github.stanis360.lebendeswerkzeug.logic.Trait;
import io.github.stanis360.lebendeswerkzeug.offshoot.Gene;
import io.github.stanis360.lebendeswerkzeug.offshoot.OffshootItem;
import io.github.stanis360.lebendeswerkzeug.tool.Life;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** Werkzeug und Ableger als Gegenstand. */
final class CritterItemRenderer extends BlockEntityWithoutLevelRenderer implements IClientItemExtensions {
    CritterItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public BlockEntityWithoutLevelRenderer getCustomRenderer() {
        return this;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        float time = Morph.ticks + partial;
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        if (stack.getItem() instanceof OffshootItem item) {
            int stage = stack.getOrDefault(Content.GENE.get(), Gene.PLAIN).stage();
            new Critter(pose, buffers.getBuffer(Critter.TYPE), light, stage).offshoot(item.kind(), time, stage, 0, Morph.lookX, Morph.lookY);
        } else {
            Life life = Life.of(stack);
            boolean held = context.firstPerson() || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
            // Wie ein gezeichnetes Werkzeug liegt es schräg im Bild.
            pose.mulPose(Axis.ZP.rotationDegrees(-45));
            pose.translate(0, -0.07, 0);
            pose.scale(0.8f, 0.8f, 0.8f);
            float sated = life.uses(Trait.EVERGREEN) ? 1 : (float) life.food() / life.maxFood();
            new Critter(pose, buffers.getBuffer(Critter.TYPE), light, life.stage())
                    .tool(held ? Morph.head(partial) : Critter.FORMS[Critter.PICKAXE], time, life.stage(), life.buds(), sated, Morph.lookX, Morph.lookY);
        }
        pose.popPose();
    }
}
