package io.github.stanis360.waldriese.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** Block mit kurzer Erklärung unter dem Namen. */
public class HintBlockItem extends BlockItem {
    private final int lines;

    public HintBlockItem(Block block, Properties properties, int lines) {
        super(block, properties);
        this.lines = lines;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        for (int i = 1; i <= lines; i++) {
            tooltip.add(Component.translatable(getDescriptionId() + ".hint" + i).withStyle(ChatFormatting.GRAY));
        }
    }
}
