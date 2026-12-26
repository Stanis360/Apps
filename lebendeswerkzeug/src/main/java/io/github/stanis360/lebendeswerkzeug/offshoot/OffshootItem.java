package io.github.stanis360.lebendeswerkzeug.offshoot;

import io.github.stanis360.lebendeswerkzeug.Content;
import io.github.stanis360.lebendeswerkzeug.logic.Trait;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class OffshootItem extends BlockItem {
    public OffshootItem(OffshootBlock block, Properties properties) {
        super(block, properties);
    }

    public Kind kind() {
        return ((OffshootBlock) getBlock()).kind;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Gene gene = stack.getOrDefault(Content.GENE.get(), Gene.PLAIN);
        lines.add(Component.translatable("tooltip.lebendeswerkzeug." + kind().id()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.lebendeswerkzeug.offshoot_stage", gene.stage()).withStyle(ChatFormatting.GOLD));
        for (Trait trait : Gene.INHERITED) {
            if (gene.has(trait) && kind() == Kind.NIBBLER) {
                lines.add(Component.literal(" ").append(Component.translatable("gui.lebendeswerkzeug.trait." + trait.id())).withStyle(ChatFormatting.AQUA));
            }
        }
        lines.add(Component.translatable("tooltip.lebendeswerkzeug.offshoot_place").withStyle(ChatFormatting.DARK_GRAY));
    }
}
