package io.github.stanis360.wurmloch.client;

import io.github.stanis360.wurmloch.Kind;
import io.github.stanis360.wurmloch.ModContent;
import io.github.stanis360.wurmloch.Wurmloch;
import io.github.stanis360.wurmloch.menu.MachineMenu;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = Wurmloch.ID, dist = Dist.CLIENT)
public final class WurmlochClient {
    public WurmlochClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModContent.MENU.get(), WurmlochClient::screen));
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> ItemProperties.register(ModContent.ECHO_SPHERE.get(), Wurmloch.id("filled"),
                (stack, level, entity, seed) -> stack.has(ModContent.CAUGHT.get()) ? 1 : 0)));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            for (Kind kind : Kind.values()) {
                if (kind.big) {
                    event.registerBlockEntityRenderer(ModContent.entityType(kind), context -> new WormholeRenderer());
                }
            }
        });
    }

    private static AbstractContainerScreen<MachineMenu> screen(MachineMenu menu, Inventory inventory, Component title) {
        return menu.machine.kind == Kind.CONTROL_ROOM ? new ControlScreen(menu, inventory, title) : new MachineScreen(menu, inventory, title);
    }
}
