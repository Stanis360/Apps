package io.github.stanis360.sturmzucht;

import io.github.stanis360.sturmzucht.net.StrikePayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(Sturmzucht.ID)
public final class Sturmzucht {
    public static final String ID = "sturmzucht";

    public Sturmzucht(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, StormConfig.SERVER);
        container.registerConfig(ModConfig.Type.CLIENT, StormConfig.CLIENT);
        modBus.addListener(Sturmzucht::registerCapabilities);
        modBus.addListener((RegisterPayloadHandlersEvent event) ->
                event.registrar("1").playToClient(StrikePayload.TYPE, StrikePayload.CODEC, StrikePayload::handle));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.KETTLE_ENTITY.get(), (kettle, side) -> kettle.automationItems());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModContent.KETTLE_ENTITY.get(), (kettle, side) -> kettle.waterInput());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModContent.KETTLE_ENTITY.get(), (kettle, side) -> kettle.energyOutput());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModContent.MAST_ENTITY.get(), (mast, side) -> mast.energyOutput());
    }
}
