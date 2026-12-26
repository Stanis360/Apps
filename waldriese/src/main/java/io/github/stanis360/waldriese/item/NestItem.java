package io.github.stanis360.waldriese.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;

/** Trägt die ganze Herde mit sich, wenn man das Nest abbaut. */
public final class NestItem extends HintBlockItem {
    public NestItem(Block block, Properties properties) {
        super(block, properties, 2);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag saved = stack.getOrDefault(DataComponents.BLOCK_ENTITY_DATA, CustomData.EMPTY).copyTag();
        int herd = saved.getList("Herd", Tag.TAG_COMPOUND).size();
        if (herd > 0) {
            tooltip.add(Component.translatable("tooltip.waldriese.herd", herd).withStyle(ChatFormatting.GREEN));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
