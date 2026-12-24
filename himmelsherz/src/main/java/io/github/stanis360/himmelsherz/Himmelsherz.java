package io.github.stanis360.himmelsherz;

import io.github.stanis360.himmelsherz.data.Goal;
import io.github.stanis360.himmelsherz.net.EndlessPayload;
import io.github.stanis360.himmelsherz.world.Flight;
import io.github.stanis360.himmelsherz.world.HeartCommand;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

@Mod(Himmelsherz.ID)
public final class Himmelsherz {
    public static final String ID = "himmelsherz";

    public Himmelsherz(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, HeartConfig.SPEC);
        modBus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.PEDESTAL_ENTITY.get(), (heart, side) -> heart.automationItems());
            event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModContent.PEDESTAL_ENTITY.get(), (heart, side) -> heart.energyPort());
        });
        modBus.addListener((DataPackRegistryEvent.NewRegistry event) -> event.dataPackRegistry(Goal.REGISTRY, Goal.CODEC, Goal.CODEC));
        modBus.addListener((RegisterPayloadHandlersEvent event) ->
                event.registrar("1").playToServer(EndlessPayload.TYPE, EndlessPayload.STREAM_CODEC, EndlessPayload::handle));
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> HeartCommand.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> Flight.apply(event.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent event) -> Flight.apply(event.getEntity()));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
