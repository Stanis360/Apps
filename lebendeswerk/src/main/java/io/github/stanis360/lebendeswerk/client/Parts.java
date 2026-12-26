package io.github.stanis360.lebendeswerk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.stanis360.lebendeswerk.Lebendeswerk;
import io.github.stanis360.lebendeswerk.logic.Organ;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Die Einzelteile des Körpers. Jedes ist ein Blockmodell unter {@code models/part}. */
final class Parts {
    private static final List<ModelResourceLocation> ALL = new ArrayList<>();
    static final ModelResourceLocation RIB = part("rib");
    static final ModelResourceLocation DECK = part("deck");
    static final ModelResourceLocation BACK = part("back");
    static final ModelResourceLocation SHELL = part("shell");
    static final ModelResourceLocation FIN_GLOW = part("fin_glow");
    static final ModelResourceLocation BELLY = part("belly");
    static final ModelResourceLocation LEG = part("leg");
    static final ModelResourceLocation LEG_BACK = part("leg_back");
    static final ModelResourceLocation LEG_GLOW = part("leg_glow");
    static final ModelResourceLocation NECK = part("neck");
    static final ModelResourceLocation HEAD = part("head");
    static final ModelResourceLocation EYES = part("eyes");
    static final ModelResourceLocation PUPILS = part("pupils");
    static final ModelResourceLocation LIDS = part("lids");
    static final ModelResourceLocation JAW = part("jaw");
    static final ModelResourceLocation TAIL = part("tail");
    static final ModelResourceLocation PLUG = part("plug");
    static final ModelResourceLocation BUD = part("bud");
    static final ModelResourceLocation BUD_GLOW = part("bud_glow");
    static final ModelResourceLocation STEM = part("stem");
    static final ModelResourceLocation UNIT = part("unit");
    static final ModelResourceLocation[] ORGAN = new ModelResourceLocation[Organ.values().length];
    static final ModelResourceLocation[] ORGAN_GLOW = new ModelResourceLocation[Organ.values().length];

    static {
        for (Organ organ : Organ.values()) {
            ORGAN[organ.ordinal()] = part(organ.id());
            ORGAN_GLOW[organ.ordinal()] = part(organ.id() + "_glow");
        }
    }

    private Parts() {}

    private static ModelResourceLocation part(String name) {
        ModelResourceLocation id = ModelResourceLocation.standalone(Lebendeswerk.id("part/" + name));
        ALL.add(id);
        return id;
    }

    static void register(ModelEvent.RegisterAdditional event) {
        ALL.forEach(event::register);
    }

    static void draw(ModelResourceLocation part, PoseStack pose, MultiBufferSource buffers, int light) {
        draw(part, pose, buffers, light, 0xFFFFFF);
    }

    static void glow(ModelResourceLocation part, PoseStack pose, MultiBufferSource buffers, int color) {
        draw(part, pose, buffers, LightTexture.FULL_BRIGHT, color);
    }

    private static void draw(ModelResourceLocation part, PoseStack pose, MultiBufferSource buffers, int light, int color) {
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null, mc.getModelManager().getModel(part),
                (color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, RenderType.cutout());
    }

    static int mix(int a, int b, float t) {
        t = Math.clamp(t, 0, 1);
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
        int g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
        int l = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | l;
    }
}
