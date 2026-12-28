package io.github.stanis360.leerenwerk;

import com.mojang.logging.LogUtils;
import io.github.stanis360.leerenwerk.ausruestung.Ausruestung;
import io.github.stanis360.leerenwerk.leben.Leben;
import io.github.stanis360.leerenwerk.net.Netz;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(Leerenwerk.ID)
public final class Leerenwerk {
    public static final String ID = "leerenwerk";
    public static final Logger LOG = LogUtils.getLogger();

    public Leerenwerk(IEventBus bus) {
        Ausruestung.anmelden(bus);
        Register.anmelden(bus);
        io.github.stanis360.leerenwerk.kraftwerk.Leerenwert.anmelden();
        Leben.anmelden(bus);
        bus.addListener(Netz::anmelden);
        bus.addListener(Faehigkeiten::anmelden);
    }

    public static ResourceLocation id(String pfad) {
        return ResourceLocation.fromNamespaceAndPath(ID, pfad);
    }
}
