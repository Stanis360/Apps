package io.github.stanis360.leerenwerk.item;

import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.Stufe;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** Zeigt am Gegenstand, wie weit die Maschine ausgebaut ist und was sie tut. */
public final class StufenBlockItem extends BlockItem {
    public StufenBlockItem(Block block, Properties p) {
        super(block, p);
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return stack.has(DataComponents.BLOCK_ENTITY_DATA) ? 1 : super.getMaxStackSize(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> text, TooltipFlag flag) {
        int stufe = stack.getOrDefault(Register.STUFE.get(), 1);
        text.add(Component.translatable(getBlock() instanceof io.github.stanis360.leerenwerk.maschine.MaschinenBlock ? "leerenwerk.stufe" : "leerenwerk.anlage.stufe", stufe, Stufe.gleichzeitig(stufe)).withStyle(ChatFormatting.AQUA));
        text.add(Component.translatable(getDescriptionId() + ".info").withStyle(ChatFormatting.GRAY));
        if (stack.has(DataComponents.BLOCK_ENTITY_DATA)) {
            text.add(Component.translatable("leerenwerk.inhalt_bleibt").withStyle(ChatFormatting.DARK_AQUA));
        }
    }
}
