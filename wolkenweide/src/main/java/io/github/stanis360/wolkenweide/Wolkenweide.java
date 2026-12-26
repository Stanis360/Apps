package io.github.stanis360.wolkenweide;

import io.github.stanis360.wolkenweide.block.AnchorBlock;
import io.github.stanis360.wolkenweide.net.LoadPacket;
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
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

@Mod(Wolkenweide.ID)
public final class Wolkenweide {
    public static final String ID = "wolkenweide";

    public Wolkenweide(IEventBus modBus, ModContainer container) {
        NeoForgeMod.enableMilkFluid();
        ModContent.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, PastureConfig.SERVER);
        container.registerConfig(ModConfig.Type.CLIENT, PastureConfig.CLIENT);
        modBus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModContent.ANCHOR_ENTITY.get(), (anchor, side) -> anchor.automation());
            event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModContent.ANCHOR_ENTITY.get(), (anchor, side) -> anchor.tanks());
        });
        modBus.addListener((RegisterDataMapTypesEvent event) -> event.register(ModContent.FEED));
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").playToClient(LoadPacket.TYPE, LoadPacket.CODEC, LoadPacket::handle));
        NeoForge.EVENT_BUS.addListener(AnchorBlock::allowSneaking);
        NeoForge.EVENT_BUS.register(CloudRescue.class);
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
