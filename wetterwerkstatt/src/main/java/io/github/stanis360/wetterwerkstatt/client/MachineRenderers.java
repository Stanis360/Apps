package io.github.stanis360.wetterwerkstatt.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.wetterwerkstatt.Wetterwerkstatt;
import io.github.stanis360.wetterwerkstatt.block.CannonBlockEntity;
import io.github.stanis360.wetterwerkstatt.block.CatcherBlockEntity;
import io.github.stanis360.wetterwerkstatt.block.MixerBlockEntity;
import io.github.stanis360.wetterwerkstatt.block.TrayBlockEntity;
import io.github.stanis360.wetterwerkstatt.item.BottleItem;
import io.github.stanis360.wetterwerkstatt.logic.Weather;
import io.github.stanis360.wetterwerkstatt.logic.WeatherMath;
import java.util.stream.IntStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Was sich an den Geräten bewegt: Windrad, Wirbel in der Kugel, Dinge in der Schale und das Rohr der Kanone. */
final class MachineRenderers {
    static final ModelResourceLocation[] HEADS = IntStream.rangeClosed(0, WeatherMath.MAX_VANE)
            .mapToObj(i -> ModelResourceLocation.standalone(Wetterwerkstatt.id("block/catcher_head_" + i))).toArray(ModelResourceLocation[]::new);
    static final ModelResourceLocation BARREL = ModelResourceLocation.standalone(Wetterwerkstatt.id("block/cannon_barrel"));
    /** Leuchtet auch mit Shadern in der eigenen Farbe. */
    private static final RenderType GLOWING = RenderType.beaconBeam(Wetterwerkstatt.id("textures/environment/white.png"), false);

    private MachineRenderers() {}

