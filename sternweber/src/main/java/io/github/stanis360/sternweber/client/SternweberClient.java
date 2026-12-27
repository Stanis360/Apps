package io.github.stanis360.sternweber.client;

import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.Sternweber;
import io.github.stanis360.sternweber.item.WandItem;
import io.github.stanis360.sternweber.net.CyclePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

@Mod(value = Sternweber.ID, dist = Dist.CLIENT)
public final class SternweberClient {
    public SternweberClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModContent.LOOM_MENU.get(), LoomScreen::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(ModContent.LOOM_ENTITY.get(), context -> new SkyRenderer());
            event.registerBlockEntityRenderer(ModContent.EYE_ENTITY.get(), context -> new EyeRenderer());
            event.registerBlockEntityRenderer(ModContent.GATE_ENTITY.get(), context -> new GateRenderer());
        });
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(ModContent.STAR_BEAST.get(), BeastRenderer::new));
        modBus.addListener((ModelEvent.RegisterAdditional event) -> event.register(WandRenderer.STAFF));
        modBus.addListener((RegisterClientExtensionsEvent event) -> {
            event.registerItem(new WandRenderer(), ModContent.WAND.get());
            event.registerFluidType(new IClientFluidTypeExtensions() {
                @Override
                public ResourceLocation getStillTexture() {
                    return Sternweber.id("block/starlight");
                }

                @Override
                public ResourceLocation getFlowingTexture() {
                    return Sternweber.id("block/starlight");
                }
            }, ModContent.STARLIGHT_TYPE.get());
        });
        modBus.addListener((RegisterGuiLayersEvent event) ->
                event.registerAbove(VanillaGuiLayers.HOTBAR, Sternweber.id("wand"), WandHud::render));
        NeoForge.EVENT_BUS.addListener(SkyFx::render);
        NeoForge.EVENT_BUS.addListener(BeastBook::renderPlaces);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            SkyFx.clear();
            BeastBook.clear();
        });
        NeoForge.EVENT_BUS.addListener(SternweberClient::scroll);
    }

    /** Schleichen und Mausrad wechselt den Zauber statt des Platzes in der Schnellleiste. */
    private static void scroll(InputEvent.MouseScrollingEvent event) {
        var player = Minecraft.getInstance().player;
        if (player != null && player.isShiftKeyDown() && player.getMainHandItem().getItem() instanceof WandItem && event.getScrollDeltaY() != 0) {
            PacketDistributor.sendToServer(new CyclePayload(event.getScrollDeltaY() < 0));
            event.setCanceled(true);
        }
    }
}
