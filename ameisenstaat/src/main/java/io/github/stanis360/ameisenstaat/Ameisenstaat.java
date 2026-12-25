package io.github.stanis360.ameisenstaat;

import io.github.stanis360.ameisenstaat.block.Nests;
import io.github.stanis360.ameisenstaat.compat.Ae2Compat;
import io.github.stanis360.ameisenstaat.net.NestAction;
import io.github.stanis360.ameisenstaat.test.Ae2GameTests;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

@Mod(Ameisenstaat.ID)
public final class Ameisenstaat {
    public static final String ID = "ameisenstaat";

    public Ameisenstaat(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, AntConfig.SPEC);
        modBus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.NEST_ENTITY.get(), (nest, side) -> nest.automation());
            event.registerBlock(Capabilities.ItemHandler.BLOCK, (level, pos, state, be, side) -> {
                var nest = Nests.at(level, pos);
                return nest == null ? null : nest.automation();
            }, ModContent.GLASS.get());
            if (ModList.get().isLoaded("ae2")) {
                Ae2Compat.register(event);
            }
        });
        modBus.addListener((RegisterGameTestsEvent event) -> {
            if (ModList.get().isLoaded("ae2")) {
                event.register(Ae2GameTests.class);
            }
        });
        modBus.addListener((RegisterDataMapTypesEvent event) -> event.register(ModContent.ANT_FOOD));
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToServer(NestAction.TYPE, NestAction.CODEC, NestAction::handle));
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> Nests.forget(event.getLevel()));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
