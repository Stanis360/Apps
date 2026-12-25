package io.github.stanis360.ameisenstaat.client;

import io.github.stanis360.ameisenstaat.Ameisenstaat;
import io.github.stanis360.ameisenstaat.ModContent;
import io.github.stanis360.ameisenstaat.item.QueenItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = Ameisenstaat.ID, dist = Dist.CLIENT)
public final class AmeisenstaatClient {
    public AmeisenstaatClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModContent.NEST_MENU.get(), NestScreen::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(ModContent.NEST_ENTITY.get(), context -> new NestRenderer()));
        modBus.addListener((RegisterColorHandlersEvent.Item event) -> event.register((stack, layer) -> switch (layer) {
            case 0 -> 0xFF000000 | QueenItem.of(stack).species().body;
            case 1 -> 0xFF000000 | QueenItem.of(stack).second().belly;
            default -> 0xFFFFFFFF;
        }, ModContent.QUEEN));
    }
}
