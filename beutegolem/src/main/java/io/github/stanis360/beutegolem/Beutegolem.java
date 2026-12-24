package io.github.stanis360.beutegolem;

import io.github.stanis360.beutegolem.data.Area;
import io.github.stanis360.beutegolem.entity.GolemEntity;
import io.github.stanis360.beutegolem.net.GatePayload;
import io.github.stanis360.beutegolem.net.LootClickPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

@Mod(Beutegolem.ID)
public final class Beutegolem {
    public static final String ID = "beutegolem";

    public Beutegolem(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, GolemConfig.SPEC);
        modBus.addListener((RegisterCapabilitiesEvent event) ->
                event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.GATE_ENTITY.get(), (gate, side) -> gate.automationItems(side)));
        modBus.addListener((DataPackRegistryEvent.NewRegistry event) -> event.dataPackRegistry(Area.REGISTRY, Area.CODEC, Area.CODEC));
        modBus.addListener((RegisterDataMapTypesEvent event) -> event.register(ModContent.PATCH));
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(ModContent.GOLEM.get(), GolemEntity.attributes().build()));
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToClient(GatePayload.TYPE, GatePayload.CODEC, GatePayload::handle)
                .playToServer(LootClickPayload.TYPE, LootClickPayload.CODEC, LootClickPayload::handle));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
