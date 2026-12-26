package io.github.stanis360.miniplanet;

import io.github.stanis360.miniplanet.data.PlanetOres;
import io.github.stanis360.miniplanet.block.MachineBlockEntity;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;

@Mod(MiniPlanet.ID)
public final class MiniPlanet {
    public static final String ID = "miniplanet";

    public MiniPlanet(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, PlanetConfig.SPEC);
        modBus.addListener(MiniPlanet::registerCapabilities);
        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent event) -> event.addListener(PlanetOres.INSTANCE));
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> PlanetOres.INSTANCE.invalidate());
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.ANCHOR_ENTITY.get(),
                (anchor, side) -> anchor.automationItems());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModContent.ANCHOR_ENTITY.get(),
                (anchor, side) -> anchor.energyInput());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.LASER_ENTITY.get(),
                (laser, side) -> laser.automationItems());
        for (Supplier<? extends BlockEntityType<? extends MachineBlockEntity>> type
                : List.of(ModContent.ORBIT_ENTITY, ModContent.SHELL_ENTITY, ModContent.STAR_ENTITY)) {
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type.get(), (machine, side) -> machine.automationItems());
        }
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModContent.SHELL_ENTITY.get(),
                (shell, side) -> shell.energyOutput());
    }
}
