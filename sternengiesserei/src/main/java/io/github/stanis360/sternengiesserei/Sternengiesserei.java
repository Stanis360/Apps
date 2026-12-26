package io.github.stanis360.sternengiesserei;

import io.github.stanis360.sternengiesserei.block.CasterBlockEntity;
import io.github.stanis360.sternengiesserei.block.ChannelBlockEntity;
import io.github.stanis360.sternengiesserei.block.Crucibles;
import io.github.stanis360.sternengiesserei.block.WheelBlockEntity;
import io.github.stanis360.sternengiesserei.cast.Casts;
import io.github.stanis360.sternengiesserei.cast.Melting;
import io.github.stanis360.sternengiesserei.item.Gifts;
import io.github.stanis360.sternengiesserei.net.CrucibleAction;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(Sternengiesserei.ID)
public final class Sternengiesserei {
    public static final String ID = "sternengiesserei";

    public Sternengiesserei(IEventBus modBus, ModContainer container) {
        Content.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, FoundryConfig.SPEC);
        modBus.addListener(Sternengiesserei::capabilities);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToServer(CrucibleAction.TYPE, CrucibleAction.CODEC, CrucibleAction::handle));
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> Crucibles.forget(event.getLevel()));
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> {
            Casts.clear();
            Melting.clear();
        });
        NeoForge.EVENT_BUS.addListener(Gifts::smeltDrops);
        NeoForge.EVENT_BUS.addListener(Gifts::digWide);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Gifts::collectDrops);
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Content.CRUCIBLE_ENTITY.get(), (crucible, side) -> crucible.automation());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, Content.CRUCIBLE_ENTITY.get(), (crucible, side) -> crucible.fluids());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, Content.COIL_ENTITY.get(), (coil, side) -> coil.input);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, Content.CELL_ENTITY.get(), (cell, side) -> cell.storage);
        // Jeder Block der Wand nimmt Erz an und gibt Metall ab.
        event.registerBlock(Capabilities.ItemHandler.BLOCK, (level, pos, state, be, side) -> {
            var crucible = Crucibles.at(level, pos);
            return crucible == null ? null : crucible.automation();
        }, Content.BRICKS.get(), Content.GLASS.get());
        event.registerBlock(Capabilities.FluidHandler.BLOCK, (level, pos, state, be, side) -> {
            var crucible = Crucibles.at(level, pos);
            return crucible == null ? null : crucible.fluids();
        }, Content.BRICKS.get(), Content.GLASS.get());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, Content.CHANNEL_ENTITY.get(), ChannelBlockEntity::fluids);
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, Content.CASTER_ENTITY.get(), (caster, side) -> caster.fluids());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Content.CASTER_ENTITY.get(), (CasterBlockEntity caster, Direction side) -> caster.automation());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, Content.WHEEL_ENTITY.get(), (wheel, side) -> wheel.fluids());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Content.WHEEL_ENTITY.get(), (WheelBlockEntity wheel, Direction side) -> wheel.automation());
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
