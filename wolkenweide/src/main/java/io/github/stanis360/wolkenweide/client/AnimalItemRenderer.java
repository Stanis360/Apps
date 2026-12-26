package io.github.stanis360.wolkenweide.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.wolkenweide.animal.Species;
import io.github.stanis360.wolkenweide.item.AnimalItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** Zeichnet das Tier auf seinem Wölkchen, im Inventar, in der Hand und am Seil. */
final class AnimalItemRenderer extends BlockEntityWithoutLevelRenderer {
    static final IClientItemExtensions EXTENSION = new IClientItemExtensions() {
        private AnimalItemRenderer renderer;

        @Override
        public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (renderer == null) {
                renderer = new AnimalItemRenderer();
            }
            return renderer;
        }
    };

    private AnimalItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (Minecraft.getInstance().level == null) {
            return;
        }
        Species species = AnimalItem.species(stack);
        LivingEntity body = AnimalRenders.model(species);
        pose.pushPose();
        pose.translate(0.5f, 0.12f, 0.5f);
        VertexConsumer out = buffers.getBuffer(Boxes.TYPE);
        Boxes.box(pose.last(), out, 0xFFFFFF, light, -0.36f, -0.04f, -0.3f, 0.36f, 0.12f, 0.3f);
        Boxes.box(pose.last(), out, 0xE4EDFB, light, -0.24f, -0.12f, -0.42f, 0.24f, 0.08f, 0.42f);
        Boxes.box(pose.last(), out, 0xD2E0F6, light, -0.45f, -0.08f, -0.18f, 0.45f, 0.06f, 0.2f);
        float size = switch (species) {
            case SNIFFER -> 0.3f;
            case SQUID, GLOW_SQUID -> 0.42f;
            case BEE, BLOSSOM_BEE -> 0.85f;
            case RABBIT, SILK_RABBIT, SNOW_RABBIT, MOON_RABBIT, FROG -> 1.25f;
            case CHICKEN, GOLD_HEN, PEARL_HEN -> 0.85f;
            case TURTLE -> 0.6f;
            case MOOSHROOM -> 0.42f;
            default -> 0.52f;
        };
        pose.translate(0, species.swims() ? 0.38f : 0.12f, 0);
        pose.scale(size, size, size);
        if (context == ItemDisplayContext.GUI) {
            pose.mulPose(Axis.YP.rotationDegrees(180));
        }
        body.yBodyRot = body.yBodyRotO = body.yHeadRot = body.yHeadRotO = 0;
        AnimalRenders.draw(species, body, 0, 0, pose, buffers, light);
        pose.popPose();
    }
}
