package io.github.stanis360.sternweber.client;

import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.beast.Beast;
import io.github.stanis360.sternweber.item.WandData;
import io.github.stanis360.sternweber.item.WandItem;
import io.github.stanis360.sternweber.logic.BeastMath;
import io.github.stanis360.sternweber.logic.OwnSpell;
import io.github.stanis360.sternweber.logic.Sky;
import io.github.stanis360.sternweber.logic.StarMath;
import io.github.stanis360.sternweber.net.SpellText;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Zeigt neben der Schnellleiste, welches Sternbild der Stab gerade wirkt. */
final class WandHud {
    private static final int WIDTH = 128;
    private static final int HEIGHT = 34;
    private static final int PICTURE = 30;

    private WandHud() {}

    static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        ItemStack stack = mc.player.getMainHandItem();
        WandData data = stack.getItem() instanceof WandItem ? stack.get(ModContent.WAND_DATA.get()) : null;
        if (data == null) {
            return;
        }
        int x = Math.min(g.guiWidth() / 2 + 98, g.guiWidth() - WIDTH - 3);
        int y = g.guiHeight() - HEIGHT - 4;
        WandData.Spell spell = data.current();
        g.fill(x - 1, y - 1, x + WIDTH + 1, y + HEIGHT + 1, 0xC0C9A45C);
        g.fill(x, y, x + WIDTH, y + HEIGHT, 0xF00C1022);
        if (data.guide() >= 0) {
            guide(g, mc, x, y);
            return;
        }
        OwnSpell own = data.currentOwn();
        if (own != null) {
            g.fill(x + 2, y + 2, x + 2 + PICTURE, y + 2 + PICTURE, 0xFF141A3C);
            SpellPicture.draw(g, own, x + 2, y + 2, PICTURE, PICTURE, false);
            int textX = x + PICTURE + 6;
            g.drawString(mc.font, SpellText.name(own), textX, y + 3, Ui.GOLD, false);
            int level = data.own().levelOf(own);
            g.drawString(mc.font, Component.translatable("gui.sternweber.level", level), textX, y + 13, Ui.TEXT, false);
            g.drawString(mc.font, Component.translatable("gui.sternweber.wand_light", Ui.number(own.cost()), Ui.number(data.light())), textX, y + 23,
                    data.light() >= own.cost() ? Ui.MUTED : Ui.WARN, false);
            return;
        }
        if (spell == null) {
            g.drawWordWrap(mc.font, Component.translatable("message.sternweber.no_spell"), x + 4, y + 4, WIDTH - 8, Ui.MUTED);
            return;
        }
        picture(g, x + 2, y + 2, spell);
        double cost = StarMath.castCost(spell.shapeType(), spell.level());
        int textX = x + PICTURE + 6;
        g.drawString(mc.font, Ui.name(spell.shapeType(), spell.starColor()), textX, y + 3, Draw.argb(Draw.mix(spell.starColor().rgb, Draw.WHITE, 0.35f), 1), false);
        g.drawString(mc.font, Component.translatable("gui.sternweber.level", spell.level()), textX, y + 13, Ui.TEXT, false);
        g.drawString(mc.font, Component.translatable("gui.sternweber.wand_light", Ui.number(cost), Ui.number(data.light())), textX, y + 23,
                data.light() >= cost ? Ui.MUTED : Ui.WARN, false);
    }

    /** Solange der Spieler einem Sternentier seine Plätze zeigt. */
    private static void guide(GuiGraphics g, Minecraft mc, int x, int y) {
        Beast beast = BeastBook.guided();
        if (beast == null) {
            return;
        }
        g.fill(x + 2, y + 2, x + 2 + PICTURE, y + 2 + PICTURE, 0xFF141A3C);
        BeastFigure.draw(g, beast.kind(), x + 5, y + 5, PICTURE - 6, 1);
        int textX = x + PICTURE + 6;
        g.drawString(mc.font, BeastTab.name(beast.kind()), textX, y + 3, Ui.GOLD, false);
        g.drawString(mc.font, Component.translatable("gui.sternweber.beast.places", beast.places().size(), BeastMath.maxPlaces(beast.level())), textX, y + 13, Ui.TEXT, false);
        g.drawString(mc.font, Component.translatable("gui.sternweber.beast.finish"), textX, y + 23, Ui.MUTED, false);
    }

    private static void picture(GuiGraphics g, int x, int y, WandData.Spell spell) {
        g.fill(x, y, x + PICTURE, y + PICTURE, 0xFF141A3C);
        int minX = spell.cells().stream().mapToInt(c -> c % Sky.WIDTH).min().orElse(0);
        int maxX = spell.cells().stream().mapToInt(c -> c % Sky.WIDTH).max().orElse(0);
        int minY = spell.cells().stream().mapToInt(c -> c / Sky.WIDTH).min().orElse(0);
        int maxY = spell.cells().stream().mapToInt(c -> c / Sky.WIDTH).max().orElse(0);
        float scale = (PICTURE - 9f) / Math.max(1, Math.max(maxX - minX, maxY - minY));
        float left = x + PICTURE / 2f - (minX + maxX) / 2f * scale;
        float top = y + PICTURE / 2f - (minY + maxY) / 2f * scale;
        int rgb = spell.starColor().rgb;
        for (int i = 0; i + 1 < spell.links().size(); i += 2) {
            int a = spell.cells().get(spell.links().get(i));
            int b = spell.cells().get(spell.links().get(i + 1));
            Ui.line(g, left + a % Sky.WIDTH * scale, top + a / Sky.WIDTH * scale, left + b % Sky.WIDTH * scale, top + b / Sky.WIDTH * scale, Draw.argb(rgb, 0.55f));
        }
        for (int cell : spell.cells()) {
            Ui.star(g, Math.round(left + cell % Sky.WIDTH * scale), Math.round(top + cell / Sky.WIDTH * scale), rgb, 2, 1);
        }
    }
}
