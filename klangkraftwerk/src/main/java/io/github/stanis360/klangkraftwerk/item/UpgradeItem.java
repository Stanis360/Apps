package io.github.stanis360.klangkraftwerk.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class UpgradeItem extends Item {
    public final UpgradeType type;
    /** Nur für Herzstufen von Bedeutung. */
    public final int tier;

    public UpgradeItem(UpgradeType type, int tier, Properties properties) {
        super(properties);
        this.type = type;
        this.tier = tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        String key = "tooltip.klangkraftwerk.upgrade." + type.name().toLowerCase(java.util.Locale.ROOT);
        lines.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.klangkraftwerk.upgrade.max", type.max).withStyle(ChatFormatting.DARK_GRAY));
    }
}
