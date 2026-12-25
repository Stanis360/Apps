package io.github.stanis360.traumaquarium;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(Traumaquarium.ID)
public final class Traumaquarium {
    public static final String ID = "traumaquarium";

    public Traumaquarium(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, ReefConfig.SERVER);
        container.registerConfig(ModConfig.Type.CLIENT, ReefConfig.CLIENT);
        modBus.addListener((RegisterCapabilitiesEvent event) ->
                event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.HEART_ENTITY.get(), (heart, side) -> heart.automation()));
        NeoForge.EVENT_BUS.register(ReefEvents.class);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    public static void award(ServerPlayer player, String advancement) {
        AdvancementHolder holder = player.server.getAdvancements().get(id(advancement));
        if (holder != null) {
            player.getAdvancements().award(holder, "done");
        }
    }
}
