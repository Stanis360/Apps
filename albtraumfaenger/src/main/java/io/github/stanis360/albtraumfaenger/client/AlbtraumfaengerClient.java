package io.github.stanis360.albtraumfaenger.client;

import io.github.stanis360.albtraumfaenger.Albtraumfaenger;
import io.github.stanis360.albtraumfaenger.ModContent;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Albtraumfaenger.ID, dist = Dist.CLIENT)
public final class AlbtraumfaengerClient {
    public AlbtraumfaengerClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModContent.CATCHER_MENU.get(), CatcherScreen::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(ModContent.CATCHER_ENTITY.get(), context -> new CatcherRenderer());
            event.registerBlockEntityRenderer(ModContent.CUSHION_ENTITY.get(), context -> new CushionRenderer());
            event.registerEntityRenderer(ModContent.NIGHTMARE_ENTITY.get(), NightmareRenderer::new);
            event.registerEntityRenderer(ModContent.ORB_ENTITY.get(), OrbRenderer::new);
            event.registerEntityRenderer(ModContent.OMEN_ENTITY.get(), OmenRenderer::new);
        });
        modBus.addListener((RegisterClientExtensionsEvent event) -> event.registerItem(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new TamedItemRenderer();
                }
                return renderer;
            }
        }, ModContent.TAMED.get()));
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerBelow(VanillaGuiLayers.CHAT, Albtraumfaenger.id("fight"), FightHud::draw));
        modBus.addListener((ModelEvent.BakingCompleted event) -> Pen.forgetSprites());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> DreamFight.tick());
        NeoForge.EVENT_BUS.addListener(DreamSky::fog);
        NeoForge.EVENT_BUS.addListener(DreamSky::draw);
    }
}
