package io.github.stanis360.leviathan;

import io.github.stanis360.leviathan.data.CatchBook;
import io.github.stanis360.leviathan.data.SpeciesOres;
import io.github.stanis360.leviathan.net.BookPayload;
import io.github.stanis360.leviathan.net.OresPayload;
import io.github.stanis360.leviathan.net.StoreClickPayload;
import io.github.stanis360.leviathan.net.StorePayload;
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

@Mod(Leviathan.ID)
public final class Leviathan {
    public static final String ID = "leviathan";

    public Leviathan(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, LevConfig.SERVER);
        container.registerConfig(ModConfig.Type.CLIENT, LevConfig.CLIENT);
        modBus.addListener(Leviathan::registerCapabilities);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToClient(StorePayload.TYPE, StorePayload.CODEC, StorePayload::handle)
                .playToClient(BookPayload.TYPE, BookPayload.CODEC, BookPayload::handle)
                .playToClient(OresPayload.TYPE, OresPayload.CODEC, OresPayload::handle)
                .playToServer(StoreClickPayload.TYPE, StoreClickPayload.CODEC, StoreClickPayload::handle));

        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent event) -> event.addListener(SpeciesOres.INSTANCE));
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> SpeciesOres.INSTANCE.invalidate());
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> {
            OresPayload ores = OresPayload.create();
            BookPayload book = CatchBook.of(event.getPlayerList().getServer()).payload();
            event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, ores, book));
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> LevCommand.register(event.getDispatcher()));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.CRANE_ENTITY.get(), (machine, side) -> machine.pipe());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.DOCK_ENTITY.get(), (machine, side) -> machine.pipe());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.NEST_ENTITY.get(), (machine, side) -> machine.pipe());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModContent.CRANE_ENTITY.get(), (machine, side) -> machine.cable());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModContent.TOWER_ENTITY.get(), (machine, side) -> machine.cable());
    }
}
