package io.github.stanis360.leerenwerk;

import appeng.api.AECapabilities;
import io.github.stanis360.leerenwerk.anlage.Anlagen;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Anschlüsse für Rohre, Strom und das ME-Netz. */
final class Faehigkeiten {
    private Faehigkeiten() {}

    static void anmelden(RegisterCapabilitiesEvent e) {
        var be = Register.MASCHINENBE.get();
        e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, be, (b, d) -> b.itemAussen(d));
        e.registerBlockEntity(Capabilities.FluidHandler.BLOCK, be, (b, d) -> b.fluidAussen(d));
        e.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, be, (b, d) -> b.stromAussen(d));
        e.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, be, (b, v) -> b);
        e.registerBlockEntity(AECapabilities.CRAFTING_MACHINE, be, (b, d) -> b.me());
        Anlagen.faehigkeiten(e);
    }
}
