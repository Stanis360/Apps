package io.github.stanis360.miniplanet.item;

import io.github.stanis360.miniplanet.ModContent;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;

public final class HintBlockItem extends BlockItem {
    private final String hintKey;

    public HintBlockItem(Block block, String hintKey, Properties properties) {
        super(block, properties);
        this.hintKey = hintKey;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(hintKey).withStyle(ChatFormatting.GRAY));
        CustomData kept = stack.get(ModContent.MACHINE_DATA);
        if (kept != null) {
            int nova = kept.copyTag().getInt("nova");
            int vitality = kept.copyTag().getInt("vitality");
            if (nova > 0 || vitality > 0) {
                lines.add(Component.translatable("tooltip.miniplanet.anchor_power", nova, vitality).withStyle(ChatFormatting.AQUA));
            }
            if (kept.copyTag().getBoolean("mixed_unlocked")) {
                lines.add(Component.translatable("tooltip.miniplanet.anchor_mixed").withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            if (kept.contains("loot") || kept.contains("ignition") || kept.contains("energy")) {
                lines.add(Component.translatable("tooltip.miniplanet.keeps_loot").withStyle(ChatFormatting.DARK_GRAY));
            }
        }
    }
}
