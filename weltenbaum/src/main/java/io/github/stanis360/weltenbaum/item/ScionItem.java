package io.github.stanis360.weltenbaum.item;

import io.github.stanis360.weltenbaum.ModContent;
import io.github.stanis360.weltenbaum.logic.Sort;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Pfropfreis: auf eine Krone geklickt, verwandelt es sie in seine Sorte. */
public final class ScionItem extends Item {
    public final Sort sort;

    public ScionItem(Sort sort, Properties properties) {
        super(properties);
        this.sort = sort;
    }

    public static Component sortName(Sort sort) {
        return Component.translatable("sort.weltenbaum." + sort.id()).withColor(nameColor(sort));
    }

    /** Dunkle Sorten wären auf dunklem Grund nicht lesbar. */
    public static int nameColor(Sort sort) {
        int color = sort.color;
        int max = Math.max(color >> 16 & 255, Math.max(color >> 8 & 255, color & 255));
        if (max >= 200) {
            return color;
        }
        float scale = 200f / max;
        return (int) ((color >> 16 & 255) * scale) << 16 | (int) ((color >> 8 & 255) * scale) << 8 | (int) ((color & 255) * scale);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.weltenbaum.scion").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.weltenbaum.scion.stage", sort.minStage).withStyle(ChatFormatting.DARK_GRAY));
        if (sort.parentA != null && sort.parentB != null) {
            lines.add(Component.translatable("tooltip.weltenbaum.scion.parents", sortName(sort.parentA), sortName(sort.parentB))
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    public static ItemStack of(Sort sort, int count) {
        return ModContent.SCIONS.get(sort).toStack(count);
    }
}
