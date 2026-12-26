package io.github.stanis360.waldriese;

import io.github.stanis360.waldriese.block.NestBlock;
import io.github.stanis360.waldriese.net.NestAction;
import io.github.stanis360.waldriese.net.StatePacket;
import io.github.stanis360.waldriese.net.TreePacket;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.AlterGroundEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(Waldriese.ID)
public final class Waldriese {
    public static final String ID = "waldriese";

    public Waldriese(IEventBus modBus, ModContainer container) {
        WaldContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, GiantConfig.SPEC);
        modBus.addListener((RegisterCapabilitiesEvent event) ->
                event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, WaldContent.NEST_ENTITY.get(), (nest, side) -> nest.pipes()));
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToServer(NestAction.TYPE, NestAction.CODEC, NestAction::handle)
                .playToClient(StatePacket.TYPE, StatePacket.CODEC, StatePacket::handle)
                .playToClient(TreePacket.TYPE, TreePacket.CODEC, TreePacket::handle));
        NeoForge.EVENT_BUS.addListener(Waldriese::keepSoil);
        NeoForge.EVENT_BUS.addListener(NestBlock::allowSneaking);
    }

    /** Dicke Fichten verwandeln den Boden um sich in Podsol. Waldboden soll Waldboden bleiben. */
    private static void keepSoil(AlterGroundEvent event) {
        AlterGroundEvent.StateProvider old = event.getStateProvider();
        var level = event.getContext().level();
        event.setStateProvider((random, pos) -> {
            // Gemeldet wird nur die Spalte. Minecraft nimmt darin den obersten Erdblock, also suchen wir genauso.
            for (int i = 2; i >= -3; i--) {
                BlockPos at = pos.above(i);
                if (Feature.isGrassOrDirt(level, at)) {
                    return level.isStateAtPosition(at, state -> state.is(WaldContent.SOIL.get())) ? WaldContent.SOIL.get().defaultBlockState() : old.getState(random, pos);
                }
            }
            return old.getState(random, pos);
        });
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
