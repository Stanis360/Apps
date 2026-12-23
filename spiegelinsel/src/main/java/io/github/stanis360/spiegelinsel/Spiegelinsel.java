package io.github.stanis360.spiegelinsel;

import io.github.stanis360.spiegelinsel.net.StoreClickPayload;
import io.github.stanis360.spiegelinsel.net.StoreListPayload;
import io.github.stanis360.spiegelinsel.reverse.ReverseIndex;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

@Mod(Spiegelinsel.ID)
public final class Spiegelinsel {
    public static final String ID = "spiegelinsel";

    public Spiegelinsel(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, MirrorConfig.SERVER);
        container.registerConfig(ModConfig.Type.CLIENT, MirrorConfig.CLIENT);
        modBus.addListener(Spiegelinsel::registerCapabilities);
        modBus.addListener((RegisterDataMapTypesEvent event) -> event.register(ModContent.COPY_COST));
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToClient(StoreListPayload.TYPE, StoreListPayload.CODEC, StoreListPayload::handle)
                .playToServer(StoreClickPayload.TYPE, StoreClickPayload.CODEC, StoreClickPayload::handle));
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> ReverseIndex.forget());
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.MIRROR_ENTITY.get(), (mirror, side) -> mirror.automationItems(side));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModContent.MIRROR_ENTITY.get(), (mirror, side) -> mirror.energyInput());
    }
}
