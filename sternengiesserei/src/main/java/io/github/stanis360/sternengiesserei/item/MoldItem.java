package io.github.stanis360.sternengiesserei.item;

import io.github.stanis360.sternengiesserei.logic.Shape;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class MoldItem extends Item {
    public final Shape shape;

    public MoldItem(Shape shape, Properties properties) {
        super(properties);
        this.shape = shape;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        String key = shape == Shape.BLOCK ? "tooltip.sternengiesserei.mold_block" : shape.tool() ? "tooltip.sternengiesserei.mold_tool" : "tooltip.sternengiesserei.mold";
        lines.add(Component.translatable(key, shape.cost).withStyle(ChatFormatting.GRAY));
    }
}
