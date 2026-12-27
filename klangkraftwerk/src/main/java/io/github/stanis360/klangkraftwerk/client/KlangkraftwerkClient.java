package io.github.stanis360.klangkraftwerk.client;

import io.github.stanis360.klangkraftwerk.Klangkraftwerk;
import io.github.stanis360.klangkraftwerk.ModContent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Klangkraftwerk.ID, dist = Dist.CLIENT)
public final class KlangkraftwerkClient {
    public KlangkraftwerkClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModContent.HEART_MENU.get(), HeartScreen::new));
        NeoForge.EVENT_BUS.addListener(LightShow::render);
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(ModContent.HEART_ENTITY.get(), context -> new HeartRenderer());
            event.registerBlockEntityRenderer(ModContent.CRYSTAL_ENTITY.get(), context -> new CrystalRenderer());
        });
    }
}
