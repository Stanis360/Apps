package io.github.stanis360.beutegolem.client;

import io.github.stanis360.beutegolem.Beutegolem;
import io.github.stanis360.beutegolem.ModContent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = Beutegolem.ID, dist = Dist.CLIENT)
public final class BeutegolemClient {
    public BeutegolemClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModContent.GATE_MENU.get(), GateScreen::new));
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> event.registerLayerDefinition(GolemModel.LAYER, GolemModel::create));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(ModContent.GOLEM.get(), GolemRenderer::new);
            event.registerBlockEntityRenderer(ModContent.GATE_ENTITY.get(), context -> new GateRenderer());
        });
    }
}
