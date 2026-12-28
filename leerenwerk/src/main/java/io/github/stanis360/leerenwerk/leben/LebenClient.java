package io.github.stanis360.leerenwerk.leben;

import io.github.stanis360.leerenwerk.Leerenwerk;
import io.github.stanis360.leerenwerk.kraftwerk.Leerenwert;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** Klänge, Partikel und Einstellungen im Client. */
@Mod(value = Leerenwerk.ID, dist = Dist.CLIENT)
public final class LebenClient {
    public LebenClient(IEventBus bus, ModContainer mod) {
        mod.registerConfig(ModConfig.Type.CLIENT, Einstellungen.PLAN);
        mod.registerExtensionPoint(IConfigScreenFactory.class, (IConfigScreenFactory) (m, vorher) -> new EinstellungenScreen(vorher));
        bus.addListener((RegisterParticleProvidersEvent e) -> Leben.ARTEN.forEach((art, typ) -> e.registerSpriteSet(typ.get(), bilder -> Teilchen.macher(art, bilder))));
        NeoForge.EVENT_BUS.addListener(Klangwelt::tick);
        NeoForge.EVENT_BUS.addListener(Klangwelt::spielen);
        NeoForge.EVENT_BUS.addListener((RecipesUpdatedEvent e) -> Leerenwert.stand(Minecraft.getInstance().level));
    }
}
