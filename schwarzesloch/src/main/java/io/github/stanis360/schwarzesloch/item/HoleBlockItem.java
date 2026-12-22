package io.github.stanis360.schwarzesloch.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;

public final class HoleBlockItem extends BlockItem {
    public HoleBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        CustomData saved = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        lines.add(saved == null
                ? Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY)
                : Component.translatable(getDescriptionId() + ".packed", saved.copyTag().getLong("mass")).withStyle(ChatFormatting.GOLD));
    }
}
