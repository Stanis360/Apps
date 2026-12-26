package io.github.stanis360.wolkenweide.client;

import io.github.stanis360.wolkenweide.ModContent;
import io.github.stanis360.wolkenweide.Wolkenweide;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Wolkenweide.ID, dist = Dist.CLIENT)
public final class WolkenweideClient {
    public WolkenweideClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModContent.ANCHOR_MENU.get(), AnchorScreen::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(ModContent.ANCHOR_ENTITY.get(), context -> new AnchorRenderer()));
        modBus.addListener(AnimalRenders::load);
        modBus.addListener((RegisterClientExtensionsEvent event) -> event.registerItem(AnimalItemRenderer.EXTENSION, ModContent.ANIMAL_ITEM.get()));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> AnimalRenders.forget());
    }
}
