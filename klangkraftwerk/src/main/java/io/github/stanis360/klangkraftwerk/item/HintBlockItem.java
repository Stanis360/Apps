package io.github.stanis360.klangkraftwerk.item;

import io.github.stanis360.klangkraftwerk.ModContent;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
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
        List<Integer> song = stack.get(ModContent.SONG.get());
        if (song != null) {
            long bars = song.stream().filter(tones -> tones != 0).count();
            lines.add(Component.translatable("block.klangkraftwerk.heart.song", bars).withStyle(ChatFormatting.GOLD));
        }
    }
}
