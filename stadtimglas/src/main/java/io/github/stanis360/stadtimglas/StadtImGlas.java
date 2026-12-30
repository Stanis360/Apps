package io.github.stanis360.stadtimglas;

import io.github.stanis360.stadtimglas.block.Cities;
import io.github.stanis360.stadtimglas.block.CityBlockEntity;
import io.github.stanis360.stadtimglas.compat.Ae2Compat;
import io.github.stanis360.stadtimglas.data.WishList;
import io.github.stanis360.stadtimglas.net.NetworkPayload;
import io.github.stanis360.stadtimglas.net.OrderPayload;
import io.github.stanis360.stadtimglas.test.Ae2GameTests;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(StadtImGlas.ID)
public final class StadtImGlas {
    public static final String ID = "stadtimglas";

    public StadtImGlas(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, CityConfig.SERVER);
        container.registerConfig(ModConfig.Type.CLIENT, CityConfig.CLIENT);
        modBus.addListener(StadtImGlas::registerCapabilities);
        modBus.addListener((RegisterPayloadHandlersEvent event) ->
                event.registrar("2").playToServer(OrderPayload.TYPE, OrderPayload.CODEC, OrderPayload::handle)
                        .playToClient(NetworkPayload.TYPE, NetworkPayload.CODEC, NetworkPayload::handle));
        modBus.addListener((RegisterGameTestsEvent event) -> {
            if (ModList.get().isLoaded("ae2")) {
                event.register(Ae2GameTests.class);
            }
        });
        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent event) -> event.addListener(new WishList()));
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> Cities.forget(event.getLevel()));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    /** Rohre und Kabel dürfen an jeder Stelle der Kuppel anschließen, nicht nur am unsichtbaren Kern. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.CITY_ENTITY.get(), (city, side) -> city.automation());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModContent.CITY_ENTITY.get(), (city, side) -> city.energyInput());
        event.registerBlock(Capabilities.ItemHandler.BLOCK, (level, pos, state, be, side) -> {
            CityBlockEntity city = Cities.at(level, pos);
            return city == null ? null : city.automation();
        }, ModContent.PART.get());
        event.registerBlock(Capabilities.EnergyStorage.BLOCK, (level, pos, state, be, side) -> {
            CityBlockEntity city = Cities.at(level, pos);
            return city == null ? null : city.energyInput();
        }, ModContent.PART.get());
        if (ModList.get().isLoaded("ae2")) {
            Ae2Compat.register(event);
        }
    }
}
