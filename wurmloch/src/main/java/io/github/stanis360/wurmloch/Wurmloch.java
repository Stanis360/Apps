package io.github.stanis360.wurmloch;

import io.github.stanis360.wurmloch.block.Factory;
import io.github.stanis360.wurmloch.block.LinkHole;
import io.github.stanis360.wurmloch.block.Machine;
import io.github.stanis360.wurmloch.data.Smelting;
import io.github.stanis360.wurmloch.net.FetchPayload;
import io.github.stanis360.wurmloch.net.OverviewPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(Wurmloch.ID)
public final class Wurmloch {
    public static final String ID = "wurmloch";

    public Wurmloch(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, Config.CLIENT_SPEC);
        modBus.addListener(Wurmloch::capabilities);
        modBus.addListener((RegisterPayloadHandlersEvent event) ->
                event.registrar("3").playToServer(FetchPayload.TYPE, FetchPayload.CODEC, FetchPayload::handle)
                        .playToClient(OverviewPayload.TYPE, OverviewPayload.CODEC, OverviewPayload::handle));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            LinkHole.clear();
            Factory.clear();
            Machine.clear();
        });
        NeoForge.EVENT_BUS.addListener(Factory::click);
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> Smelting.clear());
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        for (Kind kind : Kind.values()) {
            var type = ModContent.entityType(kind);
            if (kind.inputs + kind.outputs > 0) {
                event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type, (machine, side) -> machine.automation());
            }
            if (kind.power != Kind.Power.NONE) {
                event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, type, (machine, side) -> machine.energy());
            }
            if (kind == Kind.SPRING_HOLE) {
                event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, type, (machine, side) -> machine.fluids());
            }
        }
        Block[] frames = {ModContent.FRAME_DARK.get(), ModContent.FRAME_LIGHT.get(), ModContent.FRAME_BRASS.get(), ModContent.FRAME_LAMP.get()};
        event.registerBlock(Capabilities.ItemHandler.BLOCK, (level, pos, state, entity, side) -> {
            Factory factory = Factory.at(level, pos);
            return factory == null ? null : factory.automation();
        }, frames);
        event.registerBlock(Capabilities.EnergyStorage.BLOCK, (level, pos, state, entity, side) -> {
            Factory factory = Factory.at(level, pos);
            return factory == null ? null : factory.energy();
        }, frames);
    }
}
