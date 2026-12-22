package io.github.stanis360.sturmzucht.client;

import io.github.stanis360.sturmzucht.ModContent;
import io.github.stanis360.sturmzucht.Sturmzucht;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = Sturmzucht.ID, dist = Dist.CLIENT)
public final class SturmzuchtClient {
    public SturmzuchtClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModContent.KETTLE_MENU.get(), KettleScreen::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(ModContent.KETTLE_ENTITY.get(), context -> new StormRenderer()));
    }
}
