package io.github.stanis360.stahlhimmel;

import io.github.stanis360.stahlhimmel.block.Machine;
import io.github.stanis360.stahlhimmel.block.Plant;
import io.github.stanis360.stahlhimmel.cable.CableAction;
import io.github.stanis360.stahlhimmel.cable.CableState;
import io.github.stanis360.stahlhimmel.cable.Lines;
import io.github.stanis360.stahlhimmel.data.Recipes;
import io.github.stanis360.stahlhimmel.item.FlightBelt;
import io.github.stanis360.stahlhimmel.menu.Overview;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BucketItem;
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
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.fluids.capability.wrappers.FluidBucketWrapper;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(Stahlhimmel.ID)
public final class Stahlhimmel {
    public static final String ID = "stahlhimmel";

    public Stahlhimmel(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, Config.CLIENT_SPEC);
        modBus.addListener(Stahlhimmel::capabilities);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToServer(CableAction.TYPE, CableAction.CODEC, CableAction::handle)
                .playToClient(CableState.TYPE, CableState.CODEC, CableState::handle)
                .playToClient(Overview.TYPE, Overview.CODEC, Overview::handle));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> Lines.tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            Lines.stop();
            Plant.clear();
            Machine.clear();
        });
        NeoForge.EVENT_BUS.addListener(Plant::click);
        NeoForge.EVENT_BUS.addListener(FlightBelt::tick);
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> Recipes.clear());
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
            if (kind.tanksIn + kind.tanksOut > 0) {
                event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, type, (machine, side) -> machine.fluids());
            }
        }
        Block[] frames = {ModContent.FRAME_DARK.get(), ModContent.FRAME_LIGHT.get(), ModContent.FRAME_BRASS.get(), ModContent.FRAME_LAMP.get()};
        event.registerBlock(Capabilities.ItemHandler.BLOCK, (level, pos, state, entity, side) -> {
            Plant plant = Plant.at(level, pos);
            return plant == null ? null : plant.automation();
        }, frames);
        event.registerBlock(Capabilities.EnergyStorage.BLOCK, (level, pos, state, entity, side) -> {
            Plant plant = Plant.at(level, pos);
            return plant == null ? null : plant.energy();
        }, frames);
        event.registerBlock(Capabilities.FluidHandler.BLOCK, (level, pos, state, entity, side) -> {
            Plant plant = Plant.at(level, pos);
            return plant == null ? null : plant.fluids();
        }, frames);
        for (ModFluids.Entry fluid : ModFluids.ALL) {
            event.registerItem(Capabilities.FluidHandler.ITEM, (stack, context) -> new FluidBucketWrapper(stack), (BucketItem) fluid.bucket.get());
        }
    }
}
