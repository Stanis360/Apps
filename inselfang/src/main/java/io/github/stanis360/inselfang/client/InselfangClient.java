package io.github.stanis360.inselfang.client;

import io.github.stanis360.inselfang.Inselfang;
import io.github.stanis360.inselfang.ModContent;
import io.github.stanis360.inselfang.item.HarpoonItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

@Mod(value = Inselfang.ID, dist = Dist.CLIENT)
public final class InselfangClient {
    public InselfangClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        HarpoonItem.shoot = SkyAim::shoot;
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModContent.WINCH_MENU.get(), WinchScreen::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(ModContent.WINCH_ENTITY.get(), context -> new WinchRenderer());
            event.registerEntityRenderer(ModContent.CHAIN_RIDE.get(), RideRenderer::new);
        });
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.CROSSHAIR, SkyAim.LAYER, SkyAim::renderHud));
        // Nach einem Wechsel des Ressourcenpakets stimmen die Bilder in den fertigen Netzen nicht mehr.
        modBus.addListener((RegisterClientReloadListenersEvent event) ->
                event.registerReloadListener((ResourceManagerReloadListener) manager -> IslandMesh.clear()));
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre event) -> IslandMesh.nextFrame());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> IslandMesh.clear());
    }
}
