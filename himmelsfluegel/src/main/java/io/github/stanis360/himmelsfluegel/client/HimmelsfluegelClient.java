package io.github.stanis360.himmelsfluegel.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.math.Axis;
import io.github.stanis360.himmelsfluegel.Content;
import io.github.stanis360.himmelsfluegel.Himmelsfluegel;
import io.github.stanis360.himmelsfluegel.logic.Trick;
import io.github.stanis360.himmelsfluegel.wings.Flight;
import io.github.stanis360.himmelsfluegel.wings.Wings;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@Mod(value = Himmelsfluegel.ID, dist = Dist.CLIENT)
public final class HimmelsfluegelClient {
    private static final String CATEGORY = "itemGroup.himmelsfluegel";
    /** Tippen öffnet das Menü, Halten fliegt heim. Eine einzige Taste, weil in großen Packs kaum welche frei sind. */
    static final KeyMapping KEY = new KeyMapping("key.himmelsfluegel.menu", InputConstants.KEY_N, CATEGORY);
    /** Stößt in die gerade gedrückte Richtung. Die Taste liegt am Daumen und ist auch in großen Packs meist frei. */
    static final KeyMapping DASH = new KeyMapping("key.himmelsfluegel.dash", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, InputConstants.KEY_LALT, CATEGORY);
    private static final int TAP_TICKS = 7;
    private static boolean pressed;
    private static int held;
    private static WindSound wind;
    /** Ein Spieler, dessen Blick für das Zeichnen kurz verstellt ist, mit den echten Werten. */
    private static float[] savedLook;

    public HimmelsfluegelClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterKeyMappingsEvent event) -> {
            event.register(KEY);
            event.register(DASH);
        });
        modBus.addListener((RegisterClientExtensionsEvent event) -> event.registerItem(new WingItemRenderer(), Content.ITEM.get()));
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.CROSSHAIR, Himmelsfluegel.id("wind"), Hud::render));
        modBus.addListener((EntityRenderersEvent.AddLayers event) -> {
            for (var skin : event.getSkins()) {
                if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                    renderer.addLayer(new WingLayer(renderer));
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Pre event) -> {
            if (event.getEntity() instanceof LocalPlayer player) {
                Pilot.steer(player);
            }
        });
        NeoForge.EVENT_BUS.addListener(HimmelsfluegelClient::tick);
        NeoForge.EVENT_BUS.addListener(HimmelsfluegelClient::beforePlayer);
        NeoForge.EVENT_BUS.addListener(HimmelsfluegelClient::afterPlayer);
        NeoForge.EVENT_BUS.addListener(HimmelsfluegelClient::trails);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            Pilot.reset();
            wind = null;
        });
        NeoForge.EVENT_BUS.addListener((ComputeFovModifierEvent event) -> {
            if (Pilot.kick > 0) {
                event.setNewFovModifier(event.getNewFovModifier() + 0.2f * Pilot.kick * Minecraft.getInstance().options.fovEffectScale().get().floatValue());
            }
            if (Wings.of(event.getPlayer()).worn() && event.getPlayer().getAbilities().flying && Pilot.speed > 24) {
                event.setNewFovModifier(event.getNewFovModifier() + 0.22f * (float) Mth.clamp((Pilot.speed - 24) / 60, 0, 1));
            }
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles event) -> {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null && Flight.of(player).mode.sideways() && !event.getCamera().isDetached()) {
                float spin = Motion.of(player).spin((float) event.getPartialTick()) % 360;
                event.setRoll(event.getRoll() + 9 * Mth.sin(spin * Mth.DEG_TO_RAD / 2));
            }
        });
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.isPaused()) {
            return;
        }
        Pilot.after(player, minecraft.screen == null && pressed && held > TAP_TICKS);
        for (AbstractClientPlayer other : minecraft.level.players()) {
            if (Wings.of(other).worn()) {
                Motion.of(other).tick(other);
                if (other.getAbilities().flying || Flight.of(other).mode.usesWind()) {
                    other.walkAnimation.setSpeed(other.walkAnimation.speed() * 0.25f);
                }
            }
        }
        if (WindSound.wanted(player) && (wind == null || wind.isStopped())) {
            wind = new WindSound(player);
            minecraft.getSoundManager().play(wind);
        }
        key(minecraft, Wings.of(player));
    }

    private static void key(Minecraft minecraft, Wings wings) {
        while (KEY.consumeClick()) {
            pressed = true;
            held = 0;
        }
        if (minecraft.screen != null || !wings.worn()) {
            pressed = false;
        }
        if (!pressed) {
            return;
        }
        held++;
        boolean canFlyHome = wings.uses(Trick.HOME);
        if (!canFlyHome || !KEY.isDown()) {
            pressed = false;
            if (!canFlyHome || held <= TAP_TICKS + 1) {
                minecraft.setScreen(new WingScreen());
            }
        }
    }

    private static void trails(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || minecraft.level == null) {
            return;
        }
        var buffers = minecraft.renderBuffers().bufferSource();
        for (AbstractClientPlayer player : minecraft.level.players()) {
            if (Wings.of(player).worn()) {
                Motion.of(player).ribbons(player, event.getPoseStack(), buffers.getBuffer(RenderType.debugQuads()), event.getCamera().getPosition(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
            }
        }
        buffers.endBatch(RenderType.debugQuads());
    }

    /** Legt den ganzen Körper in die Flugrichtung. Der Kopf schaut dabei weiter nach vorn. */
    private static void beforePlayer(RenderPlayerEvent.Pre event) {
        savedLook = null;
        if (!(event.getEntity() instanceof AbstractClientPlayer player) || !Wings.of(player).worn() || WingLayer.forced != null) {
            return;
        }
        Motion motion = Motion.of(player);
        float partial = event.getPartialTick();
        float tilt = motion.tilt(partial);
        float spin = motion.spin(partial);
        if (Math.abs(tilt) < 0.5f && spin == 0) {
            return;
        }
        float yaw = Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot);
        var pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0, 0.9, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.mulPose(Axis.XP.rotationDegrees(tilt));
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(0, -0.9, 0);
        savedLook = new float[] {player.getXRot(), player.xRotO};
        float head = Mth.clamp(player.getViewXRot(partial) - tilt, -65, 65);
        player.setXRot(head);
        player.xRotO = head;
    }

    private static void afterPlayer(RenderPlayerEvent.Post event) {
        if (savedLook != null) {
            event.getEntity().setXRot(savedLook[0]);
            event.getEntity().xRotO = savedLook[1];
            savedLook = null;
            event.getPoseStack().popPose();
        }
    }
}
