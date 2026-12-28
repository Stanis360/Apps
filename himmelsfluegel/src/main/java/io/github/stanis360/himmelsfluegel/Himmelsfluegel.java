package io.github.stanis360.himmelsfluegel;

import io.github.stanis360.himmelsfluegel.net.FlightNews;
import io.github.stanis360.himmelsfluegel.net.WingAction;
import io.github.stanis360.himmelsfluegel.wings.Wearing;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(Himmelsfluegel.ID)
public final class Himmelsfluegel {
    public static final String ID = "himmelsfluegel";

    public Himmelsfluegel(IEventBus modBus, ModContainer container) {
        Content.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, WingConfig.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, WingConfig.CLIENT_SPEC);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("2")
                .playToServer(WingAction.TYPE, WingAction.CODEC, WingAction::handle)
                .playToClient(FlightNews.TYPE, FlightNews.CODEC, FlightNews::handle));
        NeoForge.EVENT_BUS.addListener(Wearing::onLogin);
        NeoForge.EVENT_BUS.addListener(Wearing::onTick);
        NeoForge.EVENT_BUS.addListener(Wearing::onFall);
        NeoForge.EVENT_BUS.addListener(Wearing::onDamage);
        NeoForge.EVENT_BUS.addListener(Wearing::onDig);
        NeoForge.EVENT_BUS.addListener(Wearing::onStartTracking);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
