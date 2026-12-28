package io.github.stanis360.leerenwerk.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.leerenwerk.Leerenwerk;
import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.ausruestung.Ausruestung;
import io.github.stanis360.leerenwerk.ausruestung.Anzug;
import io.github.stanis360.leerenwerk.ausruestung.BohrerItem;
import io.github.stanis360.leerenwerk.ausruestung.Geraet;
import io.github.stanis360.leerenwerk.ausruestung.Modul;
import io.github.stanis360.leerenwerk.ausruestung.Werkstattblick;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;

/** Alles, was man von Anzug und Bohrer sieht und drückt. */
@EventBusSubscriber(modid = Leerenwerk.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
final class AusruestungClient {
    /** O ist im ganzen Pack frei, JEI belegt nur Strg und O. */
    static final KeyMapping TASTE = new KeyMapping("key.leerenwerk.ausruestung", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, InputConstants.KEY_O, "key.categories.leerenwerk");
    private static final int[] STUFENFARBE = {0x9AA5B1, 0x2FB4F2, 0x3FD06E, 0xA45CF6, 0xF7B733};
    private static final ResourceLocation ZEICHEN = Leerenwerk.id("textures/gui/werkstattblick.png");

    private AusruestungClient() {}

    // ------------------------------------------------------------ Anmelden

    @SubscribeEvent
    static void tasten(RegisterKeyMappingsEvent e) {
        e.register(TASTE);
    }

    @SubscribeEvent
    static void start(FMLClientSetupEvent e) {
        NeoForge.EVENT_BUS.addListener(AusruestungClient::tick);
        NeoForge.EVENT_BUS.addListener(AusruestungClient::mausrad);
        NeoForge.EVENT_BUS.addListener(AusruestungClient::umriss);
        NeoForge.EVENT_BUS.addListener(AusruestungClient::blick);
        e.enqueueWork(() -> ItemProperties.register(Register.item("akkubohrer"), Leerenwerk.id("bohrt"), (s, l, w, i) -> w != null && w.swinging && w.getMainHandItem() == s && Geraet.strom(s) > 0 ? 1 : 0));
    }

    @SubscribeEvent
    static void farben(RegisterColorHandlersEvent.Item e) {
        e.register((s, schicht) -> schicht == 1 ? 0xFF000000 | STUFENFARBE[Geraet.stufe(s) - 1] : -1, Ausruestung.GERAETE.stream().map(Register::item).toArray(Item[]::new));
    }

    @SubscribeEvent
    static void modelle(RegisterClientExtensionsEvent e) {
        e.registerItem(new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity wer, ItemStack s, EquipmentSlot platz, HumanoidModel<?> sonst) {
                return AnzugModell.MODELL.get(platz);
            }
        }, Register.item("reinraumhelm"), Register.item("reinraumjacke"), Register.item("reinraumhose"), Register.item("reinraumstiefel"));
        e.registerItem(new IClientItemExtensions() {
            /** Beim Abbauen schlägt man mit einem Bohrer nicht zu, man drückt ihn hinein. */
            @Override
            public boolean applyForgeHandTransform(PoseStack p, LocalPlayer wer, HumanoidArm arm, ItemStack s, float teil, float ausruesten, float schlag) {
                int seite = arm == HumanoidArm.RIGHT ? 1 : -1;
                p.translate(seite * 0.56, -0.52 - ausruesten * 0.6, -0.72);
                if (wer.swinging && Minecraft.getInstance().options.keyAttack.isDown() && Geraet.strom(s) > 0) {
                    float t = (wer.tickCount + teil) * 2.4f;
                    p.translate(0.012 * Math.sin(t * 1.7), 0.012 * Math.cos(t * 2.3), -0.1 + 0.02 * Math.sin(t));
                } else if (schlag > 0) {
                    p.translate(0, 0, -0.35 * Math.sin(schlag * Math.PI));
                    p.mulPose(Axis.XP.rotationDegrees((float) (-12 * Math.sin(schlag * Math.PI))));
                }
                return true;
            }
        }, Register.item("akkubohrer"));
    }

    @SubscribeEvent
    static void schichten(EntityRenderersEvent.AddLayers e) {
        e.getSkins().forEach(s -> lichter(e.getSkin(s)));
        lichter(e.getRenderer(EntityType.ARMOR_STAND));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void lichter(EntityRenderer<?> r) {
        if (r instanceof LivingEntityRenderer l && l.getModel() instanceof HumanoidModel) {
            l.addLayer(new AnzugModell.Lichter(l));
        }
    }

    // ------------------------------------------------------------ Bedienung

    private static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        while (TASTE.consumeClick()) {
            if (mc.player != null && mc.screen == null) {
                mc.setScreen(new AusruestungScreen());
            }
        }
    }

    private static void mausrad(InputEvent.MouseScrollingEvent e) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null && p.isShiftKeyDown() && e.getScrollDeltaY() != 0 && p.getMainHandItem().getItem() instanceof BohrerItem && BohrerItem.groessteFlaeche(p.getMainHandItem()) > 0) {
            PacketDistributor.sendToServer(new Ausruestung.Schalten(Ausruestung.FLAECHE_WEITER, e.getScrollDeltaY() > 0 ? 1 : -1));
            e.setCanceled(true);
        }
    }

    /** Zeigt vor dem Abbauen, welche Blöcke mitgehen. */
    private static void umriss(RenderHighlightEvent.Block e) {
        Minecraft mc = Minecraft.getInstance();
        ItemStack s = mc.player == null ? ItemStack.EMPTY : mc.player.getMainHandItem();
        if (!(s.getItem() instanceof BohrerItem) || Geraet.strom(s) == 0 || BohrerItem.flaeche(s) == 0) {
            return;
        }
        BlockPos mitte = e.getTarget().getBlockPos();
        Vec3 k = e.getCamera().getPosition();
        VertexConsumer v = e.getMultiBufferSource().getBuffer(RenderType.lines());
        for (BlockPos q : BohrerItem.flaeche(mc.player, s, mitte, mc.level.getBlockState(mitte))) {
            VoxelShape form = mc.level.getBlockState(q).getShape(mc.level, q, CollisionContext.of(mc.player));
            if (!form.isEmpty()) {
                LevelRenderer.renderLineBox(e.getPoseStack(), v, form.bounds().move(q).move(-k.x, -k.y, -k.z), 0.1f, 0.65f, 0.85f, 0.55f);
            }
        }
    }

    // ------------------------------------------------------------ Werkstattblick

    private static void blick(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || mc.player == null || mc.options.hideGui || Werkstattblick.gesehen.isEmpty()
                || System.currentTimeMillis() - Werkstattblick.gesehenUm > 5000 || Anzug.mit(mc.player, Modul.WERKSTATTBLICK, 1) == null) {
            return;
        }
        Vec3 k = e.getCamera().getPosition();
        Vec3 richtung = new Vec3(e.getCamera().getLookVector());
        MultiBufferSource.BufferSource puffer = mc.renderBuffers().bufferSource();
        PoseStack p = e.getPoseStack();
        // Die Schriftart "durch Wände" schaltet die Tiefenprüfung nicht selbst aus, sie verlässt sich darauf, dass sie aus ist.
        puffer.endBatch();
        RenderSystem.disableDepthTest();
        // Nach der Welt ist die Blickrichtung nicht mehr eingestellt.
        p.pushPose();
        p.mulPose(e.getModelViewMatrix());
        // Was am nächsten an der Blickmitte liegt, nennt seinen Grund. Alle auf einmal würden sich überdecken.
        Werkstattblick.Halt ziel = null;
        double beste = 0.97;
        for (Werkstattblick.Halt h : Werkstattblick.gesehen) {
            double c = Vec3.atCenterOf(h.ort()).subtract(k).normalize().dot(richtung);
            if (c > beste) {
                beste = c;
                ziel = h;
            }
        }
        for (int i = Werkstattblick.gesehen.size() - 1; i >= 0; i--) {
            Werkstattblick.Halt h = Werkstattblick.gesehen.get(i);
            if (h != ziel) {
                marke(p, puffer, mc, e, h, k, false);
            }
        }
        if (ziel != null) {
            marke(p, puffer, mc, e, ziel, k, true);
        }
        puffer.endBatch();
        RenderSystem.enableDepthTest();
        p.popPose();
    }

    private static void marke(PoseStack p, MultiBufferSource.BufferSource puffer, Minecraft mc, RenderLevelStageEvent e, Werkstattblick.Halt h, Vec3 k, boolean mitText) {
        Vec3 ort = Vec3.atCenterOf(h.ort()).add(0, 0.35, 0).subtract(k);
        double weit = ort.length();
        // In der Ferne wächst das Zeichen mit, damit es lesbar bleibt.
        float gross = (float) Math.max(0.55, weit * 0.055) * (mitText ? 1.15f : 1);
        p.pushPose();
        p.translate(ort.x, ort.y, ort.z);
        p.mulPose(e.getCamera().rotation());
        p.scale(gross, gross, gross);
        Matrix4f m = p.last().pose();
        VertexConsumer v = puffer.getBuffer(RenderType.textSeeThrough(ZEICHEN));
        float u0 = h.art().ordinal() / 4f;
        float u1 = u0 + 0.25f;
        v.addVertex(m, -0.5f, 0.5f, 0).setColor(-1).setUv(u0, 0).setLight(LightTexture.FULL_BRIGHT);
        v.addVertex(m, -0.5f, -0.5f, 0).setColor(-1).setUv(u0, 1).setLight(LightTexture.FULL_BRIGHT);
        v.addVertex(m, 0.5f, -0.5f, 0).setColor(-1).setUv(u1, 1).setLight(LightTexture.FULL_BRIGHT);
        v.addVertex(m, 0.5f, 0.5f, 0).setColor(-1).setUv(u1, 0).setLight(LightTexture.FULL_BRIGHT);
        if (mitText) {
            p.translate(0, 0.62, 0);
            p.scale(0.028f, -0.028f, 0.028f);
            Component name = Component.translatable("leerenwerk.werkstattblick.block", mc.level.getBlockState(h.ort()).getBlock().getName(), Math.round(weit));
            zeile(p, puffer, mc.font, name, -20, 0xFFFFFFFF);
            zeile(p, puffer, mc.font, h.grund(), -10, h.art() == Werkstattblick.Art.STROM ? 0xFFFFB347 : 0xFFFF8A80);
        }
        p.popPose();
    }

    private static void zeile(PoseStack p, MultiBufferSource.BufferSource puffer, Font f, Component text, int y, int farbe) {
        // Zweimal: Ohne Tiefenprüfung liegt der Hintergrund sonst über den Buchstaben.
        for (int grund : new int[] {0xB0202A33, 0}) {
            f.drawInBatch(text, -f.width(text) / 2f, y, farbe, false, p.last().pose(), puffer, Font.DisplayMode.SEE_THROUGH, grund, LightTexture.FULL_BRIGHT);
            puffer.endBatch();
        }
    }
}
