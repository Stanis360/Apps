package io.github.stanis360.bunkerwerk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.bunkerwerk.Bunkerwerk;
import io.github.stanis360.bunkerwerk.Inhalt;
import io.github.stanis360.bunkerwerk.welt.AnnahmeBE;
import io.github.stanis360.bunkerwerk.welt.AnnahmeBlock;
import io.github.stanis360.bunkerwerk.welt.BauplanpultBlock;
import io.github.stanis360.bunkerwerk.welt.HallentuerBE;
import io.github.stanis360.bunkerwerk.welt.PanzerbetonBlock;
import io.github.stanis360.bunkerwerk.welt.TorBE;
import io.github.stanis360.bunkerwerk.welt.WeltRegister;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Zeichnet Hallentüren und das große Tor und färbt, was die Farbe einer Halle trägt. */
@EventBusSubscriber(modid = Bunkerwerk.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class WeltClient {
    private static final int GRAU = 0x8A9098;

    private WeltClient() {}

    @SubscribeEvent
    static void zeichner(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(WeltRegister.HALLENTUER_BE.get(), Tuer::new);
        e.registerBlockEntityRenderer(WeltRegister.TOR_BE.get(), Tor::new);
    }

    @SubscribeEvent
    static void blockfarben(RegisterColorHandlersEvent.Block e) {
        e.register((s, l, p, i) -> i == 1 && s.getValue(PanzerbetonBlock.STREIFEN) > 0 ? Inhalt.HALLEN.get(s.getValue(PanzerbetonBlock.STREIFEN) - 1).farbe() : -1, WeltRegister.PANZERBETON.get());
        e.register((s, l, p, i) -> i == 1 ? Inhalt.HALLEN.get(s.getValue(BauplanpultBlock.HALLE)).farbe() : -1, WeltRegister.PULT.get());
        e.register((s, l, p, i) -> i == 1 ? l != null && p != null && l.getBlockEntity(((AnnahmeBlock) s.getBlock()).kern(s, p)) instanceof HallentuerBE be ? farbe(be.halle) : GRAU : -1,
                WeltRegister.HALLENTUER.get());
    }

    @SubscribeEvent
    static void itemfarben(RegisterColorHandlersEvent.Item e) {
        e.register((s, i) -> i == 1 ? 0xFFE07A20 : -1, WeltRegister.HALLENTUER.get(), WeltRegister.PULT.get(), WeltRegister.TOR.get());
    }

    private static int farbe(String halle) {
        Inhalt.Halle h = Inhalt.halle(halle);
        return h == null ? GRAU : h.farbe();
    }

    // ------------------------------------------------------------ Gemeinsames

    /** Modellteil mit eingefärbten Flächen. */
    private static void teil(PoseStack ps, MultiBufferSource puffer, BlockState s, String name, int farbe, int licht) {
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(ps.last(), puffer.getBuffer(Sheets.cutoutBlockSheet()), s, Teile.modell("bunkerwerk:block/teil/" + name),
                (farbe >> 16 & 255) / 255f, (farbe >> 8 & 255) / 255f, (farbe & 255) / 255f, licht, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, RenderType.cutout());
    }

    /** Dreht so, dass Norden im Modell nach vorn zeigt. Danach sind die Einheiten Pixel und der Kern liegt bei 0 bis 16. */
    private static void ausrichten(PoseStack ps, BlockState s) {
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(180 - s.getValue(AnnahmeBlock.SEITE).toYRot()));
        ps.translate(-0.5, 0, -0.5);
    }

    /** Text auf einer Fläche, die nach vorn schaut. x und y sind die Mitte in Pixeln, hoch ist die Zeilenhöhe in Pixeln. */
    private static void text(PoseStack ps, MultiBufferSource puffer, Component c, float x, float y, float z, float hoch, float breit, int farbe) {
        Font f = Minecraft.getInstance().font;
        FormattedCharSequence t = c.getVisualOrderText();
        float m = Math.min(hoch / 8, breit / Math.max(1, f.width(t))) / 16;
        ps.pushPose();
        ps.translate(x / 16, y / 16, z / 16);
        ps.mulPose(Axis.YP.rotationDegrees(180));
        ps.scale(m, -m, m);
        f.drawInBatch(t, -f.width(t) / 2f + 0.5f, -3.5f, 0xFF000000 | farbe, false, ps.last().pose(), puffer, Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
        ps.popPose();
    }

    /** Einfarbiges Rechteck nach vorn. */
    private static void flaeche(PoseStack ps, MultiBufferSource puffer, float x0, float y0, float x1, float y1, float z, int argb, int licht) {
        VertexConsumer v = puffer.getBuffer(RenderType.textBackground());
        var m = ps.last().pose();
        v.addVertex(m, x1 / 16, y1 / 16, z / 16).setColor(argb).setLight(licht);
        v.addVertex(m, x1 / 16, y0 / 16, z / 16).setColor(argb).setLight(licht);
        v.addVertex(m, x0 / 16, y0 / 16, z / 16).setColor(argb).setLight(licht);
        v.addVertex(m, x0 / 16, y1 / 16, z / 16).setColor(argb).setLight(licht);
    }

    /** Gegenstand flach vor der Wand. */
    private static void ding(PoseStack ps, MultiBufferSource puffer, AnnahmeBE be, ItemStack s, float x, float y, float z, float gross, int licht) {
        ps.pushPose();
        ps.translate(x / 16, y / 16, z / 16);
        ps.mulPose(Axis.YP.rotationDegrees(180));
        ps.scale(gross / 16, gross / 16, gross / 16 * 0.12f);
        Minecraft.getInstance().getItemRenderer().renderStatic(s, ItemDisplayContext.GUI, licht, OverlayTexture.NO_OVERLAY, ps, puffer, be.getLevel(), 0);
        ps.popPose();
    }

    private static String zahl(long n) {
        return n < 10_000 ? Long.toString(n) : n / 1000 + "k";
    }

    private static float sanft(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static float seit(AnnahmeBE be, long wann, float teil) {
        return wann < 0 ? -1 : be.getLevel().getGameTime() - wann + teil;
    }

    private abstract static class Zeichner<T extends AnnahmeBE> implements BlockEntityRenderer<T> {
        @Override
        public boolean shouldRenderOffScreen(T be) {
            return true;
        }

        @Override
        public boolean shouldRender(T be, Vec3 kamera) {
            return Vec3.atCenterOf(be.getBlockPos()).closerThan(kamera, getViewDistance());
        }

        int licht(T be, int runter) {
            BlockPos p = be.getBlockPos().below(runter).relative(be.getBlockState().getValue(AnnahmeBlock.SEITE));
            return LevelRenderer.getLightColor(be.getLevel(), p);
        }
    }

    // ------------------------------------------------------------ Hallentür

    private static final class Tuer extends Zeichner<HallentuerBE> {
        Tuer(BlockEntityRendererProvider.Context c) {}

        @Override
        public int getViewDistance() {
            return 72;
        }

        @Override
        public AABB getRenderBoundingBox(HallentuerBE be) {
            return new AABB(be.getBlockPos()).inflate(4, 4, 4);
        }

        @Override
        public void render(HallentuerBE be, float tick, PoseStack ps, MultiBufferSource puffer, int l, int overlay) {
            BlockState s = be.getBlockState();
            int farbe = farbe(be.halle);
            int licht = licht(be, 2);
            float t = seit(be, be.offenSeit, tick);
            // Erst ein Ruck beim Entriegeln, dann schwer anfahren und weich auslaufen
            float weg = t < 0 ? 0 : 1.2f * sanft(t / 5) + 37.8f * sanft((t - HallentuerBE.LOESEN) / (HallentuerBE.DAUER - HallentuerBE.LOESEN));
            float zittern = t >= HallentuerBE.LOESEN && t < HallentuerBE.DAUER ? Mth.sin(t * 2.6f) * 0.12f : 0;
            ps.pushPose();
            ausrichten(ps, s);
            // Ein Modell beginnt bei -16, die Öffnung reicht von -32 bis 48 und 64 Pixel unter den Kern
            for (int i = 0; i < 2 && weg < 38.9f; i++) {
                ps.pushPose();
                ps.translate((24 + weg) / 16, (-48 + i * 48 + zittern) / 16, 0);
                teil(ps, puffer, s, "hallentuer_links_0" + i, farbe, licht);
                ps.popPose();
                ps.pushPose();
                ps.translate((-16 - weg) / 16, (-48 + i * 48 - zittern) / 16, 0);
                teil(ps, puffer, s, "hallentuer_rechts_0" + i, farbe, licht);
                ps.popPose();
            }
            Inhalt.Halle h = Inhalt.halle(be.halle);
            if (h != null) {
                Component name = Component.literal(Inhalt.HALLEN.indexOf(h) + 1 + "  ").append(Component.translatable("halle.bunkerwerk." + be.halle));
                text(ps, puffer, name, 8, 8, -0.9f, 8, 76, hell(farbe));
            }
            if (t < 0) {
                anzeige(be, ps, puffer);
            }
            ps.popPose();
        }

        /** Was noch fehlt, auf einer dunklen Tafel über der Tür. */
        private void anzeige(HallentuerBE be, PoseStack ps, MultiBufferSource puffer) {
            List<AnnahmeBE.Posten> offen = be.posten.stream().filter(p -> p.fehlt() > 0).toList();
            int voll = LightTexture.FULL_BRIGHT;
            if (be.sperre != null) {
                flaeche(ps, puffer, -40, 21, 56, 35, -0.4f, 0xE0101318, voll);
                flaeche(ps, puffer, -40, 21, 56, 22, -0.5f, 0xFFE2382C, voll);
                text(ps, puffer, be.sperre, 8, 28.5f, -0.6f, 7, 90, 0xFF8A7A);
                return;
            }
            if (offen.isEmpty()) {
                return;
            }
            float zelle = Math.min(30, 100f / offen.size());
            float halb = Math.max(26, offen.size() * zelle / 2 + 2);
            flaeche(ps, puffer, 8 - halb, 18, 8 + halb, 46, -0.4f, 0xE0101318, voll);
            for (int i = 0; i < offen.size(); i++) {
                AnnahmeBE.Posten p = offen.get(i);
                // Von vorn gesehen läuft x nach links, die Reihe soll links beginnen
                float x = 8 + (offen.size() - 1) * zelle / 2 - i * zelle;
                float schweb = Mth.sin((be.getLevel().getGameTime() % 1200) / 14f + i) * 0.35f;
                ding(ps, puffer, be, new ItemStack(p.ding()), x, 36 + schweb, -2.4f, 16, voll);
                text(ps, puffer, Component.literal(zahl(p.fehlt())), x, 24, -0.6f, 8, zelle - 3, 0xF2F5F8);
                float da = p.da() / (float) p.soll();
                flaeche(ps, puffer, x - zelle / 2 + 3, 18.6f, x + zelle / 2 - 3, 19.8f, -0.5f, 0xFF30363F, voll);
                flaeche(ps, puffer, x + zelle / 2 - 3 - da * (zelle - 6), 18.6f, x + zelle / 2 - 3, 19.8f, -0.6f, 0xFF4FE04A, voll);
            }
        }

        private static int hell(int f) {
            return Mth.color((f >> 16 & 255) / 255f * 0.75f + 0.25f, (f >> 8 & 255) / 255f * 0.75f + 0.25f, (f & 255) / 255f * 0.75f + 0.25f) & 0xFFFFFF;
        }
    }

    // ------------------------------------------------------------ Großes Tor

    private static final class Tor extends Zeichner<TorBE> {
        private static final int[][] RING = {{0, 0}, {0, 1}, {0, 2}, {0, 3}, {1, 0}, {1, 3}, {2, 0}, {2, 3}, {3, 0}, {3, 1}, {3, 2}, {3, 3}};

        Tor(BlockEntityRendererProvider.Context c) {}

        @Override
        public int getViewDistance() {
            return 160;
        }

        @Override
        public AABB getRenderBoundingBox(TorBE be) {
            return new AABB(be.mitte()).inflate(16, 8, 16);
        }

        @Override
        public void render(TorBE be, float tick, PoseStack ps, MultiBufferSource puffer, int l, int overlay) {
            BlockState s = be.getBlockState();
            int licht = licht(be, 5);
            float t = seit(be, be.offenSeit, tick);
            ps.pushPose();
            ausrichten(ps, s);
            // Ab hier liegt 0,0 in der Mitte der Scheibe
            ps.translate(0.5, -4.5, 0);
            // Ein Modell beginnt bei -16, darum 16 Pixel weiter
            for (int[] k : RING) {
                ps.pushPose();
                ps.translate(-6 + k[0] * 3 + 1, -6 + k[1] * 3 + 1, 0);
                teil(ps, puffer, s, "tor_ring_" + k[0] + k[1], -1, licht);
                ps.popPose();
            }
            scheibe(be, t, ps, puffer, s, licht);
            for (int i = 0; i < be.riegelSeit.length; i++) {
                riegel(be, i, t, tick, ps, puffer, s, licht);
            }
            ps.popPose();
        }

        private void scheibe(TorBE be, float t, PoseStack ps, MultiBufferSource puffer, BlockState s, int licht) {
            float drehen = sanft((t - TorBE.RIEGEL) / (TorBE.DREHEN - TorBE.RIEGEL)) * 180;
            float zurueck = sanft((t - TorBE.DREHEN) / (TorBE.ZURUECK - TorBE.DREHEN)) * 1.5f;
            float rollen = sanft((t - TorBE.ZURUECK) / (TorBE.ROLLEN - TorBE.ZURUECK)) * 9.7f;
            ps.pushPose();
            ps.translate(rollen, t >= TorBE.ZURUECK && t < TorBE.ROLLEN ? Math.abs(Mth.sin(t * 1.3f)) * 0.02f : 0, zurueck);
            ps.mulPose(Axis.ZP.rotationDegrees(drehen - rollen / 4.5f * Mth.RAD_TO_DEG));
            int farbe = t >= 0 ? 0x4FE04A : be.getLevel().getGameTime() / 20 % 2 == 0 ? 0xE2382C : 0x8A2018;
            int hell = t > TorBE.ZURUECK ? Math.max(licht, LightTexture.pack(6, 0)) : licht;
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 3; j++) {
                    ps.pushPose();
                    ps.translate(-4.5 + i * 3 + 1, -4.5 + j * 3 + 1, 0);
                    teil(ps, puffer, s, "tor_scheibe_" + i + j, farbe, hell);
                    ps.popPose();
                }
            }
            ps.popPose();
        }

        private void riegel(TorBE be, int i, float t, float tick, PoseStack ps, MultiBufferSource puffer, BlockState s, int licht) {
            Inhalt.Halle h = Inhalt.HALLEN.get(i);
            float da = seit(be, be.riegelSeit[i], tick);
            // Von vorn gesehen im Uhrzeigersinn von links unten nach rechts unten; x läuft im Modell von rechts nach links
            float grad = -20 + 27.5f * i;
            float weg = da < 0 ? 0 : 13 * sanft(da / 25);
            float puls = da >= 0 && da < 50 ? Mth.abs(Mth.sin(da / 5)) : 0;
            ps.pushPose();
            ps.mulPose(Axis.ZP.rotationDegrees(grad - 90));
            ps.translate(-0.5, 4, 0);
            teil(ps, puffer, s, "tor_halter", -1, licht);
            ps.translate(0, weg / 16, 0);
            teil(ps, puffer, s, "tor_riegel", da < 0 ? 0x3A2422 : mischen(h.farbe(), 0xFFFFFF, 0.15f + puls * 0.6f), licht);
            ps.popPose();
            float w = grad * Mth.DEG_TO_RAD;
            float r = 113;
            ding(ps, puffer, be, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(Bunkerwerk.id("meister_" + h.id()))), Mth.cos(w) * r, Mth.sin(w) * r, -3, 13,
                    da < 0 ? LightTexture.pack(2, 0) : LightTexture.FULL_BRIGHT);
        }

        private static int mischen(int a, int b, float t) {
            int f = 0;
            for (int k = 0; k <= 16; k += 8) {
                f |= Math.round((a >> k & 255) + ((b >> k & 255) - (a >> k & 255)) * t) << k;
            }
            return f;
        }
    }
}
