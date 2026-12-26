package io.github.stanis360.lebendeswerkzeug;

import io.github.stanis360.lebendeswerkzeug.net.ToolAction;
import io.github.stanis360.lebendeswerkzeug.tool.Digging;
import io.github.stanis360.lebendeswerkzeug.tool.Drops;
import io.github.stanis360.lebendeswerkzeug.tool.Fighting;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

@Mod(LebendesWerkzeug.ID)
public final class LebendesWerkzeug {
    public static final String ID = "lebendeswerkzeug";

    public LebendesWerkzeug(IEventBus modBus, ModContainer container) {
        Content.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, ToolConfig.SPEC);
        modBus.addListener((RegisterCapabilitiesEvent event) ->
                event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Content.OFFSHOOT_ENTITY.get(), (offshoot, side) -> offshoot.automation()));
        modBus.addListener((RegisterDataMapTypesEvent event) -> event.register(Content.FOOD));
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").playToServer(ToolAction.TYPE, ToolAction.CODEC, ToolAction::handle));
        // Zuletzt an der Reihe: Hat jemand den Abbau verboten, kommt auch nichts daneben mit.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Digging::onBreak);
        NeoForge.EVENT_BUS.addListener(Digging::tick);
        NeoForge.EVENT_BUS.addListener(Drops::onBlock);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, Drops::onKill);
        NeoForge.EVENT_BUS.addListener(Fighting::onDeath);
        NeoForge.EVENT_BUS.addListener(Fighting::onFall);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
