package io.github.stanis360.bunkerwerk.client;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import com.google.gson.reflect.TypeToken;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.bunkerwerk.Bunkerwerk;
import io.github.stanis360.bunkerwerk.me.WerksBE;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

/** Zeichnet die beweglichen Teile aller Geräte. Was sich wie bewegt, steht in assets/bunkerwerk/bewegung/&lt;id&gt;.json. */
public final class Teile<T extends WerksBE> implements BlockEntityRenderer<T> {
    /** Ein Teil. Bei heben ist weg der Weg von der Ruhelage bis zum Ende und zurück, bei schwenken der Ausschlag nach beiden Seiten in Grad. */
    public record Teil(String modell, @SerializedName("modell_aus") @Nullable String modellAus, String art, String achse, float[] drehpunkt, float tempo, float weg, float phase, boolean leuchtet) {}

    private static Map<ResourceLocation, List<Teil>> alle = Map.of();
    /** Damit laufende Teile weich auslaufen und gleiche Maschinen nicht im Takt gehen. */
    private final Map<Long, float[]> stand = new HashMap<>();

    public Teile(BlockEntityRendererProvider.Context c) {}

    static void lesen(ResourceManager m) {
        Map<ResourceLocation, List<Teil>> neu = new HashMap<>();
        Gson g = new Gson();
        m.listResources("bewegung", p -> p.getNamespace().equals(Bunkerwerk.ID) && p.getPath().endsWith(".json")).forEach((p, r) -> {
            try (var ein = r.openAsReader()) {
                neu.put(Bunkerwerk.id(p.getPath().substring(9, p.getPath().length() - 5)), g.fromJson(ein, new TypeToken<List<Teil>>() {}.getType()));
            } catch (Exception e) {
                throw new IllegalStateException("Kaputte Bewegungsdatei " + p, e);
            }
        });
        alle = neu;
    }

    private static final Map<String, ModelResourceLocation> ORTE = new HashMap<>();

    public static BakedModel modell(String id) {
        return Minecraft.getInstance().getModelManager().getModel(ORTE.computeIfAbsent(id, k -> ModelResourceLocation.standalone(ResourceLocation.parse(k))));
    }

    @Override
    public void render(T be, float teil, PoseStack ps, MultiBufferSource puffer, int licht, int overlay) {
        BlockState s = be.getBlockState();
        List<Teil> teile = alle.get(BuiltInRegistries.BLOCK.getKey(s.getBlock()));
        if (teile == null || teile.isEmpty()) {
            return;
        }
        Property<?> an = s.getBlock().getStateDefinition().getProperty("an");
        boolean laeuft = an instanceof BooleanProperty b && s.getValue(b);
        float jetzt = (be.getLevel().getGameTime() % 1_728_000L + teil) / 20f;
        // [letzter Zeitpunkt, Laufzeit, Schwung]
        float[] z = stand.computeIfAbsent(be.getBlockPos().asLong(), k -> new float[] {jetzt, (be.getBlockPos().hashCode() & 1023) / 10f, 0});
        float dt = Mth.clamp(jetzt - z[0], 0, 0.5f);
        z[0] = jetzt;
        z[2] = Mth.clamp(z[2] + (laeuft ? dt : -dt) / 0.8f, 0, 1);
        z[1] += dt * z[2];
        ps.pushPose();
        if (s.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            ps.translate(0.5, 0, 0.5);
            ps.mulPose(Axis.YP.rotationDegrees(180 - s.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot()));
            ps.translate(-0.5, 0, -0.5);
        }
        for (Teil t : teile) {
            if (t.art.equals("fest") && !laeuft) {
                continue;
            }
            ps.pushPose();
            bewegen(ps, t, z[1]);
            zeichnen(ps, puffer, s, modell(!laeuft && t.modellAus != null ? t.modellAus : t.modell), laeuft && t.leuchtet ? LightTexture.FULL_BRIGHT : licht, overlay);
            ps.popPose();
        }
        ps.popPose();
    }

    private static void bewegen(PoseStack ps, Teil t, float zeit) {
        float x = t.drehpunkt[0] / 16;
        float y = t.drehpunkt[1] / 16;
        float z = t.drehpunkt[2] / 16;
        Axis achse = switch (t.achse) {
            case "x" -> Axis.XP;
            case "z" -> Axis.ZP;
            default -> Axis.YP;
        };
        switch (t.art) {
            case "drehen", "schwenken" -> {
                float grad = t.art.equals("drehen") ? (zeit * t.tempo + t.phase) % 360 : t.weg * Mth.sin((zeit * t.tempo / 60 + t.phase / 360) * Mth.TWO_PI);
                ps.translate(x, y, z);
                ps.mulPose(achse.rotationDegrees(grad));
                ps.translate(-x, -y, -z);
            }
            case "heben" -> {
                float h = t.weg / 16 * (1 - Mth.cos((zeit * t.tempo / 60 + t.phase / 360) * Mth.TWO_PI)) / 2;
                ps.translate(t.achse.equals("x") ? h : 0, t.achse.equals("y") ? h : 0, t.achse.equals("z") ? h : 0);
            }
            default -> {}
        }
    }

    public static void zeichnen(PoseStack ps, MultiBufferSource puffer, BlockState s, BakedModel m, int licht, int overlay) {
        for (RenderType art : m.getRenderTypes(s, net.minecraft.util.RandomSource.create(42), ModelData.EMPTY)) {
            RenderType r = art == RenderType.translucent() ? net.minecraft.client.renderer.Sheets.translucentCullBlockSheet() : net.minecraft.client.renderer.Sheets.cutoutBlockSheet();
            Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(ps.last(), puffer.getBuffer(r), s, m, 1, 1, 1, licht, overlay, ModelData.EMPTY, art);
        }
    }

    @Override
    public AABB getRenderBoundingBox(T be) {
        return AABB.encapsulatingFullBlocks(be.getBlockPos().offset(-1, -1, -1), be.getBlockPos().offset(1, 1, 1));
    }

    @Override
    public int getViewDistance() {
        return 48;
    }

    @Override
    public boolean shouldRender(T be, Vec3 kamera) {
        return Vec3.atCenterOf(be.getBlockPos()).closerThan(kamera, getViewDistance());
    }
}
