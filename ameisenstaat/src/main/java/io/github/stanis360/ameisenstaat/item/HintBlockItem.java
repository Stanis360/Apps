package io.github.stanis360.ameisenstaat.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

public final class HintBlockItem extends BlockItem {
    public HintBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        String key = stack.has(DataComponents.BLOCK_ENTITY_DATA) ? ".full" : ".hint";
        lines.add(Component.translatable(getDescriptionId() + key).withStyle(ChatFormatting.GRAY));
    }
}
