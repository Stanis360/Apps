package io.github.stanis360.schleimlabor.client;

import io.github.stanis360.schleimlabor.Content;
import io.github.stanis360.schleimlabor.Schleimlabor;
import io.github.stanis360.schleimlabor.work.Works;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Schleimlabor.ID, dist = Dist.CLIENT)
public final class SchleimlaborClient {
    public SchleimlaborClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterMenuScreensEvent event) -> {
            event.register(Content.JAR_MENU.get(), JarScreen::new);
            event.register(Content.BREEDER_MENU.get(), BreederScreen::new);
        });
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(Content.JAR_ENTITY.get(), context -> new JarRenderer());
            event.registerBlockEntityRenderer(Content.BREEDER_ENTITY.get(), context -> new BreederRenderer());
        });
        modBus.addListener((RegisterClientExtensionsEvent event) -> event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return Schleimlabor.id("block/latex_still");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return Schleimlabor.id("block/latex_still");
            }
        }, Content.LATEX_TYPE.get()));
        NeoForge.EVENT_BUS.addListener((RecipesUpdatedEvent event) -> Works.clear());
    }
}
