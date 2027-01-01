package io.github.stanis360.bunkerwerk.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.stanis360.bunkerwerk.Bunkerwerk;
import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.maschine.MaschinenBE;
import io.github.stanis360.bunkerwerk.net.WerksMenu;
import io.github.stanis360.bunkerwerk.zentrale.PultNetz;
import io.github.stanis360.bunkerwerk.zentrale.ZentralenRegister;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Menüs und Bildwand auf der Spielerseite, dazu das „Zeigen“ einer Maschine durch die Wände. */
@EventBusSubscriber(modid = Bunkerwerk.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ZentralenClient {
    private static final int DAUER = 30 * 20;
    /** Das Pult, von dem aus ein Gerät geöffnet wurde. */
    @Nullable
    public static BlockPos rueckweg;
    @Nullable
    private static GlobalPos ziel;
    private static Component zielName = Component.empty();
    private static long zielBis;

    private ZentralenClient() {}

    @SubscribeEvent
    static void menues(RegisterMenuScreensEvent e) {
        e.<WerksMenu, WerksScreen<WerksMenu>>register(Register.WERKS_MENU.get(), (m, inv, t) -> m.be instanceof MaschinenBE ? new MaschinenScreen(m, inv, t) : new GeraeteScreen(m, inv, t));
        e.register(ZentralenRegister.PULT_MENU, PultScreen::new);
    }

    @SubscribeEvent
    static void zeichner(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(ZentralenRegister.GROSSBILDSCHIRM_BE.get(), GrossbildScreenZeichner::new);
    }

    @SubscribeEvent
    static void anzeige(RegisterGuiLayersEvent e) {
        e.registerAboveAll(Bunkerwerk.id("wegweiser"), ZentralenClient::wegweiser);
    }

    static void zurueck() {
        if (rueckweg != null) {
            PacketDistributor.sendToServer(new PultNetz.Zurueck(rueckweg));
        }
    }

    // ------------------------------------------------------------ Maschine zeigen

    /** @param schluessel „Dimension|Ort“ wie im Lagebild */
    static void zeigen(String schluessel, Component name) {
        int i = schluessel.indexOf('|');
        ziel = GlobalPos.of(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(schluessel.substring(0, i))), BlockPos.of(Long.parseLong(schluessel.substring(i + 1))));
        zielName = name;
        zielBis = Minecraft.getInstance().level.getGameTime() + DAUER;
    }

    @Nullable
    private static BlockPos ziel(Minecraft mc) {
        if (ziel == null || mc.level == null || mc.player == null) {
            return null;
        }
        long rest = zielBis - mc.level.getGameTime();
        if (rest <= 0 || rest > DAUER) {
            ziel = null;
            return null;
        }
        return ziel.dimension() == mc.level.dimension() ? ziel.pos() : null;
    }

    /** Unten in der Mitte: Name, Entfernung und ein Pfeil in die richtige Richtung. */
    private static void wegweiser(GuiGraphics g, DeltaTracker d) {
        Minecraft mc = Minecraft.getInstance();
        BlockPos p = ziel(mc);
        if (ziel == null || mc.options.hideGui) {
            return;
        }
        ScreenStift.Menue s = new ScreenStift.Menue(g);
        Component text;
        Vec3 weg = null;
        if (p == null) {
            text = Component.translatable("text.bunkerwerk.pult.andere_welt", zielName);
        } else {
            weg = Vec3.atCenterOf(p).subtract(mc.player.getEyePosition());
            text = Component.translatable("text.bunkerwerk.pult.weg", zielName, Math.round(weg.length()));
        }
        int b = s.schrift.width(text) + 34;
        int x = (g.guiWidth() - b) / 2;
        int y = 34;
        s.rect(x, y, b, 18, 0xC0101419);
        s.rect(x, y, 2, 18, ScreenStift.BLAU);
        s.text(text, x + 26, y + 5, ScreenStift.TEXT);
        if (weg != null) {
            float winkel = (float) (Mth.atan2(-weg.x, weg.z) * Mth.RAD_TO_DEG) - mc.player.getYRot();
            g.pose().pushPose();
            g.pose().translate(x + 14, y + 9, 0);
            if (weg.horizontalDistance() < 1.5) {
                // Fast genau darüber oder darunter
                g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(weg.y > 0 ? 0 : 180));
            } else {
                g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(winkel));
            }
            for (int i = 0; i < 5; i++) {
                s.rect(-i, -5 + i, 2 * i + 1, 1, ScreenStift.BLAU);
            }
            s.rect(-1, 0, 3, 5, ScreenStift.BLAU);
            g.pose().popPose();
        }
    }

    /** Linien und Flächen, die durch alles hindurch zu sehen sind. */
    private static final class Durch extends RenderStateShard {
        static final RenderType FLAECHE = RenderType.create("bunkerwerk_zeigen", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLE_STRIP, 1536,
                false, true, RenderType.CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setLayeringState(VIEW_OFFSET_Z_LAYERING).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setDepthTestState(NO_DEPTH_TEST).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        static final RenderType LINIE = RenderType.create("bunkerwerk_zeigen_linie", DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES, 1536, false, false,
                RenderType.CompositeState.builder().setShaderState(RENDERTYPE_LINES_SHADER).setLineState(new LineStateShard(java.util.OptionalDouble.of(3))).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setDepthTestState(NO_DEPTH_TEST).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));

        private Durch() {
            super("", () -> {}, () -> {});
        }
    }

    @EventBusSubscriber(modid = Bunkerwerk.ID, value = Dist.CLIENT)
    static final class ImSpiel {
        /** Sortierknöpfe anderer Mods richten sich nach den Inventarplätzen. Am Pult sind die meist ausgeblendet, der Knopf läge mitten im Bild. */
        @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
        static void knoepfe(net.neoforged.neoforge.client.event.ScreenEvent.Init.Post e) {
            if (e.getScreen() instanceof PultScreen) {
                // Die Knopfleiste von FTB liegt links oben, auf kleinen Bildschirmen also auf dem Pult
                boolean eng = e.getScreen().width < 376 + 2 * 72;
                java.util.List.copyOf(e.getListenersList()).stream().filter(k -> k.getClass().getName().startsWith("invtweaks.") || eng && k.getClass().getName().startsWith("dev.ftb.mods.ftblibrary.")).forEach(e::removeListener);
            }
        }

        private ImSpiel() {}

        @SubscribeEvent
        static void zeichnen(RenderLevelStageEvent e) {
            Minecraft mc = Minecraft.getInstance();
            BlockPos p = e.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES ? ziel(mc) : null;
            if (p == null) {
                return;
            }
            // Große Anlagen füllen 3×3×3, ihr Kern sitzt in der Mitte
            AABB b = new AABB(p);
            if (mc.level.isLoaded(p) && !mc.level.getBlockState(p).isAir()) {
                b = mc.level.getBlockState(p).getShape(mc.level, p).isEmpty() ? b : mc.level.getBlockState(p).getShape(mc.level, p).bounds().move(p).minmax(b);
            }
            b = b.inflate(0.03);
            float puls = 0.5f + 0.5f * Mth.sin((mc.level.getGameTime() % 40 + e.getPartialTick().getGameTimeDeltaPartialTick(false)) / 40 * Mth.TWO_PI);
            PoseStack ps = e.getPoseStack();
            Vec3 k = e.getCamera().getPosition();
            ps.pushPose();
            ps.translate(-k.x, -k.y, -k.z);
            var puffer = mc.renderBuffers().bufferSource();
            VertexConsumer v = puffer.getBuffer(Durch.FLAECHE);
            LevelRenderer.addChainedFilledBoxVertices(ps, v, b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, 0.31f, 0.7f, 1, 0.12f + 0.18f * puls);
            puffer.endBatch(Durch.FLAECHE);
            LevelRenderer.renderLineBox(ps, puffer.getBuffer(Durch.LINIE), b, 0.45f, 0.8f, 1, 0.6f + 0.4f * puls);
            puffer.endBatch(Durch.LINIE);
            ps.popPose();
        }
    }
}
