package io.github.stanis360.himmelsherz.item;

import io.github.stanis360.himmelsherz.ModContent;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

public final class PedestalItem extends BlockItem {
    public PedestalItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        Treasure.protect(entity);
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("block.himmelsherz.pedestal.hint").withStyle(ChatFormatting.GRAY));
        if (stack.has(ModContent.PROGRESS)) {
            lines.add(Component.translatable("block.himmelsherz.pedestal.kept").withStyle(ChatFormatting.GOLD));
        }
    }
}
