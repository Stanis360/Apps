package io.github.stanis360.weltenbaum;

import io.github.stanis360.weltenbaum.data.FruitLoot;
import io.github.stanis360.weltenbaum.data.Powers;
import io.github.stanis360.weltenbaum.net.FruitDataPayload;
import io.github.stanis360.weltenbaum.net.FruitFlightPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(Weltenbaum.ID)
public final class Weltenbaum {
    public static final String ID = "weltenbaum";

    public Weltenbaum(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, TreeConfig.SPEC);
        modBus.addListener(Weltenbaum::registerCapabilities);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToClient(FruitFlightPayload.TYPE, FruitFlightPayload.CODEC, FruitFlightPayload::handle)
                .playToClient(FruitDataPayload.TYPE, FruitDataPayload.CODEC, FruitDataPayload::handle));

        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent event) -> event.addListener(FruitLoot.INSTANCE));
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> FruitLoot.INSTANCE.invalidate());
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> {
            FruitDataPayload payload = FruitDataPayload.create();
            event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, payload));
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> TreeCommand.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> Powers.apply(event.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent event) -> {
            Powers.apply(event.getEntity());
            event.getEntity().setHealth(event.getEntity().getMaxHealth());
        });
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.HEART_ENTITY.get(), (heart, side) -> heart.automationItems());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModContent.HEART_ENTITY.get(), (heart, side) -> heart.waterInput());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.BASKET_ENTITY.get(), (basket, side) -> basket.automationItems());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModContent.BASKET_ENTITY.get(), (basket, side) -> basket.waterInput());
    }
}
