package io.github.stanis360.zeitriss;

import io.github.stanis360.zeitriss.data.Epochs;
import io.github.stanis360.zeitriss.entity.Echoes;
import io.github.stanis360.zeitriss.net.EpochsPayload;
import io.github.stanis360.zeitriss.net.StoreClickPayload;
import io.github.stanis360.zeitriss.net.StorePayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(Zeitriss.ID)
public final class Zeitriss {
    public static final String ID = "zeitriss";

    public Zeitriss(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, RiftConfig.SERVER);
        container.registerConfig(ModConfig.Type.CLIENT, RiftConfig.CLIENT);
        modBus.addListener(Zeitriss::registerCapabilities);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToClient(StorePayload.TYPE, StorePayload.CODEC, StorePayload::handle)
                .playToClient(EpochsPayload.TYPE, EpochsPayload.CODEC, EpochsPayload::handle)
                .playToServer(StoreClickPayload.TYPE, StoreClickPayload.CODEC, StoreClickPayload::handle));
        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent event) -> event.addListener(Epochs.INSTANCE));
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> Epochs.INSTANCE.invalidate());
        NeoForge.EVENT_BUS.addListener(Echoes::onDrops);
        NeoForge.EVENT_BUS.addListener(Echoes::onJoin);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.ANCHOR_ENTITY.get(), (anchor, side) -> anchor.automationItems());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModContent.ANCHOR_ENTITY.get(), (anchor, side) -> anchor.energyInput());
    }
}
