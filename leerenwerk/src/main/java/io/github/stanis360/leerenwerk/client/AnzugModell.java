package io.github.stanis360.leerenwerk.client;

import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.stanis360.leerenwerk.Leerenwerk;
import io.github.stanis360.leerenwerk.ausruestung.AnzugItem;
import io.github.stanis360.leerenwerk.ausruestung.Geraet;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Das getragene Modell des Reinraumanzugs. Die Quader stehen zusammen mit ihrem Bild in tools/bild_anzug.py. */
final class AnzugModell {
    private record Datei(int groesse, Map<String, Map<String, List<float[]>>> teile) {}

    private static final Map<String, EquipmentSlot> PLATZ = Map.of("helm", EquipmentSlot.HEAD, "jacke", EquipmentSlot.CHEST, "hose", EquipmentSlot.LEGS, "stiefel", EquipmentSlot.FEET);
    private static final Map<String, PartPose> GELENK = Map.of("head", PartPose.ZERO, "hat", PartPose.ZERO, "body", PartPose.ZERO, "right_arm", PartPose.offset(-5, 2, 0), "left_arm", PartPose.offset(5, 2, 0),
            "right_leg", PartPose.offset(-1.9f, 12, 0), "left_leg", PartPose.offset(1.9f, 12, 0));
    static final Map<EquipmentSlot, HumanoidModel<LivingEntity>> MODELL = laden();

    private AnzugModell() {}

    private static Map<EquipmentSlot, HumanoidModel<LivingEntity>> laden() {
        Datei d;
        try (Reader r = new InputStreamReader(AnzugModell.class.getResourceAsStream("/leerenwerk/anzug.json"), StandardCharsets.UTF_8)) {
            d = new Gson().fromJson(r, Datei.class);
        } catch (Exception e) {
            throw new IllegalStateException("anzug.json fehlt, bitte tools/aussehen.py ausführen", e);
        }
        Map<EquipmentSlot, HumanoidModel<LivingEntity>> aus = new EnumMap<>(EquipmentSlot.class);
        PLATZ.forEach((teil, platz) -> {
            MeshDefinition m = new MeshDefinition();
            GELENK.forEach((glied, gelenk) -> {
                CubeListBuilder b = CubeListBuilder.create();
                for (float[] q : d.teile().get(teil).getOrDefault(glied, List.of())) {
                    b.texOffs((int) q[0], (int) q[1]).addBox(q[2], q[3], q[4], q[5], q[6], q[7], new CubeDeformation(q[8]));
                }
                m.getRoot().addOrReplaceChild(glied, b, gelenk);
            });
            aus.put(platz, new HumanoidModel<>(LayerDefinition.create(m, d.groesse(), d.groesse()).bakeRoot()));
        });
        return aus;
    }

    /** Die Lichter leuchten auch im Dunkeln, solange Strom da ist. */
    static final class Lichter<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
        private static final ResourceLocation BILD = Leerenwerk.id("textures/models/armor/reinraum_leucht.png");

        Lichter(LivingEntityRenderer<T, M> r) {
            super(r);
        }

        @SuppressWarnings("unchecked")
        @Override
        public void render(PoseStack p, MultiBufferSource puffer, int licht, T wer, float schwung, float weite, float teil, float alter, float gier, float neigung) {
            if (wer.isInvisible()) {
                return;
            }
            MODELL.forEach((platz, modell) -> {
                ItemStack s = wer.getItemBySlot(platz);
                if (s.getItem() instanceof AnzugItem a && a.getEquipmentSlot() == platz && Geraet.strom(s) > 0) {
                    getParentModel().copyPropertiesTo((HumanoidModel<T>) modell);
                    modell.setAllVisible(true);
                    // Dieselbe Zeichenart wie die Rüstung selbst, sonst lägen die Lichter dahinter.
                    modell.renderToBuffer(p, puffer.getBuffer(RenderType.armorCutoutNoCull(BILD)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                }
            });
        }
    }
}
