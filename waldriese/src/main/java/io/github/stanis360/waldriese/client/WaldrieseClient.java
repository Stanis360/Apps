package io.github.stanis360.waldriese.client;

import io.github.stanis360.waldriese.WaldContent;
import io.github.stanis360.waldriese.Waldriese;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = Waldriese.ID, dist = Dist.CLIENT)
public final class WaldrieseClient {
    public WaldrieseClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register(WaldContent.NEST_MENU.get(), NestScreen::new));
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> event.registerLayerDefinition(GiantModel.LAYER, GiantModel::create));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(WaldContent.GIANT.get(), GiantRenderer::new));
    }
}
