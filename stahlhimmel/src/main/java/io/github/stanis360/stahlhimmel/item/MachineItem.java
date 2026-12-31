package io.github.stanis360.stahlhimmel.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** Zeigt, was die Maschine tut, und bei abgebauten die gespeicherte Stufe. */
public final class MachineItem extends BlockItem {
    public MachineItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
        var data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (data != null) {
            lines.add(Component.translatable("tooltip.stahlhimmel.tier", data.copyTag().getInt("tier")).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }
}
