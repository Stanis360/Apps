package io.github.stanis360.stadtimglas.craft;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Ein Bauteil, das nur die winzigen Leute herstellen können. */
public final class CityPart extends Item {
    public CityPart(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.stadtimglas.city_only").withStyle(ChatFormatting.DARK_GRAY));
    }
}
