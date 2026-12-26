package io.github.stanis360.schleimlabor.item;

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
        var saved = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        lines.add(Component.translatable(getDescriptionId() + (saved == null ? ".hint" : ".full")).withStyle(ChatFormatting.GRAY));
        if (saved != null && context.registries() != null) {
            ItemStack slime = ItemStack.parseOptional(context.registries(), saved.getUnsafe().getCompound("slime"));
            if (!slime.isEmpty()) {
                lines.add(slime.getHoverName().copy().withStyle(ChatFormatting.GREEN));
            }
        }
    }
}
