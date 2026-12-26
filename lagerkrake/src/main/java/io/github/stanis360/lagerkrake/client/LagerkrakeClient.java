package io.github.stanis360.lagerkrake.client;

import io.github.stanis360.lagerkrake.KrakenContent;
import io.github.stanis360.lagerkrake.Lagerkrake;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = Lagerkrake.ID, dist = Dist.CLIENT)
public final class LagerkrakeClient {
    public LagerkrakeClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register(KrakenContent.KRAKEN_MENU.get(), KrakenScreen::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(KrakenContent.KRAKEN_ENTITY.get(), context -> new KrakenRenderer()));
    }
}
