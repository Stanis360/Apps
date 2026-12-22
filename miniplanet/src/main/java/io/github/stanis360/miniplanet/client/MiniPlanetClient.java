package io.github.stanis360.miniplanet.client;

import io.github.stanis360.miniplanet.MiniPlanet;
import io.github.stanis360.miniplanet.ModContent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@Mod(value = MiniPlanet.ID, dist = Dist.CLIENT)
public final class MiniPlanetClient {
    public MiniPlanetClient(IEventBus modBus) {
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModContent.ANCHOR_MENU.get(), AnchorScreen::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(ModContent.ANCHOR_ENTITY.get(), context -> new AnchorRenderer());
            event.registerBlockEntityRenderer(ModContent.LASER_ENTITY.get(), context -> new LaserRenderer());
        });
    }
}
