package io.github.stanis360.bunkerwerk;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(Bunkerwerk.ID)
public final class Bunkerwerk {
    public static final String ID = "bunkerwerk";

    public Bunkerwerk(IEventBus bus) {
        Register.anmelden(bus);
        bus.addListener(Faehigkeiten::anmelden);
        bus.addListener(io.github.stanis360.bunkerwerk.net.Netz::anmelden);
    }

    public static ResourceLocation id(String pfad) {
        return ResourceLocation.fromNamespaceAndPath(ID, pfad);
    }
}
