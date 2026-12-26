package io.github.stanis360.schwarzesloch;

import io.github.stanis360.schwarzesloch.net.LootClickPayload;
import io.github.stanis360.schwarzesloch.net.LootListPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

@Mod(SchwarzesLoch.ID)
public final class SchwarzesLoch {
    public static final String ID = "schwarzesloch";

    public SchwarzesLoch(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, HoleConfig.SERVER);
        container.registerConfig(ModConfig.Type.CLIENT, HoleConfig.CLIENT);
        modBus.addListener(SchwarzesLoch::registerCapabilities);
        modBus.addListener((RegisterDataMapTypesEvent event) -> event.register(ModContent.MASS));
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToClient(LootListPayload.TYPE, LootListPayload.CODEC, LootListPayload::handle)
                .playToServer(LootClickPayload.TYPE, LootClickPayload.CODEC, LootClickPayload::handle));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.HOLE_ENTITY.get(), (hole, side) -> hole.automationItems(side));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModContent.HOLE_ENTITY.get(), (hole, side) -> hole.energyInput());
    }
}
