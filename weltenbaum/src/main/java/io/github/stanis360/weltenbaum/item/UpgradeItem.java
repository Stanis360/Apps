package io.github.stanis360.weltenbaum.item;

import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class UpgradeItem extends Item {
    public final UpgradeType type;
    /** Baumgröße, nur für Jahresringe von Bedeutung. */
    public final int stage;

    public UpgradeItem(UpgradeType type, int stage, Properties properties) {
        super(properties);
        this.type = type;
        this.stage = stage;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        String key = "tooltip.weltenbaum.upgrade.";
        lines.add(Component.translatable(key + type.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(key + (type.ordinal() < UpgradeType.HEART_COUNT ? "max_heart" : "max_basket"), type.max)
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
