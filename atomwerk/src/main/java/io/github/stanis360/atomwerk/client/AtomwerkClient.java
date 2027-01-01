package io.github.stanis360.atomwerk.client;

import io.github.stanis360.atomwerk.Atomwerk;
import io.github.stanis360.atomwerk.Content;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@Mod(value = Atomwerk.ID, dist = Dist.CLIENT)
public final class AtomwerkClient {
    public AtomwerkClient(IEventBus bus) {
        bus.addListener((RegisterMenuScreensEvent event) -> event.register(Content.MENU.get(), PanelScreen::new));
        bus.addListener((RegisterMenuScreensEvent event) -> event.register(Content.BOARD.get(), BoardScreen::of));
        NeoForge.EVENT_BUS.addListener(Beacon::render);
        bus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(Content.TUBE_ENTITY.get(), context -> new TubeRenderer());
            event.registerBlockEntityRenderer(Content.HAND_SPLITTER.get(), context -> new MachineRenderer<>());
            event.registerBlockEntityRenderer(Content.SPLITTER.get(), context -> new MachineRenderer<>());
            event.registerBlockEntityRenderer(Content.CATCHER.get(), context -> new MachineRenderer<>());
            event.registerBlockEntityRenderer(Content.FUSER.get(), context -> new MachineRenderer<>());
            event.registerBlockEntityRenderer(Content.TABLE_ENTITY.get(), context -> new TableRenderer());
            event.registerBlockEntityRenderer(Content.DISPLAY_ENTITY.get(), context -> new DisplayRenderer());
            event.registerBlockEntityRenderer(Content.CORE_ENTITY.get(), context -> new CoreRenderer());
        });
    }
}
