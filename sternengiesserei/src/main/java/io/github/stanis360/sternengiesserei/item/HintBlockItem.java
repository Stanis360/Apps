package io.github.stanis360.sternengiesserei.item;

import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.logic.FoundryMath;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** Blockgegenstand mit einer Zeile, wofür er gut ist. */
public final class HintBlockItem extends BlockItem {
    public HintBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
        var saved = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (saved != null) {
            lines.add(Component.translatable("tooltip.sternengiesserei.saved", saved.copyTag().getInt("stage")).withStyle(ChatFormatting.GOLD));
        }
        Long energy = stack.get(Content.CELL_ENERGY);
        if (energy != null) {
            lines.add(Component.translatable("tooltip.sternengiesserei.energy", FoundryMath.power(energy)).withStyle(ChatFormatting.GOLD));
        }
        Integer wheel = stack.get(Content.WHEEL_LEVEL);
        if (wheel != null) {
            lines.add(Component.translatable("tooltip.sternengiesserei.level", wheel).withStyle(ChatFormatting.GOLD));
        }
    }
}
