package io.github.stanis360.lagerkrake.item;

import io.github.stanis360.lagerkrake.logic.KrakenMath;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

public final class KrakenBlockItem extends BlockItem {
    public KrakenBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        var saved = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (saved == null) {
            lines.add(Component.translatable("tooltip.lagerkrake.kraken_barrel").withStyle(ChatFormatting.GRAY));
            return;
        }
        CompoundTag tag = saved.copyTag();
        lines.add(Component.translatable("tooltip.lagerkrake.saved", KrakenMath.stage(tag.getDouble("food")), tag.getList("recipes", Tag.TAG_COMPOUND).size())
                .withStyle(ChatFormatting.GRAY));
    }
}
