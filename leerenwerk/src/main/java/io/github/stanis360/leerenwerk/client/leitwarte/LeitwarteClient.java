package io.github.stanis360.leerenwerk.client.leitwarte;

import io.github.stanis360.leerenwerk.Leerenwerk;
import io.github.stanis360.leerenwerk.leitwarte.Leitwarten;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;

@EventBusSubscriber(modid = Leerenwerk.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
final class LeitwarteClient {
    private LeitwarteClient() {}

    @SubscribeEvent
    static void menue(RegisterMenuScreensEvent e) {
        e.register(Leitwarten.MENUE.get(), LeitwarteScreen::new);
    }

    @SubscribeEvent
    static void renderer(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(Leitwarten.BE.get(), ctx -> new LeitwarteRenderer());
    }

    @SubscribeEvent
    static void start(FMLClientSetupEvent e) {
        NeoForge.EVENT_BUS.addListener(Markierung::zeichnen);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut x) -> Markierung.leeren());
    }
}
