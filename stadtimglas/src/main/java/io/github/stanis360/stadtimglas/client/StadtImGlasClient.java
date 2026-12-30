package io.github.stanis360.stadtimglas.client;

import io.github.stanis360.stadtimglas.ModContent;
import io.github.stanis360.stadtimglas.StadtImGlas;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = StadtImGlas.ID, dist = Dist.CLIENT)
public final class StadtImGlasClient {
    public StadtImGlasClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModContent.CITY_MENU.get(), CityScreen::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(ModContent.CITY_ENTITY.get(), CityRenderer::new));
        NeoForge.EVENT_BUS.addListener(StadtImGlasClient::hideOutline);
    }

    /** Der schwarze Rahmen um einzelne Blöcke verrät sonst, dass die runde Kuppel aus Würfeln besteht. */
    private static void hideOutline(RenderHighlightEvent.Block event) {
        var state = Minecraft.getInstance().level.getBlockState(event.getTarget().getBlockPos());
        if (state.is(ModContent.PART.get()) || state.is(ModContent.CITY_BLOCK.get())) {
            event.setCanceled(true);
        }
    }
}
