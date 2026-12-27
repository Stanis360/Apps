package io.github.stanis360.schleichrohre.part;

import io.github.stanis360.schleichrohre.PipeConfig;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Kommt in ein Rohrende, das herausholt, und macht es schneller. */
public final class PumpItem extends Item {
    public final int level;

    public PumpItem(int level, Properties properties) {
        super(properties);
        this.level = level;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (PipeConfig.SPEC.isLoaded()) {
            lines.add(Component.translatable("tooltip.schleichrohre.pump.rates", String.format("%,d", PipeConfig.itemsPerSecond(level)),
                    String.format("%,d", PipeConfig.fluidPerTick(level) * 20 / 1000), String.format("%,d", PipeConfig.energyPerTick(level))).withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable("tooltip.schleichrohre.pump").withStyle(ChatFormatting.DARK_GRAY));
    }
}
