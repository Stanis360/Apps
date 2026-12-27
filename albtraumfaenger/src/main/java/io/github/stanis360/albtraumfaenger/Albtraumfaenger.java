package io.github.stanis360.albtraumfaenger;

import io.github.stanis360.albtraumfaenger.player.DreamEvents;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(Albtraumfaenger.ID)
public final class Albtraumfaenger {
    public static final String ID = "albtraumfaenger";

    public Albtraumfaenger(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, DreamConfig.SERVER);
        container.registerConfig(ModConfig.Type.CLIENT, DreamConfig.CLIENT);
        modBus.addListener((RegisterCapabilitiesEvent event) -> event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
                ModContent.CATCHER_ENTITY.get(), (catcher, side) -> catcher.automationItems()));
        NeoForge.EVENT_BUS.register(DreamEvents.class);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
