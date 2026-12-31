package io.github.stanis360.stahlhimmel.client;

import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.block.Status;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;

/** Farben, Kästen und Texte, die alle Menüs teilen. */
final class Look {
    static final int PANEL = 0xFF2B2745;
    static final int EDGE_LIGHT = 0xFF6F6A96;
    static final int EDGE_DARK = 0xFF14101F;
    static final int WELL = 0xFF1A1630;
    static final int BRASS = 0xFFE0B44C;
    static final int GOOD = 0xFF8DFFD8;
    static final int BAD = 0xFFFFB37A;
    static final int TEXT = 0xFFF4EEFF;
    static final int SOFT = 0xFFB9B0D8;

    private Look() {}

    static void box(GuiGraphics g, int x, int y, int w, int h, int fill, int topLeft, int bottomRight) {
        g.fill(x, y, x + w, y + h, bottomRight);
        g.fill(x, y, x + w - 1, y + h - 1, topLeft);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    static void well(GuiGraphics g, int x, int y, int w, int h) {
        box(g, x, y, w, h, WELL, EDGE_DARK, EDGE_LIGHT);
    }

    static void panel(GuiGraphics g, int width, int height) {
        box(g, 0, 0, width, height, PANEL, EDGE_LIGHT, EDGE_DARK);
        for (int[] c : new int[][] {{3, 3}, {width - 6, 3}, {3, height - 6}, {width - 6, height - 6}}) {
            g.fill(c[0], c[1], c[0] + 3, c[1] + 3, BRASS);
        }
    }

    /** Zu langer Text wird schmaler gezeichnet statt abgeschnitten. */
    static void fit(GuiGraphics g, Component text, int x, int y, int width, int color) {
        Font font = Minecraft.getInstance().font;
        float scale = Math.min(1, (float) width / Math.max(1, font.width(text)));
        g.pose().pushPose();
        g.pose().translate(x, y + (1 - scale) * 4, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    /** Ein Satz, der sagt, was los ist, und bei Fehlendem gleich, woher man es bekommt. */
    static Component status(Kind kind, Status status, int needed, Item item, Fluid fluid, int tier) {
        return switch (status) {
            case NEED -> Component.translatable(status.key() + "." + kind.id());
            case NEED_ITEM -> Component.translatable(needed > 1 ? status.key() + ".many" : status.key(), item.getDescription(), needed);
            case NEED_HEAD -> Component.translatable(status.key(), item.getDescription());
            case NEED_FLUID -> {
                String hint = "hint.stahlhimmel.fluid." + BuiltInRegistries.FLUID.getKey(fluid).getPath();
                var text = Component.translatable(status.key(), fluid.getFluidType().getDescription());
                yield net.minecraft.client.resources.language.I18n.exists(hint) ? text.append(" ").append(Component.translatable(hint)) : text;
            }
            case NEED_TIER -> Component.translatable(status.key(), Component.translatable("tier.stahlhimmel." + needed));
            case WEAK_POWER -> Component.translatable(status.key(), Component.translatable("tier.stahlhimmel." + tier));
            case NEED_FRAME -> Component.translatable(status.key(), needed);
            default -> Component.translatable(status.key());
        };
    }
}
