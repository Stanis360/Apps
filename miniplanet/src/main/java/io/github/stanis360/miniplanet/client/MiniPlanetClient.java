package io.github.stanis360.miniplanet.client;

import io.github.stanis360.miniplanet.MiniPlanet;
import io.github.stanis360.miniplanet.ModContent;
import io.github.stanis360.miniplanet.item.CapsuleItem;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@Mod(value = MiniPlanet.ID, dist = Dist.CLIENT)
public final class MiniPlanetClient {
    public MiniPlanetClient(IEventBus modBus) {
        modBus.addListener((RegisterMenuScreensEvent event) -> {
            event.register(ModContent.ANCHOR_MENU.get(), AnchorScreen::new);
            event.register(ModContent.MACHINE_MENU.get(), MachineScreen::new);
        });
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() ->
                ItemProperties.register(ModContent.CAPSULE.get(), MiniPlanet.id("full"),
                        (stack, level, entity, seed) -> CapsuleItem.isFull(stack) ? 1 : 0)));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(ModContent.ANCHOR_ENTITY.get(), context -> new AnchorRenderer());
            event.registerBlockEntityRenderer(ModContent.LASER_ENTITY.get(), context -> new LaserRenderer());
            event.registerBlockEntityRenderer(ModContent.ORBIT_ENTITY.get(), context -> new OrbitRenderer());
            event.registerBlockEntityRenderer(ModContent.SHELL_ENTITY.get(), context -> new ShellRenderer());
            event.registerBlockEntityRenderer(ModContent.STAR_ENTITY.get(), context -> new StarRenderer());
        });
    }
}
