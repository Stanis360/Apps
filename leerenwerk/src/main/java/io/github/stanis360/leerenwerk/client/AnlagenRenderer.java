package io.github.stanis360.leerenwerk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.leerenwerk.Leerenwerk;
import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.anlage.AnlagenBE;
import io.github.stanis360.leerenwerk.anlage.HeliostatBE;
import io.github.stanis360.leerenwerk.anlage.LeerenbohrerBE;
import io.github.stanis360.leerenwerk.anlage.MagnetkranBE;
import io.github.stanis360.leerenwerk.anlage.SchwungradBE;
import io.github.stanis360.leerenwerk.anlage.SpiegelturmBE;
import io.github.stanis360.leerenwerk.anlage.TankBE;
import io.github.stanis360.leerenwerk.anlage.VerbrennerBE;
import io.github.stanis360.leerenwerk.anlage.WeltmaschineBE;
import io.github.stanis360.leerenwerk.maschine.MaschinenBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Quaternionf;

/** Alles, was sich an den Anlagen bewegt. */
abstract class AnlagenRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {
    static final String[] TEILE = {"schwungrad_rad", "schwungrad_gestell", "bohrer_gestaenge", "bohrer_kopf", "heliostat_spiegel", "spiegelturm_glut", "turbine_rotor", "plasma_ring", "kran_magnet", "weltkern",
            "sonde_rohr", "sonde_kopf", "dampfrad", "leeren_wirbel", "leeren_ring", "versand_kiste", "stern_kern"};

    static ModelResourceLocation ort(String teil) {
        return ModelResourceLocation.standalone(Leerenwerk.id("block/teil/" + teil));
    }

    /** Zeichnet ein Teilmodell in den Würfel von 0 bis 1. */
    static void teil(String name, PoseStack p, MultiBufferSource puffer, int licht) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel m = mc.getModelManager().getModel(ort(name));
        if (m != mc.getModelManager().getMissingModel()) {
            mc.getBlockRenderer().getModelRenderer().renderModel(p.last(), puffer.getBuffer(Sheets.cutoutBlockSheet()), null, m, 1, 1, 1, licht, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
        }
    }

    /** Dreht um die Mitte des Blocks. */
    static void mitte(PoseStack p, Quaternionf... drehungen) {
        p.translate(0.5, 0.5, 0.5);
        for (Quaternionf q : drehungen) {
            p.mulPose(q);
        }
        p.translate(-0.5, -0.5, -0.5);
    }

    static void groesse(PoseStack p, float f) {
        p.translate(0.5, 0.5, 0.5);
        p.scale(f, f, f);
        p.translate(-0.5, -0.5, -0.5);
    }

    static Quaternionf blick(BlockEntity be) {
        return Axis.YP.rotationDegrees(180 - be.getBlockState().getValue(MaschinenBlock.FACING).toYRot());
    }

    /** Dreht weich weiter und gibt zurück, wie viele Ticks seit dem letzten Bild vergangen sind. */
    static float drehen(AnlagenBE be, float teil, float gradJeTick) {
        float jetzt = be.getLevel().getGameTime() % 1_000_000 + teil;
        float dt = Mth.clamp(jetzt - be.zuletzt, 0, 5);
        be.zuletzt = jetzt;
        be.schwung += (gradJeTick - be.schwung) * Math.min(1, dt * 0.05f);
        be.winkel = (be.winkel + be.schwung * dt) % 360;
        return dt;
    }

    static boolean aktiv(BlockEntity be) {
        return be.getBlockState().getValue(MaschinenBlock.AKTIV);
    }

    static int lichtBei(BlockEntity be, BlockPos p) {
        return LevelRenderer.getLightColor(be.getLevel(), p);
    }

