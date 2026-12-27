package io.github.stanis360.inselfang.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class UpgradeItem extends HintItem {
    public final UpgradeType type;
    public final int tier;

    public UpgradeItem(UpgradeType type, int tier, Properties properties) {
        super(properties);
        this.type = type;
        this.tier = tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        if (type.max > 1) {
            lines.add(Component.translatable("tooltip.inselfang.max", type.max).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
