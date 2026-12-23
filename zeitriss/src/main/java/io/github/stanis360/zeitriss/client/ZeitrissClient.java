package io.github.stanis360.zeitriss.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.logging.LogUtils;
import io.github.stanis360.zeitriss.ModContent;
import io.github.stanis360.zeitriss.Zeitriss;
import io.github.stanis360.zeitriss.item.LoopData;
import java.io.IOException;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Zeitriss.ID, dist = Dist.CLIENT)
public final class ZeitrissClient {
    public ZeitrissClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModContent.ANCHOR_MENU.get(), AnchorScreen::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(ModContent.ANCHOR_ENTITY.get(), context -> new RiftRenderer());
            event.registerEntityRenderer(ModContent.KNOT.get(), KnotRenderer::new);
        });
        modBus.addListener(ZeitrissClient::shaders);
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAboveAll(Zeitriss.id("rift"), RiftHud::render));
        modBus.addListener((RegisterClientReloadListenersEvent event) ->
                event.registerReloadListener((ResourceManagerReloadListener) manager -> PastMesh.clear()));
        modBus.addListener((RegisterColorHandlersEvent.Item event) -> event.register((stack, layer) -> {
            LoopData loop = stack.get(ModContent.LOOP.get());
            return layer == 0 && loop != null ? 0xFF000000 | loop.color() : -1;
        }, ModContent.SPOOL));
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> ItemProperties.register(ModContent.SPOOL.get(), Zeitriss.id("recorded"),
                (stack, level, entity, seed) -> stack.has(ModContent.LOOP.get()) ? 1 : 0)));
        NeoForge.EVENT_BUS.addListener(RiftWindow::onStage);
    }

    private static void shaders(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), Zeitriss.id("past"), PastMesh.FORMAT), s -> RiftWindow.pastShader = s);
            event.registerShader(new ShaderInstance(event.getResourceProvider(), Zeitriss.id("rift"), DefaultVertexFormat.POSITION_TEX), s -> RiftWindow.riftShader = s);
        } catch (IOException e) {
            LogUtils.getLogger().error("Zeitriss: Die Zeichenprogramme fehlen, Risse bleiben unsichtbar", e);
        }
    }
}
