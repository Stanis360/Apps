package io.github.stanis360.bunkerwerk.anlage;

import appeng.api.AECapabilities;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.util.AECableType;
import io.github.stanis360.bunkerwerk.Bunkerwerk;
import io.github.stanis360.bunkerwerk.leitung.LeitungBE;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Was Kabel, Leitungen und Trichter an Anlagen und Leitungen finden. Füllblöcke reichen alles vom Kern weiter. */
@EventBusSubscriber(modid = Bunkerwerk.ID, bus = EventBusSubscriber.Bus.MOD)
public final class AnlagenFaehigkeiten {
    /** So sieht ein ME-Kabel einen einzelnen Außenblock. */
    private record Huelle(AnlagenBE be, BlockPos teil) implements IInWorldGridNodeHost {
        @Override
        public IGridNode getGridNode(Direction seite) {
            return be.vonAussen(teil, seite);
        }

        @Override
        public AECableType getCableConnectionType(Direction seite) {
            return be.getCableConnectionType(seite);
        }
    }

    private AnlagenFaehigkeiten() {}

    @SubscribeEvent
    static void anmelden(RegisterCapabilitiesEvent e) {
        beide(e, Capabilities.ItemHandler.BLOCK, AnlagenBE::items);
        beide(e, Capabilities.FluidHandler.BLOCK, AnlagenBE::fluide);
        beide(e, Capabilities.EnergyStorage.BLOCK, AnlagenBE::energie);
        for (String id : AnlagenRegister.ANLAGEN.keySet()) {
            // Der Kern einer großen Anlage ist eingemauert, seine Nachbarn sind nur die eigenen Füllblöcke
            e.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, AnlagenRegister.typ(id), (b, s) -> b);
        }
        e.registerBlock(AECapabilities.IN_WORLD_GRID_NODE_HOST, (l, p, s, be, c) -> Anlagen.kern(l, p) instanceof AnlagenBE b ? new Huelle(b, p.immutable()) : null, AnlagenRegister.TEIL.get());
        e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, AnlagenRegister.LEITUNG_BE.get(), LeitungBE::items);
        e.registerBlockEntity(Capabilities.FluidHandler.BLOCK, AnlagenRegister.LEITUNG_BE.get(), LeitungBE::fluide);
        e.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, AnlagenRegister.LEITUNG_BE.get(), LeitungBE::strom);
    }

    private static <T> void beide(RegisterCapabilitiesEvent e, BlockCapability<T, Direction> art, Function<AnlagenBE, T> was) {
        for (String id : AnlagenRegister.ANLAGEN.keySet()) {
            e.registerBlockEntity(art, AnlagenRegister.typ(id), (b, s) -> was.apply(b));
        }
        e.registerBlock(art, (l, p, s, be, c) -> Anlagen.kern(l, p) instanceof AnlagenBE b ? was.apply(b) : null, AnlagenRegister.TEIL.get());
    }

    @SubscribeEvent
    static void start(FMLCommonSetupEvent e) {
        e.enqueueWork(WeltMuster::anmelden);
    }
}
