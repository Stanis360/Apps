package io.github.stanis360.himmelsherz.client;

import io.github.stanis360.himmelsherz.Himmelsherz;
import io.github.stanis360.himmelsherz.ModContent;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = Himmelsherz.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
final class HimmelsherzClient {
    private HimmelsherzClient() {}

    @SubscribeEvent
    static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModContent.PEDESTAL_ENTITY.get(), context -> new HeartRenderer());
    }

    @SubscribeEvent
    static void screens(RegisterMenuScreensEvent event) {
        event.register(ModContent.PEDESTAL_MENU.get(), PedestalScreen::new);
    }

    @SubscribeEvent
    static void items(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private HeartItemRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new HeartItemRenderer();
                }
                return renderer;
            }
        }, ModContent.HEART.get());
    }
}
