package io.github.stanis360.leerenwerk.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Ein einfacher Gegenstand, der im Tooltip sagt, wozu er gut ist. */
public final class InfoItem extends Item {
    public InfoItem(Properties p) {
        super(p);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> text, TooltipFlag f) {
        text.add(Component.translatable(getDescriptionId() + ".info").withStyle(ChatFormatting.GRAY));
    }
}
