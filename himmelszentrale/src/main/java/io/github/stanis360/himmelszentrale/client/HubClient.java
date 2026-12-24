package io.github.stanis360.himmelszentrale.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.stanis360.himmelszentrale.Himmelszentrale;
import io.github.stanis360.himmelszentrale.ModContent;
import io.github.stanis360.himmelszentrale.net.RequestPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

@Mod(value = Himmelszentrale.ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = Himmelszentrale.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class HubClient {
    /** Anfangs unbelegt, in großen Modpacks ist jede Taste schon vergeben. */
    private static final KeyMapping OPEN = new KeyMapping("key.himmelszentrale.open", InputConstants.UNKNOWN.getValue(), "key.categories.himmelszentrale");

    public HubClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        NeoForge.EVENT_BUS.addListener(Marker::render);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientHub.clear());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            Marker.tick();
            while (OPEN.consumeClick()) {
                if (Minecraft.getInstance().player != null) {
                    PacketDistributor.sendToServer(new RequestPayload(true));
                }
            }
        });
    }

    @SubscribeEvent
    static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModContent.SCREEN_ENTITY.get(), context -> new ScreenRenderer());
    }

    @SubscribeEvent
    static void keys(RegisterKeyMappingsEvent event) {
        event.register(OPEN);
    }
}
