package io.github.stanis360.bunkerwerk;

import appeng.api.AECapabilities;
import io.github.stanis360.bunkerwerk.maschine.MaschinenBE;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Was Rohre, Trichter und Kabel an unseren Blöcken finden. */
public final class Faehigkeiten {
    private Faehigkeiten() {}

    static void anmelden(RegisterCapabilitiesEvent e) {
        var m = Register.MASCHINE_BE.get();
        e.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, m, (b, s) -> b);
        e.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, m, (b, s) -> b.strom.einlass);
        e.registerBlockEntity(Capabilities.FluidHandler.BLOCK, m, (b, s) -> b.tanks);
        e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, m, (b, s) -> b.anschluss);
    }
}
