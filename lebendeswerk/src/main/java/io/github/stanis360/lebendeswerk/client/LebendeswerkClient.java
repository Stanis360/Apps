package io.github.stanis360.lebendeswerk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.stanis360.lebendeswerk.Content;
import io.github.stanis360.lebendeswerk.Lebendeswerk;
import io.github.stanis360.lebendeswerk.block.Creatures;
import io.github.stanis360.lebendeswerk.block.NestBlockEntity;
import io.github.stanis360.lebendeswerk.item.NestItem;
import io.github.stanis360.lebendeswerk.logic.Body;
import io.github.stanis360.lebendeswerk.logic.Plan;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Lebendeswerk.ID, dist = Dist.CLIENT)
public final class LebendeswerkClient {
    public LebendeswerkClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener(Parts::register);
        modBus.addListener((RegisterMenuScreensEvent event) -> event.register(Content.WORK_MENU.get(), WorkScreen::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(Content.NEST_ENTITY.get(), context -> new HouseRenderer()));
        NeoForge.EVENT_BUS.addListener(LebendeswerkClient::highlight);
    }

    /** Umrandet beim Zielen das ganze Organ und zeigt mit dem Grundstein in der Hand, wie viel Platz das Haus braucht und was im Weg ist. */
    private static void highlight(RenderHighlightEvent.Block event) {
        var mc = Minecraft.getInstance();
        BlockPos pos = event.getTarget().getBlockPos();
        NestBlockEntity nest = Creatures.at(mc.level, pos);
        if (nest != null) {
            int chamber = nest.body().chamberAt(pos);
            if (chamber >= 0) {
                outline(event, HouseRenderer.chamberBox(nest.body(), chamber).inflate(0.03), 1, 0.7f, 0.35f);
                event.setCanceled(true);
            }
            return;
        }
        ItemStack held = mc.player.getMainHandItem();
        if (held.getItem() instanceof NestItem) {
            Body body = NestItem.body(new BlockPlaceContext(mc.player, InteractionHand.MAIN_HAND, held, event.getTarget()));
            BlockPos wall = NestBlockEntity.blocked(mc.level, body, null);
            boolean free = wall == null;
            outline(event, body.bounds(), free ? 0.4f : 1, free ? 1 : 0.6f, 0.3f);
            // Die Tür, damit man sieht, wohin das Haus schaut
            outline(event, AABB.encapsulatingFullBlocks(body.at(Plan.DOOR_LEFT, 1, 0), body.at(Plan.DOOR_RIGHT, 3, 0)), 1, 1, 1);
            if (!free) {
                outline(event, new AABB(wall).inflate(0.02), 1, 0.15f, 0.1f);
            }
        }
    }

    private static void outline(RenderHighlightEvent.Block event, AABB box, float r, float g, float b) {
        PoseStack pose = event.getPoseStack();
        var camera = event.getCamera().getPosition();
        LevelRenderer.renderLineBox(pose, event.getMultiBufferSource().getBuffer(RenderType.lines()), box.move(-camera.x, -camera.y, -camera.z), r, g, b, 0.8f);
    }
}
