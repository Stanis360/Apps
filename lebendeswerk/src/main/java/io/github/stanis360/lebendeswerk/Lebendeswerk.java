package io.github.stanis360.lebendeswerk;

import com.mojang.logging.LogUtils;
import io.github.stanis360.lebendeswerk.block.Creatures;
import io.github.stanis360.lebendeswerk.block.Nerves;
import io.github.stanis360.lebendeswerk.item.Living;
import io.github.stanis360.lebendeswerk.item.SuitEvents;
import io.github.stanis360.lebendeswerk.me.MeNerves;
import io.github.stanis360.lebendeswerk.net.GraftAction;
import io.github.stanis360.lebendeswerk.net.WorkAction;
import io.github.stanis360.lebendeswerk.net.WorkState;
import io.github.stanis360.lebendeswerk.work.Ways;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.energy.ComponentEnergyStorage;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.slf4j.Logger;

@Mod(Lebendeswerk.ID)
public final class Lebendeswerk {
    public static final String ID = "lebendeswerk";
    public static final Logger LOG = LogUtils.getLogger();

    public Lebendeswerk(IEventBus modBus, ModContainer container) {
        Content.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, WorkConfig.SPEC);
        modBus.addListener(Lebendeswerk::capabilities);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToServer(WorkAction.TYPE, WorkAction.CODEC, WorkAction::handle)
                .playToServer(GraftAction.TYPE, GraftAction.CODEC, GraftAction::handle)
                .playToClient(WorkState.TYPE, WorkState.CODEC, WorkState::handle));
        if (ModList.get().isLoaded("ae2")) {
            Nerves.Source.create = MeNerves::new;
        }
        SuitEvents.register(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> Creatures.forget(event.getLevel()));
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> Ways.clear());
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Content.NEST_ENTITY.get(), (nest, side) -> nest.automation());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, Content.NEST_ENTITY.get(), (nest, side) -> nest.fluids());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, Content.NEST_ENTITY.get(), (nest, side) -> nest.power());
        Content.SUIT.values().forEach(item -> event.registerItem(Capabilities.EnergyStorage.ITEM,
                (stack, context) -> new ComponentEnergyStorage(stack, Content.CHARGE.get(), Living.capacity(stack), Living.capacity(stack), 0), item));
        // Jede Wand nimmt Rohre und Kabel an.
        Block[] house = {Content.WALL.get(), Content.GLASS.get(), Content.STEP.get(), Content.ROOM.get(), Content.FURNITURE.get(), Content.BED.get()};
        event.registerBlock(Capabilities.ItemHandler.BLOCK, (level, pos, state, be, side) -> {
            var nest = Creatures.at(level, pos);
            return nest == null ? null : nest.automation();
        }, house);
        event.registerBlock(Capabilities.FluidHandler.BLOCK, (level, pos, state, be, side) -> {
            var nest = Creatures.at(level, pos);
            return nest == null ? null : nest.fluids();
        }, house);
        event.registerBlock(Capabilities.EnergyStorage.BLOCK, (level, pos, state, be, side) -> {
            var nest = Creatures.at(level, pos);
            return nest == null ? null : nest.power();
        }, house);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
