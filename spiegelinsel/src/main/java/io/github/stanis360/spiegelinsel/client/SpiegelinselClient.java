package io.github.stanis360.spiegelinsel.client;

import io.github.stanis360.spiegelinsel.ModContent;
import io.github.stanis360.spiegelinsel.Spiegelinsel;
import io.github.stanis360.spiegelinsel.reverse.ReverseIndex;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Spiegelinsel.ID, dist = Dist.CLIENT)
public final class SpiegelinselClient {
    public SpiegelinselClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModContent.MIRROR_MENU.get(), MirrorScreen::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(ModContent.MIRROR_ENTITY.get(), context -> new MirrorRenderer()));
        modBus.addListener(MirrorShader::register);
        modBus.addListener((ModelEvent.BakingCompleted event) -> MirrorRenderer.forgetAll());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> MirrorRenderer.clientTick());
        NeoForge.EVENT_BUS.addListener(MirrorRenderer::afterLevel);
        NeoForge.EVENT_BUS.addListener((RecipesUpdatedEvent event) -> ReverseIndex.forget());
    }
}
