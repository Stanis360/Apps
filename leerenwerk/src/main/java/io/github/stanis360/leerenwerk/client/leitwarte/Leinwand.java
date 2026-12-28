package io.github.stanis360.leerenwerk.client.leitwarte;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.leerenwerk.client.Farben;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import org.joml.Matrix4f;

/** Eine Fläche zum Zeichnen: das Menü oder ein Bildschirm in der Welt. So sehen beide gleich aus. */
abstract class Leinwand {
    final Font font = Minecraft.getInstance().font;

    abstract void flaeche(float x, float y, float w, float h, int farbe);

    abstract void text(String t, float x, float y, float gross, int farbe);

    abstract void ding(ItemStack s, float x, float y, float gross);

    abstract void fluessig(Fluid f, float x, float y, float gross);

    /** Alles danach liegt über dem, was schon da ist. In der Welt braucht das einen kleinen Abstand. */
    void hoeher() {}

    void tiefer() {}

    final float breite(String t, float gross) {
        return font.width(t) * gross;
    }

    final void text(Component t, float x, float y, float gross, int farbe, float platz) {
        text(Farben.kuerzen(font, t.getString(), (int) (platz / gross)), x, y, gross, farbe);
    }

    final void rechts(String t, float rechts, float y, float gross, int farbe) {
        text(t, rechts - breite(t, gross), y, gross, farbe);
    }

    final void mitte(String t, float mitte, float y, float gross, int farbe) {
        text(t, mitte - breite(t, gross) / 2, y, gross, farbe);
    }

    static final class Menue extends Leinwand {
        private final GuiGraphics g;

        Menue(GuiGraphics g) {
            this.g = g;
        }

        @Override
        void flaeche(float x, float y, float w, float h, int farbe) {
            g.fill(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h), farbe);
        }

        @Override
        void text(String t, float x, float y, float gross, int farbe) {
            g.pose().pushPose();
            g.pose().translate(Math.round(x), Math.round(y), 0);
            g.pose().scale(gross, gross, 1);
            g.drawString(font, t, 0, 0, farbe, false);
            g.pose().popPose();
        }

        @Override
        void ding(ItemStack s, float x, float y, float gross) {
            g.pose().pushPose();
            g.pose().translate(Math.round(x), Math.round(y), 0);
            g.pose().scale(gross / 16, gross / 16, 1);
            g.renderItem(s, 0, 0);
            g.pose().popPose();
        }

        @Override
        void fluessig(Fluid f, float x, float y, float gross) {
            Farben.fluessig(g, new FluidStack(f, 1000), Math.round(x) + 1, Math.round(y) + 1, (int) gross - 2, (int) gross - 2);
        }
    }

    /** Zeichnet auf den Bildschirm. Die Ebenen liegen einen Hauch auseinander, sonst flimmert es von weitem. */
    static final class Welt extends Leinwand {
        private static final int LICHT = LightTexture.FULL_BRIGHT;

        private final PoseStack pose;
        private final MultiBufferSource puffer;
        private final Level level;
        private final float schritt;
        private int ebene;

        /** @param punkte Bildpunkte je Block. pose ist schon so skaliert, dass 1 ein Bildpunkt ist. */
        Welt(PoseStack pose, MultiBufferSource puffer, Level level, int punkte) {
            this.pose = pose;
            this.puffer = puffer;
            this.level = level;
            schritt = 0.006f * punkte;
        }

        @Override
        void hoeher() {
            ebene++;
        }

        @Override
        void tiefer() {
            ebene--;
        }

        @Override
        void flaeche(float x, float y, float w, float h, int farbe) {
            Matrix4f m = pose.last().pose();
            VertexConsumer v = puffer.getBuffer(RenderType.textBackground());
            float z = ebene * schritt;
            v.addVertex(m, x, y + h, z).setColor(farbe).setLight(LICHT);
            v.addVertex(m, x + w, y + h, z).setColor(farbe).setLight(LICHT);
            v.addVertex(m, x + w, y, z).setColor(farbe).setLight(LICHT);
            v.addVertex(m, x, y, z).setColor(farbe).setLight(LICHT);
        }

        @Override
        void text(String t, float x, float y, float gross, int farbe) {
            pose.pushPose();
            pose.translate(x, y, ebene * schritt + schritt / 2);
            pose.scale(gross, gross, 1);
            font.drawInBatch(t, 0, 0, farbe, false, pose.last().pose(), puffer, Font.DisplayMode.NORMAL, 0, LICHT);
            pose.popPose();
        }

        @Override
        void ding(ItemStack s, float x, float y, float gross) {
            pose.pushPose();
            pose.translate(x + gross / 2, y + gross / 2, ebene * schritt + schritt / 2);
            // Fast flach gedrückt, damit der Gegenstand wie ein Bild auf dem Schirm klebt.
            pose.scale(gross, -gross, schritt / 2);
            Minecraft.getInstance().getItemRenderer().renderStatic(s, ItemDisplayContext.GUI, LICHT, OverlayTexture.NO_OVERLAY, pose, puffer, level, 0);
            pose.popPose();
        }

        @Override
        void fluessig(Fluid f, float x, float y, float gross) {
            IClientFluidTypeExtensions art = IClientFluidTypeExtensions.of(f);
            TextureAtlasSprite b = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(art.getStillTexture());
            int farbe = 0xFF000000 | art.getTintColor();
            Matrix4f m = pose.last().pose();
            VertexConsumer v = puffer.getBuffer(RenderType.text(InventoryMenu.BLOCK_ATLAS));
            float z = ebene * schritt;
            x++;
            y++;
            gross -= 2;
            v.addVertex(m, x, y + gross, z).setColor(farbe).setUv(b.getU0(), b.getV1()).setLight(LICHT);
            v.addVertex(m, x + gross, y + gross, z).setColor(farbe).setUv(b.getU1(), b.getV1()).setLight(LICHT);
            v.addVertex(m, x + gross, y, z).setColor(farbe).setUv(b.getU1(), b.getV0()).setLight(LICHT);
            v.addVertex(m, x, y, z).setColor(farbe).setUv(b.getU0(), b.getV0()).setLight(LICHT);
        }
    }
}
