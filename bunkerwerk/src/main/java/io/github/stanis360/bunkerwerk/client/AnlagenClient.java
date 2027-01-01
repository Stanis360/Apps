package io.github.stanis360.bunkerwerk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.bunkerwerk.Bunkerwerk;
import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.Stufe;
import io.github.stanis360.bunkerwerk.anlage.AnlagenBE;
import io.github.stanis360.bunkerwerk.anlage.AnlagenItem;
import io.github.stanis360.bunkerwerk.anlage.AnlagenRegister;
import io.github.stanis360.bunkerwerk.anlage.TankBE;
import io.github.stanis360.bunkerwerk.leitung.LeitungBlock;
import io.github.stanis360.bunkerwerk.me.WerksBE;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

/** Anlagen und Leitung auf der Spielerseite: bewegte Teile, Tankinhalt, Farben und der Umriss vor dem Hinstellen. */
@EventBusSubscriber(modid = Bunkerwerk.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class AnlagenClient {
    private AnlagenClient() {}

    @SubscribeEvent
    static void zeichner(EntityRenderersEvent.RegisterRenderers e) {
        for (String id : AnlagenRegister.ANLAGEN.keySet()) {
            e.registerBlockEntityRenderer(AnlagenRegister.typ(id), id.equals("tank") ? Fuellung::new : Teile::new);
        }
    }

    @SubscribeEvent
    static void blockfarben(RegisterColorHandlersEvent.Block e) {
        e.register((s, l, p, i) -> i == 1 ? Stufe.farbe(l != null && p != null && l.getBlockEntity(p) instanceof WerksBE w ? w.stufe() : 1) : -1,
                AnlagenRegister.ANLAGEN.values().stream().map(b -> (Block) b.get()).toArray(Block[]::new));
        e.register((s, l, p, i) -> LeitungBlock.farbe(l, p, i), AnlagenRegister.LEITUNG.get());
    }

    @SubscribeEvent
    static void itemfarben(RegisterColorHandlersEvent.Item e) {
        e.register((s, i) -> i == 1 ? 0xFF000000 | Stufe.farbe(s.getOrDefault(Register.STUFE.get(), 1)) : -1,
                AnlagenRegister.ANLAGEN.values().stream().map(b -> (ItemLike) b.get()).toArray(ItemLike[]::new));
    }

    /** Der Tank mit sichtbarem Inhalt hinter dem Glas. */
    private static final class Fuellung implements BlockEntityRenderer<AnlagenBE> {
        private static final float RAND = 1.1f / 16;
        private static final float UNTEN = 2 / 16f;
        private static final float OBEN = 14 / 16f;
        private final Teile<AnlagenBE> teile;

        Fuellung(BlockEntityRendererProvider.Context c) {
            teile = new Teile<>(c);
        }

        @Override
        public void render(AnlagenBE be, float teil, PoseStack ps, MultiBufferSource puffer, int licht, int overlay) {
            teile.render(be, teil, ps, puffer, licht, overlay);
            FluidStack f = ((TankBE) be).inhaltFluid();
            if (f.isEmpty()) {
                return;
            }
            IClientFluidTypeExtensions art = IClientFluidTypeExtensions.of(f.getFluid());
            TextureAtlasSprite bild = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(art.getStillTexture(f));
            int farbe = art.getTintColor(f);
            float hoch = UNTEN + (OBEN - UNTEN) * Math.max(0.03f, Math.min(1, (float) f.getAmount() / ((TankBE) be).fassung()));
            int hell = Math.max(licht & 0xFFFF, f.getFluidType().getLightLevel(f) << 4) | licht & 0xFFFF0000;
            VertexConsumer v = puffer.getBuffer(Sheets.translucentCullBlockSheet());
            var p = ps.last();
            float a = RAND;
            float b = 1 - RAND;
            float u0 = bild.getU(a);
            float u1 = bild.getU(b);
            float v0 = bild.getV(1 - hoch);
            float v1 = bild.getV(1 - UNTEN);
            flaeche(v, p, farbe, hell, overlay, 0, 0, -1, new float[][] {{b, hoch, a, u0, v0}, {b, UNTEN, a, u0, v1}, {a, UNTEN, a, u1, v1}, {a, hoch, a, u1, v0}});
            flaeche(v, p, farbe, hell, overlay, 0, 0, 1, new float[][] {{a, hoch, b, u0, v0}, {a, UNTEN, b, u0, v1}, {b, UNTEN, b, u1, v1}, {b, hoch, b, u1, v0}});
            flaeche(v, p, farbe, hell, overlay, -1, 0, 0, new float[][] {{a, hoch, a, u0, v0}, {a, UNTEN, a, u0, v1}, {a, UNTEN, b, u1, v1}, {a, hoch, b, u1, v0}});
            flaeche(v, p, farbe, hell, overlay, 1, 0, 0, new float[][] {{b, hoch, b, u0, v0}, {b, UNTEN, b, u0, v1}, {b, UNTEN, a, u1, v1}, {b, hoch, a, u1, v0}});
            flaeche(v, p, farbe, hell, overlay, 0, 1, 0,
                    new float[][] {{a, hoch, a, u0, bild.getV(a)}, {a, hoch, b, u0, bild.getV(b)}, {b, hoch, b, u1, bild.getV(b)}, {b, hoch, a, u1, bild.getV(a)}});
        }

        private static void flaeche(VertexConsumer v, PoseStack.Pose p, int farbe, int licht, int overlay, float nx, float ny, float nz, float[][] ecken) {
            for (float[] e : ecken) {
                v.addVertex(p, e[0], e[1], e[2]).setColor(farbe).setUv(e[3], e[4]).setOverlay(overlay).setLight(licht).setNormal(p, nx, ny, nz);
            }
        }

        @Override
        public int getViewDistance() {
            return 64;
        }
    }

    /** Zeigt mit einer großen Anlage in der Hand, wo sie hinkäme: grün passt, rot nicht. Der kurze Strich zeigt nach vorn. */
    @EventBusSubscriber(modid = Bunkerwerk.ID, value = Dist.CLIENT)
    static final class Vorschau {
        private Vorschau() {}

        @SubscribeEvent
        static void umriss(RenderHighlightEvent.Block e) {
            var mc = Minecraft.getInstance();
            if (mc.player == null) {
                return;
            }
            for (InteractionHand h : InteractionHand.values()) {
                ItemStack s = mc.player.getItemInHand(h);
                if (!(s.getItem() instanceof AnlagenItem i) || !i.anlage().gross) {
                    continue;
                }
                AnlagenItem.Platz z = AnlagenItem.platz(i.anlage(), new BlockPlaceContext(mc.player, h, s, e.getTarget()));
                Vec3 k = e.getCamera().getPosition();
                AABB kasten = AABB.encapsulatingFullBlocks(z.kern().offset(-1, -1, -1), z.kern().offset(1, 1, 1)).deflate(0.01).move(-k.x, -k.y, -k.z);
                float r = z.fehler() == null ? 0.3f : 0.95f;
                float g = z.fehler() == null ? 0.9f : 0.25f;
                VertexConsumer v = e.getMultiBufferSource().getBuffer(RenderType.lines());
                LevelRenderer.renderLineBox(e.getPoseStack(), v, kasten, r, g, 0.3f, 1);
                Vec3 m = Vec3.atCenterOf(z.kern().relative(z.vorn(), 1)).add(-k.x, -1.4 - k.y, -k.z);
                LevelRenderer.renderLineBox(e.getPoseStack(), v, AABB.ofSize(m, 0.3, 0.1, 0.3).expandTowards(Vec3.atLowerCornerOf(z.vorn().getNormal())), r, g, 0.3f, 1);
                e.setCanceled(true);
                return;
            }
        }
    }
}
