package io.github.stanis360.klangkraftwerk;

import io.github.stanis360.klangkraftwerk.net.SetBarPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(Klangkraftwerk.ID)
public final class Klangkraftwerk {
    public static final String ID = "klangkraftwerk";

    public Klangkraftwerk(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, KlangConfig.SERVER);
        container.registerConfig(ModConfig.Type.CLIENT, KlangConfig.CLIENT);
        modBus.addListener(Klangkraftwerk::registerCapabilities);
        modBus.addListener((RegisterPayloadHandlersEvent event) ->
                event.registrar("1").playToServer(SetBarPayload.TYPE, SetBarPayload.CODEC, SetBarPayload::handle));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.HEART_ENTITY.get(), (heart, side) -> heart.automationItems());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModContent.HEART_ENTITY.get(), (heart, side) -> heart.energyOutput());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModContent.CRYSTAL_ENTITY.get(), (crystal, side) -> crystal.energyOutput());
    }
}
