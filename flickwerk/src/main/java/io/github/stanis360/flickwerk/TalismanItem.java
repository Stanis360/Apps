package io.github.stanis360.flickwerk;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;

public final class TalismanItem extends Item {
    public final int tier;

    public TalismanItem(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return tier == 3 || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.flickwerk.talisman").withStyle(ChatFormatting.GRAY));
        if (FlickConfig.SPEC.isLoaded()) {
            String rate = ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(FlickConfig.rate(tier));
            lines.add(Component.translatable("tooltip.flickwerk.rate", rate).withStyle(ChatFormatting.DARK_AQUA));
        }
    }
}
