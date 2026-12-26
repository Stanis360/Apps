package io.github.stanis360.lagerkrake;

import io.github.stanis360.lagerkrake.block.KrakenBlock;
import io.github.stanis360.lagerkrake.block.Krakens;
import io.github.stanis360.lagerkrake.net.ArmPacket;
import io.github.stanis360.lagerkrake.net.AnswerPacket;
import io.github.stanis360.lagerkrake.net.KrakenAction;
import io.github.stanis360.lagerkrake.net.PatternPacket;
import io.github.stanis360.lagerkrake.net.StatePacket;
import io.github.stanis360.lagerkrake.net.StockPacket;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

@Mod(Lagerkrake.ID)
public final class Lagerkrake {
    public static final String ID = "lagerkrake";

    public Lagerkrake(IEventBus modBus, ModContainer container) {
        KrakenContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, KrakenConfig.SPEC);
        modBus.addListener((RegisterCapabilitiesEvent event) ->
                event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, KrakenContent.KRAKEN_ENTITY.get(), (kraken, side) -> kraken.intake()));
        modBus.addListener((RegisterDataMapTypesEvent event) -> event.register(KrakenContent.FOOD));
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToServer(KrakenAction.TYPE, KrakenAction.CODEC, KrakenAction::handle)
                .playToServer(PatternPacket.TYPE, PatternPacket.CODEC, PatternPacket::handle)
                .playToClient(StockPacket.TYPE, StockPacket.CODEC, StockPacket::handle)
                .playToClient(StatePacket.TYPE, StatePacket.CODEC, StatePacket::handle)
                .playToClient(AnswerPacket.TYPE, AnswerPacket.CODEC, AnswerPacket::handle)
                .playToClient(ArmPacket.TYPE, ArmPacket.CODEC, ArmPacket::handle));
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> Krakens.forget(event.getLevel()));
        NeoForge.EVENT_BUS.addListener(KrakenBlock::allowSneaking);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
