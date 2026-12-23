package io.github.stanis360.zeitriss.item;

import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class UpgradeItem extends Item {
    public final UpgradeType type;
    /** Nur bei Rahmen von Bedeutung. */
    public final int tier;

    public UpgradeItem(UpgradeType type, int tier, Properties properties) {
        super(properties);
        this.type = type;
        this.tier = tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        String key = type == UpgradeType.FRAME ? "frame_" + tier : type.name().toLowerCase(Locale.ROOT);
        lines.add(Component.translatable("tooltip.zeitriss.upgrade." + key).withStyle(ChatFormatting.GRAY));
        if (type.max > 1) {
            lines.add(Component.translatable("tooltip.zeitriss.upgrade.max", type.max).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
