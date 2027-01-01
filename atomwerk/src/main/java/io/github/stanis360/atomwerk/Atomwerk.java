package io.github.stanis360.atomwerk;

import io.github.stanis360.atomwerk.ring.Rings;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

@Mod(Atomwerk.ID)
public final class Atomwerk {
    public static final String ID = "atomwerk";

    public Atomwerk(IEventBus bus) {
        Content.register(bus);
        bus.addListener(Atomwerk::capabilities);
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level) {
                Rings.tick(level);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> Rings.clear());
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Content.SPLITTER.get(), (m, side) -> new Access(m.slots(), true));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Content.CATCHER.get(), (m, side) -> new Access(m.slots(), false));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Content.FUSER.get(), (m, side) -> new Access(m.slots(), false));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, Content.SPLITTER.get(), (m, side) -> m.power);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, Content.FUSER.get(), (m, side) -> m.power);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, Content.COLLECTOR.get(), (m, side) -> m.power);
    }
}
