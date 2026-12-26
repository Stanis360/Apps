package io.github.stanis360.schleimlabor;

import io.github.stanis360.schleimlabor.net.JarAction;
import io.github.stanis360.schleimlabor.work.Works;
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

@Mod(Schleimlabor.ID)
public final class Schleimlabor {
    public static final String ID = "schleimlabor";

    public Schleimlabor(IEventBus modBus, ModContainer container) {
        Content.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, LabConfig.SPEC);
        modBus.addListener(Schleimlabor::capabilities);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").playToServer(JarAction.TYPE, JarAction.CODEC, JarAction::handle));
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> Works.clear());
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Content.JAR_ENTITY.get(), (jar, side) -> jar.automation());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, Content.JAR_ENTITY.get(), (jar, side) -> jar.fluids());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Content.BREEDER_ENTITY.get(), (breeder, side) -> breeder.automation());
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