    @Override
    public boolean shouldRenderOffScreen(T be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    // ------------------------------------------------------------ Leerenbohrer

    static final class Bohrer extends AnlagenRenderer<LeerenbohrerBE> {
        private static final int SICHTBAR = 24;

        @Override
        public void render(LeerenbohrerBE be, float teil, PoseStack p, MultiBufferSource puffer, int licht, int overlay) {
            float dt = drehen(be, teil, aktiv(be) ? 12 : 0);
            be.weg += (be.gezeigteTiefe - be.weg) * Math.min(1, dt * 0.15f);
            // Das Gestänge reicht vom Kopf des Turms durch den Schacht nach unten.
            float unten = Math.min(be.weg, SICHTBAR);
            for (float y = -unten; y <= 1; y++) {
                stueck("bohrer_gestaenge", be, p, puffer, y);
            }
            stueck("bohrer_kopf", be, p, puffer, -unten - 1);
        }

        private static void stueck(String name, LeerenbohrerBE be, PoseStack p, MultiBufferSource puffer, float y) {
            p.pushPose();
            p.translate(0, y, 0);
            mitte(p, Axis.YP.rotationDegrees(be.winkel));
            teil(name, p, puffer, lichtBei(be, be.getBlockPos().above(y > -1 ? 1 : Mth.floor(y))));
            p.popPose();
        }

        @Override
        public AABB getRenderBoundingBox(LeerenbohrerBE be) {
            return new AABB(be.getBlockPos()).expandTowards(0, -SICHTBAR - 2, 0).expandTowards(0, 1, 0).inflate(1);
        }
    }

    // ------------------------------------------------------------ Magnetkran

    static final class Kran extends AnlagenRenderer<MagnetkranBE> {
        private static final float TROMMEL = 5 / 16f;
        private ItemStack fang = ItemStack.EMPTY;

        @Override
        public void render(MagnetkranBE be, float teil, PoseStack p, MultiBufferSource puffer, int licht, int overlay) {
            float dt = drehen(be, teil, 1);
            boolean an = aktiv(be);
            // Ein Hub dauert 160 Ticks. In der zweiten Hälfte hängt etwas am Magneten.
            float zeit = ((be.getLevel().getGameTime() + (be.getBlockPos().hashCode() & 127)) % 160 + teil) / 160;
            float ziel = an ? 0.6f + 6 * (0.5f - 0.5f * Mth.cos(zeit * Mth.TWO_PI)) : 0.4f;
            be.weg += (ziel - be.weg) * Math.min(1, dt * 0.2f);
            int hell = lichtBei(be, be.getBlockPos().below(Math.max(1, Mth.ceil(be.weg - TROMMEL))));
            p.pushPose();
            // Das Seil kommt von der Trommel und läuft unten in der Mitte hinaus.
            p.translate(0, TROMMEL, 0);
            p.pushPose();
            p.translate(0.5, 0, 0.5);
            p.scale(0.3f, be.weg, 0.3f);
            p.translate(-0.5, -1, -0.5);
            teil("bohrer_gestaenge", p, puffer, hell);
            p.popPose();
            p.translate(0, -be.weg - 1, 0);
            mitte(p, Axis.YP.rotationDegrees(Mth.sin(zeit * Mth.TWO_PI) * 20));
            teil("kran_magnet", p, puffer, hell);
            if (an && zeit > 0.5f) {
                if (fang.isEmpty()) {
                    fang = new ItemStack(Register.item("wrackteil"));
                }
                p.translate(0.5, 0.05, 0.5);
                Minecraft.getInstance().getItemRenderer().renderStatic(fang, ItemDisplayContext.GROUND, hell, OverlayTexture.NO_OVERLAY, p, puffer, be.getLevel(), 0);
            }
            p.popPose();
        }

        @Override
        public AABB getRenderBoundingBox(MagnetkranBE be) {
            return new AABB(be.getBlockPos()).expandTowards(0, -8, 0).inflate(2);
        }
    }

    // ------------------------------------------------------------ Schwungrad

    static final class Rad extends AnlagenRenderer<SchwungradBE> {
        @Override
        public void render(SchwungradBE be, float teil, PoseStack p, MultiBufferSource puffer, int licht, int overlay) {
            drehen(be, teil, be.gezeigt * 14);
            Direction quer = be.getBlockState().getValue(MaschinenBlock.FACING).getClockWise();
            if (be.platz < 0 || be.getLevel().getGameTime() % 40 == 0) {
                be.platz = platz(be, quer);
            }
            // Das Rad steht auf den zwei Reibrollen des Blocks. Wo Platz ist, wird es größer, seine Dicke bleibt.
            float f = be.platz >= 5 ? 5 / 3f : be.platz >= 3 ? 1 : 0.33f;
            float hoehe = (12.4f + Mth.sqrt(Mth.square(23.5f * f + 3) - 21.2f)) / 16;
            int hell = lichtBei(be, be.getBlockPos().above());
            p.pushPose();
            p.translate(0, hoehe - 0.5, 0);
            mitte(p, blick(be));
            p.translate(0.5, 0.5, 0.5);
            p.scale(f, f, 1);
            p.translate(-0.5, -0.5, -0.5);
            teil("schwungrad_gestell", p, puffer, hell);
            mitte(p, Axis.ZP.rotationDegrees(be.winkel));
            teil("schwungrad_rad", p, puffer, hell);
            p.popPose();
        }

        /** Wie groß das Rad werden darf, 1, 3 oder 5. */
        private static int platz(SchwungradBE be, Direction quer) {
            for (int g = 5; g >= 3; g -= 2) {
                boolean frei = true;
                for (int y = 1; y <= g && frei; y++) {
                    for (int x = -g / 2; x <= g / 2 && frei; x++) {
                        BlockPos q = be.getBlockPos().above(y).relative(quer, x);
                        frei = be.getLevel().getBlockState(q).getCollisionShape(be.getLevel(), q).isEmpty();
                    }
                }
                if (frei) {
                    return g;
                }
            }
            return 1;
        }

        @Override
        public AABB getRenderBoundingBox(SchwungradBE be) {
            return new AABB(be.getBlockPos()).inflate(3).expandTowards(0, 3, 0);
        }
    }

    // ------------------------------------------------------------ Spiegelturm und Heliostat

    static final class Glut extends AnlagenRenderer<SpiegelturmBE> {
        @Override
        public void render(SpiegelturmBE be, float teil, PoseStack p, MultiBufferSource puffer, int licht, int overlay) {
            float dt = drehen(be, teil, 1.5f);
            be.weg += (be.gezeigt - be.weg) * Math.min(1, dt * 0.05f);
            if (be.weg < 0.02f) {
                return;
            }
            float puls = 1 + 0.04f * Mth.sin((be.getLevel().getGameTime() % 10000 + teil) * 0.15f);
            int hell = (int) (15 * Mth.clamp(be.weg * 1.5f, 0.3f, 1));
            p.pushPose();
            mitte(p, Axis.YP.rotationDegrees(be.winkel));
            groesse(p, puls);
            teil("spiegelturm_glut", p, puffer, LightTexture.pack(hell, hell));
            p.popPose();
        }

        @Override
        public AABB getRenderBoundingBox(SpiegelturmBE be) {
            return new AABB(be.getBlockPos()).inflate(1, 2, 1);
        }
    }

    static final class Spiegel extends AnlagenRenderer<HeliostatBE> {
        @Override
        public void render(HeliostatBE be, float teil, PoseStack p, MultiBufferSource puffer, int licht, int overlay) {
            // Der Spiegel schaut genau in die Mitte zwischen Sonne und Turm.
            float a = be.getLevel().getSunAngle(teil);
            Vec3 sonne = new Vec3(-Mth.sin(a), Mth.cos(a), 0);
            Vec3 ziel = new Vec3(0, 1, 0);
            BlockPos turm = be.turm();
            if (turm != null) {
                Vec3 zumTurm = Vec3.atLowerCornerOf(turm.subtract(be.getBlockPos())).add(0, 0.5, 0).normalize();
                ziel = (sonne.y > 0 ? sonne : new Vec3(0, 1, 0)).add(zumTurm);
                ziel = ziel.lengthSqr() < 0.05 ? new Vec3(0, 1, 0) : ziel.normalize();
                // Nicht in den eigenen Sockel kippen
                ziel = new Vec3(ziel.x, Math.max(0.25, ziel.y), ziel.z).normalize();
            }
            p.pushPose();
            // Die Spiegelfläche des Modells zeigt nach oben, das Gelenk sitzt etwas über der Mitte.
            p.translate(0, 2 / 16f, 0);
            mitte(p, Axis.YP.rotation((float) Mth.atan2(ziel.x, ziel.z)), Axis.XP.rotation((float) Math.acos(ziel.y)));
            teil("heliostat_spiegel", p, puffer, lichtBei(be, be.getBlockPos().above()));
            p.popPose();
        }

        @Override
        public AABB getRenderBoundingBox(HeliostatBE be) {
            return new AABB(be.getBlockPos()).inflate(1);
        }
    }

    // ------------------------------------------------------------ Gasturbine und Plasmakraftwerk

    static final class Rotor extends AnlagenRenderer<VerbrennerBE> {
        private final boolean plasma;

        Rotor(boolean plasma) {
            this.plasma = plasma;
        }

        @Override
        public void render(VerbrennerBE be, float teil, PoseStack p, MultiBufferSource puffer, int licht, int overlay) {
            drehen(be, teil, be.gezeigt * (plasma ? 9 : 25));
            p.pushPose();
            if (plasma) {
                if (be.gezeigt > 0.02f) {
                    mitte(p, blick(be), Axis.YP.rotationDegrees(be.winkel));
                    groesse(p, 1 + 0.03f * Mth.sin((be.getLevel().getGameTime() % 10000 + teil) * 0.3f));
                    teil("plasma_ring", p, puffer, LightTexture.FULL_BRIGHT);
                }
            } else {
                mitte(p, blick(be), Axis.ZP.rotationDegrees(be.winkel));
                teil("turbine_rotor", p, puffer, lichtBei(be, be.getBlockPos().relative(be.getBlockState().getValue(MaschinenBlock.FACING))));
            }
            p.popPose();
        }

        @Override
        public AABB getRenderBoundingBox(VerbrennerBE be) {
            return new AABB(be.getBlockPos()).inflate(1);
        }
    }

    // ------------------------------------------------------------ Weltmaschine

    static final class Welt extends AnlagenRenderer<WeltmaschineBE> {
        @Override
        public void render(WeltmaschineBE be, float teil, PoseStack p, MultiBufferSource puffer, int licht, int overlay) {
            BlockPos m = be.mitte().subtract(be.getBlockPos());
            float dt = drehen(be, teil, aktiv(be) ? 6 : 1);
            be.weg += ((be.gezeigtGebildet ? 1 : 0) - be.weg) * Math.min(1, dt * 0.03f);
            float zeit = be.getLevel().getGameTime() % 100000 + teil;
            if (be.weg > 0.02f) {
                p.pushPose();
                p.translate(m.getX(), m.getY() + 0.08f * Mth.sin(zeit * 0.05f), m.getZ());
                mitte(p, Axis.YP.rotationDegrees(be.winkel), Axis.XP.rotationDegrees(20 * Mth.sin(zeit * 0.02f)));
                groesse(p, 2.4f * be.weg);
                teil("weltkern", p, puffer, LightTexture.FULL_BRIGHT);
                p.popPose();
            }
            if (!be.gezeigtGebildet) {
                var linien = puffer.getBuffer(RenderType.lines());
                LevelRenderer.renderLineBox(p, linien, new AABB(m).inflate(2.01), 0.48f, 0.3f, 0.94f, 0.7f);
                if (be.gezeigtFalsch != null) {
                    float puls = 0.6f + 0.4f * Mth.sin((be.getLevel().getGameTime() % 1000 + teil) * 0.25f);
                    LevelRenderer.renderLineBox(p, linien, new AABB(be.gezeigtFalsch.subtract(be.getBlockPos())).inflate(0.01), 1, 0.3f, 0.25f, puls);
                }
            }
        }

        @Override
        public AABB getRenderBoundingBox(WeltmaschineBE be) {
            return new AABB(be.mitte()).inflate(3).minmax(new AABB(be.getBlockPos()));
        }
    }

    // ------------------------------------------------------------ Tank

    static final class Fuellung extends AnlagenRenderer<TankBE> {
        @Override
        public void render(TankBE be, float teil, PoseStack p, MultiBufferSource puffer, int licht, int overlay) {
            float dt = drehen(be, teil, 0);
            be.weg += (be.gezeigtVoll - be.weg) * Math.min(1, dt * 0.15f);
            if (be.gezeigt.isEmpty() || be.weg <= 0) {
                return;
            }
            IClientFluidTypeExtensions art = IClientFluidTypeExtensions.of(be.gezeigt.getFluid());
            TextureAtlasSprite bild = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(art.getStillTexture(be.gezeigt));
            int farbe = art.getTintColor(be.gezeigt);
            int hell = Math.max(licht, LightTexture.pack(be.gezeigt.getFluid().getFluidType().getLightLevel(), licht >> 20));
            VertexConsumer v = puffer.getBuffer(Sheets.translucentCullBlockSheet());
            float a = 1.2f / 16;
            float b = 14.8f / 16;
            float y0 = 2.6f / 16;
            float y1 = y0 + (13.4f / 16 - y0) * Math.max(0.03f, be.weg);
            PoseStack.Pose q = p.last();
            float h = y1 - y0;
            ecken(v, q, bild, farbe, hell, 0, 1, 0, 1, new float[][] {{a, y1, a}, {a, y1, b}, {b, y1, b}, {b, y1, a}});
            ecken(v, q, bild, farbe, hell, 0, 0, -1, h, new float[][] {{b, y1, a}, {b, y0, a}, {a, y0, a}, {a, y1, a}});
            ecken(v, q, bild, farbe, hell, 0, 0, 1, h, new float[][] {{a, y1, b}, {a, y0, b}, {b, y0, b}, {b, y1, b}});
            ecken(v, q, bild, farbe, hell, -1, 0, 0, h, new float[][] {{a, y1, a}, {a, y0, a}, {a, y0, b}, {a, y1, b}});
            ecken(v, q, bild, farbe, hell, 1, 0, 0, h, new float[][] {{b, y1, b}, {b, y0, b}, {b, y0, a}, {b, y1, a}});
        }

        private static void ecken(VertexConsumer v, PoseStack.Pose q, TextureAtlasSprite bild, int farbe, int licht, int nx, int ny, int nz, float hoch, float[][] punkte) {
            float[][] uv = {{0, 0}, {0, hoch}, {1, hoch}, {1, 0}};
            for (int i = 0; i < 4; i++) {
                v.addVertex(q, punkte[i][0], punkte[i][1], punkte[i][2]).setColor(farbe).setUv(bild.getU(uv[i][0]), bild.getV(uv[i][1])).setOverlay(OverlayTexture.NO_OVERLAY).setLight(licht).setNormal(q, nx, ny, nz);
            }
        }

        @Override
        public int getViewDistance() {
            return 64;
        }
    }
}
