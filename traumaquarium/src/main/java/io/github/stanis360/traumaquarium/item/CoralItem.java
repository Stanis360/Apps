package io.github.stanis360.traumaquarium.item;

import io.github.stanis360.traumaquarium.ModContent;
import io.github.stanis360.traumaquarium.logic.Coral;
import io.github.stanis360.traumaquarium.logic.ReefMath;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class CoralItem extends Item {
    public final Coral coral;

    public CoralItem(Coral coral, Properties properties) {
        super(properties);
        this.coral = coral;
    }

    public static double growth(ItemStack stack) {
        return Math.clamp(stack.getOrDefault(ModContent.GROWTH, 1.0), 1, ReefMath.MAX_CORAL);
    }

    public static int level(ItemStack stack) {
        return stack.getItem() instanceof CoralItem ? (int) growth(stack) : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.traumaquarium.coral_level", level(stack), ReefMath.MAX_CORAL).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("tooltip.traumaquarium.coral", Component.translatable("coral.traumaquarium." + coral.id()).withColor(coral.rgb),
                Math.round(level(stack) * ReefMath.CORAL_BONUS * 100)).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("tooltip.traumaquarium.coral_grows").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13f * (float) (growth(stack) / ReefMath.MAX_CORAL));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return coral.rgb;
    }
}
