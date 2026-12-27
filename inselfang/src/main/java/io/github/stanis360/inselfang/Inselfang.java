package io.github.stanis360.inselfang;

import io.github.stanis360.inselfang.data.IslandYields;
import io.github.stanis360.inselfang.data.Logbook;
import io.github.stanis360.inselfang.net.HookPayload;
import io.github.stanis360.inselfang.net.LogbookPayload;
import io.github.stanis360.inselfang.net.StoreClickPayload;
import io.github.stanis360.inselfang.net.StorePayload;
import io.github.stanis360.inselfang.net.YieldsPayload;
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
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(Inselfang.ID)
public final class Inselfang {
    public static final String ID = "inselfang";

    public Inselfang(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, FangConfig.SERVER);
        container.registerConfig(ModConfig.Type.CLIENT, FangConfig.CLIENT);
        modBus.addListener(Inselfang::registerCapabilities);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToClient(StorePayload.TYPE, StorePayload.CODEC, StorePayload::handle)
                .playToClient(LogbookPayload.TYPE, LogbookPayload.CODEC, LogbookPayload::handle)
                .playToClient(YieldsPayload.TYPE, YieldsPayload.CODEC, YieldsPayload::handle)
                .playToServer(HookPayload.TYPE, HookPayload.CODEC, HookPayload::handle)
                .playToServer(StoreClickPayload.TYPE, StoreClickPayload.CODEC, StoreClickPayload::handle));

        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent event) -> event.addListener(IslandYields.INSTANCE));
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> IslandYields.INSTANCE.invalidate());
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> {
            YieldsPayload yields = YieldsPayload.create();
            LogbookPayload book = Logbook.of(event.getPlayerList().getServer()).payload();
            event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, yields, book));
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> FangCommand.register(event.getDispatcher()));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.WINCH_ENTITY.get(), (winch, side) -> winch.automationItems(side));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModContent.WINCH_ENTITY.get(), (winch, side) -> winch.energyInput());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModContent.WINCH_ENTITY.get(), (winch, side) -> winch.fluidOutput());
    }
}
