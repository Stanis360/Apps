package io.github.stanis360.weltenbaum.client;

import io.github.stanis360.weltenbaum.ModContent;
import io.github.stanis360.weltenbaum.Weltenbaum;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = Weltenbaum.ID, dist = Dist.CLIENT)
public final class WeltenbaumClient {
    public WeltenbaumClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterMenuScreensEvent event) -> {
            event.register(ModContent.HEART_MENU.get(), HeartScreen::new);
            event.register(ModContent.BASKET_MENU.get(), BasketScreen::new);
        });
        modBus.addListener((RegisterParticleProvidersEvent event) -> event.registerSpriteSet(ModContent.PETAL.get(), PetalParticle.Provider::new));
    }
}
