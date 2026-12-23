package io.github.stanis360.vulkanzucht.client;

import io.github.stanis360.vulkanzucht.ModContent;
import io.github.stanis360.vulkanzucht.VolcanoConfig;
import io.github.stanis360.vulkanzucht.Vulkanzucht;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Vulkanzucht.ID, dist = Dist.CLIENT)
public final class VulkanzuchtClient {
    public VulkanzuchtClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModContent.CORE_MENU.get(), CoreScreen::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(ModContent.CORE_ENTITY.get(), context -> new VolcanoRenderer());
            event.registerBlockEntityRenderer(ModContent.TAP_ENTITY.get(), context -> new TurbineRenderer());
        });
        modBus.addListener((ModelEvent.RegisterAdditional event) -> TurbineRenderer.WHEELS.values().forEach(event::register));
        modBus.addListener((ModelEvent.BakingCompleted event) -> VolcanoView.forgetAll());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> VolcanoView.tickAll());
        NeoForge.EVENT_BUS.addListener(VulkanzuchtClient::shake);
    }

    /** Bei Ausbrüchen wackelt das Bild ein wenig. */
    private static void shake(ViewportEvent.ComputeCameraAngles event) {
        float strength = VolcanoConfig.SHAKE.get().floatValue() * VolcanoView.shakeAt(event.getCamera().getPosition());
        if (strength <= 0 || Minecraft.getInstance().isPaused()) {
            return;
        }
        float time = (float) ((event.getCamera().getEntity().tickCount + event.getPartialTick()) % 10000);
        event.setRoll(event.getRoll() + strength * 1.1f * Mth.sin(time * 1.7f));
        event.setPitch(event.getPitch() + strength * 0.8f * Mth.sin(time * 2.3f + 1));
        event.setYaw(event.getYaw() + strength * 0.6f * Mth.sin(time * 1.9f + 2));
    }
}
