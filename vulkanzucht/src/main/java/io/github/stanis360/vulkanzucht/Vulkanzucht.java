package io.github.stanis360.vulkanzucht;

import io.github.stanis360.vulkanzucht.net.EruptionPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(Vulkanzucht.ID)
public final class Vulkanzucht {
    public static final String ID = "vulkanzucht";

    public Vulkanzucht(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, VolcanoConfig.SERVER);
        container.registerConfig(ModConfig.Type.CLIENT, VolcanoConfig.CLIENT);
        modBus.addListener(Vulkanzucht::registerCapabilities);
        modBus.addListener((RegisterPayloadHandlersEvent event) ->
                event.registrar("1").playToClient(EruptionPayload.TYPE, EruptionPayload.CODEC, EruptionPayload::handle));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.CORE_ENTITY.get(), (core, side) -> core.automationItems());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModContent.CORE_ENTITY.get(), (core, side) -> core.lavaOutput());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModContent.CORE_ENTITY.get(), (core, side) -> core.energyOutput());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModContent.TAP_ENTITY.get(), (tap, side) -> tap.energyOutput());
    }
}
