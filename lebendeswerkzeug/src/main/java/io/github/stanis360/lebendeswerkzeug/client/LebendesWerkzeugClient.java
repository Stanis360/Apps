package io.github.stanis360.lebendeswerkzeug.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.stanis360.lebendeswerkzeug.Content;
import io.github.stanis360.lebendeswerkzeug.LebendesWerkzeug;
import io.github.stanis360.lebendeswerkzeug.tool.Life;
import io.github.stanis360.lebendeswerkzeug.tool.LivingToolItem;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = LebendesWerkzeug.ID, dist = Dist.CLIENT)
public final class LebendesWerkzeugClient {
    /** Ohne Vorbelegung, Schleichen und Rechtsklick tut dasselbe. */
    private static final KeyMapping MENU = new KeyMapping("key.lebendeswerkzeug.menu", InputConstants.UNKNOWN.getValue(), "itemGroup.lebendeswerkzeug");

    public LebendesWerkzeugClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        LivingToolItem.openMenu = hand -> Minecraft.getInstance().setScreen(new ToolScreen(hand));
        LivingToolItem.showOres = OreSight::show;
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register(Content.OFFSHOOT_MENU.get(), OffshootScreen::new));
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(MENU));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(Content.EGG_ENTITY.get(), context -> new EggRenderer());
            event.registerBlockEntityRenderer(Content.OFFSHOOT_ENTITY.get(), context -> new OffshootRenderer());
        });
        modBus.addListener((RegisterClientExtensionsEvent event) -> {
            CritterItemRenderer renderer = new CritterItemRenderer();
            event.registerItem(renderer, Content.TOOL.get());
            event.registerItem(renderer, Content.OFFSHOOTS.values().stream().map(item -> (Item) item.get()).toArray(Item[]::new));
        });
        NeoForge.EVENT_BUS.addListener(OreSight::render);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            Minecraft minecraft = Minecraft.getInstance();
            Morph.tick(minecraft);
            OreSight.tick();
            while (MENU.consumeClick()) {
                if (minecraft.player != null && minecraft.screen == null) {
                    for (InteractionHand hand : InteractionHand.values()) {
                        if (Life.is(minecraft.player.getItemInHand(hand))) {
                            minecraft.setScreen(new ToolScreen(hand));
                            break;
                        }
                    }
                }
            }
        });
    }
}
