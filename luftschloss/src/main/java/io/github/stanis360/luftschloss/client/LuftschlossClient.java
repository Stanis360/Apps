package io.github.stanis360.luftschloss.client;

import io.github.stanis360.luftschloss.Luftschloss;
import io.github.stanis360.luftschloss.net.StockPayload;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Luftschloss.ID, dist = Dist.CLIENT)
public final class LuftschlossClient {
    public LuftschlossClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        StockPayload.receiver = BlueprintScreen::stock;
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.CROSSHAIR, Luftschloss.id("hints"), Ghost::renderHud));
        // Nach einem Wechsel des Ressourcenpakets stimmen die Bilder in den fertigen Netzen nicht mehr.
        modBus.addListener((RegisterClientReloadListenersEvent event) ->
                event.registerReloadListener((ResourceManagerReloadListener) manager -> ModelMesh.clear()));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            Ghost.hide();
            ModelMesh.clear();
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> Ghost.tick());
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> Ghost.render(event));
        NeoForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered event) -> Ghost.click(event));
        NeoForge.EVENT_BUS.addListener((InputEvent.MouseScrollingEvent event) -> Ghost.scroll(event));
        NeoForge.EVENT_BUS.addListener((InputEvent.Key event) -> Ghost.key(event));
    }
}
