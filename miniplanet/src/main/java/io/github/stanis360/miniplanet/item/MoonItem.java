package io.github.stanis360.miniplanet.item;

import io.github.stanis360.miniplanet.ModContent;
import io.github.stanis360.miniplanet.logic.OrbitMath;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class MoonItem extends Item {
    public final MoonType type;

    public MoonItem(MoonType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public static MoonData data(ItemStack stack) {
        return stack.getOrDefault(ModContent.MOON_DATA, MoonData.NEW);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        MoonData data = data(stack);
        lines.add(Component.translatable("tooltip.miniplanet.moon.level", data.level(), OrbitMath.MAX_MOON_LEVEL).withStyle(ChatFormatting.AQUA));
        if (data.level() < OrbitMath.MAX_MOON_LEVEL) {
            lines.add(Component.translatable("tooltip.miniplanet.moon.fed", data.fed(), OrbitMath.moonGrowthCost(data.level()))
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        lines.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