    private static void model(ModelResourceLocation model, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null,
                mc.getModelManager().getModel(model), 1, 1, 1, light, overlay, net.neoforged.neoforge.client.model.data.ModelData.EMPTY, RenderType.cutout());
    }

    private static void item(ItemStack stack, PoseStack pose, MultiBufferSource buffers, Level level, int light, int overlay) {
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffers, level, 0);
    }

    static void catcher(CatcherBlockEntity catcher, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-catcher.spin(partialTick)));
        pose.translate(-0.5, 0, -0.5);
        model(HEADS[catcher.vane()], pose, buffers, light, overlay);
        pose.popPose();
        // Volle Flaschen hängen rundherum, die leeren warten vorne.
        for (int i = 0; i < CatcherBlockEntity.CAUGHT; i++) {
            ItemStack stack = catcher.caught(i);
            if (stack.isEmpty() && i == 0) {
                stack = catcher.glass();
            }
            if (!stack.isEmpty()) {
                pose.pushPose();
                pose.translate(0.5, 0.4, 0.5);
                pose.mulPose(Axis.YP.rotationDegrees(45 + 90 * i));
                pose.translate(0, 0, 0.33);
                pose.scale(0.42f, 0.42f, 0.42f);
                item(stack, pose, buffers, catcher.getLevel(), light, overlay);
                pose.popPose();
            }
        }
    }

    static void mixer(MixerBlockEntity mixer, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Weather a = BottleItem.weather(mixer.items().getStackInSlot(MixerBlockEntity.FIRST));
        Weather b = BottleItem.weather(mixer.items().getStackInSlot(MixerBlockEntity.SECOND));
        if (a == null && b == null) {
            Weather done = BottleItem.weather(mixer.items().getStackInSlot(MixerBlockEntity.RESULT));
            a = done;
            b = done;
        }
        if (a == null && b == null) {
            return;
        }
        MixerBlockEntity.Plan plan = mixer.plan();
        float progress = mixer.progress();
        int first = a == null ? b.color() : a.color();
        int second = b == null ? a.color() : b.color();
        VertexConsumer out = buffers.getBuffer(GLOWING);
        float spin = mixer.spin(partialTick) * Mth.DEG_TO_RAD;
        pose.pushPose();
        pose.translate(0.5, 0.625, 0.5);
        // Kleine Wolkenwürfel, die in zwei Farben umeinander kreisen und beim Mischen die Farbe des Ergebnisses annehmen.
        for (int i = 0; i < 40; i++) {
            float layer = (i % 5 - 2) / 2f;
            float ring = 0.225f * Mth.sqrt(Math.max(0.05f, 1 - layer * layer * 0.75f)) * (0.45f + 0.55f * ((i * 7 % 10) / 10f));
            float angle = spin * (1.5f - ring * 3) + i * 2.4f;
            float size = 0.034f + 0.01f * (i * 3 % 5);
            int color = i % 2 == 0 ? first : second;
            if (plan != null) {
                color = SkyView.mix(color, plan.weather().color(), progress);
            }
            cube(pose.last(), out, Mth.cos(angle) * ring, layer * 0.2f, Mth.sin(angle) * ring, size, color);
        }
        pose.popPose();
    }

    static void tray(TrayBlockEntity tray, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        for (int i = 0; i < TrayBlockEntity.INPUTS; i++) {
            lying(tray.input(i), pose, buffers, tray.getLevel(), i * 90 + 45, 0.2, 0.3, 0.36f, light, overlay);
        }
        int shown = 0;
        for (int i = 0; i < TrayBlockEntity.OUTPUTS; i++) {
            if (!tray.output(i).isEmpty() && shown < 5) {
                lying(tray.output(i), pose, buffers, tray.getLevel(), shown * 72, shown == 0 ? 0 : 0.1, 0.33 + shown * 0.022, 0.34f, light, overlay);
                shown++;
            }
        }
    }

    private static void lying(ItemStack stack, PoseStack pose, MultiBufferSource buffers, Level level, float angle, double distance, double height, float scale, int light, int overlay) {
        if (stack.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5, height, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(angle));
        pose.translate(0, 0, distance);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.scale(scale, scale, scale);
        item(stack, pose, buffers, level, light, overlay);
        pose.popPose();
    }

    static void cannon(CannonBlockEntity cannon, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float recoil = cannon.recoil(partialTick);
        pose.pushPose();
        pose.translate(0, -0.22 * recoil, 0);
        model(BARREL, pose, buffers, light, overlay);
        int next = cannon.nextStep();
        Weather loaded = next < 0 ? null : BottleItem.weather(cannon.items().getStackInSlot(next));
        // Der Ring am Rohr leuchtet in der Farbe der geladenen Flasche.
        if (loaded != null) {
            VertexConsumer out = buffers.getBuffer(GLOWING);
            for (int i = 0; i < 4; i++) {
                pose.pushPose();
                pose.translate(0.5, 0.84, 0.5);
                pose.mulPose(Axis.YP.rotationDegrees(90 * i));
                box(pose.last(), out, -0.19f, -0.035f, 0.235f, 0.19f, 0.035f, 0.262f, loaded.color());
                pose.popPose();
            }
        }
        pose.popPose();
    }

    private static void cube(PoseStack.Pose pose, VertexConsumer out, float x, float y, float z, float half, int color) {
        box(pose, out, x - half, y - half, z - half, x + half, y + half, z + half, color);
    }

    private static void box(PoseStack.Pose pose, VertexConsumer out, float x0, float y0, float z0, float x1, float y1, float z1, int color) {
        int top = 0xFF000000 | SkyView.mix(color, 0xFFFFFF, 0.25f);
        int side = 0xFF000000 | SkyView.mix(color, 0x000000, 0.12f);
        int front = 0xFF000000 | color;
        int bottom = 0xFF000000 | SkyView.mix(color, 0x000000, 0.35f);
        face(pose, out, top, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        face(pose, out, bottom, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        face(pose, out, side, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        face(pose, out, side, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
        face(pose, out, front, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        face(pose, out, front, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
    }

    private static void face(PoseStack.Pose pose, VertexConsumer out, int color, float... c) {
        for (int i = 0; i < 4; i++) {
            out.addVertex(pose, c[i * 3], c[i * 3 + 1], c[i * 3 + 2]).setColor(color).setUv(i == 1 || i == 2 ? 1 : 0, i < 2 ? 1 : 0)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
        }
    }

    @FunctionalInterface
    interface Drawing<T extends net.minecraft.world.level.block.entity.BlockEntity> extends BlockEntityRenderer<T> {
        @Override
        void render(T machine, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay);
    }
}
