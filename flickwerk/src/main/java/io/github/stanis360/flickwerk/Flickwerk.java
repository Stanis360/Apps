package io.github.stanis360.flickwerk;

import io.github.stanis360.flickwerk.craft.PatchRecipe;
import io.github.stanis360.flickwerk.craft.PatchMaterial;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.CraftingContainer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

@Mod(Flickwerk.ID)
public final class Flickwerk {
    public static final String ID = "flickwerk";

    public Flickwerk(IEventBus modBus, ModContainer container) {
        Content.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, FlickConfig.SPEC);
        modBus.addListener((RegisterDataMapTypesEvent event) -> event.register(PatchMaterial.TYPE));
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                Mending.tick(player, player.serverLevel().getGameTime());
            }
        });
        NeoForge.EVENT_BUS.addListener(Flickwerk::onCrafted);
    }

    /** Die Zutaten liegen hier noch im Feld, deshalb lässt sich am Rezept erkennen, ob gerade geflickt wurde. */
    private static void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getInventory() instanceof CraftingContainer grid
                && PatchRecipe.plan(grid.asCraftInput()) != null) {
            var advancement = player.server.getAdvancements().get(id("patched"));
            if (advancement != null) {
                player.getAdvancements().award(advancement, "done");
            }
        }
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
