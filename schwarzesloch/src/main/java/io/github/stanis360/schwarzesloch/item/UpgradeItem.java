package io.github.stanis360.schwarzesloch.item;

import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class UpgradeItem extends Item {
    public final UpgradeType type;
    /** Nur für Halteringe von Bedeutung. */
    public final int tier;

    public UpgradeItem(UpgradeType type, int tier, Properties properties) {
        super(properties);
        this.type = type;
        this.tier = tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.schwarzesloch.upgrade." + type.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.schwarzesloch.upgrade.max", type.max).withStyle(ChatFormatting.DARK_GRAY));
    }
}
