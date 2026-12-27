package io.github.stanis360.schleichrohre;

import io.github.stanis360.schleichrohre.line.Lines;
import io.github.stanis360.schleichrohre.net.PipeAction;
import io.github.stanis360.schleichrohre.net.PipeState;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(Schleichrohre.ID)
public final class Schleichrohre {
    public static final String ID = "schleichrohre";

    public Schleichrohre(IEventBus modBus, ModContainer container) {
        Content.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, PipeConfig.SPEC);
        modBus.addListener((RegisterCapabilitiesEvent event) ->
                event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Content.FUNNEL_ENTITY.get(), (funnel, side) -> funnel.items()));
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToServer(PipeAction.TYPE, PipeAction.CODEC, PipeAction::handle)
                .playToClient(PipeState.TYPE, PipeState.CODEC, PipeState::handle));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> Lines.tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> Lines.stop());
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
