package io.github.stanis360.wetterwerkstatt;

import io.github.stanis360.wetterwerkstatt.net.CellsPayload;
import io.github.stanis360.wetterwerkstatt.net.MeteorPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(Wetterwerkstatt.ID)
public final class Wetterwerkstatt {
    public static final String ID = "wetterwerkstatt";

    public Wetterwerkstatt(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, WeatherConfig.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, WeatherConfig.CLIENT_SPEC);
        modBus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.CATCHER_ENTITY.get(), (be, side) -> be.automation());
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.TRAY_ENTITY.get(), (be, side) -> be.automation());
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.MIXER_ENTITY.get(), (be, side) -> be.automation());
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.CANNON_ENTITY.get(), (be, side) -> be.automation());
        });
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToClient(CellsPayload.TYPE, CellsPayload.CODEC, CellsPayload::handle)
                .playToClient(MeteorPayload.TYPE, MeteorPayload.CODEC, MeteorPayload::handle));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
